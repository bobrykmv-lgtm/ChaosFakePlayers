package gg.chaossmp.fakeplayers;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

public final class TabPresenceService {

    private final ChaosFakePlayersPlugin plugin;
    private final PluginConfig config;

    public TabPresenceService(ChaosFakePlayersPlugin plugin, PluginConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    public void resetCache() {
        // Не потрібно для прямого NMS-виклику
    }

    public void syncSessionToAll(BotSession session, boolean add) {
        if (!config.isShowInTab()) return;
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            sendToViewer(viewer, session, add);
        }
    }

    public void sendToViewer(Player viewer, BotSession session, boolean add) {
        if (!config.isShowInTab() || viewer == null || !viewer.isOnline()) return;

        Object handle = plugin.getNpcHandle(session.getEntityId());
        if (!(handle instanceof ServerPlayer npc)) return;

        GameProfile profile = npc.getGameProfile();
        UUID uuid = profile.id();

        ServerPlayer viewerHandle = ((CraftPlayer) viewer).getHandle();
        if (add) {
            ClientboundPlayerInfoUpdatePacket addPacket =
                    ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(npc));
            viewerHandle.connection.send(addPacket);
        } else {
            ClientboundPlayerInfoRemovePacket removePacket =
                    new ClientboundPlayerInfoRemovePacket(List.of(uuid));
            viewerHandle.connection.send(removePacket);
        }
    }
}
