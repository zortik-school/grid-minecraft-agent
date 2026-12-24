package me.zort.grid.agent.minecraft.counters;

import me.zort.grid.agent.minecraft.counters.resolver.CounterResolverService;
import me.zort.grid.agent.minecraft.counters.writer.CounterWriter;

import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * A service that updates counters at a regular intervals.
 *
 * @author ZorTik
 */
public final class CounterUpdaterService {
    private final CounterWriter writer;
    private final CounterRegistry puller;
    private final CounterResolverService resolverService;
    private final ScheduledExecutorService executor;
    private final Logger logger;

    private boolean running = false;
    private ScheduledFuture<?> task = null;

    /**
     * Creates a new instance of the CounterUpdater.
     *
     * @param executor The executor service to use for scheduling counter updates.
     * @throws IllegalStateException if the initialization fails.
     */
    public CounterUpdaterService(
            CounterWriter writer,
            CounterResolverService resolverService,
            ScheduledExecutorService executor,
            Logger logger
    ) {
        this.puller = new CounterRegistry();
        this.writer = writer;
        this.resolverService = resolverService;
        this.executor = executor;
        this.logger = logger;
    }

    /**
     * Starts the counter updater.
     *
     * @throws IllegalStateException if the counter updater cannot be started.
     */
    public synchronized void start() {
        if (running) {
            throw new IllegalStateException("Counter updater is already running.");
        }

        this.running = true;
        this.task = executor.scheduleAtFixedRate(this::handleTick, 0, 1, TimeUnit.SECONDS);
    }

    /**
     * Stops the counter updater.
     */
    public synchronized void stop() {
        if (task != null) {
            task.cancel(false);
            task = null;
        }

        this.running = false;
    }

    /**
     * Handles the tick event.
     */
    private void handleTick() {
        List<CounterSpec> counters;
        try {
            counters = puller.pullCountersForEvaluation();
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Failed to pull counters for evaluation.", e);
            return;
        }
        for (CounterSpec counter : counters) {
            String key = counter.getKey();
            try {
                resolverService.resolveCounter(counter)
                        .thenAccept(value -> {
                            if (value == null) {
                                logger.log(Level.WARNING, "Counter '" + key + "' resolved to null.");
                                return;
                            }

                            try {
                                writer.writeCounterValue(key, value);
                            } catch (IllegalStateException e) {
                                logger.log(Level.WARNING, "Failed to write counter value for: " + key, e);
                            }
                        })
                        .exceptionally(e -> {
                            logger.log(Level.SEVERE, "Failed to resolve counter: " + key, e);

                            return null;
                        });
            } catch (Exception e) {
                logger.log(Level.SEVERE, "Failed to resolve counter: " + key, e);
            }
        }
    }
}
