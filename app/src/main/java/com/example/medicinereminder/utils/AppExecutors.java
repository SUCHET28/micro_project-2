package com.example.medicinereminder.utils;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Provides background and main-thread executors so database work never blocks the UI thread.
 */
public final class AppExecutors {
    private static volatile AppExecutors instance;
    private final ExecutorService diskIO;
    private final Handler mainHandler;

    private AppExecutors() {
        this.diskIO = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public static AppExecutors getInstance() {
        if (instance == null) {
            synchronized (AppExecutors.class) {
                if (instance == null) {
                    instance = new AppExecutors();
                }
            }
        }
        return instance;
    }

    public void executeDiskIO(Runnable task) {
        diskIO.execute(task);
    }

    public void postMain(Runnable task) {
        mainHandler.post(task);
    }
}
