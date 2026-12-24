package me.zort.grid.agent.minecraft.counters.resolver;

import me.zort.grid.agent.minecraft.counters.CounterSpec;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public abstract class MainThreadCounterResolver implements CounterResolver {
    private final Plugin plugin;

    public MainThreadCounterResolver(Plugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Creates a new MainThreadCounterExpressionVariable that resolves variables using the provided resolver.
     *
     * @param plugin the plugin instance to use for scheduling tasks
     * @param resolver the function to use for resolving variable values
     * @return a new MainThreadCounterExpressionVariable
     */
    public static MainThreadCounterResolver simple(Plugin plugin, Function<CounterSpec, Long> resolver) {
        return new MainThreadCounterResolver(plugin) {
            @Override
            public long resolveOnMainThread(CounterSpec counter) {
                return resolver.apply(counter);
            }
        };
    }

    public abstract long resolveOnMainThread(CounterSpec counter);

    @Override
    public CompletableFuture<Long> resolve(CounterSpec counter) {
        CompletableFuture<Long> future = new CompletableFuture<>();
        if (Bukkit.isPrimaryThread()) {
            // if already on main thread, we resolve sync
            doResolve(counter, future);
            return future;
        }

        plugin.getServer().getScheduler().runTask(plugin, () -> doResolve(counter, future));
        return future;
    }

    private void doResolve(CounterSpec counter, CompletableFuture<Long> future) {
        try {
            long value = resolveOnMainThread(counter);

            future.complete(value);
        } catch (Exception e) {
            future.completeExceptionally(e);
        }
    }
}
