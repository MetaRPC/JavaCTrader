package examples;

import pro.mrpc.ctrader.CTraderAccount;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Makes Ctrl+C and SIGTERM safe. Java skips finally blocks when a program is stopped that way. So a shutdown hook interrupts the example and
 * waits until it has cleaned up; if that takes too long, the hook disconnects itself.
 */
public final class Stop extends RuntimeException {

    private static final long serialVersionUID = 1L;
    private static volatile boolean requested;
    private static volatile boolean waitingForInput;

    private Stop() {
        super("Stopped.");
    }

    /** Runs an example and always disconnects. */
    public static void guard(CTraderAccount account, Runnable work) {
        requested = false;
        Thread example = Thread.currentThread();
        CountDownLatch done = new CountDownLatch(1);
        Thread hook = new Thread(() -> {
            requested = true;
            System.out.println("Stopping...");
            example.interrupt();
            try {
                if (waitingForInput || !done.await(100, TimeUnit.SECONDS)) {
                    SignIn.disconnect(account);
                }
            } catch (InterruptedException e) {
                SignIn.disconnect(account);
            }
        });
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
