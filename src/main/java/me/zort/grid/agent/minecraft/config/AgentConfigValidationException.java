package me.zort.grid.agent.minecraft.config;

public class AgentConfigValidationException extends RuntimeException {

    public AgentConfigValidationException(String message) {
        super(message);
    }

    public AgentConfigValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
