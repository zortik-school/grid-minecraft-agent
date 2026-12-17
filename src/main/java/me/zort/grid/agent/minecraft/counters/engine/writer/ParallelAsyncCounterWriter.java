package me.zort.grid.agent.minecraft.counters.engine.writer;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

public abstract class ParallelAsyncCounterWriter implements CounterWriter {
    private final ExecutorService executor;
    private final Logger logger;

    private final Set<String> activeWrites;

    public ParallelAsyncCounterWriter(ExecutorService executor, Logger logger) {
        this.executor = Objects.requireNonNull(executor, "executor");
        this.logger = logger;
        this.activeWrites = ConcurrentHashMap.newKeySet();
    }

    // actual counter write
    protected abstract void writeInternal(String key, long value);

    @Override
    public void writeCounterValue(String key, long value) {
        Objects.requireNonNull(key, "key");

        if (!activeWrites.add(key)) {
            throw new IllegalStateException("Write operation for counter '" + key + "' is already in progress.");
        }

        try {
            executor.execute(() -> {
                try {
                    writeInternal(key, value);
                } catch (Exception e) {
                    logger.log(Level.SEVERE, "Failed to perform counter value write for key '" + key + "'.", e);
                } finally {
                    activeWrites.remove(key);
                }
            });
        } catch (RejectedExecutionException e) {
            activeWrites.remove(key);
            throw new IllegalStateException("Failed to schedule write for counter '" + key + "'.", e);
        } catch (RuntimeException e) {
            activeWrites.remove(key);
            throw e;
        }
    }
}
