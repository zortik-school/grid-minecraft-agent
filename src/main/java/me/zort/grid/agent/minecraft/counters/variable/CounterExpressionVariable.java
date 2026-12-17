package me.zort.grid.agent.minecraft.counters.variable;

import org.bukkit.plugin.Plugin;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public interface CounterExpressionVariable {

    CompletableFuture<Long> resolveFuture(String variableName);

    static CounterExpressionVariable ofResolver(Function<String, Long> resolver) {
        return UnwrapCounterExpressionVariable.simple(resolver);
    }

    static CounterExpressionVariable ofMainThreadResolver(Plugin plugin, Function<String, Long> resolver) {
        return MainThreadCounterExpressionVariable.simple(plugin, resolver);
    }
}
