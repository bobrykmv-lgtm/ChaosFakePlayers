package gg.chaossmp.fakeplayers;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class ChatBehaviorController {

    private record QueuedMessage(UUID botEntityId, String targetPlayer, String text, long executeAtEpochMs) {
    }

    private final ChaosFakePlayersPlugin plugin;
    private final PluginConfig config;
    private final PhraseDictionary dictionary;
    private final List<QueuedMessage> queue = Collections.synchronizedList(new ArrayList<>());

    public ChatBehaviorController(ChaosFakePlayersPlugin plugin, PluginConfig config) {
        this.plugin = plugin;
        this.config = config;
        this.dictionary = new PhraseDictionary(config.getPhrasePools());
    }

    public void reloadDictionary() {
        // Обновляем словарь при перезагрузке конфигурации
    }

    public void handlePlayerChat(Player sender, String rawMessage) {
        if (!config.isEnabled() || !config.isChatEnabled()) return;
        List<BotSession> bots = new ArrayList<>(plugin.getActiveBots().values());
        if (bots.isEmpty()) return;

        String lower = rawMessage.toLowerCase(Locale.ROOT).trim();
        Set<String> tokens = dictionary.tokenize(lower);
        PhraseDictionary.Intent intent = dictionary.detectIntent(lower, tokens);
        String topic = dictionary.detectTopic(tokens);

        List<BotSession> candidates = new ArrayList<>();
        for (BotSession bot : bots) {
            boolean mentioned = lower.contains(bot.getNickname().toLowerCase(Locale.ROOT));
            double chance = mentioned ? 1.0 : config.getReactToPlayerChatChance();
            if (mentioned || ThreadLocalRandom.current().nextDouble() <= chance) {
                candidates.add(bot);
            }
        }

        if (candidates.isEmpty()) return;

        // Отвечает один выбранный бот, чтобы избежать хора ответов
        BotSession chosen = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        applyGoalFromIntent(chosen, sender, intent);

        long delayTicks = ThreadLocalRandom.current().nextInt(config.getReplyDelayMinTicks(), config.getReplyDelayMaxTicks() + 1);
        String reply = dictionary.buildReply(sender.getName(), intent, topic);
        enqueue(chosen, sender.getName(), reply, delayTicks);
    }

    public void tickSpontaneousChat() {
        if (!config.isEnabled() || !config.isChatEnabled()) return;
        if (ThreadLocalRandom.current().nextDouble() > config.getSpontaneousChance()) return;

        List<BotSession> bots = new ArrayList<>(plugin.getActiveBots().values());
        if (bots.isEmpty()) return;

        BotSession speaker = bots.get(ThreadLocalRandom.current().nextInt(bots.size()));
        Player realPlayer = plugin.findRandomRealPlayer();
        String playerName = realPlayer != null ? realPlayer.getName() : null;

        String pool = switch (speaker.getCurrentGoal()) {
            case CHOP_WOOD -> "woodcutting";
            case MINE_ORES -> "mining";
            case BUILD_SHELTER -> "building";
            case GO_NETHER, GO_END -> "dimensions";
            case RAID_BASES -> "raiding";
            case TRADE_PLAYERS -> "trade";
            case FORM_ALLIANCE -> "alliance";
            case PVP_HUNT -> "pvp";
        };

        String line = dictionary.pickPoolPhrase(pool, playerName);
        enqueue(speaker, playerName, line, 20L);
    }

    public void tickQueue() {
        if (queue.isEmpty()) return;
        long now = System.currentTimeMillis();
        List<QueuedMessage> ready = new ArrayList<>();

        synchronized (queue) {
            var it = queue.iterator();
            while (it.hasNext()) {
                QueuedMessage msg = it.next();
                if (now >= msg.executeAtEpochMs()) {
                    ready.add(msg);
                    it.remove();
                }
            }
        }

        for (QueuedMessage msg : ready) {
            BotSession session = plugin.getActiveBots().get(msg.botEntityId());
            if (session == null) continue;
            Entity body = Bukkit.getEntity(session.getEntityId());
            if (body == null || !body.isValid() || body.isDead()) continue;

            Component formatted = Component.text("• ", NamedTextColor.WHITE)
                    .append(Component.text(session.getNickname(), NamedTextColor.WHITE))
                    .append(Component.text(" » ", NamedTextColor.GOLD))
                    .append(Component.text(msg.text(), NamedTextColor.GRAY));
            Bukkit.broadcast(formatted);
        }
    }

    public void sendImmediatePoolMessage(BotSession bot, String poolKey, String playerName) {
        if (!config.isEnabled() || !config.isChatEnabled() || bot == null) return;
        String line = dictionary.pickPoolPhrase(poolKey, playerName);
        Component formatted = Component.text("• ", NamedTextColor.WHITE)
                .append(Component.text(bot.getNickname(), NamedTextColor.WHITE))
                .append(Component.text(" » ", NamedTextColor.GOLD))
                .append(Component.text(line, NamedTextColor.GRAY));
        Bukkit.broadcast(formatted);
    }

    public void removeMessagesForPlayer(String playerName) {
        queue.removeIf(msg -> playerName.equalsIgnoreCase(msg.targetPlayer()));
    }

    public void removeMessagesForBot(UUID botEntityId) {
        queue.removeIf(msg -> botEntityId.equals(msg.botEntityId()));
    }

    private void enqueue(BotSession bot, String targetPlayer, String text, long delayTicks) {
        if (text == null || text.isBlank()) return;
        long executeAt = System.currentTimeMillis() + Math.max(250L, delayTicks * 50L);
        queue.add(new QueuedMessage(bot.getEntityId(), targetPlayer, text, executeAt));
    }

    private void applyGoalFromIntent(BotSession bot, Player sender, PhraseDictionary.Intent intent) {
        switch (intent) {
            case ALLIANCE -> {
                if (bot.getAllies().size() < 4) {
                    bot.getAllies().add(sender.getName());
                }
                bot.setCurrentGoal(BotGoal.FORM_ALLIANCE);
            }
            case TRADE -> {
                if (config.isTradingEnabled()) {
                    bot.setCurrentGoal(BotGoal.TRADE_PLAYERS);
                }
            }
            case PVP -> {
                if (config.isPvpEnabled()) {
                    bot.setCurrentGoal(BotGoal.PVP_HUNT);
                    bot.setCombatTargetId(sender.getUniqueId());
                }
            }
            case MINING -> bot.setCurrentGoal(BotGoal.MINE_ORES);
            case WOODCUTTING -> bot.setCurrentGoal(BotGoal.CHOP_WOOD);
            case BUILDING -> bot.setCurrentGoal(BotGoal.BUILD_SHELTER);
            case DIMENSIONS -> {
                if (config.isNetherEnabled()) {
                    bot.setCurrentGoal(BotGoal.GO_NETHER);
                }
            }
            default -> {
            }
        }
    }
}
