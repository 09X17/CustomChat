package com.customchat.commands;

import com.customchat.CustomChat;
import com.customchat.utils.ChatFormatter;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class MsgCommand implements CommandExecutor, TabCompleter {

    private final CustomChat plugin;

    public MsgCommand(CustomChat plugin) {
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

        if (args.length < 2) {
            player.sendMessage(ChatFormatter.formatComponent(
                "&cUso: /msg <jugador> <mensaje>"));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            player.sendMessage(plugin.getConfigManager().getMessage("player-not-found"));
            return true;
        }

        if (target.equals(player)) {
            player.sendMessage(ChatFormatter.formatComponent(
                "&cNo puedes enviarte un mensaje a ti mismo."));
            return true;
        }

        StringBuilder messageBuilder = new StringBuilder();
        for (int i = 1; i < args.length; i++) {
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

        plugin.getChatManager().setLastPrivateMessage(player.getUniqueId(), target.getUniqueId());

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            String partial = args[0].toLowerCase();
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getName().toLowerCase().startsWith(partial)) {
                    completions.add(player.getName());
                }
            }
        }

        return completions;
    }
}
