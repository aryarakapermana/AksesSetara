package com.aksessetara.util;

import javafx.application.Platform;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Executes blocking or asynchronous tasks off the JavaFX Application Thread
 * and marshals UI updates back onto it via Platform.runLater.
 */
public final class AsyncUiRunner {

    private static final ExecutorService BACKGROUND_EXECUTOR = Executors.newCachedThreadPool(runnable -> {
        Thread thread = new Thread(runnable, "aksessetara-worker");
        thread.setDaemon(true);
        return thread;
    });

    private AsyncUiRunner() {
    }

    public static <T> CompletableFuture<T> supplyAsync(Supplier<T> task) {
        return CompletableFuture.supplyAsync(task, BACKGROUND_EXECUTOR);
    }

    public static <T> void runAsync(Supplier<T> backgroundTask,
                                    Consumer<T> onSuccessUi,
                                    Consumer<Throwable> onErrorUi) {
        CompletableFuture.supplyAsync(backgroundTask, BACKGROUND_EXECUTOR)
                .whenComplete((result, error) -> runOnUi(() -> {
                    if (error != null) {
                        Throwable cause = error.getCause() != null ? error.getCause() : error;
                        if (onErrorUi != null) {
                            onErrorUi.accept(cause);
                        }
                    } else if (onSuccessUi != null) {
                        onSuccessUi.accept(result);
                    }
                }));
    }

    public static void runOnUi(Runnable action) {
        if (action == null) {
            return;
        }
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }
}
