package org.aero.heroSteal.gui;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.manager.TokenManager;
import org.aero.heroSteal.model.HeroToken;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

public class SpinWheelGUI implements Listener {

    private final HeroSteal plugin;
    private final TokenManager tokenManager;
    private final List<UUID> spinningPlayers;
    private final String GUI_TITLE = "§8Spinning for Hero Token...";

    public SpinWheelGUI(HeroSteal plugin, TokenManager tokenManager) {
        this.plugin = plugin;
        this.tokenManager = tokenManager;
        this.spinningPlayers = new ArrayList<>();
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public void openSpinWheel(Player player) {
        if (spinningPlayers.contains(player.getUniqueId()))
            return;

        Inventory inv = Bukkit.createInventory(null, 27, GUI_TITLE);

        // Fill borders with glass pane
        ItemStack glass = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta meta = glass.getItemMeta();
        meta.setDisplayName("§7");
        glass.setItemMeta(meta);

        for (int i = 0; i < 27; i++) {
            inv.setItem(i, glass);
        }

        // Add pointer
        ItemStack pointer = new ItemStack(Material.HOPPER);
        ItemMeta pointerMeta = pointer.getItemMeta();
        pointerMeta.setDisplayName("§e⬇ Winning Token ⬇");
        pointer.setItemMeta(pointerMeta);
        inv.setItem(4, pointer);

        player.openInventory(inv);
        spinningPlayers.add(player.getUniqueId());

        startSpin(player, inv);
    }

    private void startSpin(Player player, Inventory inv) {
        // Collect all available tokens to spin
        List<HeroToken> tokens = new ArrayList<>(tokenManager.getAllTokens());
        if (tokens.isEmpty()) {
            player.sendMessage("§cNo tokens configured!");
            spinningPlayers.remove(player.getUniqueId());
            player.closeInventory();
            return;
        }

        new BukkitRunnable() {
            int ticks = 0;
            double speed = 2.0;

            @Override
            public void run() {
                if (!player.isOnline()) {
                    this.cancel();
                    spinningPlayers.remove(player.getUniqueId());
                    return;
                }

                // Spin logic: Shift items from right to left in the middle row (9-17)
                // Actually, let's just randomize slot 13 (middle) visually for simplicity
                // or create a scrolling effect. Let's do a scrolling effect.

                // Update items in slots 9-17
                for (int i = 9; i <= 17; i++) {
                    HeroToken randomToken = tokens.get(new Random().nextInt(tokens.size()));
                    inv.setItem(i, getTokenDisplayItem(randomToken));
                }

                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 2.0f);

                ticks++;

                // Slow down
                if (ticks > 20)
                    speed += 1;
                if (ticks > 40)
                    speed += 2;
                if (ticks > 50)
                    speed += 3;

                if (ticks > 60) {
                    this.cancel();
                    endSpin(player, inv);
                }
            }
        }.runTaskTimer(plugin, 0L, 2L); // Basic quick spin at first
    }

    // More complex scrolling logic typically requires rescheduling task with
    // variable delay.
    // For simplicity of this implementation, I'll stick to a fixed rate randomizer
    // that "settles".

    private void endSpin(Player player, Inventory inv) {
        // Pick winner
        HeroToken winner = tokenManager.getRandomToken(); // Use weighted random
        if (winner == null)
            winner = tokenManager.getAllTokens().iterator().next(); // Fallback

        // Set winner in middle
        inv.setItem(13, getTokenDisplayItem(winner));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);

        // Wait a biit then give
        HeroToken finalWinner = winner;
        new BukkitRunnable() {
            @Override
            public void run() {
                if (player.isOnline()) {
                    player.closeInventory();

                    // Give token
                    tokenManager.giveToken(player.getUniqueId(), finalWinner.getId(), "spin_wheel");

                    // Give physical item
                    ItemStack item = tokenManager.getTokenItem(finalWinner.getId());
                    if (player.getInventory().firstEmpty() != -1) {
                        player.getInventory().addItem(item);
                    } else {
                        player.getWorld().dropItem(player.getLocation(), item);
                    }

                    player.sendMessage("§aYou received the " + finalWinner.getName() + " Token!");
                }
                spinningPlayers.remove(player.getUniqueId());
            }
        }.runTaskLater(plugin, 40L); // 2 seconds delay
    }

    private ItemStack getTokenDisplayItem(HeroToken token) {
        ItemStack item = new ItemStack(Material.PAPER); // Or specific material
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§6" + token.getName());
        meta.setCustomModelData(token.getModelData());
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getView().getTitle().equals(GUI_TITLE)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getView().getTitle().equals(GUI_TITLE)) {
            if (spinningPlayers.contains(event.getPlayer().getUniqueId())) {
                // Prevent closing while spinning?
                // Or jusrt reopen.
                // For now, if they close early, we just cancel the spin in logic (handled by
                // isOnline check effectively,
                // but we might want to force reopen if it was essential).
                // Let's force reopen if strict.

                // Ideally we shouldn't force reopen to avoid loops if bugged,
                // but for "First Join" it is usually mandatory.
                // Let's leave it be, logic will clean up.
                // Actually, if they close, they might exploit not getting a bad token.
                // So we should pick a winner immediately if they close early?
                // Or just reopen.

                final Player p = (Player) event.getPlayer();
                new BukkitRunnable() {
                    @Override
                    public void run() {
                        if (spinningPlayers.contains(p.getUniqueId())) {
                            p.openInventory(event.getInventory());
                        }
                    }
                }.runTaskLater(plugin, 1L);
            }
        }
    }
}
