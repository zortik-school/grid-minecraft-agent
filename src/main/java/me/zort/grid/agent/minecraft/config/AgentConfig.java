package me.zort.grid.agent.minecraft.config;

import lombok.Builder;
import lombok.Getter;

import java.time.Duration;

@Getter
public final class AgentConfig {
    private final AgonesConfig agonesConfig;

    @Getter
    @Builder
    public static final class AgonesConfig {
        private AgonesHealthCheckConfig healthCheck;
    }

    @Getter
    @Builder
    public static final class AgonesHealthCheckConfig {
        private Duration period;
    }

    @Builder
    public AgentConfig(AgonesConfig agonesConfig) {
        this.agonesConfig = agonesConfig;
    }
}
