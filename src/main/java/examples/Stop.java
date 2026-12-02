package examples;

import pro.mrpc.ctrader.CTraderAccount;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Makes Ctrl+C and SIGTERM as safe as Java allows. Java skips finally blocks when a program is stopped that way, so a shutdown hook does the work:
 * first the warnings, then it interrupts the example, which closes what it bought and disconnects.
 *
 * <p>After Ctrl+C there is time: the hook waits for the example. After SIGTERM there is not (Docker kills 10 seconds after "stop"): then the example
 * sends its close, and the hook disconnects when the close is answered, or 2 seconds after it was sent. Never at the same time: a Disconnect can
 * overtake a close that waits behind another trade, and then the service refuses the close. It is over after about 4 seconds. What is still open
 * then is in the warnings.
 *
 * <p>Nothing can be done when the window is closed on Windows: Windows ends Java at once, before any hook runs. The same is true for "kill -9" and
 * the Task Manager.
 */
public final class Stop extends RuntimeException {

    private static final long serialVersionUID = 1L;
    private static final long LIMIT_MS = 4_000;
    private static final long CLOSE_HEAD_START_MS = 2_000;
    private static final long LATEST_CLOSE_MS = 3_000;
    private static final Object GATE = new Object();
    private static volatile boolean requested;
    private static volatile boolean ctrlC;
    private static volatile boolean waitingForInput;
    private static volatile Supplier<String> open;
    private static volatile CountDownLatch closeSent = new CountDownLatch(1);
    private static volatile CountDownLatch closeAnswered = new CountDownLatch(1);
    private static volatile long closeSentAt;

    private Stop() {
        super("Stopped.");
    }

    /** Runs an example and disconnects. */
    public static void guard(CTraderAccount account, Runnable work) {
        requested = ctrlC = false;
        try {
            // Java does not tell a hook why it runs. Only this tells Ctrl+C from SIGTERM.
            sun.misc.Signal.handle(new sun.misc.Signal("INT"), signal -> {
                ctrlC = true;
                System.exit(130);
            });
        } catch (RuntimeException | LinkageError e) {
            // not available here: Ctrl+C then gets the short way too
        }
        closeSent = new CountDownLatch(1);
        closeAnswered = new CountDownLatch(1);
        Thread example = Thread.currentThread();
        CountDownLatch done = new CountDownLatch(1);
        Thread hook = new Thread(() -> stop(account, example, done));
        Runtime.getRuntime().addShutdownHook(hook);
        try {
            work.run();
        } finally {
            SignIn.disconnect(account);
            done.countDown();
            try {
                Runtime.getRuntime().removeShutdownHook(hook);
            } catch (IllegalStateException e) {
                // the hook is running already
            }
        }
    }

    private static void stop(CTraderAccount account, Thread example, CountDownLatch done) {
        long until = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(LIMIT_MS);
        requested = true;
        System.out.println("Stopping...");
        Supplier<String> position = open;
        if (position != null) {
            warn(position.get() + ", unless \"closed\" follows. Check your account.");
        }
        if (!account.getConnectionIds().isEmpty()) {
            warn("the connection may still be open and cost money, unless \"disconnected\" follows.");
        }
        synchronized (GATE) {
            if (closeSent.getCount() > 0) {
                example.interrupt();
            }
        }
        try {
            if (ctrlC && !waitingForInput) {
                if (done.await(100, TimeUnit.SECONDS)) {
                    return;
                }
            } else if (position != null && !waitingForInput && letTheCloseGoFirst(done, until)) {
                return; // the example has closed, disconnected and said so
            }
        } catch (InterruptedException e) {
            // disconnect now
        }
        Thread disconnect = new Thread(() -> {
            if (account.disconnectAll().isEmpty()) {
                System.out.println("disconnected");
            }
        });
        disconnect.setDaemon(true);
        disconnect.start();
        waitFor(disconnect, Math.max(until, System.nanoTime() + TimeUnit.SECONDS.toNanos(1)));
    }

    /** Waits until the close is answered, or 2 seconds after it was sent. True when the example is done with everything. */
    private static boolean letTheCloseGoFirst(CountDownLatch done, long until) throws InterruptedException {
        long stopped = System.nanoTime();
        while (closeSent.getCount() > 0) {
            if (done.await(20, TimeUnit.MILLISECONDS)) {
                return true;
            }
            if (System.nanoTime() - stopped > TimeUnit.MILLISECONDS.toNanos(LATEST_CLOSE_MS)) {
                return false; // there is nothing to close yet, and no time left to wait for it
            }
        }
        long latest = closeSentAt + TimeUnit.MILLISECONDS.toNanos(CLOSE_HEAD_START_MS);
        while (closeAnswered.getCount() > 0 && System.nanoTime() < latest) {
            if (done.await(20, TimeUnit.MILLISECONDS)) {
                return true;
            }
        }
        return done.await(500, TimeUnit.MILLISECONDS); // answered: the example only has to look whether the position is gone, and disconnect
    }

    private static void waitFor(Thread thread, long until) {
        try {
            thread.join(Math.max(1, TimeUnit.NANOSECONDS.toMillis(until - System.nanoTime())));
        } catch (InterruptedException e) {
            // the time is over
        }
    }

    /** What the hook warns about, or null when nothing can be open. */
    public static void mayBeOpen(Supplier<String> what) {
        open = what;
    }

    /** The close is being sent now. From here on the hook does not interrupt the example: that would cancel a close that still waits. */
    public static void closeIsGoingOut() {
        synchronized (GATE) {
            Thread.interrupted();
            closeSentAt = System.nanoTime();
            closeSent.countDown();
        }
    }

    /** The close has an answer, or it is clear that there will be none. */
    public static void closeIsAnswered() {
        closeAnswered.countDown();
    }

    /** Ends the example here if it was told to stop. Call it before anything that costs money. */
    public static void check() {
        if (requested || Thread.currentThread().isInterrupted()) {
            throw new Stop();
        }
    }

    /** From here on the example cleans up and is not stopped any more. */
    public static void finishTheJob() {
        Thread.interrupted();
    }

    /** Prints a warning. When the output is gone (a closed pipe, as in "program | head"), it goes to the error output too. */
    public static void warn(String text) {
        System.out.println("WARNING: " + text);
        if (System.out.checkError()) {
            System.err.println("WARNING: " + text);
        }
    }

    static void waitingForInput(boolean waiting) {
        waitingForInput = waiting;
    }
}
