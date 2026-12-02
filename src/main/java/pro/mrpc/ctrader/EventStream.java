package pro.mrpc.ctrader;

import io.grpc.Context;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import pro.mrpc.ctrader.api.StreamEvent;
import pro.mrpc.ctrader.exceptions.ApiException;

import java.time.Duration;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

/**
 * A live stream. Read it with a for loop, from one thread, once:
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
 * {@link ApiException}. A stream stays on the connection it was opened on.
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
    private static final Set<String> TRY_AGAIN = Set.of("RATE_LIMITED", "AUTHORITY_BUSY", "TRADE_HISTORY_OVERFLOW_RESYNCHRONIZE",
            "ACCOUNT_RESYNCHRONIZATION_REQUIRED", "STREAM_ENDED", SILENT);

    private static final ScheduledThreadPoolExecutor WATCHDOG = new ScheduledThreadPoolExecutor(1, r -> {
        Thread thread = new Thread(r, "mrpc-ctrader-stream-watchdog");
        thread.setDaemon(true);
        return thread;
    });

    static {
        WATCHDOG.setRemoveOnCancelPolicy(true);
    }

    private final Supplier<Iterator<StreamEvent>> opener;
    private final Owner owner;
    private final Context.CancellableContext scope = Context.current().withCancellation();
    private final CountDownLatch closed = new CountDownLatch(1);
    private Context.CancellableContext attempt;
    private Iterator<StreamEvent> source;
    private boolean ended;
    private long waitMs = FIRST_WAIT_MS;
    private volatile int reconnects;

    EventStream(Supplier<Iterator<StreamEvent>> opener, Owner owner) {
        this.opener = opener;
        this.owner = owner;
    }

    /** How often the stream had to subscribe again. After each time the event sequence starts again. */
    public int getReconnects() {
        return reconnects;
    }

    @Override
    public Iterator<StreamEvent> iterator() {
        return this;
    }

    /** Waits for the next event. False when the stream was closed. */
    @Override
    public boolean hasNext() {
        while (!ended) {
            if (stopped()) {
                return end();
            }
            ApiException reason = waitForEvent();
            if (reason == null) {
                waitMs = FIRST_WAIT_MS;
                return true;
            }
            attempt.cancel(null);
            source = null;
            if (stopped()) {
                return end();
            }
            if (!canTryAgain(reason)) {
                end();
                throw reason;
            }
            owner.subscribingAgain(reason);
            try {
                if (closed.await(waitMs, TimeUnit.MILLISECONDS)) {
                    return end();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return end();
            }
            waitMs = Math.min(waitMs * 2, LONGEST_WAIT_MS);
            reconnects++;
        }
        return false;
    }

    /** Null when an event is there, else why this subscription is over. */
    private ApiException waitForEvent() {
        AtomicBoolean silent = new AtomicBoolean();
        ScheduledFuture<?> watch = null;
        try {
            if (source == null) {
                // Opened inside its own scope, so that close() and the watchdog can cancel the call.
                attempt = scope.withCancellation();
                Context previous = attempt.attach();
                try {
                    source = opener.get();
                } finally {
                    attempt.detach(previous);
                }
            }
            Context.CancellableContext watched = attempt;
            watch = WATCHDOG.schedule(() -> {
                silent.set(true);
                watched.cancel(null);
            }, owner.silence().toMillis(), TimeUnit.MILLISECONDS);
            if (source.hasNext()) {
                return null;
            }
            return new ApiException("STREAM_ENDED", "STREAM_ENDED: the service ended the stream; subscribing again.", Status.Code.OK, null);
        } catch (StatusRuntimeException e) {
            if (silent.get()) {
                return new ApiException(SILENT, SILENT + ": no event for " + owner.silence().toSeconds() + " seconds; subscribing again.", Status.Code.UNAVAILABLE, e);
            }
            return ApiException.from(e);
        } finally {
            if (watch != null) {
                watch.cancel(false);
            }
        }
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

    @Override
    public StreamEvent next() {
        if (!hasNext()) {
            throw new NoSuchElementException("The stream has ended.");
        }
        return source.next();
    }

    private boolean stopped() {
        return closed.getCount() == 0 || owner.closed() || scope.isCancelled() || Thread.currentThread().isInterrupted();
    }

    private boolean end() {
        ended = true;
        close();
        return false;
    }

    /** Ends the stream. Safe from any thread and more than once. */
    @Override
    public void close() {
        closed.countDown();
        scope.cancel(null);
    }
}
