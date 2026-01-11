package org.aero.heroSteal.manager;

import org.aero.heroSteal.HeroSteal;

import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import net.skinsrestorer.api.SkinsRestorer;
import net.skinsrestorer.api.SkinsRestorerProvider;

import net.skinsrestorer.api.property.SkinVariant;

import java.util.*;

/**
 * Manages skin application using SkinsRestorer API
 */
public class SkinManager {

    private final HeroSteal plugin;
    private SkinsRestorer skinsRestorerApi;
    private final Map<UUID, String> originalSkins; // Cache original skin URLs

    public SkinManager(HeroSteal plugin) {
        this.plugin = plugin;
        this.originalSkins = new HashMap<>();

        try {
            this.skinsRestorerApi = SkinsRestorerProvider.get();
            plugin.getLogger().info("SkinsRestorer API initialized successfully");
        } catch (Exception e) {
            plugin.getLogger().severe("SkinsRestorer API not found! Skin features will not work.");
            plugin.getLogger().severe("Please install SkinsRestorer: https://skinsrestorer.net/");
        }
    }

    /**
     * Apply a skin to a player from URL
     */
    public void applySkin(Player player, String skinUrl) {
        if (skinsRestorerApi == null || skinUrl == null || skinUrl.isEmpty()) {
            return;
        }

        // Store original skin if not already stored
        if (!originalSkins.containsKey(player.getUniqueId())) {
            originalSkins.put(player.getUniqueId(), player.getName()); // Store player name for skin restoration
        }

        // Run asynchronously to avoid blocking main thread
        new BukkitRunnable() {
            @Override
            public void run() {
                try {
                    // Generate skin from URL via MineSkin API
                    var response = skinsRestorerApi.getMineSkinAPI()
                            .genSkin(skinUrl, SkinVariant.CLASSIC);

                    // Apply on main thread
                    new BukkitRunnable() {
                        @Override
                        public void run() {
                            try {
                                skinsRestorerApi.getSkinApplier(Player.class).applySkin(player, response.getProperty());
                                player.sendMessage(plugin.getConfig().getString("token-system.messages.skin-changed",
                                        "§aYour appearance has transformed!"));
                            } catch (Exception e) {
                                plugin.getLogger()
                                        .warning("Skin apply error for " + player.getName() + ": " + e.getMessage());
                            }
                        }
                    }.runTask(plugin);

                } catch (Exception e) {
                    player.sendMessage("§c[Warning] Skin change failed!");
                    plugin.getLogger().warning("Skin generation error for " + player.getName() + ": " + e.getMessage());
                }
            }
        }.runTaskAsynchronously(plugin);
    }

    /**
     * Restore player's original skin
     */
    public void restoreOriginalSkin(Player player) {
        if (skinsRestorerApi == null) {
            return;
        }

        String originalName = originalSkins.get(player.getUniqueId());
        if (originalName == null) {
            originalName = player.getName(); // Fallback to player name
        }

        final String skinName = originalName;

        new BukkitRunnable() {
            @Override
            public void run() {
                try {
                    // Get player's original skin by name
                    var skinDataResult = skinsRestorerApi.getSkinStorage()
                            .findOrCreateSkinData(skinName);

                    new BukkitRunnable() {
                        @Override
                        public void run() {
                            try {
                                if (skinDataResult != null && skinDataResult.isPresent()) {
                                    skinsRestorerApi.getSkinApplier(Player.class).applySkin(player,
                                            skinDataResult.get().getProperty());
                                }
                                player.sendMessage("§7Your original appearance has been restored");
                            } catch (Exception e) {
                                plugin.getLogger().warning(
                                        "Failed to restore skin for " + player.getName() + ": " + e.getMessage());
                            }
                        }
                    }.runTask(plugin);

                } catch (Exception e) {
                    plugin.getLogger()
                            .warning("Skin restoration error for " + player.getName() + ": " + e.getMessage());
                }
            }
        }.runTaskAsynchronously(plugin);
    }

    /**
     * Clear original skin cache for a player
     */
    public void clearCache(UUID uuid) {
        originalSkins.remove(uuid);
    }
}
