package gg.chaossmp.fakeplayers;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.util.Collection;

public class PluginListeners implements Listener {

    private final JavaPlugin plugin;
    private final ChatBehaviorController chatController;

    public PluginListeners(
            JavaPlugin plugin,
            ChatBehaviorController chatController
    ) {
        this.plugin = plugin;
        this.chatController = chatController;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!event.getPlayer().isOnline()) {
                return;
            }

            // Тут можна додати логіку знайомства ботів із новим гравцем.
        }, 20L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // Боти не видаляються через вихід звичайного гравця.
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        String message = PlainTextComponentSerializer.plainText()
                .serialize(event.message());

        Bukkit.getScheduler().runTask(plugin, () -> {
            Collection<BotSession> sessions = getSessions();

            if (sessions == null || chatController == null) {
                return;
            }

            chatController.handlePlayerMessage(
                    event.getPlayer(),
                    message,
                    sessions
            );
        });
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        // Тут можна обробляти смерть NPC, якщо його Entity
        // використовується як фізична модель бота.
    }

    @SuppressWarnings("unchecked")
    private Collection<BotSession> getSessions() {
        String[] methods = {
                "getSessions",
                "getBotSessions"
        };

        for (String methodName : methods) {
            try {
                Method method = plugin.getClass().getMethod(methodName);
                Object result = method.invoke(plugin);

                if (result instanceof Collection<?>) {
                    return (Collection<BotSession>) result;
                }
            } catch (Exception ignored) {
            }
        }

        return null;
    }
}
