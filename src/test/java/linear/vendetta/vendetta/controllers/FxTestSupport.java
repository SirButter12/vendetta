package linear.vendetta.vendetta.controllers;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import javafx.application.Platform;

/**
 * Starts the JavaFX toolkit once for all controller tests and runs code on the FX thread.
 *
 * Every JavaFX node must be created and touched on the FX thread, so the tests wrap
 * their work in {@link #fx(Callable)} / {@link #fx(Runnable)}.
 *
 * @author Vendetta team
 */
final class FxTestSupport {

    private static boolean started;

    private FxTestSupport() {
    }

    /** Starts the toolkit (only the first time it is called). */
    static synchronized void startToolkit() {
        if (started) {
            return;
        }
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException alreadyRunning) {
            // another test class already started it
        }
        Platform.setImplicitExit(false);
        started = true;
    }

    /** Runs the code on the FX thread, waits for it and returns its result. */
    static <T> T fx(Callable<T> code) {
        CompletableFuture<T> future = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                future.complete(code.call());
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        });
        try {
            return future.get(10, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException re) {
                throw re;
            }
            if (cause instanceof Error err) {
                throw err;
            }
            throw new RuntimeException(cause);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /** Runs the code on the FX thread and waits for it. */
    static void fx(Runnable code) {
        fx(() -> {
            code.run();
            return null;
        });
    }

    /** Waits until everything already queued with Platform.runLater has run. */
    static void waitForFx() {
        fx(() -> { });
    }
}
