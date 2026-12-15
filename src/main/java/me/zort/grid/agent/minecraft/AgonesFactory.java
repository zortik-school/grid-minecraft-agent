package me.zort.grid.agent.minecraft;

import me.zort.grid.agent.minecraft.config.AgentConfig;
import net.infumia.agones4j.Agones;

import java.time.Duration;
import java.util.concurrent.ScheduledExecutorService;

public final class AgonesFactory {
    private final AgentConfig agentConfig;
    private final ScheduledExecutorService healthCheckExecutor;

    public AgonesFactory(AgentConfig agentConfig, ScheduledExecutorService healthCheckExecutor) {
        this.agentConfig = agentConfig;
        this.healthCheckExecutor = healthCheckExecutor;
    }

    /**
     * Creates an Agones instance for agent.
     *
     * @return An configured Agones instance.
     */
    public Agones createAgones() {
        return Agones.builder()
                .withHealthCheck(
                        Duration.ZERO,
                        agentConfig.getAgonesConfig().getHealthCheck().getPeriod()
                )
                .withHealthCheckExecutor(
                        healthCheckExecutor
                )
                .build();
    }
}
