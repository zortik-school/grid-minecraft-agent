package me.zort.grid.agent.minecraft.counters.resolver;

import me.zort.grid.agent.minecraft.counters.CounterSpec;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public interface CounterResolver {

    CompletableFuture<Long> resolve(CounterSpec counter);

    static CounterResolver ofResolver(Function<CounterSpec, Long> resolver) {
        return UnwrapCounterResolver.simple(resolver);
    }

    static CounterResolver ofMainThreadResolver(Plugin plugin, Function<CounterSpec, Long> resolver) {
        return MainThreadCounterResolver.simple(plugin, resolver);
    }
}
