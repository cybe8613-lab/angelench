/*
 * AngelEnchants - custom enchantments for Spigot / Paper
 * Copyright (c) 2026 AngelEnchants Team
 *
 * Licensed under the MIT License. See the LICENSE file in the project root.
 */

package com.angelenchants;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Bed;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.block.data.type.TrapDoor;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

/**
 * One pipeline for all block enchantments, so they can be freely combined:
 * Drill / Woodcutter decide WHICH blocks break, Telepathy / AutoSmelt decide WHAT happens to the drops.
 */
public final class BlockListener implements Listener {

    private final AngelEnchants plugin;
    /** Players whose break is currently being processed (prevents recursion from our own events). */
    private final Set<UUID> busy = new HashSet<>();

    public BlockListener(AngelEnchants plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (busy.contains(player.getUniqueId())) {
            return;
        }
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand == null || hand.getType() == Material.AIR || !hand.hasItemMeta()) {
            return;
        }
        Set<CustomEnchant> ench = plugin.enchants().read(hand);
        boolean drill = ench.contains(CustomEnchant.DRILL);
        boolean wood = ench.contains(CustomEnchant.WOODCUTTER);
        boolean tele = ench.contains(CustomEnchant.TELEPATHY);
        boolean smelt = ench.contains(CustomEnchant.AUTO_SMELT);
        if (!drill && !wood && !tele && !smelt) {
            return;
        }

        Block origin = event.getBlock();
        for (String world : plugin.getConfig().getStringList("settings.disabled-worlds")) {
            if (origin.getWorld().getName().equalsIgnoreCase(world)) {
                return;
            }
        }

        boolean manual = tele || smelt;
        boolean originSpecial = isSpecial(origin);

        if (tele && isShulker(origin.getType()) && plugin.getConfig().getBoolean("enchants.telepathy.block-shulkers", true)) {
            player.sendMessage(plugin.msg("shulker-blocked"));
            event.setCancelled(true);
            return;
        }

        // Collect extra blocks.
        Set<Block> extras = new LinkedHashSet<>();
        if (drill) {
            addCube(origin, extras);
        }
        if (wood && isLog(origin.getType())) {
            addTree(origin, extras);
        }
        extras.remove(origin);
        int max = Math.max(1, plugin.getConfig().getInt("settings.max-blocks-per-break", 400));
        List<Block> targets = new ArrayList<>(extras);
        if (targets.size() > max) {
            targets = targets.subList(0, max);
        }

        busy.add(player.getUniqueId());
        try {
            // The block that was actually broken.
            if (manual && !originSpecial) {
                event.setDropItems(false);
                Collection<ItemStack> drops = origin.getDrops(hand, player);
                deliver(player, origin.getLocation(), smelt ? plugin.smelts().smelt(drops) : drops, tele);
            }

            // Everything else.
            for (Block b : targets) {
                Material type = b.getType();
                if (type == Material.AIR || b.isLiquid() || type.getHardness() < 0) {
                    continue;
                }
                BlockBreakEvent fake = new BlockBreakEvent(b, player);
                Bukkit.getPluginManager().callEvent(fake); // lets WorldGuard & co. veto it
                if (fake.isCancelled()) {
                    continue;
                }
                if (manual && !isSpecial(b)) {
                    Collection<ItemStack> drops = fake.isDropItems() ? b.getDrops(hand, player) : Collections.<ItemStack>emptyList();
                    Location loc = b.getLocation();
                    b.setType(Material.AIR);
                    deliver(player, loc, smelt ? plugin.smelts().smelt(drops) : drops, tele);
                    giveExp(player, loc, fake.getExpToDrop(), tele);
                } else if (fake.isDropItems()) {
                    b.breakNaturally(hand);
                } else {
                    b.setType(Material.AIR);
                }
            }
        } finally {
            busy.remove(player.getUniqueId());
        }
    }

    private void deliver(Player player, Location at, Collection<ItemStack> items, boolean toInventory) {
        for (ItemStack item : items) {
            if (item == null || item.getType() == Material.AIR) {
                continue;
            }
            if (toInventory) {
                Map<Integer, ItemStack> left = player.getInventory().addItem(item.clone());
                for (ItemStack rest : left.values()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), rest);
                }
            } else {
                at.getWorld().dropItemNaturally(at.clone().add(0.5, 0.5, 0.5), item.clone());
            }
        }
    }

    private void giveExp(Player player, Location at, int exp, boolean direct) {
        if (exp <= 0) {
            return;
        }
        if (direct) {
            player.giveExp(exp);
        } else {
            ExperienceOrb orb = at.getWorld().spawn(at.clone().add(0.5, 0.5, 0.5), ExperienceOrb.class);
            orb.setExperience(exp);
        }
    }

    private void addCube(Block origin, Set<Block> out) {
        int r = Math.max(1, plugin.getConfig().getInt("enchants.drill.radius", 1));
        for (int x = -r; x <= r; x++) {
            for (int y = -r; y <= r; y++) {
                for (int z = -r; z <= r; z++) {
                    if (x != 0 || y != 0 || z != 0) {
                        out.add(origin.getRelative(x, y, z));
                    }
                }
            }
        }
    }

    private void addTree(Block origin, Set<Block> out) {
        int limit = Math.max(1, plugin.getConfig().getInt("enchants.woodcutter.max-logs", 300));
        Set<Block> seen = new HashSet<>();
        Deque<Block> queue = new ArrayDeque<>();
        seen.add(origin);
        queue.add(origin);
        int found = 0;
        while (!queue.isEmpty() && found < limit) {
            Block cur = queue.poll();
            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        if (x == 0 && y == 0 && z == 0) {
                            continue;
                        }
                        Block n = cur.getRelative(x, y, z);
                        if (seen.add(n) && isLog(n.getType())) {
                            out.add(n);
                            queue.add(n);
                            found++;
                        }
                    }
                }
            }
        }
    }

    private static boolean isLog(Material m) {
        String n = m.name();
        return n.endsWith("_LOG") || n.equals("CRIMSON_STEM") || n.equals("WARPED_STEM");
    }

    private static boolean isShulker(Material m) {
        return m.name().endsWith("SHULKER_BOX");
    }

    /** Blocks whose vanilla break logic is too special to replace by hand (containers, doors, tall plants, beds). */
    private static boolean isSpecial(Block b) {
        if (isShulker(b.getType())) {
            return true;
        }
        BlockData data = b.getBlockData();
        if (data instanceof Bed) {
            return true;
        }
        if (data instanceof Bisected && !(data instanceof Stairs) && !(data instanceof TrapDoor)) {
            return true;
        }
        return b.getState() instanceof Container;
    }
}
