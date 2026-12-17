package me.zort.grid.agent.minecraft;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

public final class TpsTracker {
    private static final int DEFAULT_SAMPLE_TICKS = 100;

    private final long[] tickTimestamps;
    private int tickIndex = 0;
    private int tickCount = 0;
    private BukkitTask task;

    public TpsTracker() {
        this(DEFAULT_SAMPLE_TICKS);
    }

    public TpsTracker(int sampleTicks) {
        if (sampleTicks < 2) {
            throw new IllegalArgumentException("sampleTicks must be at least 2.");
        }
        this.tickTimestamps = new long[sampleTicks];
    }

    public void start(Plugin plugin) {
        if (task != null) {
            return;
        }
        this.task = Bukkit.getScheduler().runTaskTimer(plugin, this::recordTick, 1L, 1L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void recordTick() {
        tickTimestamps[tickIndex] = System.nanoTime();
        tickIndex = (tickIndex + 1) % tickTimestamps.length;
        if (tickCount < tickTimestamps.length) {
            tickCount++;
        }
    }

    /**
     * Computes the current server TPS (capped at 20).
     * Must be called on the Bukkit main thread.
     *
     * @return the rounded TPS value between 0 and 20
     */
    public long getTps() {
        if (tickCount < 2) {
            return 20L;
        }

        int oldestIndex = (tickCount < tickTimestamps.length) ? 0 : tickIndex;
        int newestIndex = (tickIndex - 1 + tickTimestamps.length) % tickTimestamps.length;
        long elapsedNanos = tickTimestamps[newestIndex] - tickTimestamps[oldestIndex];
        if (elapsedNanos <= 0) {
            return 20L;
        }

        double tps = (tickCount - 1) * 1_000_000_000.0 / elapsedNanos;
        return Math.min(20L, Math.round(tps));
    }
}
