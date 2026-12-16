/*
 * AngelEnchants - custom enchantments for Spigot / Paper
 * Copyright (c) 2026 AngelEnchants Team
 *
 * Licensed under the MIT License. See the LICENSE file in the project root.
 */

package com.angelenchants;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

/** Thin wrapper around Vault. Only loaded when Vault is present. */
final class EconomyHook {

    private Economy economy() {
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        return rsp == null ? null : rsp.getProvider();
    }

    /** Moves up to {@code percent}% of the victim's balance (capped at {@code max}); returns the amount moved. */
    double steal(OfflinePlayer victim, OfflinePlayer thief, double percent, double max) {
        Economy eco = economy();
        if (eco == null) {
            return 0;
        }
        double amount = Math.min(eco.getBalance(victim) * percent / 100.0, max);
        if (amount <= 0) {
            return 0;
        }
        eco.withdrawPlayer(victim, amount);
        eco.depositPlayer(thief, amount);
        return amount;
    }
}
