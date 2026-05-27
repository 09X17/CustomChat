package com.customchat.managers;

import com.customchat.CustomChat;
import com.customchat.utils.ChatFormatter;
import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Pattern;

public class ChatManager {

    private final CustomChat plugin;
    private final Map<UUID, Long> lastMessageTime;
    private final Map<UUID, String> lastMessage;
    private final Map<UUID, Integer> duplicateCount;
    private final Map<UUID, UUID> lastPrivateMessage;

    public ChatManager(CustomChat plugin) {
        this.plugin = plugin;
        this.lastMessageTime = new HashMap<>();
        this.lastMessage = new HashMap<>();
        this.duplicateCount = new HashMap<>();
        this.lastPrivateMessage = new HashMap<>();
    }

    public String formatChatMessage(Player player, String message) {
        String format = plugin.getConfigManager().getChatFormat();

        format = format.replace("{player}", player.getName());
        format = format.replace("{displayname}", ChatFormatter.serializeToString(player.displayName()));
        format = format.replace("{world}", player.getWorld().getName());
        format = format.replace("{health}", String.valueOf((int) player.getHealth()));
        format = format.replace("{level}", String.valueOf(player.getLevel()));
        format = format.replace("{ping}", String.valueOf(player.getPing()));

        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm");
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");
        format = format.replace("{time}", timeFormat.format(new Date()));
        format = format.replace("{date}", dateFormat.format(new Date()));

        RankManager.Rank rank = plugin.getRankManager().getPlayerRank(player);
        format = format.replace("{prefix}", rank.getPrefix());
        format = format.replace("{suffix}", getSuffix(player));
        format = format.replace("{group}", rank.getName());

        if (plugin.isPlaceholderAPIEnabled()) {
            format = PlaceholderAPI.setPlaceholders(player, format);
        }

        if (plugin.getConfigManager().isColorEnabled()) {
            if (!plugin.getConfigManager().isRequirePermission() ||
                player.hasPermission("customchat.color")) {

            } else {
                message = stripSpecialFormatting(message);
            }
        }

        format = format.replace("{message}", message);

        return ChatFormatter.format(format);
    }

    public boolean checkSpam(Player player, String message) {
        if (!plugin.getConfigManager().isAntiSpamEnabled()) return false;

        UUID uuid = player.getUniqueId();
        long currentTime = System.currentTimeMillis();

        if (lastMessageTime.containsKey(uuid)) {
            long lastTime = lastMessageTime.get(uuid);
            long cooldown = plugin.getConfigManager().getAntiSpamCooldown() * 1000L;

            if (currentTime - lastTime < cooldown) {
                long remaining = (cooldown - (currentTime - lastTime)) / 1000;
                String msg = ChatFormatter.serializeToString(plugin.getConfigManager().getMessage("cooldown-message"));
                msg = msg.replace("{time}", String.valueOf(remaining + 1));
                player.sendMessage(ChatFormatter.formatComponent(msg));
                return true;
            }
        }

        if (lastMessage.containsKey(uuid)) {
            if (lastMessage.get(uuid).equalsIgnoreCase(message)) {
                int count = duplicateCount.getOrDefault(uuid, 0) + 1;
                if (count >= 3) {
                    player.sendMessage(ChatFormatter.formatComponent(
                        ChatFormatter.serializeToString(plugin.getConfigManager().getMessage("duplicate-message"))));
                    duplicateCount.put(uuid, 0);
                    return true;
                }
                duplicateCount.put(uuid, count);
            } else {
                duplicateCount.put(uuid, 0);
            }
        }

        lastMessageTime.put(uuid, currentTime);
        lastMessage.put(uuid, message);
        return false;
    }

    public String filterMessage(String message) {
        if (!plugin.getConfigManager().isFilterEnabled()) return message;

        List<String> blockedWords = plugin.getConfigManager().getBlockedWords();
        String action = plugin.getConfigManager().getFilterAction();

        for (String word : blockedWords) {
            if (message.toLowerCase().contains(word.toLowerCase())) {
                switch (action) {
                    case "block" -> {
                        return null;
                    }
                    case "replace" -> {
                        String replacement = plugin.getConfigManager().getFilterReplacement();
                        message = message.replaceAll("(?i)" + Pattern.quote(word), replacement);
                    }
                    case "notify" -> {
                        notifyAdmins(message, word);
                    }
                }
            }
        }

        return message;
    }

    private void notifyAdmins(String message, String word) {
        String notifyMsg = "&c[Filtro] &7Un jugador intentó usar la palabra prohibida &c" + word + "&7 en: &f" + message;
        Component formatted = ChatFormatter.formatComponent(notifyMsg);
        for (Player admin : Bukkit.getOnlinePlayers()) {
            if (admin.hasPermission("customchat.admin")) {
                admin.sendMessage(formatted);
            }
        }
    }

    public String getSuffix(Player player) {
        if (plugin.isPlaceholderAPIEnabled()) {
            return PlaceholderAPI.setPlaceholders(player, "%vault_suffix%");
        }
        return "";
    }

    public void setLastPrivateMessage(UUID from, UUID to) {
        lastPrivateMessage.put(from, to);
        lastPrivateMessage.put(to, from);
    }

    public UUID getLastPrivateMessage(UUID uuid) {
        return lastPrivateMessage.get(uuid);
    }

    public Component formatPrivateMessage(Component format, Player sender, Player target, String message) {
        String formatText = ChatFormatter.serializeToString(format);
        formatText = formatText.replace("{sender}", sender.getName());
        formatText = formatText.replace("{target}", target.getName());
        formatText = formatText.replace("{message}", message);

        if (plugin.isPlaceholderAPIEnabled()) {
            formatText = PlaceholderAPI.setPlaceholders(sender, formatText);
        }

        return ChatFormatter.formatComponent(formatText);
    }

    private String stripSpecialFormatting(String text) {
        text = text.replaceAll("<gradient:#[A-Fa-f0-9]{6}:(#[A-Fa-f0-9]{6})(?::(#[A-Fa-f0-9]{6}))?>", "");
        text = text.replaceAll("</gradient>", "");

        text = text.replaceAll("#[A-Fa-f0-9]{6}", "");
        text = text.replaceAll("&#([A-Fa-f0-9]{6})", "");

        text = text.replaceAll("</?(bold|italic|underlined|strikethrough|obfuscated|color:#[A-Fa-f0-9]{6})>", "");

        return text;
    }

    public void clearSpamData(UUID uuid) {
        lastMessageTime.remove(uuid);
        lastMessage.remove(uuid);
        duplicateCount.remove(uuid);
    }
}
