package com.customchat.commands;

import com.customchat.CustomChat;
import com.customchat.utils.ChatFormatter;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

public class ReplyCommand implements CommandExecutor {

    private final CustomChat plugin;

    public ReplyCommand(CustomChat plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getConfigManager().getMessage("player-only"));
            return true;
        }

        Player player = (Player) sender;

        if (!player.hasPermission("customchat.msg")) {
            player.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
            return true;
        }

        if (args.length < 1) {
            player.sendMessage(ChatFormatter.formatComponent(
                "&cUso: /reply <mensaje>"));
            return true;
        }

        UUID lastTargetUUID = plugin.getChatManager().getLastPrivateMessage(player.getUniqueId());
        if (lastTargetUUID == null) {
            player.sendMessage(ChatFormatter.formatComponent(
                "&cNo tienes ningún mensaje privado reciente."));
            return true;
        }

        Player target = Bukkit.getPlayer(lastTargetUUID);
        if (target == null || !target.isOnline()) {
            player.sendMessage(plugin.getConfigManager().getMessage("player-not-found"));
            return true;
        }

        StringBuilder messageBuilder = new StringBuilder();
        for (int i = 0; i < args.length; i++) {
            messageBuilder.append(args[i]);
            if (i < args.length - 1) {
                messageBuilder.append(" ");
            }
        }
        String message = messageBuilder.toString();

        Component senderMsg = plugin.getChatManager().formatPrivateMessage(
            plugin.getConfigManager().getPrivateMessageSenderFormat(),
            player, target, message
        );

        Component receiverMsg = plugin.getChatManager().formatPrivateMessage(
            plugin.getConfigManager().getPrivateMessageReceiverFormat(),
            player, target, message
        );

        player.sendMessage(senderMsg);
        target.sendMessage(receiverMsg);

        Component spyMsg = plugin.getChatManager().formatPrivateMessage(
            plugin.getConfigManager().getPrivateMessageSpyFormat(),
            player, target, message
        );

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.hasPermission("customchat.spy") &&
                !online.equals(player) && !online.equals(target)) {
                online.sendMessage(spyMsg);
            }
        }

        return true;
    }
}
