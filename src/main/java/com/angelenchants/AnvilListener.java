/*
 * AngelEnchants - custom enchantments for Spigot / Paper
 * Copyright (c) 2026 AngelEnchants Team
 *
 * Licensed under the MIT License. See the LICENSE file in the project root.
 */

package com.angelenchants;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;

/** Applies an enchantment book to an item in the anvil. An item can receive any number of different books. */
public final class AnvilListener implements Listener {

    private final AngelEnchants plugin;

    public AnvilListener(AngelEnchants plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPrepare(PrepareAnvilEvent event) {
        AnvilInventory inv = event.getInventory();
        ItemStack item = inv.getItem(0);
        ItemStack book = inv.getItem(1);
        if (item == null || book == null) {
            return;
        }
        CustomEnchant ce = plugin.enchants().getBookEnchant(book);
        if (ce == null || !plugin.enchants().canApply(item, ce)) {
            return;
        }
        event.setResult(plugin.enchants().apply(item, ce));
        inv.setRepairCost(Math.max(0, plugin.getConfig().getInt("settings.anvil-cost-levels", 1)));
    }
}
