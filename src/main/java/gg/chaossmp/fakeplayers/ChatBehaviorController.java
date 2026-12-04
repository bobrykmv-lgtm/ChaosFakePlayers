package gg.chaossmp.fakeplayers;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Locale;
import java.util.Random;

public class ChatBehaviorController {

    private final JavaPlugin plugin;
    private final PhraseDictionary dictionary;
    private final Random random = new Random();

    private long lastGlobalMessageTime = 0;

    public ChatBehaviorController(JavaPlugin plugin, PhraseDictionary dictionary) {
        this.plugin = plugin;
        this.dictionary = dictionary;
    }

    /**
     * Обробляє повідомлення реального гравця.
     */
    public void handlePlayerMessage(
            Player player,
            String message,
            Collection<BotSession> sessions
    ) {
        if (player == null || message == null || message.isBlank() || sessions == null) {
            return;
        }

        String normalized = message.toLowerCase(Locale.ROOT);

        for (BotSession session : sessions) {
            if (session == null) {
                continue;
            }

            String botName = getSessionName(session);

            if (botName.isBlank()) {
                continue;
            }

            boolean mentioned = normalized.contains(botName.toLowerCase(Locale.ROOT));

            if (!mentioned && random.nextDouble() > 0.12) {
                continue;
            }

            long delay = 20L + random.nextInt(80);

            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!plugin.isEnabled()) {
                    return;
                }

                String response = getResponse(message);

                if (response == null || response.isBlank()) {
                    return;
                }

                Bukkit.broadcast(Component.text("<" + botName + "> " + response));
            }, delay);

            break;
        }
    }

    /**
     * Випадкове повідомлення бота.
     */
    public void sendAmbientMessage(BotSession session) {
        if (session == null) {
            return;
        }

        long now = System.currentTimeMillis();

        if (now - lastGlobalMessageTime < 8000) {
            return;
        }

        if (random.nextDouble() > 0.25) {
            return;
        }

        String name = getSessionName(session);
        String phrase = getRandomPhrase();

        if (name.isBlank() || phrase == null || phrase.isBlank()) {
            return;
        }

        lastGlobalMessageTime = now;

        Bukkit.broadcast(Component.text("<" + name + "> " + phrase));
    }

    /**
     * Отримує відповідь із PhraseDictionary.
     */
    private String getResponse(String message) {
        try {
            Object intent = dictionary.getClass()
                    .getMethod("analyze", String.class)
                    .invoke(dictionary, message);

            if (intent == null) {
                return getRandomPhrase();
            }

            Object response = dictionary.getClass()
                    .getMethod("getResponse", intent.getClass())
                    .invoke(dictionary, intent);

            if (response instanceof String text) {
                return text;
            }

        } catch (Exception ignored) {
        }

        return getRandomPhrase();
    }

    /**
     * Отримує випадкову фразу з PhraseDictionary.
     */
    private String getRandomPhrase() {
        try {
            Object phrase = dictionary.getClass()
                    .getMethod("getRandomPhrase")
                    .invoke(dictionary);

            if (phrase == null) {
                return null;
            }

            if (phrase instanceof String text) {
                return text;
            }

            try {
                Object text = phrase.getClass()
                        .getMethod("text")
                        .invoke(phrase);

                if (text instanceof String result) {
                    return result;
                }
            } catch (Exception ignored) {
            }

            try {
                Object text = phrase.getClass()
                        .getMethod("getText")
                        .invoke(phrase);

                if (text instanceof String result) {
                    return result;
                }
            } catch (Exception ignored) {
            }

        } catch (Exception ignored) {
        }

        return null;
    }

    private String getSessionName(BotSession session) {
        String[] methods = {
                "getName",
                "getNickname",
                "getNick",
                "name"
        };

        for (String methodName : methods) {
            try {
                Method method = session.getClass().getMethod(methodName);
                Object result = method.invoke(session);

                if (result instanceof String text) {
                    return text;
                }
            } catch (Exception ignored) {
            }
        }

        return "";
    }

    public void shutdown() {
        // У цьому класі немає власних таймерів.
    }
}
