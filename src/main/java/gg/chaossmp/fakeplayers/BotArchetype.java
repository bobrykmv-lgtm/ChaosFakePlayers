package gg.chaossmp.fakeplayers;

import java.util.Locale;

public enum BotArchetype {

    MINER(
            "miner",
            30,
            0.35,
            0.25,
            1.0
    ),

    EXPLORER(
            "explorer",
            25,
            0.45,
            0.65,
            1.15
    ),

    BUILDER(
            "builder",
            25,
            0.20,
            0.55,
            0.9
    ),

    RAIDER(
            "raider",
            20,
            0.95,
            0.30,
            1.2
    );

    private final String id;
    private final int spawnWeight;
    private final double aggression;
    private final double sociability;
    private final double speedMultiplier;

    BotArchetype(
            String id,
            int spawnWeight,
            double aggression,
            double sociability,
            double speedMultiplier
    ) {
        this.id = id;
        this.spawnWeight = spawnWeight;
        this.aggression = aggression;
        this.sociability = sociability;
        this.speedMultiplier = speedMultiplier;
    }

    public String getId() {
        return id;
    }

    public int getSpawnWeight() {
        return spawnWeight;
    }

    public double getAggression() {
        return aggression;
    }

    public double getSociability() {
        return sociability;
    }

    public double getSpeedMultiplier() {
        return speedMultiplier;
    }

    public static BotArchetype fromString(String value) {
        if (value == null) {
            return EXPLORER;
        }

        String normalized = value.toLowerCase(Locale.ROOT);

        for (BotArchetype archetype : values()) {
            if (archetype.id.equals(normalized)) {
                return archetype;
            }
        }

        return EXPLORER;
    }

    public static BotArchetype getRandom() {
        BotArchetype[] values = values();

        int totalWeight = 0;

        for (BotArchetype archetype : values) {
            totalWeight += archetype.spawnWeight;
        }

        int random = (int) (Math.random() * totalWeight);

        for (BotArchetype archetype : values) {
            random -= archetype.spawnWeight;

            if (random < 0) {
                return archetype;
            }
        }

        return EXPLORER;
    }
}
