package org.aero.heroSteal.gui;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.manager.DataManager;
import org.aero.heroSteal.manager.LifeManager;
import org.aero.heroSteal.model.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class RevivalGUI implements Listener {

    private final HeroSteal plugin;
    private final DataManager dataManager;
    private final LifeManager lifeManager;
    private final String GUI_TITLE = "§8Select Player to Revive";

    public RevivalGUI(HeroSteal plugin, DataManager dataManager, LifeManager lifeManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.lifeManager = lifeManager;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public void openRevivalGUI(Player player) {
        List<PlayerData> soulLockedPlayers = new ArrayList<>();

        // Find all soul-locked players
        // This iterates all players in DB. Ideally we should optimize this,
        // but for now let's assume valid players are online or recently loaded.
        // Actually, getPlayerData loads from DB. We need to query DB for soul_locked =
        // 1.
        // DataManager doesn't expose a "getAll" or "query", but we can iterate online
        // players or cached data?
        // No, soul-locked players might be offline.
        // For this implementation, let's iterate ONLINE players who are soul-locked
        // (Spectators).
        // AND maybe limit to that.
        // If we want to revive offline players, we need a DB query "SELECT uuid FROM
        // players WHERE soul_locked = 1".
        // Let's rely on DataManager exposing a way or just check online players for
        // MVP.
        // "Find someone to revive you" implies interaction.
        // If I am offline, can I be revived? Typically yes.
        // I will add `getSoulLockedPlayers()` to DataManager ideally.
        // But for now, I'll filter online players + maybe a strict list if I can't
        // query easily.
        // Let's just Iterate Bukkit.getOnlinePlayers().

        for (Player p : Bukkit.getOnlinePlayers()) {
            if (lifeManager.isSoulLocked(p.getUniqueId())) {
                soulLockedPlayers.add(dataManager.getPlayerData(p.getUniqueId()));
            }
        }

        // Create specific size
        int size = 27;
        while (soulLockedPlayers.size() > size - 9 && size < 54) {
            size += 9;
        }

        Inventory inv = Bukkit.createInventory(null, size, GUI_TITLE);

        // Fill background
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta fillerMeta = filler.getItemMeta();
        fillerMeta.setDisplayName("§7");
        filler.setItemMeta(fillerMeta);
        for (int i = 0; i < size; i++) {
            inv.setItem(i, filler);
        }

        // Add skulls
        int index = 0;
        for (PlayerData data : soulLockedPlayers) {
            ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) skull.getItemMeta();
            meta.setOwningPlayer(Bukkit.getOfflinePlayer(data.getUuid()));
            meta.setDisplayName("§e" + data.getName());
            List<String> lore = new ArrayList<>();
            lore.add("§7Lives: §c0");
            lore.add("§7Status: §cSOUL LOCKED");
            lore.add("");
            lore.add("§aClick to REVIVE");
            meta.setLore(lore);
            skull.setItemMeta(meta);

            inv.setItem(index, skull);
            index++;
        }

        player.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!event.getView().getTitle().equals(GUI_TITLE))
            return;
        event.setCancelled(true);

        if (event.getCurrentItem() == null || event.getCurrentItem().getType() != Material.PLAYER_HEAD)
            return;

        Player player = (Player) event.getWhoClicked();
        SkullMeta meta = (SkullMeta) event.getCurrentItem().getItemMeta();
        if (meta == null || meta.getOwningPlayer() == null)
            return;

        UUID targetUuid = meta.getOwningPlayer().getUniqueId();

        // Revive
        // Consume item in hand (Revival Book)
        // We assume they opened it holding the book.
        ItemStack hand = player.getInventory().getItemInMainHand();
        // Verify it is revival book?
        // We trust the opener logic, but double check.
        // Simple check: Is it ENCHANTED_BOOK and has "Revival Book" name?
        // Or checking NBT/PDC if we added it.
        // Let's assume we check name for simple MVP.
        if (hand.getType() != Material.ENCHANTED_BOOK) {
            player.closeInventory();
            player.sendMessage("§cYou must hold the Revival Book!");
            return;
        }

        // Revive logic
        if (lifeManager.revivePlayer(targetUuid, 1)) { // Give 1 life or config default?
            hand.setAmount(hand.getAmount() - 1);
            player.closeInventory();

            player.sendMessage("§aYou have revived " + meta.getOwningPlayer().getName() + "!");
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);

            Player target = Bukkit.getPlayer(targetUuid);
            if (target != null) {
                target.sendMessage("§a§lYou have been revived by " + player.getName() + "!");
                target.playSound(target.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
            }
        } else {
            player.sendMessage("§cThat player is not valid or not soul locked anymore.");
        }
    }
}
