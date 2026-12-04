package gg.chaossmp.fakeplayers;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class PluginConfig {

    public record TradeOffer(Material give, int giveAmount, Material want, int wantAmount) {
    }

    private final ChaosFakePlayersPlugin plugin;

    private boolean enabled;
    private boolean showInTab;
    private boolean countInServerOnline;
    private int minOnlineBots;
    private int maxOnlineBots;
    private int sessionCheckIntervalTicks;
    private double joinChance;
    private int sessionMinMinutes;
    private int sessionMaxMinutes;
    private boolean broadcastJoinQuit;
    private String joinMessage;
    private String quitMessage;
    private int respawnAfterDeathSeconds;

    private List<String> nicknames = new ArrayList<>();
    private boolean applySkinViaSkinsRestorer;
    private List<String> skinPool = new ArrayList<>();
    private Map<String, BotArchetype> archetypes = new LinkedHashMap<>();

    private int aiTickRate;
    private int decisionIntervalMinTicks;
    private int decisionIntervalMaxTicks;
    private int resourceSearchRadius;
    private int blockActionIntervalTicks;
    private boolean woodcuttingEnabled;
    private boolean replantSaplings;
    private boolean miningEnabled;
    private Set<Material> priorityOres = EnumSet.noneOf(Material.class);
    private boolean buildingEnabled;
    private int maxStructuresPerBot;
    private Material buildWallMaterial;
    private boolean netherEnabled;
    private int netherRequiredIron;
    private boolean endEnabled;
    private int endRequiredPearls;

    private boolean pvpEnabled;
    private boolean raidingEnabled;
    private int raidSearchRadius;
    private int raidCooldownSeconds;
    private int maxRaidsPerSession;
    private boolean protectAllies;
    private double retreatHealthThreshold;
    private double attackDamage;
    private long attackCooldownMs;

    private boolean tradingEnabled;
    private double maxTradeDistance;
    private List<TradeOffer> tradeOffers = new ArrayList<>();

    private boolean chatEnabled;
    private int replyDelayMinTicks;
    private int replyDelayMaxTicks;
    private double reactToPlayerChatChance;
    private int spontaneousIntervalTicks;
    private double spontaneousChance;
    private Map<String, List<String>> phrasePools = new LinkedHashMap<>();

    private String prefix;
    private String noPermissionMessage;
    private String spawnedMessage;
    private String removedMessage;
    private String clearedMessage;
    private String reloadedMessage;

    public PluginConfig(ChaosFakePlayersPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        plugin.reloadConfig();
        FileConfiguration cfg = plugin.getConfig();

        this.enabled = cfg.getBoolean("general.enabled", true);
        this.showInTab = cfg.getBoolean("general.show-in-tab", true);
        this.countInServerOnline = cfg.getBoolean("general.count-in-server-online", true);
        this.minOnlineBots = Math.max(0, cfg.getInt("general.min-online-bots", 6));
        this.maxOnlineBots = Math.max(this.minOnlineBots, cfg.getInt("general.max-online-bots", 18));
        this.sessionCheckIntervalTicks = Math.max(100, cfg.getInt("general.session-check-interval-ticks", 400));
        this.joinChance = clamp01(cfg.getDouble("general.join-chance", 0.75));
        this.sessionMinMinutes = Math.max(5, cfg.getInt("general.session-duration-minutes.min", 20));
        this.sessionMaxMinutes = Math.max(this.sessionMinMinutes, cfg.getInt("general.session-duration-minutes.max", 90));
        this.broadcastJoinQuit = cfg.getBoolean("general.broadcast-join-quit", true);
        this.joinMessage = cfg.getString("general.join-message", "<yellow>{player} joined the game");
        this.quitMessage = cfg.getString("general.quit-message", "<yellow>{player} left the game");
        this.respawnAfterDeathSeconds = Math.max(10, cfg.getInt("general.respawn-after-death-seconds", 180));

        this.nicknames = cfg.getStringList("nicknames").stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .collect(Collectors.toList());
        if (this.nicknames.isEmpty()) {
            this.nicknames = new ArrayList<>(List.of("Infernus", "Vesper", "Noctis", "misha", "artem777"));
        }

        this.applySkinViaSkinsRestorer = cfg.getBoolean("skins.apply-via-skinsrestorer", true);
        this.skinPool = cfg.getStringList("skins.pool").stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());

        this.archetypes = new LinkedHashMap<>();
        ConfigurationSection archSection = cfg.getConfigurationSection("archetypes");
        if (archSection != null) {
            for (String key : archSection.getKeys(false)) {
                ConfigurationSection sec = archSection.getConfigurationSection(key);
                if (sec == null) continue;
                BotArchetype archetype = new BotArchetype(
                        key,
                        sec.getInt("weight", 25),
                        sec.getString("description", key),
                        sec.getDouble("aggressiveness", 0.25),
                        sec.getDouble("sociability", 0.75),
                        sec.getDouble("speed-multiplier", 1.0)
                );
                this.archetypes.put(archetype.getId(), archetype);
            }
        }
        if (this.archetypes.isEmpty()) {
            this.archetypes.put("miner", new BotArchetype("miner", 30, "Шахтёр", 0.15, 0.70, 0.95));
            this.archetypes.put("explorer", new BotArchetype("explorer", 25, "Исследователь", 0.25, 0.80, 1.05));
            this.archetypes.put("builder", new BotArchetype("builder", 20, "Строитель", 0.10, 0.85, 0.90));
            this.archetypes.put("raider", new BotArchetype("raider", 25, "Рейдер", 0.75, 0.65, 1.08));
        }

        this.aiTickRate = Math.max(2, cfg.getInt("survival.ai-tick-rate", 5));
        this.decisionIntervalMinTicks = Math.max(20, cfg.getInt("survival.decision-interval-ticks.min", 70));
        this.decisionIntervalMaxTicks = Math.max(this.decisionIntervalMinTicks, cfg.getInt("survival.decision-interval-ticks.max", 130));
        this.resourceSearchRadius = Math.max(8, Math.min(36, cfg.getInt("survival.resource-search-radius", 28)));
        this.blockActionIntervalTicks = Math.max(6, cfg.getInt("survival.block-action-interval-ticks", 16));
        this.woodcuttingEnabled = cfg.getBoolean("survival.woodcutting.enabled", true);
        this.replantSaplings = cfg.getBoolean("survival.woodcutting.replant-saplings", true);
        this.miningEnabled = cfg.getBoolean("survival.mining.enabled", true);

        Set<Material> ores = EnumSet.noneOf(Material.class);
        for (String name : cfg.getStringList("survival.mining.priority-ores")) {
            Material mat = Material.matchMaterial(name);
            if (mat != null) {
                ores.add(mat);
            }
        }
        if (ores.isEmpty()) {
            ores.addAll(List.of(
                    Material.DIAMOND_ORE,
                    Material.DEEPSLATE_DIAMOND_ORE,
                    Material.IRON_ORE,
                    Material.DEEPSLATE_IRON_ORE,
                    Material.COAL_ORE,
                    Material.GOLD_ORE,
                    Material.REDSTONE_ORE
            ));
        }
        this.priorityOres = ores;

        this.buildingEnabled = cfg.getBoolean("survival.building.enabled", true);
        this.maxStructuresPerBot = Math.max(1, cfg.getInt("survival.building.max-structures-per-bot", 2));
        Material wallMat = Material.matchMaterial(cfg.getString("survival.building.wall-material", "OAK_PLANKS"));
        this.buildWallMaterial = (wallMat != null && wallMat.isBlock()) ? wallMat : Material.OAK_PLANKS;

        this.netherEnabled = cfg.getBoolean("survival.dimensions.nether.enabled", true);
        this.netherRequiredIron = Math.max(1, cfg.getInt("survival.dimensions.nether.required-iron-ingots", 12));
        this.endEnabled = cfg.getBoolean("survival.dimensions.end.enabled", true);
        this.endRequiredPearls = Math.max(1, cfg.getInt("survival.dimensions.end.required-ender-pearls", 12));

        this.pvpEnabled = cfg.getBoolean("combat-and-raiding.pvp-enabled", true);
        this.raidingEnabled = cfg.getBoolean("combat-and-raiding.raiding-enabled", true);
        this.raidSearchRadius = Math.max(8, Math.min(36, cfg.getInt("combat-and-raiding.raid-search-radius", 32)));
        this.raidCooldownSeconds = Math.max(10, cfg.getInt("combat-and-raiding.raid-cooldown-seconds", 120));
        this.maxRaidsPerSession = Math.max(1, cfg.getInt("combat-and-raiding.max-raids-per-session", 3));
        this.protectAllies = cfg.getBoolean("combat-and-raiding.protect-allies", true);
        this.retreatHealthThreshold = Math.max(1.0, cfg.getDouble("combat-and-raiding.retreat-health-threshold", 6.0));
        this.attackDamage = Math.max(1.0, cfg.getDouble("combat-and-raiding.attack-damage", 6.0));
        this.attackCooldownMs = Math.max(250L, cfg.getLong("combat-and-raiding.attack-cooldown-ms", 700L));

        this.tradingEnabled = cfg.getBoolean("trading.enabled", true);
        this.maxTradeDistance = Math.max(2.0, cfg.getDouble("trading.max-trade-distance", 8.0));
        this.tradeOffers = new ArrayList<>();
        for (Map<?, ?> raw : cfg.getMapList("trading.offers")) {
            Material give = Material.matchMaterial(String.valueOf(raw.get("give")));
            Material want = Material.matchMaterial(String.valueOf(raw.get("want")));
            int giveAmt = parseInt(raw.get("give-amount"), 1);
            int wantAmt = parseInt(raw.get("want-amount"), 1);
            if (give != null && want != null) {
                tradeOffers.add(new TradeOffer(give, Math.max(1, giveAmt), want, Math.max(1, wantAmt)));
            }
        }
        if (this.tradeOffers.isEmpty()) {
            this.tradeOffers.add(new TradeOffer(Material.DIAMOND, 1, Material.COOKED_BEEF, 12));
        }

        this.chatEnabled = cfg.getBoolean("chat.enabled", true);
        this.replyDelayMinTicks = Math.max(20, cfg.getInt("chat.reply-delay-ticks.min", 45));
        this.replyDelayMaxTicks = Math.max(this.replyDelayMinTicks, cfg.getInt("chat.reply-delay-ticks.max", 130));
        this.reactToPlayerChatChance = clamp01(cfg.getDouble("chat.react-to-player-chat-chance", 0.30));
        this.spontaneousIntervalTicks = Math.max(1200, cfg.getInt("chat.spontaneous-interval-ticks", 6000));
        this.spontaneousChance = clamp01(cfg.getDouble("chat.spontaneous-chance", 0.30));

        this.phrasePools = new LinkedHashMap<>();
        ConfigurationSection phrasesSec = cfg.getConfigurationSection("chat.phrases");
        if (phrasesSec != null) {
            for (String key : phrasesSec.getKeys(false)) {
                List<String> lines = phrasesSec.getStringList(key).stream()
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .collect(Collectors.toList());
                if (!lines.isEmpty()) {
                    phrasePools.put(key.toLowerCase(Locale.ROOT), lines);
                }
            }
        }

        this.prefix = cfg.getString("messages.prefix", "<gradient:#7f00ff:#00d4ff>[ChaosFakePlayers]</gradient> ");
        this.noPermissionMessage = cfg.getString("messages.no-permission", "<red>У вас недостаточно прав.");
        this.spawnedMessage = cfg.getString("messages.spawned", "<green>Вошёл <white>{player} <green>(<yellow>{archetype}<green>).");
        this.removedMessage = cfg.getString("messages.removed", "<yellow>Вышел <white>{player}<yellow>.");
        this.clearedMessage = cfg.getString("messages.cleared", "<red>Удалено ботов: <white>{count}<red>.");
        this.reloadedMessage = cfg.getString("messages.reloaded", "<green>Конфигурация перезагружена.");
    }

    private static double clamp01(double val) {
        return Math.max(0.0, Math.min(1.0, val));
    }

    private static int parseInt(Object raw, int fallback) {
        if (raw == null) return fallback;
        try {
            return Integer.parseInt(String.valueOf(raw));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public boolean isEnabled() { return enabled; }
    public boolean isShowInTab() { return showInTab; }
    public boolean isCountInServerOnline() { return countInServerOnline; }
    public int getMinOnlineBots() { return minOnlineBots; }
    public int getMaxOnlineBots() { return maxOnlineBots; }
    public int getSessionCheckIntervalTicks() { return sessionCheckIntervalTicks; }
    public double getJoinChance() { return joinChance; }
    public int getSessionMinMinutes() { return sessionMinMinutes; }
    public int getSessionMaxMinutes() { return sessionMaxMinutes; }
    public boolean isBroadcastJoinQuit() { return broadcastJoinQuit; }
    public String getJoinMessage() { return joinMessage; }
    public String getQuitMessage() { return quitMessage; }
    public int getRespawnAfterDeathSeconds() { return respawnAfterDeathSeconds; }
    public List<String> getNicknames() { return nicknames; }
    public boolean isApplySkinViaSkinsRestorer() { return applySkinViaSkinsRestorer; }
    public List<String> getSkinPool() { return skinPool; }
    public Map<String, BotArchetype> getArchetypes() { return archetypes; }
    public int getAiTickRate() { return aiTickRate; }
    public int getDecisionIntervalMinTicks() { return decisionIntervalMinTicks; }
    public int getDecisionIntervalMaxTicks() { return decisionIntervalMaxTicks; }
    public int getResourceSearchRadius() { return resourceSearchRadius; }
    public int getBlockActionIntervalTicks() { return blockActionIntervalTicks; }
    public boolean isWoodcuttingEnabled() { return woodcuttingEnabled; }
    public boolean isReplantSaplings() { return replantSaplings; }
    public boolean isMiningEnabled() { return miningEnabled; }
    public Set<Material> getPriorityOres() { return priorityOres; }
    public boolean isBuildingEnabled() { return buildingEnabled; }
    public int getMaxStructuresPerBot() { return maxStructuresPerBot; }
    public Material getBuildWallMaterial() { return buildWallMaterial; }
    public boolean isNetherEnabled() { return netherEnabled; }
    public int getNetherRequiredIron() { return netherRequiredIron; }
    public boolean isEndEnabled() { return endEnabled; }
    public int getEndRequiredPearls() { return endRequiredPearls; }
    public boolean isPvpEnabled() { return pvpEnabled; }
    public boolean isRaidingEnabled() { return raidingEnabled; }
    public int getRaidSearchRadius() { return raidSearchRadius; }
    public int getRaidCooldownSeconds() { return raidCooldownSeconds; }
    public int getMaxRaidsPerSession() { return maxRaidsPerSession; }
    public boolean isProtectAllies() { return protectAllies; }
    public double getRetreatHealthThreshold() { return retreatHealthThreshold; }
    public double getAttackDamage() { return attackDamage; }
    public long getAttackCooldownMs() { return attackCooldownMs; }
    public boolean isTradingEnabled() { return tradingEnabled; }
    public double getMaxTradeDistance() { return maxTradeDistance; }
    public List<TradeOffer> getTradeOffers() { return tradeOffers; }
    public boolean isChatEnabled() { return chatEnabled; }
    public int getReplyDelayMinTicks() { return replyDelayMinTicks; }
    public int getReplyDelayMaxTicks() { return replyDelayMaxTicks; }
    public double getReactToPlayerChatChance() { return reactToPlayerChatChance; }
    public int getSpontaneousIntervalTicks() { return spontaneousIntervalTicks; }
    public double getSpontaneousChance() { return spontaneousChance; }
    public Map<String, List<String>> getPhrasePools() { return phrasePools; }
    public String getPrefix() { return prefix; }
    public String getNoPermissionMessage() { return noPermissionMessage; }
    public String getSpawnedMessage() { return spawnedMessage; }
    public String getRemovedMessage() { return removedMessage; }
    public String getClearedMessage() { return clearedMessage; }
    public String getReloadedMessage() { return reloadedMessage; }
}
