package me.zort.grid.agent.minecraft.counters.resolver.provider;

import me.zort.grid.agent.minecraft.GridMinecraftAgentPlugin;
import me.zort.grid.agent.minecraft.counters.CounterSpec;
import me.zort.grid.agent.minecraft.counters.resolver.CounterResolver;
import me.zort.grid.agent.minecraft.counters.resolver.CounterResolverProvider;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class CoreAggregateResolverProvider implements CounterResolverProvider {
    private final GridMinecraftAgentPlugin plugin;
    private final Map<String, CounterResolver> resolvers;

    public CoreAggregateResolverProvider(
            GridMinecraftAgentPlugin plugin
    ) {
        this.plugin = plugin;
        this.resolvers = Collections.unmodifiableMap(createCoreResolvers());
    }

    @Override
    public @Nullable CounterResolver getResolver(CounterSpec counterSpec) {
        return resolvers.get(counterSpec.getKey());
    }

    private Map<String, CounterResolver> createCoreResolvers() {
        Map<String, CounterResolver> map = new HashMap<>();
        map.put(
                "server:online_players",
                CounterResolver.ofMainThreadResolver(plugin, v -> (long) Bukkit.getOnlinePlayers().size())
        );
        map.put(
                "server:max_players",
                CounterResolver.ofResolver(v -> (long) Bukkit.getMaxPlayers())
        );
        map.put(
                "server:tps",
                CounterResolver.ofMainThreadResolver(plugin, v -> plugin.getTpsTracker().getTps())
        );
        map.put(
                "server:worlds",
                CounterResolver.ofMainThreadResolver(plugin, v -> (long) Bukkit.getWorlds().size())
        );
        map.put(
                "server:loaded_chunks",
                CounterResolver.ofMainThreadResolver(plugin, v -> {
                    long total = 0;
                    for (World world : Bukkit.getWorlds()) {
                        total += world.getLoadedChunks().length;
                    }
                    return total;
                })
        );
        map.put(
                "server:entities",
                CounterResolver.ofMainThreadResolver(plugin, v -> {
                    long total = 0;
                    for (World world : Bukkit.getWorlds()) {
                        total += world.getEntities().size();
                    }
                    return total;
                })
        );
        map.put(
                "server:memory_used_mb",
                CounterResolver.ofResolver(v -> {
                    Runtime runtime = Runtime.getRuntime();
                    return (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L);
                })
        );
        map.put(
                "server:memory_max_mb",
                CounterResolver.ofResolver(v ->
                        Runtime.getRuntime().maxMemory() / (1024L * 1024L)
                )
        );
        map.put(
                "server:uptime_seconds",
                CounterResolver.ofResolver(v ->
                        (System.currentTimeMillis() - plugin.getStartTimeMillis()) / 1000L
                )
        );
        return map;
    }
}
