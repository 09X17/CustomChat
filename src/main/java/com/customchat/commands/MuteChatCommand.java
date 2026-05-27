package com.customchat.commands;

import com.customchat.CustomChat;
import com.customchat.utils.ChatFormatter;
import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class MuteChatCommand implements CommandExecutor {

    private final CustomChat plugin;

    public MuteChatCommand(CustomChat plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("customchat.mutechat")) {
            sender.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
            return true;
        }

        boolean currentlyMuted = plugin.getConfigManager().isMuteChat();

        if (currentlyMuted) {
            plugin.getConfigManager().setMuteChat(false);
            String messageText = ChatFormatter.serializeToString(plugin.getConfigManager().getMessage("chat-unmuted"));

            if (sender instanceof Player player) {
                messageText = messageText.replace("{player}", player.getName());
                if (plugin.isPlaceholderAPIEnabled()) {
                    messageText = PlaceholderAPI.setPlaceholders(player, messageText);
                }
            } else {
                messageText = messageText.replace("{player}", "Console");
            }

            Component unmuteMsg = ChatFormatter.formatComponent(messageText);
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.sendMessage(unmuteMsg);
            }
        } else {
            plugin.getConfigManager().setMuteChat(true);
            String messageText = ChatFormatter.serializeToString(plugin.getConfigManager().getMessage("chat-muted"));

            if (sender instanceof Player player) {
                messageText = messageText.replace("{player}", player.getName());
                if (plugin.isPlaceholderAPIEnabled()) {
                    messageText = PlaceholderAPI.setPlaceholders(player, messageText);
                }
            } else {
                messageText = messageText.replace("{player}", "Console");
            }

            Component muteMsg = ChatFormatter.formatComponent(messageText);
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.sendMessage(muteMsg);
            }
        }

        return true;
    }
}
