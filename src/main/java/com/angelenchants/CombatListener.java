/*
 * AngelEnchants - custom enchantments for Spigot / Paper
 * Copyright (c) 2026 AngelEnchants Team
 *
 * Licensed under the MIT License. See the LICENSE file in the project root.
 */

package com.angelenchants;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Weapon enchantments: Lightner, Stealer, Wisdom. */
public final class CombatListener implements Listener {

    private final AngelEnchants plugin;

    public CombatListener(AngelEnchants plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player) || !(event.getEntity() instanceof Player)) {
            return;
        }
        Player damager = (Player) event.getDamager();
        Player victim = (Player) event.getEntity();
        ItemStack hand = damager.getInventory().getItemInMainHand();
        if (plugin.enchants().has(hand, CustomEnchant.LIGHTNER)) {
            int ticks = plugin.getConfig().getInt("enchants.lightner.duration-ticks", 200);
            victim.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, ticks, 0));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity dead = event.getEntity();
        Player killer = dead.getKiller();
        if (killer == null) {
            return;
        }
        ItemStack hand = killer.getInventory().getItemInMainHand();

        if (!(dead instanceof Player)) {
            if (plugin.enchants().has(hand, CustomEnchant.WISDOM)) {
                double mult = plugin.getConfig().getDouble("enchants.wisdom.multiplier", 2.0);
                event.setDroppedExp((int) Math.round(event.getDroppedExp() * mult));
            }
            return;
        }

        if (plugin.economy() == null || !plugin.enchants().has(hand, CustomEnchant.STEALER)) {
            return;
        }
        Player victim = (Player) dead;
        double percent = plugin.getConfig().getDouble("enchants.stealer.percent", 10.0);
        double max = plugin.getConfig().getDouble("enchants.stealer.max-amount", 45000.0);
        double stolen = plugin.economy().steal(victim, killer, percent, max);
        if (stolen > 0) {
            String money = String.valueOf((long) stolen);
            killer.sendMessage(plugin.msg("stealer-killer", "%money%", money));
            victim.sendMessage(plugin.msg("stealer-victim", "%money%", money));
        }
    }
}
