package com.customchat.managers;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import com.customchat.CustomChat;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public class ConfigManager {

    private static final LegacyComponentSerializer LEGACY_SERIALIZER =
            LegacyComponentSerializer.legacyAmpersand();

    private final CustomChat plugin;
    private FileConfiguration config;
    private final File configFile;

    private String chatFormat;
    private String prefix;

    private boolean chatEnabled;

    private boolean antiSpamEnabled;
    private int antiSpamCooldown;

    private boolean filterEnabled;
    private String filterAction;
    private String filterReplacement;

    private boolean joinEnabled;
    private String joinFormat;

    private boolean leaveEnabled;
    private String leaveFormat;

    private boolean firstJoinEnabled;
    private String firstJoinFormat;

    private boolean announcementsEnabled;
    private int announcementsInterval;
    private String announcementsMode;
    private List<String> announcementsMessages;

    private boolean colorEnabled;
    private boolean requirePermission;

    private boolean muteChat;

    private final Map<String, Component> messages;

    public ConfigManager(CustomChat plugin) {
        this.plugin = plugin;
        this.messages = new HashMap<>();
        this.configFile = new File(plugin.getDataFolder(), "config.yml");
    }

    public void loadConfig() {

        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }

        if (!configFile.exists()) {

            plugin.saveDefaultConfig();
            plugin.reloadConfig();

            config = plugin.getConfig();

        } else {
            mergeConfig();
        }

        loadCachedValues();
    }

    private void mergeConfig() {

        try {

            YamlConfiguration userConfig =
                    YamlConfiguration.loadConfiguration(configFile);

            try (InputStream defaultStream =
                         plugin.getResource("config.yml")) {

                if (defaultStream == null) {

                    plugin.getLogger().warning(
                            "No se encontró config.yml default en el JAR"
                    );

                    config = userConfig;
                    return;
                }

                YamlConfiguration defaultConfig =
                        YamlConfiguration.loadConfiguration(
                                new InputStreamReader(
                                        defaultStream,
                                        StandardCharsets.UTF_8
                                )
                        );

                File backupFile =
                        new File(plugin.getDataFolder(), "config.yml.backup");

                Files.copy(
                        configFile.toPath(),
                        backupFile.toPath(),
                        StandardCopyOption.REPLACE_EXISTING
                );

                boolean changes =
                        mergeSections(defaultConfig, userConfig, "");

                if (changes) {

                    userConfig.save(configFile);

                    plugin.getLogger().info(
                            "Configuración actualizada con nuevas opciones. "
                                    + "Backup guardado en config.yml.backup"
                    );
                }

                config = YamlConfiguration.loadConfiguration(configFile);
            }

        } catch (IOException exception) {

            plugin.getLogger().severe(
                    "Error al mergear la configuración."
            );

            exception.printStackTrace();

            plugin.reloadConfig();
            config = plugin.getConfig();
        }
    }

    private boolean mergeSections(
            ConfigurationSection defaultSection,
            ConfigurationSection userSection,
            String path
    ) {

        boolean changes = false;

        for (String key : defaultSection.getKeys(false)) {

            String fullPath =
                    path.isEmpty()
                            ? key
                            : path + "." + key;

            if (!userSection.contains(key)) {

                Object defaultValue = defaultSection.get(key);

                userSection.set(key, defaultValue);

                changes = true;

                plugin.getLogger().info(
                        "Nueva opción añadida: " + fullPath
                );

            } else if (
                    defaultSection.isConfigurationSection(key)
                            && userSection.isConfigurationSection(key)
            ) {

                ConfigurationSection defaultChild =
                        defaultSection.getConfigurationSection(key);

                ConfigurationSection userChild =
                        userSection.getConfigurationSection(key);

                if (defaultChild != null && userChild != null) {

                    if (mergeSections(
                            defaultChild,
                            userChild,
                            fullPath
                    )) {
                        changes = true;
                    }
                }
            }
        }

        return changes;
    }

    private void loadCachedValues() {

        prefix = colorizeToString(
                config.getString(
                        "general.prefix",
                        "&8[&6CustomChat&8] "
                )
        );

        chatEnabled =
                config.getBoolean("chat.enabled", true);

        chatFormat =
                config.getString(
                        "chat.format",
                        "{prefix}&7{player}&f: &f{message}"
                );

        antiSpamEnabled =
                config.getBoolean("anti-spam.enabled", true);

        antiSpamCooldown =
                config.getInt("anti-spam.cooldown", 3);

        filterEnabled =
                config.getBoolean("filter.enabled", true);

        filterAction =
                config.getString("filter.action", "replace");

        filterReplacement =
                config.getString("filter.replacement", "***");

        joinEnabled =
                config.getBoolean("join-leave.join-enabled", true);

        joinFormat =
                config.getString(
                        "join-leave.join-format",
                        "&a+ &7{player} se ha unido al servidor"
                );

        leaveEnabled =
                config.getBoolean("join-leave.leave-enabled", true);

        leaveFormat =
                config.getString(
                        "join-leave.leave-format",
                        "&c- &7{player} ha abandonado el servidor"
                );

        firstJoinEnabled =
                config.getBoolean(
                        "join-leave.first-join-enabled",
                        true
                );

        firstJoinFormat =
                config.getString(
                        "join-leave.first-join-format",
                        "&6★ &e{player} "
                                + "&7ha entrado por primera vez &6★"
                );

        announcementsEnabled =
                config.getBoolean("announcements.enabled", false);

        announcementsInterval =
                config.getInt("announcements.interval", 5);

        announcementsMode =
                config.getString("announcements.mode", "sequential");

        announcementsMessages =
                config.getStringList("announcements.messages");

        colorEnabled =
                config.getBoolean("formatting.color-enabled", true);

        requirePermission =
                config.getBoolean(
                        "formatting.require-permission",
                        true
                );

        muteChat =
                config.getBoolean("chat.muted", false);

        loadMessages();
    }

    private void loadMessages() {

        messages.put(
                "reload",
                colorize(
                        config.getString(
                                "messages.reload",
                                "&aConfiguración recargada correctamente."
                        )
                )
        );

        messages.put(
                "no-permission",
                colorize(
                        config.getString(
                                "messages.no-permission",
                                "&cNo tienes permiso para hacer esto."
                        )
                )
        );

        messages.put(
                "player-only",
                colorize(
                        config.getString(
                                "messages.player-only",
                                "&cEste comando solo puede "
                                        + "ser ejecutado por jugadores."
                        )
                )
        );

        messages.put(
                "player-not-found",
                colorize(
                        config.getString(
                                "messages.player-not-found",
                                "&cJugador no encontrado."
                        )
                )
        );

        messages.put(
                "chat-cleared",
                colorize(
                        config.getString(
                                "messages.chat-cleared",
                                "&aChat limpiado por &7{player}&a."
                        )
                )
        );

        messages.put(
                "chat-muted",
                colorize(
                        config.getString(
                                "messages.chat-muted",
                                "&cEl chat ha sido silenciado "
                                        + "por &7{player}&c."
                        )
                )
        );

        messages.put(
                "chat-unmuted",
                colorize(
                        config.getString(
                                "messages.chat-unmuted",
                                "&aEl chat ha sido desilenciado "
                                        + "por &7{player}&a."
                        )
                )
        );

        messages.put(
                "already-muted",
                colorize(
                        config.getString(
                                "messages.already-muted",
                                "&cEl chat ya está silenciado."
                        )
                )
        );

        messages.put(
                "not-muted",
                colorize(
                        config.getString(
                                "messages.not-muted",
                                "&cEl chat no está silenciado."
                        )
                )
        );

        messages.put(
                "cooldown-message",
                colorize(
                        config.getString(
                                "messages.cooldown-message",
                                "&cEspera {time} segundos antes "
                                        + "de enviar otro mensaje."
                        )
                )
        );

        messages.put(
                "duplicate-message",
                colorize(
                        config.getString(
                                "messages.duplicate-message",
                                "&cNo envíes mensajes repetidos."
                        )
                )
        );
    }

    public Component colorize(String text) {

        if (text == null || text.isEmpty()) {
            return Component.empty();
        }

        return LEGACY_SERIALIZER.deserialize(text);
    }

    public String colorizeToString(String text) {

        if (text == null || text.isEmpty()) {
            return "";
        }

        return text.replace("&", "§");
    }

    public String getChatFormat() {
        return chatFormat;
    }

    public String getPrefix() {
        return prefix;
    }

    public boolean isChatEnabled() {
        return chatEnabled;
    }

    public boolean isAntiSpamEnabled() {
        return antiSpamEnabled;
    }

    public int getAntiSpamCooldown() {
        return antiSpamCooldown;
    }

    public boolean isFilterEnabled() {
        return filterEnabled;
    }

    public String getFilterAction() {
        return filterAction;
    }

    public String getFilterReplacement() {
        return filterReplacement;
    }

    public boolean isJoinEnabled() {
        return joinEnabled;
    }

    public String getJoinFormat() {
        return joinFormat;
    }

    public boolean isLeaveEnabled() {
        return leaveEnabled;
    }

    public String getLeaveFormat() {
        return leaveFormat;
    }

    public boolean isFirstJoinEnabled() {
        return firstJoinEnabled;
    }

    public String getFirstJoinFormat() {
        return firstJoinFormat;
    }

    public boolean isAnnouncementsEnabled() {
        return announcementsEnabled;
    }

    public int getAnnouncementsInterval() {
        return announcementsInterval;
    }

    public String getAnnouncementsMode() {
        return announcementsMode;
    }

    public List<String> getAnnouncementsMessages() {
        return announcementsMessages;
    }

    public boolean isColorEnabled() {
        return colorEnabled;
    }

    public boolean isRequirePermission() {
        return requirePermission;
    }

    public boolean isMuteChat() {
        return muteChat;
    }

    public void setMuteChat(boolean muteChat) {
        this.muteChat = muteChat;
    }

    public Component getMessage(String key) {
        return messages.getOrDefault(key, Component.empty());
    }

    public FileConfiguration getConfig() {
        return config;
    }

    public List<String> getBlockedWords() {
        return config.getStringList("filter.blocked-words");
    }

    public Component getPrivateMessageSenderFormat() {

        return colorize(
                config.getString(
                        "chat.private-message.sender-format",
                        "&8[&7Tú &f→ &7{target}&8] &f{message}"
                )
        );
    }

    public Component getPrivateMessageReceiverFormat() {

        return colorize(
                config.getString(
                        "chat.private-message.receiver-format",
                        "&8[&7{sender} &f→ &7Tú&8] &f{message}"
                )
        );
    }

    public Component getPrivateMessageSpyFormat() {

        return colorize(
                config.getString(
                        "chat.private-message.spy-format",
                        "&8[&cSPY &7{sender} "
                                + "&f→ &7{target}&8] &f{message}"
                )
        );
    }
}