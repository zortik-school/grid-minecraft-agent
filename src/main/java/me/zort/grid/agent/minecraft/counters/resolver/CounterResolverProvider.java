package me.zort.grid.agent.minecraft.counters.resolver;

import me.zort.grid.agent.minecraft.counters.CounterSpec;
import org.jetbrains.annotations.Nullable;

public interface CounterResolverProvider {

    /**
     * Returns a CounterResolver for the given CounterSpec.
     *
     * @param counterSpec the CounterSpec for which to get a resolver
     * @return a CounterResolver for the given CounterSpec, or null if no resolver is available
     */
    @Nullable
    CounterResolver getResolver(CounterSpec counterSpec);
}
