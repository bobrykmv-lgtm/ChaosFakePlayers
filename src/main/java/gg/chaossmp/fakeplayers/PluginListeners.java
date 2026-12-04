package gg.chaossmp.fakeplayers;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.ServerListPingEvent;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;
import java.util.concurrent.ThreadLocalRandom;

public final class PluginListeners implements Listener {

    private final ChaosFakePlayersPlugin plugin;
    private final PluginConfig config;
    private final ChatBehaviorController chatController;
    private final TabPresenceService tabService;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public PluginListeners(
            ChaosFakePlayersPlugin plugin,
            PluginConfig config,
            ChatBehaviorController chatController,
            TabPresenceService tabService
    ) {
        this.plugin = plugin;
        this.config = config;
        this.chatController = chatController;
        this.tabService = tabService;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onServerListPing(ServerListPingEvent event) {
        if (!config.isEnabled() || !config.isCountInServerOnline()) return;
        int botsCount = plugin.getActiveBots().size();
        if (botsCount <= 0) return;

        try {
            Method setNumPlayers = event.getClass().getMethod("setNumPlayers", int.class);
            setNumPlayers.invoke(event, event.getNumPlayers() + botsCount);
        } catch (Throwable ignored) {
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (!config.isEnabled()) return;
        Player joined = event.getPlayer();
        if (plugin.isBotName(joined.getName())) return;

        if (config.isShowInTab()) {
            for (BotSession session : plugin.getActiveBots().values()) {
                tabService.sendToViewer(joined, session, true);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        chatController.removeMessagesForPlayer(event.getPlayer().getName());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAsyncChat(AsyncChatEvent event) {
        Player sender = event.getPlayer();
        if (plugin.isBotName(sender.getName())) return;
        String plainText = PlainTextComponentSerializer.plainText().serialize(event.message());
        chatController.handlePlayerChat(sender, plainText);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBotDamaged(EntityDamageEvent event) {
        BotSession bot = plugin.getActiveBots().get(event.getEntity().getUniqueId());
        if (bot == null) return;

        LivingEntity body = (LivingEntity) event.getEntity();
        if (event instanceof EntityDamageByEntityEvent byEntity && byEntity.getDamager() instanceof LivingEntity attacker) {
            if (!(attacker instanceof Player p && plugin.isBotName(p.getName()))) {
                bot.setCombatTargetId(attacker.getUniqueId());
            }
        }

        body.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, body.getLocation().add(0, 1.0, 0), 3, 0.2, 0.2, 0.2, 0.03);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity dead = event.getEntity();
        BotSession deadBot = plugin.getActiveBots().get(dead.getUniqueId());
        if (deadBot != null) {
            plugin.populateDeathDrops(event.getDrops(), deadBot);
            Bukkit.broadcast(Component.text(deadBot.getNickname() + " погиб", NamedTextColor.GRAY));
            plugin.despawnBot(deadBot, config.isBroadcastJoinQuit(), true);
            return;
        }

        LivingEntity killer = dead.getKiller();
        if (killer != null) {
            BotSession killerBot = plugin.getActiveBots().get(killer.getUniqueId());
            if (killerBot != null) {
                killerBot.incrementKills();
                killerBot.addEnderPearls(1);
                killerBot.addFood(2);
                chatController.sendImmediatePoolMessage(killerBot, "kill", dead.getName());
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        if (!config.isTradingEnabled()) return;
        Entity clicked = event.getRightClicked();
        BotSession bot = plugin.getActiveBots().get(clicked.getUniqueId());
        if (bot == null) return;

        Player player = event.getPlayer();
        if (!player.hasPermission("chaosfakeplayers.trade")) return;

        event.setCancelled(true);
        if (config.getTradeOffers().isEmpty()) return;

        PluginConfig.TradeOffer offer = config.getTradeOffers()
                .get(ThreadLocalRandom.current().nextInt(config.getTradeOffers().size()));

        ItemStack inHand = player.getInventory().getItemInMainHand();
        if (inHand.getType() == offer.want() && inHand.getAmount() >= offer.wantAmount()) {
            inHand.setAmount(inHand.getAmount() - offer.wantAmount());
            player.getInventory().addItem(new ItemStack(offer.give(), offer.giveAmount()));
            player.sendMessage(miniMessage.deserialize(config.getPrefix()
                    + "<green>Вы обменяли <white>" + offer.wantAmount() + "x " + offer.want().name()
                    + " <green>на <white>" + offer.giveAmount() + "x " + offer.give().name()
                    + " <green>у <yellow>" + bot.getNickname() + "<green>."));
        } else {
            player.sendMessage(miniMessage.deserialize(config.getPrefix()
                    + "<yellow>" + bot.getNickname()
                    + " <gray>предлагает обмен: <white>" + offer.wantAmount() + "x " + offer.want().name()
                    + " <gray>-> <green>" + offer.giveAmount() + "x " + offer.give().name()));
        }
    }
}
