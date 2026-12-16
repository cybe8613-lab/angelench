/*
 * AngelEnchants - custom enchantments for Spigot / Paper
 * Copyright (c) 2026 AngelEnchants Team
 *
 * Licensed under the MIT License. See the LICENSE file in the project root.
 */

package com.angelenchants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** /angelenchants give <enchant> <player> [amount] | list | reload */
public final class AngelCommand implements CommandExecutor, TabCompleter {

    private final AngelEnchants plugin;

    public AngelCommand(AngelEnchants plugin) {
        this.plugin = plugin;
    }

    private boolean allowed(CommandSender s) {
        return s.hasPermission("angelenchants.admin") || s.hasPermission("topkaEnchants.admin");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!allowed(sender)) {
            sender.sendMessage(plugin.msg("no-permission"));
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(plugin.msg("usage"));
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("reload")) {
            plugin.reload();
            sender.sendMessage(plugin.msg("reloaded"));
            return true;
        }
        if (sub.equals("list")) {
            sender.sendMessage(plugin.msg("list-header"));
            for (CustomEnchant ce : CustomEnchant.values()) {
                sender.sendMessage(plugin.color("&7 - &f" + ce.getId()));
            }
            return true;
        }

        // "/ae give <enchant> <player> [amount]" or the old style "/ae <enchant> <player>"
        int offset = sub.equals("give") ? 1 : 0;
        if (args.length < offset + 2) {
            sender.sendMessage(plugin.msg("usage"));
            return true;
        }
        CustomEnchant ce = CustomEnchant.byId(args[offset]);
        if (ce == null) {
            sender.sendMessage(plugin.msg("unknown-enchant"));
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[offset + 1]);
        if (target == null) {
            sender.sendMessage(plugin.msg("player-not-found"));
            return true;
        }
        int amount = 1;
        if (args.length > offset + 2) {
            try {
                amount = Math.max(1, Math.min(64, Integer.parseInt(args[offset + 2])));
            } catch (NumberFormatException e) {
                sender.sendMessage(plugin.msg("usage"));
                return true;
            }
        }
        for (int i = 0; i < amount; i++) {
            Map<Integer, ItemStack> left = target.getInventory().addItem(plugin.enchants().createBook(ce));
            for (ItemStack rest : left.values()) {
                target.getWorld().dropItemNaturally(target.getLocation(), rest);
            }
        }
        sender.sendMessage(plugin.msg("given", "%amount%", String.valueOf(amount),
                "%enchant%", ce.getId(), "%player%", target.getName()));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!allowed(sender)) {
            return Collections.emptyList();
        }
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            out.add("give");
            out.add("list");
            out.add("reload");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            for (CustomEnchant ce : CustomEnchant.values()) {
                out.add(ce.getId());
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                out.add(p.getName());
            }
        } else {
            return Collections.emptyList();
        }
        String last = args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> filtered = new ArrayList<>();
        for (String s : out) {
            if (s.toLowerCase(Locale.ROOT).startsWith(last)) {
                filtered.add(s);
            }
        }
        return filtered;
    }
          }
