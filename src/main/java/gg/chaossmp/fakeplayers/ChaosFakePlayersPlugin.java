package gg.chaossmp.fakeplayers;

import org.bukkit.plugin.java.JavaPlugin;

public final class ChaosFakePlayersPlugin extends JavaPlugin {

    private PluginConfig pluginConfig;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        pluginConfig = new PluginConfig(this);
        pluginConfig.load();

        getLogger().info("--------------------------------");
        getLogger().info("ChaosFakePlayers включен!");
        getLogger().info("Версия: " + getPluginMeta().getVersion());
        getLogger().info("Платформа: LeafMC / Paper API");
        getLogger().info("--------------------------------");
    }

    @Override
    public void onDisable() {
        getLogger().info("ChaosFakePlayers выключен.");
    }

    public PluginConfig getPluginConfig() {
        return pluginConfig;
    }

    public void reloadPlugin() {
        reloadConfig();

        if (pluginConfig == null) {
            pluginConfig = new PluginConfig(this);
        }

        pluginConfig.load();

        getLogger().info("Конфигурация успешно перезагружена.");
    }
}
