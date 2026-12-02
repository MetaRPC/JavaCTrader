package pro.mrpc.ctrader;

import com.fasterxml.jackson.annotation.JsonValue;
import io.grpc.Context;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import pro.mrpc.ctrader.api.StreamEvent;
import pro.mrpc.ctrader.exceptions.ApiException;

import java.time.Duration;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * A live stream. Read it with a for loop, and close it: it receives events until then.
 *
 * <pre>{@code
 * try (EventStream events = account.onQuotes(List.of(symbolId))) {
 *     for (StreamEvent e : events) { ... }
 * }
 * }</pre>
 *
 * The loop waits for the next event. {@link #close()} from any thread, closing the account, or interrupting the reading thread ends it quietly
 * (an interrupted thread stays interrupted). Nothing else ends it normally: when the service is briefly unavailable, ends the stream because
 * it is being updated, is too busy, or sends nothing for 45 seconds, the stream subscribes again by itself after 0.5 to 10 seconds. The event
 * sequence then starts again, {@link #getReconnects()} grows and the listener of the account is told. Any other error ends the stream with an
 * {@link ApiException}.
 *
 * <p>When your loop is slower than the stream you get the newest data, not a growing backlog: the newest quote of each symbol, the newest list
 * of positions and orders, the newest account figures. What was replaced is counted in {@link #getSkipped()}; sequence numbers then have gaps.
 *
 * <p>A stream stays on the connection it was opened on. When that connection is closed, or its id is used for another account, the stream ends
 * with CONNECTION_CHANGED.
 */
public final class EventStream implements Iterable<StreamEvent>, Iterator<StreamEvent>, AutoCloseable {

    /** What a stream needs to know about its account. */
    interface Owner {
        boolean closed();

        Duration silence();

        void subscribingAgain(ApiException reason);
    }

    static final String SILENT = "STREAM_SILENT";
    private static final long FIRST_WAIT_MS = 500;
    private static final long LONGEST_WAIT_MS = 10_000;
    private static final long LOOK_MS = 200;
    private static final Set<String> TRY_AGAIN = Set.of("RATE_LIMITED", "AUTHORITY_BUSY", "TRADE_HISTORY_OVERFLOW_RESYNCHRONIZE",
            "ACCOUNT_RESYNCHRONIZATION_REQUIRED", "STREAM_ENDED", SILENT);

    private final transient String name;
    private final transient Consumer<StreamObserver<StreamEvent>> opener;
    private final transient Owner owner;
    private final transient Context.CancellableContext scope = Context.current().withCancellation();
    private final transient Object readers = new Object();
    private final transient Object news = new Object();
    private transient Attempt attempt;
    private transient StreamEvent ready;
    private transient boolean ended;
    private transient long waitMs = FIRST_WAIT_MS;
    private volatile transient boolean closed;
    private volatile transient int reconnects;
    private volatile transient long skipped;

    EventStream(String name, Consumer<StreamObserver<StreamEvent>> opener, Owner owner) {
        this.name = name;
        this.opener = opener;
        this.owner = owner;
    }

    /** How often the stream had to subscribe again. After each time the event sequence starts again. */
    public int getReconnects() {
        return reconnects;
    }

    /** How many events were replaced by a newer one because the loop was slower than the stream. */
    public long getSkipped() {
        return skipped;
    }

    @Override
    public Iterator<StreamEvent> iterator() {
        return this;
    }

    /** Waits for the next event. False when the stream was closed. */
    @Override
    public boolean hasNext() {
        synchronized (readers) {
            return find();
        }
    }

    /** The event {@link #hasNext()} found, also when the stream was closed in between. */
    @Override
    public StreamEvent next() {
        synchronized (readers) {
            if (!find()) {
                throw new NoSuchElementException("The stream has ended.");
            }
            StreamEvent event = ready;
            ready = null;
            return event;
        }
    }

    private boolean find() {
        while (ready == null && !ended) {
            if (stopped()) {
                return end();
            }
            ApiException reason;
            try {
                reason = waitForEvent();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return end();
            }
            if (reason == null) {
                waitMs = FIRST_WAIT_MS;
                return true;
            }
            dropAttempt();
            if (stopped()) {
                return end();
            }
            if (!canTryAgain(reason)) {
                end();
                throw reason;
            }
            owner.subscribingAgain(reason);
            try {
                if (!sleepUnlessStopped(waitMs)) {
                    return end();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return end();
            }
            waitMs = Math.min(waitMs * 2, LONGEST_WAIT_MS);
            reconnects++;
        }
        return ready != null;
    }

    /** Null when an event is there, else why this subscription is over. */
    private ApiException waitForEvent() throws InterruptedException {
        if (attempt == null) {
            attempt = new Attempt();
            try {
                attempt.open();
            } catch (ApiException e) {
                return e;
            } catch (StatusRuntimeException e) {
                return ApiException.from(e);
            }
        }
        synchronized (news) {
            while (true) {
                ready = attempt.take();
                if (ready != null) {
                    return null;
                }
                if (attempt.over != null) {
                    return attempt.over;
                }
                if (closed || owner.closed() || scope.isCancelled()) {
                    return new ApiException("CANCELLED", "The stream was closed.", Status.Code.CANCELLED, null);
                }
                long silentFor = System.nanoTime() - attempt.lastEvent;
                long left = owner.silence().toNanos() - silentFor;
                if (left <= 0) {
                    return new ApiException(SILENT, SILENT + ": no event for " + owner.silence().toSeconds() + " seconds; subscribing again.", Status.Code.UNAVAILABLE, null);
                }
                news.wait(Math.max(1, Math.min(LOOK_MS, left / 1_000_000)));
            }
        }
    }

    private boolean sleepUnlessStopped(long millis) throws InterruptedException {
        long until = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(millis);
        synchronized (news) {
            while (!stopped()) {
                long left = until - System.nanoTime();
                if (left <= 0) {
                    return true;
                }
                news.wait(Math.max(1, Math.min(LOOK_MS, left / 1_000_000)));
            }
        }
        if (Thread.currentThread().isInterrupted()) {
            throw new InterruptedException();
        }
        return false;
    }

    private static boolean canTryAgain(ApiException reason) {
        if (TRY_AGAIN.contains(reason.getCode())) {
            return true;
        }
        switch (reason.getStatusCode()) {
            case UNAVAILABLE:
            case RESOURCE_EXHAUSTED:
                return true;
            case INTERNAL:
            case UNKNOWN:
            case CANCELLED:
                return !reason.hasReason(); // from the network, not from the service
            default:
                return false;
        }
    }

    private boolean stopped() {
        return closed || owner.closed() || scope.isCancelled() || Thread.currentThread().isInterrupted();
    }

    private void dropAttempt() {
        if (attempt != null) {
            attempt.scope.cancel(null);
            attempt = null;
        }
    }

    private boolean end() {
        ended = true;
        close();
        dropAttempt();
        return false;
    }

    /** Ends the stream. Safe from any thread, also while another one waits for an event, and more than once. */
    @Override
    public void close() {
        closed = true;
        scope.cancel(null);
        synchronized (news) {
            news.notifyAll();
        }
    }

    /** Without the key and the connection. Jackson writes the same. */
    @JsonValue
    @Override
    public String toString() {
        return "EventStream[" + name + (closed ? ", closed]" : "]");
    }

    /** One subscription. Events come in on a thread of gRPC; an old subscription can no longer change anything. */
    private final class Attempt implements StreamObserver<StreamEvent> {
        final Context.CancellableContext scope = EventStream.this.scope.withCancellation();
        private final Map<String, StreamEvent> waiting = new LinkedHashMap<>();
        long lastEvent = System.nanoTime();
        ApiException over;

        void open() {
            Context previous = scope.attach();
            try {
                opener.accept(this);
            } finally {
                scope.detach(previous);
            }
        }

        /** What makes two events "the same thing": then only the newer one is of interest. */
        private String key(StreamEvent e) {
            return (e.hasQuote() ? "quote " + e.getQuote().getSymbolId() : "") + (e.hasSnapshot() ? " snapshot" : "") + (e.hasAccount() ? " account" : "")
                    + (e.hasQuote() || e.hasSnapshot() || e.hasAccount() ? "" : e.getKind());
        }

        StreamEvent take() {
            Iterator<StreamEvent> oldest = waiting.values().iterator();
            if (!oldest.hasNext()) {
                return null;
            }
            StreamEvent event = oldest.next();
            oldest.remove();
            return event;
        }

        @Override
        public void onNext(StreamEvent event) {
            synchronized (news) {
                lastEvent = System.nanoTime();
                if (waiting.put(key(event), event) != null) {
                    skipped++;
                }
                news.notifyAll();
            }
        }

        @Override
        public void onError(Throwable t) {
            finish(ApiException.from(Status.fromThrowable(t).asRuntimeException()));
        }

        @Override
        public void onCompleted() {
            finish(new ApiException("STREAM_ENDED", "STREAM_ENDED: the service ended the stream; subscribing again.", Status.Code.OK, null));
        }

        private void finish(ApiException reason) {
            synchronized (news) {
                over = reason;
                news.notifyAll();
            }
        }
    }
}
