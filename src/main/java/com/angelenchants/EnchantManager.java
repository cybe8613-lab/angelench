/*
 * AngelEnchants - custom enchantments for Spigot / Paper
 * Copyright (c) 2026 AngelEnchants Team
 *
 * Licensed under the MIT License. See the LICENSE file in the project root.
 */

package com.angelenchants;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Reads and writes custom enchantments on items.
 * Enchantments are stored in the item's PersistentDataContainer, so any number of them can be stacked.
 */
public final class EnchantManager {

    private static final String LEGACY_NAMESPACE = "fusionenchants";

    private final AngelEnchants plugin;
    private final Map<CustomEnchant, NamespacedKey> appliedKeys = new EnumMap<>(CustomEnchant.class);
    private final NamespacedKey bookKey;

    public EnchantManager(AngelEnchants plugin) {
        this.plugin = plugin;
        this.bookKey = new NamespacedKey(plugin, "book");
        for (CustomEnchant ce : CustomEnchant.values()) {
            appliedKeys.put(ce, new NamespacedKey(plugin, ce.getId() + "_applied"));
        }
    }

    @SuppressWarnings("deprecation")
    private static NamespacedKey legacyKey(String key) {
        return new NamespacedKey(LEGACY_NAMESPACE, key);
    }

    /** Case-insensitive match with simple wildcards: "*_PICKAXE", "DIAMOND_*" or an exact name. */
    public static boolean matches(Material material, Collection<String> patterns) {
        String name = material.name();
        for (String raw : patterns) {
            String p = raw.trim().toUpperCase(Locale.ROOT);
            if (p.isEmpty()) {
                continue;
            }
            if (p.startsWith("*") && name.endsWith(p.substring(1))) {
                return true;
            }
            if (p.endsWith("*") && name.startsWith(p.substring(0, p.length() - 1))) {
                return true;
            }
            if (name.equals(p)) {
                return true;
            }
        }
        return false;
    }

    public String color(String s) {
        return plugin.color(s);
    }

    private String path(CustomEnchant ce, String key) {
        return "enchants." + ce.getId() + "." + key;
    }

    /** Every custom enchantment present on the item. */
    public Set<CustomEnchant> read(ItemStack item) {
        Set<CustomEnchant> result = EnumSet.noneOf(CustomEnchant.class);
        if (item == null || item.getType() == Material.AIR || !item.hasItemMeta()) {
            return result;
        }
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        for (CustomEnchant ce : CustomEnchant.values()) {
            if (pdc.has(appliedKeys.get(ce), PersistentDataType.BYTE)) {
                result.add(ce);
            } else if (ce.getLegacyId() != null
                    && pdc.has(legacyKey(ce.getLegacyId() + "_applied"), PersistentDataType.BYTE)) {
                result.add(ce);
            }
        }
        return result;
    }

    public boolean has(ItemStack item, CustomEnchant ce) {
        return read(item).contains(ce);
    }

    public ItemStack createBook(CustomEnchant ce) {
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta meta = book.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(bookKey, PersistentDataType.STRING, ce.getId());
            meta.setDisplayName(color(plugin.getConfig().getString(path(ce, "book-name"), "&6" + ce.getId())));
            List<String> lore = new ArrayList<>();
            for (String line : plugin.getConfig().getStringList(path(ce, "book-lore"))) {
                lore.add(color(line));
            }
            meta.setLore(lore);
            book.setItemMeta(meta);
        }
        return book;
    }

    /** Which enchantment a book carries, or null if it is not one of ours. */
    public CustomEnchant getBookEnchant(ItemStack book) {
        if (book == null || book.getType() != Material.ENCHANTED_BOOK || !book.hasItemMeta()) {
            return null;
        }
        PersistentDataContainer pdc = book.getItemMeta().getPersistentDataContainer();
        String id = pdc.get(bookKey, PersistentDataType.STRING);
        if (id != null) {
            return CustomEnchant.byId(id);
        }
        for (CustomEnchant ce : CustomEnchant.values()) {
            if (ce.getLegacyId() == null) {
                continue;
            }
            String val = pdc.get(legacyKey(ce.getLegacyId()), PersistentDataType.STRING);
            if (val != null && val.equals(ce.getLegacyBookValue())) {
                return ce;
            }
        }
        return null;
    }

    private boolean conflicts(CustomEnchant a, CustomEnchant b) {
        for (String entry : plugin.getConfig().getStringList("conflicts")) {
            String[] parts = entry.split(":");
            if (parts.length != 2) {
                continue;
            }
            CustomEnchant x = CustomEnchant.byId(parts[0]);
            CustomEnchant y = CustomEnchant.byId(parts[1]);
            if (x != null && y != null && ((x == a && y == b) || (x == b && y == a))) {
                return true;
            }
        }
        return false;
    }

    public boolean canApply(ItemStack item, CustomEnchant ce) {
        if (item == null || item.getType() == Material.AIR) {
            return false;
        }
        if (!matches(item.getType(), plugin.getConfig().getStringList(path(ce, "items")))) {
            return false;
        }
        Set<CustomEnchant> present = read(item);
        if (present.contains(ce)) {
            return false;
        }
        for (CustomEnchant other : present) {
            if (conflicts(ce, other)) {
                return false;
            }
        }
        return true;
    }

    /** Returns a copy of the item with the enchantment added; existing custom enchantments are kept. */
    public ItemStack apply(ItemStack item, CustomEnchant ce) {
        ItemStack result = item.clone();
        ItemMeta meta = result.getItemMeta();
        if (meta == null) {
            return result;
        }
        meta.getPersistentDataContainer().set(appliedKeys.get(ce), PersistentDataType.BYTE, (byte) 1);

        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<String>();
        String line = color(plugin.getConfig().getString(path(ce, "item-lore"), ""));
        if (!line.isEmpty() && !lore.contains(line)) {
            lore.add(line);
        }
        meta.setLore(lore);

        // Visual glint without showing a fake enchantment, only if the item has no real enchants.
        if (plugin.getConfig().getBoolean("settings.glow", true) && !meta.hasEnchants()) {
            Enchantment glow = Enchantment.getByKey(NamespacedKey.minecraft("unbreaking"));
            if (glow != null) {
                meta.addEnchant(glow, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
        }
        result.setItemMeta(meta);
        return result;
    }
}
