package com.customchat.managers;

import java.lang.reflect.Method;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.Nullable;

import com.customchat.CustomChat;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

public class NexoManager {

    private static final LegacyComponentSerializer LEGACY_SERIALIZER = LegacyComponentSerializer.legacySection();

    private static final PlainTextComponentSerializer PLAIN_SERIALIZER = PlainTextComponentSerializer.plainText();

    private final CustomChat plugin;

    private boolean nexoEnabled;
    private boolean itemsLoaded;

    private Class<?> nexoItemsClass;

    private Method idFromItemMethod;
    private Method itemFromIdMethod;
    private Method builderFromItemMethod;

    public NexoManager(CustomChat plugin) {
        this.plugin = plugin;
        checkNexo();
    }

    private void checkNexo() {

        if (Bukkit.getPluginManager().getPlugin("Nexo") == null) {
            plugin.getLogger().info(
                    "Nexo no encontrado. La integración con items Nexo no estará disponible.");
            return;
        }

        try {
            nexoItemsClass = Class.forName("com.nexomc.nexo.api.NexoItems");

            idFromItemMethod = nexoItemsClass.getMethod(
                    "idFromItem",
                    ItemStack.class);

            itemFromIdMethod = nexoItemsClass.getMethod(
                    "itemFromId",
                    String.class);

            builderFromItemMethod = nexoItemsClass.getMethod(
                    "builderFromItem",
                    ItemStack.class);

            nexoEnabled = true;

            plugin.getLogger().info(
                    "Nexo detectado. Integración habilitada.");

        } catch (ReflectiveOperationException e) {

            plugin.getLogger().log(
                    Level.WARNING,
                    "Error al cargar clases de Nexo",
                    e);

            nexoEnabled = false;
        }
    }

    public void setItemsLoaded(boolean loaded) {
        this.itemsLoaded = loaded;

        if (loaded) {
            plugin.getLogger().info(
                    "NexoItems cargados correctamente.");
        }
    }

    public boolean isReady() {
        return nexoEnabled && itemsLoaded;
    }

    public boolean isNexoEnabled() {
        return nexoEnabled;
    }

    @Nullable
    public String getItemId(@Nullable ItemStack itemStack) {

        if (!isReady()
                || itemStack == null
                || idFromItemMethod == null) {
            return null;
        }

        try {
            Object result = idFromItemMethod.invoke(null, itemStack);

            return result instanceof String string
                    ? string
                    : null;

        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    public boolean isNexoItem(@Nullable ItemStack itemStack) {

        if (!isReady() || itemStack == null) {
            return false;
        }

        String id = getItemId(itemStack);

        return id != null && !id.isBlank();
    }

    @Nullable
    public Object getBuilderFromItem(@Nullable ItemStack itemStack) {

        if (!isReady()
                || itemStack == null
                || builderFromItemMethod == null) {
            return null;
        }

        try {
            return builderFromItemMethod.invoke(null, itemStack);

        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    @Nullable
    public Object getBuilderFromId(@Nullable String itemId) {

        if (!isReady()
                || itemId == null
                || itemId.isBlank()
                || itemFromIdMethod == null) {
            return null;
        }

        try {
            return itemFromIdMethod.invoke(null, itemId);

        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    @Nullable
    public Component getItemNameComponent(@Nullable ItemStack itemStack) {

        if (!isReady() || itemStack == null) {
            return null;
        }

        try {

            Object builder = getBuilderFromItem(itemStack);

            if (builder == null) {

                String itemId = getItemId(itemStack);

                if (itemId != null) {
                    builder = getBuilderFromId(itemId);
                }
            }

            if (builder == null) {
                return extractVanillaName(itemStack);
            }

            Component component = extractComponentFromMethod(
                    builder,
                    "getCustomName");

            if (component != null) {
                return component;
            }

            component = extractComponentFromMethod(
                    builder,
                    "getItemName");

            if (component != null) {
                return component;
            }

            return buildAndExtractName(builder);

        } catch (Exception e) {
            return extractVanillaName(itemStack);
        }
    }

    @Nullable
    public String getItemName(@Nullable ItemStack itemStack) {

        Component component = getItemNameComponent(itemStack);

        if (component == null) {
            return null;
        }

        return LEGACY_SERIALIZER.serialize(component);
    }

    @Nullable
    public String getItemKey(@Nullable ItemStack itemStack) {
        return getItemId(itemStack);
    }

    @Nullable
    private Component extractComponentFromMethod(
            Object builder,
            String methodName) {

        try {

            Method method = builder.getClass().getMethod(methodName);

            Object result = method.invoke(builder);

            if (!(result instanceof Component component)) {
                return null;
            }

            String plain = PLAIN_SERIALIZER.serialize(component);

            return plain.isBlank()
                    ? null
                    : component;

        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    @Nullable
    private Component buildAndExtractName(Object builder) {

        try {

            Method buildMethod = builder.getClass().getMethod("build");

            Object result = buildMethod.invoke(builder);

            if (!(result instanceof ItemStack builtItem)) {
                return null;
            }

            return extractVanillaName(builtItem);

        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    @Nullable
    private Component extractVanillaName(@Nullable ItemStack itemStack) {

        if (itemStack == null || !itemStack.hasItemMeta()) {
            return null;
        }

        ItemMeta meta = itemStack.getItemMeta();

        return meta != null
                ? meta.displayName()
                : null;
    }
}