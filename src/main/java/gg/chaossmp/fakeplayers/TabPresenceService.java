package gg.chaossmp.fakeplayers;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.server.level.ServerPlayer;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TabPresenceService {

    private final JavaPlugin plugin;

    private final Set<UUID> registeredBots =
            ConcurrentHashMap.newKeySet();

    public TabPresenceService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Додає профіль NPC у TAB для всіх онлайн-гравців.
     */
    public void addToTab(GameProfile profile, ServerPlayer npc) {
        if (profile == null || npc == null) {
            return;
        }

        UUID uuid = profile.getId();

        if (uuid == null) {
            return;
        }

        if (!registeredBots.add(uuid)) {
            return;
        }

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!plugin.isEnabled()) {
                return;
            }

            ClientboundPlayerInfoUpdatePacket packet =
                    ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(
                            npc
                    );

            for (Player player : Bukkit.getOnlinePlayers()) {
                sendPacket(player, packet);
            }
        });
    }

    /**
     * Видаляє NPC з TAB.
     */
    public void removeFromTab(UUID uuid) {
        if (uuid == null || !registeredBots.remove(uuid)) {
            return;
        }

        Bukkit.getScheduler().runTask(plugin, () -> {
            ClientboundPlayerInfoRemovePacket packet =
                    new ClientboundPlayerInfoRemovePacket(
                            java.util.List.of(uuid)
                    );

            for (Player player : Bukkit.getOnlinePlayers()) {
                sendPacket(player, packet);
            }
        });
    }

    /**
     * Повторно додає всіх ботів у TAB новому гравцю.
     */
    public void sendBotsToPlayer(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }

        // Для цього потрібне збереження ServerPlayer кожного NPC.
        // Самих UUID недостатньо для створення Player Info Update.
    }

    /**
     * Перевіряє реєстрацію бота.
     */
    public boolean isRegistered(UUID uuid) {
        return uuid != null && registeredBots.contains(uuid);
    }

    /**
     * Повертає кількість ботів у TAB.
     */
    public int getRegisteredCount() {
        return registeredBots.size();
    }

    /**
     * Відправляє NMS-пакет клієнту.
     */
    private void sendPacket(Player player, Object packet) {
        if (player == null || !player.isOnline()) {
            return;
        }

        try {
            ServerPlayer serverPlayer =
                    ((CraftPlayer) player).getHandle();

            serverPlayer.connection.send(
                    (net.minecraft.network.protocol.Packet<?>) packet
            );

        } catch (Exception exception) {
            plugin.getLogger().warning(
                    "Не удалось отправить TAB-пакет игроку "
                            + player.getName() + ": "
                            + exception.getMessage()
            );
        }
    }

    /**
     * Очищує список ботів.
     */
    public void clear() {
        for (UUID uuid : Set.copyOf(registeredBots)) {
            removeFromTab(uuid);
        }
    }

    public void shutdown() {
        clear();
    }
}
