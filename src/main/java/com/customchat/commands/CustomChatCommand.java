package com.customchat.commands;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import com.customchat.CustomChat;
import com.customchat.utils.ChatFormatter;

public class CustomChatCommand implements CommandExecutor, TabCompleter {

    private final CustomChat plugin;

    public CustomChatCommand(CustomChat plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> {
                if (!sender.hasPermission("customchat.reload")) {
                    sender.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
                    return true;
                }
                plugin.reload();
                sender.sendMessage(plugin.getConfigManager().getMessage("reload"));
            }
            case "help" -> sendHelp(sender);
            case "info" -> {
                sender.sendMessage(ChatFormatter.format(
                    "&8&m----------------------------------------"));
                sender.sendMessage(ChatFormatter.format(
                    "&6CustomChat &fv1.0.0"));
                sender.sendMessage(ChatFormatter.format(
                    "&7Plugin de chat altamente configurable"));
                sender.sendMessage(ChatFormatter.format(
                    "&7Soporte: Hex, Gradientes, Tags HTML"));
                sender.sendMessage(ChatFormatter.format(
                    "&7PlaceholderAPI: " + (plugin.isPlaceholderAPIEnabled() ? "&aConectado" : "&cDesconectado")));
                sender.sendMessage(ChatFormatter.format(
                    "&8&m----------------------------------------"));
            }
            default -> sendHelp(sender);
        }

        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatFormatter.format(
            "&8&m----------------------------------------"));
        sender.sendMessage(ChatFormatter.format(
            "&6CustomChat &7- &fComandos"));
        sender.sendMessage(ChatFormatter.format(
            "&8&m----------------------------------------"));
        sender.sendMessage(ChatFormatter.format(
            "&6/customchat help &7- &fMuestra esta ayuda"));
        sender.sendMessage(ChatFormatter.format(
            "&6/customchat reload &7- &fRecarga la configuración"));
        sender.sendMessage(ChatFormatter.format(
            "&6/customchat info &7- &fInformación del plugin"));
        sender.sendMessage(ChatFormatter.format(
            "&6/clearchat &7- &fLimpia el chat"));
        sender.sendMessage(ChatFormatter.format(
            "&6/msg <jugador> <mensaje> &7- &fMensaje privado"));
        sender.sendMessage(ChatFormatter.format(
            "&6/reply <mensaje> &7- &fResponde un mensaje privado"));
        sender.sendMessage(ChatFormatter.format(
            "&6/mutechat &7- &fSilencia el chat"));
        sender.sendMessage(ChatFormatter.format(
            "&8&m----------------------------------------"));
        sender.sendMessage(ChatFormatter.format(
            "&7Formatos soportados:"));
        sender.sendMessage(ChatFormatter.format(
            "  &7Legacy: &c&lRojo bold"));
        sender.sendMessage(ChatFormatter.format(
            "  &7Hex: #ff5555Este color"));
        sender.sendMessage(ChatFormatter.format(
            "  &7Gradiente: <gradient:#ff5555:#55ff55>Texto con gradiente</gradient>"));
        sender.sendMessage(ChatFormatter.format(
            "  &7Tags: <bold>Bold</bold> <italic>Italic</italic>"));
        sender.sendMessage(ChatFormatter.format(
            "&8&m----------------------------------------"));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            List<String> options = Arrays.asList("reload", "help", "info");
            for (String option : options) {
                if (option.startsWith(args[0].toLowerCase())) {
                    completions.add(option);
                }
            }
        }
        
        return completions;
    }
}
