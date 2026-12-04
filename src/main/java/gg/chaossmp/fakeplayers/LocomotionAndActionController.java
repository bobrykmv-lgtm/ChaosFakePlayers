package gg.chaossmp.fakeplayers;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.Collection;

public final class LocomotionAndActionController {

    public boolean moveTo(
            LivingEntity entity,
            Location target,
            double speed
    ) {
        if (!isUsable(entity) || target == null) {
            return false;
        }

        if (entity.getWorld() != target.getWorld()) {
            return false;
        }

        Location current = entity.getLocation();

        Vector direction = target.toVector()
                .subtract(current.toVector());

        if (direction.lengthSquared() < 1.0) {
            entity.setVelocity(new Vector(0, 0, 0));
            return true;
        }

        direction.normalize();

        double safeSpeed = Math.max(0.05, Math.min(speed, 1.5));

        Vector velocity = direction.multiply(safeSpeed);

        if (entity.isOnGround()
                && entity.getLocation().getBlock().getRelative(0, 1, 0)
                .getType().isSolid()) {
            velocity.setY(0.35);
        } else {
            velocity.setY(entity.getVelocity().getY());
        }

        entity.setVelocity(velocity);

        return true;
    }

    public boolean stop(LivingEntity entity) {
        if (!isUsable(entity)) {
            return false;
        }

        entity.setVelocity(new Vector(0, 0, 0));
        return true;
    }

    public boolean attack(
            LivingEntity attacker,
            LivingEntity target,
            double damage
    ) {
        if (!isUsable(attacker) || !isUsable(target)) {
            return false;
        }

        if (attacker == target) {
            return false;
        }

        if (attacker.getWorld() != target.getWorld()) {
            return false;
        }

        if (attacker.getLocation().distanceSquared(
                target.getLocation()) > 16) {
            return false;
        }

        target.damage(Math.max(0.0, damage), attacker);

        return true;
    }

    public boolean collectNearbyItems(
            LivingEntity entity,
            double radius
    ) {
        if (!isUsable(entity)) {
            return false;
        }

        double safeRadius = Math.max(0.5, Math.min(radius, 8.0));

        Collection<Entity> nearby = entity.getNearbyEntities(
                safeRadius,
                safeRadius,
                safeRadius
        );

        boolean found = false;

        for (Entity nearbyEntity : nearby) {
            if (!(nearbyEntity instanceof
                    org.bukkit.entity.Item item)) {
                continue;
            }

            if (item.isDead()) {
                continue;
            }

            Vector direction = entity.getLocation().toVector()
                    .subtract(item.getLocation().toVector());

            if (direction.lengthSquared() > 0) {
                item.setVelocity(direction.normalize().multiply(0.25));
                found = true;
            }
        }

        return found;
    }

    public boolean breakBlock(
            LivingEntity entity,
            Location blockLocation
    ) {
        if (!isUsable(entity) || blockLocation == null) {
            return false;
        }

        World world = entity.getWorld();

        if (world != blockLocation.getWorld()) {
            return false;
        }

        if (entity.getLocation().distanceSquared(blockLocation) > 25) {
            return false;
        }

        Material material = blockLocation.getBlock().getType();

        if (material.isAir() || !material.isBlock()) {
            return false;
        }

        return blockLocation.getBlock().breakNaturally();
    }

    public boolean placeBlock(
            LivingEntity entity,
            Location location,
            Material material
    ) {
        if (!isUsable(entity) || location == null || material == null) {
            return false;
        }

        if (!material.isBlock()) {
            return false;
        }

        if (entity.getWorld() != location.getWorld()) {
            return false;
        }

        if (entity.getLocation().distanceSquared(location) > 25) {
            return false;
        }

        if (!location.getBlock().isEmpty()) {
            return false;
        }

        location.getBlock().setType(material);

        return true;
    }

    public Player findNearestPlayer(
            LivingEntity entity,
            double radius
    ) {
        if (!isUsable(entity)) {
            return null;
        }

        double safeRadius = Math.max(1, Math.min(radius, 128));

        Player nearest = null;
        double nearestDistance = safeRadius * safeRadius;

        for (Player player : entity.getWorld().getPlayers()) {
            if (!player.isOnline() || player.isDead()) {
                continue;
            }

            double distance = player.getLocation()
                    .distanceSquared(entity.getLocation());

            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = player;
            }
        }

        return nearest;
    }

    private boolean isUsable(LivingEntity entity) {
        return entity != null
                && entity.isValid()
                && !entity.isDead();
    }
}
