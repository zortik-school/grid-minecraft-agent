package me.zort.grid.agent.minecraft;

import lombok.Getter;
import me.zort.grid.agent.minecraft.config.AgentConfig;
import me.zort.grid.agent.minecraft.config.AgentConfigParser;
import me.zort.grid.agent.minecraft.config.AgentConfigValidationException;
import me.zort.grid.agent.minecraft.counters.resolver.provider.CoreAggregateResolverProvider;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;
import java.util.logging.Level;

public class GridMinecraftAgentPlugin extends JavaPlugin {
    @Getter
    private GridAgent agent;
    @Getter
    private TpsTracker tpsTracker;
    @Getter
    private long startTimeMillis;

    private ScheduledExecutorService healthCheckExecutor;
    private ScheduledExecutorService counterUpdaterExecutor;
    private ExecutorService counterTransferExecutor;

    @Override
    public void onEnable() {
        this.tpsTracker = new TpsTracker();
        this.startTimeMillis = System.currentTimeMillis();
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

        GridAgent agent;
        try {
            agent = GridAgent.builder()
                    .agones(agonesFactory.createAgones())
                    .counterUpdaterExecutor(counterUpdaterExecutor)
                    .counterTransferExecutor(counterTransferExecutor)
                    .logger(getLogger())
                    .plugin(this)
                    .build();
        } catch (Exception e) {
            getLogger().log(Level.SEVERE, "Failed to initialize GridAgent", e);
            Bukkit.getServer().shutdown();
            return;
        }
        agent.getCounterResolverService().getProviderChain().addProvider(new CoreAggregateResolverProvider(this));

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
}
