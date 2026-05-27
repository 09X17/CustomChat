package com.customchat.listeners;

import com.customchat.CustomChat;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginEnableEvent;

public class NexoListener implements Listener {

    private final CustomChat plugin;
    private boolean notified = false;

    public NexoListener(CustomChat plugin) {
        this.plugin = plugin;
        // Verificar si Nexo ya está cargado
        checkNexoLoaded();
    }

    /**
     * Verifica si Nexo ya está cargado al iniciar
     */
    private void checkNexoLoaded() {
        if (Bukkit.getPluginManager().getPlugin("Nexo") != null) {
            // Intentar marcar como cargado después de un delay
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                plugin.getNexoManager().setItemsLoaded(true);
                plugin.getLogger().info("Nexo detectado. Intentando activar integración...");
            }, 60L); // 3 segundos después del inicio
        }
    }

    /**
     * Escuchar cuando se habilitan plugins para detectar Nexo
     */
    @EventHandler
    public void onPluginEnable(PluginEnableEvent event) {
        if (notified) return;
        
        if (event.getPlugin().getName().equals("Nexo")) {
            notified = true;
            // Esperar a que Nexo termine de cargar sus items
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                plugin.getNexoManager().setItemsLoaded(true);
                plugin.getLogger().info("Nexo activado. Integración con CustomChat habilitada.");
            }, 100L); // 5 segundos después de que Nexo se habilita
        }
    }
}
