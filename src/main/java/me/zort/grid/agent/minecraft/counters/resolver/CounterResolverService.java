package me.zort.grid.agent.minecraft.counters.resolver;

import lombok.Getter;
import me.zort.grid.agent.minecraft.counters.CounterSpec;

import java.util.concurrent.CompletableFuture;

/**
 * A service for resolving counter values.
 *
 * @author ZorTik
 */
public final class CounterResolverService {
    @Getter
    private final CounterResolverProviderChain providerChain;

    public CounterResolverService() {
        this.providerChain = new CounterResolverProviderChain();
    }

    /**
     * Resolve counter current value.
     *
     * @param counter the counter
     * @return A future containing the actual value of the counter.
     * @throws IllegalArgumentException if an invalid counter was provided or was unable to process.
     */
    public CompletableFuture<Long> resolveCounter(CounterSpec counter) {
        if (counter == null) {
            throw new IllegalArgumentException("Counter must not be null.");
        }

        CounterResolver resolver = providerChain.getResolver(counter);
        if (resolver == null) {
            throw new IllegalArgumentException("No resolver found for counter: " + counter.getKey());
        }

        return resolver.resolve(counter);
    }
}
