package com.customchat.managers;

import com.customchat.CustomChat;
import org.bukkit.entity.Player;

import java.util.*;

public class RankManager {

    private final CustomChat plugin;
    private final List<Rank> ranks;

    public RankManager(CustomChat plugin) {
        this.plugin = plugin;
        this.ranks = new ArrayList<>();
        loadRanks();
    }

    public void loadRanks() {
        ranks.clear();
        
        var config = plugin.getConfigManager().getConfig();
        if (!config.getBoolean("ranks.enabled", true)) {
            return;
        }
        
        var ranksSection = config.getConfigurationSection("ranks.groups");
        if (ranksSection == null) return;
        
        for (String key : ranksSection.getKeys(false)) {
            String path = "ranks.groups." + key;
            String permission = config.getString(path + ".permission", "");
            String prefix = plugin.getConfigManager().colorizeToString(config.getString(path + ".prefix", ""));
            String nameColor = plugin.getConfigManager().colorizeToString(config.getString(path + ".name-color", "&7"));
            String messageColor = plugin.getConfigManager().colorizeToString(config.getString(path + ".message-color", "&f"));
            int priority = config.getInt(path + ".priority", 0);
            
            ranks.add(new Rank(key, permission, prefix, nameColor, messageColor, priority));
        }
        
        // Ordenar por prioridad (mayor primero)
        ranks.sort((a, b) -> Integer.compare(b.getPriority(), a.getPriority()));
    }

    public Rank getPlayerRank(Player player) {
        for (Rank rank : ranks) {
            if (rank.getPermission().isEmpty() || player.hasPermission(rank.getPermission())) {
                return rank;
            }
        }
        // Retornar rango por defecto
        return new Rank("default", "", "&7", "&7", "&f", 0);
    }

    public String getPlayerPrefix(Player player) {
        return getPlayerRank(player).getPrefix();
    }

    public String getPlayerNameColor(Player player) {
        return getPlayerRank(player).getNameColor();
    }

    public String getPlayerMessageColor(Player player) {
        return getPlayerRank(player).getMessageColor();
    }

    public static class Rank {
        private final String name;
        private final String permission;
        private final String prefix;
        private final String nameColor;
        private final String messageColor;
        private final int priority;

        public Rank(String name, String permission, String prefix, String nameColor, String messageColor, int priority) {
            this.name = name;
            this.permission = permission;
            this.prefix = prefix;
            this.nameColor = nameColor;
            this.messageColor = messageColor;
            this.priority = priority;
        }

        public String getName() { return name; }
        public String getPermission() { return permission; }
        public String getPrefix() { return prefix; }
        public String getNameColor() { return nameColor; }
        public String getMessageColor() { return messageColor; }
        public int getPriority() { return priority; }
    }
}
