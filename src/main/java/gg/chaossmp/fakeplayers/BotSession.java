package gg.chaossmp.fakeplayers;

import org.bukkit.Location;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class BotSession {

    private final UUID profileId;
    private final UUID entityId;
    private final String name;
    private final BotArchetype archetype;

    private final long createdAt;

    private final Set<UUID> allies = new HashSet<>();
    private final Map<String, Integer> resources = new HashMap<>();

    private BotGoal goal = BotGoal.IDLE;
    private Location waypoint;

    private String lastThought = "Я только появился на сервере.";

    private long lastAction;
    private long lastChat;
    private long lastDecision;

    private boolean active = true;

    public BotSession(
            UUID profileId,
            UUID entityId,
            String name,
            BotArchetype archetype
    ) {
        this.profileId = profileId;
        this.entityId = entityId;
        this.name = name;
        this.archetype = archetype;
        this.createdAt = System.currentTimeMillis();

        resources.put("wood", 0);
        resources.put("stone", 0);
        resources.put("iron", 0);
        resources.put("gold", 0);
        resources.put("diamond", 0);
        resources.put("food", 0);
    }

    public UUID getProfileId() {
        return profileId;
    }

    public UUID getEntityId() {
        return entityId;
    }

    public String getName() {
        return name;
    }

    public BotArchetype getArchetype() {
        return archetype;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getLastAction() {
        return lastAction;
    }

    public void setLastAction(long lastAction) {
        this.lastAction = lastAction;
    }

    public long getLastChat() {
        return lastChat;
    }

    public void setLastChat(long lastChat) {
        this.lastChat = lastChat;
    }

    public long getLastDecision() {
        return lastDecision;
    }

    public void setLastDecision(long lastDecision) {
        this.lastDecision = lastDecision;
    }

    public BotGoal getGoal() {
        return goal;
    }

    public void setGoal(BotGoal goal) {
        this.goal = goal == null ? BotGoal.IDLE : goal;
    }

    public Location getWaypoint() {
        return waypoint == null ? null : waypoint.clone();
    }

    public void setWaypoint(Location waypoint) {
        this.waypoint = waypoint == null ? null : waypoint.clone();
    }

    public String getLastThought() {
        return lastThought;
    }

    public void setLastThought(String lastThought) {
        this.lastThought = lastThought == null ? "" : lastThought;
    }

    public Set<UUID> getAllies() {
        return new HashSet<>(allies);
    }

    public void addAlly(UUID uuid) {
        if (uuid != null) {
            allies.add(uuid);
        }
    }

    public void removeAlly(UUID uuid) {
        allies.remove(uuid);
    }

    public boolean isAlly(UUID uuid) {
        return allies.contains(uuid);
    }

    public int getResource(String resource) {
        return resources.getOrDefault(resource.toLowerCase(), 0);
    }

    public void addResource(String resource, int amount) {
        if (resource == null || amount <= 0) {
            return;
        }

        String key = resource.toLowerCase();

        resources.put(key, getResource(key) + amount);
    }

    public boolean removeResource(String resource, int amount) {
        if (resource == null || amount <= 0) {
            return false;
        }

        String key = resource.toLowerCase();
        int current = getResource(key);

        if (current < amount) {
            return false;
        }

        resources.put(key, current - amount);
        return true;
    }

    public Map<String, Integer> getResources() {
        return new HashMap<>(resources);
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public long getLifetimeMillis() {
        return System.currentTimeMillis() - createdAt;
    }
}
