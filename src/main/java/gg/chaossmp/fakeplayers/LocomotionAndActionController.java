package gg.chaossmp.fakeplayers;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.concurrent.ThreadLocalRandom;

public final class LocomotionAndActionController {

    private final ChaosFakePlayersPlugin plugin;
    private final PluginConfig config;
    private final BotBrain brain;

    public LocomotionAndActionController(ChaosFakePlayersPlugin plugin, PluginConfig config, BotBrain brain) {
        this.plugin = plugin;
        this.config = config;
        this.brain = brain;
    }

    public void tickBot(LivingEntity body, BotSession session, long now) {
        if (now >= session.getNextDecisionEpochMs()) {
            brain.thinkAndChooseTarget(body, session, now);
        }

        if (session.getFood() > 0 && body.getHealth() < 18.0) {
            session.consumeFood(1);
            body.setHealth(Math.min(20.0, body.getHealth() + 4.0));
        }

        craftAndEquip(body, session);

        if (body.getHealth() <= config.getRetreatHealthThreshold()) {
            retreat(body, session, now);
            return;
        }

        LivingEntity combatTarget = resolveCombatTarget(body, session);
        if (combatTarget != null) {
            attackTarget(body, session, combatTarget, now);
            return;
        }

        Item nearestItem = plugin.findNearestPickupItem(body.getLocation());
        if (nearestItem != null && body.getHealth() > config.getRetreatHealthThreshold() + 2.0) {
            moveToward(body, session, nearestItem.getLocation(), 0.27);
            return;
        }

        if (now < session.getPauseUntilEpochMs()) {
            lookSlightlyAround(body);
            return;
        }

        switch (session.getCurrentGoal()) {
            case CHOP_WOOD -> handleWoodcutting(body, session, now);
            case MINE_ORES -> handleMining(body, session, now);
            case BUILD_SHELTER -> handleBuilding(body, session, now);
            case RAID_BASES -> handleRaiding(body, session, now);
            case GO_NETHER -> handleDimensionTravel(body, session, true);
            case GO_END -> handleDimensionTravel(body, session, false);
            case TRADE_PLAYERS -> handleTradeApproach(body, session);
            case FORM_ALLIANCE, PVP_HUNT -> handleRoamOrHunt(body, session);
        }
    }

    private void craftAndEquip(LivingEntity body, BotSession session) {
        EntityEquipment eq = body.getEquipment();
        if (eq == null) return;

        if (session.getDiamonds() >= 24) {
            session.consumeDiamonds(24);
            eq.setHelmet(new ItemStack(Material.DIAMOND_HELMET));
            eq.setChestplate(new ItemStack(Material.DIAMOND_CHESTPLATE));
            eq.setLeggings(new ItemStack(Material.DIAMOND_LEGGINGS));
            eq.setBoots(new ItemStack(Material.DIAMOND_BOOTS));
            if (session.getDiamonds() >= 2) {
                session.consumeDiamonds(2);
                eq.setItemInMainHand(new ItemStack(Material.DIAMOND_SWORD));
            }
        } else if (session.getIronIngots() >= 24
                && (eq.getChestplate() == null || eq.getChestplate().getType() != Material.DIAMOND_CHESTPLATE)) {
            session.consumeIronIngots(24);
            eq.setHelmet(new ItemStack(Material.IRON_HELMET));
            eq.setChestplate(new ItemStack(Material.IRON_CHESTPLATE));
            eq.setLeggings(new ItemStack(Material.IRON_LEGGINGS));
            eq.setBoots(new ItemStack(Material.IRON_BOOTS));
            if (session.getIronIngots() >= 2) {
                session.consumeIronIngots(2);
                eq.setItemInMainHand(new ItemStack(Material.IRON_SWORD));
            }
        } else if (session.getLogs() >= 10 && eq.getChestplate() == null) {
            session.consumeLogs(6);
            eq.setHelmet(new ItemStack(Material.LEATHER_HELMET));
            eq.setChestplate(new ItemStack(Material.LEATHER_CHESTPLATE));
            eq.setLeggings(new ItemStack(Material.LEATHER_LEGGINGS));
            eq.setBoots(new ItemStack(Material.LEATHER_BOOTS));
            eq.setItemInMainHand(new ItemStack(Material.WOODEN_SWORD));
        }

        if (eq.getItemInMainHand() == null || eq.getItemInMainHand().getType().isAir()) {
            if (session.getIronIngots() >= 3) {
                session.consumeIronIngots(3);
                eq.setItemInMainHand(new ItemStack(Material.IRON_PICKAXE));
            } else if (session.getLogs() >= 3) {
                session.consumeLogs(3);
                eq.setItemInMainHand(new ItemStack(Material.WOODEN_PICKAXE));
            }
        }
    }

    private void handleWoodcutting(LivingEntity body, BotSession session, long now) {
        if (!config.isWoodcuttingEnabled()) {
            session.setCurrentGoal(BotGoal.MINE_ORES);
            return;
        }

        Location target = session.getTargetBlockLoc();
        if (target == null || !Tag.LOGS.isTagged(target.getBlock().getType())) {
            target = plugin.findNearestBlock(body.getLocation(), config.getResourceSearchRadius(),
                    block -> Tag.LOGS.isTagged(block.getType()));
            session.setTargetBlockLoc(target);
        }

        if (target == null) {
            handleRoamOrHunt(body, session);
            return;
        }

        if (body.getLocation().distanceSquared(target) > 9.0) {
            moveToward(body, session, target, 0.25);
            return;
        }

        lookAt(body, target);
        if (now - session.getLastBlockActionEpochMs() >= config.getBlockActionIntervalTicks() * 50L) {
            session.setLastBlockActionEpochMs(now);
            Block block = target.getBlock();
            if (Tag.LOGS.isTagged(block.getType())) {
                body.swingMainHand();
                block.breakNaturally();
                session.addLogs(2);
                session.addSaplings(1);
                session.addFood(1);
                if (config.isReplantSaplings() && block.getRelative(0, -1, 0).getType().isSolid()) {
                    block.setType(Material.OAK_SAPLING, false);
                }
                session.setTargetBlockLoc(null);
                session.setWaypointLoc(null);
                session.setPauseUntilEpochMs(now + ThreadLocalRandom.current().nextInt(250, 600));
            } else {
                session.setTargetBlockLoc(null);
            }
        }
    }

    private void handleMining(LivingEntity body, BotSession session, long now) {
        if (!config.isMiningEnabled()) {
            session.setCurrentGoal(BotGoal.CHOP_WOOD);
            return;
        }

        Location target = session.getTargetBlockLoc();
        if (target == null || !config.getPriorityOres().contains(target.getBlock().getType())) {
            target = plugin.findNearestBlock(body.getLocation(), config.getResourceSearchRadius(),
                    block -> config.getPriorityOres().contains(block.getType()));
            session.setTargetBlockLoc(target);
        }

        if (target == null) {
            Location dest = session.getWaypointLoc() != null ? session.getWaypointLoc()
                    : brain.pickRandomPoint(body.getLocation(), 8, 16);
            session.setWaypointLoc(dest);
            moveToward(body, session, dest, 0.25);
            return;
        }

        if (body.getLocation().distanceSquared(target) > 9.0) {
            moveToward(body, session, target, 0.26);
            return;
        }

        lookAt(body, target);
        if (now - session.getLastBlockActionEpochMs() >= config.getBlockActionIntervalTicks() * 50L) {
            session.setLastBlockActionEpochMs(now);
            Block block = target.getBlock();
            if (config.getPriorityOres().contains(block.getType())) {
                String matName = block.getType().name();
                if (matName.contains("IRON")) {
                    session.addIronIngots(1);
                } else if (matName.contains("DIAMOND")) {
                    session.addDiamonds(1);
                }
                body.swingMainHand();
                block.breakNaturally();
                session.setTargetBlockLoc(null);
                session.setWaypointLoc(null);
                session.setPauseUntilEpochMs(now + ThreadLocalRandom.current().nextInt(250, 650));
            } else {
                session.setTargetBlockLoc(null);
            }
        }
    }

    private void handleBuilding(LivingEntity body, BotSession session, long now) {
        if (!config.isBuildingEnabled() || session.getStructuresBuilt() >= config.getMaxStructuresPerBot()) {
            session.setCurrentGoal(BotGoal.MINE_ORES);
            return;
        }

        if (now - session.getLastBlockActionEpochMs() < config.getBlockActionIntervalTicks() * 50L) {
            return;
        }
        session.setLastBlockActionEpochMs(now);

        Location base = body.getLocation().getBlock().getLocation().add(2, 0, 2);
        Material wallMat = config.getBuildWallMaterial();
        int[][] offsets = {
                {0, 0, 0}, {1, 0, 0}, {2, 0, 0},
                {0, 0, 1}, {2, 0, 1},
                {0, 0, 2}, {1, 0, 2}, {2, 0, 2},
                {0, 1, 0}, {2, 1, 0},
                {0, 1, 2}, {2, 1, 2}
        };

        for (int[] off : offsets) {
            Block block = base.clone().add(off[0], off[1], off[2]).getBlock();
            if (block.getType().isAir()) {
                lookAt(body, block.getLocation().add(0.5, 0.5, 0.5));
                block.setType(wallMat, false);
                body.swingMainHand();
                return;
            }
        }

        session.incrementStructuresBuilt();
        session.setWaypointLoc(null);
        session.setCurrentGoal(BotGoal.MINE_ORES);
    }

    private void handleRaiding(LivingEntity body, BotSession session, long now) {
        if (!config.isRaidingEnabled() || session.getRaidsCompleted() >= config.getMaxRaidsPerSession()) {
            session.setCurrentGoal(BotGoal.MINE_ORES);
            return;
        }

        long cooldownMs = config.getRaidCooldownSeconds() * 1000L;
        if (now - session.getLastRaidEpochMs() < cooldownMs && session.getRaidTargetLoc() == null) {
            handleRoamOrHunt(body, session);
            return;
        }

        Location raidLoc = session.getRaidTargetLoc();
        if (raidLoc == null) {
            raidLoc = plugin.findNearbyBaseBlock(body.getLocation(), config.getRaidSearchRadius());
            if (raidLoc == null) {
                handleRoamOrHunt(body, session);
                return;
            }
            session.setRaidTargetLoc(raidLoc);
            session.setLastRaidEpochMs(now);
        }

        if (!raidLoc.getWorld().equals(body.getWorld())) {
            session.setRaidTargetLoc(null);
            return;
        }

        if (body.getLocation().distanceSquared(raidLoc) > 9.0) {
            moveToward(body, session, raidLoc, 0.27);
            return;
        }

        if (now - session.getLastBlockActionEpochMs() < config.getBlockActionIntervalTicks() * 50L) {
            return;
        }
        session.setLastBlockActionEpochMs(now);

        Block block = raidLoc.getBlock();
        lookAt(body, block.getLocation().add(0.5, 0.5, 0.5));
        if (block.getType() == Material.CHEST && block.getState() instanceof Chest chest) {
            Inventory inv = chest.getInventory();
            for (ItemStack item : inv.getContents()) {
                if (item != null && item.getType() == Material.DIAMOND) {
                    session.addDiamonds(Math.min(4, item.getAmount()));
                } else if (item != null && item.getType() == Material.IRON_INGOT) {
                    session.addIronIngots(Math.min(8, item.getAmount()));
                } else if (item != null && !item.getType().isAir()) {
                    session.addFood(1);
                }
            }
            inv.clear();
            body.swingMainHand();
            block.getWorld().playSound(block.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.8f, 1.0f);
            session.incrementRaidsCompleted();
            session.setRaidTargetLoc(null);
            return;
        }

        if (Tag.DOORS.isTagged(block.getType()) || Tag.TRAPDOORS.isTagged(block.getType())) {
            body.swingMainHand();
            block.breakNaturally();
            session.incrementRaidsCompleted();
            session.setRaidTargetLoc(null);
            return;
        }

        session.setRaidTargetLoc(null);
    }

    private void handleDimensionTravel(LivingEntity body, BotSession session, boolean nether) {
        if (nether) {
            if (!config.isNetherEnabled() || session.getIronIngots() < config.getNetherRequiredIron()) {
                session.setCurrentGoal(BotGoal.MINE_ORES);
                return;
            }
            World world = Bukkit.getWorlds().stream()
                    .filter(w -> w.getEnvironment() == World.Environment.NETHER)
                    .findFirst()
                    .orElse(null);
            if (world != null && !body.getWorld().equals(world)) {
                body.teleport(new Location(world, 0.5, 66.0, 0.5));
                session.setVisitedNether(true);
            }
            session.setCurrentGoal(config.isEndEnabled() ? BotGoal.GO_END : BotGoal.MINE_ORES);
        } else {
            if (!config.isEndEnabled() || session.getEnderPearls() < config.getEndRequiredPearls()) {
                session.setCurrentGoal(BotGoal.MINE_ORES);
                return;
            }
            World world = Bukkit.getWorlds().stream()
                    .filter(w -> w.getEnvironment() == World.Environment.THE_END)
                    .findFirst()
                    .orElse(null);
            if (world != null && !body.getWorld().equals(world)) {
                body.teleport(new Location(world, 100.5, 50.0, 0.5));
                session.setVisitedEnd(true);
            }
            session.setCurrentGoal(BotGoal.MINE_ORES);
        }
    }

    private void handleTradeApproach(LivingEntity body, BotSession session) {
        if (!config.isTradingEnabled()) {
            session.setCurrentGoal(BotGoal.MINE_ORES);
            return;
        }
        Player nearest = plugin.findNearestRealPlayer(body.getLocation(), config.getMaxTradeDistance() * 2.0);
        if (nearest != null) {
            moveToward(body, session, nearest.getLocation(), 0.24);
        } else {
            session.setCurrentGoal(BotGoal.MINE_ORES);
        }
    }

    private void handleRoamOrHunt(LivingEntity body, BotSession session) {
        if (config.isPvpEnabled() && ThreadLocalRandom.current().nextDouble() < session.getArchetype().getAggressiveness() * 0.08) {
            Player candidate = findCombatPlayer(body, session, 14.0);
            if (candidate != null) {
                session.setCombatTargetId(candidate.getUniqueId());
                return;
            }
        }

        Location waypoint = session.getWaypointLoc();
        if (waypoint == null || body.getLocation().distanceSquared(waypoint) < 2.25) {
            waypoint = brain.pickRandomPoint(body.getLocation(), 8, 16);
            session.setWaypointLoc(waypoint);
        }
        moveToward(body, session, waypoint, 0.24);
    }

    private Player findCombatPlayer(LivingEntity body, BotSession session, double radius) {
        for (Entity entity : body.getNearbyEntities(radius, radius, radius)) {
            if (!(entity instanceof Player player) || !player.isValid() || player.isDead()) continue;
            if (plugin.isBotName(player.getName())) continue;
            if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) continue;
            if (config.isProtectAllies() && session.getAllies().contains(player.getName())) continue;
            return player;
        }
        return null;
    }

    private LivingEntity resolveCombatTarget(LivingEntity body, BotSession session) {
        if (session.getCombatTargetId() == null) return null;
        Entity entity = Bukkit.getEntity(session.getCombatTargetId());
        if (!(entity instanceof LivingEntity living) || !living.isValid() || living.isDead()) {
            session.setCombatTargetId(null);
            return null;
        }
        if (!living.getWorld().equals(body.getWorld())
                || living.getLocation().distanceSquared(body.getLocation()) > 22.0 * 22.0) {
            session.setCombatTargetId(null);
            return null;
        }
        if (living instanceof Player player && config.isProtectAllies() && session.getAllies().contains(player.getName())) {
            session.setCombatTargetId(null);
            return null;
        }
        return living;
    }

    private void attackTarget(LivingEntity body, BotSession session, LivingEntity target, long now) {
        lookAt(body, target.getLocation().add(0, 1.0, 0));
        double distSq = body.getLocation().distanceSquared(target.getLocation());
        if (distSq > 2.8 * 2.8) {
            moveToward(body, session, target.getLocation(), 0.29);
            return;
        }

        body.setVelocity(new Vector(0.0, body.getVelocity().getY(), 0.0));
        if (now - session.getLastAttackEpochMs() >= config.getAttackCooldownMs()) {
            session.setLastAttackEpochMs(now);
            body.swingMainHand();
            target.damage(config.getAttackDamage(), body);
        }
    }

    private void retreat(LivingEntity body, BotSession session, long now) {
        session.setCombatTargetId(null);
        double angle = ThreadLocalRandom.current().nextDouble() * Math.PI * 2.0;
        Location escape = body.getLocation().clone().add(Math.cos(angle) * 9.0, 0.0, Math.sin(angle) * 9.0);
        session.setSprinting(true);
        moveToward(body, session, escape, 0.31);
        plugin.maybeTriggerHurtReaction(session, now);
    }

    private void moveToward(LivingEntity body, BotSession session, Location destination, double baseSpeed) {
        Location current = body.getLocation();
        Vector delta = destination.toVector().subtract(current.toVector());
        delta.setY(0.0);
        if (delta.lengthSquared() < 0.04) {
            body.setVelocity(new Vector(0.0, body.getVelocity().getY(), 0.0));
            return;
        }

        double jitterAngle = ThreadLocalRandom.current().nextDouble(-0.14, 0.14);
        Vector dir = delta.normalize().rotateAroundY(jitterAngle);
        lookInDirection(body, dir);

        Block frontFoot = current.clone().add(dir.clone().multiply(0.85)).getBlock();
        Block frontAbove = frontFoot.getRelative(0, 1, 0);
        Block frontHead = frontFoot.getRelative(0, 2, 0);

        double vy = body.getVelocity().getY();
        boolean oneBlockObstacle = !frontFoot.isPassable() && frontAbove.isPassable() && frontHead.isPassable();
        if ((oneBlockObstacle || destination.getY() - current.getY() > 0.45) && body.isOnGround()) {
            vy = 0.44;
        }

        double sprintMult = session.isSprinting() ? 1.18 : 1.0;
        double speed = baseSpeed * session.getArchetype().getSpeedMultiplier() * sprintMult;
        Vector horiz = dir.multiply(speed);
        body.setVelocity(new Vector(horiz.getX(), vy, horiz.getZ()));
    }

    private void lookAt(LivingEntity body, Location target) {
        Vector dir = target.toVector().subtract(body.getEyeLocation().toVector());
        if (dir.lengthSquared() > 0.0001) {
            lookInDirection(body, dir.normalize());
        }
    }

    private void lookSlightlyAround(LivingEntity body) {
        float yawDelta = (float) ThreadLocalRandom.current().nextDouble(-18.0, 18.0);
        float pitch = (float) ThreadLocalRandom.current().nextDouble(-10.0, 12.0);
        Location loc = body.getLocation();
        body.setRotation(loc.getYaw() + yawDelta, pitch);
    }

    private void lookInDirection(LivingEntity body, Vector dir) {
        Location look = body.getLocation().clone().setDirection(dir);
        body.setRotation(look.getYaw(), look.getPitch());
    }
}
