package gg.chaossmp.fakeplayers;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;

public final class ChaosFakePlayersPlugin extends JavaPlugin {

    private static final double DEFAULT_MAX_HP = 20.0;
    private static final double PICKUP_RADIUS = 1.75;
    private static final double ITEM_SEARCH_RADIUS = 12.0;

    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final Map<UUID, BotSession> activeBots = new ConcurrentHashMap<>();
    private final Map<String, BotSession> botsByNameLower = new ConcurrentHashMap<>();
    private final Map<String, String> assignedSkins = new ConcurrentHashMap<>();

    private PluginConfig pluginConfig;
    private BotBrain brain;
    private LocomotionAndActionController locomotionController;
    private ChatBehaviorController chatController;
    private TabPresenceService tabService;

    private BukkitTask sessionTask;
    private BukkitTask aiTask;
    private BukkitTask chatQueueTask;
    private BukkitTask spontaneousChatTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.pluginConfig = new PluginConfig(this);
        this.brain = new BotBrain(this, pluginConfig);
        this.locomotionController = new LocomotionAndActionController(this, pluginConfig, brain);
        this.chatController = new ChatBehaviorController(this, pluginConfig);
        this.tabService = new TabPresenceService(this, pluginConfig);

        FakePlayersCommand commandHandler = new FakePlayersCommand(this, pluginConfig);
        var cmd = getCommand("fakeplayers");
        if (cmd != null) {
            cmd.setExecutor(commandHandler);
            cmd.setTabCompleter(commandHandler);
        }

        Bukkit.getPluginManager().registerEvents(
                new PluginListeners(this, pluginConfig, chatController, tabService),
                this
        );

        if (pluginConfig.isEnabled()) {
            int initial = Math.min(
                    pluginConfig.getNicknames().size(),
                    ThreadLocalRandom.current().nextInt(
                            pluginConfig.getMinOnlineBots(),
                            Math.max(pluginConfig.getMinOnlineBots() + 1, pluginConfig.getMaxOnlineBots() + 1)
                    )
            );
            for (int i = 0; i < initial; i++) {
                spawnBot(null, null);
            }
        }

        startTasks();
        getLogger().info("ChaosFakePlayers запущено. Активних ботів: " + activeBots.size());
    }

    @Override
    public void onDisable() {
        stopTasks();
        for (BotSession session : new ArrayList<>(activeBots.values())) {
            despawnBot(session, false, false);
        }
        activeBots.clear();
        botsByNameLower.clear();
        assignedSkins.clear();
    }

    public void reloadPluginState() {
        stopTasks();
        pluginConfig.reload();
        chatController.reloadDictionary();
        tabService.resetCache();
        for (BotSession session : activeBots.values()) {
            Entity raw = Bukkit.getEntity(session.getEntityId());
            if (raw instanceof LivingEntity body && body.isValid()) {
                applyNameplate(body, session.getNickname());
            }
            applySkinIfConfigured(session.getNickname());
        }
        startTasks();
    }

    private void startTasks() {
        stopTasks();

        this.sessionTask = Bukkit.getScheduler().runTaskTimer(
                this,
                this::tickSessions,
                pluginConfig.getSessionCheckIntervalTicks(),
                pluginConfig.getSessionCheckIntervalTicks()
        );

        this.aiTask = Bukkit.getScheduler().runTaskTimer(
                this,
                this::tickBots,
                pluginConfig.getAiTickRate(),
                pluginConfig.getAiTickRate()
        );

        this.chatQueueTask = Bukkit.getScheduler().runTaskTimer(
                this,
                chatController::tickQueue,
                10L,
                10L
        );

        this.spontaneousChatTask = Bukkit.getScheduler().runTaskTimer(
                this,
                chatController::tickSpontaneousChat,
                pluginConfig.getSpontaneousIntervalTicks(),
                pluginConfig.getSpontaneousIntervalTicks()
        );
    }

    private void stopTasks() {
        if (sessionTask != null) sessionTask.cancel();
        if (aiTask != null) aiTask.cancel();
        if (chatQueueTask != null) chatQueueTask.cancel();
        if (spontaneousChatTask != null) spontaneousChatTask.cancel();
        sessionTask = null;
        aiTask = null;
        chatQueueTask = null;
        spontaneousChatTask = null;
    }

    private void tickSessions() {
        if (!pluginConfig.isEnabled()) return;

        long now = System.currentTimeMillis();
        for (BotSession session : new ArrayList<>(activeBots.values())) {
            if (now >= session.getSessionEndEpochMs()) {
                chatController.sendImmediatePoolMessage(session, "farewells", null);
                despawnBot(session, pluginConfig.isBroadcastJoinQuit(), false);
            }
        }

        int current = activeBots.size();
        if (current < pluginConfig.getMinOnlineBots()) {
            int toSpawn = pluginConfig.getMinOnlineBots() - current;
            for (int i = 0; i < toSpawn; i++) {
                spawnBot(null, null);
            }
            return;
        }

        if (current < pluginConfig.getMaxOnlineBots()
                && ThreadLocalRandom.current().nextDouble() < pluginConfig.getJoinChance()) {
            spawnBot(null, null);
        }
    }

    private void tickBots() {
        if (!pluginConfig.isEnabled() || activeBots.isEmpty()) return;
        long now = System.currentTimeMillis();

        for (BotSession session : new ArrayList<>(activeBots.values())) {
            Entity raw = Bukkit.getEntity(session.getEntityId());
            if (!(raw instanceof LivingEntity body) || !body.isValid() || body.isDead()) {
                continue;
            }
            collectNearbyItems(body, session);
            locomotionController.tickBot(body, session, now);
        }
    }

    public void collectNearbyItems(LivingEntity body, BotSession session) {
        if (!body.isValid() || body.isDead()) return;

        for (Entity entity : body.getNearbyEntities(PICKUP_RADIUS, PICKUP_RADIUS, PICKUP_RADIUS)) {
            if (!(entity instanceof Item itemEntity) || !itemEntity.isValid() || itemEntity.isDead()) {
                continue;
            }
            if (itemEntity.getPickupDelay() > 0) {
                continue;
            }

            ItemStack stack = itemEntity.getItemStack();
            if (stack.getType().isAir() || stack.getAmount() <= 0) {
                continue;
            }

            recordPickedItem(session, stack);
            itemEntity.remove();
        }
    }

    public Item findNearestPickupItem(Location origin) {
        if (origin == null || origin.getWorld() == null) return null;

        Item best = null;
        double bestDistSq = ITEM_SEARCH_RADIUS * ITEM_SEARCH_RADIUS;

        for (Entity entity : origin.getWorld().getNearbyEntities(origin, ITEM_SEARCH_RADIUS, ITEM_SEARCH_RADIUS, ITEM_SEARCH_RADIUS)) {
            if (!(entity instanceof Item itemEntity) || !itemEntity.isValid() || itemEntity.isDead()) {
                continue;
            }
            if (itemEntity.getPickupDelay() > 0) {
                continue;
            }
            ItemStack stack = itemEntity.getItemStack();
            if (stack.getType().isAir() || stack.getAmount() <= 0) {
                continue;
            }
            double distSq = itemEntity.getLocation().distanceSquared(origin);
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                best = itemEntity;
            }
        }
        return best;
    }

    private void recordPickedItem(BotSession session, ItemStack stack) {
        Material type = stack.getType();
        int amount = Math.max(1, stack.getAmount());

        if (Tag.LOGS.isTagged(type) || Tag.PLANKS.isTagged(type)) {
            session.addLogs(amount);
        } else if (Tag.SAPLINGS.isTagged(type)) {
            session.addSaplings(amount);
        } else if (type == Material.IRON_INGOT || type == Material.RAW_IRON) {
            session.addIronIngots(amount);
        } else if (type == Material.DIAMOND) {
            session.addDiamonds(amount);
        } else if (type == Material.ENDER_PEARL) {
            session.addEnderPearls(amount);
        } else if (type.isEdible()) {
            session.addFood(amount);
        }

        Entity raw = Bukkit.getEntity(session.getEntityId());
        if (raw instanceof LivingEntity body && body.isValid()) {
            EntityEquipment eq = body.getEquipment();
            if (eq != null && (eq.getItemInMainHand().getType().isAir())
                    && (type.name().endsWith("_SWORD") || type.name().endsWith("_AXE") || type.name().endsWith("_PICKAXE"))) {
                eq.setItemInMainHand(new ItemStack(type, 1));
            }
        }
    }

    public BotSession spawnBot(String forcedNick, String forcedArchetype) {
        if (activeBots.size() >= pluginConfig.getMaxOnlineBots()) {
            return null;
        }

        String nick = (forcedNick != null && !forcedNick.isBlank())
                ? forcedNick.trim()
                : pickUnusedNickname();
        if (nick == null || botsByNameLower.containsKey(nick.toLowerCase(Locale.ROOT))) {
            return null;
        }

        BotArchetype archetype = pickArchetype(forcedArchetype);
        Location spawnLoc = findSpawnLocation();
        if (spawnLoc == null || spawnLoc.getWorld() == null) {
            return null;
        }

        LivingEntity body = spawnHumanLikeBody(spawnLoc, nick);
        if (body == null) {
            return null;
        }

        applySkinIfConfigured(nick);

        int minutes = ThreadLocalRandom.current().nextInt(
                pluginConfig.getSessionMinMinutes(),
                pluginConfig.getSessionMaxMinutes() + 1
        );
        long endEpochMs = System.currentTimeMillis() + minutes * 60_000L;
        double bias = ThreadLocalRandom.current().nextDouble();
        UUID tabId = UUID.nameUUIDFromBytes(("ChaosFakePlayer:" + nick).getBytes(StandardCharsets.UTF_8));

        BotSession session = new BotSession(tabId, body.getUniqueId(), nick, archetype, endEpochMs, bias);
        brain.thinkAndChooseTarget(body, session, System.currentTimeMillis());

        activeBots.put(body.getUniqueId(), session);
        botsByNameLower.put(nick.toLowerCase(Locale.ROOT), session);

        tabService.syncSessionToAll(session, true);

        if (pluginConfig.isBroadcastJoinQuit()) {
            String msg = pluginConfig.getJoinMessage().replace("{player}", nick);
            Bukkit.broadcast(miniMessage.deserialize(msg));
        }

        return session;
    }

    private LivingEntity spawnHumanLikeBody(Location loc, String nick) {
        return loc.getWorld().spawn(loc, Zombie.class, zombie -> {
            applyNameplate(zombie, nick);
            zombie.setAI(false);
            zombie.setAdult();
            zombie.setShouldBurnInDay(false);
            zombie.setCanPickupItems(true);
            zombie.setRemoveWhenFarAway(false);
            zombie.setPersistent(false);
            zombie.setSilent(true);

            AttributeInstance maxHp = zombie.getAttribute(Attribute.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.setBaseValue(DEFAULT_MAX_HP);
                zombie.setHealth(DEFAULT_MAX_HP);
            }

            EntityEquipment eq = zombie.getEquipment();
            if (eq != null) {
                eq.setHelmet(null);
                eq.setChestplate(null);
                eq.setLeggings(null);
                eq.setBoots(null);
                eq.setItemInMainHand(null);
                eq.setItemInOffHand(null);
            }
        });
    }

    public void applyNameplate(LivingEntity body, String nickname) {
        body.customName(Component.text(nickname, NamedTextColor.WHITE));
        body.setCustomNameVisible(true);
    }

    private void applySkinIfConfigured(String nickname) {
        if (!pluginConfig.isApplySkinViaSkinsRestorer() || pluginConfig.getSkinPool().isEmpty()) {
            return;
        }

        String key = nickname.toLowerCase(Locale.ROOT);
        String chosenSkin = assignedSkins.computeIfAbsent(key, k -> pickSkinForNickname(nickname));

        Bukkit.getScheduler().runTask(this, () -> {
            if (!Bukkit.getPluginManager().isPluginEnabled("SkinsRestorer")) {
                return;
            }
            if (tryApplyViaSkinsRestorerApi(nickname, chosenSkin)) {
                return;
            }
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "skin set " + nickname + " " + chosenSkin);
        });
    }

    private String pickSkinForNickname(String nickname) {
        List<String> pool = pluginConfig.getSkinPool();
        Map<String, Integer> usageCount = new HashMap<>();
        for (String existingSkin : assignedSkins.values()) {
            usageCount.merge(existingSkin.toLowerCase(Locale.ROOT), 1, Integer::sum);
        }

        List<String> leastUsed = new ArrayList<>();
        int minCount = Integer.MAX_VALUE;
        for (String candidate : pool) {
            int count = usageCount.getOrDefault(candidate.toLowerCase(Locale.ROOT), 0);
            if (count < minCount) {
                minCount = count;
                leastUsed.clear();
                leastUsed.add(candidate);
            } else if (count == minCount) {
                leastUsed.add(candidate);
            }
        }

        if (leastUsed.isEmpty()) {
            return nickname;
        }
        return leastUsed.get(ThreadLocalRandom.current().nextInt(leastUsed.size()));
    }

    private boolean tryApplyViaSkinsRestorerApi(String playerName, String skinName) {
        try {
            Class<?> apiClass = Class.forName("net.skinsrestorer.api.SkinsRestorerProvider");
            Method getApi = apiClass.getMethod("get");
            Object api = getApi.invoke(null);
            if (api == null) return false;

            Method getPlayerStorage = api.getClass().getMethod("getPlayerStorage");
            Object playerStorage = getPlayerStorage.invoke(api);
            if (playerStorage == null) return false;

            Method getSkinStorage = api.getClass().getMethod("getSkinStorage");
            Object skinStorage = getSkinStorage.invoke(api);
            if (skinStorage == null) return false;

            UUID profileId = UUID.nameUUIDFromBytes(("ChaosFakePlayer:" + playerName).getBytes(StandardCharsets.UTF_8));
            Method setSkinIdOfPlayer = playerStorage.getClass().getMethod("setSkinIdOfPlayer", UUID.class, Object.class);

            Object skinProperty = null;
            for (String methodName : List.of("findSkinData", "getSkinData")) {
                try {
                    Method m = skinStorage.getClass().getMethod(methodName, String.class);
                    Object optional = m.invoke(skinStorage, skinName);
                    if (optional instanceof java.util.Optional<?> opt && opt.isPresent()) {
                        skinProperty = opt.get();
                        break;
                    }
                } catch (NoSuchMethodException ignored) {
                }
            }

            if (skinProperty != null) {
                Method getIdentifier = skinProperty.getClass().getMethod("getIdentifier");
                Object identifier = getIdentifier.invoke(skinProperty);
                setSkinIdOfPlayer.invoke(playerStorage, profileId, identifier);
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public void despawnBot(BotSession session, boolean announceQuit, boolean scheduleRespawn) {
        if (session == null) return;
        activeBots.remove(session.getEntityId());
        botsByNameLower.remove(session.getNickname().toLowerCase(Locale.ROOT));
        assignedSkins.remove(session.getNickname().toLowerCase(Locale.ROOT));
        chatController.removeMessagesForBot(session.getEntityId());

        tabService.syncSessionToAll(session, false);

        Entity entity = Bukkit.getEntity(session.getEntityId());
        if (entity != null && entity.isValid()) {
            entity.remove();
        }

        if (announceQuit && pluginConfig.isBroadcastJoinQuit()) {
            String msg = pluginConfig.getQuitMessage().replace("{player}", session.getNickname());
            Bukkit.broadcast(miniMessage.deserialize(msg));
        }

        if (scheduleRespawn && pluginConfig.isEnabled()) {
            String nick = session.getNickname();
            String arch = session.getArchetype().getId();
            long delayTicks = pluginConfig.getRespawnAfterDeathSeconds() * 20L;
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (pluginConfig.isEnabled() && !botsByNameLower.containsKey(nick.toLowerCase(Locale.ROOT))) {
                    spawnBot(nick, arch);
                }
            }, delayTicks);
        }
    }

    public void populateDeathDrops(List<ItemStack> drops, BotSession session) {
        if (session.getLogs() > 0) {
            drops.add(new ItemStack(Material.OAK_LOG, Math.min(24, session.getLogs())));
        }
        if (session.getIronIngots() > 0) {
            drops.add(new ItemStack(Material.IRON_INGOT, Math.min(12, session.getIronIngots())));
        }
        if (session.getDiamonds() > 0) {
            drops.add(new ItemStack(Material.DIAMOND, Math.min(6, session.getDiamonds())));
        }
        if (session.getEnderPearls() > 0) {
            drops.add(new ItemStack(Material.ENDER_PEARL, Math.min(6, session.getEnderPearls())));
        }
        if (session.getFood() > 0) {
            drops.add(new ItemStack(Material.COOKED_BEEF, Math.min(8, session.getFood())));
        }
    }

    public void maybeTriggerHurtReaction(BotSession session, long now) {
        if (now - session.getLastAttackEpochMs() < 15_000L) return;
        if (ThreadLocalRandom.current().nextDouble() < 0.25) {
            chatController.sendImmediatePoolMessage(session, "hurt", null);
        }
    }

    public Location findNearestBlock(Location origin, int radius, Predicate<Block> matcher) {
        World world = origin.getWorld();
        if (world == null) return null;

        int ox = origin.getBlockX();
        int oy = origin.getBlockY();
        int oz = origin.getBlockZ();
        int r = Math.min(radius, 20);

        Location best = null;
        double bestDistSq = Double.MAX_VALUE;

        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -5; dy <= 7; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    Block block = world.getBlockAt(ox + dx, oy + dy, oz + dz);
                    if (matcher.test(block)) {
                        double distSq = dx * dx + dy * dy + dz * dz;
                        if (distSq < bestDistSq) {
                            bestDistSq = distSq;
                            best = block.getLocation().add(0.5, 0.0, 0.5);
                        }
                    }
                }
            }
        }
        return best;
    }

    public Location findNearbyBaseBlock(Location origin, int radius) {
        return findNearestBlock(origin, Math.min(radius, 20), block -> {
            Material type = block.getType();
            return type == Material.CHEST
                    || type == Material.FURNACE
                    || type == Material.CRAFTING_TABLE
                    || Tag.DOORS.isTagged(type);
        });
    }

    public Player findNearestRealPlayer(Location loc, double radius) {
        Player best = null;
        double bestDistSq = radius * radius;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isBotName(player.getName())) continue;
            if (!player.getWorld().equals(loc.getWorld())) continue;
            double distSq = player.getLocation().distanceSquared(loc);
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                best = player;
            }
        }
        return best;
    }

    public Player findRandomRealPlayer() {
        List<Player> players = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!isBotName(player.getName())) {
                players.add(player);
            }
        }
        if (players.isEmpty()) return null;
        return players.get(ThreadLocalRandom.current().nextInt(players.size()));
    }

    public Location resolveTeleportLocation(CommandSender sender, String targetArg) {
        if (targetArg != null && !targetArg.isBlank()) {
            BotSession botTarget = getBotByName(targetArg);
            if (botTarget != null) {
                Entity e = Bukkit.getEntity(botTarget.getEntityId());
                if (e != null && e.isValid()) return e.getLocation().clone();
            }
            Player playerTarget = Bukkit.getPlayerExact(targetArg);
            if (playerTarget != null && playerTarget.isOnline()) {
                return playerTarget.getLocation().clone();
            }
        }
        if (sender instanceof Player player) {
            return player.getLocation().clone();
        }
        return null;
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

    private String pickUnusedNickname() {
        List<String> available = new ArrayList<>();
        for (String nick : pluginConfig.getNicknames()) {
            if (!botsByNameLower.containsKey(nick.toLowerCase(Locale.ROOT))) {
                available.add(nick);
            }
        }
        if (available.isEmpty()) {
            return "Player_" + ThreadLocalRandom.current().nextInt(100, 9999);
        }
        return available.get(ThreadLocalRandom.current().nextInt(available.size()));
    }

    private BotArchetype pickArchetype(String forcedId) {
        Map<String, BotArchetype> map = pluginConfig.getArchetypes();
        if (forcedId != null && map.containsKey(forcedId.toLowerCase(Locale.ROOT))) {
            return map.get(forcedId.toLowerCase(Locale.ROOT));
        }
        int totalWeight = map.values().stream().mapToInt(BotArchetype::getWeight).sum();
        int roll = ThreadLocalRandom.current().nextInt(Math.max(1, totalWeight));
        int acc = 0;
        for (BotArchetype arch : map.values()) {
            acc += arch.getWeight();
            if (roll < acc) {
                return arch;
            }
        }
        return map.values().iterator().next();
    }

    public boolean isBotName(String name) {
        return name != null && botsByNameLower.containsKey(name.toLowerCase(Locale.ROOT));
    }

    public BotSession getBotByName(String name) {
        if (name == null) return null;
        return botsByNameLower.get(name.toLowerCase(Locale.ROOT));
    }

    public Map<UUID, BotSession> getActiveBots() {
        return activeBots;
    }
}
