package me.zort.grid.agent.minecraft.counters.resolver;

import me.zort.grid.agent.minecraft.counters.CounterSpec;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public abstract class UnwrapCounterResolver implements CounterResolver {

    /**
     * Creates a new UnwrapCounterExpressionVariable that resolves variables using the provided resolver.
     *
     * @param resolver the function to use for resolving variable values
     * @return a new UnwrapCounterExpressionVariable
     */
    public static UnwrapCounterResolver simple(Function<CounterSpec, Long> resolver) {
        return new UnwrapCounterResolver() {
            @Override
            public long resolveUnwrapped(CounterSpec counter) throws Exception {
                return resolver.apply(counter);
            }
        };
    }

    /**
     * Resolves the value of the variable synchronously.
     *
     * @param counter the counter to resolve
     * @return the resolved value of the variable
     */
    public abstract long resolveUnwrapped(CounterSpec counter) throws Exception;

    @Override
    public CompletableFuture<Long> resolve(CounterSpec counter) {
        CompletableFuture<Long> future = new CompletableFuture<>();
        try {
            long value = resolveUnwrapped(counter);
            future.complete(value);
        } catch (Exception e) {
            future.completeExceptionally(e);
        }
        return future;
    }
}
