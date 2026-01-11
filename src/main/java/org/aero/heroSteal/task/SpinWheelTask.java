package org.aero.heroSteal.task;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.manager.TokenManager;
import org.aero.heroSteal.model.HeroToken;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class SpinWheelTask extends BukkitRunnable {

    private final HeroSteal plugin;
    private final Player player;
    private final TokenManager tokenManager;
    private final Inventory inventory;
    private final List<ItemStack> items;
    private final Random random = new Random();

    private int tick = 0;
    private int speed = 2; // Ticks between updates
    private int currentOffset = 0;

    public SpinWheelTask(HeroSteal plugin, Player player, TokenManager tokenManager) {
        this.plugin = plugin;
        this.player = player;
        this.tokenManager = tokenManager;
        this.inventory = Bukkit.createInventory(null, 27, "§8Selecting Hero..."); // 3 Rows
        this.items = new ArrayList<>();

        // Pre-fill items list with random tokens (weighted)
        // Generate enough items for the spin
        for (int i = 0; i < 50; i++) {
            HeroToken token = tokenManager.getRandomToken();
            if (token != null) {
                items.add(tokenManager.getTokenItem(token.getId()));
            }
        }

        // Setup GUI Borders
        ItemStack glass = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta meta = glass.getItemMeta();
        meta.setDisplayName(" ");
        glass.setItemMeta(meta);

        for (int i = 0; i < 27; i++) {
            inventory.setItem(i, glass);
        }

        // Pointer
        ItemStack pointer = new ItemStack(Material.HOPPER);
        ItemMeta ptrMeta = pointer.getItemMeta();
        ptrMeta.setDisplayName("§e§l▼ SELECTION ▼");
        pointer.setItemMeta(ptrMeta);
        inventory.setItem(4, pointer); // Top center

        // Open Inventory
        player.openInventory(inventory);
    }

    @Override
    public void run() {
        // Check if player is still online and has the inventory open
        if (!player.isOnline()) {
            cancel();
            return;
        }

        // Check if player closed the inventory
        if (player.getOpenInventory().getTopInventory() != inventory) {
            cancel();
            return;
        }

        tick++;

        // Update wheel (Middle Row: 9-17)
        // We simulate a "sliding" window over the `items` list
        // Center is index 13.
        // Let's just randomize slot 13 heavily? No, sliding is better.

        // Sliding Window Logic
        // We display 9 items from the list, starting at `currentOffset`
        // We increment `currentOffset`

        if (tick % speed == 0) {
            currentOffset++;

            // Reached end?
            if (currentOffset >= items.size() - 9) {
                currentOffset = 0; // Loop (shouldn't happen if we stop correctly)
            }

            // Update display
            for (int i = 0; i < 9; i++) {
                int itemIndex = (currentOffset + i) % items.size();
                inventory.setItem(9 + i, items.get(itemIndex));
            }

            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 2.0f);

            // Slowdown Logic
            if (tick > 20)
                speed = 3;
            if (tick > 40)
                speed = 5;
            if (tick > 60)
                speed = 8;
            if (tick > 80)
                speed = 12;

            if (tick > 100) {
                // Stop
                finish();
                cancel();
            }
        }
    }

    private void finish() {
        // Winner is in the center slot (index 13)
        // Which corresponds to the item at index (currentOffset + 4) in the list
        int winnerIndex = (currentOffset + 4) % items.size();
        ItemStack winnerItem = items.get(winnerIndex);

        // Flash effects
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);

        // Give Logic
        new BukkitRunnable() {
            @Override
            public void run() {
                player.closeInventory();

                // Extract token ID from PDC
                String tokenId = null;
                if (winnerItem != null && winnerItem.hasItemMeta()) {
                    org.bukkit.persistence.PersistentDataContainer pdc = winnerItem.getItemMeta()
                            .getPersistentDataContainer();
                    org.bukkit.NamespacedKey key = new org.bukkit.NamespacedKey(plugin, "hero_token_id");
                    if (pdc.has(key, org.bukkit.persistence.PersistentDataType.STRING)) {
                        tokenId = pdc.get(key, org.bukkit.persistence.PersistentDataType.STRING);
                    }
                }

                if (tokenId == null) {
                    plugin.getLogger().warning("Failed to extract token ID from winner item for " + player.getName());
                    player.sendMessage("§cAn error occurred with the spin wheel. Please contact an admin.");
                    return;
                }

                plugin.getLogger().info("Player " + player.getName() + " won token: " + tokenId);

                // Check if auto-activate is enabled
                boolean autoActivate = plugin.getConfig().getBoolean("player-join.spin-wheel.auto-activate", false);

                if (autoActivate) {
                    // Give ownership and activate immediately
                    tokenManager.giveToken(player.getUniqueId(), tokenId, "spin_wheel");
                    tokenManager.activateToken(player.getUniqueId(), tokenId);

                    player.sendTitle("§6§lYOU GOT:", winnerItem.getItemMeta().getDisplayName(), 10, 70, 20);
                    player.sendMessage(
                            "§aYou received and activated " + winnerItem.getItemMeta().getDisplayName() + "§a!");
                    player.sendMessage("§7Use §e/herosteal abilities §7to see your powers!");
                } else {
                    // Give physical item
                    player.getInventory().addItem(winnerItem);

                    player.sendTitle("§6§lYOU GOT:", winnerItem.getItemMeta().getDisplayName(), 10, 70, 20);
                    player.sendMessage("§aYou received " + winnerItem.getItemMeta().getDisplayName() + "§a!");
                    player.sendMessage("§7Right-click the token to equip your Hero!");
                }
            }
        }.runTaskLater(plugin, 20L);
    }
}
