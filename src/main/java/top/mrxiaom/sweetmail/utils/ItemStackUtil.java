package top.mrxiaom.sweetmail.utils;

import com.google.common.collect.Lists;
import com.meowj.langutils.lang.LanguageHelper;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.ComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.yaml.snakeyaml.external.biz.base64Coder.Base64Coder;
import top.mrxiaom.sweetmail.SweetMail;
import top.mrxiaom.sweetmail.utils.adventure.serializer.legacy.LegacyComponentSerializer;
import top.mrxiaom.sweetmail.utils.items.ItemProvider;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.*;

import static top.mrxiaom.sweetmail.utils.Util.*;

@SuppressWarnings({"deprecation", "unused"})
public class ItemStackUtil {
    public static final String FLAG = "SWEETMAIL_MENU_ICON";
    private static boolean supportLangUtils;
    public static String locale = "zh_CN";
    private static final Map<String, ItemProvider> itemProviders = new HashMap<>();
    protected static void init() {
        supportLangUtils = isPresent("com.meowj.langutils.lang.LanguageHelper");
        ItemProvider.loadBuiltIn(itemProviders);
    }

    public static ComponentSerializer<Component, ?, String> serializer() {
        return LegacyComponentSerializer.legacySection();
    }

    public static String miniTranslate(@NotNull ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            String nameAdventure = getItemDisplayNameAsMiniMessage(item);
            if (nameAdventure != null) {
                return nameAdventure;
            }
            String nameBukkit = meta.getDisplayName();
            if (!nameBukkit.isEmpty()) {
                return MiniMessageConvert.legacyToMiniMessage(nameBukkit);
            }
        }
        if (supportLangUtils) {
            return LanguageHelper.getItemName(item, locale);
        }
        return item.getType().name();
    }

    public static ItemMeta setSkullOwner(ItemMeta meta, OfflinePlayer owner) {
        if (meta instanceof SkullMeta) {
            SkullMeta skull = (SkullMeta) meta;
            skull.setOwningPlayer(owner);
        }
        return meta;
    }

    public static String itemStackToBase64(ItemStack item) {
        if (item == null) return "";
        try (ByteArrayOutputStream output = new ByteArrayOutputStream();
            BukkitObjectOutputStream out = new BukkitObjectOutputStream(output)) {
            out.writeObject(item);
            return Base64Coder.encodeLines(output.toByteArray());
        } catch (Throwable t) {
            SweetMail.warn(t);
            return "";
        }
    }

    public static ItemStack itemStackFromBase64(String s) {
        if (s.trim().isEmpty()) return null;
        try (ByteArrayInputStream in = new ByteArrayInputStream(Base64Coder.decodeLines(s));
             BukkitObjectInputStream out = new BukkitObjectInputStream(in)) {
            return (ItemStack) out.readObject();
        } catch (Throwable t) {
            SweetMail.warn(t);
            return null;
        }
    }

    @Nullable
    public static String getItemDisplayNameAsMiniMessage(ItemStack item) {
        Component component = getItemDisplayName(item);
        if (component == null) return null;
        return miniMessage(component);
    }

    @Nullable
    public static Component getItemDisplayName(ItemStack item) {
        if (isEmpty(item) || !item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        return meta.hasDisplayName() ? serializer().deserialize(meta.getDisplayName()) : null;
    }

    public static List<String> getItemLoreAsMiniMessage(ItemStack item) {
        List<Component> components = getItemLore(item);
        List<String> lore = new ArrayList<>();
        for (Component component : components) {
            String s = miniMessage(component);
            lore.add(s);
        }
        return lore;
    }

    public static List<Component> getItemLore(ItemStack item) {
        List<Component> lore = new ArrayList<>();
        if (!isEmpty(item) && item.hasItemMeta()) {
            ItemMeta meta = item.getItemMeta();
            if (meta.hasLore()) {
                for (String line : meta.getLore()) lore.add(serializer().deserialize(line));
            }
        }
        return lore;
    }

    public static void setItemDisplayName(ItemStack item, String name) {
        if (item == null || item.getType().equals(Material.AIR)) return;
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(serializer().serialize(miniMessage(name)));
        item.setItemMeta(meta);
    }

    public static void setItemLore(ItemStack item, String... lore) {
        setItemLore(item, Lists.newArrayList(lore));
    }

    public static void setItemLore(ItemStack item, List<String> lore) {
        if (item == null || item.getType().equals(Material.AIR)) return;
        ItemMeta meta = item.getItemMeta();
        List<String> lines = new ArrayList<>();
        for (String line : lore) lines.add(serializer().serialize(miniMessage(line)));
        meta.setLore(lines);
        item.setItemMeta(meta);
    }

    @Deprecated
    public static ItemStack buildItem(String material, Integer customModelData, String name, List<String> lore) {
        return buildItem(null, material, name, lore);
    }
    @Deprecated
    public static ItemStack buildItem(String material, String name, List<String> lore) {
        return buildItem(null, material, name, lore);
    }
    @Deprecated
    public static ItemStack getItem(String str) {
        return getItem(null, str);
    }

    public static ItemStack buildItem(Player player, String material, String name, List<String> lore) {
        if (material.equalsIgnoreCase("AIR")) return new ItemStack(Material.AIR);
        ItemStack item = getItem(player, material);
        setItemDisplayName(item, name);
        setItemLore(item, lore);
        return item;
    }

    @Deprecated
    public static ItemStack buildItem(Player player, String material, Integer customModelData, String name, List<String> lore) {
        return buildItem(player, material, name, lore);
    }

    public static void setGlow(ItemStack item) {
        ItemMeta meta = getItemMeta(item);
        meta.addEnchant(Enchantment.DURABILITY, 1, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        item.setItemMeta(meta);
    }

    public static ItemStack getItem(Player player, String str) {
        if (str.startsWith("!")) str = str.substring(1);
        for (Map.Entry<String, ItemProvider> entry : itemProviders.entrySet()) {
            if (str.startsWith(entry.getKey())) {
                String argument = str.substring(entry.getKey().length());
                return entry.getValue().get(player, argument);
            }
        }
        // Older SweetMail configurations may carry an unused #CustomModelData suffix.
        int model = str.indexOf('#');
        String material = model < 0 ? str : str.substring(0, model);
        int separator = material.indexOf(':');
        Integer data = null;
        if (separator >= 0) {
            data = parseInt(material.substring(separator + 1)).orElse(null);
            material = material.substring(0, separator);
        }
        return parseMaterial(material.toUpperCase(Locale.ROOT), data);
    }

    private static final String[] materialColors = new String[] {
            "STAINED_GLASS", "STAINED_GLASS_PANE", "WOOL", "CARPET", "CONCRETE", "CONCRETE_POWDER", "BED"
    };
    private static final String[] dataValueColors = new String[] {
            "WHITE", "ORANGE", "MAGENTA", "LIGHT_BLUE", "YELLOW", "LIME", "PINK", "GRAY",
            "LIGHT_GRAY", "CYAN", "PURPLE", "BLUE", "BROWN", "GREEN", "RED", "BLACK"
    };
    public static ItemStack parseMaterial(String str, @Nullable Integer dataValue) {
        Material material = Material.getMaterial(str);
        if (material != null) return legacy(material, dataValue);
        // Upstream configurations and saved drafts can still contain post-flattening names.
        for (int i = 0; i < dataValueColors.length; i++) {
            String prefix = dataValueColors[i] + "_";
            if (!str.startsWith(prefix)) continue;
            String base = str.substring(prefix.length());
            if (base.equals("TERRACOTTA")) return legacy(Material.STAINED_CLAY, i);
            if (base.equals("DYE")) return legacy(Material.INK_SACK, 15 - i);
            if (base.equals("BANNER")) return legacy(Material.BANNER, 15 - i);
            for (String name : materialColors) {
                if (base.equals(name)) return legacy(Material.valueOf(name), i);
            }
        }
        switch (str.replace("_WALL_", "_")) {
            case "SKELETON_SKULL": return legacy(Material.SKULL_ITEM, 0);
            case "WITHER_SKELETON_SKULL": return legacy(Material.SKULL_ITEM, 1);
            case "ZOMBIE_HEAD": return legacy(Material.SKULL_ITEM, 2);
            case "PLAYER_HEAD": return legacy(Material.SKULL_ITEM, 3);
            case "CREEPER_HEAD": return legacy(Material.SKULL_ITEM, 4);
            case "DRAGON_HEAD": return legacy(Material.SKULL_ITEM, 5);
            case "CLOCK": return new ItemStack(Material.WATCH);
            case "CRAFT_TABLE":
            case "CRAFTING_TABLE": return new ItemStack(Material.WORKBENCH);
            case "IRON_BARS": return new ItemStack(Material.IRON_FENCE);
            case "BUNDLE": return new ItemStack(Material.FEATHER);
            case "ENDER_EYE": return new ItemStack(Material.EYE_OF_ENDER);
            case "COMMAND_BLOCK": return new ItemStack(Material.COMMAND);
            case "COMMAND_BLOCK_MINECART": return new ItemStack(Material.COMMAND_MINECART);
            case "CHAIN_COMMAND_BLOCK": return new ItemStack(Material.COMMAND_CHAIN);
            case "REPEATING_COMMAND_BLOCK": return new ItemStack(Material.COMMAND_REPEATING);
            case "WRITABLE_BOOK": return new ItemStack(Material.BOOK_AND_QUILL);
            case "EXPERIENCE_BOTTLE": return new ItemStack(Material.EXP_BOTTLE);
            case "OAK_DOOR": return new ItemStack(Material.WOOD_DOOR);
        }
        if (str.startsWith("WOODEN_")) material = Material.getMaterial("WOOD_" + str.substring(7));
        return new ItemStack(material != null ? material : Material.PAPER);
    }

    public static ItemStack legacy(Material material, @Nullable Integer data) {
        if (data != null) {
            return new ItemStack(material, 1, data.shortValue());
        } else {
            return new ItemStack(material);
        }
    }

    @Contract("null -> true")
    public static boolean isEmpty(ItemStack item) {
        return item == null || item.getType().equals(Material.AIR);
    }

    @NotNull
    public static ItemMeta getItemMeta(@NotNull ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        return meta == null ? getItemMeta(item.getType()) : meta;
    }

    @NotNull
    public static ItemMeta getItemMeta(Material material) {
        return Objects.requireNonNull(Bukkit.getItemFactory().getItemMeta(material));
    }
}
