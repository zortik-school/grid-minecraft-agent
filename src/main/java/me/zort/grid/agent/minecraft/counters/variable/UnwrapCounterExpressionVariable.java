package me.zort.grid.agent.minecraft.counters.variable;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public abstract class UnwrapCounterExpressionVariable implements CounterExpressionVariable {

    /**
     * Creates a new UnwrapCounterExpressionVariable that resolves variables using the provided resolver.
     *
     * @param resolver the function to use for resolving variable values
     * @return a new UnwrapCounterExpressionVariable
     */
    public static UnwrapCounterExpressionVariable simple(Function<String, Long> resolver) {
        return new UnwrapCounterExpressionVariable() {
            @Override
            public long resolve(String variableName) throws Exception {
                return resolver.apply(variableName);
            }
        };
    }

    /**
     * Resolves the value of the variable synchronously.
     *
     * @param variableName the name of the variable to resolve
     * @return the resolved value of the variable
     */
    public abstract long resolve(String variableName) throws Exception;

    @Override
    public CompletableFuture<Long> resolveFuture(String variableName) {
        CompletableFuture<Long> future = new CompletableFuture<>();
        try {
            long value = resolve(variableName);
            future.complete(value);
        } catch (Exception e) {
            future.completeExceptionally(e);
        }
        return future;
    }
}
