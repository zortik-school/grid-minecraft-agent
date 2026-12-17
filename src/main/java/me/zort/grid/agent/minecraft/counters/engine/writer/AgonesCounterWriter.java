package me.zort.grid.agent.minecraft.counters.engine.writer;

import net.infumia.agones4j.Agones;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Logger;

public class AgonesCounterWriter extends ParallelAsyncCounterWriter {
    private static final long WRITE_TIMEOUT_SECONDS = 5;
    private static final long CAPACITY_STEP = 1000L;

    private final Agones agones;
    private final Map<String, Long> knownCapacities;

    public AgonesCounterWriter(
            Agones agones,
            ExecutorService executor,
            Logger logger
    ) {
        super(executor, logger);
        this.agones = Objects.requireNonNull(agones, "agones");
        this.knownCapacities = new ConcurrentHashMap<>();
    }

    @Override
    protected void writeInternal(String key, long value) {
        long clampedValue = Math.max(0L, value);
        try {
            ensureCapacity(key, clampedValue);

            try {
                agones.setCounterCountFuture(key, clampedValue).get(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                if (!refreshAndResizeIfNeeded(key, clampedValue)) {
                    throw e;
                }

                agones.setCounterCountFuture(key, clampedValue).get(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while writing counter value for key '" + key + "'.", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Failed to write counter value for key '" + key + "'.", e);
        }
    }

    private void ensureCapacity(
            String key,
            long requiredValue
    ) throws InterruptedException, ExecutionException, TimeoutException {
        Long capacity = knownCapacities.get(key);
        if (capacity == null) {
            capacity = fetchCapacity(key);
        }

        if (requiredValue > capacity) {
            resizeCapacity(key, nextCapacity(requiredValue));
        }
    }

    private boolean refreshAndResizeIfNeeded(
            String key,
            long requiredValue
    ) throws InterruptedException, ExecutionException, TimeoutException {
        knownCapacities.remove(key);

        long actualCapacity = fetchCapacity(key);
        if (requiredValue > actualCapacity) {
            resizeCapacity(key, nextCapacity(requiredValue));

            return true;
        }
        return false;
    }

    private long fetchCapacity(
            String key
    ) throws InterruptedException, ExecutionException, TimeoutException {
        long capacity = agones.getCounterFuture(key).get(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS).getCapacity();

        knownCapacities.put(key, capacity);
        return capacity;
    }

    private void resizeCapacity(
            String key,
            long newCapacity
    ) throws InterruptedException, ExecutionException, TimeoutException {
        agones.setCounterCapacityFuture(key, newCapacity).get(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS);

        knownCapacities.put(key, newCapacity);
    }

    private static long nextCapacity(long requiredValue) {
        if (requiredValue >= Long.MAX_VALUE - CAPACITY_STEP) {
            return Long.MAX_VALUE;
        }

        return ((requiredValue + CAPACITY_STEP - 1) / CAPACITY_STEP) * CAPACITY_STEP;
    }
}
