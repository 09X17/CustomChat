package com.customchat.utils;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import com.customchat.managers.NexoManager;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

public class ChatFormatter {

    private static final Pattern HEX_PATTERN = Pattern.compile("#([A-Fa-f0-9]{6})");
    private static final Pattern HEX_PATTERN_AMP = Pattern.compile("&#([A-Fa-f0-9]{6})");

    private static final Pattern GRADIENT_PATTERN = Pattern.compile(
            "<gradient:(#[A-Fa-f0-9]{6}):(#[A-Fa-f0-9]{6})(?::(#[A-Fa-f0-9]{6}))?>(.*?)</gradient>");

    private static final Pattern BOLD_PATTERN = Pattern.compile("<bold>(.*?)</bold>");
    private static final Pattern BOLD_PATTERN_B = Pattern.compile("<b>(.*?)</b>");
    private static final Pattern ITALIC_PATTERN = Pattern.compile("<italic>(.*?)</italic>");
    private static final Pattern ITALIC_PATTERN_I = Pattern.compile("<i>(.*?)</i>");
    private static final Pattern UNDERLINE_PATTERN = Pattern.compile("<underlined>(.*?)</underlined>");
    private static final Pattern UNDERLINE_PATTERN_U = Pattern.compile("<u>(.*?)</u>");
    private static final Pattern STRIKETHROUGH_PATTERN = Pattern.compile("<strikethrough>(.*?)</strikethrough>");
    private static final Pattern STRIKETHROUGH_PATTERN_S = Pattern.compile("<s>(.*?)</s>");
    private static final Pattern OBFUSCATED_PATTERN = Pattern.compile("<obfuscated>(.*?)</obfuscated>");
    private static final Pattern COLOR_PATTERN = Pattern.compile("<color:(#[A-Fa-f0-9]{6})>(.*?)</color>");
    private static final Pattern RESET_PATTERN = Pattern.compile("<reset>");

    private static final Pattern IF_NEXO_PATTERN = Pattern.compile("<if_nexo>(.*?)</if_nexo>", Pattern.DOTALL);
    private static final Pattern IF_NOT_NEXO_PATTERN = Pattern.compile("<if_not_nexo>(.*?)</if_not_nexo>",
            Pattern.DOTALL);
    private static final Pattern IF_CUSTOM_MODEL_PATTERN = Pattern
            .compile("<if_custom_model_data>(.*?)</if_custom_model_data>", Pattern.DOTALL);
    private static final Pattern IF_LORE_PATTERN = Pattern.compile("<if_lore>(.*?)</if_lore>", Pattern.DOTALL);
    private static final Pattern IF_NOT_LORE_PATTERN = Pattern.compile("<if_not_lore>(.*?)</if_not_lore>",
            Pattern.DOTALL);
    private static final Pattern IF_ENCHANTS_PATTERN = Pattern.compile("<if_enchants>(.*?)</if_enchants>",
            Pattern.DOTALL);
    private static final Pattern IF_NOT_ENCHANTS_PATTERN = Pattern.compile("<if_not_enchants>(.*?)</if_not_enchants>",
            Pattern.DOTALL);
    private static final Pattern IF_DURABILITY_PATTERN = Pattern.compile("<if_durability>(.*?)</if_durability>",
            Pattern.DOTALL);
    private static final Pattern IF_NOT_DURABILITY_PATTERN = Pattern
            .compile("<if_not_durability>(.*?)</if_not_durability>", Pattern.DOTALL);
    private static final Pattern IF_AMOUNT_PATTERN = Pattern.compile("<if_amount>(.*?)</if_amount>", Pattern.DOTALL);
    private static final Pattern IF_NOT_AMOUNT_PATTERN = Pattern.compile("<if_not_amount>(.*?)</if_not_amount>",
            Pattern.DOTALL);

    private static final LegacyComponentSerializer LEGACY_SECTION = LegacyComponentSerializer.legacySection();

    private static NexoManager nexoManager;
    private static ConfigurationSection itemHoverConfig;

    public static void setNexoManager(NexoManager manager) {
        nexoManager = manager;
    }

    public static void setItemHoverConfig(ConfigurationSection config) {
        itemHoverConfig = config;
    }

    public static Component formatComponent(String text) {
        if (text == null || text.isEmpty()) {
            return Component.empty();
        }

        text = processFormatTags(text);
        text = processGradients(text);
        text = processHexColors(text);
        text = processLegacyColors(text);

        return LegacyComponentSerializer.legacySection().deserialize(text);
    }

    public static String format(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }

        text = processFormatTags(text);
        text = processGradients(text);
        text = processHexColors(text);
        text = processLegacyColors(text);

        return text;
    }

    public static String processLine(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }

        text = processFormatTags(text);
        text = processGradients(text);
        text = processHexColors(text);
        text = processLegacyColors(text);

        return text;
    }

    public static Component replaceItemPlaceholder(Component textComponent, Player player) {
        String text = PlainTextComponentSerializer.plainText().serialize(textComponent);
        if (!text.contains("[ITEM]")) {
            return textComponent;
        }
        ItemStack itemInHand = player.getInventory().getItemInMainHand();
        if (itemInHand.getType().isAir()) {
            Component noItem = Component.text("[Sin item]")
                    .color(NamedTextColor.GRAY);
            return textComponent.replaceText(
                    TextReplacementConfig.builder()
                            .match("\\[ITEM\\]")
                            .replacement(noItem)
                            .build());
        }

        Component itemComponent = createItemComponent(itemInHand);

        return textComponent.replaceText(
                net.kyori.adventure.text.TextReplacementConfig.builder()
                        .match("\\[ITEM\\]")
                        .replacement(itemComponent)
                        .build());
    }

    private static Component createItemComponent(ItemStack item) {
        ItemMeta meta = item.getItemMeta();

        String nexoId = null;
        boolean isNexoItem = false;
        if (nexoManager != null && nexoManager.isReady()) {
            nexoId = nexoManager.getItemId(item);
            isNexoItem = nexoId != null && !nexoId.isEmpty();
        }

        boolean hoverEnabled = itemHoverConfig != null && itemHoverConfig.getBoolean("enabled", true);

        Component nameComponent = getItemNameComponent(item, meta, nexoId, isNexoItem);

        Component itemText = Component.text("[")
                .append(nameComponent)
                .append(Component.text("]"));

        if (isNexoItem) {
            itemText = itemText.color(NamedTextColor.LIGHT_PURPLE);
        } else {
            itemText = itemText.color(NamedTextColor.AQUA);
        }

        if (hoverEnabled) {
            Component tooltip = createItemTooltip(item, meta, nexoId, isNexoItem);
            return itemText.hoverEvent(HoverEvent.showText(tooltip));
        }

        return itemText;
    }

    private static Component getItemNameComponent(ItemStack item, ItemMeta meta, String nexoId, boolean isNexoItem) {
        if (isNexoItem && nexoManager != null) {
            Component nexoName = nexoManager.getItemNameComponent(item);
            if (nexoName != null) {
                return nexoName;
            }
        }

        if (meta != null && meta.hasDisplayName() && meta.displayName() != null) {
            return meta.displayName();
        }

        if (isNexoItem && nexoId != null) {
            return Component.text(nexoId);
        }

        return Component.text(formatItemName(item.getType().name()));
    }

    private static Component createItemTooltip(ItemStack item, ItemMeta meta, String nexoId, boolean isNexoItem) {
        Component tooltip = Component.empty();

        List<String> lines = itemHoverConfig != null ? itemHoverConfig.getStringList("lines") : List.of();

        if (lines.isEmpty()) {
            return createDefaultTooltip(item, meta, nexoId, isNexoItem);
        }

        String itemName;
        if (isNexoItem && nexoManager != null) {
            String nexoName = nexoManager.getItemName(item);
            itemName = (nexoName != null && !nexoName.isEmpty()) ? nexoName : nexoId;
        } else if (meta != null && meta.hasDisplayName()) {
            Component displayName = meta.displayName();
            itemName = displayName != null ? LEGACY_SECTION.serialize(displayName)
                    : formatItemName(item.getType().name());
        } else if (isNexoItem) {
            itemName = nexoId;
        } else {
            itemName = formatItemName(item.getType().name());
        }

        String loreStr = "";
        if (meta != null && meta.hasLore()) {
            List<Component> loreList = meta.lore();
            if (loreList != null && !loreList.isEmpty()) {
                StringBuilder loreBuilder = new StringBuilder();
                for (int i = 0; i < loreList.size(); i++) {
                    loreBuilder.append(LEGACY_SECTION.serialize(loreList.get(i)));
                    if (i < loreList.size() - 1) {
                        loreBuilder.append("\n");
                    }
                }
                loreStr = loreBuilder.toString();
            }
        }

        String enchantsStr = "";
        if (meta != null && meta.hasEnchants()) {
            StringBuilder enchBuilder = new StringBuilder();
            Map<Enchantment, Integer> enchants = meta.getEnchants();
            int count = 0;
            for (var entry : enchants.entrySet()) {
                String enchName = entry.getKey().getKey().getKey().replace("_", " ");
                int level = entry.getValue();
                enchBuilder.append(capitalizeFirst(enchName)).append(" ").append(level);
                count++;
                if (count < enchants.size()) {
                    enchBuilder.append("\n");
                }
            }
            enchantsStr = enchBuilder.toString();
        }

        int durability = 0;
        int maxDurability = 0;
        int durabilityPercent = 0;
        if (item.getType().getMaxDurability() > 0) {
            maxDurability = item.getType().getMaxDurability();
            if (meta instanceof Damageable damageable) {
                durability = maxDurability - damageable.getDamage();
                durabilityPercent = (int) ((double) durability / maxDurability * 100);
            }
        }

        int customModelData = 0;
        boolean hasCustomModelData = false;
        if (meta != null && meta.hasCustomModelData()) {
            hasCustomModelData = true;
            customModelData = meta.getCustomModelData();
        }

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);

            line = processConditionalTags(line, isNexoItem, hasCustomModelData, !loreStr.isEmpty(),
                    !enchantsStr.isEmpty(), maxDurability > 0, item.getAmount() > 1);

            if (line.trim().isEmpty()) {
                if (i < lines.size() - 1) {
                    tooltip = tooltip.append(Component.newline());
                }
                continue;
            }

            line = line.replace("{item_name}", itemName);
            line = line.replace("{material}", item.getType().name());
            line = line.replace("{material_formatted}", formatItemName(item.getType().name()));
            line = line.replace("{amount}", String.valueOf(item.getAmount()));
            line = line.replace("{custom_model_data}", hasCustomModelData ? String.valueOf(customModelData) : "");
            line = line.replace("{durability}", String.valueOf(durability));
            line = line.replace("{max_durability}", String.valueOf(maxDurability));
            line = line.replace("{durability_percent}", String.valueOf(durabilityPercent));
            line = line.replace("{nexo_id}", nexoId != null ? nexoId : "");
            line = line.replace("{lore}", loreStr);
            line = line.replace("{enchants}", enchantsStr);
            line = line.replace("{is_nexo}", isNexoItem ? "true" : "false");

            String[] subLines = line.split("\n");
            for (int j = 0; j < subLines.length; j++) {
                String processedLine = processLine(subLines[j]);
                if (!processedLine.trim().isEmpty()) {
                    tooltip = tooltip.append(formatComponent(processedLine));
                }
                if (j < subLines.length - 1) {
                    tooltip = tooltip.append(Component.newline());
                }
            }

            if (i < lines.size() - 1) {
                tooltip = tooltip.append(Component.newline());
            }
        }

        return tooltip;
    }

    private static String processConditionalTags(String line, boolean isNexo, boolean hasCustomModelData,
            boolean hasLore, boolean hasEnchants, boolean hasDurability, boolean hasAmount) {
        Matcher matcher;

        matcher = IF_NEXO_PATTERN.matcher(line);
        line = isNexo ? matcher.replaceAll("$1") : matcher.replaceAll("");

        matcher = IF_NOT_NEXO_PATTERN.matcher(line);
        line = !isNexo ? matcher.replaceAll("$1") : matcher.replaceAll("");

        matcher = IF_CUSTOM_MODEL_PATTERN.matcher(line);
        line = hasCustomModelData ? matcher.replaceAll("$1") : matcher.replaceAll("");

        matcher = IF_LORE_PATTERN.matcher(line);
        line = hasLore ? matcher.replaceAll("$1") : matcher.replaceAll("");

        matcher = IF_NOT_LORE_PATTERN.matcher(line);
        line = !hasLore ? matcher.replaceAll("$1") : matcher.replaceAll("");

        matcher = IF_ENCHANTS_PATTERN.matcher(line);
        line = hasEnchants ? matcher.replaceAll("$1") : matcher.replaceAll("");

        matcher = IF_NOT_ENCHANTS_PATTERN.matcher(line);
        line = !hasEnchants ? matcher.replaceAll("$1") : matcher.replaceAll("");

        matcher = IF_DURABILITY_PATTERN.matcher(line);
        line = hasDurability ? matcher.replaceAll("$1") : matcher.replaceAll("");

        matcher = IF_NOT_DURABILITY_PATTERN.matcher(line);
        line = !hasDurability ? matcher.replaceAll("$1") : matcher.replaceAll("");

        matcher = IF_AMOUNT_PATTERN.matcher(line);
        line = hasAmount ? matcher.replaceAll("$1") : matcher.replaceAll("");

        matcher = IF_NOT_AMOUNT_PATTERN.matcher(line);
        line = !hasAmount ? matcher.replaceAll("$1") : matcher.replaceAll("");

        return line;
    }

    private static Component createDefaultTooltip(ItemStack item, ItemMeta meta, String nexoId, boolean isNexoItem) {
        Component tooltip = Component.empty();

        if (isNexoItem) {
            tooltip = tooltip.append(formatComponent("&5✦ Nexo Item ✦").decorate(TextDecoration.BOLD));
        }

        Component nameComponent = getItemNameComponent(item, meta, nexoId, isNexoItem);
        tooltip = tooltip.append(nameComponent.decorate(TextDecoration.BOLD));
        tooltip = tooltip.append(Component.newline());
        tooltip = tooltip.append(formatComponent("&7Material: &e" + item.getType().name()));

        return tooltip;
    }

    private static String formatItemName(String enumName) {
        String[] parts = enumName.split("_");
        StringBuilder result = new StringBuilder();
        for (String part : parts) {
            if (result.length() > 0) {
                result.append(" ");
            }
            result.append(part.substring(0, 1).toUpperCase());
            result.append(part.substring(1).toLowerCase());
        }
        return result.toString();
    }

    private static String capitalizeFirst(String text) {
        if (text == null || text.isEmpty())
            return text;
        return text.substring(0, 1).toUpperCase() + text.substring(1);
    }

    private static String processFormatTags(String text) {
        Matcher matcher;
        StringBuffer buffer;

        matcher = BOLD_PATTERN.matcher(text);
        buffer = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, "§l" + matcher.group(1) + "§r");
        }
        matcher.appendTail(buffer);
        text = buffer.toString();

        matcher = BOLD_PATTERN_B.matcher(text);
        buffer = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, "§l" + matcher.group(1) + "§r");
        }
        matcher.appendTail(buffer);
        text = buffer.toString();

        matcher = ITALIC_PATTERN.matcher(text);
        buffer = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, "§o" + matcher.group(1) + "§r");
        }
        matcher.appendTail(buffer);
        text = buffer.toString();

        matcher = ITALIC_PATTERN_I.matcher(text);
        buffer = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, "§o" + matcher.group(1) + "§r");
        }
        matcher.appendTail(buffer);
        text = buffer.toString();

        matcher = UNDERLINE_PATTERN.matcher(text);
        buffer = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, "§n" + matcher.group(1) + "§r");
        }
        matcher.appendTail(buffer);
        text = buffer.toString();

        matcher = UNDERLINE_PATTERN_U.matcher(text);
        buffer = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, "§n" + matcher.group(1) + "§r");
        }
        matcher.appendTail(buffer);
        text = buffer.toString();

        matcher = STRIKETHROUGH_PATTERN.matcher(text);
        buffer = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, "§m" + matcher.group(1) + "§r");
        }
        matcher.appendTail(buffer);
        text = buffer.toString();

        matcher = STRIKETHROUGH_PATTERN_S.matcher(text);
        buffer = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, "§m" + matcher.group(1) + "§r");
        }
        matcher.appendTail(buffer);
        text = buffer.toString();

        matcher = OBFUSCATED_PATTERN.matcher(text);
        buffer = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, "§k" + matcher.group(1) + "§r");
        }
        matcher.appendTail(buffer);
        text = buffer.toString();

        matcher = COLOR_PATTERN.matcher(text);
        buffer = new StringBuffer();
        while (matcher.find()) {
            String hex = matcher.group(1);
            String content = matcher.group(2);
            String mcColor = hexToMinecraftColor(hex);
            matcher.appendReplacement(buffer, mcColor + content + "§r");
        }
        matcher.appendTail(buffer);
        text = buffer.toString();

        text = RESET_PATTERN.matcher(text).replaceAll("§r");

        return text;
    }

    private static String processGradients(String text) {
        Matcher matcher = GRADIENT_PATTERN.matcher(text);
        StringBuffer buffer = new StringBuffer();

        while (matcher.find()) {
            String color1 = matcher.group(1);
            String color2 = matcher.group(2);
            String color3 = matcher.group(3);
            String content = matcher.group(4);

            String gradientText = applyGradient(content, color1, color2, color3);
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(gradientText));
        }
        matcher.appendTail(buffer);

        return buffer.toString();
    }

    private static String applyGradient(String text, String color1, String color2, String color3) {
        if (text.isEmpty())
            return text;

        StringBuilder result = new StringBuilder();
        int[] rgb1 = hexToRgb(color1);
        int[] rgb2 = hexToRgb(color2);
        int[] rgb3 = color3 != null ? hexToRgb(color3) : null;

        int length = text.length();

        for (int i = 0; i < length; i++) {
            char c = text.charAt(i);
            if (c == ' ') {
                result.append(c);
                continue;
            }

            double ratio = (double) i / Math.max(1, length - 1);
            int[] rgb;

            if (rgb3 != null && ratio > 0.5) {
                double localRatio = (ratio - 0.5) * 2;
                rgb = interpolateColor(rgb2, rgb3, localRatio);
            } else if (rgb3 != null) {
                double localRatio = ratio * 2;
                rgb = interpolateColor(rgb1, rgb2, localRatio);
            } else {
                rgb = interpolateColor(rgb1, rgb2, ratio);
            }

            String hexColor = String.format("#%02x%02x%02x", rgb[0], rgb[1], rgb[2]);
            result.append(hexToMinecraftColor(hexColor)).append(c);
        }

        return result.toString();
    }

    private static int[] interpolateColor(int[] color1, int[] color2, double ratio) {
        int r = (int) (color1[0] + (color2[0] - color1[0]) * ratio);
        int g = (int) (color1[1] + (color2[1] - color1[1]) * ratio);
        int b = (int) (color1[2] + (color2[2] - color1[2]) * ratio);
        return new int[] { Math.min(255, Math.max(0, r)), Math.min(255, Math.max(0, g)),
                Math.min(255, Math.max(0, b)) };
    }

    private static int[] hexToRgb(String hex) {
        hex = hex.replace("#", "");
        int r = Integer.parseInt(hex.substring(0, 2), 16);
        int g = Integer.parseInt(hex.substring(2, 4), 16);
        int b = Integer.parseInt(hex.substring(4, 6), 16);
        return new int[] { r, g, b };
    }

    private static String hexToMinecraftColor(String hex) {
        hex = hex.replace("#", "");
        StringBuilder result = new StringBuilder("§x");
        for (char c : hex.toCharArray()) {
            result.append("§").append(c);
        }
        return result.toString();
    }

    private static String processHexColors(String text) {
        Matcher matcher = HEX_PATTERN_AMP.matcher(text);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String hex = matcher.group(1);
            matcher.appendReplacement(buffer, hexToMinecraftColor(hex));
        }
        matcher.appendTail(buffer);
        text = buffer.toString();

        matcher = HEX_PATTERN.matcher(text);
        buffer = new StringBuffer();
        while (matcher.find()) {
            String hex = matcher.group(1);
            matcher.appendReplacement(buffer, hexToMinecraftColor(hex));
        }
        matcher.appendTail(buffer);

        return buffer.toString();
    }

    private static String processLegacyColors(String text) {

        if (text == null || text.isEmpty()) {
            return "";
        }

        return text.replace("&", "§");
    }

    public static Component replacePlaceholder(Component component, String placeholder, String replacement) {
        return component.replaceText(
                net.kyori.adventure.text.TextReplacementConfig.builder()
                        .match(placeholder)
                        .replacement(replacement)
                        .build());
    }

    public static String serializeToString(Component component) {
        return LegacyComponentSerializer.legacyAmpersand().serialize(component);
    }
}
