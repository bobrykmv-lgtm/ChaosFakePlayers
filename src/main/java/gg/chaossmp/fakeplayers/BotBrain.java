package gg.chaossmp.fakeplayers;

import org.bukkit.Location;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class BotBrain {

    private static final List<String> INTERNAL_QUESTIONS = List.of(
            "Есть ли у меня ресурсы или в карманах совсем пусто?",
            "Сначала пойти добыть дерево или уже искать руду?",
            "Что скрафтить первым: инструменты, оружие или броню?",
            "Стоит ли сменить точку и побежать в другое место?",
            "Не проседает ли здоровье так, что лучше отступить?",
            "Есть ли рядом чужие базы/сундуки и стоит ли туда заглянуть?",
            "Хватает ли железа для похода в незер?",
            "Есть ли эндер-перлы для продвижения дальше по игре?",
            "Не поставить ли небольшое укрытие поблизости?"
    );

    private final ChaosFakePlayersPlugin plugin;
    private final PluginConfig config;

    public BotBrain(ChaosFakePlayersPlugin plugin, PluginConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    public void thinkAndChooseTarget(LivingEntity body, BotSession session, long now) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int delayTicks = random.nextInt(config.getDecisionIntervalMinTicks(), config.getDecisionIntervalMaxTicks() + 1);
        session.setNextDecisionEpochMs(now + delayTicks * 50L);

        String question = INTERNAL_QUESTIONS.get(random.nextInt(INTERNAL_QUESTIONS.size()));
        session.setLastQuestion(question);

        // Короткие человеческие паузы («осмотрелся / прикинул маршрут»)
        if (random.nextDouble() < 0.22) {
            session.setPauseUntilEpochMs(now + random.nextInt(350, 900));
        }
        session.setSprinting(random.nextDouble() < 0.45 + session.getArchetype().getSpeedMultiplier() * 0.2);

        if (body.getHealth() <= config.getRetreatHealthThreshold()) {
            session.setCurrentGoal(BotGoal.BUILD_SHELTER);
            session.setTargetBlockLoc(null);
            session.setWaypointLoc(pickRandomPoint(body.getLocation(), 10, 18));
            session.setLastDecision("Мало ХП — отхожу и ищу более спокойное место");
            return;
        }

        boolean totallyEmpty = session.getLogs() == 0
                && session.getIronIngots() == 0
                && session.getDiamonds() == 0
                && session.getEnderPearls() == 0;

        if ((totallyEmpty || session.getLogs() < 4) && config.isWoodcuttingEnabled()) {
            Location treeLoc = plugin.findNearestBlock(
                    body.getLocation(),
                    config.getResourceSearchRadius(),
                    block -> Tag.LOGS.isTagged(block.getType())
            );
            session.setCurrentGoal(BotGoal.CHOP_WOOD);
            session.setTargetBlockLoc(treeLoc);
            session.setWaypointLoc(treeLoc != null ? treeLoc.clone() : pickRandomPoint(body.getLocation(), 8, 16));
            session.setLastDecision(treeLoc != null
                    ? "Подумал, что надо добыть дерево — бегу к нему"
                    : "Деревьев рядом не видно — бегу осмотреть окрестности");
            return;
        }

        if (session.getIronIngots() < 8 && config.isMiningEnabled()) {
            Location oreLoc = plugin.findNearestBlock(
                    body.getLocation(),
                    config.getResourceSearchRadius(),
                    block -> config.getPriorityOres().contains(block.getType())
            );
            session.setCurrentGoal(BotGoal.MINE_ORES);
            session.setTargetBlockLoc(oreLoc);
            session.setWaypointLoc(oreLoc != null ? oreLoc.clone() : pickRandomPoint(body.getLocation(), 8, 16));
            session.setLastDecision(oreLoc != null
                    ? "Нужна руда для крафта — двигаюсь к залежам"
                    : "Ищу руду в новом направлении");
            return;
        }

        if (config.isRaidingEnabled()
                && session.getRaidsCompleted() < config.getMaxRaidsPerSession()
                && "raider".equals(session.getArchetype().getId())) {
            Location raidBlock = plugin.findNearbyBaseBlock(body.getLocation(), config.getRaidSearchRadius());
            if (raidBlock != null) {
                session.setCurrentGoal(BotGoal.RAID_BASES);
                session.setRaidTargetLoc(raidBlock);
                session.setWaypointLoc(raidBlock.clone());
                session.setLastDecision("Заметил постройки рядом — пойду проверю");
                return;
            }
        }

        if (config.isNetherEnabled() && session.getIronIngots() >= config.getNetherRequiredIron() && !session.isVisitedNether()) {
            session.setCurrentGoal(BotGoal.GO_NETHER);
            session.setLastDecision("Железа хватает — готовлюсь к походу в незер");
            return;
        }

        if (config.isEndEnabled() && session.getEnderPearls() >= config.getEndRequiredPearls() && !session.isVisitedEnd()) {
            session.setCurrentGoal(BotGoal.GO_END);
            session.setLastDecision("Перлов достаточно — двигаюсь в сторону энда");
            return;
        }

        if (config.isBuildingEnabled() && session.getStructuresBuilt() < config.getMaxStructuresPerBot() && session.getLogs() >= 10) {
            session.setCurrentGoal(BotGoal.BUILD_SHELTER);
            session.setWaypointLoc(pickRandomPoint(body.getLocation(), 6, 12));
            session.setLastDecision("Решил поставить укрытие неподалёку");
            return;
        }

        BotGoal fallbackGoal = switch (session.getArchetype().getId()) {
            case "builder" -> config.isBuildingEnabled() ? BotGoal.BUILD_SHELTER : BotGoal.CHOP_WOOD;
            case "raider" -> config.isPvpEnabled() ? BotGoal.PVP_HUNT : BotGoal.MINE_ORES;
            default -> config.isMiningEnabled() ? BotGoal.MINE_ORES : BotGoal.CHOP_WOOD;
        };

        session.setCurrentGoal(fallbackGoal);
        session.setWaypointLoc(pickRandomPoint(body.getLocation(), 8, 16 + (int) (session.getPersonalityBias() * 6)));
        session.setLastDecision("Оценил обстановку — выбрал маршрут дальше");
    }

    public Location pickRandomPoint(Location origin, int minDist, int maxDist) {
        World world = origin.getWorld();
        if (world == null) return origin.clone();

        ThreadLocalRandom random = ThreadLocalRandom.current();
        double angle = random.nextDouble() * Math.PI * 2.0;
        int dist = random.nextInt(minDist, Math.max(minDist + 1, maxDist + 1));

        int x = origin.getBlockX() + (int) Math.round(Math.cos(angle) * dist);
        int z = origin.getBlockZ() + (int) Math.round(Math.sin(angle) * dist);
        int y = world.getHighestBlockYAt(x, z) + 1;
        return new Location(world, x + 0.5, y, z + 0.5);
    }
}
