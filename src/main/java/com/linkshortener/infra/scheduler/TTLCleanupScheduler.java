package com.linkshortener.infra.scheduler;

import com.linkshortener.core.exception.ValidationException;
import com.linkshortener.core.service.CleanupService;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class TTLCleanupScheduler {

    private final CleanupService cleanupService;
    private final int intervalSeconds;
    private ScheduledExecutorService executor;

    public TTLCleanupScheduler(CleanupService cleanupService, int intervalSeconds) {
        if (intervalSeconds <= 0) {
            throw new ValidationException("Интервал очистки должен быть положительным");
        }
        this.cleanupService = cleanupService;
        this.intervalSeconds = intervalSeconds;
    }

    public void start() {
        executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "ttl-cleanup");
            thread.setDaemon(true);
            return thread;
        });
        executor.scheduleAtFixedRate(this::runCleanup, intervalSeconds, intervalSeconds, TimeUnit.SECONDS);
    }

    private void runCleanup() {
        try {
            int removed = cleanupService.cleanupExpired();
            if (removed > 0) {
                System.out.println("[cleanup] Удалено протухших ссылок: " + removed);
            }
        } catch (RuntimeException e) {
            System.err.println("[cleanup] Ошибка очистки: " + e.getMessage());
        }
    }

    public void stop() {
        if (executor != null) {
            executor.shutdownNow();
        }
    }
}