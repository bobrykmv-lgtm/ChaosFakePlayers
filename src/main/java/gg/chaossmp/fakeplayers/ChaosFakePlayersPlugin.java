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
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class ChaosFakePlayersPlugin extends JavaPlugin implements CommandExecutor, TabCompleter, Listener {

    private static final double BOT_MAX_HP = 20.0;
    private static final long RESPAWN_AFTER_DEATH_MS = 3 * 60 * 1000L;
    private static final Pattern SPLIT_PATTERN = Pattern.compile("[^\\p{L}\\p{N}_-]+");

    private static final List<String> SKIN_POOL = List.of(
            "Dream", "Technoblade", "TommyInnit", "Ph1LzA", "GeorgeNotFound",
            "Sapnap", "WilburSoot", "Quackity", "Tubbo", "Ranboo",
            "Grian", "MumboJumbo", "GoodTimesWithScar", "BdoubleO100", "Etho",
            "Fruitberries", "Illumina", "PeteZahHutt", "TapL", "Calvin",
            "ClownPierce", "Wemmbu", "Zamptox", "Rekrap2", "ParrotX2"
    );

    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final Map<UUID, FakePlayerSession> activeBots = new ConcurrentHashMap<>();
    private final Map<String, FakePlayerSession> botsByNameLower = new ConcurrentHashMap<>();
    private final List<PendingChatReply> chatQueue = Collections.synchronizedList(new ArrayList<>());
    private final Map<String, SavedBotProfile> savedProfiles = new LinkedHashMap<>();

    private FastDictionary dictionary;
    private HumanBrain brain;
    private TabSyncManager tabManager;

    private File profilesFile;
    private FileConfiguration profilesConfig;

    private BukkitTask sessionTask;
    private BukkitTask aiTask;
    private BukkitTask chatQueueTask;
    private BukkitTask spontaneousChatTask;

    private boolean pluginEnabled;
    private boolean showInTab;
    private boolean countInServerOnline;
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
    private boolean miningEnabled;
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

        this.dictionary = new FastDictionary(this.phrasePools);
        this.brain = new HumanBrain();
        this.tabManager = new TabSyncManager();

        for (String cmdName : List.of("fakeplayers", "fp")) {
            var cmd = getCommand(cmdName);
            if (cmd != null) {
                cmd.setExecutor(this);
                cmd.setTabCompleter(this);
            }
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
        getLogger().info("ChaosFakePlayers запущено. Активных игроков: " + activeBots.size());
    }

    @Override
    public void onDisable() {
        stopTasks();
        saveAllProfiles();
        for (FakePlayerSession session : new ArrayList<>(activeBots.values())) {
            despawnFakePlayer(session, false, false, false);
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
        this.resourceSearchRadius = Math.max(10, cfg.getInt("survival.resource-search-radius", 36));
        this.blockBreakIntervalTicks = Math.max(6, cfg.getInt("survival.block-break-interval-ticks", 16));
        this.woodcuttingEnabled = cfg.getBoolean("survival.woodcutting.enabled", true);
        this.miningEnabled = cfg.getBoolean("survival.mining.enabled", true);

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
        this.autoReactionCooldownTicks = Math.max(100, cfg.getInt("auto-reactions.cooldown-ticks", 700));
        this.reactOnKill = cfg.getBoolean("auto-reactions.on-kill.enabled", true);
        this.reactOnKillChance = clamp01(cfg.getDouble("auto-reactions.on-kill.chance", 0.45));
        this.reactOnHurtOrLowHp = cfg.getBoolean("auto-reactions.on-hurt-or-low-hp.enabled", true);
        this.reactOnHurtChance = clamp01(cfg.getDouble("auto-reactions.on-hurt-or-low-hp.chance", 0.40));
        this.reactOnNearbyEntity = cfg.getBoolean("auto-reactions.on-nearby-entity.enabled", true);
        this.nearbyEntityRadius = Math.max(3.0, cfg.getDouble("auto-reactions.on-nearby-entity.radius", 12.0));
        this.reactOnNearbyChance = clamp01(cfg.getDouble("auto-reactions.on-nearby-entity.chance", 0.12));
        this.reactOnChatMentionOrQuestion = cfg.getBoolean("auto-reactions.on-chat-mention-or-question.enabled", true);
        this.reactOnChatChance = clamp01(cfg.getDouble("auto-reactions.on-chat-mention-or-question.chance", 0.40));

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

        this.chatEnabled = cfg.getBoolean("chat.enabled", true);
        this.replyDelayMinTicks = Math.max(30, cfg.getInt("chat.reply-delay-ticks.min", 50));
        this.replyDelayMaxTicks = Math.max(this.replyDelayMinTicks, cfg.getInt("chat.reply-delay-ticks.max", 140));
        this.reactToPlayerChatChance = clamp01(cfg.getDouble("chat.react-to-player-chat-chance", 0.25));
        this.spontaneousIntervalTicks = Math.max(5400, cfg.getInt("chat.spontaneous-message-interval-ticks", 6800));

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
        if (this.tabManager != null) {
            this.tabManager.invalidateCache();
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
    }

    private void stopTasks() {
        cancelTask(sessionTask);
        cancelTask(aiTask);
        cancelTask(chatQueueTask);
        cancelTask(spontaneousChatTask);
        sessionTask = null;
        aiTask = null;
        chatQueueTask = null;
        spontaneousChatTask = null;
    }

    private void cancelTask(BukkitTask t) {
        if (t != null) t.cancel();
    }

    private void tickSessions() {
        if (!pluginEnabled) return;

        long now = System.currentTimeMillis();
        for (FakePlayerSession session : new ArrayList<>(activeBots.values())) {
            if (now >= session.sessionEndEpochMs) {
                sendPhrase(session, "farewells", null, null);
                despawnFakePlayer(session, broadcastJoinQuit, true, false);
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

        LivingEntity body = spawnMannequinOrFallbackBody(spawnLoc, nick);
        if (body == null) return null;

        applySkinRestorerSkin(nick);

        int durationMinutes = ThreadLocalRandom.current().nextInt(sessionMinMinutes, sessionMaxMinutes + 1);
        long endMs = System.currentTimeMillis() + durationMinutes * 60_000L;

        UUID playerTabUuid = UUID.nameUUIDFromBytes(("ChaosFakePlayer:" + nick).getBytes(StandardCharsets.UTF_8));
        FakePlayerSession session = new FakePlayerSession(playerTabUuid, body.getUniqueId(), nick, arch, endMs);

        // Абсолютно нульовий старт без ресурсів
        session.logs = 0;
        session.ironIngots = 0;
        session.diamonds = 0;
        session.enderPearls = 0;
        session.food = 0;
        session.saplings = 0;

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

        brain.evaluateAndDecide(body, session, System.currentTimeMillis());
        activeBots.put(body.getUniqueId(), session);
        botsByNameLower.put(nick.toLowerCase(Locale.ROOT), session);

        if (showInTab) {
            tabManager.syncSessionForAll(session, true);
        }

        if (broadcastJoinQuit) {
            String formatted = joinMessageTemplate.replace("{player}", nick);
            Bukkit.broadcast(miniMessage.deserialize(formatted));
        }

        return session;
    }

    private LivingEntity spawnMannequinOrFallbackBody(Location spawnLoc, String nick) {
        try {
            Class<?> mannequinClass = Class.forName("org.bukkit.entity.Mannequin");
            @SuppressWarnings("unchecked")
            Class<? extends LivingEntity> mClass = (Class<? extends LivingEntity>) mannequinClass;
            return spawnLoc.getWorld().spawn(spawnLoc, mClass, m -> {
                m.customName(Component.text(nick, NamedTextColor.WHITE));
                m.setCustomNameVisible(false);
                m.setRemoveWhenFarAway(false);
                m.setPersistent(true);
                m.setSilent(true);

                AttributeInstance maxHp = m.getAttribute(Attribute.MAX_HEALTH);
                if (maxHp != null) {
                    maxHp.setBaseValue(BOT_MAX_HP);
                    m.setHealth(BOT_MAX_HP);
                }

                try {
                    Method setImmovable = mannequinClass.getMethod("setImmovable", boolean.class);
                    setImmovable.invoke(m, false);
                } catch (Throwable ignored) {
                }

                clearInitialArmorAndGear(m);
            });
        } catch (Throwable ignored) {
            return spawnLoc.getWorld().spawn(spawnLoc, org.bukkit.entity.Zombie.class, z -> {
                z.customName(Component.text(nick, NamedTextColor.WHITE));
                z.setCustomNameVisible(false);
                z.setAI(false);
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

                clearInitialArmorAndGear(z);
            });
        }
    }

    private void applySkinRestorerSkin(String nickname) {
        if (SKIN_POOL.isEmpty()) return;
        String chosenSkin = SKIN_POOL.get(ThreadLocalRandom.current().nextInt(SKIN_POOL.size()));
        Bukkit.getScheduler().runTask(this, () -> {
            if (Bukkit.getPluginManager().isPluginEnabled("SkinsRestorer")) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "skin " + nickname + " " + chosenSkin);
            }
        });
    }

    private void despawnFakePlayer(FakePlayerSession session, boolean announceQuit, boolean saveProfile, boolean scheduleRespawnIn3Min) {
        if (session == null) return;
        activeBots.remove(session.entityId);
        botsByNameLower.remove(session.nickname.toLowerCase(Locale.ROOT));
        chatQueue.removeIf(item -> item.botEntityId.equals(session.entityId));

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
            tabManager.syncSessionForAll(session, false);
        }

        Entity entity = Bukkit.getEntity(session.entityId);
        if (entity != null && entity.isValid()) {
            entity.remove();
        }

        if (announceQuit && broadcastJoinQuit) {
            String formatted = quitMessageTemplate.replace("{player}", session.nickname);
            Bukkit.broadcast(miniMessage.deserialize(formatted));
        }

        if (scheduleRespawnIn3Min && pluginEnabled) {
            String nickCopy = session.nickname;
            String archCopy = session.archetype.name;
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (pluginEnabled && !botsByNameLower.containsKey(nickCopy.toLowerCase(Locale.ROOT))) {
                    spawnFakePlayer(nickCopy, archCopy);
                }
            }, RESPAWN_AFTER_DEATH_MS / 50L);
        }
    }

    private void clearInitialArmorAndGear(LivingEntity bot) {
        EntityEquipment eq = bot.getEquipment();
        if (eq == null) return;
        eq.setHelmet(null);
        eq.setChestplate(null);
        eq.setLeggings(null);
        eq.setBoots(null);
        eq.setItemInMainHand(null);
        eq.setItemInOffHand(null);
    }

    private void craftAndEquipFromInventory(LivingEntity bot, FakePlayerSession session) {
        EntityEquipment eq = bot.getEquipment();
        if (eq == null) return;

        if (session.diamonds >= 24) {
            session.diamonds -= 24;
            eq.setHelmet(new ItemStack(Material.DIAMOND_HELMET));
            eq.setChestplate(new ItemStack(Material.DIAMOND_CHESTPLATE));
            eq.setLeggings(new ItemStack(Material.DIAMOND_LEGGINGS));
            eq.setBoots(new ItemStack(Material.DIAMOND_BOOTS));
            if (session.diamonds >= 2) {
                session.diamonds -= 2;
                eq.setItemInMainHand(new ItemStack(Material.DIAMOND_SWORD));
            }
        } else if (session.ironIngots >= 24 && (eq.getChestplate() == null || eq.getChestplate().getType() != Material.DIAMOND_CHESTPLATE)) {
            session.ironIngots -= 24;
            eq.setHelmet(new ItemStack(Material.IRON_HELMET));
            eq.setChestplate(new ItemStack(Material.IRON_CHESTPLATE));
            eq.setLeggings(new ItemStack(Material.IRON_LEGGINGS));
            eq.setBoots(new ItemStack(Material.IRON_BOOTS));
            if (session.ironIngots >= 2) {
                session.ironIngots -= 2;
                eq.setItemInMainHand(new ItemStack(Material.IRON_SWORD));
            }
        } else if (session.logs >= 12 && eq.getChestplate() == null) {
            session.logs -= 6;
            eq.setHelmet(new ItemStack(Material.LEATHER_HELMET));
            eq.setChestplate(new ItemStack(Material.LEATHER_CHESTPLATE));
            eq.setLeggings(new ItemStack(Material.LEATHER_LEGGINGS));
            eq.setBoots(new ItemStack(Material.LEATHER_BOOTS));
            eq.setItemInMainHand(new ItemStack(Material.WOODEN_SWORD));
        }

        if (eq.getItemInMainHand() == null || eq.getItemInMainHand().getType().isAir()) {
            if (session.ironIngots >= 3) {
                session.ironIngots -= 3;
                eq.setItemInMainHand(new ItemStack(Material.IRON_PICKAXE));
            } else if (session.logs >= 3) {
                session.logs -= 3;
                eq.setItemInMainHand(new ItemStack(Material.WOODEN_PICKAXE));
            }
        }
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
        if (!pluginEnabled) return;
        Player joined = event.getPlayer();
        if (botsByNameLower.containsKey(joined.getName().toLowerCase(Locale.ROOT))) return;

        if (showInTab) {
            for (FakePlayerSession botSession : activeBots.values()) {
                tabManager.sendToViewer(joined, botSession, true);
            }
        }

        if (!chatEnabled || activeBots.isEmpty()) return;
        if (ThreadLocalRandom.current().nextDouble() < 0.25) {
            List<FakePlayerSession> candidates = new ArrayList<>(activeBots.values());
            FakePlayerSession bot = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
            String line = formatPhrase(pickRandom("greetings"), joined.getName(), null);
            queueChat(bot, joined.getName(), line, 55L);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRealPlayerQuit(PlayerQuitEvent event) {
        chatQueue.removeIf(item -> event.getPlayer().getName().equalsIgnoreCase(item.targetPlayerName));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        if (!pluginEnabled || !chatEnabled || activeBots.isEmpty()) return;

        Player sender = event.getPlayer();
        String rawMessage = event.getMessage();
        if (rawMessage == null || rawMessage.isBlank()) return;

        MessageContext ctx = analyzeIncomingMessage(sender.getName(), rawMessage);

        List<FakePlayerSession> responders = new ArrayList<>();
        for (FakePlayerSession bot : activeBots.values()) {
            boolean mentionedDirectly = ctx.mentionedNamesLower.contains(bot.nickname.toLowerCase(Locale.ROOT));
            double effectiveChance = reactOnChatMentionOrQuestion
                    ? Math.min(1.0, reactToPlayerChatChance * 0.5 + reactOnChatChance * 0.5)
                    : reactToPlayerChatChance;
            double chance = mentionedDirectly ? 1.0 : effectiveChance;

            if (mentionedDirectly || ThreadLocalRandom.current().nextDouble() <= chance) {
                responders.add(bot);
            }
        }

        if (responders.isEmpty()) return;

        FakePlayerSession chosenBot = responders.get(ThreadLocalRandom.current().nextInt(responders.size()));
        applyIntentReactionToBot(chosenBot, ctx);

        long delay = ThreadLocalRandom.current().nextInt(replyDelayMinTicks, replyDelayMaxTicks + 1);
        String reply = dictionary.composeHumanReply(chosenBot, ctx);
        if (reply != null && !reply.isBlank()) {
            queueChat(chosenBot, sender.getName(), reply, delay);
        }
    }

    private MessageContext analyzeIncomingMessage(String senderName, String rawText) {
        String lower = rawText.toLowerCase(Locale.ROOT).trim();
        Set<String> tokens = new LinkedHashSet<>(Arrays.asList(SPLIT_PATTERN.split(lower)));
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
        String topic = dictionary.detectTopic(tokens);

        return new MessageContext(senderName, rawText, lower, tokens, mentionedLower, intent, topic);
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
                if (pvpEnabled) {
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

    private void tickSpontaneousChat() {
        if (!pluginEnabled || !chatEnabled || activeBots.isEmpty()) return;
        if (ThreadLocalRandom.current().nextDouble() > 0.30) return;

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

        String rawPhrase = pickRandom(category);
        String formatted = formatPhrase(rawPhrase,
                onlinePlayer != null ? onlinePlayer.getName() : speaker.nickname,
                onlinePlayer != null ? onlinePlayer.getName() : "игрок");
        queueChat(speaker, null, formatted, 20L);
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

            broadcastBotMessage(bot.nickname, item.message);
        }
    }

    private void queueChat(FakePlayerSession bot, String targetPlayerName, String message, long delayTicks) {
        if (!chatEnabled || bot == null || message == null || message.isBlank()) return;
        long delayMs = Math.max(300L, delayTicks * 50L);
        chatQueue.add(new PendingChatReply(bot.entityId, targetPlayerName, message, System.currentTimeMillis() + delayMs));
    }

    private void sendPhrase(FakePlayerSession bot, String category, String playerPlaceholder, String targetBotPlaceholder) {
        if (!chatEnabled || bot == null) return;
        String raw = pickRandom(category);
        if (raw == null || raw.isBlank()) return;
        String text = formatPhrase(raw, playerPlaceholder, targetBotPlaceholder);
        broadcastBotMessage(bot.nickname, text);
    }

    private void broadcastBotMessage(String nickname, String message) {
        Component msgComponent = Component.text("• ", NamedTextColor.WHITE)
                .append(Component.text(nickname, NamedTextColor.WHITE))
                .append(Component.text(" » ", NamedTextColor.GOLD))
                .append(Component.text(message, NamedTextColor.GRAY));
        Bukkit.broadcast(msgComponent);
    }

    private void tickSurvivalAndRaiding() {
        if (!pluginEnabled || activeBots.isEmpty()) return;
        long now = System.currentTimeMillis();

        for (FakePlayerSession session : new ArrayList<>(activeBots.values())) {
            Entity raw = Bukkit.getEntity(session.entityId);
            if (!(raw instanceof LivingEntity bot) || !bot.isValid() || bot.isDead()) {
                continue;
            }

            if (now >= session.nextDecisionEpochMs) {
                brain.evaluateAndDecide(bot, session, now);
            }

            if (session.food > 0 && bot.getHealth() < BOT_MAX_HP - 2.0) {
                session.food--;
                bot.setHealth(Math.min(BOT_MAX_HP, bot.getHealth() + 4.0));
            }

            craftAndEquipFromInventory(bot, session);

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

    private void handleAutoReactions(LivingEntity bot, FakePlayerSession session, long now) {
        if (now < session.nextAutoReactionEpochMs) return;

        if (reactOnNearbyEntity && ThreadLocalRandom.current().nextDouble() < reactOnNearbyChance) {
            for (Entity near : bot.getNearbyEntities(nearbyEntityRadius, nearbyEntityRadius, nearbyEntityRadius)) {
                if (near instanceof Player p && !botsByNameLower.containsKey(p.getName().toLowerCase(Locale.ROOT))) {
                    session.nextAutoReactionEpochMs = now + autoReactionCooldownTicks * 50L;
                    String line = formatPhrase(pickRandom("ask-owner-and-players"), p.getName(), p.getName());
                    queueChat(session, p.getName(), line, 30L);
                    break;
                }
            }
        }
    }

    private void tickRaidBehavior(LivingEntity bot, FakePlayerSession session, long now) {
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
        }

        Location targetLoc = session.activeRaidTargetLoc;
        if (!targetLoc.getWorld().equals(bot.getWorld())) {
            session.activeRaidTargetLoc = null;
            return;
        }

        double distSq = bot.getLocation().distanceSquared(targetLoc);
        if (distSq > 9.0) {
            walkStepWithJump(bot, targetLoc, 0.28);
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

    private void tickMiningBehavior(LivingEntity bot, FakePlayerSession session, long now) {
        if (!miningEnabled) {
            session.currentGoal = BotGoal.CHOP_WOOD;
            return;
        }

        if (session.targetBlockLoc == null || !isPriorityOre(session.targetBlockLoc.getBlock().getType())) {
            session.targetBlockLoc = findNearestBlock(bot.getLocation(), resourceSearchRadius, this::isPriorityOre);
        }

        if (session.targetBlockLoc == null) {
            Location dest = session.waypointLoc != null ? session.waypointLoc
                    : bot.getLocation().clone().add(bot.getLocation().getDirection().multiply(6.0));
            walkStepWithJump(bot, dest, 0.26);
            return;
        }

        Location oreLoc = session.targetBlockLoc;
        if (bot.getLocation().distanceSquared(oreLoc) > 9.0) {
            walkStepWithJump(bot, oreLoc, 0.28);
            return;
        }

        if (now - session.lastBlockActionMs >= blockBreakIntervalTicks * 50L) {
            session.lastBlockActionMs = now;
            Block oreBlock = oreLoc.getBlock();
            if (isPriorityOre(oreBlock.getType())) {
                String matName = oreBlock.getType().name();
                if (matName.contains("IRON")) {
                    session.ironIngots += 1;
                } else if (matName.contains("DIAMOND")) {
                    session.diamonds += 1;
                }
                bot.swingMainHand();
                oreBlock.breakNaturally();
                session.oresMined++;
                session.targetBlockLoc = null;
                session.waypointLoc = null;
            } else {
                session.targetBlockLoc = null;
            }
        }
    }

    private void tickWoodcuttingBehavior(LivingEntity bot, FakePlayerSession session, long now) {
        if (!woodcuttingEnabled) {
            session.currentGoal = BotGoal.MINE_ORES;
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
            walkStepWithJump(bot, logLoc, 0.28);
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
                session.saplings += 1;
                session.food += 1;
                if (logBlock.getRelative(0, -1, 0).getType().isSolid()) {
                    logBlock.setType(Material.OAK_SAPLING, false);
                }
                session.targetBlockLoc = null;
                session.waypointLoc = null;
            } else {
                session.targetBlockLoc = null;
            }
        }
    }

    private void tickBuildingBehavior(LivingEntity bot, FakePlayerSession session, long now) {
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

        session.structuresBuilt++;
        session.waypointLoc = null;
        session.currentGoal = BotGoal.MINE_ORES;
    }

    private void tickDimensionGoal(LivingEntity bot, FakePlayerSession session, boolean nether) {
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
            }
            session.currentGoal = BotGoal.MINE_ORES;
        }
    }

    private void tickTradeBehavior(LivingEntity bot, FakePlayerSession session) {
        if (!tradingEnabled) {
            session.currentGoal = BotGoal.MINE_ORES;
            return;
        }
        Player nearest = findNearestPlayer(bot.getLocation(), maxTradeDistance * 2.0);
        if (nearest != null) {
            walkStepWithJump(bot, nearest.getLocation(), 0.25);
        } else {
            session.currentGoal = BotGoal.MINE_ORES;
        }
    }

    private void tickRoamOrHunt(LivingEntity bot, FakePlayerSession session) {
        if (pvpEnabled && ThreadLocalRandom.current().nextDouble() < randomAttackChance * 0.12) {
            LivingEntity candidate = findHostileOrPlayerTarget(bot, session, 16.0);
            if (candidate != null) {
                session.combatTargetId = candidate.getUniqueId();
                return;
            }
        }

        if (session.waypointLoc == null) {
            brain.evaluateAndDecide(bot, session, System.currentTimeMillis());
        }
        if (session.waypointLoc != null) {
            walkStepWithJump(bot, session.waypointLoc, 0.26);
        }
    }

    private LivingEntity resolveCombatTarget(LivingEntity bot, FakePlayerSession session) {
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

    private void performMeleeAttack(LivingEntity bot, FakePlayerSession session, LivingEntity target, long now) {
        Vector dir = target.getLocation().toVector().subtract(bot.getLocation().toVector());
        if (dir.lengthSquared() > 0.0001) {
            Location look = bot.getLocation().clone().setDirection(dir);
            bot.setRotation(look.getYaw(), look.getPitch());
        }

        double distSq = bot.getLocation().distanceSquared(target.getLocation());
        if (distSq > 2.9 * 2.9) {
            walkStepWithJump(bot, target.getLocation(), 0.30);
            return;
        }

        bot.setVelocity(new Vector(0, bot.getVelocity().getY(), 0));
        if (now - session.lastAttackEpochMs >= 650L) {
            session.lastAttackEpochMs = now;
            bot.swingMainHand();
            target.damage(6.5, bot);
        }
    }

    private void retreatBot(LivingEntity bot, FakePlayerSession session) {
        session.combatTargetId = null;
        double angle = ThreadLocalRandom.current().nextDouble() * Math.PI * 2.0;
        Location escape = bot.getLocation().clone().add(Math.cos(angle) * 9.0, 0, Math.sin(angle) * 9.0);
        walkStepWithJump(bot, escape, 0.32);

        long now = System.currentTimeMillis();
        if (autoReactionsEnabled && reactOnHurtOrLowHp && now >= session.nextAutoReactionEpochMs
                && ThreadLocalRandom.current().nextDouble() < reactOnHurtChance) {
            session.nextAutoReactionEpochMs = now + autoReactionCooldownTicks * 50L;
            queueChat(session, null, pickRandom("reactions-on-hurt"), 15L);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBotDamaged(EntityDamageEvent event) {
        LivingEntity bot = activeBots.containsKey(event.getEntity().getUniqueId())
                ? (LivingEntity) event.getEntity()
                : null;
        if (bot == null) return;
        FakePlayerSession session = activeBots.get(bot.getUniqueId());
        if (session == null) return;

        if (event instanceof EntityDamageByEntityEvent byEntity && byEntity.getDamager() instanceof LivingEntity attacker) {
            if (!(attacker instanceof Player p && botsByNameLower.containsKey(p.getName().toLowerCase(Locale.ROOT)))) {
                session.combatTargetId = attacker.getUniqueId();
                if (helpAllyInCombat) {
                    for (FakePlayerSession allyBot : activeBots.values()) {
                        if (allyBot.allies.contains(session.nickname)) {
                            allyBot.combatTargetId = attacker.getUniqueId();
                        }
                    }
                }
            }
        }

        bot.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, bot.getLocation().add(0, 1.0, 0), 4, 0.2, 0.2, 0.2, 0.04);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity dead = event.getEntity();
        FakePlayerSession deadBot = activeBots.get(dead.getUniqueId());
        if (deadBot != null) {
            populateBotDeathDrops(event.getDrops(), deadBot);
            String deathMessage = buildPlayerLikeDeathMessage(deadBot, dead.getLastDamageCause());
            Bukkit.broadcast(Component.text(deathMessage, NamedTextColor.GRAY));
            despawnFakePlayer(deadBot, broadcastJoinQuit, true, true);
            return;
        }

        LivingEntity killer = dead.getKiller();
        if (killer != null) {
            FakePlayerSession killerBot = activeBots.get(killer.getUniqueId());
            if (killerBot != null) {
                killerBot.killsCount++;
                killerBot.enderPearls += 1;
                killerBot.food += 2;
                if (autoReactionsEnabled && reactOnKill && ThreadLocalRandom.current().nextDouble() < reactOnKillChance) {
                    queueChat(killerBot, dead.getName(), pickRandom("reactions-on-kill"), 20L);
                }
            }
        }
    }

    private void populateBotDeathDrops(List<ItemStack> drops, FakePlayerSession bot) {
        if (bot.logs > 0) drops.add(new ItemStack(Material.OAK_LOG, Math.min(24, bot.logs)));
        if (bot.ironIngots > 0) drops.add(new ItemStack(Material.IRON_INGOT, Math.min(12, bot.ironIngots)));
        if (bot.diamonds > 0) drops.add(new ItemStack(Material.DIAMOND, Math.min(6, bot.diamonds)));
        if (bot.enderPearls > 0) drops.add(new ItemStack(Material.ENDER_PEARL, Math.min(6, bot.enderPearls)));
        if (bot.food > 0) drops.add(new ItemStack(Material.COOKED_BEEF, Math.min(8, bot.food)));
    }

    private String buildPlayerLikeDeathMessage(FakePlayerSession deadBot, EntityDamageEvent lastDamage) {
        if (lastDamage instanceof EntityDamageByEntityEvent byEntity && byEntity.getDamager() instanceof LivingEntity attacker) {
            String attackerName = resolveDisplayName(attacker);
            ItemStack weapon = attacker.getEquipment() != null ? attacker.getEquipment().getItemInMainHand() : null;
            if (weapon != null && !weapon.getType().isAir()) {
                return deadBot.nickname + " был убит " + attackerName + " используя " + prettifyMaterial(weapon.getType());
            }
            return deadBot.nickname + " был убит " + attackerName;
        }

        EntityDamageEvent.DamageCause cause = lastDamage != null ? lastDamage.getCause() : EntityDamageEvent.DamageCause.CUSTOM;
        return switch (cause) {
            case LAVA -> deadBot.nickname + " пытался поплавать в лаве";
            case FIRE, FIRE_TICK -> deadBot.nickname + " сгорел дотла";
            case FALL -> deadBot.nickname + " разбился насмерть";
            case BLOCK_EXPLOSION, ENTITY_EXPLOSION -> deadBot.nickname + " был взорван";
            case DROWNING -> deadBot.nickname + " утонул";
            case VOID -> deadBot.nickname + " выпал из мира";
            case MAGIC, POISON -> deadBot.nickname + " пал от магии";
            default -> deadBot.nickname + " погиб";
        };
    }

    private String resolveDisplayName(LivingEntity entity) {
        FakePlayerSession bot = activeBots.get(entity.getUniqueId());
        if (bot != null) return bot.nickname;
        if (entity instanceof Player p) return p.getName();
        return prettifyMaterialName(entity.getType().name());
    }

    private String prettifyMaterial(Material mat) {
        return prettifyMaterialName(mat.name());
    }

    private String prettifyMaterialName(String raw) {
        String[] parts = raw.toLowerCase(Locale.ROOT).split("_");
        return Arrays.stream(parts)
                .filter(s -> !s.isBlank())
                .map(s -> Character.toUpperCase(s.charAt(0)) + s.substring(1))
                .collect(Collectors.joining(" "));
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

    private Location findSpawnLocation() {
        World overworld = Bukkit.getWorlds().stream()
                .filter(w -> w.getEnvironment() == World.Environment.NORMAL)
                .findFirst()
                .orElse(Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0));
        if (overworld == null) return null;

        Location spawn = overworld.getSpawnLocation();
        int dx = ThreadLocalRandom.current().nextInt(-4, 5);
        int dz = ThreadLocalRandom.current().nextInt(-4, 5);
        int x = spawn.getBlockX() + dx;
        int z = spawn.getBlockZ() + dz;
        int y = overworld.getHighestBlockYAt(x, z) + 1;
        return new Location(overworld, x + 0.5, y, z + 0.5);
    }

    private Location findNearestBlock(Location origin, int radius, Predicate<Material> matcher) {
        World world = origin.getWorld();
        if (world == null) return null;
        int ox = origin.getBlockX();
        int oy = origin.getBlockY();
        int oz = origin.getBlockZ();

        Location best = null;
        double bestDistSq = Double.MAX_VALUE;

        int r = Math.min(radius, 22);
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -6; dy <= 8; dy++) {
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

    private LivingEntity findHostileOrPlayerTarget(LivingEntity bot, FakePlayerSession session, double radius) {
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

    private void walkStepWithJump(LivingEntity bot, Location dest, double speed) {
        Location cur = bot.getLocation();
        Vector delta = dest.toVector().subtract(cur.toVector());
        delta.setY(0);
        if (delta.lengthSquared() < 0.04) {
            bot.setVelocity(new Vector(0, bot.getVelocity().getY(), 0));
            return;
        }

        Vector unit = delta.normalize();
        Location look = cur.clone().setDirection(unit);
        bot.setRotation(look.getYaw(), look.getPitch());

        Block frontFoot = cur.clone().add(unit.clone().multiply(0.85)).getBlock();
        Block frontAboveFoot = frontFoot.getRelative(0, 1, 0);
        Block frontHead = frontFoot.getRelative(0, 2, 0);

        double vy = bot.getVelocity().getY();
        boolean obstacle1BlockHigh = !frontFoot.isPassable() && frontAboveFoot.isPassable() && frontHead.isPassable();
        if ((obstacle1BlockHigh || dest.getY() - cur.getY() > 0.45) && bot.isOnGround()) {
            vy = 0.45;
        }

        Vector horiz = unit.multiply(speed);
        bot.setVelocity(new Vector(horiz.getX(), vy, horiz.getZ()));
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

    private String pickRandom(String category) {
        List<String> pool = phrasePools.get(category);
        if (pool == null || pool.isEmpty()) {
            return "погнали посмотрим что тут";
        }
        return pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
    }

    private String formatPhrase(String template, String playerName, String targetBotName) {
        if (template == null) return "";
        String out = template;
        if (playerName != null) out = out.replace("{player}", playerName);
        if (targetBotName != null) out = out.replace("{target_bot}", targetBotName).replace("{sender_bot}", targetBotName);
        return out;
    }

    private Location resolveTeleportDestination(CommandSender sender, String targetArg) {
        if (targetArg != null && !targetArg.isBlank()) {
            FakePlayerSession botDest = botsByNameLower.get(targetArg.toLowerCase(Locale.ROOT));
            if (botDest != null) {
                Entity e = Bukkit.getEntity(botDest.entityId);
                if (e != null && e.isValid()) return e.getLocation().clone();
            }
            Player pDest = Bukkit.getPlayerExact(targetArg);
            if (pDest != null && pDest.isOnline()) {
                return pDest.getLocation().clone();
            }
        }
        if (sender instanceof Player p) {
            return p.getLocation().clone();
        }
        return null;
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

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("chaosfakeplayers.admin")) {
            sender.sendMessage(miniMessage.deserialize(msgPrefix + msgNoPermission));
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(miniMessage.deserialize(msgPrefix
                    + "<gray>Команды: <white>/" + label + " <spawn|remove|clear|list|profile|goal|alliance|trade|tp|reload>"));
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
            case "tp" -> {
                if (args.length < 2) {
                    sender.sendMessage(miniMessage.deserialize(msgPrefix
                            + "<red>Использование: <white>/" + label + " tp <all|ник_бота> [до_кого_например_Infernus]"));
                    return true;
                }

                String whoArg = args[1];
                String destArg = args.length >= 3 ? args[2] : null;
                Location destination = resolveTeleportDestination(sender, destArg);
                if (destination == null) {
                    sender.sendMessage(miniMessage.deserialize(msgPrefix + "<red>Не удалось определить точку телепортации."));
                    return true;
                }

                if (whoArg.equalsIgnoreCase("all")) {
                    int moved = 0;
                    for (FakePlayerSession botSession : activeBots.values()) {
                        Entity body = Bukkit.getEntity(botSession.entityId);
                        if (body != null && body.isValid()) {
                            botSession.waypointLoc = destination.clone();
                            body.teleport(destination.clone().add(
                                    ThreadLocalRandom.current().nextDouble(-1.5, 1.5),
                                    0.1,
                                    ThreadLocalRandom.current().nextDouble(-1.5, 1.5)
                            ));
                            moved++;
                        }
                    }
                    sender.sendMessage(miniMessage.deserialize(msgPrefix
                            + "<green>Телепортировано ботов: <white>" + moved));
                } else {
                    FakePlayerSession targetBot = botsByNameLower.get(whoArg.toLowerCase(Locale.ROOT));
                    if (targetBot == null) {
                        sender.sendMessage(miniMessage.deserialize(msgPrefix + "<red>Такого бота нет в сети."));
                        return true;
                    }
                    Entity body = Bukkit.getEntity(targetBot.entityId);
                    if (body != null && body.isValid()) {
                        targetBot.waypointLoc = destination.clone();
                        body.teleport(destination);
                        sender.sendMessage(miniMessage.deserialize(msgPrefix
                                + "<green>Телепортирован <white>" + targetBot.nickname));
                    }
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
                despawnFakePlayer(target, broadcastJoinQuit, true, false);
                sender.sendMessage(miniMessage.deserialize(msgPrefix + msgRemoved.replace("{player}", target.nickname)));
            }
            case "clear" -> {
                int count = activeBots.size();
                for (FakePlayerSession s : new ArrayList<>(activeBots.values())) {
                    despawnFakePlayer(s, false, true, false);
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
                        .map(s -> "<white>" + s.nickname + " <gray>(<yellow>" + s.archetype.name + "<gray>)")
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
                        + " <gray>| Мысль: <white>" + s.lastThought
                        + " <gray>| Цель: <green>" + s.currentGoal.name()
                        + " <gray>| Дерева: <white>" + s.logs
                        + " <gray>| Железа: <white>" + s.ironIngots
                        + " <gray>| Алмазов: <white>" + s.diamonds));
            }
            case "goal" -> {
                if (args.length < 3) {
                    sender.sendMessage(miniMessage.deserialize(msgPrefix + "<red>Использование: /" + label + " goal <ник|all> <цель>"));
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
                    sender.sendMessage(miniMessage.deserialize(msgPrefix + "<red>Использование: /" + label + " alliance <ник_бота> <игрок>"));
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
                    + "<gray>Команды: <white>/" + label + " <spawn|remove|clear|list|profile|goal|alliance|trade|tp|reload>"));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission("chaosfakeplayers.admin")) return Collections.emptyList();
        if (args.length == 1) {
            return List.of("spawn", "remove", "clear", "list", "profile", "goal", "alliance", "trade", "tp", "reload").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("remove") || args[0].equalsIgnoreCase("profile")
                || args[0].equalsIgnoreCase("goal") || args[0].equalsIgnoreCase("alliance") || args[0].equalsIgnoreCase("tp"))) {
            List<String> options = new ArrayList<>();
            if (args[0].equalsIgnoreCase("goal") || args[0].equalsIgnoreCase("tp")) {
                options.add("all");
            }
            activeBots.values().forEach(b -> options.add(b.nickname));
            Bukkit.getOnlinePlayers().forEach(p -> options.add(p.getName()));
            return options.stream()
                    .distinct()
                    .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("tp")) {
            List<String> targets = new ArrayList<>();
            activeBots.values().forEach(b -> targets.add(b.nickname));
            Bukkit.getOnlinePlayers().forEach(p -> targets.add(p.getName()));
            return targets.stream()
                    .distinct()
                    .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(args[2].toLowerCase(Locale.ROOT)))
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

    /**
     * Оптимізований Tab-менеджер: кешує методи рефлексії один раз і коректно відправляє пакети.
     */
    private static final class TabSyncManager {
        private boolean initialized = false;
        private boolean available = false;
        private Method getHandleMethod;
        private Field connectionField;
        private Method sendPacketMethod;
        private Constructor<?> profileCtor;
        private Constructor<?> addPacketCtor;
        private Constructor<?> removePacketCtor;
        private EnumSet<?> addActionSet;
        private Enum<?> survivalGameType;
        private Method fromStringOrNullMethod;
        private Constructor<?> entry8Ctor;
        private Constructor<?> entry7Ctor;

        void invalidateCache() {
            initialized = false;
            available = false;
        }

        private void ensureInit() {
            if (initialized) return;
            initialized = true;
            try {
                String version = Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
                Class<?> craftPlayerClass = Class.forName("org.bukkit.craftbukkit." + version + ".entity.CraftPlayer");
                getHandleMethod = craftPlayerClass.getMethod("getHandle");

                Class<?> updatePacketClass = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket");
                @SuppressWarnings("unchecked")
                Class<Enum> actionEnumClass = (Class<Enum>) Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket$Action");
                Class<?> entryClass = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket$Entry");
                Class<?> gameProfileClass = Class.forName("com.mojang.authlib.GameProfile");
                @SuppressWarnings("unchecked")
                Class<Enum> gameTypeClass = (Class<Enum>) Class.forName("net.minecraft.world.level.GameType");
                Class<?> craftChatMessageClass = Class.forName("org.bukkit.craftbukkit." + version + ".util.CraftChatMessage");
                Class<?> removePacketClass = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket");

                profileCtor = gameProfileClass.getConstructor(UUID.class, String.class);
                addActionSet = EnumSet.of(Enum.valueOf(actionEnumClass, "ADD_PLAYER"));
                survivalGameType = Enum.valueOf(gameTypeClass, "SURVIVAL");
                fromStringOrNullMethod = craftChatMessageClass.getMethod("fromStringOrNull", String.class);
                addPacketCtor = updatePacketClass.getConstructor(EnumSet.class, List.class);
                removePacketCtor = removePacketClass.getConstructor(List.class);

                for (Constructor<?> ctor : entryClass.getDeclaredConstructors()) {
                    Class<?>[] p = ctor.getParameterTypes();
                    if (p.length == 8) {
                        ctor.setAccessible(true);
                        entry8Ctor = ctor;
                    } else if (p.length == 7) {
                        ctor.setAccessible(true);
                        entry7Ctor = ctor;
                    }
                }
                available = (entry8Ctor != null || entry7Ctor != null);
            } catch (Throwable ignored) {
                available = false;
            }
        }

        void syncSessionForAll(FakePlayerSession session, boolean add) {
            ensureInit();
            if (!available) return;
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                sendToViewer(viewer, session, add);
            }
        }

        void sendToViewer(Player viewer, FakePlayerSession session, boolean add) {
            ensureInit();
            if (!available || viewer == null || !viewer.isOnline()) return;
            try {
                Object handle = getHandleMethod.invoke(viewer);
                if (connectionField == null) {
                    connectionField = findField(handle.getClass(), "connection", "playerConnection", "c");
                    if (connectionField != null) connectionField.setAccessible(true);
                }
                if (connectionField == null) return;
                Object conn = connectionField.get(handle);
                if (conn == null) return;

                if (sendPacketMethod == null) {
                    sendPacketMethod = findMethod(conn.getClass(), "send", "sendPacket", "a",
                            Class.forName("net.minecraft.network.protocol.Packet"));
                }
                if (sendPacketMethod == null) return;

                Object packet;
                if (add) {
                    Object profile = profileCtor.newInstance(session.sessionId, session.nickname);
                    Object displayName = fromStringOrNullMethod.invoke(null, session.nickname);
                    Object entry = (entry8Ctor != null)
                            ? entry8Ctor.newInstance(session.sessionId, profile, true, 25, survivalGameType, displayName, true, 0)
                            : entry7Ctor.newInstance(session.sessionId, profile, true, 25, survivalGameType, displayName, 0);
                    packet = addPacketCtor.newInstance(addActionSet, List.of(entry));
                } else {
                    packet = removePacketCtor.newInstance(List.of(session.sessionId));
                }
                sendPacketMethod.invoke(conn, packet);
            } catch (Throwable ignored) {
            }
        }

        private static Field findField(Class<?> clazz, String... names) {
            for (String name : names) {
                try {
                    return clazz.getField(name);
                } catch (NoSuchFieldException ignored) {
                    try {
                        return clazz.getDeclaredField(name);
                    } catch (NoSuchFieldException ignored2) {
                    }
                }
            }
            return null;
        }

        private static Method findMethod(Class<?> clazz, String name1, String name2, String name3, Class<?> paramType) {
            for (String n : new String[]{name1, name2, name3}) {
                try {
                    return clazz.getMethod(n, paramType);
                } catch (NoSuchMethodException ignored) {
                }
            }
            return null;
        }
    }

    /**
     * Швидкий словник та людська мовна логіка без "ШІ-канцеляриту".
     */
    private static final class FastDictionary {
        private final Map<MessageIntent, Set<String>> intentKeywords = new EnumMap<>(MessageIntent.class);
        private final Map<String, Set<String>> topicKeywords = new HashMap<>();
        private final Set<String> knownWords = new HashSet<>();
        private final Map<String, List<String>> phrasePools;

        FastDictionary(Map<String, List<String>> phrasePools) {
            this.phrasePools = phrasePools;
            seedKeywords();
            rebuild(phrasePools);
        }

        private void seedKeywords() {
            intentKeywords.put(MessageIntent.GREETING, Set.of(
                    "привет", "прив", "ку", "куку", "здарова", "здорово", "хай", "йо", "салют", "приветы"
            ));
            intentKeywords.put(MessageIntent.ALLIANCE, Set.of(
                    "союз", "союзники", "тима", "тимиться", "вместе", "команда", "пати", "погнали", "пойдём", "пойдем"
            ));
            intentKeywords.put(MessageIntent.TRADE, Set.of(
                    "трейд", "торг", "торговать", "обмен", "обменяем", "обменяться", "куплю", "продам", "дам", "кидай"
            ));
            intentKeywords.put(MessageIntent.RAID_OR_PVP, Set.of(
                    "рейд", "рейдить", "пвп", "pvp", "атака", "нападай", "убью", "убить", "дуэль", "замес", "хата", "база"
            ));
            intentKeywords.put(MessageIntent.MINING, Set.of(
                    "шахта", "шахту", "копать", "копаю", "руда", "руды", "алмаз", "алмазы", "железо", "золото", "пещера", "лава"
            ));
            intentKeywords.put(MessageIntent.WOODCUTTING, Set.of(
                    "лес", "дерево", "деревья", "рубить", "доски", "брёвна", "бревна", "саженцы", "топор"
            ));
            intentKeywords.put(MessageIntent.BUILDING, Set.of(
                    "строй", "строить", "строю", "дом", "домик", "постройка", "базу", "печь", "печки", "сундук", "сундуки", "факел", "факелы", "ферма", "ферму"
            ));
            intentKeywords.put(MessageIntent.NETHER, Set.of(
                    "ад", "аду", "незер", "ифрит", "ифриты", "гаст", "кварц", "бастион", "крепость"
            ));
            intentKeywords.put(MessageIntent.END, Set.of(
                    "энд", "энде", "дракон", "перлы", "жемчуг", "элитры"
            ));
            intentKeywords.put(MessageIntent.FAREWELL, Set.of(
                    "пока", "бай", "офф", "выхожу", "спать", "гг"
            ));

            topicKeywords.put("creeper", Set.of("крипер", "криперы"));
            topicKeywords.put("privates", Set.of("приват", "территория", "грифер"));
            topicKeywords.put("xp", Set.of("опыт", "xp", "уровень"));
            topicKeywords.put("death", Set.of("смерть", "вещи", "выпадают"));
            topicKeywords.put("nether", intentKeywords.get(MessageIntent.NETHER));
            topicKeywords.put("end", intentKeywords.get(MessageIntent.END));
            topicKeywords.put("mining", intentKeywords.get(MessageIntent.MINING));
            topicKeywords.put("wood", intentKeywords.get(MessageIntent.WOODCUTTING));
            topicKeywords.put("building", intentKeywords.get(MessageIntent.BUILDING));
        }

        void rebuild(Map<String, List<String>> pools) {
            knownWords.clear();
            for (Set<String> set : intentKeywords.values()) knownWords.addAll(set);
            for (Set<String> set : topicKeywords.values()) knownWords.addAll(set);
            knownWords.addAll(List.of(
                    "как", "что", "где", "когда", "почему", "зачем", "кто", "сколько",
                    "подскажи", "подскажите", "помоги", "помогите", "можешь", "можно", "есть", "нет",
                    "броня", "меч", "кирка", "еда", "мясо", "яблоки", "портал", "выживание", "сервер", "хз", "го"
            ));
            if (pools != null) {
                for (List<String> lines : pools.values()) {
                    for (String line : lines) {
                        for (String token : SPLIT_PATTERN.split(line.toLowerCase(Locale.ROOT))) {
                            if (token.length() >= 2) knownWords.add(token);
                        }
                    }
                }
            }
        }

        MessageIntent detectIntent(String lower, Set<String> tokens) {
            if (matchesAny(tokens, MessageIntent.FAREWELL)) return MessageIntent.FAREWELL;
            if (matchesAny(tokens, MessageIntent.ALLIANCE) || lower.contains("с нами")) return MessageIntent.ALLIANCE;
            if (matchesAny(tokens, MessageIntent.TRADE)) return MessageIntent.TRADE;
            if (matchesAny(tokens, MessageIntent.RAID_OR_PVP)) return MessageIntent.RAID_OR_PVP;
            if (lower.contains("?") || containsSet(tokens, Set.of("как", "что", "где", "когда", "почему", "зачем", "подскажи", "подскажите", "можно"))) {
                return MessageIntent.QUESTION;
            }
            if (matchesAny(tokens, MessageIntent.GREETING)) return MessageIntent.GREETING;
            if (matchesAny(tokens, MessageIntent.MINING)) return MessageIntent.MINING;
            if (matchesAny(tokens, MessageIntent.WOODCUTTING)) return MessageIntent.WOODCUTTING;
            if (matchesAny(tokens, MessageIntent.BUILDING)) return MessageIntent.BUILDING;
            if (matchesAny(tokens, MessageIntent.NETHER)) return MessageIntent.NETHER;
            if (matchesAny(tokens, MessageIntent.END)) return MessageIntent.END;

            if (tokens.isEmpty()) return MessageIntent.UNKNOWN;
            int known = 0;
            for (String t : tokens) {
                if (knownWords.contains(t) || t.length() <= 3) known++;
            }
            if (known == 0 && tokens.size() >= 2) return MessageIntent.UNKNOWN;
            return MessageIntent.GENERAL_CHAT;
        }

        String detectTopic(Set<String> tokens) {
            for (Map.Entry<String, Set<String>> e : topicKeywords.entrySet()) {
                if (containsSet(tokens, e.getValue())) return e.getKey();
            }
            return "general";
        }

        String composeHumanReply(FakePlayerSession bot, MessageContext ctx) {
            if (ctx.intent == MessageIntent.RAID_OR_PVP) {
                List<String> pvpReplies = List.of(
                        ctx.senderName + ", а ты точно готов к замесу? давай проверим",
                        ctx.senderName + ", ну погнали, только без лишних слов потом",
                        ctx.senderName + ", выходи если не страшно, посмотрим кто кого",
                        ctx.senderName + ", я сейчас в тонусе, давай побьёмся"
                );
                return pvpReplies.get(ThreadLocalRandom.current().nextInt(pvpReplies.size()));
            }

            if (ctx.intent == MessageIntent.QUESTION) {
                return switch (ctx.topic) {
                    case "creeper" -> ctx.senderName + ", криперы как обычно, лучше факелов натыкать и не подпускать";
                    case "privates" -> ctx.senderName + ", смотри аккуратно по ресам, чтобы не увели ничего";
                    case "xp" -> ctx.senderName + ", опыт норм идёт с шахты и мобов";
                    case "death" -> ctx.senderName + ", перед замесом лучше лишний лут скинуть куда-то";
                    case "nether" -> ctx.senderName + ", в ад бери еду, блоки и аккуратнее с мобами";
                    case "end" -> ctx.senderName + ", в энд без перлов и хила лучше не соваться";
                    case "mining" -> ctx.senderName + ", копай пониже и смотри где жилы есть";
                    case "wood" -> ctx.senderName + ", руби ближайшие деревья и сажай ростки обратно";
                    case "building" -> ctx.senderName + ", сначала доски и верстак, а там уже видно будет";
                    default -> ctx.senderName + ", хз, смотря что именно интересует";
                };
            }

            String poolKey = switch (ctx.intent) {
                case GREETING -> "greetings";
                case ALLIANCE -> "alliance-offers";
                case TRADE -> "trade-offers";
                case RAID_OR_PVP -> "pvp-taunts";
                case MINING -> "mining";
                case WOODCUTTING -> "woodcutting";
                case BUILDING -> "building";
                case NETHER, END -> "nether-and-end";
                case FAREWELL -> "farewells";
                case QUESTION, GENERAL_CHAT, UNKNOWN -> "ask-owner-and-players";
            };

            List<String> pool = phrasePools.get(poolKey);
            String raw = (pool == null || pool.isEmpty())
                    ? ctx.senderName + ", ну погнали глянем что тут"
                    : pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
            return raw.replace("{player}", ctx.senderName).replace("{target_bot}", ctx.senderName);
        }

        private boolean matchesAny(Set<String> tokens, MessageIntent intent) {
            Set<String> keys = intentKeywords.get(intent);
            return keys != null && containsSet(tokens, keys);
        }

        private boolean containsSet(Set<String> tokens, Set<String> keys) {
            for (String t : tokens) {
                if (keys.contains(t)) return true;
            }
            return false;
        }
    }

    /**
     * Мозок бота: спершу оцінює стан і питання виживання, потім вибирає точку і біжить до неї.
     */
    private final class HumanBrain {
        void evaluateAndDecide(LivingEntity bot, FakePlayerSession s, long now) {
            s.nextDecisionEpochMs = now + ThreadLocalRandom.current().nextInt(3_500, 6_500);

            boolean emptyInventory = s.logs == 0 && s.ironIngots == 0 && s.diamonds == 0 && s.enderPearls == 0;
            boolean lowHp = bot.getHealth() <= 7.0;
            Location nearbyBase = findNearbyPlayerBaseBlock(bot.getLocation(), 12);

            if (lowHp) {
                s.currentGoal = BotGoal.BUILD_SHELTER;
                s.waypointLoc = pickWalkPoint(bot.getLocation(), 10, 18);
                s.lastThought = "Мало хп — лучше отступить и передохнуть";
                return;
            }

            if (emptyInventory || s.logs < 4) {
                Location logLoc = findNearestBlock(bot.getLocation(), resourceSearchRadius, b -> Tag.LOGS.isTagged(b));
                s.currentGoal = BotGoal.CHOP_WOOD;
                s.targetBlockLoc = logLoc;
                s.waypointLoc = logLoc != null ? logLoc.clone() : pickWalkPoint(bot.getLocation(), 8, 16);
                s.lastThought = "Ресов ноль — иду за деревом";
                return;
            }

            if (s.ironIngots < 8 && miningEnabled) {
                Location oreLoc = findNearestBlock(bot.getLocation(), resourceSearchRadius, priorityOres::contains);
                s.currentGoal = BotGoal.MINE_ORES;
                s.targetBlockLoc = oreLoc;
                s.waypointLoc = oreLoc != null ? oreLoc.clone() : pickWalkPoint(bot.getLocation(), 8, 16);
                s.lastThought = "Дерево есть, пора искать руду для крафта";
                return;
            }

            if (nearbyBase != null && raidingEnabled && "raider".equals(s.archetype.name)) {
                s.currentGoal = BotGoal.RAID_BASES;
                s.waypointLoc = nearbyBase;
                s.lastThought = "Заметил постройки рядом — проверю что там";
                return;
            }

            if (s.ironIngots >= netherRequiredIron && netherEnabled && !s.visitedNether) {
                s.currentGoal = BotGoal.GO_NETHER;
                s.lastThought = "Железо собрал — можно думать об аде";
                return;
            }

            if (s.enderPearls >= endRequiredPearls && endEnabled && !s.visitedEnd) {
                s.currentGoal = BotGoal.GO_END;
                s.lastThought = "Перлы есть — двигаю в сторону энда";
                return;
            }

            if (buildingEnabled && s.structuresBuilt < maxStructuresPerBot && s.logs >= 10) {
                s.currentGoal = BotGoal.BUILD_SHELTER;
                s.waypointLoc = pickWalkPoint(bot.getLocation(), 6, 12);
                s.lastThought = "Поставлю укрытие/ферму неподалёку";
                return;
            }

            s.currentGoal = miningEnabled ? BotGoal.MINE_ORES : BotGoal.CHOP_WOOD;
            s.waypointLoc = pickWalkPoint(bot.getLocation(), 8, 16);
            s.lastThought = "Осмотрелся — иду дальше";
        }

        private Location pickWalkPoint(Location origin, int minDist, int maxDist) {
            World w = origin.getWorld();
            if (w == null) return origin.clone();
            double angle = ThreadLocalRandom.current().nextDouble() * Math.PI * 2.0;
            double dist = ThreadLocalRandom.current().nextInt(minDist, Math.max(minDist + 1, maxDist + 1));
            int tx = origin.getBlockX() + (int) Math.round(Math.cos(angle) * dist);
            int tz = origin.getBlockZ() + (int) Math.round(Math.sin(angle) * dist);
            int ty = w.getHighestBlockYAt(tx, tz) + 1;
            return new Location(w, tx + 0.5, ty, tz + 0.5);
        }
    }

    private enum MessageIntent {
        GREETING, ALLIANCE, TRADE, RAID_OR_PVP, QUESTION, MINING, WOODCUTTING, BUILDING, NETHER, END, FAREWELL, GENERAL_CHAT, UNKNOWN
    }

    private enum BotGoal {
        MINE_ORES, CHOP_WOOD, BUILD_SHELTER, RAID_BASES, GO_NETHER, GO_END, TRADE_PLAYERS, FORM_ALLIANCE, PVP_HUNT
    }

    private record ArchetypeConfig(String name, int weight, String description, double aggressiveness, double sociability, List<String> preferredGoals) {
    }

    private record TradeOffer(Material give, int giveAmount, Material want, int wantAmount) {
    }

    private record MessageContext(
            String senderName, String rawText, String lowerText, Set<String> tokens,
            Set<String> mentionedNamesLower, MessageIntent intent, String topic
    ) {
    }

    private record PendingChatReply(UUID botEntityId, String targetPlayerName, String message, long executeAtEpochMs) {
    }

    private static final class FakePlayerSession {
        final UUID sessionId;
        final UUID entityId;
        final String nickname;
        final ArchetypeConfig archetype;
        final long sessionEndEpochMs;
        final Set<String> allies = new LinkedHashSet<>();

        BotGoal currentGoal = BotGoal.CHOP_WOOD;
        Location waypointLoc;
        Location targetBlockLoc;
        Location activeRaidTargetLoc;
        UUID combatTargetId;
        String lastThought = "Думаю что делать";

        int logsChopped;
        int oresMined;
        int structuresBuilt;
        int raidsCompleted;
        int killsCount;
        int lootedItemsCount;

        int logs;
        int ironIngots;
        int diamonds;
        int enderPearls;
        int food;
        int saplings;

        boolean visitedNether;
        boolean visitedEnd;

        long lastBlockActionMs;
        long lastAttackEpochMs;
        long lastRaidEpochMs;
        long nextAutoReactionEpochMs;
        long nextDecisionEpochMs;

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
