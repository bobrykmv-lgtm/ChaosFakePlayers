package gg.chaossmp.fakeplayers;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class FakePlayersCommand implements CommandExecutor, TabCompleter {

    private final JavaPlugin plugin;

    public FakePlayersCommand(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    private void send(CommandSender sender, String message) {
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&',
                "&8[&bChaosFakePlayers&8] &f" + message));
    }

    private boolean hasPermission(CommandSender sender) {
        if (sender.hasPermission("chaosfakeplayers.admin")) {
            return true;
        }

        send(sender, "&cУ вас немає дозволу на цю команду.");
        return false;
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (!hasPermission(sender)) {
            return true;
        }

        if (args.length == 0) {
            send(sender, "&7Команди:");
            send(sender, "&b/fp list &7- список ботів");
            send(sender, "&b/fp spawn &7- створити бота");
            send(sender, "&b/fp remove <нік> &7- видалити бота");
            send(sender, "&b/fp clear &7- видалити всіх ботів");
            send(sender, "&b/fp reload &7- перезавантажити конфігурацію");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "list" -> listBots(sender);

            case "spawn" -> {
                if (!(sender instanceof Player player)) {
                    send(sender, "&cЦю команду потрібно виконувати від гравця.");
                    return true;
                }

                Object result = invoke(plugin, "spawnBot", player.getLocation());

                if (result == null) {
                    send(sender, "&cМетод spawnBot не знайдений або не повернув результат.");
                } else {
                    send(sender, "&aЗапит на створення бота виконано.");
                }
            }

            case "remove" -> {
                if (args.length < 2) {
                    send(sender, "&cВикористання: /fp remove <нік>");
                    return true;
                }

                Object result = invoke(plugin, "removeBot", args[1]);

                if (result == null) {
                    send(sender, "&cНе вдалося викликати removeBot. Перевір головний клас.");
                } else {
                    send(sender, "&aЗапит на видалення бота виконано.");
                }
            }

            case "clear" -> {
                Object result = invoke(plugin, "removeAllBots");

                if (result == null) {
                    result = invoke(plugin, "clearBots");
                }

                if (result == null) {
                    send(sender, "&cМетод очищення ботів не знайдений.");
                } else {
                    send(sender, "&aЗапит на очищення виконано.");
                }
            }

            case "reload" -> {
                Object result = invoke(plugin, "reloadPluginConfig");

                if (result == null) {
                    plugin.reloadConfig();
                    send(sender, "&eКонфігурацію Bukkit перезавантажено.");
                } else {
                    send(sender, "&aКонфігурацію перезавантажено.");
                }
            }

            default -> send(sender, "&cНевідома команда. Використай /fp.");
        }

        return true;
    }

    private void listBots(CommandSender sender) {
        Object result = invoke(plugin, "getSessions");

        if (!(result instanceof Collection<?> sessions)) {
            send(sender, "&cНе вдалося отримати список ботів.");
            return;
        }

        send(sender, "&7Кількість ботів: &b" + sessions.size());

        for (Object session : sessions) {
            String name = getName(session);
            send(sender, "&8- &f" + (name.isBlank() ? "Unknown" : name));
        }
    }

    private String getName(Object session) {
        String[] methods = {
                "getName",
                "getNickname",
                "getNick"
        };

        for (String methodName : methods) {
            try {
                Object result = session.getClass()
                        .getMethod(methodName)
                        .invoke(session);

                if (result instanceof String text) {
                    return text;
                }
            } catch (Exception ignored) {
            }
        }

        return "";
    }

    private Object invoke(Object target, String methodName, Object... args) {
        if (target == null) {
            return null;
        }

        for (Method method : target.getClass().getMethods()) {
            if (!method.getName().equals(methodName)) {
                continue;
            }

            if (method.getParameterCount() != args.length) {
                continue;
            }

            try {
                return method.invoke(target, args);
            } catch (Exception ignored) {
            }
        }

        return null;
    }

    @Override
    public List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args
    ) {
        if (args.length == 1) {
            List<String> options = List.of(
                    "list",
                    "spawn",
                    "remove",
                    "clear",
                    "reload"
            );

            String input = args[0].toLowerCase();

            return options.stream()
                    .filter(option -> option.startsWith(input))
                    .toList();
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("remove")) {
            Object result = invoke(plugin, "getSessions");

            List<String> names = new ArrayList<>();

            if (result instanceof Collection<?> sessions) {
                for (Object session : sessions) {
                    String name = getName(session);

                    if (!name.isBlank()) {
                        names.add(name);
                    }
                }
            }

            String input = args[1].toLowerCase();

            return names.stream()
                    .filter(name -> name.toLowerCase().startsWith(input))
                    .toList();
        }

        return List.of();
    }
}
