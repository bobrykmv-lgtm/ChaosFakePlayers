package gg.chaossmp.fakeplayers;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

public final class TabPresenceService {

    private final ChaosFakePlayersPlugin plugin;
    private final PluginConfig config;

    private boolean initialized = false;
    private boolean reflectionAvailable = false;
    private Method getHandleMethod;
    private Field connectionField;
    private Method sendPacketMethod;
    private Constructor<?> profileConstructor;
    private EnumSet<?> addActionSet;
    private Enum<?> survivalGameType;
    private Method fromStringOrNullMethod;
    private Constructor<?> entry8Constructor;
    private Constructor<?> entry7Constructor;
    private Constructor<?> addPacketConstructor;
    private Constructor<?> removePacketConstructor;

    public TabPresenceService(ChaosFakePlayersPlugin plugin, PluginConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    public void resetCache() {
        this.initialized = false;
        this.reflectionAvailable = false;
    }

    public void syncSessionToAll(BotSession session, boolean add) {
        if (!config.isShowInTab()) return;
        ensureInitialized();
        if (!reflectionAvailable) return;

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            sendToViewer(viewer, session, add);
        }
    }

    public void sendToViewer(Player viewer, BotSession session, boolean add) {
        if (!config.isShowInTab() || viewer == null || !viewer.isOnline()) return;
        ensureInitialized();
        if (!reflectionAvailable) return;

        try {
            Object handle = getHandleMethod.invoke(viewer);
            if (connectionField == null) {
                connectionField = findField(handle.getClass(), "connection", "playerConnection");
                if (connectionField != null) {
                    connectionField.setAccessible(true);
                }
            }
            if (connectionField == null) return;

            Object connection = connectionField.get(handle);
            if (connection == null) return;

            if (sendPacketMethod == null) {
                sendPacketMethod = findPacketSendMethod(connection.getClass());
            }
            if (sendPacketMethod == null) return;

            Object packet;
            if (add) {
                Object profile = profileConstructor.newInstance(session.getTabProfileId(), session.getNickname());
                Object displayName = fromStringOrNullMethod.invoke(null, session.getNickname());
                Object entry = (entry8Constructor != null)
                        ? entry8Constructor.newInstance(session.getTabProfileId(), profile, true, 25, survivalGameType, displayName, true, 0)
                        : entry7Constructor.newInstance(session.getTabProfileId(), profile, true, 25, survivalGameType, displayName, 0);
                packet = addPacketConstructor.newInstance(addActionSet, List.of(entry));
            } else {
                packet = removePacketConstructor.newInstance(List.of(session.getTabProfileId()));
            }

            sendPacketMethod.invoke(connection, packet);
        } catch (Throwable ignored) {
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void ensureInitialized() {
        if (initialized) return;
        initialized = true;

        try {
            Class<?> updatePacketClass = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket");
            Class<Enum> actionEnumClass = (Class<Enum>) Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket$Action");
            Class<?> entryClass = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket$Entry");
            Class<?> gameProfileClass = Class.forName("com.mojang.authlib.GameProfile");
            Class<Enum> gameTypeClass = (Class<Enum>) Class.forName("net.minecraft.world.level.GameType");
            Class<?> removePacketClass = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket");

            String cbPackage = Bukkit.getServer().getClass().getPackage().getName();
            Class<?> craftChatMessageClass = Class.forName(cbPackage + ".util.CraftChatMessage");

            profileConstructor = gameProfileClass.getConstructor(UUID.class, String.class);
            addActionSet = EnumSet.of(Enum.valueOf(actionEnumClass, "ADD_PLAYER"));
            survivalGameType = Enum.valueOf(gameTypeClass, "SURVIVAL");
            fromStringOrNullMethod = craftChatMessageClass.getMethod("fromStringOrNull", String.class);
            addPacketConstructor = updatePacketClass.getConstructor(EnumSet.class, List.class);
            removePacketConstructor = removePacketClass.getConstructor(List.class);

            for (Constructor<?> ctor : entryClass.getDeclaredConstructors()) {
                Class<?>[] params = ctor.getParameterTypes();
                if (params.length == 8) {
                    ctor.setAccessible(true);
                    entry8Constructor = ctor;
                } else if (params.length == 7) {
                    ctor.setAccessible(true);
                    entry7Constructor = ctor;
                }
            }

            reflectionAvailable = (entry8Constructor != null || entry7Constructor != null);
        } catch (Throwable ex) {
            reflectionAvailable = false;
            plugin.getLogger().fine("Пакетный TAB-менеджер недоступен в текущем окружении: " + ex.getMessage());
        }
    }

    private Method findPacketSendMethod(Class<?> connectionClass) {
        try {
            Class<?> packetInterface = Class.forName("net.minecraft.network.protocol.Packet");
            for (String name : List.of("send", "sendPacket")) {
                try {
                    return connectionClass.getMethod(name, packetInterface);
                } catch (NoSuchMethodException ignored) {
                }
            }
        } catch (ClassNotFoundException ignored) {
        }
        return null;
    }

    private Field findField(Class<?> clazz, String... names) {
        for (String name : names) {
            try {
                return clazz.getField(name);
            } catch (NoSuchFieldException ignored) {
                try {
                    return clazz.getDeclaredField(name);
                } catch (NoSuchFieldException ignored2) {
                }
            }
        }
        return null;
    }
}
