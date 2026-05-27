package com.customchat.placeholders;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.customchat.CustomChat;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public class PlaceholderAPIHook extends PlaceholderExpansion {

    private final CustomChat plugin;
    private static final LegacyComponentSerializer LEGACY_SECTION =
        LegacyComponentSerializer.legacySection();

    public PlaceholderAPIHook(CustomChat plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "customchat";
    }

    @Override
    public @NotNull String getAuthor() {
        return "CustomChat";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onPlaceholderRequest(Player player, @NotNull String params) {

        if (player == null) {
            return "";
        }

        return switch (params.toLowerCase()) {

            case "prefix" ->
                plugin.getRankManager().getPlayerPrefix(player);

            case "suffix" ->
                plugin.getChatManager().getSuffix(player);

            case "name_color" ->
                plugin.getRankManager().getPlayerNameColor(player);

            case "message_color" ->
                plugin.getRankManager().getPlayerMessageColor(player);

            case "rank" ->
                plugin.getRankManager()
                        .getPlayerRank(player)
                        .getName();

            case "ping" ->
                String.valueOf(player.getPing());

            case "health" ->
                String.valueOf((int) player.getHealth());

            case "level" ->
                String.valueOf(player.getLevel());

            case "world" ->
                player.getWorld().getName();

            case "displayname" ->
                LEGACY_SECTION.serialize(player.displayName());

            case "is_muted" ->
                String.valueOf(plugin.getConfigManager().isMuteChat());

            default -> null;
        };
    }
}
