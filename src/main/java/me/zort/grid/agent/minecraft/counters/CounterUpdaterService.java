package me.zort.grid.agent.minecraft.counters;

import me.zort.grid.agent.minecraft.counters.engine.evaluator.CounterEvaluatorService;
import me.zort.grid.agent.minecraft.counters.engine.puller.CounterPuller;
import me.zort.grid.agent.minecraft.counters.engine.writer.CounterWriter;

import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class CounterUpdaterService {
    private final CounterWriter writer;
    private final CounterPuller puller;
    private final CounterEvaluatorService evaluator;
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
            CounterEvaluatorService evaluator,
            ScheduledExecutorService executor,
            Logger logger
    ) {
        this.puller = new CounterPuller();
        this.writer = writer;
        this.evaluator = evaluator;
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
        try {
            List<CounterSpec> counters = puller.pullCountersForEvaluation();

            for (CounterSpec counter : counters) {
                String key = counter.getKey();
                long evaluatedValue;
                try {
                    evaluatedValue = evaluator.evaluateCounter(counter);
                } catch (IllegalArgumentException e) {
                    logger.log(Level.WARNING, "Failed to evaluate counter: " + key, e);
                    continue;
                }

                try {
                    writer.writeCounterValue(key, evaluatedValue);
                } catch (IllegalStateException e) {
                    logger.log(Level.WARNING, "Failed to write counter value for: " + key, e);
                }
            }
        } catch (Exception e) {
            logger.log(Level.SEVERE, "An error occurred while handling counter update tick.", e);
        }
    }
}
