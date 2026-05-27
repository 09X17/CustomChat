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

public class ClearChatCommand implements CommandExecutor {

    private final CustomChat plugin;

    public ClearChatCommand(CustomChat plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("customchat.clearchat")) {
            sender.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
            return true;
        }

        for (int i = 0; i < 100; i++) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.sendMessage(Component.empty());
            }
        }

        String messageText = ChatFormatter.serializeToString(plugin.getConfigManager().getMessage("chat-cleared"));
        if (sender instanceof Player player) {
            messageText = messageText.replace("{player}", player.getName());
            if (plugin.isPlaceholderAPIEnabled()) {
                messageText = PlaceholderAPI.setPlaceholders(player, messageText);
            }
        } else {
            messageText = messageText.replace("{player}", "Console");
        }

        Component clearedMsg = ChatFormatter.formatComponent(messageText);
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(clearedMsg);
        }

        return true;
    }
}
