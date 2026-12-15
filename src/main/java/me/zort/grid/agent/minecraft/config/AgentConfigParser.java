package me.zort.grid.agent.minecraft.config;

import lombok.experimental.UtilityClass;
import me.zort.validationlib.ConfigValidator;
import me.zort.validationlib.Model;
import me.zort.validationlib.exception.RuleValidationException;
import me.zort.validationlib.rule.Rule;
import org.bukkit.configuration.ConfigurationSection;

import java.time.Duration;
import java.time.format.DateTimeParseException;

@UtilityClass
public final class AgentConfigParser {
    private static final Model CONFIG_MODEL = Model.builder()
            .path("agones.health-check.period", Rule.required(), Rule.string())
            .build();

    /**
     * Creates a new instance of {@link AgentConfig} by parsing the provided configuration section.
     *
     * @param config The configuration section to parse.
     * @throws AgentConfigValidationException If the configuration section is invalid or missing required fields.
     */
    public static AgentConfig parse(ConfigurationSection config) {
        ConfigValidator validator = ConfigValidator.create();

        try {
            validator.validate(config, CONFIG_MODEL);
        } catch (RuleValidationException e) {
            throw new AgentConfigParseException(e);
        }

        return AgentConfig.builder()
                .agonesConfig(AgentConfig.AgonesConfig.builder()
                        .healthCheck(AgentConfig.AgonesHealthCheckConfig.builder()
                                .period(parseDuration(config, "agones.health-check.period"))
                                .build())
                        .build())
                .build();
    }

    private static Duration parseDuration(ConfigurationSection section, String path) {
        String value = section.getString(path);
        try {
            return Duration.parse(value);
        } catch (DateTimeParseException e) {
            throw new AgentConfigValidationException(String.format("Invalid duration format for '%s': %s", path, value), e);
        }
    }
}
