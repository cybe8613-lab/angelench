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
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;

/** Builds a "material -> smelted result" table from the server's furnace recipes. */
public final class SmeltRegistry {

    private final AngelEnchants plugin;
    private Map<Material, ItemStack> table;

    public SmeltRegistry(AngelEnchants plugin) {
        this.plugin = plugin;
    }

    public void invalidate() {
        table = null;
    }

    private Map<Material, ItemStack> table() {
        if (table != null) {
            return table;
        }
        Map<Material, ItemStack> map = new EnumMap<>(Material.class);
        try {
            Iterator<Recipe> it = Bukkit.recipeIterator();
            while (it.hasNext()) {
                Recipe recipe = it.next();
                if (!(recipe instanceof FurnaceRecipe)) {
                    continue;
                }
                FurnaceRecipe furnace = (FurnaceRecipe) recipe;
                ItemStack result = furnace.getResult();
                RecipeChoice choice = furnace.getInputChoice();
                if (choice instanceof RecipeChoice.MaterialChoice) {
                    for (Material m : ((RecipeChoice.MaterialChoice) choice).getChoices()) {
                        if (!map.containsKey(m)) {
                            map.put(m, result.clone());
                        }
                    }
                } else if (furnace.getInput() != null && !map.containsKey(furnace.getInput().getType())) {
                    map.put(furnace.getInput().getType(), result.clone());
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Could not read furnace recipes: " + e.getMessage());
        }
        table = map;
        return map;
    }

    /** Returns the drops with every smeltable item replaced by its smelted version. */
    public List<ItemStack> smelt(Collection<ItemStack> drops) {
        List<String> exclude = plugin.getConfig().getStringList("enchants.autosmelt.exclude");
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack drop : drops) {
            if (drop == null || drop.getType() == Material.AIR) {
                continue;
            }
            ItemStack result = table().get(drop.getType());
            if (result == null || EnchantManager.matches(drop.getType(), exclude)) {
                out.add(drop.clone());
                continue;
            }
            ItemStack smelted = result.clone();
            smelted.setAmount(Math.max(1, result.getAmount() * drop.getAmount()));
            out.add(smelted);
        }
        return out;
    }
}
