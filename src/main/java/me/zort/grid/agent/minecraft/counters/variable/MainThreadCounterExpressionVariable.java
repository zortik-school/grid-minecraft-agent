package me.zort.grid.agent.minecraft.counters.variable;

import org.bukkit.plugin.Plugin;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public abstract class MainThreadCounterExpressionVariable implements CounterExpressionVariable {
    private final Plugin plugin;

    public MainThreadCounterExpressionVariable(Plugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Creates a new MainThreadCounterExpressionVariable that resolves variables using the provided resolver.
     *
     * @param plugin the plugin instance to use for scheduling tasks
     * @param resolver the function to use for resolving variable values
     * @return a new MainThreadCounterExpressionVariable
     */
    public static MainThreadCounterExpressionVariable simple(Plugin plugin, Function<String, Long> resolver) {
        return new MainThreadCounterExpressionVariable(plugin) {
            @Override
            public long resolve(String variableName) throws Exception {
                return resolver.apply(variableName);
            }
        };
    }

    public abstract long resolve(String variableName) throws Exception;

    @Override
    public CompletableFuture<Long> resolveFuture(String variableName) {
        CompletableFuture<Long> future = new CompletableFuture<>();
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            try {
                long value = resolve(variableName);
                future.complete(value);
            } catch (Exception e) {
                future.completeExceptionally(e);
            }
        });
        return future;
    }
}
