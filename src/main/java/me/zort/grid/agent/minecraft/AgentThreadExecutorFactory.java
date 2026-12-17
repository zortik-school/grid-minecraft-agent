package me.zort.grid.agent.minecraft;

import lombok.experimental.UtilityClass;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

@UtilityClass
public final class AgentThreadExecutorFactory {

    public static ScheduledExecutorService createHealthCheckExecutor() {
        return Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "agones-health-check");
            t.setDaemon(true);
            return t;
        });
    }

    public static ScheduledExecutorService createCounterUpdaterExecutor() {
        return Executors.newSingleThreadScheduledExecutor(
                daemonThreadFactory("grid-counter-updater")
        );
    }

    public static ExecutorService createCounterTransferExecutor() {
        return Executors.newFixedThreadPool(
                4,
                daemonThreadFactory("grid-counter-transfer")
        );
    }

    private static ThreadFactory daemonThreadFactory(String prefix) {
        AtomicInteger counter = new AtomicInteger(1);
        return r -> {
            Thread t = new Thread(r, prefix + "-" + counter.getAndIncrement());
            t.setDaemon(true);
            return t;
        };
    }
}
