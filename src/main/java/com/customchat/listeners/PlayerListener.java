package com.customchat.listeners;

import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.customchat.CustomChat;
import com.customchat.utils.ChatFormatter;

import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentBuilder;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

public class PlayerListener implements Listener {

    private final CustomChat plugin;

    public PlayerListener(CustomChat plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        plugin.getChatManager().clearSpamData(player.getUniqueId());

        if (!plugin.getConfigManager().isJoinEnabled()) {
            event.joinMessage(Component.empty());
            return;
        }

        String format;

        if (!player.hasPlayedBefore() && plugin.getConfigManager().isFirstJoinEnabled()) {
            format = plugin.getConfigManager().getFirstJoinFormat();
        } else {
            format = plugin.getConfigManager().getJoinFormat();
        }

        format = replaceJoinLeavePlaceholders(format, player);

        Component joinMessage = ChatFormatter.formatComponent(format);

        if (plugin.getConfigManager().getConfig().getBoolean("join-leave.join-hover.enabled", false)) {
            joinMessage = addHover(joinMessage, player, "join-leave.join-hover");
        }

        if (isVisibilityEnabled()) {
            event.joinMessage(null);
            sendToAllowedGroups(joinMessage, player, MessageType.JOIN);
        } else {
            event.joinMessage(joinMessage);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        if (!plugin.getConfigManager().isLeaveEnabled()) {
            event.quitMessage(Component.empty());
            return;
        }

        String format = plugin.getConfigManager().getLeaveFormat();

        format = replaceJoinLeavePlaceholders(format, player);

        Component leaveMessage = ChatFormatter.formatComponent(format);

        if (plugin.getConfigManager().getConfig().getBoolean("join-leave.leave-hover.enabled", false)) {
            leaveMessage = addHover(leaveMessage, player, "join-leave.leave-hover");
        }

        if (isVisibilityEnabled()) {
            event.quitMessage(null);
            sendToAllowedGroups(leaveMessage, player, MessageType.LEAVE);
        } else {
            event.quitMessage(leaveMessage);
        }
    }

    private String replaceJoinLeavePlaceholders(String format, Player player) {
        String displayName = PlainTextComponentSerializer.plainText()
            .serialize(player.displayName());

        format = format.replace("{player}", player.getName());
        format = format.replace("{displayname}", displayName);
        format = format.replace("{online}", String.valueOf(plugin.getServer().getOnlinePlayers().size()));
        format = format.replace("{max}", String.valueOf(plugin.getServer().getMaxPlayers()));
        format = format.replace("{world}", player.getWorld().getName());
        format = format.replace("{ping}", String.valueOf(player.getPing()));
        format = format.replace("{group}", plugin.getRankManager().getPlayerRank(player).getName());

        if (plugin.isPlaceholderAPIEnabled()) {
            format = PlaceholderAPI.setPlaceholders(player, format);
        }

        return format;
    }

    private Component addHover(Component message, Player player, String path) {
        ConfigurationSection hoverConfig = plugin.getConfigManager()
            .getConfig()
            .getConfigurationSection(path);

        if (hoverConfig == null) {
            return message;
        }

        List<String> lines = hoverConfig.getStringList("lines");

        if (lines.isEmpty()) {
            return message;
        }

        Component hoverText = buildHoverFromLines(lines, player);

        return message.hoverEvent(HoverEvent.showText(hoverText));
    }

    private Component buildHoverFromLines(List<String> lines, Player player) {
        ComponentBuilder<?, ?> builder = Component.text();

        for (int i = 0; i < lines.size(); i++) {
            String line = replaceJoinLeavePlaceholders(lines.get(i), player);

            if (!line.isEmpty()) {
                builder.append(ChatFormatter.formatComponent(line));
            }

            if (i < lines.size() - 1) {
                builder.append(Component.newline());
            }
        }

        return builder.build();
    }

    private boolean isVisibilityEnabled() {
        return plugin.getConfigManager()
            .getConfig()
            .getBoolean("join-leave.visibility.enabled", false);
    }

    private void sendToAllowedGroups(Component message, Player targetPlayer, MessageType type) {
        ConfigurationSection visibility = plugin.getConfigManager()
            .getConfig()
            .getConfigurationSection("join-leave.visibility");

        if (visibility == null) {
            Bukkit.broadcast(message);
            return;
        }

        VisibilityMode mode = VisibilityMode.fromString(
            visibility.getString("mode", "whitelist")
        );

        List<String> groups = visibility.getStringList(type.getConfigKey() + "-groups");

        boolean staffAlwaysSee = visibility.getBoolean("staff-always-see", true);

        String staffPermission = visibility.getString(
            "staff-permission",
            "customchat.staff"
        );

        for (Player online : Bukkit.getOnlinePlayers()) {

            if (type == MessageType.JOIN && online.equals(targetPlayer)) {
                continue;
            }

            boolean canSee;

            if (staffAlwaysSee && online.hasPermission(staffPermission)) {
                canSee = true;
            } else {

                String playerGroup = plugin.getRankManager()
                    .getPlayerRank(online)
                    .getName()
                    .toLowerCase();

                canSee = (mode != null) ? switch (mode) {
                    case WHITELIST -> groups.contains(playerGroup);
                    case BLACKLIST -> !groups.contains(playerGroup);
                    default -> true;
                } : true;
            }

            if (canSee) {
                online.sendMessage(message);
            }
        }
    }

    private enum MessageType {
        JOIN("join"),
        LEAVE("leave");

        private final String configKey;

        MessageType(String configKey) {
            this.configKey = configKey;
        }

        public String getConfigKey() {
            return configKey;
        }
    }

    private enum VisibilityMode {
        WHITELIST,
        BLACKLIST;

        public static VisibilityMode fromString(String value) {
            try {
                return VisibilityMode.valueOf(value.toUpperCase());
            } catch (Exception ignored) {
                return WHITELIST;
            }
        }
    }
}