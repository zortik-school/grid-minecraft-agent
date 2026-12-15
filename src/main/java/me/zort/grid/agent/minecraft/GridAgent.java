package me.zort.grid.agent.minecraft;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.infumia.agones4j.Agones;
import org.bukkit.Bukkit;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * A main agent orchestrator class.
 *
 * @author ZorTik
 */
public final class GridAgent {
    private final Agones agones;
    private final Logger logger;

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

    public GridAgent(Agones agones, Logger logger) {
        this.agones = agones;
        this.logger = logger;
    }

    /**
     * Handles the startup of the agent.
     * If the startup was unsuccessful, the server should be shut down immediately.
     *
     * @return A {@link StartupResult} indicating whether the startup was successful and a hook to run on load.
     */
    public StartupResult startup() {
        if (!agones.canHealthCheck()) {
            logger.severe("Agones cannot health check.");
            return StartupResult.failure();
        }

        started = true;

        return new StartupResult(true, this::handleLoad);
    }

    private void handleLoad() {
        if (loaded) {
            logger.warning("Agent load called multiple times. This is a forbidden operation.");
            return;
        }

        agones.startHealthChecking();
        logger.info("Health checking started.");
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
    public synchronized void shutdown() {
        if (!started) {
            return;
        }
        started = false;

        logger.info("Shutting down the agent.");
        try {
            if (loaded) {
                loaded = false;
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
        Bukkit.shutdown();
    }
}
