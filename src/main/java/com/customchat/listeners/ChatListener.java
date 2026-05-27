package com.customchat.listeners;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import com.customchat.CustomChat;
import com.customchat.utils.ChatFormatter;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

public class ChatListener implements Listener {

    private final CustomChat plugin;

    public ChatListener(CustomChat plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onAsyncChat(AsyncChatEvent event) {
        if (event.isCancelled()) return;
        
        Player player = event.getPlayer();
        String message = PlainTextComponentSerializer.plainText().serialize(event.message());
        
        if (plugin.getConfigManager().isMuteChat()) {
            if (!player.hasPermission("customchat.bypass")) {
                event.setCancelled(true);
                player.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
                return;
            }
        }
        
        if (plugin.getChatManager().checkSpam(player, message)) {
            event.setCancelled(true);
            return;
        }
        
        String filteredMessage = plugin.getChatManager().filterMessage(message);
        if (filteredMessage == null) {
            event.setCancelled(true);
            player.sendMessage(ChatFormatter.formatComponent(
                plugin.getConfigManager().getConfig().getString("filter.message", "&cTu mensaje contiene palabras prohibidas.")));
            return;
        }
        
        Component formattedMessage = createFormattedMessage(player, filteredMessage);
        event.renderer((source, sourceDisplayName, messageComponent, viewer) -> {
            return formattedMessage;
        });
    }

    private Component createFormattedMessage(Player player, String message) {
        String format = plugin.getConfigManager().getChatFormat();
        
        format = format.replace("{player}", player.getName());
        format = format.replace("{displayname}", PlainTextComponentSerializer.plainText().serialize(player.displayName()));
        format = format.replace("{world}", player.getWorld().getName());
        format = format.replace("{health}", String.valueOf((int) player.getHealth()));
        var maxHealthAttribute = player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH);
        format = format.replace("{max_health}", String.valueOf((int) (maxHealthAttribute != null ? maxHealthAttribute.getValue() : 20)));
        format = format.replace("{level}", String.valueOf(player.getLevel()));
        format = format.replace("{ping}", String.valueOf(player.getPing()));
        
        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm");
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");
        format = format.replace("{time}", timeFormat.format(new Date()));
        format = format.replace("{date}", dateFormat.format(new Date()));
        
        var rank = plugin.getRankManager().getPlayerRank(player);
        format = format.replace("{prefix}", rank.getPrefix());
        format = format.replace("{suffix}", plugin.getChatManager().getSuffix(player));
        format = format.replace("{group}", rank.getName());
        
        if (plugin.isPlaceholderAPIEnabled()) {
            format = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, format);
        }
        
        format = format.replace("{message}", message);
        
        Component component = ChatFormatter.formatComponent(format);
        
        ConfigurationSection hoverConfig = plugin.getConfigManager().getConfig()
            .getConfigurationSection("chat.player-hover");
        
        if (hoverConfig != null && hoverConfig.getBoolean("enabled", true)) {
            component = addPlayerHover(component, player, hoverConfig);
        }
        
        if (message.contains("[ITEM]")) {
            component = ChatFormatter.replaceItemPlaceholder(component, player);
        }
        
        return component;
    }

    private Component addPlayerHover(Component component, Player player, ConfigurationSection hoverConfig) {
        List<String> lines = hoverConfig.getStringList("lines");
        
        if (lines.isEmpty()) {
            return component;
        }

        Component hoverText = buildHoverFromLines(lines, player);
        String playerName = player.getName();
        
        return component.replaceText(
            net.kyori.adventure.text.TextReplacementConfig.builder()
                .matchLiteral(playerName)
                .replacement(
                    Component.text(playerName)
                        .hoverEvent(HoverEvent.showText(hoverText))
                )
                .build()
        );
    }

    private Component buildHoverFromLines(List<String> lines, Player player) {
        Component hover = Component.empty();
        
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            line = replaceHoverPlaceholders(line, player);
            
            if (line.isEmpty()) {
                hover = hover.append(Component.newline());
            } else {
                hover = hover.append(ChatFormatter.formatComponent(line));
                if (i < lines.size() - 1) {
                    hover = hover.append(Component.newline());
                }
            }
        }
        
        return hover;
    }

    private String replaceHoverPlaceholders(String line, Player player) {
        line = line.replace("{player}", player.getName());
        line = line.replace("{displayname}", PlainTextComponentSerializer.plainText().serialize(player.displayName()));
        line = line.replace("{world}", player.getWorld().getName());
        line = line.replace("{health}", String.valueOf((int) player.getHealth()));
        var maxHealthAttribute = player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH);
        line = line.replace("{max_health}", String.valueOf((int) (maxHealthAttribute != null ? maxHealthAttribute.getValue() : 20)));
        line = line.replace("{level}", String.valueOf(player.getLevel()));
        line = line.replace("{ping}", String.valueOf(player.getPing()));
        line = line.replace("{online}", String.valueOf(plugin.getServer().getOnlinePlayers().size()));
        line = line.replace("{max}", String.valueOf(plugin.getServer().getMaxPlayers()));
        line = line.replace("{group}", plugin.getRankManager().getPlayerRank(player).getName());
        
        if (plugin.isPlaceholderAPIEnabled()) {
            line = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, line);
        }
        
        return line;
    }
}
