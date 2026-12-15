package me.zort.grid.agent.minecraft;

import me.zort.grid.agent.minecraft.config.AgentConfig;
import me.zort.grid.agent.minecraft.config.AgentConfigParser;
import me.zort.grid.agent.minecraft.config.AgentConfigValidationException;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.logging.Level;

public class GridMinecraftAgentPlugin extends JavaPlugin {
    private GridAgent agent;
    private ScheduledExecutorService healthCheckExecutor;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        AgentConfig agentConfig;
        try {
            agentConfig = AgentConfigParser.parse(getConfig());
        } catch (AgentConfigValidationException e) {
            getLogger().log(Level.SEVERE, "Failed to parse configuration", e);
            Bukkit.getServer().shutdown();
            return;
        }

        this.healthCheckExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "agones-health-check");
            t.setDaemon(true);
            return t;
        });

        AgonesFactory agonesFactory = new AgonesFactory(agentConfig, healthCheckExecutor);

        GridAgent agent = new GridAgent(agonesFactory.createAgones(), getLogger());

        GridAgent.StartupResult startupResult = this.agent.startup();
        if (startupResult.isSuccessful()) {
            this.agent = agent;

            // Schedule the load hook to run on server load
            Bukkit.getScheduler().runTask(this, startupResult.getOnLoadHook());
        } else {
            getLogger().severe("Agent startup failed. Shutting down the server.");
            Bukkit.getServer().shutdown();
        }
    }

    @Override
    public void onDisable() {
        if (this.agent != null) {
            this.agent.shutdown();
        }
        if (this.healthCheckExecutor != null && !this.healthCheckExecutor.isShutdown()) {
            this.healthCheckExecutor.shutdownNow();
        }
    }
}
