package me.zort.grid.agent.minecraft;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import me.zort.grid.agent.minecraft.counters.writer.AgonesCounterWriter;
import me.zort.grid.agent.minecraft.counters.resolver.CounterResolverService;
import me.zort.grid.agent.minecraft.counters.CounterUpdaterService;
import net.infumia.agones4j.Agones;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * A main agent orchestrator class.
 *
 * @author ZorTik
 */
public final class GridAgent {
    private final Plugin plugin;
    private final Agones agones;
    private final Logger logger;
    private final CounterUpdaterService counterUpdaterService;
    @Getter
    private final CounterResolverService counterResolverService;

    private volatile boolean started = false;
    private volatile boolean loaded = false;

    @Getter
    @AllArgsConstructor(access = AccessLevel.PRIVATE)
    public static class StartupResult {
        private final boolean successful;
        private final Runnable onLoadHook;

        private static StartupResult failure() {
            return new StartupResult(false, () -> {});
        }
    }

    /**
     * Creates a new instance of the GridAgent.
     *
     * @param plugin the plugin instance
     * @param agones the Agones instance
     * @param logger the logger instance
     * @param counterUpdaterExecutor the executor service for counter updates
     * @param counterTransferExecutor the executor service for counter transfers
     * @throws IllegalStateException if the initialization fails
     */
    @Builder
    public GridAgent(
            Plugin plugin,
            Agones agones,
            Logger logger,
            ScheduledExecutorService counterUpdaterExecutor,
            ExecutorService counterTransferExecutor
    ) {
        this.plugin = plugin;
        this.agones = agones;
        this.logger = logger;
        this.counterResolverService = new CounterResolverService();
        this.counterUpdaterService = new CounterUpdaterService(
                new AgonesCounterWriter(agones, counterTransferExecutor, logger),
                counterResolverService,
                counterUpdaterExecutor,
                logger
        );
    }

    /**
     * Handles the startup of the agent.
     * If the startup was unsuccessful, the server should be shut down immediately.
     *
     * @return A {@link StartupResult} indicating whether the startup was successful and a hook to run on load.
     */
    synchronized StartupResult startup() {
        if (!agones.canHealthCheck()) {
            logger.severe("Agones cannot health check.");
            return StartupResult.failure();
        }

        started = true;

        return new StartupResult(true, this::handleLoad);
    }

    private synchronized void handleLoad() {
        if (!started) {
            return;
        }
        if (loaded) {
            logger.warning("Agent load called multiple times. This is a forbidden operation.");
            return;
        }

        agones.startHealthChecking();
        logger.info("Health checking started.");
        counterUpdaterService.start();
        loaded = true;

        agones.readyFuture().whenComplete((ignored, throwable) -> {
            if (throwable != null) {
                logger.log(Level.SEVERE, "Failed to mark server as ready. Shutting down.", throwable);
                shutdown();
            } else {
                logger.info("Server marked as ready.");
            }
        });
    }

    /**
     * Handles the shutdown of the agent.
     * Should be called only if the startup was successful.
     */
    synchronized void shutdown() {
        if (!started) {
            return;
        }
        started = false;

        logger.info("Shutting down the agent.");
        try {
            if (loaded) {
                loaded = false;
                counterUpdaterService.stop();
                agones.stopHealthChecking();
            }
        } catch (Exception e) {
            logger.log(Level.WARNING, "Failed to stop health checking.", e);
        }

        try {
            agones.shutdown();
        } catch (Exception e) {
            logger.log(Level.WARNING, "Failed to send shutdown signal to Agones.", e);
        }

        // If the server is not already shutting down, a shutdown of an agent
        // should trigger a shutdown of the server as well.
        Runnable shutdownHook = Bukkit::shutdown;
        if (Bukkit.isPrimaryThread()) {
            shutdownHook.run();
        } else {
            if (!plugin.isEnabled()) {
                logger.warning("Plugin is disabled and shutdown was called outside of main thread. " +
                        "Skipping shutdown hook.");
                return;
            }

            Bukkit.getScheduler().runTask(plugin, shutdownHook);
        }
    }
}
