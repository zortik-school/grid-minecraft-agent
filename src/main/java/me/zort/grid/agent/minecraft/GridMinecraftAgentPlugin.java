package me.zort.grid.agent.minecraft;

import me.zort.grid.agent.minecraft.config.AgentConfig;
import me.zort.grid.agent.minecraft.config.AgentConfigParser;
import me.zort.grid.agent.minecraft.config.AgentConfigValidationException;
import me.zort.grid.agent.minecraft.counters.engine.evaluator.CounterEvaluatorService;
import me.zort.grid.agent.minecraft.counters.variable.CounterExpressionVariable;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;
import java.util.logging.Level;

public class GridMinecraftAgentPlugin extends JavaPlugin {
    private GridAgent agent;
    private TpsTracker tpsTracker;
    private long startTimeMillis;

    private ScheduledExecutorService healthCheckExecutor;
    private ScheduledExecutorService counterUpdaterExecutor;
    private ExecutorService counterTransferExecutor;

    @Override
    public void onEnable() {
        this.startTimeMillis = System.currentTimeMillis();
        this.tpsTracker = new TpsTracker();
        saveDefaultConfig();

        AgentConfig agentConfig;
        try {
            agentConfig = AgentConfigParser.parse(getConfig());
        } catch (AgentConfigValidationException e) {
            getLogger().log(Level.SEVERE, "Failed to parse configuration", e);
            Bukkit.getServer().shutdown();
            return;
        }

        this.healthCheckExecutor =
                AgentThreadExecutorFactory.createHealthCheckExecutor();
        this.counterUpdaterExecutor =
                AgentThreadExecutorFactory.createCounterUpdaterExecutor();
        this.counterTransferExecutor =
                AgentThreadExecutorFactory.createCounterTransferExecutor();

        AgonesFactory agonesFactory = new AgonesFactory(agentConfig, healthCheckExecutor);

        GridAgent agent = GridAgent.builder()
                .agones(agonesFactory.createAgones())
                .counterUpdaterExecutor(counterUpdaterExecutor)
                .counterTransferExecutor(counterTransferExecutor)
                .logger(getLogger())
                .plugin(this)
                .build();
        registerDefaultVariables(agent.getCounterEvaluatorService());

        GridAgent.StartupResult startupResult = agent.startup();
        if (startupResult.isSuccessful()) {
            this.agent = agent;
            this.tpsTracker.start(this);

            // Schedule the load hook to run on server load
            Bukkit.getScheduler().runTask(this, startupResult.getOnLoadHook());
        } else {
            getLogger().severe("Agent startup failed. Shutting down the server.");
            Bukkit.getServer().shutdown();
        }
    }

    @Override
    public void onDisable() {
        if (this.tpsTracker != null) {
            this.tpsTracker.stop();
        }
        if (this.agent != null) {
            this.agent.shutdown();
        }

        getLogger().info("Shutting down executors...");

        if (this.healthCheckExecutor != null && !this.healthCheckExecutor.isShutdown()) {
            this.healthCheckExecutor.shutdownNow();
        }
        if (this.counterUpdaterExecutor != null && !this.counterUpdaterExecutor.isShutdown()) {
            this.counterUpdaterExecutor.shutdownNow();
        }
        if (this.counterTransferExecutor != null && !this.counterTransferExecutor.isShutdown()) {
            this.counterTransferExecutor.shutdownNow();
        }
    }

    private void registerDefaultVariables(CounterEvaluatorService counterEvaluatorService) {
        counterEvaluatorService.registerVariable(
                "server.online_players",
                CounterExpressionVariable.ofMainThreadResolver(this, v -> (long) Bukkit.getOnlinePlayers().size())
        );
        counterEvaluatorService.registerVariable(
                "server.max_players",
                CounterExpressionVariable.ofResolver(v -> (long) Bukkit.getMaxPlayers())
        );
        counterEvaluatorService.registerVariable(
                "server.tps",
                CounterExpressionVariable.ofMainThreadResolver(this, v -> tpsTracker.getTps())
        );
        counterEvaluatorService.registerVariable(
                "server.worlds",
                CounterExpressionVariable.ofMainThreadResolver(this, v -> (long) Bukkit.getWorlds().size())
        );
        counterEvaluatorService.registerVariable(
                "server.loaded_chunks",
                CounterExpressionVariable.ofMainThreadResolver(this, v -> {
                    long total = 0;
                    for (World world : Bukkit.getWorlds()) {
                        total += world.getLoadedChunks().length;
                    }
                    return total;
                })
        );
        counterEvaluatorService.registerVariable(
                "server.entities",
                CounterExpressionVariable.ofMainThreadResolver(this, v -> {
                    long total = 0;
                    for (World world : Bukkit.getWorlds()) {
                        total += world.getEntities().size();
                    }
                    return total;
                })
        );
        counterEvaluatorService.registerVariable(
                "server.memory.used_mb",
                CounterExpressionVariable.ofResolver(v -> {
                    Runtime runtime = Runtime.getRuntime();
                    return (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L);
                })
        );
        counterEvaluatorService.registerVariable(
                "server.memory.max_mb",
                CounterExpressionVariable.ofResolver(v ->
                        Runtime.getRuntime().maxMemory() / (1024L * 1024L)
                )
        );
        counterEvaluatorService.registerVariable(
                "server.uptime_seconds",
                CounterExpressionVariable.ofResolver(v ->
                        (System.currentTimeMillis() - startTimeMillis) / 1000L
                )
        );
    }
}
