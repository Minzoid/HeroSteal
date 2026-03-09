package org.aero.heroSteal.manager;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.model.Chapter;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Manages story chapters and progression
 */
public class StoryManager {

    private final HeroSteal plugin;
    private final DataManager dataManager;
    private final Map<String, Chapter> chapters;
    private Chapter currentChapter;

    public StoryManager(HeroSteal plugin, DataManager dataManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chapters = new HashMap<>();

        loadChapters();

        // Load current chapter from data
        String currentChapterId = dataManager.getCurrentChapter();
        this.currentChapter = chapters.getOrDefault(currentChapterId, chapters.get("chapter1"));

        if (currentChapter != null) {
            plugin.getLogger().info("Current chapter: " + currentChapter.getName());
        }
    }

    /**
     * Load all chapters from chapters.yml
     */
    public void loadChapters() {
        chapters.clear();

        File chaptersFile = new File(plugin.getDataFolder(), "chapters.yml");
        if (!chaptersFile.exists()) {
            plugin.saveResource("chapters.yml", false);
        }

        FileConfiguration config = YamlConfiguration.loadConfiguration(chaptersFile);

        if (!config.contains("chapters")) {
            plugin.getLogger().warning("No chapters found in chapters.yml!");
            return;
        }

        ConfigurationSection chaptersSection = config.getConfigurationSection("chapters");
        for (String chapterId : chaptersSection.getKeys(false)) {
            try {
                Chapter chapter = loadChapter(chapterId, chaptersSection.getConfigurationSection(chapterId));
                chapters.put(chapterId, chapter);
            } catch (Exception e) {
                plugin.getLogger().severe("Failed to load chapter '" + chapterId + "': " + e.getMessage());
                e.printStackTrace();
            }
        }

        plugin.getLogger().info("Loaded " + chapters.size() + " story chapters");
    }

    /**
     * Load a single chapter from configuration
     */
    private Chapter loadChapter(String id, ConfigurationSection section) {
        String name = section.getString("name", "Unknown Chapter");
        String description = section.getString("description", "");
        List<String> objectives = section.getStringList("objectives");
        List<String> availableTokens = section.getStringList("available-tokens");
        boolean revivesEnabled = section.getBoolean("revives-enabled", true);
        boolean tokenStealingEnabled = section.getBoolean("token-stealing-enabled", false);

        int unlockedAbilityTiers = section.getInt("unlocked-ability-tiers", 1);
        List<String> broadcastMessages = section.getStringList("broadcast-messages");
        List<String> worldEvents = section.getStringList("world-events");
        List<String> baseRewards = section.getStringList("base-rewards");
        String bossRaid = section.getString("boss-raid", null);

        // Load unlock requirements
        Map<String, String> unlockRequirements = new HashMap<>();
        if (section.contains("unlock-requirements")) {
            ConfigurationSection reqSection = section.getConfigurationSection("unlock-requirements");
            for (String key : reqSection.getKeys(false)) {
                unlockRequirements.put(key, reqSection.getString(key));
            }
        }

        return new Chapter(id, name, description, objectives, availableTokens,
                revivesEnabled, tokenStealingEnabled, unlockRequirements,
                unlockedAbilityTiers, broadcastMessages, worldEvents, baseRewards, bossRaid);
    }

    /**
     * Get a chapter by ID
     */
    public Chapter getChapter(String chapterId) {
        return chapters.get(chapterId);
    }

    /**
     * Get all chapters
     */
    public Collection<Chapter> getAllChapters() {
        return chapters.values();
    }

    /**
     * Get current chapter
     */
    public Chapter getCurrentChapter() {
        return currentChapter;
    }

    /**
     * Set current chapter (admin command)
     */
    public boolean setChapter(String chapterId) {
        Chapter newChapter = chapters.get(chapterId);
        if (newChapter == null) {
            return false;
        }

        this.currentChapter = newChapter;
        dataManager.setCurrentChapter(chapterId);

        // Broadcast chapter change
        announceChapterChange(newChapter);

        // Broadcast story messages sequentially
        if (!newChapter.getBroadcastMessages().isEmpty()) {
            new org.bukkit.scheduler.BukkitRunnable() {
                int index = 0;

                @Override
                public void run() {
                    if (index >= newChapter.getBroadcastMessages().size()) {
                        this.cancel();
                        return;
                    }
                    Bukkit.broadcastMessage(org.bukkit.ChatColor.translateAlternateColorCodes('&', newChapter.getBroadcastMessages().get(index)));
                    index++;
                }
            }.runTaskTimer(plugin, 40L, 80L); // Start after 2s, 4s interval
        }

        // Trigger world events
        if (!newChapter.getWorldEvents().isEmpty()) {
            for (String event : newChapter.getWorldEvents()) {
                switch (event.toUpperCase()) {
                    case "TIME_NIGHT":
                        Bukkit.getWorlds().forEach(w -> w.setTime(18000));
                        break;
                    case "TIME_DAY":
                        Bukkit.getWorlds().forEach(w -> w.setTime(1000));
                        break;
                    case "STORM":
                        Bukkit.getWorlds().forEach(w -> {
                            w.setStorm(true);
                            w.setWeatherDuration(6000);
                        });
                        break;
                    case "THUNDER":
                        Bukkit.getWorlds().forEach(w -> {
                            w.setStorm(true);
                            w.setThundering(true);
                        });
                        break;
                }
            }
        }

        // Give base rewards
        if (!newChapter.getBaseRewards().isEmpty()) {
            for (String rewardCmd : newChapter.getBaseRewards()) {
                Bukkit.getOnlinePlayers().forEach(player -> {
                    String cmd = rewardCmd.replace("%player%", player.getName());
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
                });
            }
        }

        // Trigger boss raid if available
        if (newChapter.getBossRaid() != null && !newChapter.getBossRaid().isEmpty()) {
            // Hook into BossManager
            if (plugin.getBossManager() != null) {
                plugin.getBossManager().spawnChapterBossRaid(newChapter.getBossRaid());
            } else {
                plugin.getLogger().warning("BossManager is not initialized, cannot spawn raid: " + newChapter.getBossRaid());
            }
        }

        return true;
    }

    /**
     * Announce chapter change to all players
     */
    private void announceChapterChange(Chapter chapter) {
        String title = plugin.getConfig().getString("story-system.messages.chapter-change-title", "§6§lNEW CHAPTER")
                .replace("%chapter%", chapter.getName());
        String subtitle = plugin.getConfig()
                .getString("story-system.messages.chapter-change-subtitle", "§e%description%")
                .replace("%description%", chapter.getDescription());

        Bukkit.getOnlinePlayers().forEach(player -> {
            player.sendTitle(title, subtitle, 20, 100, 20);
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);

            // Send chapter info
            player.sendMessage("§8§m                                                    ");
            player.sendMessage("§d§l" + chapter.getName());
            player.sendMessage("§7" + chapter.getDescription());
            player.sendMessage("");

            if (!chapter.getObjectives().isEmpty()) {
                player.sendMessage("§eObjectives:");
                for (String objective : chapter.getObjectives()) {
                    player.sendMessage("  §7• " + objective);
                }
            }

            player.sendMessage("§8§m                                                    ");
        });

        // Broadcast message
        String broadcastMsg = plugin.getConfig().getString("story-system.messages.chapter-change-broadcast",
                "§a§l[!] The story has progressed to: %chapter%").replace("%chapter%", chapter.getName());
        Bukkit.broadcastMessage(broadcastMsg);
    }

    /**
     * Check if revives are enabled in current chapter
     */
    public boolean areRevivesEnabled() {
        return currentChapter != null && currentChapter.isRevivesEnabled();
    }

    /**
     * Check if token stealing is enabled in current chapter
     */
    public boolean isTokenStealingEnabled() {
        return currentChapter != null && currentChapter.isTokenStealingEnabled();
    }

    /**
     * Check if a token is available in the current chapter
     */
    public boolean isTokenAvailable(String tokenId) {
        if (currentChapter == null) {
            return true; // If no chapter system, all tokens available
        }
        return currentChapter.isTokenAvailable(tokenId);
    }

    /**
     * Get chapter objectives
     */
    public List<String> getCurrentObjectives() {
        if (currentChapter == null) {
            return new ArrayList<>();
        }
        return currentChapter.getObjectives();
    }
}
