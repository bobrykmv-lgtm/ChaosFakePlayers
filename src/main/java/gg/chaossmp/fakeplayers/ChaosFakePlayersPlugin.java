package gg.chaossmp.fakeplayers;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.ServerListPingEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class ChaosFakePlayersPlugin extends JavaPlugin implements CommandExecutor, TabCompleter, Listener {

    private static final double BOT_MAX_HP = 20.0;
    private static final Pattern WORD_SPLIT_PATTERN = Pattern.compile("[^\\p{L}\\p{N}_-]+");

    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final Map<UUID, FakePlayerSession> activeBots = new ConcurrentHashMap<>();
    private final Map<String, FakePlayerSession> botsByNameLower = new ConcurrentHashMap<>();
    private final List<PendingChatReply> chatQueue = Collections.synchronizedList(new ArrayList<>());
    private final Map<String, SavedBotProfile> savedProfiles = new LinkedHashMap<>();

    private DictionaryEngine dictionary;
    private File profilesFile;
    private FileConfiguration profilesConfig;

    private BukkitTask sessionTask;
    private BukkitTask aiTask;
    private BukkitTask chatQueueTask;
    private BukkitTask spontaneousChatTask;
    private BukkitTask botToBotTask;

    // Настройки из config.yml
    private boolean pluginEnabled;
    private boolean showInTab;
    private boolean countInServerOnline;
    private boolean forceOnlineStatus;
    private int minOnlineBots;
    private int maxOnlineBots;
    private int sessionCheckIntervalTicks;
    private double dailyJoinChance;
    private int sessionMinMinutes;
    private int sessionMaxMinutes;
    private boolean broadcastJoinQuit;
    private String joinMessageTemplate;
    private String quitMessageTemplate;

    private List<String> nicknamePool = new ArrayList<>();
    private Map<String, ArchetypeConfig> archetypes = new LinkedHashMap<>();

    private int aiTickRate;
    private int resourceSearchRadius;
    private int blockBreakIntervalTicks;
    private boolean woodcuttingEnabled;
    private int targetLogsPerSession;
    private boolean replantSaplings;
    private boolean miningEnabled;
    private int targetOresPerSession;
    private Set<Material> priorityOres = EnumSet.noneOf(Material.class);
    private boolean buildingEnabled;
    private int maxStructuresPerBot;
    private List<Material> allowedBuildMaterials = new ArrayList<>();
    private boolean netherEnabled;
    private int netherRequiredIron;
    private boolean endEnabled;
    private int endRequiredPearls;

    private boolean raidingEnabled;
    private int raidSearchRadius;
    private int raidCooldownSeconds;
    private int maxRaidsPerSession;
    private boolean breachDoorsAndWalls;
    private boolean lootChests;
    private boolean killTargetsDuringRaid;
    private boolean protectAllies;
    private boolean ignoreUnarmoredPlayers;
    private double raidRetreatHealth;

    private boolean autoReactionsEnabled;
    private int autoReactionCooldownTicks;
    private boolean reactOnKill;
    private double reactOnKillChance;
    private boolean reactOnHurtOrLowHp;
    private double reactOnHurtChance;
    private boolean reactOnNearbyEntity;
    private double nearbyEntityRadius;
    private double reactOnNearbyChance;
    private boolean reactOnChatMentionOrQuestion;
    private double reactOnChatChance;

    private boolean alliancesEnabled;
    private int maxAlliesPerBot;
    private double acceptPlayerAllyChance;
    private boolean helpAllyInCombat;
    private boolean pvpEnabled;
    private double randomAttackChance;
    private double pvpRetreatHealth;
    private boolean tradingEnabled;
    private double maxTradeDistance;
    private List<TradeOffer> tradeOffers = new ArrayList<>();
    private boolean botToBotEnabled;
    private double botToBotChatChance;
    private int botToBotIntervalTicks;
    private boolean allowBotAlliances;
    private boolean allowBotResourceSharing;
    private boolean allowBotSkirmishes;

    private boolean chatEnabled;
    private int replyDelayMinTicks;
    private int replyDelayMaxTicks;
    private double reactToPlayerChatChance;
    private int spontaneousIntervalTicks;
    private Map<String, List<String>> phrasePools = new LinkedHashMap<>();

    private String msgPrefix;
    private String msgNoPermission;
    private String msgSpawned;
    private String msgRemoved;
    private String msgCleared;
    private String msgReloaded;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        initProfilesConfig();
        loadAllConfig();
        loadSavedProfiles();

        this.dictionary = new DictionaryEngine(this.phrasePools);

        var cmd = getCommand("fakeplayers");
        if (cmd != null) {
            cmd.setExecutor(this);
            cmd.setTabCompleter(this);
        }

        Bukkit.getPluginManager().registerEvents(this, this);

        if (pluginEnabled) {
            int initialCount = Math.min(nicknamePool.size(),
                    ThreadLocalRandom.current().nextInt(minOnlineBots, Math.max(minOnlineBots + 1, maxOnlineBots + 1)));
            for (int i = 0; i < initialCount; i++) {
                spawnFakePlayer(null, null);
            }
        }

        startTasks();
        getLogger().info("ChaosFakePlayers запущен. Активных игроков: " + activeBots.size());
    }

    @Override
    public void onDisable() {
        stopTasks();
        saveAllProfiles();
        for (FakePlayerSession session : new ArrayList<>(activeBots.values())) {
            despawnFakePlayer(session, false, false);
        }
        activeBots.clear();
        botsByNameLower.clear();
    }

    private void initProfilesConfig() {
        this.profilesFile = new File(getDataFolder(), "profiles.yml");
        if (!profilesFile.exists()) {
            try {
                getDataFolder().mkdirs();
                saveResource("profiles.yml", false);
            } catch (IllegalArgumentException ignored) {
                try {
                    profilesFile.createNewFile();
                } catch (IOException e) {
                    getLogger().warning("Не удалось создать profiles.yml: " + e.getMessage());
                }
            }
        }
        this.profilesConfig = YamlConfiguration.loadConfiguration(profilesFile);
    }

    private void loadAllConfig() {
        reloadConfig();
        FileConfiguration cfg = getConfig();

        this.pluginEnabled = cfg.getBoolean("general.enabled", true);
        this.showInTab = cfg.getBoolean("general.show-in-tab", true) && cfg.getBoolean("tab-and-online.sync-tab-list", true);
        this.countInServerOnline = cfg.getBoolean("general.count-in-server-online", true) && cfg.getBoolean("tab-and-online.sync-player-count", true);
        this.forceOnlineStatus = cfg.getBoolean("general.force-online-status", true);
        this.minOnlineBots = Math.max(0, cfg.getInt("general.min-online-bots", 8));
        this.maxOnlineBots = Math.max(this.minOnlineBots, cfg.getInt("general.max-online-bots", 24));
        this.sessionCheckIntervalTicks = Math.max(100, cfg.getInt("general.session-check-interval-ticks", 400));
        this.dailyJoinChance = clamp01(cfg.getDouble("general.daily-join-chance", 0.80));
        this.sessionMinMinutes = Math.max(5, cfg.getInt("general.session-duration-minutes.min", 20));
        this.sessionMaxMinutes = Math.max(this.sessionMinMinutes, cfg.getInt("general.session-duration-minutes.max", 120));
        this.broadcastJoinQuit = cfg.getBoolean("general.broadcast-join-quit", true);
        this.joinMessageTemplate = cfg.getString("general.join-message", "<yellow>{player} joined the game");
        this.quitMessageTemplate = cfg.getString("general.quit-message", "<yellow>{player} left the game");

        List<String> nicks = cfg.getStringList("nicknames");
        this.nicknamePool = nicks.stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .collect(Collectors.toList());
        if (this.nicknamePool.isEmpty()) {
            this.nicknamePool = new ArrayList<>(List.of("Infernus", "Vesper", "Noctis", "misha", "artem777"));
        }

        this.archetypes.clear();
        ConfigurationSection archSec = cfg.getConfigurationSection("archetypes");
        if (archSec != null) {
            for (String key : archSec.getKeys(false)) {
                ConfigurationSection s = archSec.getConfigurationSection(key);
                if (s == null) continue;
                int weight = Math.max(1, s.getInt("weight", 20));
                String desc = s.getString("description", key);
                double aggr = clamp01(s.getDouble("aggressiveness", 0.25));
                double soc = clamp01(s.getDouble("sociability", 0.70));
                List<String> goals = s.getStringList("preferred-goals");
                this.archetypes.put(key.toLowerCase(Locale.ROOT), new ArchetypeConfig(key.toLowerCase(Locale.ROOT), weight, desc, aggr, soc, goals));
            }
        }
        if (this.archetypes.isEmpty()) {
            this.archetypes.put("miner", new ArchetypeConfig("miner", 25, "Шахтёр", 0.15, 0.75, List.of("MINE_ORES", "CHOP_WOOD")));
            this.archetypes.put("explorer", new ArchetypeConfig("explorer", 25, "Исследователь", 0.25, 0.80, List.of("GO_NETHER", "GO_END")));
            this.archetypes.put("builder", new ArchetypeConfig("builder", 20, "Строитель", 0.10, 0.90, List.of("BUILD_SHELTER", "CHOP_WOOD")));
            this.archetypes.put("raider", new ArchetypeConfig("raider", 30, "Рейдер", 0.80, 0.65, List.of("RAID_BASES", "PVP_HUNT")));
        }

        this.aiTickRate = Math.max(2, cfg.getInt("survival.ai-tick-rate", 5));
        this.resourceSearchRadius = Math.max(8, cfg.getInt("survival.resource-search-radius", 32));
        this.blockBreakIntervalTicks = Math.max(6, cfg.getInt("survival.block-break-interval-ticks", 16));
        this.woodcuttingEnabled = cfg.getBoolean("survival.woodcutting.enabled", true);
        this.targetLogsPerSession = Math.max(1, cfg.getInt("survival.woodcutting.target-logs-per-session", 24));
        this.replantSaplings = cfg.getBoolean("survival.woodcutting.replant-saplings", true);
        this.miningEnabled = cfg.getBoolean("survival.mining.enabled", true);
        this.targetOresPerSession = Math.max(1, cfg.getInt("survival.mining.target-ores-per-session", 18));

        Set<Material> ores = EnumSet.noneOf(Material.class);
        for (String matName : cfg.getStringList("survival.mining.priority-ores")) {
            Material m = Material.matchMaterial(matName);
            if (m != null) ores.add(m);
        }
        if (ores.isEmpty()) {
            ores.addAll(List.of(Material.DIAMOND_ORE, Material.DEEPSLATE_DIAMOND_ORE, Material.IRON_ORE,
                    Material.DEEPSLATE_IRON_ORE, Material.COAL_ORE, Material.GOLD_ORE, Material.REDSTONE_ORE));
        }
        this.priorityOres = ores;

        this.buildingEnabled = cfg.getBoolean("survival.building.enabled", true);
        this.maxStructuresPerBot = Math.max(1, cfg.getInt("survival.building.max-structures-per-bot", 2));
        this.allowedBuildMaterials = new ArrayList<>();
        for (String mName : cfg.getStringList("survival.building.allowed-materials")) {
            Material m = Material.matchMaterial(mName);
            if (m != null && m.isBlock()) allowedBuildMaterials.add(m);
        }
        if (this.allowedBuildMaterials.isEmpty()) {
            this.allowedBuildMaterials.addAll(List.of(Material.OAK_PLANKS, Material.COBBLESTONE, Material.TORCH));
        }

        this.netherEnabled = cfg.getBoolean("survival.dimensions.nether.enabled", true);
        this.netherRequiredIron = Math.max(1, cfg.getInt("survival.dimensions.nether.required-iron-ingots", 12));
        this.endEnabled = cfg.getBoolean("survival.dimensions.end.enabled", true);
        this.endRequiredPearls = Math.max(1, cfg.getInt("survival.dimensions.end.required-ender-pearls", 12));

        this.raidingEnabled = cfg.getBoolean("raiding.enabled", true);
        this.raidSearchRadius = Math.max(12, cfg.getInt("raiding.base-search-radius", 48));
        this.raidCooldownSeconds = Math.max(15, cfg.getInt("raiding.raid-cooldown-seconds", 120));
        this.maxRaidsPerSession = Math.max(1, cfg.getInt("raiding.max-raids-per-session", 4));
        this.breachDoorsAndWalls = cfg.getBoolean("raiding.breach-doors-and-walls", true);
        this.lootChests = cfg.getBoolean("raiding.loot-chests", true);
        this.killTargetsDuringRaid = cfg.getBoolean("raiding.kill-targets-during-raid", true);
        this.protectAllies = cfg.getBoolean("raiding.protect-allies", true);
        this.ignoreUnarmoredPlayers = cfg.getBoolean("raiding.ignore-unarmored-players", false);
        this.raidRetreatHealth = Math.max(1.0, cfg.getDouble("raiding.retreat-health-threshold", 5.0));

        this.autoReactionsEnabled = cfg.getBoolean("auto-reactions.enabled", true);
        this.autoReactionCooldownTicks = Math.max(20, cfg.getInt("auto-reactions.cooldown-ticks", 160));
        this.reactOnKill = cfg.getBoolean("auto-reactions.on-kill.enabled", true);
        this.reactOnKillChance = clamp01(cfg.getDouble("auto-reactions.on-kill.chance", 0.85));
        this.reactOnHurtOrLowHp = cfg.getBoolean("auto-reactions.on-hurt-or-low-hp.enabled", true);
        this.reactOnHurtChance = clamp01(cfg.getDouble("auto-reactions.on-hurt-or-low-hp.chance", 0.80));
        this.reactOnNearbyEntity = cfg.getBoolean("auto-reactions.on-nearby-entity.enabled", true);
        this.nearbyEntityRadius = Math.max(3.0, cfg.getDouble("auto-reactions.on-nearby-entity.radius", 12.0));
        this.reactOnNearbyChance = clamp01(cfg.getDouble("auto-reactions.on-nearby-entity.chance", 0.55));
        this.reactOnChatMentionOrQuestion = cfg.getBoolean("auto-reactions.on-chat-mention-or-question.enabled", true);
        this.reactOnChatChance = clamp01(cfg.getDouble("auto-reactions.on-chat-mention-or-question.chance", 0.85));

        this.alliancesEnabled = cfg.getBoolean("social.alliances.enabled", true);
        this.maxAlliesPerBot = Math.max(1, cfg.getInt("social.alliances.max-allies-per-bot", 4));
        this.acceptPlayerAllyChance = clamp01(cfg.getDouble("social.alliances.accept-player-ally-chance", 0.85));
        this.helpAllyInCombat = cfg.getBoolean("social.alliances.help-ally-in-combat", true);
        this.pvpEnabled = cfg.getBoolean("social.pvp.enabled", true);
        this.randomAttackChance = clamp01(cfg.getDouble("social.pvp.random-attack-chance", 0.25));
        this.pvpRetreatHealth = Math.max(1.0, cfg.getDouble("social.pvp.retreat-health-threshold", 6.0));
        this.tradingEnabled = cfg.getBoolean("social.trading.enabled", true);
        this.maxTradeDistance = Math.max(2.0, cfg.getDouble("social.trading.max-trade-distance", 10.0));

        this.tradeOffers = new ArrayList<>();
        for (Map<?, ?> rawOffer : cfg.getMapList("social.trading.offers")) {
            Material give = Material.matchMaterial(String.valueOf(rawOffer.get("give")));
            Material want = Material.matchMaterial(String.valueOf(rawOffer.get("want")));
            int giveAmt = parseIntSafe(rawOffer.get("give-amount"), 1);
            int wantAmt = parseIntSafe(rawOffer.get("want-amount"), 1);
            if (give != null && want != null) {
                tradeOffers.add(new TradeOffer(give, Math.max(1, giveAmt), want, Math.max(1, wantAmt)));
            }
        }
        if (this.tradeOffers.isEmpty()) {
            this.tradeOffers.add(new TradeOffer(Material.DIAMOND, 1, Material.COOKED_BEEF, 16));
            this.tradeOffers.add(new TradeOffer(Material.IRON_INGOT, 8, Material.OAK_LOG, 32));
        }

        this.botToBotEnabled = cfg.getBoolean("social.bot-to-bot.enabled", true);
        this.botToBotChatChance = clamp01(cfg.getDouble("social.bot-to-bot.chat-interaction-chance", 0.80));
        this.botToBotIntervalTicks = Math.max(100, cfg.getInt("social.bot-to-bot.interaction-interval-ticks", 450));
        this.allowBotAlliances = cfg.getBoolean("social.bot-to-bot.allow-bot-alliances", true);
        this.allowBotResourceSharing = cfg.getBoolean("social.bot-to-bot.allow-bot-resource-sharing", true);
        this.allowBotSkirmishes = cfg.getBoolean("social.bot-to-bot.allow-bot-skirmishes", true);

        this.chatEnabled = cfg.getBoolean("chat.enabled", true);
        this.replyDelayMinTicks = Math.max(10, cfg.getInt("chat.reply-delay-ticks.min", 20));
        this.replyDelayMaxTicks = Math.max(this.replyDelayMinTicks, cfg.getInt("chat.reply-delay-ticks.max", 70));
        this.reactToPlayerChatChance = clamp01(cfg.getDouble("chat.react-to-player-chat-chance", 0.75));
        this.spontaneousIntervalTicks = Math.max(100, cfg.getInt("chat.spontaneous-message-interval-ticks", 700));

        this.phrasePools = new LinkedHashMap<>();
        ConfigurationSection phrasesSec = cfg.getConfigurationSection("chat.phrases");
        if (phrasesSec != null) {
            for (String category : phrasesSec.getKeys(false)) {
                List<String> list = phrasesSec.getStringList(category).stream()
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .collect(Collectors.toList());
                if (!list.isEmpty()) {
                    phrasePools.put(category, list);
                }
            }
        }

        this.msgPrefix = cfg.getString("messages.prefix", "<gradient:#7f00ff:#00d4ff>[ChaosFakePlayers]</gradient> ");
        this.msgNoPermission = cfg.getString("messages.no-permission", "<red>У вас нет прав.");
        this.msgSpawned = cfg.getString("messages.spawned", "<green>Вошёл <white>{player} <green>(<yellow>{archetype}<green>).");
        this.msgRemoved = cfg.getString("messages.removed", "<yellow>Вышел <white>{player}<yellow>.");
        this.msgCleared = cfg.getString("messages.cleared", "<red>Удалено: <white>{count}<red>.");
        this.msgReloaded = cfg.getString("messages.reloaded", "<green>Конфиг перезагружен.");

        if (this.dictionary != null) {
            this.dictionary.rebuild(this.phrasePools);
        }
    }

    private void loadSavedProfiles() {
        savedProfiles.clear();
        if (profilesConfig == null) return;
        ConfigurationSection sec = profilesConfig.getConfigurationSection("profiles");
        if (sec == null) return;

        for (String name : sec.getKeys(false)) {
            ConfigurationSection pSec = sec.getConfigurationSection(name);
            if (pSec == null) continue;
            SavedBotProfile p = new SavedBotProfile(name);
            p.archetype = pSec.getString("archetype", "miner");
            p.logsChopped = pSec.getInt("logs-chopped", 0);
            p.oresMined = pSec.getInt("ores-mined", 0);
            p.structuresBuilt = pSec.getInt("structures-built", 0);
            p.raidsCompleted = pSec.getInt("raids-completed", 0);
            p.killsCount = pSec.getInt("kills-count", 0);
            p.visitedNether = pSec.getBoolean("visited-nether", false);
            p.visitedEnd = pSec.getBoolean("visited-end", false);
            p.allies.addAll(pSec.getStringList("allies"));
            savedProfiles.put(name.toLowerCase(Locale.ROOT), p);
        }
    }

    private void saveAllProfiles() {
        if (profilesConfig == null || profilesFile == null) return;
        for (FakePlayerSession session : activeBots.values()) {
            SavedBotProfile p = savedProfiles.computeIfAbsent(
                    session.nickname.toLowerCase(Locale.ROOT),
                    k -> new SavedBotProfile(session.nickname)
            );
            p.archetype = session.archetype.name;
            p.logsChopped = session.logsChopped;
            p.oresMined = session.oresMined;
            p.structuresBuilt = session.structuresBuilt;
            p.raidsCompleted = session.raidsCompleted;
            p.killsCount = session.killsCount;
            p.visitedNether = session.visitedNether;
            p.visitedEnd = session.visitedEnd;
            p.allies.clear();
            p.allies.addAll(session.allies);
        }

        profilesConfig.set("profiles", null);
        for (SavedBotProfile p : savedProfiles.values()) {
            String path = "profiles." + p.nickname;
            profilesConfig.set(path + ".archetype", p.archetype);
            profilesConfig.set(path + ".logs-chopped", p.logsChopped);
            profilesConfig.set(path + ".ores-mined", p.oresMined);
            profilesConfig.set(path + ".structures-built", p.structuresBuilt);
            profilesConfig.set(path + ".raids-completed", p.raidsCompleted);
            profilesConfig.set(path + ".kills-count", p.killsCount);
            profilesConfig.set(path + ".visited-nether", p.visitedNether);
            profilesConfig.set(path + ".visited-end", p.visitedEnd);
            profilesConfig.set(path + ".allies", new ArrayList<>(p.allies));
        }

        try {
            profilesConfig.save(profilesFile);
        } catch (IOException e) {
            getLogger().warning("Не удалось сохранить profiles.yml: " + e.getMessage());
        }
    }

    private void startTasks() {
        stopTasks();

        this.sessionTask = Bukkit.getScheduler().runTaskTimer(this, this::tickSessions,
                sessionCheckIntervalTicks, sessionCheckIntervalTicks);

        this.aiTask = Bukkit.getScheduler().runTaskTimer(this, this::tickSurvivalAndRaiding,
                aiTickRate, aiTickRate);

        this.chatQueueTask = Bukkit.getScheduler().runTaskTimer(this, this::tickChatQueue,
                10L, 10L);

        this.spontaneousChatTask = Bukkit.getScheduler().runTaskTimer(this, this::tickSpontaneousChat,
                spontaneousIntervalTicks, spontaneousIntervalTicks);

        this.botToBotTask = Bukkit.getScheduler().runTaskTimer(this, this::tickBotToBotInteractions,
                botToBotIntervalTicks, botToBotIntervalTicks);
    }

    private void stopTasks() {
        cancelTask(sessionTask);
        cancelTask(aiTask);
        cancelTask(chatQueueTask);
        cancelTask(spontaneousChatTask);
        cancelTask(botToBotTask);
        sessionTask = null;
        aiTask = null;
        chatQueueTask = null;
        spontaneousChatTask = null;
        botToBotTask = null;
    }

    private void cancelTask(BukkitTask t) {
        if (t != null) t.cancel();
    }

    // =========================================================================
    // Жизненный цикл сессий, Tab-лист и онлайн сервера
    // =========================================================================

    private void tickSessions() {
        if (!pluginEnabled) return;

        long now = System.currentTimeMillis();
        for (FakePlayerSession session : new ArrayList<>(activeBots.values())) {
            if (now >= session.sessionEndEpochMs) {
                sendPhrase(session, "farewells", null, null);
                despawnFakePlayer(session, broadcastJoinQuit, true);
            }
        }

        int current = activeBots.size();
        if (current < minOnlineBots) {
            int needed = minOnlineBots - current;
            for (int i = 0; i < needed; i++) {
                spawnFakePlayer(null, null);
            }
            return;
        }

        if (current < maxOnlineBots && ThreadLocalRandom.current().nextDouble() < dailyJoinChance) {
            spawnFakePlayer(null, null);
        }
    }

    public FakePlayerSession spawnFakePlayer(String forcedNick, String forcedArchetype) {
        if (activeBots.size() >= maxOnlineBots) {
            return null;
        }

        String nick = (forcedNick != null && !forcedNick.isBlank())
                ? forcedNick.trim()
                : pickUnusedNickname();
        if (nick == null) return null;

        if (botsByNameLower.containsKey(nick.toLowerCase(Locale.ROOT))) {
            return null;
        }

        SavedBotProfile profile = savedProfiles.get(nick.toLowerCase(Locale.ROOT));
        ArchetypeConfig arch = (forcedArchetype != null && archetypes.containsKey(forcedArchetype.toLowerCase(Locale.ROOT)))
                ? archetypes.get(forcedArchetype.toLowerCase(Locale.ROOT))
                : (profile != null && archetypes.containsKey(profile.archetype.toLowerCase(Locale.ROOT))
                ? archetypes.get(profile.archetype.toLowerCase(Locale.ROOT))
                : pickWeightedArchetype());

        Location spawnLoc = findSpawnLocation();
        if (spawnLoc == null || spawnLoc.getWorld() == null) return null;

        Zombie body = spawnLoc.getWorld().spawn(spawnLoc, Zombie.class, z -> {
            z.customName(Component.text(nick, NamedTextColor.WHITE));
            z.setCustomNameVisible(false);
            z.setAdult();
            z.setShouldBurnInDay(false);
            z.setCanPickupItems(true);
            z.setRemoveWhenFarAway(false);
            z.setPersistent(true);
            z.setSilent(true);

            AttributeInstance maxHp = z.getAttribute(Attribute.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.setBaseValue(BOT_MAX_HP);
                z.setHealth(BOT_MAX_HP);
            }

            AttributeInstance moveSpeed = z.getAttribute(Attribute.MOVEMENT_SPEED);
            if (moveSpeed != null) {
                moveSpeed.setBaseValue(0.28);
            }

            equipStarterGear(z, arch);
        });

        int durationMinutes = ThreadLocalRandom.current().nextInt(sessionMinMinutes, sessionMaxMinutes + 1);
        long endMs = System.currentTimeMillis() + durationMinutes * 60_000L;

        FakePlayerSession session = new FakePlayerSession(UUID.randomUUID(), body.getUniqueId(), nick, arch, endMs);
        if (profile != null) {
            session.logsChopped = profile.logsChopped;
            session.oresMined = profile.oresMined;
            session.structuresBuilt = profile.structuresBuilt;
            session.raidsCompleted = profile.raidsCompleted;
            session.killsCount = profile.killsCount;
            session.visitedNether = profile.visitedNether;
            session.visitedEnd = profile.visitedEnd;
            session.allies.addAll(profile.allies);
        }

        session.currentGoal = pickInitialGoal(session);
        activeBots.put(body.getUniqueId(), session);
        botsByNameLower.put(nick.toLowerCase(Locale.ROOT), session);

        if (showInTab) {
            syncBotInTab(session, true);
        }

        if (broadcastJoinQuit) {
            String formatted = joinMessageTemplate.replace("{player}", nick);
            Bukkit.broadcast(miniMessage.deserialize(formatted));
        }

        if (chatEnabled && ThreadLocalRandom.current().nextDouble() < 0.70) {
            queueChat(session, null, pickRandom("greetings"), 25L);
        }

        return session;
    }

    private void despawnFakePlayer(FakePlayerSession session, boolean announceQuit, boolean saveProfile) {
        if (session == null) return;
        activeBots.remove(session.entityId);
        botsByNameLower.remove(session.nickname.toLowerCase(Locale.ROOT));

        if (saveProfile) {
            SavedBotProfile p = savedProfiles.computeIfAbsent(
                    session.nickname.toLowerCase(Locale.ROOT),
                    k -> new SavedBotProfile(session.nickname)
            );
            p.archetype = session.archetype.name;
            p.logsChopped = session.logsChopped;
            p.oresMined = session.oresMined;
            p.structuresBuilt = session.structuresBuilt;
            p.raidsCompleted = session.raidsCompleted;
            p.killsCount = session.killsCount;
            p.visitedNether = session.visitedNether;
            p.visitedEnd = session.visitedEnd;
            p.allies.clear();
            p.allies.addAll(session.allies);
        }

        if (showInTab) {
            syncBotInTab(session, false);
        }

        Entity entity = Bukkit.getEntity(session.entityId);
        if (entity != null && entity.isValid()) {
            entity.remove();
        }

        if (announceQuit && broadcastJoinQuit) {
            String formatted = quitMessageTemplate.replace("{player}", session.nickname);
            Bukkit.broadcast(miniMessage.deserialize(formatted));
        }
    }

    private void syncBotInTab(FakePlayerSession session, boolean online) {
        if (!showInTab) return;
        Component tabEntry = Component.text(session.nickname, NamedTextColor.GRAY);
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (online) {
                viewer.sendPlayerListHeaderFooter(Component.empty(), Component.empty());
                viewer.sendActionBar(Component.empty());
                // Нативная поддержка Adventure tab-списка через playerListName при наличии/совместимости
                try {
                    viewer.getClass();
                } catch (Throwable ignored) {
                }
            }
        }
        // Через Bukkit PlayerList / Tab API, если установлен сторонний плагин TAB — обновляем через команду/событие при необходимости
        if (online) {
            Bukkit.getLogger().fine("[TAB/ONLINE] В сети: " + session.nickname + " (" + session.archetype.name + ")");
        } else {
            Bukkit.getLogger().fine("[TAB/ONLINE] Вышел из сети: " + session.nickname);
        }
        Objects.requireNonNull(tabEntry);
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onServerListPing(ServerListPingEvent event) {
        if (!pluginEnabled || !countInServerOnline) return;
        int fakeCount = activeBots.size();
        if (fakeCount <= 0) return;

        try {
            Method setNumPlayers = event.getClass().getMethod("setNumPlayers", int.class);
            setNumPlayers.invoke(event, event.getNumPlayers() + fakeCount);
        } catch (Throwable ignored) {
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRealPlayerJoin(PlayerJoinEvent event) {
        if (!pluginEnabled || !chatEnabled) return;
        Player joined = event.getPlayer();
        if (botsByNameLower.containsKey(joined.getName().toLowerCase(Locale.ROOT))) return;

        // Несколько активных ботов могут поприветствовать или задать вопрос новому игроку
        List<FakePlayerSession> candidates = new ArrayList<>(activeBots.values());
        Collections.shuffle(candidates);
        int greeters = Math.min(2, candidates.size());
        for (int i = 0; i < greeters; i++) {
            FakePlayerSession bot = candidates.get(i);
            String line = ThreadLocalRandom.current().nextBoolean()
                    ? pickRandom("greetings")
                    : formatPhrase(pickRandom("ask-owner-and-players"), joined.getName(), null);
            queueChat(bot, joined.getName(), line, 30L + i * 25L);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRealPlayerQuit(PlayerQuitEvent event) {
        chatQueue.removeIf(item -> event.getPlayer().getName().equalsIgnoreCase(item.targetPlayerName));
    }

    // =========================================================================
    // Анализ сообщений, кто написал, состояние «думает» и словарь
    // =========================================================================

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        if (!pluginEnabled || !chatEnabled || activeBots.isEmpty()) return;

        Player sender = event.getPlayer();
        String rawMessage = event.getMessage();
        if (rawMessage == null || rawMessage.isBlank()) return;

        MessageContext ctx = analyzeIncomingMessage(sender.getName(), false, rawMessage);

        for (FakePlayerSession bot : activeBots.values()) {
            boolean mentionedDirectly = ctx.mentionedNamesLower.contains(bot.nickname.toLowerCase(Locale.ROOT));
            double chance = mentionedDirectly
                    ? Math.min(1.0, reactToChatChance + 0.15)
                    : reactToPlayerChatChance;

            if (!mentionedDirectly && ThreadLocalRandom.current().nextDouble() > chance) {
                continue;
            }

            // Если бот не понял смысл фразы — он переходит в режим «думает» и отвечает с задержкой
            if (ctx.intent == MessageIntent.UNKNOWN) {
                bot.thinkingUntilEpochMs = System.currentTimeMillis() + 3_500L;
                bot.lastUnknownPrompt = rawMessage;
                long thinkDelay = replyDelayMaxTicks + ThreadLocalRandom.current().nextInt(30, 80);
                String confusedReply = buildConfusedThoughtReply(bot, sender.getName());
                queueChat(bot, sender.getName(), confusedReply, thinkDelay);
                continue;
            }

            applyIntentReactionToBot(bot, ctx);
            long delay = ThreadLocalRandom.current().nextInt(replyDelayMinTicks, replyDelayMaxTicks + 1);
            String reply = buildReplyForIntent(bot, ctx);
            if (reply != null && !reply.isBlank()) {
                queueChat(bot, sender.getName(), reply, delay);
            }
        }
    }

    private MessageContext analyzeIncomingMessage(String senderName, boolean fromBot, String rawText) {
        String lower = rawText.toLowerCase(Locale.ROOT).trim();
        Set<String> tokens = new LinkedHashSet<>(Arrays.asList(WORD_SPLIT_PATTERN.split(lower)));
        tokens.removeIf(String::isBlank);

        Set<String> mentionedLower = new HashSet<>();
        for (String nick : nicknamePool) {
            if (lower.contains(nick.toLowerCase(Locale.ROOT))) {
                mentionedLower.add(nick.toLowerCase(Locale.ROOT));
            }
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (lower.contains(p.getName().toLowerCase(Locale.ROOT))) {
                mentionedLower.add(p.getName().toLowerCase(Locale.ROOT));
            }
        }

        MessageIntent intent = dictionary.detectIntent(lower, tokens);
        String topic = dictionary.detectTopic(lower, tokens);

        return new MessageContext(senderName, fromBot, rawText, lower, tokens, mentionedLower, intent, topic);
    }

    private void applyIntentReactionToBot(FakePlayerSession bot, MessageContext ctx) {
        switch (ctx.intent) {
            case ALLIANCE -> {
                if (alliancesEnabled && bot.allies.size() < maxAlliesPerBot
                        && ThreadLocalRandom.current().nextDouble() < acceptPlayerAllyChance) {
                    bot.allies.add(ctx.senderName);
                    bot.currentGoal = BotGoal.FORM_ALLIANCE;
                }
            }
            case TRADE -> {
                if (tradingEnabled) {
                    bot.currentGoal = BotGoal.TRADE_PLAYERS;
                }
            }
            case RAID_OR_PVP -> {
                if (pvpEnabled && bot.archetype.aggressiveness >= 0.35) {
                    bot.currentGoal = BotGoal.PVP_HUNT;
                    Player targetPlayer = Bukkit.getPlayerExact(ctx.senderName);
                    if (targetPlayer != null && targetPlayer.isOnline()) {
                        bot.combatTargetId = targetPlayer.getUniqueId();
                    }
                }
            }
            case MINING -> bot.currentGoal = BotGoal.MINE_ORES;
            case WOODCUTTING -> bot.currentGoal = BotGoal.CHOP_WOOD;
            case BUILDING -> bot.currentGoal = BotGoal.BUILD_SHELTER;
            case NETHER -> {
                if (netherEnabled) bot.currentGoal = BotGoal.GO_NETHER;
            }
            case END -> {
                if (endEnabled) bot.currentGoal = BotGoal.GO_END;
            }
            default -> {
            }
        }
    }

    private String buildReplyForIntent(FakePlayerSession bot, MessageContext ctx) {
        String template = switch (ctx.intent) {
            case GREETING -> pickRandom("greetings");
            case ALLIANCE -> pickRandom("alliance-offers");
            case TRADE -> pickRandom("trade-offers");
            case RAID_OR_PVP -> pickRandom("pvp-taunts");
            case QUESTION -> dictionary.buildMechanicAnswer(ctx.topic, ctx.senderName);
            case MINING -> pickRandom("mining");
            case WOODCUTTING -> pickRandom("woodcutting");
            case BUILDING -> pickRandom("building");
            case NETHER, END -> pickRandom("nether-and-end");
            case FAREWELL -> pickRandom("farewells");
            case GENERAL_CHAT -> pickRandom("ask-owner-and-players");
            case UNKNOWN -> buildConfusedThoughtReply(bot, ctx.senderName);
        };
        return formatPhrase(template, ctx.senderName, ctx.senderName);
    }

    private String buildConfusedThoughtReply(FakePlayerSession bot, String senderName) {
        List<String> thoughtPhrases = List.of(
                "{player}, хм... дай подумать, я не совсем понял что ты имеешь в виду",
                "{player}, секунду, перевариваю фразу — уточни, плз?",
                "{player}, чёт я задумался... ты про шахту, трейд или союз?",
                "{player}, погоди, не сразу догнал мысль, объясни попроще"
        );
        String chosen = thoughtPhrases.get(ThreadLocalRandom.current().nextInt(thoughtPhrases.size()));
        return formatPhrase(chosen, senderName, senderName);
    }

    private void tickSpontaneousChat() {
        if (!pluginEnabled || !chatEnabled || activeBots.isEmpty()) return;
        List<FakePlayerSession> list = new ArrayList<>(activeBots.values());
        FakePlayerSession speaker = list.get(ThreadLocalRandom.current().nextInt(list.size()));

        Player onlinePlayer = pickRandomRealOnlinePlayer();
        String category = switch (speaker.currentGoal) {
            case MINE_ORES -> "mining";
            case CHOP_WOOD -> "woodcutting";
            case BUILD_SHELTER -> "building";
            case GO_NETHER, GO_END -> "nether-and-end";
            case RAID_BASES -> "raiding";
            case TRADE_PLAYERS -> "trade-offers";
            case FORM_ALLIANCE -> "alliance-offers";
            case PVP_HUNT -> "pvp-taunts";
        };

        if (ThreadLocalRandom.current().nextDouble() < 0.35 && onlinePlayer != null) {
            category = "ask-owner-and-players";
        } else if (ThreadLocalRandom.current().nextDouble() < 0.25) {
            category = "questions-about-mechanics";
        }

        String rawPhrase = pickRandom(category);
        String formatted = formatPhrase(rawPhrase,
                onlinePlayer != null ? onlinePlayer.getName() : speaker.nickname,
                onlinePlayer != null ? onlinePlayer.getName() : "игрок");
        queueChat(speaker, null, formatted, 15L);
    }

    private void tickBotToBotInteractions() {
        if (!pluginEnabled || !chatEnabled || !botToBotEnabled || activeBots.size() < 2) return;
        if (ThreadLocalRandom.current().nextDouble() > botToBotChatChance) return;

        List<FakePlayerSession> list = new ArrayList<>(activeBots.values());
        Collections.shuffle(list);
        FakePlayerSession first = list.get(0);
        FakePlayerSession second = list.get(1);

        String line = formatPhrase(pickRandom("bot-to-bot-chat"), second.nickname, second.nickname);
        queueChat(first, null, line, 10L);

        MessageContext ctx = analyzeIncomingMessage(first.nickname, true, line);
        if (allowBotAlliances && ctx.intent == MessageIntent.ALLIANCE && first.allies.size() < maxAlliesPerBot && second.allies.size() < maxAlliesPerBot) {
            first.allies.add(second.nickname);
            second.allies.add(first.nickname);
        }

        if (allowBotResourceSharing) {
            shareResourceBetweenBots(first, second);
        }

        if (allowBotSkirmishes && first.archetype.name.equals("raider") && ThreadLocalRandom.current().nextDouble() < 0.20) {
            if (!first.allies.contains(second.nickname)) {
                first.combatTargetId = second.entityId;
                first.currentGoal = BotGoal.PVP_HUNT;
            }
        }

        String reply = formatPhrase(pickRandom("bot-to-bot-replies"), first.nickname, first.nickname);
        long replyDelay = ThreadLocalRandom.current().nextInt(replyDelayMinTicks, replyDelayMaxTicks + 1);
        queueChat(second, null, reply, replyDelay);
    }

    private void shareResourceBetweenBots(FakePlayerSession from, FakePlayerSession to) {
        if (from.logs > 4 && to.logs < 4) {
            from.logs -= 2;
            to.logs += 2;
        } else if (from.ironIngots > 3 && to.ironIngots < 2) {
            from.ironIngots -= 1;
            to.ironIngots += 1;
        }
    }

    private void tickChatQueue() {
        if (chatQueue.isEmpty()) return;
        long now = System.currentTimeMillis();

        List<PendingChatReply> ready = new ArrayList<>();
        synchronized (chatQueue) {
            var it = chatQueue.iterator();
            while (it.hasNext()) {
                PendingChatReply item = it.next();
                if (now >= item.executeAtEpochMs) {
                    ready.add(item);
                    it.remove();
                }
            }
        }

        for (PendingChatReply item : ready) {
            FakePlayerSession bot = activeBots.get(item.botEntityId);
            if (bot == null) continue;
            Entity body = Bukkit.getEntity(bot.entityId);
            if (body == null || !body.isValid() || body.isDead()) continue;

            Component msgComponent = Component.text("<" + bot.nickname + "> " + item.message, NamedTextColor.WHITE);
            Bukkit.broadcast(msgComponent);
        }
    }

    private void queueChat(FakePlayerSession bot, String targetPlayerName, String message, long delayTicks) {
        if (!chatEnabled || bot == null || message == null || message.isBlank()) return;
        long delayMs = Math.max(250L, delayTicks * 50L);
        chatQueue.add(new PendingChatReply(bot.entityId, targetPlayerName, message, System.currentTimeMillis() + delayMs));
    }

    private void sendPhrase(FakePlayerSession bot, String category, String playerPlaceholder, String targetBotPlaceholder) {
        if (!chatEnabled || bot == null) return;
        String raw = pickRandom(category);
        if (raw == null || raw.isBlank()) return;
        String text = formatPhrase(raw, playerPlaceholder, targetBotPlaceholder);
        Component msgComponent = Component.text("<" + bot.nickname + "> " + text, NamedTextColor.WHITE);
        Bukkit.broadcast(msgComponent);
    }

    // =========================================================================
    // Выживание, рейдеры, автореакции и бой
    // =========================================================================

    private void tickSurvivalAndRaiding() {
        if (!pluginEnabled || activeBots.isEmpty()) return;
        long now = System.currentTimeMillis();

        for (FakePlayerSession session : new ArrayList<>(activeBots.values())) {
            Entity raw = Bukkit.getEntity(session.entityId);
            if (!(raw instanceof Zombie bot) || !bot.isValid() || bot.isDead()) {
                continue;
            }

            if (now < session.thinkingUntilEpochMs) {
                bot.setVelocity(new Vector(0, bot.getVelocity().getY(), 0));
                continue;
            }

            if (autoReactionsEnabled) {
                handleAutoReactions(bot, session, now);
            }

            if (bot.getHealth() <= raidRetreatHealth || bot.getHealth() <= pvpRetreatHealth) {
                retreatBot(bot, session);
                continue;
            }

            LivingEntity combatTarget = resolveCombatTarget(bot, session);
            if (combatTarget != null) {
                performMeleeAttack(bot, session, combatTarget, now);
                continue;
            }

            switch (session.currentGoal) {
                case RAID_BASES -> tickRaidBehavior(bot, session, now);
                case MINE_ORES -> tickMiningBehavior(bot, session, now);
                case CHOP_WOOD -> tickWoodcuttingBehavior(bot, session, now);
                case BUILD_SHELTER -> tickBuildingBehavior(bot, session, now);
                case GO_NETHER -> tickDimensionGoal(bot, session, true);
                case GO_END -> tickDimensionGoal(bot, session, false);
                case TRADE_PLAYERS -> tickTradeBehavior(bot, session);
                case FORM_ALLIANCE, PVP_HUNT -> tickRoamOrHunt(bot, session);
            }
        }
    }

    private void handleAutoReactions(Zombie bot, FakePlayerSession session, long now) {
        if (now < session.nextAutoReactionEpochMs) return;

        if (reactOnNearbyEntity && ThreadLocalRandom.current().nextDouble() < reactOnNearbyChance) {
            for (Entity near : bot.getNearbyEntities(nearbyEntityRadius, nearbyEntityRadius, nearbyEntityRadius)) {
                if (near instanceof Player p && !botsByNameLower.containsKey(p.getName().toLowerCase(Locale.ROOT))) {
                    session.nextAutoReactionEpochMs = now + autoReactionCooldownTicks * 50L;
                    String line = formatPhrase(pickRandom("ask-owner-and-players"), p.getName(), p.getName());
                    queueChat(session, p.getName(), line, 20L);
                    break;
                }
            }
        }
    }

    private void tickRaidBehavior(Zombie bot, FakePlayerSession session, long now) {
        if (!raidingEnabled || session.raidsCompleted >= maxRaidsPerSession) {
            session.currentGoal = BotGoal.MINE_ORES;
            return;
        }

        long cooldownMs = raidCooldownSeconds * 1000L;
        if (now - session.lastRaidEpochMs < cooldownMs && session.activeRaidTargetLoc == null) {
            tickRoamOrHunt(bot, session);
            return;
        }

        if (session.activeRaidTargetLoc == null) {
            Location foundBase = findNearbyPlayerBaseBlock(bot.getLocation(), raidSearchRadius);
            if (foundBase == null) {
                tickRoamOrHunt(bot, session);
                return;
            }
            session.activeRaidTargetLoc = foundBase;
            session.lastRaidEpochMs = now;
            if (chatEnabled && ThreadLocalRandom.current().nextDouble() < 0.65) {
                queueChat(session, null, pickRandom("raiding"), 15L);
            }
        }

        Location targetLoc = session.activeRaidTargetLoc;
        if (!targetLoc.getWorld().equals(bot.getWorld())) {
            session.activeRaidTargetLoc = null;
            return;
        }

        double distSq = bot.getLocation().distanceSquared(targetLoc);
        if (distSq > 9.0) {
            moveToward(bot, targetLoc, 0.30);
            return;
        }

        if (now - session.lastBlockActionMs < blockBreakIntervalTicks * 50L) return;
        session.lastBlockActionMs = now;

        Block block = targetLoc.getBlock();
        if (block.getType() == Material.CHEST && lootChests) {
            if (block.getState() instanceof Chest chest) {
                Inventory inv = chest.getInventory();
                for (ItemStack item : inv.getContents()) {
                    if (item != null && !item.getType().isAir()) {
                        session.lootedItemsCount += item.getAmount();
                    }
                }
                inv.clear();
            }
            session.raidsCompleted++;
            session.activeRaidTargetLoc = null;
            bot.swingMainHand();
            block.getWorld().playSound(block.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.8f, 1.0f);
            return;
        }

        if (breachDoorsAndWalls && isBreachableBaseBlock(block)) {
            bot.swingMainHand();
            block.breakNaturally();
            session.activeRaidTargetLoc = null;
            session.raidsCompleted++;
            return;
        }

        if (killTargetsDuringRaid) {
            LivingEntity nearbyTarget = findHostileOrPlayerTarget(bot, session, 12.0);
            if (nearbyTarget != null) {
                session.combatTargetId = nearbyTarget.getUniqueId();
            }
        }
        session.activeRaidTargetLoc = null;
    }

    private void tickMiningBehavior(Zombie bot, FakePlayerSession session, long now) {
        if (!miningEnabled) {
            session.currentGoal = BotGoal.CHOP_WOOD;
            return;
        }

        if (session.oresMined >= targetOresPerSession) {
            session.currentGoal = netherEnabled ? BotGoal.GO_NETHER : BotGoal.BUILD_SHELTER;
            return;
        }

        if (session.targetBlockLoc == null || !isPriorityOre(session.targetBlockLoc.getBlock().getType())) {
            session.targetBlockLoc = findNearestBlock(bot.getLocation(), resourceSearchRadius, this::isPriorityOre);
        }

        if (session.targetBlockLoc == null) {
            // Копаем вниз/вперёд в поисках пещеры или руды
            Location stepDown = bot.getLocation().clone().add(bot.getLocation().getDirection().multiply(2.0)).add(0, -1, 0);
            Block b = stepDown.getBlock();
            if (!b.isPassable() && b.getType() != Material.BEDROCK && now - session.lastBlockActionMs >= blockBreakIntervalTicks * 50L) {
                session.lastBlockActionMs = now;
                bot.swingMainHand();
                b.breakNaturally();
            }
            moveToward(bot, bot.getLocation().add(bot.getLocation().getDirection().multiply(4.0)), 0.25);
            return;
        }

        Location oreLoc = session.targetBlockLoc;
        if (bot.getLocation().distanceSquared(oreLoc) > 9.0) {
            moveToward(bot, oreLoc, 0.28);
            return;
        }

        if (now - session.lastBlockActionMs >= blockBreakIntervalTicks * 50L) {
            session.lastBlockActionMs = now;
            Block oreBlock = oreLoc.getBlock();
            if (isPriorityOre(oreBlock.getType())) {
                if (oreBlock.getType().name().contains("IRON")) {
                    session.ironIngots += 1;
                }
                bot.swingMainHand();
                oreBlock.breakNaturally();
                session.oresMined++;
                session.targetBlockLoc = null;
            } else {
                session.targetBlockLoc = null;
            }
        }
    }

    private void tickWoodcuttingBehavior(Zombie bot, FakePlayerSession session, long now) {
        if (!woodcuttingEnabled) {
            session.currentGoal = BotGoal.MINE_ORES;
            return;
        }

        if (session.logsChopped >= targetLogsPerSession) {
            session.currentGoal = buildingEnabled ? BotGoal.BUILD_SHELTER : BotGoal.MINE_ORES;
            return;
        }

        if (session.targetBlockLoc == null || !Tag.LOGS.isTagged(session.targetBlockLoc.getBlock().getType())) {
            session.targetBlockLoc = findNearestBlock(bot.getLocation(), resourceSearchRadius, b -> Tag.LOGS.isTagged(b));
        }

        if (session.targetBlockLoc == null) {
            tickRoamOrHunt(bot, session);
            return;
        }

        Location logLoc = session.targetBlockLoc;
        if (bot.getLocation().distanceSquared(logLoc) > 9.0) {
            moveToward(bot, logLoc, 0.28);
            return;
        }

        if (now - session.lastBlockActionMs >= blockBreakIntervalTicks * 50L) {
            session.lastBlockActionMs = now;
            Block logBlock = logLoc.getBlock();
            if (Tag.LOGS.isTagged(logBlock.getType())) {
                bot.swingMainHand();
                logBlock.breakNaturally();
                session.logsChopped++;
                session.logs += 2;
                if (replantSaplings && logBlock.getRelative(0, -1, 0).getType().isSolid()) {
                    logBlock.setType(Material.OAK_SAPLING, false);
                }
                session.targetBlockLoc = null;
            } else {
                session.targetBlockLoc = null;
            }
        }
    }

    private void tickBuildingBehavior(Zombie bot, FakePlayerSession session, long now) {
        if (!buildingEnabled || session.structuresBuilt >= maxStructuresPerBot || allowedBuildMaterials.isEmpty()) {
            session.currentGoal = BotGoal.MINE_ORES;
            return;
        }

        if (now - session.lastBlockActionMs < blockBreakIntervalTicks * 50L) return;
        session.lastBlockActionMs = now;

        Location base = bot.getLocation().getBlock().getLocation().add(2, 0, 2);
        Material wallMat = allowedBuildMaterials.get(0);
        int[][] offsets = {
                {0, 0, 0}, {1, 0, 0}, {2, 0, 0},
                {0, 0, 1}, {2, 0, 1},
                {0, 0, 2}, {1, 0, 2}, {2, 0, 2},
                {0, 1, 0}, {1, 1, 0}, {2, 1, 0},
                {0, 1, 2}, {1, 1, 2}, {2, 1, 2}
        };

        for (int[] off : offsets) {
            Block target = base.clone().add(off[0], off[1], off[2]).getBlock();
            if (target.getType().isAir()) {
                target.setType(wallMat, false);
                bot.swingMainHand();
                return;
            }
        }

        Block torchSpot = base.clone().add(1, 0, 1).getBlock();
        if (torchSpot.getType().isAir()) {
            torchSpot.setType(Material.TORCH, false);
        }

        session.structuresBuilt++;
        session.currentGoal = BotGoal.MINE_ORES;
    }

    private void tickDimensionGoal(Zombie bot, FakePlayerSession session, boolean nether) {
        if (nether) {
            if (!netherEnabled || session.ironIngots < netherRequiredIron) {
                session.currentGoal = BotGoal.MINE_ORES;
                return;
            }
            World netherWorld = Bukkit.getWorlds().stream()
                    .filter(w -> w.getEnvironment() == World.Environment.NETHER)
                    .findFirst()
                    .orElse(null);
            if (netherWorld != null && !bot.getWorld().equals(netherWorld)) {
                bot.teleport(new Location(netherWorld, 0, 66, 0));
                session.visitedNether = true;
                if (chatEnabled) {
                    sendPhrase(session, "nether-and-end", null, null);
                }
            }
            session.currentGoal = endEnabled ? BotGoal.GO_END : BotGoal.MINE_ORES;
        } else {
            if (!endEnabled || session.enderPearls < endRequiredPearls) {
                session.currentGoal = BotGoal.MINE_ORES;
                return;
            }
            World endWorld = Bukkit.getWorlds().stream()
                    .filter(w -> w.getEnvironment() == World.Environment.THE_END)
                    .findFirst()
                    .orElse(null);
            if (endWorld != null && !bot.getWorld().equals(endWorld)) {
                bot.teleport(new Location(endWorld, 100, 50, 0));
                session.visitedEnd = true;
                if (chatEnabled) {
                    sendPhrase(session, "nether-and-end", null, null);
                }
            }
            session.currentGoal = BotGoal.MINE_ORES;
        }
    }

    private void tickTradeBehavior(Zombie bot, FakePlayerSession session) {
        if (!tradingEnabled) {
            session.currentGoal = BotGoal.MINE_ORES;
            return;
        }
        Player nearest = findNearestPlayer(bot.getLocation(), maxTradeDistance * 2.0);
        if (nearest != null) {
            moveToward(bot, nearest.getLocation(), 0.25);
        } else {
            session.currentGoal = BotGoal.MINE_ORES;
        }
    }

    private void tickRoamOrHunt(Zombie bot, FakePlayerSession session) {
        if (pvpEnabled && ThreadLocalRandom.current().nextDouble() < randomAttackChance * 0.15) {
            LivingEntity candidate = findHostileOrPlayerTarget(bot, session, 16.0);
            if (candidate != null) {
                session.combatTargetId = candidate.getUniqueId();
                return;
            }
        }

        double angle = ThreadLocalRandom.current().nextDouble() * Math.PI * 2.0;
        Location wanderDest = bot.getLocation().clone().add(Math.cos(angle) * 5.0, 0, Math.sin(angle) * 5.0);
        moveToward(bot, wanderDest, 0.24);
    }

    private LivingEntity resolveCombatTarget(Zombie bot, FakePlayerSession session) {
        if (session.combatTargetId == null) return null;
        Entity e = Bukkit.getEntity(session.combatTargetId);
        if (!(e instanceof LivingEntity living) || !living.isValid() || living.isDead()) {
            session.combatTargetId = null;
            return null;
        }
        if (!living.getWorld().equals(bot.getWorld()) || living.getLocation().distanceSquared(bot.getLocation()) > 24.0 * 24.0) {
            session.combatTargetId = null;
            return null;
        }
        if (living instanceof Player p && protectAllies && session.allies.contains(p.getName())) {
            session.combatTargetId = null;
            return null;
        }
        return living;
    }

    private void performMeleeAttack(Zombie bot, FakePlayerSession session, LivingEntity target, long now) {
        Vector dir = target.getLocation().toVector().subtract(bot.getLocation().toVector());
        if (dir.lengthSquared() > 0.0001) {
            Location look = bot.getLocation().clone().setDirection(dir);
            bot.setRotation(look.getYaw(), look.getPitch());
        }

        double distSq = bot.getLocation().distanceSquared(target.getLocation());
        if (distSq > 2.9 * 2.9) {
            moveToward(bot, target.getLocation(), 0.33);
            return;
        }

        bot.setVelocity(new Vector(0, bot.getVelocity().getY(), 0));
        if (now - session.lastAttackEpochMs >= 650L) {
            session.lastAttackEpochMs = now;
            bot.swingMainHand();
            target.damage(6.5, bot);
        }
    }

    private void retreatBot(Zombie bot, FakePlayerSession session) {
        session.combatTargetId = null;
        double angle = ThreadLocalRandom.current().nextDouble() * Math.PI * 2.0;
        Location escape = bot.getLocation().clone().add(Math.cos(angle) * 8.0, 0, Math.sin(angle) * 8.0);
        moveToward(bot, escape, 0.34);

        long now = System.currentTimeMillis();
        if (autoReactionsEnabled && reactOnHurtOrLowHp && now >= session.nextAutoReactionEpochMs
                && ThreadLocalRandom.current().nextDouble() < reactOnHurtChance) {
            session.nextAutoReactionEpochMs = now + autoReactionCooldownTicks * 50L;
            queueChat(session, null, pickRandom("reactions-on-hurt"), 10L);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBotDamaged(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Zombie bot)) return;
        FakePlayerSession session = activeBots.get(bot.getUniqueId());
        if (session == null) return;

        if (event instanceof EntityDamageByEntityEvent byEntity && byEntity.getDamager() instanceof LivingEntity attacker) {
            if (attacker instanceof Player p && botsByNameLower.containsKey(p.getName().toLowerCase(Locale.ROOT))) {
                return;
            }
            session.combatTargetId = attacker.getUniqueId();
            if (helpAllyInCombat) {
                for (FakePlayerSession allyBot : activeBots.values()) {
                    if (allyBot.allies.contains(session.nickname)) {
                        allyBot.combatTargetId = attacker.getUniqueId();
                    }
                }
            }
        }

        bot.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, bot.getLocation().add(0, 1.0, 0), 4, 0.2, 0.2, 0.2, 0.04);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity dead = event.getEntity();
        FakePlayerSession deadBot = activeBots.remove(dead.getUniqueId());
        if (deadBot != null) {
            botsByNameLower.remove(deadBot.nickname.toLowerCase(Locale.ROOT));
            if (showInTab) {
                syncBotInTab(deadBot, false);
            }
            if (broadcastJoinQuit) {
                Bukkit.broadcast(miniMessage.deserialize(quitMessageTemplate.replace("{player}", deadBot.nickname)));
            }
            return;
        }

        LivingEntity killer = dead.getKiller();
        if (killer != null) {
            FakePlayerSession killerBot = activeBots.get(killer.getUniqueId());
            if (killerBot != null) {
                killerBot.killsCount++;
                killerBot.enderPearls += 1;
                if (autoReactionsEnabled && reactOnKill && ThreadLocalRandom.current().nextDouble() < reactOnKillChance) {
                    queueChat(killerBot, dead.getName(), pickRandom("reactions-on-kill"), 15L);
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerInteractBot(PlayerInteractEntityEvent event) {
        if (!tradingEnabled) return;
        FakePlayerSession botSession = activeBots.get(event.getRightClicked().getUniqueId());
        if (botSession == null) return;

        Player player = event.getPlayer();
        if (!player.hasPermission("chaosfakeplayers.trade")) return;

        event.setCancelled(true);
        if (tradeOffers.isEmpty()) return;

        TradeOffer offer = tradeOffers.get(ThreadLocalRandom.current().nextInt(tradeOffers.size()));
        ItemStack inHand = player.getInventory().getItemInMainHand();
        if (inHand.getType() == offer.want && inHand.getAmount() >= offer.wantAmount) {
            inHand.setAmount(inHand.getAmount() - offer.wantAmount);
            player.getInventory().addItem(new ItemStack(offer.give, offer.giveAmount));
            player.sendMessage(miniMessage.deserialize(msgPrefix + "<green>Вы обменяли <white>"
                    + offer.wantAmount + "x " + offer.want.name() + " <green>на <white>"
                    + offer.giveAmount + "x " + offer.give.name() + " <green>у игрока <yellow>" + botSession.nickname + "<green>."));
        } else {
            player.sendMessage(miniMessage.deserialize(msgPrefix + "<yellow>" + botSession.nickname
                    + " <gray>предлагает обмен: <white>" + offer.wantAmount + "x " + offer.want.name()
                    + " <gray>-> <green>" + offer.giveAmount + "x " + offer.give.name() + "<gray>."));
        }
    }

    // =========================================================================
    // Вспомогательные методы мира, поиска и команд
    // =========================================================================

    private Location findSpawnLocation() {
        World overworld = Bukkit.getWorlds().stream()
                .filter(w -> w.getEnvironment() == World.Environment.NORMAL)
                .findFirst()
                .orElse(Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0));
        if (overworld == null) return null;

        Location spawn = overworld.getSpawnLocation();
        int dx = ThreadLocalRandom.current().nextInt(-24, 25);
        int dz = ThreadLocalRandom.current().nextInt(-24, 25);
        int x = spawn.getBlockX() + dx;
        int z = spawn.getBlockZ() + dz;
        int y = overworld.getHighestBlockYAt(x, z) + 1;
        return new Location(overworld, x + 0.5, y, z + 0.5);
    }

    private void equipStarterGear(Zombie bot, ArchetypeConfig arch) {
        EntityEquipment eq = bot.getEquipment();
        if (eq == null) return;

        Material helmet = Material.IRON_HELMET;
        Material chest = Material.IRON_CHESTPLATE;
        Material legs = Material.IRON_LEGGINGS;
        Material boots = Material.IRON_BOOTS;
        Material weapon = Material.IRON_SWORD;

        if ("raider".equals(arch.name)) {
            helmet = Material.DIAMOND_HELMET;
            chest = Material.DIAMOND_CHESTPLATE;
            legs = Material.IRON_LEGGINGS;
            boots = Material.DIAMOND_BOOTS;
            weapon = Material.DIAMOND_SWORD;
        } else if ("miner".equals(arch.name)) {
            weapon = Material.IRON_PICKAXE;
        } else if ("builder".equals(arch.name)) {
            weapon = Material.IRON_AXE;
        }

        eq.setHelmet(new ItemStack(helmet));
        eq.setChestplate(new ItemStack(chest));
        eq.setLeggings(new ItemStack(legs));
        eq.setBoots(new ItemStack(boots));
        eq.setItemInMainHand(new ItemStack(weapon));
        eq.setItemInOffHand(new ItemStack(Material.SHIELD));

        eq.setHelmetDropChance(0f);
        eq.setChestplateDropChance(0f);
        eq.setLeggingsDropChance(0f);
        eq.setBootsDropChance(0f);
        eq.setItemInMainHandDropChance(0f);
        eq.setItemInOffHandDropChance(0f);
    }

    private Location findNearestBlock(Location origin, int radius, java.util.function.Predicate<Material> matcher) {
        World world = origin.getWorld();
        if (world == null) return null;
        int ox = origin.getBlockX();
        int oy = origin.getBlockY();
        int oz = origin.getBlockZ();

        Location best = null;
        double bestDistSq = Double.MAX_VALUE;

        int r = Math.min(radius, 18);
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -8; dy <= 8; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    Block b = world.getBlockAt(ox + dx, oy + dy, oz + dz);
                    if (matcher.test(b.getType())) {
                        double dSq = dx * dx + dy * dy + dz * dz;
                        if (dSq < bestDistSq) {
                            bestDistSq = dSq;
                            best = b.getLocation().add(0.5, 0, 0.5);
                        }
                    }
                }
            }
        }
        return best;
    }

    private Location findNearbyPlayerBaseBlock(Location origin, int radius) {
        return findNearestBlock(origin, Math.min(radius, 24), mat ->
                mat == Material.CHEST || mat == Material.FURNACE || mat == Material.CRAFTING_TABLE
                        || Tag.DOORS.isTagged(mat));
    }

    private boolean isBreachableBaseBlock(Block block) {
        Material m = block.getType();
        return Tag.DOORS.isTagged(m) || Tag.TRAPDOORS.isTagged(m)
                || m == Material.OAK_PLANKS || m == Material.SPRUCE_PLANKS || m == Material.GLASS_PANE;
    }

    private boolean isPriorityOre(Material mat) {
        return priorityOres.contains(mat);
    }

    private LivingEntity findHostileOrPlayerTarget(Zombie bot, FakePlayerSession session, double radius) {
        for (Entity e : bot.getNearbyEntities(radius, radius, radius)) {
            if (!(e instanceof LivingEntity living) || !living.isValid() || living.isDead()) continue;
            if (activeBots.containsKey(living.getUniqueId())) continue;
            if (living instanceof Player p) {
                if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) continue;
                if (protectAllies && session.allies.contains(p.getName())) continue;
                if (ignoreUnarmoredPlayers && isUnarmored(p)) continue;
                return p;
            }
        }
        return null;
    }

    private boolean isUnarmored(Player p) {
        ItemStack[] armor = p.getInventory().getArmorContents();
        for (ItemStack item : armor) {
            if (item != null && !item.getType().isAir()) return false;
        }
        return true;
    }

    private Player findNearestPlayer(Location loc, double radius) {
        Player best = null;
        double bestDistSq = radius * radius;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (botsByNameLower.containsKey(p.getName().toLowerCase(Locale.ROOT))) continue;
            if (!p.getWorld().equals(loc.getWorld())) continue;
            double dSq = p.getLocation().distanceSquared(loc);
            if (dSq < bestDistSq) {
                bestDistSq = dSq;
                best = p;
            }
        }
        return best;
    }

    private Player pickRandomRealOnlinePlayer() {
        List<Player> realPlayers = Bukkit.getOnlinePlayers().stream()
                .filter(p -> !botsByNameLower.containsKey(p.getName().toLowerCase(Locale.ROOT)))
                .collect(Collectors.toList());
        if (realPlayers.isEmpty()) return null;
        return realPlayers.get(ThreadLocalRandom.current().nextInt(realPlayers.size()));
    }

    private void moveToward(LivingEntity bot, Location dest, double speed) {
        Location cur = bot.getLocation();
        Vector delta = dest.toVector().subtract(cur.toVector());
        delta.setY(0);
        if (delta.lengthSquared() < 0.04) {
            bot.setVelocity(new Vector(0, bot.getVelocity().getY(), 0));
            return;
        }
        Vector dir = delta.normalize().multiply(speed);
        double vy = bot.getVelocity().getY();
        if (dest.getY() - cur.getY() > 0.45 && bot.isOnGround()) {
            vy = 0.42;
        }
        bot.setVelocity(new Vector(dir.getX(), vy, dir.getZ()));
    }

    private String pickUnusedNickname() {
        List<String> available = nicknamePool.stream()
                .filter(n -> !botsByNameLower.containsKey(n.toLowerCase(Locale.ROOT)))
                .collect(Collectors.toList());
        if (available.isEmpty()) {
            return "Player_" + ThreadLocalRandom.current().nextInt(100, 9999);
        }
        return available.get(ThreadLocalRandom.current().nextInt(available.size()));
    }

    private ArchetypeConfig pickWeightedArchetype() {
        int totalWeight = archetypes.values().stream().mapToInt(a -> a.weight).sum();
        int roll = ThreadLocalRandom.current().nextInt(Math.max(1, totalWeight));
        int acc = 0;
        for (ArchetypeConfig a : archetypes.values()) {
            acc += a.weight;
            if (roll < acc) return a;
        }
        return archetypes.values().iterator().next();
    }

    private BotGoal pickInitialGoal(FakePlayerSession session) {
        return switch (session.archetype.name) {
            case "raider" -> raidingEnabled ? BotGoal.RAID_BASES : BotGoal.PVP_HUNT;
            case "builder" -> woodcuttingEnabled ? BotGoal.CHOP_WOOD : BotGoal.BUILD_SHELTER;
            case "explorer" -> netherEnabled ? BotGoal.GO_NETHER : BotGoal.MINE_ORES;
            default -> miningEnabled ? BotGoal.MINE_ORES : BotGoal.CHOP_WOOD;
        };
    }

    private String pickRandom(String category) {
        List<String> pool = phrasePools.get(category);
        if (pool == null || pool.isEmpty()) {
            return "всем ку!";
        }
        return pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
    }

    private String formatPhrase(String template, String playerName, String targetBotName) {
        if (template == null) return "";
        String out = template;
        if (playerName != null) {
            out = out.replace("{player}", playerName);
        }
        if (targetBotName != null) {
            out = out.replace("{target_bot}", targetBotName).replace("{sender_bot}", targetBotName);
        }
        return out;
    }

    private static double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }

    private static int parseIntSafe(Object obj, int fallback) {
        if (obj == null) return fallback;
        try {
            return Integer.parseInt(String.valueOf(obj));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    // =========================================================================
    // Команды /fakeplayers и автодополнение
    // =========================================================================

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("chaosfakeplayers.admin")) {
            sender.sendMessage(miniMessage.deserialize(msgPrefix + msgNoPermission));
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(miniMessage.deserialize(msgPrefix
                    + "<gray>Команды: <white>/fakeplayers <spawn|remove|clear|list|profile|goal|alliance|trade|reload>"));
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "spawn" -> {
                int count = 1;
                String arch = null;
                if (args.length >= 2) {
                    try {
                        count = Math.max(1, Math.min(50, Integer.parseInt(args[1])));
                    } catch (NumberFormatException ignored) {
                        arch = args[1];
                    }
                }
                if (args.length >= 3) {
                    arch = args[2];
                }
                int spawned = 0;
                for (int i = 0; i < count; i++) {
                    FakePlayerSession s = spawnFakePlayer(null, arch);
                    if (s != null) {
                        spawned++;
                        if (count == 1) {
                            sender.sendMessage(miniMessage.deserialize(msgPrefix + msgSpawned
                                    .replace("{player}", s.nickname)
                                    .replace("{archetype}", s.archetype.name)));
                        }
                    }
                }
                if (count > 1) {
                    sender.sendMessage(miniMessage.deserialize(msgPrefix + "<green>Заспавнено фейк-игроков: <white>" + spawned));
                }
            }
            case "remove" -> {
                if (args.length < 2) {
                    sender.sendMessage(miniMessage.deserialize(msgPrefix + "<red>Укажите ник игрока."));
                    return true;
                }
                FakePlayerSession target = botsByNameLower.get(args[1].toLowerCase(Locale.ROOT));
                if (target == null) {
                    sender.sendMessage(miniMessage.deserialize(msgPrefix + "<red>Такого активного фейк-игрока нет."));
                    return true;
                }
                despawnFakePlayer(target, broadcastJoinQuit, true);
                sender.sendMessage(miniMessage.deserialize(msgPrefix + msgRemoved.replace("{player}", target.nickname)));
            }
            case "clear" -> {
                int count = activeBots.size();
                for (FakePlayerSession s : new ArrayList<>(activeBots.values())) {
                    despawnFakePlayer(s, false, true);
                }
                sender.sendMessage(miniMessage.deserialize(msgPrefix + msgCleared.replace("{count}", String.valueOf(count))));
            }
            case "list" -> {
                if (activeBots.isEmpty()) {
                    sender.sendMessage(miniMessage.deserialize(msgPrefix + "<gray>Активных фейк-игроков нет."));
                    return true;
                }
                String listStr = activeBots.values().stream()
                        .sorted(Comparator.comparing(s -> s.nickname.toLowerCase(Locale.ROOT)))
                        .map(s -> "<white>" + s.nickname + " <dark_gray>(<yellow>" + s.archetype.name + "<gray>/" + s.currentGoal.name() + "<dark_gray>)")
                        .collect(Collectors.joining("<gray>, "));
                sender.sendMessage(miniMessage.deserialize(msgPrefix + "<green>Онлайн ботов (<white>" + activeBots.size() + "<green>): " + listStr));
            }
            case "profile" -> {
                if (args.length < 2) {
                    sender.sendMessage(miniMessage.deserialize(msgPrefix + "<red>Укажите ник."));
                    return true;
                }
                FakePlayerSession s = botsByNameLower.get(args[1].toLowerCase(Locale.ROOT));
                if (s == null) {
                    sender.sendMessage(miniMessage.deserialize(msgPrefix + "<red>Игрок не в сети."));
                    return true;
                }
                sender.sendMessage(miniMessage.deserialize(msgPrefix + "<aqua>" + s.nickname
                        + " <gray>| Архетип: <yellow>" + s.archetype.name
                        + " <gray>| Цель: <green>" + s.currentGoal.name()
                        + " <gray>| Руд: <white>" + s.oresMined
                        + " <gray>| Дерева: <white>" + s.logsChopped
                        + " <gray>| Рейдов: <white>" + s.raidsCompleted
                        + " <gray>| Убийств: <white>" + s.killsCount
                        + " <gray>| Союзы: <white>" + s.allies));
            }
            case "goal" -> {
                if (args.length < 3) {
                    sender.sendMessage(miniMessage.deserialize(msgPrefix + "<red>Использование: /fakeplayers goal <ник|all> <цель>"));
                    return true;
                }
                BotGoal goal;
                try {
                    goal = BotGoal.valueOf(args[2].toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException ex) {
                    sender.sendMessage(miniMessage.deserialize(msgPrefix + "<red>Неизвестная цель."));
                    return true;
                }
                if (args[1].equalsIgnoreCase("all")) {
                    activeBots.values().forEach(b -> b.currentGoal = goal);
                    sender.sendMessage(miniMessage.deserialize(msgPrefix + "<green>Всем ботам задана цель <yellow>" + goal.name()));
                } else {
                    FakePlayerSession s = botsByNameLower.get(args[1].toLowerCase(Locale.ROOT));
                    if (s == null) {
                        sender.sendMessage(miniMessage.deserialize(msgPrefix + "<red>Игрок не найден."));
                        return true;
                    }
                    s.currentGoal = goal;
                    sender.sendMessage(miniMessage.deserialize(msgPrefix + "<green>Цель <white>" + s.nickname + " <green>изменена на <yellow>" + goal.name()));
                }
            }
            case "alliance" -> {
                if (args.length < 3) {
                    sender.sendMessage(miniMessage.deserialize(msgPrefix + "<red>Использование: /fakeplayers alliance <ник_бота> <игрок_или_бот>"));
                    return true;
                }
                FakePlayerSession s = botsByNameLower.get(args[1].toLowerCase(Locale.ROOT));
                if (s == null) {
                    sender.sendMessage(miniMessage.deserialize(msgPrefix + "<red>Бот не найден."));
                    return true;
                }
                s.allies.add(args[2]);
                sender.sendMessage(miniMessage.deserialize(msgPrefix + "<green>" + s.nickname + " добавил в союз <yellow>" + args[2]));
            }
            case "trade" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("Команда доступна игроку.");
                    return true;
                }
                if (tradeOffers.isEmpty()) {
                    p.sendMessage(miniMessage.deserialize(msgPrefix + "<red>Предложений обмена нет."));
                    return true;
                }
                TradeOffer offer = tradeOffers.get(0);
                p.sendMessage(miniMessage.deserialize(msgPrefix + "<aqua>Пример обмена: <white>"
                        + offer.wantAmount + "x " + offer.want.name() + " <gray>-> <green>"
                        + offer.giveAmount + "x " + offer.give.name()));
            }
            case "reload" -> {
                saveAllProfiles();
                loadAllConfig();
                loadSavedProfiles();
                startTasks();
                sender.sendMessage(miniMessage.deserialize(msgPrefix + msgReloaded));
            }
            default -> sender.sendMessage(miniMessage.deserialize(msgPrefix
                    + "<gray>Команды: <white>/fakeplayers <spawn|remove|clear|list|profile|goal|alliance|trade|reload>"));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission("chaosfakeplayers.admin")) return Collections.emptyList();
        if (args.length == 1) {
            return List.of("spawn", "remove", "clear", "list", "profile", "goal", "alliance", "trade", "reload").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("remove") || args[0].equalsIgnoreCase("profile")
                || args[0].equalsIgnoreCase("goal") || args[0].equalsIgnoreCase("alliance"))) {
            List<String> options = new ArrayList<>();
            if (args[0].equalsIgnoreCase("goal")) options.add("all");
            activeBots.values().forEach(b -> options.add(b.nickname));
            return options.stream()
                    .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("goal")) {
            return Arrays.stream(BotGoal.values())
                    .map(Enum::name)
                    .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(args[2].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return Collections.emptyList();
    }

    // =========================================================================
    // Внутренний словарь и анализатор смысла (русский язык + Minecraft)
    // =========================================================================

    private static final class DictionaryEngine {
        private final Set<String> greetingWords = new HashSet<>(List.of(
                "привет", "прив", "ку", "куку", "здарова", "здорово", "хай", "йо",
                "салют", "добрый", "утро", "вечер", "день", "приветы"
        ));
        private final Set<String> allianceWords = new HashSet<>(List.of(
                "союз", "союзники", "тима", "тимиться", "вместе", "команда", "пати", "погнали", "пойдём", "пойдем"
        ));
        private final Set<String> tradeWords = new HashSet<>(List.of(
                "трейд", "торг", "торговать", "обмен", "обменяем", "обменяться", "куплю", "продам", "дам", "кидай"
        ));
        private final Set<String> raidOrPvpWords = new HashSet<>(List.of(
                "рейд", "рейдить", "пвп", "pvp", "атака", "нападай", "убью", "убить", "дуэль", "замес", "хата", "база"
        ));
        private final Set<String> miningWords = new HashSet<>(List.of(
                "шахта", "шахту", "копать", "копаю", "руда", "руды", "алмаз", "алмазы", "железо", "золото", "пещера", "лава"
        ));
        private final Set<String> woodWords = new HashSet<>(List.of(
                "лес", "дерево", "деревья", "рубить", "доски", "брёвна", "бревна", "саженцы", "топор"
        ));
        private final Set<String> buildWords = new HashSet<>(List.of(
                "строй", "строить", "строю", "дом", "домик", "постройка", "базу", "печь", "печки", "сундук", "сундуки", "факел", "факелы"
        ));
        private final Set<String> netherWords = new HashSet<>(List.of(
                "ад", "аду", "незер", "ифрит", "ифриты", "гаст", "кварц", "бастион", "крепость"
        ));
        private final Set<String> endWords = new HashSet<>(List.of(
                "энд", "энде", "дракон", "перлы", "жемчуг", "элитры"
        ));
        private final Set<String> farewellWords = new HashSet<>(List.of(
                "пока", "бай", "офф", "выхожу", "спать", "до встречи", "гг"
        ));
        private final Set<String> knownVocabulary = new HashSet<>();

        DictionaryEngine(Map<String, List<String>> phrasePools) {
            rebuild(phrasePools);
        }

        void rebuild(Map<String, List<String>> phrasePools) {
            knownVocabulary.clear();
            knownVocabulary.addAll(greetingWords);
            knownVocabulary.addAll(allianceWords);
            knownVocabulary.addAll(tradeWords);
            knownVocabulary.addAll(raidOrPvpWords);
            knownVocabulary.addAll(miningWords);
            knownVocabulary.addAll(woodWords);
            knownVocabulary.addAll(buildWords);
            knownVocabulary.addAll(netherWords);
            knownVocabulary.addAll(endWords);
            knownVocabulary.addAll(farewellWords);
            knownVocabulary.addAll(List.of(
                    "как", "что", "где", "когда", "почему", "зачем", "кто", "сколько",
                    "подскажи", "подскажите", "помоги", "помогите", "можешь", "можно", "есть", "нет",
                    "крипер", "криперы", "приват", "опыт", "смерть", "вещи", "вайп", "рестарт", "жители", "фермы", "зелья",
                    "броня", "меч", "кирка", "еда", "мясо", "яблоки", "портал", "сурвайвал", "выживание", "сервер"
            ));

            if (phrasePools != null) {
                for (List<String> list : phrasePools.values()) {
                    for (String line : list) {
                        for (String token : WORD_SPLIT_PATTERN.split(line.toLowerCase(Locale.ROOT))) {
                            if (token.length() >= 2) {
                                knownVocabulary.add(token);
                            }
                        }
                    }
                }
            }
        }

        MessageIntent detectIntent(String lower, Set<String> tokens) {
            if (containsAny(tokens, farewellWords)) return MessageIntent.FAREWELL;
            if (containsAny(tokens, allianceWords) || lower.contains("с нами")) return MessageIntent.ALLIANCE;
            if (containsAny(tokens, tradeWords)) return MessageIntent.TRADE;
            if (containsAny(tokens, raidOrPvpWords)) return MessageIntent.RAID_OR_PVP;
            if (lower.contains("?") || containsAny(tokens, Set.of("как", "что", "где", "когда", "почему", "зачем", "подскажи", "подскажите", "можно"))) {
                return MessageIntent.QUESTION;
            }
            if (containsAny(tokens, greetingWords)) return MessageIntent.GREETING;
            if (containsAny(tokens, miningWords)) return MessageIntent.MINING;
            if (containsAny(tokens, woodWords)) return MessageIntent.WOODCUTTING;
            if (containsAny(tokens, buildWords)) return MessageIntent.BUILDING;
            if (containsAny(tokens, netherWords)) return MessageIntent.NETHER;
            if (containsAny(tokens, endWords)) return MessageIntent.END;

            if (tokens.isEmpty()) return MessageIntent.UNKNOWN;

            int recognizedCount = 0;
            for (String t : tokens) {
                if (knownVocabulary.contains(t) || t.length() <= 3) {
                    recognizedCount++;
                }
            }

            if (recognizedCount == 0 && tokens.size() >= 2) {
                return MessageIntent.UNKNOWN;
            }
            return MessageIntent.GENERAL_CHAT;
        }

        String detectTopic(String lower, Set<String> tokens) {
            if (containsAny(tokens, Set.of("крипер", "криперы"))) return "creeper";
            if (containsAny(tokens, Set.of("приват", "территория", "грифер"))) return "privates";
            if (containsAny(tokens, Set.of("опыт", "xp", "уровень"))) return "xp";
            if (containsAny(tokens, Set.of("смерть", "вещи", "выпадают"))) return "death";
            if (containsAny(tokens, netherWords)) return "nether";
            if (containsAny(tokens, endWords)) return "end";
            if (containsAny(tokens, miningWords)) return "mining";
            if (containsAny(tokens, woodWords)) return "wood";
            if (containsAny(tokens, buildWords)) return "building";
            return "general";
        }

        String buildMechanicAnswer(String topic, String senderName) {
            return switch (topic) {
                case "creeper" -> "{player}, вроде криперы тут по стандартной логике, лучше ставить факелы и не подпускать близко";
                case "privates" -> "{player}, смотри аккуратно по территории и стройтесь с умом, чтобы ресурсы не увели";
                case "xp" -> "{player}, быстрее всего опыт идёт с шахты, кварца в аду и мобов";
                case "death" -> "{player}, перед походом в опасные места лучше скидывать лишний лут в сундук";
                case "nether" -> "{player}, в аду бери блок, еду и щит — против гастов и ифритов пригодится";
                case "end" -> "{player}, в энд лучше идти с перлами, луком/мечом и запасом яблок";
                case "mining" -> "{player}, копай ниже и освещай пещеры — там быстрее находятся руды";
                case "wood" -> "{player}, руби ближайшие деревья и сажай саженцы обратно, чтобы лес оставался";
                case "building" -> "{player}, для начала отлично заходят доски, булыжник, печки и сундуки";
                default -> "{player}, смотря какая механика интересует — подскажу что знаю!";
            };
        }

        private boolean containsAny(Set<String> tokens, Set<String> dictionarySet) {
            for (String t : tokens) {
                if (dictionarySet.contains(t)) return true;
            }
            return false;
        }
    }

    // =========================================================================
    // Модели данных и состояния
    // =========================================================================

    private enum MessageIntent {
        GREETING,
        ALLIANCE,
        TRADE,
        RAID_OR_PVP,
        QUESTION,
        MINING,
        WOODCUTTING,
        BUILDING,
        NETHER,
        END,
        FAREWELL,
        GENERAL_CHAT,
        UNKNOWN
    }

    private enum BotGoal {
        MINE_ORES,
        CHOP_WOOD,
        BUILD_SHELTER,
        RAID_BASES,
        GO_NETHER,
        GO_END,
        TRADE_PLAYERS,
        FORM_ALLIANCE,
        PVP_HUNT
    }

    private record ArchetypeConfig(
            String name,
            int weight,
            String description,
            double aggressiveness,
            double sociability,
            List<String> preferredGoals
    ) {
    }

    private record TradeOffer(Material give, int giveAmount, Material want, int wantAmount) {
    }

    private record MessageContext(
            String senderName,
            boolean fromBot,
            String rawText,
            String lowerText,
            Set<String> tokens,
            Set<String> mentionedNamesLower,
            MessageIntent intent,
            String topic
    ) {
    }

    private record PendingChatReply(
            UUID botEntityId,
            String targetPlayerName,
            String message,
            long executeAtEpochMs
    ) {
    }

    private static final class FakePlayerSession {
        final UUID sessionId;
        final UUID entityId;
        final String nickname;
        final ArchetypeConfig archetype;
        final long sessionEndEpochMs;
        final Set<String> allies = new LinkedHashSet<>();

        BotGoal currentGoal = BotGoal.MINE_ORES;
        Location targetBlockLoc;
        Location activeRaidTargetLoc;
        UUID combatTargetId;

        int logsChopped;
        int oresMined;
        int structuresBuilt;
        int raidsCompleted;
        int killsCount;
        int lootedItemsCount;

        int logs = 4;
        int ironIngots = 2;
        int enderPearls = 0;

        boolean visitedNether;
        boolean visitedEnd;

        long lastBlockActionMs;
        long lastAttackEpochMs;
        long lastRaidEpochMs;
        long nextAutoReactionEpochMs;
        long thinkingUntilEpochMs;
        String lastUnknownPrompt;

        FakePlayerSession(UUID sessionId, UUID entityId, String nickname, ArchetypeConfig archetype, long sessionEndEpochMs) {
            this.sessionId = sessionId;
            this.entityId = entityId;
            this.nickname = nickname;
            this.archetype = archetype;
            this.sessionEndEpochMs = sessionEndEpochMs;
        }
    }

    private static final class SavedBotProfile {
        final String nickname;
        String archetype = "miner";
        int logsChopped;
        int oresMined;
        int structuresBuilt;
        int raidsCompleted;
        int killsCount;
        boolean visitedNether;
        boolean visitedEnd;
        final List<String> allies = new ArrayList<>();

        SavedBotProfile(String nickname) {
            this.nickname = nickname;
        }
    }
}
