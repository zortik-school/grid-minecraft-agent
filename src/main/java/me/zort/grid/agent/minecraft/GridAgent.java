package me.zort.grid.agent.minecraft;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.infumia.agones4j.Agones;
import org.bukkit.Bukkit;

import java.util.logging.Logger;

/**
 * A main agent orchestrator class.
 *
 * @author ZorTik
 */
public final class GridAgent {
    private final Agones agones;
    private final Logger logger;

    private boolean started = false;
    private boolean loaded = false;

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

        logger.info("Agent startup successful.");
        return new StartupResult(true, this::handleLoad);
    }

    private void handleLoad() {
        if (loaded) {
            logger.warning("Agent load called multiple times. This is a forbidden operation.");
            return;
        }

        logger.info("Health checking started.");
        agones.startHealthChecking();

        loaded = true;
    }

    /**
     * Handles the shutdown of the agent.
     * Should be called only if the startup was successful.
     */
    public void shutdown() {
        if (!started) {
            logger.warning("Agent shutdown called without a successful startup.");
            return;
        }

        logger.info("Shutting down the agent.");
        if (loaded) {
            agones.stopHealthChecking();
        }
        agones.shutdown();

        // If the server is not already shutting down, a shutdown of an agent
        // should trigger a shutdown of the server as well.
        Bukkit.shutdown();
    }
}
