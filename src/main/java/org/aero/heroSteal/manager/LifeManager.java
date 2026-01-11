package org.aero.heroSteal.manager;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.gui.RevivalGUI;
import org.aero.heroSteal.model.HeroToken;
import org.aero.heroSteal.model.PlayerData;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.*;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Manages the life system and game scoreboard
 */
public class LifeManager implements Listener {

    private final HeroSteal plugin;
    private final DataManager dataManager;
    private final int startingLives;
    private final GameMode soulLockMode;
    private final boolean enableActionBar;
    private final boolean enableScoreboard;
    private final RevivalGUI revivalGUI;
    private final NamespacedKey revivalBookKey;

    // Animation frames for title
    private final String[] ANIMATED_TITLE = {
            "§d§lHeroSteal", "§5§lH§d§leroSteal", "§d§lH§5§le§d§lroSteal", "§d§lHe§5§lr§d§loSteal",
            "§d§lHer§5§lo§d§lSteal", "§d§lHero§5§lS§d§lteal", "§d§lHeroS§5§lt§d§leal", "§d§lHeroSt§5§le§d§lal",
            "§d§lHeroSte§5§la§d§ll", "§d§lHeroStea§5§ll", "§d§lHeroSteal", "§f§lHeroSteal", "§d§lHeroSteal"
    };
    private int animationIndex = 0;

    public LifeManager(HeroSteal plugin, DataManager dataManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.revivalBookKey = new NamespacedKey(plugin, "revival_book");

        this.startingLives = plugin.getConfig().getInt("life-system.starting-lives", 10);
        String modeStr = plugin.getConfig().getString("life-system.soul-lock-mode", "SPECTATOR");
        this.soulLockMode = GameMode.valueOf(modeStr.toUpperCase());
        this.enableActionBar = plugin.getConfig().getBoolean("life-system.display.action-bar", true);
        this.enableScoreboard = plugin.getConfig().getBoolean("life-system.display.scoreboard", true);

        this.revivalGUI = new RevivalGUI(plugin, dataManager, this);

        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        registerRecipes();

        // Start scoreboard updater task
        if (enableScoreboard) {
            startScoreboardTask();
        }
    }

    private void registerRecipes() {
        NamespacedKey heartKey = new NamespacedKey(plugin, "revive_heart");
        ItemStack heartItem = new ItemStack(Material.NETHER_STAR);
        ItemMeta heartMeta = heartItem.getItemMeta();
        heartMeta.setDisplayName("§c§lRevive Heart");
        heartMeta.setLore(Arrays.asList("§7Used to craft Revival Book", "§7§oThe essence of life..."));
        heartMeta.addEnchant(org.bukkit.enchantments.Enchantment.UNBREAKING, 1, true);
        heartMeta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
        heartItem.setItemMeta(heartMeta);

        ShapedRecipe heartRecipe = new ShapedRecipe(heartKey, heartItem);
        heartRecipe.shape("DAD", "ATA", "DAD");
        heartRecipe.setIngredient('D', Material.DIAMOND_BLOCK);
        heartRecipe.setIngredient('A', Material.GOLD_BLOCK);
        heartRecipe.setIngredient('T', Material.TOTEM_OF_UNDYING);

        try {
            plugin.getServer().addRecipe(heartRecipe);
        } catch (Exception ignored) {
        }

        ItemStack bookItem = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta bookMeta = bookItem.getItemMeta();
        bookMeta.setDisplayName("§6§lRevival Book");
        bookMeta.setLore(Arrays.asList("§eRight-click to revive a player", "§7Uses 1 life essence"));
        bookMeta.getPersistentDataContainer().set(revivalBookKey, org.bukkit.persistence.PersistentDataType.STRING,
                "true");
        bookItem.setItemMeta(bookMeta);

        ShapedRecipe bookRecipe = new ShapedRecipe(revivalBookKey, bookItem);
        bookRecipe.shape(" H ", " B ", "   ");
        bookRecipe.setIngredient('H', new org.bukkit.inventory.RecipeChoice.ExactChoice(heartItem));
        bookRecipe.setIngredient('B', Material.BOOK);

        try {
            plugin.getServer().addRecipe(bookRecipe);
        } catch (Exception ignored) {
        }
    }

    @EventHandler
    public void onPlayerInteract(org.bukkit.event.player.PlayerInteractEvent event) {
        if (event.getAction() == org.bukkit.event.block.Action.RIGHT_CLICK_AIR ||
                event.getAction() == org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) {

            ItemStack item = event.getItem();
            if (item != null && item.hasItemMeta() &&
                    item.getItemMeta().getPersistentDataContainer().has(revivalBookKey,
                            org.bukkit.persistence.PersistentDataType.STRING)) {
                revivalGUI.openRevivalGUI(event.getPlayer());
                event.setCancelled(true);
            }
        }
    }

    public void initializePlayer(UUID uuid) {
        var playerData = dataManager.getPlayerData(uuid);
        if (playerData.getFirstJoin() == 0) {
            playerData.setLives(startingLives);
            dataManager.savePlayerData(uuid, playerData);
        }
    }

    public int getLives(UUID uuid) {
        return dataManager.getPlayerData(uuid).getLives();
    }

    public void setLives(UUID uuid, int lives) {
        var playerData = dataManager.getPlayerData(uuid);
        playerData.setLives(lives);
        dataManager.savePlayerData(uuid, playerData);

        Player player = Bukkit.getPlayer(uuid);
        if (player != null) {
            updateDisplay(player); // Immediate update for action bar
            if (lives <= 0 && !playerData.isSoulLocked()) {
                applySoulLock(player);
            } else if (lives > 0 && playerData.isSoulLocked()) {
                removeSoulLock(player);
            }
        }
    }

    public void addLives(UUID uuid, int amount) {
        setLives(uuid, getLives(uuid) + amount);
    }

    public void removeLives(UUID uuid, int amount) {
        setLives(uuid, Math.max(0, getLives(uuid) - amount));
    }

    public boolean isSoulLocked(UUID uuid) {
        return dataManager.getPlayerData(uuid).isSoulLocked();
    }

    public void applySoulLock(Player player) {
        var playerData = dataManager.getPlayerData(player.getUniqueId());
        playerData.setSoulLocked(true);
        dataManager.savePlayerData(player.getUniqueId(), playerData);

        player.setGameMode(soulLockMode);

        String title = plugin.getConfig().getString("life-system.messages.soul-lock-title", "§c§lSOUL LOCKED");
        String subtitle = plugin.getConfig().getString("life-system.messages.soul-lock-subtitle",
                "§7You have no lives remaining");
        player.sendTitle(title, subtitle, 20, 100, 20);
        player.sendMessage(
                plugin.getConfig().getString("life-system.messages.soul-lock", "§c§l[!] You have been SOUL LOCKED!"));
        player.playSound(player.getLocation(), Sound.ENTITY_WITHER_SPAWN, 1.0f, 0.5f);

        if (plugin.getConfig().getBoolean("life-system.broadcast-soul-lock", true)) {
            Bukkit.broadcastMessage(plugin.getConfig()
                    .getString("life-system.messages.soul-lock-broadcast", "§c%player% has been SOUL LOCKED!")
                    .replace("%player%", player.getName()));
        }
    }

    private void removeSoulLock(Player player) {
        var playerData = dataManager.getPlayerData(player.getUniqueId());
        playerData.setSoulLocked(false);
        dataManager.savePlayerData(player.getUniqueId(), playerData);

        player.setGameMode(GameMode.SURVIVAL);

        String title = plugin.getConfig().getString("life-system.messages.revive-title", "§a§lREVIVED");
        String subtitle = plugin.getConfig().getString("life-system.messages.revive-subtitle",
                "§eYou have been given another chance");
        player.sendTitle(title, subtitle, 20, 60, 20);
        player.sendMessage(
                plugin.getConfig().getString("life-system.messages.revived", "§a§l[!] You have been REVIVED!")
                        .replace("%lives%", String.valueOf(playerData.getLives())));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
        player.spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 50, 0.5, 0.5, 0.5, 0.1);
    }

    public boolean revivePlayer(UUID uuid, int livesToGive) {
        var playerData = dataManager.getPlayerData(uuid);
        if (!playerData.isSoulLocked())
            return false;
        setLives(uuid, livesToGive);
        return true;
    }

    public void updateDisplay(Player player) {
        if (enableActionBar) {
            int lives = getLives(player.getUniqueId());
            String actionBar = plugin.getConfig().getString("life-system.display.format", "§c❤ Lives: %lives%")
                    .replace("%lives%", String.valueOf(lives));
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(actionBar));
        }
        // Scoreboard is handled by task
    }

    /**
     * Start the scoreboard updater task
     */
    private void startScoreboardTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                animationIndex = (animationIndex + 1) % ANIMATED_TITLE.length;
                for (Player player : Bukkit.getOnlinePlayers()) {
                    updateScoreboard(player);
                }
            }
        }.runTaskTimer(plugin, 0L, 10L); // Update every 10 ticks (0.5s)
    }

    /**
     * Update scoreboard with animations and teams
     */
    private void updateScoreboard(Player player) {
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (manager == null)
            return;

        Scoreboard scoreboard = player.getScoreboard();
        if (scoreboard == null || scoreboard.equals(manager.getMainScoreboard())) {
            scoreboard = manager.getNewScoreboard();
            player.setScoreboard(scoreboard);
        }

        Objective objective = scoreboard.getObjective("herosteal");
        if (objective == null) {
            objective = scoreboard.registerNewObjective("herosteal", "dummy", ANIMATED_TITLE[0]);
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        }

        // Update Title Animation
        objective.setDisplayName(ANIMATED_TITLE[animationIndex]);

        // Get Player Data
        PlayerData data = dataManager.getPlayerData(player.getUniqueId());
        String tokenName = "None";
        if (data.getActiveToken() != null && plugin.getTokenManager() != null) {
            HeroToken token = plugin.getTokenManager().getToken(data.getActiveToken());
            if (token != null)
                tokenName = token.getName();
        }

        String chapterName = "Prologue";
        if (plugin.getStoryManager() != null && plugin.getStoryManager().getCurrentChapter() != null) {
            chapterName = plugin.getStoryManager().getCurrentChapter().getName();
        }

        // Helper to update lines using Teams (flicker-free)
        updateScore(scoreboard, objective, 12, "§7" + new SimpleDateFormat("MM/dd/yy").format(new Date()), "");
        updateScore(scoreboard, objective, 11, "§1", ""); // Blank
        updateScore(scoreboard, objective, 10, "§fUser:", " §d" + player.getName());
        updateScore(scoreboard, objective, 9, "§2", ""); // Blank
        updateScore(scoreboard, objective, 8, "§fLives:", " §c❤ " + data.getLives());
        updateScore(scoreboard, objective, 7, "§fKills:", " §c⚔ " + data.getTotalKills());
        updateScore(scoreboard, objective, 6, "§3", ""); // Blank
        updateScore(scoreboard, objective, 5, "§fCharacter:", "");
        updateScore(scoreboard, objective, 4, "§e✦ " + tokenName, "");
        updateScore(scoreboard, objective, 3, "§4", ""); // Blank
        updateScore(scoreboard, objective, 2, "§fChapter:", " §b" + chapterName);
        updateScore(scoreboard, objective, 1, "§7play.herosteal.net", "");
    }

    private void updateScore(Scoreboard board, Objective obj, int score, String prefix, String suffix) {
        Team team = board.getTeam("line_" + score);
        if (team == null) {
            team = board.registerNewTeam("line_" + score);
            String entry = ChatColor.values()[score].toString(); // Unique color entry
            team.addEntry(entry);
            obj.getScore(entry).setScore(score);
        }
        team.setPrefix(prefix);
        team.setSuffix(suffix);
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (isSoulLocked(player.getUniqueId()))
            return;

        removeLives(player.getUniqueId(), 1);
        int newLives = getLives(player.getUniqueId());

        if (newLives > 0) {
            String deathMsg = plugin.getConfig()
                    .getString("life-system.messages.life-lost", "§c§l[!] You lost a life! Lives remaining: %lives%")
                    .replace("%lives%", String.valueOf(newLives));
            player.sendMessage(deathMsg);
        }

        // Update stats
        var playerData = dataManager.getPlayerData(player.getUniqueId());
        playerData.incrementDeaths();
        dataManager.savePlayerData(player.getUniqueId(), playerData);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        // Cleanup if needed, but scoreboard stays on player object
    }

    /**
     * Get starting lives for new players
     */
    public int getStartingLives() {
        return startingLives;
    }
}
