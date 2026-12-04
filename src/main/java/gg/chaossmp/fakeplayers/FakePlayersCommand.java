package gg.chaossmp.fakeplayers;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

public final class FakePlayersCommand implements CommandExecutor, TabCompleter {

    private final ChaosFakePlayersPlugin plugin;
    private final PluginConfig config;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public FakePlayersCommand(ChaosFakePlayersPlugin plugin, PluginConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (!sender.hasPermission("chaosfakeplayers.admin")) {
            sender.sendMessage(miniMessage.deserialize(config.getPrefix() + config.getNoPermissionMessage()));
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(miniMessage.deserialize(config.getPrefix()
                    + "<gray>Команды: <white>/" + label + " <spawn|remove|clear|list|brain|goal|tp|reload>"));
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "spawn" -> {
                int count = 1;
                String archetype = null;
                if (args.length >= 2) {
                    try {
                        count = Math.max(1, Math.min(30, Integer.parseInt(args[1])));
                    } catch (NumberFormatException ignored) {
                        archetype = args[1];
                    }
                }
                if (args.length >= 3) {
                    archetype = args[2];
                }

                int spawned = 0;
                for (int i = 0; i < count; i++) {
                    BotSession created = plugin.spawnBot(null, archetype);
                    if (created != null) {
                        spawned++;
                        if (count == 1) {
                            sender.sendMessage(miniMessage.deserialize(config.getPrefix()
                                    + config.getSpawnedMessage()
                                            .replace("{player}", created.getNickname())
                                            .replace("{archetype}", created.getArchetype().getId())));
                        }
                    }
                }
                if (count > 1) {
                    sender.sendMessage(miniMessage.deserialize(config.getPrefix()
                            + "<green>Создано ботов: <white>" + spawned));
                }
            }
            case "remove" -> {
                if (args.length < 2) {
                    sender.sendMessage(miniMessage.deserialize(config.getPrefix() + "<red>Укажите ник бота."));
                    return true;
                }
                BotSession target = plugin.getBotByName(args[1]);
                if (target == null) {
                    sender.sendMessage(miniMessage.deserialize(config.getPrefix() + "<red>Такого активного бота нет."));
                    return true;
                }
                plugin.despawnBot(target, config.isBroadcastJoinQuit(), false);
                sender.sendMessage(miniMessage.deserialize(config.getPrefix()
                        + config.getRemovedMessage().replace("{player}", target.getNickname())));
            }
            case "clear" -> {
                int count = plugin.getActiveBots().size();
                for (BotSession session : new ArrayList<>(plugin.getActiveBots().values())) {
                    plugin.despawnBot(session, false, false);
                }
                sender.sendMessage(miniMessage.deserialize(config.getPrefix()
                        + config.getClearedMessage().replace("{count}", String.valueOf(count))));
            }
            case "list" -> {
                if (plugin.getActiveBots().isEmpty()) {
                    sender.sendMessage(miniMessage.deserialize(config.getPrefix() + "<gray>Активных ботов нет."));
                    return true;
                }
                String joined = plugin.getActiveBots().values().stream()
                        .sorted(Comparator.comparing(s -> s.getNickname().toLowerCase(Locale.ROOT)))
                        .map(s -> "<white>" + s.getNickname() + " <gray>(<yellow>" + s.getArchetype().getId() + "<gray>)")
                        .collect(Collectors.joining("<gray>, "));
                sender.sendMessage(miniMessage.deserialize(config.getPrefix()
                        + "<green>Онлайн ботов (<white>" + plugin.getActiveBots().size() + "<green>): " + joined));
            }
            case "brain" -> {
                if (args.length < 2) {
                    sender.sendMessage(miniMessage.deserialize(config.getPrefix() + "<red>Укажите ник бота."));
                    return true;
                }
                BotSession target = plugin.getBotByName(args[1]);
                if (target == null) {
                    sender.sendMessage(miniMessage.deserialize(config.getPrefix() + "<red>Такого бота нет в сети."));
                    return true;
                }
                sender.sendMessage(miniMessage.deserialize(config.getPrefix()
                        + "<aqua>" + target.getNickname()
                        + " <gray>| Вопрос: <white>" + target.getLastQuestion()
                        + " <gray>| Решение: <green>" + target.getLastDecision()
                        + " <gray>| Цель: <yellow>" + target.getCurrentGoal().name()
                        + " <gray>| Дерево: <white>" + target.getLogs()
                        + " <gray>| Железо: <white>" + target.getIronIngots()));
            }
            case "goal" -> {
                if (args.length < 3) {
                    sender.sendMessage(miniMessage.deserialize(config.getPrefix()
                            + "<red>Использование: <white>/" + label + " goal <ник|all> <цель>"));
                    return true;
                }
                BotGoal goal;
                try {
                    goal = BotGoal.valueOf(args[2].toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException ex) {
                    sender.sendMessage(miniMessage.deserialize(config.getPrefix() + "<red>Неизвестная цель."));
                    return true;
                }

                if (args[1].equalsIgnoreCase("all")) {
                    plugin.getActiveBots().values().forEach(bot -> {
                        bot.setCurrentGoal(goal);
                        bot.setLastDecision("Получил указание: " + goal.name());
                    });
                    sender.sendMessage(miniMessage.deserialize(config.getPrefix()
                            + "<green>Всем ботам задана цель <yellow>" + goal.name()));
                } else {
                    BotSession bot = plugin.getBotByName(args[1]);
                    if (bot == null) {
                        sender.sendMessage(miniMessage.deserialize(config.getPrefix() + "<red>Бот не найден."));
                        return true;
                    }
                    bot.setCurrentGoal(goal);
                    bot.setLastDecision("Получил указание: " + goal.name());
                    sender.sendMessage(miniMessage.deserialize(config.getPrefix()
                            + "<green>Цель <white>" + bot.getNickname() + " <green>изменена на <yellow>" + goal.name()));
                }
            }
            case "tp" -> {
                if (args.length < 2) {
                    sender.sendMessage(miniMessage.deserialize(config.getPrefix()
                            + "<red>Использование: <white>/" + label + " tp <all|ник_бота> [цель_игрок_или_бот]"));
                    return true;
                }
                String who = args[1];
                String destName = args.length >= 3 ? args[2] : null;
                Location dest = plugin.resolveTeleportLocation(sender, destName);
                if (dest == null) {
                    sender.sendMessage(miniMessage.deserialize(config.getPrefix() + "<red>Не удалось определить точку назначения."));
                    return true;
                }

                if (who.equalsIgnoreCase("all")) {
                    int moved = 0;
                    for (BotSession bot : plugin.getActiveBots().values()) {
                        Entity body = Bukkit.getEntity(bot.getEntityId());
                        if (body != null && body.isValid()) {
                            bot.setWaypointLoc(dest.clone());
                            body.teleport(dest.clone().add(
                                    ThreadLocalRandom.current().nextDouble(-1.5, 1.5),
                                    0.1,
                                    ThreadLocalRandom.current().nextDouble(-1.5, 1.5)
                            ));
                            moved++;
                        }
                    }
                    sender.sendMessage(miniMessage.deserialize(config.getPrefix()
                            + "<green>Телепортировано ботов: <white>" + moved));
                } else {
                    BotSession bot = plugin.getBotByName(who);
                    if (bot == null) {
                        sender.sendMessage(miniMessage.deserialize(config.getPrefix() + "<red>Такого бота нет в сети."));
                        return true;
                    }
                    Entity body = Bukkit.getEntity(bot.getEntityId());
                    if (body != null && body.isValid()) {
                        bot.setWaypointLoc(dest.clone());
                        body.teleport(dest);
                        sender.sendMessage(miniMessage.deserialize(config.getPrefix()
                                + "<green>Телепортирован <white>" + bot.getNickname()));
                    }
                }
            }
            case "reload" -> {
                plugin.reloadPluginState();
                sender.sendMessage(miniMessage.deserialize(config.getPrefix() + config.getReloadedMessage()));
            }
            default -> sender.sendMessage(miniMessage.deserialize(config.getPrefix()
                    + "<gray>Команды: <white>/" + label + " <spawn|remove|clear|list|brain|goal|tp|reload>"));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (!sender.hasPermission("chaosfakeplayers.admin")) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            return List.of("spawn", "remove", "clear", "list", "brain", "goal", "tp", "reload").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("remove")
                || args[0].equalsIgnoreCase("brain")
                || args[0].equalsIgnoreCase("goal")
                || args[0].equalsIgnoreCase("tp"))) {
            List<String> suggestions = new ArrayList<>();
            if (args[0].equalsIgnoreCase("goal") || args[0].equalsIgnoreCase("tp")) {
                suggestions.add("all");
            }
            plugin.getActiveBots().values().forEach(b -> suggestions.add(b.getNickname()));
            return suggestions.stream()
                    .distinct()
                    .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("goal")) {
            return Arrays.stream(BotGoal.values())
                    .map(Enum::name)
                    .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(args[2].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("tp")) {
            List<String> targets = new ArrayList<>();
            plugin.getActiveBots().values().forEach(b -> targets.add(b.getNickname()));
            for (Player player : Bukkit.getOnlinePlayers()) {
                targets.add(player.getName());
            }
            return targets.stream()
                    .distinct()
                    .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(args[2].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return Collections.emptyList();
    }
}
