package org.aero.heroSteal.listener;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.gui.SpinWheelGUI;
import org.aero.heroSteal.manager.*;
import org.aero.heroSteal.model.PlayerData;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Handles player join events - welcome messages, data loading, lore book
 */
public class PlayerJoinListener implements Listener {

    private final HeroSteal plugin;
    private final DataManager dataManager;
    private final LifeManager lifeManager;
    private final TokenManager tokenManager;
    private final SpinWheelGUI spinWheelGUI;

    public PlayerJoinListener(HeroSteal plugin, DataManager dataManager,
            LifeManager lifeManager, TokenManager tokenManager,
            SpinWheelGUI spinWheelGUI) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.lifeManager = lifeManager;
        this.tokenManager = tokenManager;
        this.spinWheelGUI = spinWheelGUI;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Load data asynchronously to ensure it's in cache
        // But since this event is sync, and getPlayerData is potentially blocking on DB
        // if not async loaded...
        // DataManager load is synchronous. Depending on DB speed this "might" lag
        // slightly on join but SQLite is local/fast.
        PlayerData data = dataManager.getPlayerData(player.getUniqueId());

        // Update name if changed
        if (!data.getName().equals(player.getName())) {
            data.setName(player.getName());
            dataManager.savePlayerData(player.getUniqueId(), data);
        }

        // Welcome titles
        // Welcome titles
        String serverName = plugin.getConfig().getString("settings.server-name", "Anime SMP");
        String title = plugin.getConfig().getString("player-join.welcome-title", "§d§lWelcome")
                .replace("%server_name%", serverName);
        String subtitle = plugin.getConfig().getString("player-join.welcome-subtitle", "§e" + serverName)
                .replace("%server_name%", serverName);
        player.sendTitle(title, subtitle, 10, 70, 20);

        // Check lives
        if (data.isSoulLocked()) {
            player.sendMessage(plugin.getConfig().getString("player-join.soul-locked-reminder",
                    "§c§lYou are SOUL LOCKED. Find someone to revive you!"));
            lifeManager.applySoulLock(player);
        } else {
            int lives = data.getLives();
            player.sendMessage(plugin.getConfig().getString("player-join.lives-reminder",
                    "§7You have §c%lives% lives").replace("%lives%", String.valueOf(lives)));
        }

        // Spin Wheel Check
        // If player has NO tokens, trigger spin wheel
        if (plugin.getConfig().getBoolean("player-join.spin-wheel.enabled", true)) {
            if (data.getOwnedTokens().isEmpty()) {
                // Delay slightly to ensure resource pack text/loading is done
                new BukkitRunnable() {
                    @Override
                    public void run() {
                        spinWheelGUI.openSpinWheel(player);
                    }
                }.runTaskLater(plugin, 40L);
            }
        }

        // Update last seen
        data.setLastSeen(System.currentTimeMillis());
        dataManager.savePlayerData(player.getUniqueId(), data);

        // Update life display
        lifeManager.updateDisplay(player);

        // Reapply active token effects if any
        if (data.getActiveToken() != null) {
            tokenManager.activateToken(player.getUniqueId(), data.getActiveToken());
        }
    }

    /**
     * Send welcome experience for new players
     */
    private void sendWelcomeExperience(Player player) {
        // Title
        String title = plugin.getConfig().getString("player-join.welcome-title", "§d§lWelcome to Anime SMP");
        String subtitle = plugin.getConfig().getString("player-join.welcome-subtitle", "§eYour story begins now");
        player.sendTitle(title, subtitle, 20, 80, 20);

        // Sound
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);

        // Particles
        player.spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.1);

        // Messages
        player.sendMessage("");
        player.sendMessage("§8§m                                                    ");
        String serverName = plugin.getConfig().getString("settings.server-name", "HeroSteal SMP");
        player.sendMessage("§d§l⚔ WELCOME TO " + serverName.toUpperCase() + " ⚔");
        player.sendMessage("");
        player.sendMessage("§7You have been granted §c10 lives§7.");
        player.sendMessage("§7When you lose all lives, you will be §csoul-locked§7.");
        player.sendMessage("§7Obtain §eHero Tokens§7 to unlock anime powers!");
        player.sendMessage("");
        player.sendMessage("§7Check your inventory for the §6Lore Book§7 to learn more about the game!");
        player.sendMessage("§8§m                                                    ");
        player.sendMessage("");
    }

    /**
     * Send regular join message
     */
    private void sendJoinMessage(Player player, PlayerData data) {
        int lives = data.getLives();
        boolean soulLocked = data.isSoulLocked();

        if (soulLocked) {
            player.sendMessage(plugin.getConfig().getString("player-join.soul-locked-reminder",
                    "§c§lYou are SOUL LOCKED. Find someone to revive you!"));
        } else {
            player.sendMessage(plugin.getConfig().getString("player-join.lives-reminder",
                    "§7You have §c%lives% lives §7remaining.").replace("%lives%", String.valueOf(lives)));
        }

        if (data.getActiveToken() != null) {
            player.sendMessage(plugin.getConfig().getString("player-join.token-reminder",
                    "§7Active token: §e%token%").replace("%token%", data.getActiveToken()));
        }
    }

    /**
     * Give lore book to new players
     */
    /**
     * Give lore book to new players
     */
    private void giveLoreBook(Player player) {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) book.getItemMeta();

        if (meta != null) {
            String serverName = plugin.getConfig().getString("settings.server-name", "Anime SMP");
            meta.setTitle(ChatColor.GOLD + serverName + " Guide");
            meta.setAuthor(ChatColor.DARK_PURPLE + "The Server");

            // Page 1: Welcome
            meta.addPage(
                    "§8§l┌─────────┐\n" +
                            "§d§l" + serverName + "\n" +
                            "§8§l└─────────┘\n\n" +
                            "§0Welcome to the HeroSteal SMP!\n\n" +
                            "§0In this world, you can wield the powers of legendary anime characters.\n\n" +
                            "§0You start with §c10 Lives§0.\n" +
                            "§0If you lose them all, you become §4Soul Locked§0.");

            // Page 2: Hero Tokens
            meta.addPage(
                    "§8§l┌─────────┐\n" +
                            "§e§lHero Tokens\n" +
                            "§8§l└─────────┘\n\n" +
                            "§0Hero Tokens are the source of your power.\n\n" +
                            "§0§lTo Activate:\n" +
                            "§01. Hold the Token Item.\n" +
                            "§02. §1Right-Click §0(no shift) to bind it.\n\n" +
                            "§0View tokens:\n" +
                            "§0/herosteal token list");

            // Page 3: Abilities
            meta.addPage(
                    "§8§l┌─────────┐\n" +
                            "§b§lUsing Abilities\n" +
                            "§8§l└─────────┘\n\n" +
                            "§0Use your §eToken Item§0:\n\n" +
                            "§1Left-Click\n" +
                            "§0✦ §dTier 1 Ability\n\n" +
                            "§1Right-Click\n" +
                            "§0✦ §dTier 2 Ability\n\n" +
                            "§1Shift + Right-Click\n" +
                            "§0✦ §dTier 3 Ability");

            // Page 4: Progression
            meta.addPage(
                    "§8§l┌─────────┐\n" +
                            "§6§lProgression\n" +
                            "§8§l└─────────┘\n\n" +
                            "§0Unlock higher tiers!\n\n" +
                            "§d§lTier 1\n§0Unlocked by default\n\n" +
                            "§d§lTier 2\n§05 Kills OR 1 Hour\n\n" +
                            "§d§lTier 3\n§015 Kills OR 5 Hours\n\n" +
                            "§0Check progress:\n§0/herosteal abilities");

            // Page 5: Life & Death
            meta.addPage(
                    "§8§l┌─────────┐\n" +
                            "§c§lLife & Death\n" +
                            "§8§l└─────────┘\n\n" +
                            "§0Death costs §c1 Life§0.\n\n" +
                            "§0At §c0 Lives§0, you are §4SOUL LOCKED§0 and cannot play.\n\n" +
                            "§0§lTo Revive:\n" +
                            "§0Craft a §6Revive Book§0 and use it on the soul-locked player.");

            // Page 6: Commands
            meta.addPage(
                    "§8§l┌─────────┐\n" +
                            "§9§lCommands\n" +
                            "§8§l└─────────┘\n\n" +
                            "§0/herosteal lives\n" +
                            "§7Check lives\n\n" +
                            "§0/herosteal token withdraw\n" +
                            "§7Unequip token\n\n" +
                            "§0/herosteal abilities\n" +
                            "§7View abilities");

            book.setItemMeta(meta);
        }

        player.getInventory().addItem(book);
        String serverName = plugin.getConfig().getString("settings.server-name", "Anime SMP");
        player.sendMessage("§a§l[!] §7You received the §6" + serverName + " Guide§7!");
    }
}
