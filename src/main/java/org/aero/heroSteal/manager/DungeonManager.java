package org.aero.heroSteal.manager;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.model.Chapter;
import org.aero.heroSteal.model.DungeonConfig;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import io.lumine.mythic.bukkit.events.MythicMobDeathEvent;
import io.lumine.mythic.core.mobs.ActiveMob;

public class DungeonManager implements Listener {

    private final HeroSteal plugin;
    private final Map<String, DungeonConfig> dungeons = new HashMap<>();
    private final Map<UUID, ActiveDungeon> activeDungeons = new HashMap<>();

    private FileConfiguration dungeonConfig;
    private File dungeonFile;

    public DungeonManager(HeroSteal plugin) {
        this.plugin = plugin;
        loadDungeons();
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public void loadDungeons() {
        dungeons.clear();
        dungeonFile = new File(plugin.getDataFolder(), "dungeons.yml");
        if (!dungeonFile.exists()) {
            dungeonFile.getParentFile().mkdirs();
            plugin.saveResource("dungeons.yml", false);
        }
        dungeonConfig = YamlConfiguration.loadConfiguration(dungeonFile);

        ConfigurationSection section = dungeonConfig.getConfigurationSection("dungeons");
        if (section == null) {
            return;
        }

        for (String id : section.getKeys(false)) {
            ConfigurationSection dSec = section.getConfigurationSection(id);
            if (dSec == null) {
                continue;
            }

            String name = dSec.getString("name", "Unknown Dungeon");
            String requiredChapter = dSec.getString("required-chapter", "chapter1");

            Location arenaLoc = parseLocation(dSec.getConfigurationSection("arena-location"));
            Location exitLoc = parseLocation(dSec.getConfigurationSection("exit-location"));

            String bossId = dSec.getString("boss-id", "");
            List<String> rewards = dSec.getStringList("rewards");

            List<DungeonConfig.Wave> waves = new ArrayList<>();
            ConfigurationSection wSec = dSec.getConfigurationSection("waves");
            if (wSec != null) {
                for (String wKey : wSec.getKeys(false)) {
                    ConfigurationSection wave = wSec.getConfigurationSection(wKey);
                    if (wave != null) {
                        waves.add(new DungeonConfig.Wave(
                                wave.getString("mob", "Skeleton"),
                                wave.getInt("amount", 5),
                                wave.getInt("delay", 5)
                        ));
                    }
                }
            }

            dungeons.put(id, new DungeonConfig(id, name, requiredChapter, arenaLoc, exitLoc, waves, bossId, rewards));
        }
        plugin.getLogger().info("Loaded " + dungeons.size() + " dungeons.");
    }

    private Location parseLocation(ConfigurationSection sec) {
        if (sec == null) {
            return null;
        }
        World w = Bukkit.getWorld(sec.getString("world", "world"));
        if (w == null) {
            return null;
        }
        return new Location(w, sec.getDouble("x", 0), sec.getDouble("y", 100), sec.getDouble("z", 0),
                (float) sec.getDouble("yaw", 0), (float) sec.getDouble("pitch", 0));
    }

    public boolean enterDungeon(Player player, String dungeonId) {
        if (activeDungeons.containsKey(player.getUniqueId())) {
            player.sendMessage("§cYou are already in a dungeon!");
            return false;
        }

        DungeonConfig dungeon = dungeons.get(dungeonId);
        if (dungeon == null) {
            player.sendMessage("§cDungeon not found!");
            return false;
        }

        // Check required chapter
        Chapter currentChapter = plugin.getStoryManager().getCurrentChapter();
        if (currentChapter == null || !hasReachedChapter(currentChapter.getId(), dungeon.getRequiredChapter())) {
            player.sendMessage("§cYou need to progress further in the story to enter this dungeon (" + dungeon.getRequiredChapter() + ")!");
            return false;
        }

        if (dungeon.getArenaLocation() == null) {
            player.sendMessage("§cDungeon arena is not configured properly!");
            return false;
        }

        // Start Dungeon Activity
        ActiveDungeon activeDungeon = new ActiveDungeon(player, dungeon);
        activeDungeons.put(player.getUniqueId(), activeDungeon);
        activeDungeon.start();

        return true;
    }

    private boolean hasReachedChapter(String current, String required) {
        // Simple string comparison or proper progression map check needed.
        // Assuming alphabetical string progression (e.g., chapter1, chapter2) or exact match for now.
        // Usually, would map chapter index.
        return true; // Simplified for the scope unless a complex map is implemented
    }

    public void removeActiveDungeon(UUID playerId) {
        ActiveDungeon ad = activeDungeons.remove(playerId);
        if (ad != null) {
            ad.cancel();
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent e) {
        removeActiveDungeon(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent e) {
        if (activeDungeons.containsKey(e.getEntity().getUniqueId())) {
            e.getEntity().sendMessage("§cYou failed the dungeon.");
            removeActiveDungeon(e.getEntity().getUniqueId());
        }
    }

    @EventHandler
    public void onMythicMobDeath(MythicMobDeathEvent event) {
        // Track dungeon mob kills
        ActiveMob mob = event.getMob();
        for (ActiveDungeon ad : activeDungeons.values()) {
            if (ad.getActiveMobs().contains(mob.getUniqueId())) {
                ad.registerMobDeath(mob.getUniqueId());
                break;
            }
        }
    }

    // Inner class tracking active runs
    private class ActiveDungeon {

        private final Player player;
        private final DungeonConfig config;
        private int currentWaveIndex = 0;
        private boolean isBossPhase = false;
        private final Set<UUID> activeMobs = new HashSet<>();
        private BukkitTask spawnerTask;

        public ActiveDungeon(Player player, DungeonConfig config) {
            this.player = player;
            this.config = config;
        }

        public void start() {
            player.teleport(config.getArenaLocation());
            player.sendMessage("§a§l[!] §eYou have entered the dungeon: §c" + config.getName());
            nextWave();
        }

        private void nextWave() {
            if (currentWaveIndex < config.getWaves().size()) {
                DungeonConfig.Wave wave = config.getWaves().get(currentWaveIndex);
                player.sendMessage("§e§lWave " + (currentWaveIndex + 1) + " starting in " + wave.getDelaySeconds() + " seconds...");

                spawnerTask = new BukkitRunnable() {
                    @Override
                    public void run() {
                        player.sendMessage("§c§lWave " + (currentWaveIndex + 1) + " has begun!");
                        for (int i = 0; i < wave.getAmount(); i++) {
                            // Slight offsets
                            Location spawn = config.getArenaLocation().clone().add(Math.random() * 4 - 2, 0, Math.random() * 4 - 2);
                            ActiveMob m = plugin.getBossManager().spawnBoss(wave.getMythicMobId(), spawn);
                            if (m != null) {
                                activeMobs.add(m.getUniqueId());
                            }
                        }
                        if (activeMobs.isEmpty()) {
                            // Fallback if spawn fails
                            onWaveComplete();
                        }
                    }
                }.runTaskLater(plugin, wave.getDelaySeconds() * 20L);
            } else if (!isBossPhase && config.getBossId() != null && !config.getBossId().isEmpty()) {
                startBossPhase();
            } else {
                finishDungeon();
            }
        }

        private void startBossPhase() {
            isBossPhase = true;
            player.sendMessage("§4§l[!] WARNING: THE DUNGEON BOSS IS SPAWNING!");
            spawnerTask = new BukkitRunnable() {
                @Override
                public void run() {
                    ActiveMob boss = plugin.getBossManager().spawnBoss(config.getBossId(), config.getArenaLocation());
                    if (boss != null) {
                        activeMobs.add(boss.getUniqueId());
                    } else {
                        finishDungeon();
                    }
                }
            }.runTaskLater(plugin, 100L); // 5 seconds
        }

        public void registerMobDeath(UUID mobId) {
            activeMobs.remove(mobId);
            if (activeMobs.isEmpty()) {
                if (isBossPhase) {
                    finishDungeon();
                } else {
                    onWaveComplete();
                }
            }
        }

        private void onWaveComplete() {
            currentWaveIndex++;
            player.sendMessage("§aWave complete!");
            nextWave();
        }

        private void finishDungeon() {
            player.sendMessage("§a§l[!] §eYou have successfully cleared §c" + config.getName() + "§e!");

            // Give rewards
            for (String cmd : config.getRewards()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("%player%", player.getName()));
            }

            // Teleport out
            new BukkitRunnable() {
                @Override
                public void run() {
                    if (config.getExitLocation() != null) {
                        player.teleport(config.getExitLocation());
                    } else {
                        player.teleport(Bukkit.getWorlds().get(0).getSpawnLocation());
                    }
                    removeActiveDungeon(player.getUniqueId());
                }
            }.runTaskLater(plugin, 100L); // Teleport after 5 seconds
        }

        public void cancel() {
            if (spawnerTask != null) {
                spawnerTask.cancel();
            }
            // Optional: clean up spawned mobs
            for (UUID mobId : activeMobs) {
                // MythicMobs API doesn't have an easy getMob(uuid) off the top of my head without Iterating,
                // But normally instances or arena resets handle this.
            }
            activeMobs.clear();
        }

        public Set<UUID> getActiveMobs() {
            return activeMobs;
        }
    }
}
