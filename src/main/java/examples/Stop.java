package examples;

import pro.mrpc.ctrader.CTraderAccount;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Makes Ctrl+C and SIGTERM as safe as Java allows. Java skips finally blocks when a program is stopped that way, so a shutdown hook does the work:
 * first the warnings, then it interrupts the example, which closes what it bought and disconnects.
 *
 * <p>After Ctrl+C there is time: the hook waits for the example. After SIGTERM there is not (Docker kills 10 seconds after "stop"): then the hook
 * disconnects at the same time as the example closes, and is done after 4 seconds. What is still open then is in the warnings.
 *
 * <p>Nothing can be done when the window is closed on Windows: Windows ends Java at once, before any hook runs. The same is true for "kill -9" and
 * the Task Manager.
 */
public final class Stop extends RuntimeException {

    private static final long serialVersionUID = 1L;
    private static final long LIMIT_MS = 4_000;
    private static volatile boolean requested;
    private static volatile boolean ctrlC;
    private static volatile boolean waitingForInput;
    private static volatile Supplier<String> open;
    private static volatile CountDownLatch closeSent = new CountDownLatch(1);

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
        example.interrupt();
        Thread disconnect = new Thread(() -> {
            try {
                // A close needs the connection: let it go out first, but do not wait for its answer.
                if (position != null && closeSent.await(1500, TimeUnit.MILLISECONDS)) {
                    Thread.sleep(700);
                }
            } catch (InterruptedException e) {
                // disconnect now
            }
            if (account.disconnectAll().isEmpty()) {
                System.out.println("disconnected");
            }
        });
        disconnect.setDaemon(true);
        if (ctrlC && !waitingForInput) {
            try {
                if (done.await(100, TimeUnit.SECONDS)) {
                    return;
                }
            } catch (InterruptedException e) {
                // go on
            }
            until = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
        }
        if (position == null || waitingForInput) {
            disconnect.start();
            waitFor(disconnect, until);
            return;
        }
        // Normally the example is done at once: it closes, disconnects and says so. Only when it is slow the disconnect does not wait for it.
        try {
            if (done.await(2_000, TimeUnit.MILLISECONDS)) {
                return;
            }
        } catch (InterruptedException e) {
            // go on
        }
        disconnect.start();
        waitFor(disconnect, until);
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

    /** The close is being sent now. */
    public static void closeIsGoingOut() {
        closeSent.countDown();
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
