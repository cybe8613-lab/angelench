/*
 * AngelEnchants - custom enchantments for Spigot / Paper
 * Copyright (c) 2026 AngelEnchants Team
 *
 * Licensed under the MIT License. See the LICENSE file in the project root.
 */

package com.angelenchants;

import org.bukkit.ChatColor;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class AngelEnchants extends JavaPlugin {

    private EnchantManager enchants;
    private SmeltRegistry smelts;
    private EconomyHook economy;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        enchants = new EnchantManager(this);
        smelts = new SmeltRegistry(this);

        if (getServer().getPluginManager().getPlugin("Vault") != null) {
            try {
                economy = new EconomyHook();
            } catch (Throwable t) {
                getLogger().warning("Vault found, but the economy hook failed: " + t.getMessage());
            }
        }
        if (economy == null) {
            getLogger().info("Vault not found: the Stealer enchantment will be inactive.");
        }

        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new BlockListener(this), this);
        pm.registerEvents(new CombatListener(this), this);
        pm.registerEvents(new AnvilListener(this), this);

        AngelCommand command = new AngelCommand(this);
        PluginCommand pc = getCommand("angelenchants");
        if (pc != null) {
            pc.setExecutor(command);
            pc.setTabCompleter(command);
        }
        getLogger().info("AngelEnchants enabled. Copyright (c) 2026 AngelEnchants Team, MIT License.");
    }

    public void reload() {
        reloadConfig();
        smelts.invalidate();
    }

    public EnchantManager enchants() {
        return enchants;
    }

    public SmeltRegistry smelts() {
        return smelts;
    }

    /** May be null when Vault is not installed. */
    public EconomyHook economy() {
        return economy;
    }

    public String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s == null ? "" : s);
    }

    /** Message from config with %placeholders% replaced: msg("given", "%player%", "Steve"). */
    public String msg(String key, String... replacements) {
        String text = getConfig().getString("messages." + key, key);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            text = text.replace(replacements[i], replacements[i + 1]);
        }
        return color(text);
    }
}
