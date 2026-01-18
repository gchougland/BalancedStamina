package com.hexvane.balancedstamina;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.util.Config;

public class BalancedStaminaPlugin extends JavaPlugin {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private final Config<BalancedStaminaConfig> config;

    public BalancedStaminaPlugin(JavaPluginInit init) {
        super(init);
        this.config = this.withConfig("BalancedStamina", BalancedStaminaConfig.CODEC);
        LOGGER.atInfo().log("Hello from %s version %s", this.getName(), this.getManifest().getVersion().toString());
    }

    @Override
    protected void setup() {
        // Don't register system here - wait until start() when component types are available
    }

    @Override
    protected void start() {
        this.getEntityStoreRegistry().registerSystem(new BalancedStaminaSystem(this));
        // Ensure config is saved (creates default config file if it doesn't exist)
        this.config.save();
    }

    public Config<BalancedStaminaConfig> getConfig() {
        return this.config;
    }
}
