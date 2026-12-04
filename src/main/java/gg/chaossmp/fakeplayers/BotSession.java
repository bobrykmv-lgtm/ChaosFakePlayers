package gg.chaossmp.fakeplayers;

import org.bukkit.Location;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public final class BotSession {
    private final UUID tabProfileId;
    private final UUID entityId;
    private final String nickname;
    private final BotArchetype archetype;
    private final long sessionEndEpochMs;
    private final double personalityBias;
    private final Set<String> allies = new LinkedHashSet<>();

    private BotGoal currentGoal = BotGoal.CHOP_WOOD;
    private Location waypointLoc;
    private Location targetBlockLoc;
    private Location raidTargetLoc;
    private UUID combatTargetId;

    private String lastQuestion = "Есть ли у меня хоть какие-то ресурсы сейчас?";
    private String lastDecision = "Осматриваюсь и выбираю первую цель";

    private int logs;
    private int ironIngots;
    private int diamonds;
    private int enderPearls;
    private int food;
    private int saplings;
    private int structuresBuilt;
    private int raidsCompleted;
    private int kills;

    private boolean visitedNether;
    private boolean visitedEnd;
    private boolean sprinting;

    private long nextDecisionEpochMs;
    private long lastBlockActionEpochMs;
    private long lastAttackEpochMs;
    private long lastRaidEpochMs;
    private long pauseUntilEpochMs;

    public BotSession(
            UUID tabProfileId,
            UUID entityId,
            String nickname,
            BotArchetype archetype,
            long sessionEndEpochMs,
            double personalityBias
    ) {
        this.tabProfileId = tabProfileId;
        this.entityId = entityId;
        this.nickname = nickname;
        this.archetype = archetype;
        this.sessionEndEpochMs = sessionEndEpochMs;
        this.personalityBias = personalityBias;
    }

    public UUID getTabProfileId() { return tabProfileId; }
    public UUID getEntityId() { return entityId; }
    public String getNickname() { return nickname; }
    public BotArchetype getArchetype() { return archetype; }
    public long getSessionEndEpochMs() { return sessionEndEpochMs; }
    public double getPersonalityBias() { return personalityBias; }
    public Set<String> getAllies() { return allies; }

    public BotGoal getCurrentGoal() { return currentGoal; }
    public void setCurrentGoal(BotGoal currentGoal) { this.currentGoal = currentGoal; }

    public Location getWaypointLoc() { return waypointLoc; }
    public void setWaypointLoc(Location waypointLoc) { this.waypointLoc = waypointLoc; }

    public Location getTargetBlockLoc() { return targetBlockLoc; }
    public void setTargetBlockLoc(Location targetBlockLoc) { this.targetBlockLoc = targetBlockLoc; }

    public Location getRaidTargetLoc() { return raidTargetLoc; }
    public void setRaidTargetLoc(Location raidTargetLoc) { this.raidTargetLoc = raidTargetLoc; }

    public UUID getCombatTargetId() { return combatTargetId; }
    public void setCombatTargetId(UUID combatTargetId) { this.combatTargetId = combatTargetId; }

    public String getLastQuestion() { return lastQuestion; }
    public void setLastQuestion(String lastQuestion) { this.lastQuestion = lastQuestion; }

    public String getLastDecision() { return lastDecision; }
    public void setLastDecision(String lastDecision) { this.lastDecision = lastDecision; }

    public int getLogs() { return logs; }
    public void addLogs(int amount) { this.logs = Math.max(0, this.logs + amount); }
    public void consumeLogs(int amount) { this.logs = Math.max(0, this.logs - amount); }

    public int getIronIngots() { return ironIngots; }
    public void addIronIngots(int amount) { this.ironIngots = Math.max(0, this.ironIngots + amount); }
    public void consumeIronIngots(int amount) { this.ironIngots = Math.max(0, this.ironIngots - amount); }

    public int getDiamonds() { return diamonds; }
    public void addDiamonds(int amount) { this.diamonds = Math.max(0, this.diamonds + amount); }
    public void consumeDiamonds(int amount) { this.diamonds = Math.max(0, this.diamonds - amount); }

    public int getEnderPearls() { return enderPearls; }
    public void addEnderPearls(int amount) { this.enderPearls = Math.max(0, this.enderPearls + amount); }

    public int getFood() { return food; }
    public void addFood(int amount) { this.food = Math.max(0, this.food + amount); }
    public void consumeFood(int amount) { this.food = Math.max(0, this.food - amount); }

    public int getSaplings() { return saplings; }
    public void addSaplings(int amount) { this.saplings = Math.max(0, this.saplings + amount); }

    public int getStructuresBuilt() { return structuresBuilt; }
    public void incrementStructuresBuilt() { this.structuresBuilt++; }

    public int getRaidsCompleted() { return raidsCompleted; }
    public void incrementRaidsCompleted() { this.raidsCompleted++; }

    public int getKills() { return kills; }
    public void incrementKills() { this.kills++; }

    public boolean isVisitedNether() { return visitedNether; }
    public void setVisitedNether(boolean visitedNether) { this.visitedNether = visitedNether; }

    public boolean isVisitedEnd() { return visitedEnd; }
    public void setVisitedEnd(boolean visitedEnd) { this.visitedEnd = visitedEnd; }

    public boolean isSprinting() { return sprinting; }
    public void setSprinting(boolean sprinting) { this.sprinting = sprinting; }

    public long getNextDecisionEpochMs() { return nextDecisionEpochMs; }
    public void setNextDecisionEpochMs(long nextDecisionEpochMs) { this.nextDecisionEpochMs = nextDecisionEpochMs; }

    public long getLastBlockActionEpochMs() { return lastBlockActionEpochMs; }
    public void setLastBlockActionEpochMs(long lastBlockActionEpochMs) { this.lastBlockActionEpochMs = lastBlockActionEpochMs; }

    public long getLastAttackEpochMs() { return lastAttackEpochMs; }
    public void setLastAttackEpochMs(long lastAttackEpochMs) { this.lastAttackEpochMs = lastAttackEpochMs; }

    public long getLastRaidEpochMs() { return lastRaidEpochMs; }
    public void setLastRaidEpochMs(long lastRaidEpochMs) { this.lastRaidEpochMs = lastRaidEpochMs; }

    public long getPauseUntilEpochMs() { return pauseUntilEpochMs; }
    public void setPauseUntilEpochMs(long pauseUntilEpochMs) { this.pauseUntilEpochMs = pauseUntilEpochMs; }
}
