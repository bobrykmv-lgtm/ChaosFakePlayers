package gg.chaossmp.fakeplayers;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

public final class PluginConfig {

    private final ChaosFakePlayersPlugin plugin;

    private int minBots;
    private int maxBots;

    private int sessionMinMinutes;
    private int sessionMaxMinutes;

    private int brainInterval;
    private int chatInterval;

    private int searchRadius;
    private int playerSearchRadius;

    private boolean countInOnline;
    private boolean showInTab;
    private boolean enableChat;
    private boolean enablePvp;
    private boolean enableTrading;
    private boolean enableBuilding;
    private boolean enableMining;

    private List<String> botNames;

    public PluginConfig(ChaosFakePlayersPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        FileConfiguration config = plugin.getConfig();

        minBots = clamp(config.getInt("general.min-bots", 6), 0, 100);
        maxBots = clamp(config.getInt("general.max-bots", 18), minBots, 100);

        sessionMinMinutes = clamp(
                config.getInt("sessions.min-minutes", 20), 1, 1440
        );

        sessionMaxMinutes = clamp(
                config.getInt("sessions.max-minutes", 120),
                sessionMinMinutes, 1440
        );

        brainInterval = clamp(
                config.getInt("ai.brain-interval-seconds", 5), 1, 300
        );

        chatInterval = clamp(
                config.getInt("chat.interval-seconds", 15), 1, 300
        );

        searchRadius = clamp(
                config.getInt("ai.search-radius", 32), 1, 256
        );

        playerSearchRadius = clamp(
                config.getInt("ai.player-search-radius", 24), 1, 256
        );

        countInOnline = config.getBoolean(
                "general.count-in-server-online", true
        );

        // Боти не повинні відображатися у TAB.
        showInTab = false;

        enableChat = config.getBoolean("features.chat", true);
        enablePvp = config.getBoolean("features.pvp", true);
        enableTrading = config.getBoolean("features.trading", true);
        enableBuilding = config.getBoolean("features.building", true);
        enableMining = config.getBoolean("features.mining", true);

        botNames = config.getStringList("bots.names");

        if (botNames.isEmpty()) {
            botNames = List.of(
                    "SteveMiner",
                    "AlexBuilder",
                    "DiamondHunter",
                    "ForestWalker",
                    "NetherExplorer"
            );
        }
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public int getMinBots() {
        return minBots;
    }

    public int getMaxBots() {
        return maxBots;
    }

    public int getSessionMinMinutes() {
        return sessionMinMinutes;
    }

    public int getSessionMaxMinutes() {
        return sessionMaxMinutes;
    }

    public int getBrainInterval() {
        return brainInterval;
    }

    public int getChatInterval() {
        return chatInterval;
    }

    public int getSearchRadius() {
        return searchRadius;
    }

    public int getPlayerSearchRadius() {
        return playerSearchRadius;
    }

    public boolean isCountInOnline() {
        return countInOnline;
    }

    public boolean isShowInTab() {
        return showInTab;
    }

    public boolean isEnableChat() {
        return enableChat;
    }

    public boolean isEnablePvp() {
        return enablePvp;
    }

    public boolean isEnableTrading() {
        return enableTrading;
    }

    public boolean isEnableBuilding() {
        return enableBuilding;
    }

    public boolean isEnableMining() {
        return enableMining;
    }

    public List<String> getBotNames() {
        return List.copyOf(botNames);
    }
}
