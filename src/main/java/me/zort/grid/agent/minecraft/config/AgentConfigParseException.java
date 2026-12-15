package me.zort.grid.agent.minecraft.config;

import me.zort.validationlib.exception.RuleValidationException;

public class AgentConfigParseException extends AgentConfigValidationException {

    public AgentConfigParseException(
            RuleValidationException cause
    ) {
        super(String.format("Failed to parse configuration. At path %s: %s", cause.getFailedStep().getPath(), cause.getMessage()));
    }
}
