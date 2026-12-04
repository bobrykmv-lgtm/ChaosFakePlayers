package gg.chaossmp.fakeplayers;

import java.util.Locale;

public final class BotArchetype {
    private final String id;
    private final int weight;
    private final String description;
    private final double aggressiveness;
    private final double sociability;
    private final double speedMultiplier;

    public BotArchetype(
            String id,
            int weight,
            String description,
            double aggressiveness,
            double sociability,
            double speedMultiplier
    ) {
        this.id = id.toLowerCase(Locale.ROOT);
        this.weight = Math.max(1, weight);
        this.description = description;
        this.aggressiveness = clamp01(aggressiveness);
        this.sociability = clamp01(sociability);
        this.speedMultiplier = Math.max(0.5, Math.min(1.6, speedMultiplier));
    }

    public String getId() {
        return id;
    }

    public int getWeight() {
        return weight;
    }

    public String getDescription() {
        return description;
    }

    public double getAggressiveness() {
        return aggressiveness;
    }

    public double getSociability() {
        return sociability;
    }

    public double getSpeedMultiplier() {
        return speedMultiplier;
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
