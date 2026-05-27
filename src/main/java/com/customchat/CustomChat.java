package com.customchat;

import com.customchat.commands.*;
import com.customchat.listeners.ChatListener;
import com.customchat.listeners.NexoListener;
import com.customchat.listeners.PlayerListener;
import com.customchat.managers.ConfigManager;
import com.customchat.managers.ChatManager;
import com.customchat.managers.NexoManager;
import com.customchat.managers.RankManager;
import com.customchat.placeholders.PlaceholderAPIHook;
import com.customchat.utils.ChatFormatter;
import org.bukkit.plugin.java.JavaPlugin;

public final class CustomChat extends JavaPlugin {

    private static CustomChat instance;
    private ConfigManager configManager;
    private ChatManager chatManager;
    private RankManager rankManager;
    private NexoManager nexoManager;
    private boolean placeholderAPIEnabled = false;

    @Override
    public void onEnable() {
        instance = this;
        
        // Inicializar ConfigManager primero
        configManager = new ConfigManager(this);
        configManager.loadConfig();
        
        // Inicializar otros managers
        rankManager = new RankManager(this);
        chatManager = new ChatManager(this);
        nexoManager = new NexoManager(this);
        
        // Establecer el NexoManager en ChatFormatter
        ChatFormatter.setNexoManager(nexoManager);
        
        // Establecer configuración de hover de items en ChatFormatter
        ChatFormatter.setItemHoverConfig(configManager.getConfig().getConfigurationSection("chat.item-hover"));
        
        // Registrar eventos
        registerListeners();
        
        // Registrar comandos
        registerCommands();
        
        // Hook a PlaceholderAPI
        hookPlaceholderAPI();
        
        getLogger().info("CustomChat ha sido habilitado correctamente.");
        if (nexoManager.isNexoEnabled()) {
            getLogger().info("Integración con Nexo activa. Esperando carga de items...");
        }
    }

    @Override
    public void onDisable() {
        getLogger().info("CustomChat ha sido deshabilitado.");
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        
        // Registrar listener de Nexo si está instalado
        if (nexoManager.isNexoEnabled()) {
            getServer().getPluginManager().registerEvents(new NexoListener(this), this);
        }
    }

    private void registerCommands() {
        getCommand("customchat").setExecutor(new CustomChatCommand(this));
        getCommand("customchat").setTabCompleter(new CustomChatCommand(this));
        getCommand("clearchat").setExecutor(new ClearChatCommand(this));
        getCommand("msg").setExecutor(new MsgCommand(this));
        getCommand("msg").setTabCompleter(new MsgCommand(this));
        getCommand("reply").setExecutor(new ReplyCommand(this));
        getCommand("mutechat").setExecutor(new MuteChatCommand(this));
    }

    private void hookPlaceholderAPI() {
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new PlaceholderAPIHook(this).register();
            placeholderAPIEnabled = true;
            getLogger().info("PlaceholderAPI detectado y conectado.");
        } else {
            getLogger().warning("PlaceholderAPI no encontrado. Los placeholders externos no funcionarán.");
        }
    }

    public void reload() {
        configManager.loadConfig();
        rankManager.loadRanks();
        
        // Actualizar configuración de hover de items en ChatFormatter
        ChatFormatter.setItemHoverConfig(configManager.getConfig().getConfigurationSection("chat.item-hover"));
    }

    public static CustomChat getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public ChatManager getChatManager() {
        return chatManager;
    }

    public RankManager getRankManager() {
        return rankManager;
    }

    public NexoManager getNexoManager() {
        return nexoManager;
    }

    public boolean isPlaceholderAPIEnabled() {
        return placeholderAPIEnabled;
    }
}
