package gg.chaossmp.fakeplayers;

import org.bukkit.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class BotBrain {

    private final Random random = new Random();

    public void think(BotSession session, LivingEntity entity) {
        if (session == null || !session.isActive()) {
            return;
        }

        if (entity == null || !entity.isValid() || entity.isDead()) {
            session.setActive(false);
            return;
        }

        long now = System.currentTimeMillis();

        if (now - session.getLastDecision() < 3000) {
            return;
        }

        session.setLastDecision(now);

        double health = entity.getHealth();
        double maxHealth = entity.getMaxHealth();

        double healthPercent = health / maxHealth;

        BotGoal selectedGoal;

        if (healthPercent < 0.30) {
            selectedGoal = BotGoal.ESCAPING;
            session.setLastThought("У меня мало здоровья. Нужно отступить.");
        } else {
            selectedGoal = chooseGoal(session);

            session.setLastThought(createThought(selectedGoal));
        }

        session.setGoal(selectedGoal);
    }

    private BotGoal chooseGoal(BotSession session) {
        List<BotGoal> possibleGoals = new ArrayList<>();

        switch (session.getArchetype()) {

            case MINER -> {
                possibleGoals.add(BotGoal.MINING_ORES);
                possibleGoals.add(BotGoal.GATHERING_WOOD);
                possibleGoals.add(BotGoal.COLLECTING_ITEMS);
                possibleGoals.add(BotGoal.CRAFTING);
                possibleGoals.add(BotGoal.RETURNING_HOME);
            }

            case EXPLORER -> {
                possibleGoals.add(BotGoal.EXPLORING);
                possibleGoals.add(BotGoal.COLLECTING_ITEMS);
                possibleGoals.add(BotGoal.TRAVELING_NETHER);
                possibleGoals.add(BotGoal.SOCIALIZING);
                possibleGoals.add(BotGoal.RESTING);
            }

            case BUILDER -> {
                possibleGoals.add(BotGoal.BUILDING_SHELTER);
                possibleGoals.add(BotGoal.GATHERING_WOOD);
                possibleGoals.add(BotGoal.CRAFTING);
                possibleGoals.add(BotGoal.RETURNING_HOME);
            }

            case RAIDER -> {
                possibleGoals.add(BotGoal.HUNTING_PLAYER);
                possibleGoals.add(BotGoal.RAIDING_BASE);
                possibleGoals.add(BotGoal.COLLECTING_ITEMS);
                possibleGoals.add(BotGoal.EQUIPPING);
                possibleGoals.add(BotGoal.EXPLORING);
            }
        }

        if (possibleGoals.isEmpty()) {
            return BotGoal.IDLE;
        }

        return possibleGoals.get(random.nextInt(possibleGoals.size()));
    }

    private String createThought(BotGoal goal) {
        return switch (goal) {
            case MINING_ORES ->
                    "Мне нужно найти полезные руды.";

            case GATHERING_WOOD ->
                    "Пора добыть немного дерева.";

            case EXPLORING ->
                    "Интересно, что находится дальше.";

            case BUILDING_SHELTER ->
                    "Мне нужно построить укрытие.";

            case RAIDING_BASE ->
                    "Нужно поискать чужие постройки.";

            case TRAVELING_NETHER ->
                    "Пора отправиться в Незер.";

            case TRAVELING_END ->
                    "Мне нужно подготовиться к путешествию в Энд.";

            case TRADING ->
                    "Можно попробовать обменяться ресурсами.";

            case HUNTING_PLAYER ->
                    "Нужно найти противника.";

            case COLLECTING_ITEMS ->
                    "Соберу полезные предметы.";

            case RETURNING_HOME ->
                    "Пора вернуться домой.";

            case ESCAPING ->
                    "Сейчас лучше отступить.";

            case CRAFTING ->
                    "Нужно создать полезные предметы.";

            case EQUIPPING ->
                    "Пора проверить своё снаряжение.";

            case SOCIALIZING ->
                    "Попробую пообщаться с игроками.";

            case RESTING ->
                    "Немного отдохну.";

            default ->
                    "Пока не знаю, чем заняться.";
        };
    }
}
