package org.aero.heroSteal.manager;

import java.io.File;
import java.util.List;
import java.util.Optional;

import org.aero.heroSteal.HeroSteal;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

import io.lumine.mythic.api.mobs.MythicMob;
import io.lumine.mythic.bukkit.MythicBukkit;
import io.lumine.mythic.bukkit.events.MythicMobDeathEvent;
import io.lumine.mythic.core.mobs.ActiveMob;

public class BossManager implements Listener {

    private final HeroSteal plugin;
    private FileConfiguration bossConfig;
    private File bossFile;

    public BossManager(HeroSteal plugin) {
        this.plugin = plugin;
        createBossConfig();
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    private void createBossConfig() {
        bossFile = new File(plugin.getDataFolder(), "boss-rewards.yml");
        if (!bossFile.exists()) {
            bossFile.getParentFile().mkdirs();
            plugin.saveResource("boss-rewards.yml", false);
        }
        bossConfig = YamlConfiguration.loadConfiguration(bossFile);
    }

    public void reloadBossConfig() {
        bossConfig = YamlConfiguration.loadConfiguration(bossFile);
    }

    /**
     * Spawns a boss at a predefined location or the world spawn. Often called
     * when a chapter starts.
     *
     * @param internalName The internal name of the MythicMob
     */
    public void spawnChapterBossRaid(String internalName) {
        if (!Bukkit.getPluginManager().isPluginEnabled("MythicMobs")) {
            plugin.getLogger().warning("MythicMobs is not enabled, cannot spawn boss: " + internalName);
            return;
        }

        // Try reading spawn location from boss-rewards.yml -> raids.<internalName>.location
        Location spawnLoc = null;
        if (bossConfig.contains("raids." + internalName + ".location")) {
            ConfigurationSection locSec = bossConfig.getConfigurationSection("raids." + internalName + ".location");
            if (locSec != null) {
                World world = Bukkit.getWorld(locSec.getString("world", "world"));
                double x = locSec.getDouble("x", 0);
                double y = locSec.getDouble("y", 100);
                double z = locSec.getDouble("z", 0);
                if (world != null) {
                    spawnLoc = new Location(world, x, y, z);
                }
            }
        }

        // Fallback to primary world spawn point
        if (spawnLoc == null) {
            World defaultWorld = Bukkit.getWorlds().get(0);
            spawnLoc = defaultWorld.getSpawnLocation();
        }

        spawnBoss(internalName, spawnLoc);

        // Broadcast
        String bossDisplayName = bossConfig.getString("raids." + internalName + ".display-name", internalName);
        Bukkit.broadcastMessage("§c§l[BOSS RAID] §eThe boss §c" + bossDisplayName + " §ehas been spawned at §b"
                + spawnLoc.getBlockX() + ", " + spawnLoc.getBlockY() + ", " + spawnLoc.getBlockZ() + "§e!");
    }

    /**
     * Spawns a MythicMob at a specific location
     */
    public ActiveMob spawnBoss(String internalName, Location location) {
        if (!Bukkit.getPluginManager().isPluginEnabled("MythicMobs")) {
            return null;
        }

        Optional<MythicMob> mobOpt = MythicBukkit.inst().getMobManager().getMythicMob(internalName);
        if (mobOpt.isPresent()) {
            return mobOpt.get().spawn(io.lumine.mythic.bukkit.BukkitAdapter.adapt(location), 1);
        } else {
            plugin.getLogger().warning("Could not find MythicMob: " + internalName);
            return null;
        }
    }

    /**
     * Listen to MythicMob deaths for custom drops
     */
    @EventHandler
    public void onMythicMobDeath(MythicMobDeathEvent event) {
        ActiveMob mob = event.getMob();
        String internalName = mob.getType().getInternalName();

        if (bossConfig.contains("boss-drops." + internalName)) {
            ConfigurationSection drops = bossConfig.getConfigurationSection("boss-drops." + internalName);
            if (drops == null) {
                return;
            }

            Player killer = null;
            if (event.getKiller() instanceof Player) {
                killer = (Player) event.getKiller();
            }

            // Distribute token tokens
            List<String> tokenPool = drops.getStringList("tokens");
            if (!tokenPool.isEmpty() && killer != null) {
                // For simplicity, give a random token from the pool to the killer
                String tokenDrop = tokenPool.get(new java.util.Random().nextInt(tokenPool.size()));
                ItemStack item = plugin.getTokenManager().getTokenItem(tokenDrop);
                if (item != null) {
                    killer.getWorld().dropItemNaturally(event.getEntity().getLocation(), item);
                    killer.sendMessage("§a§l[!] §eThe boss dropped a Hero Token!");
                }
            }

            // Commands on death (e.g. give lives)
            List<String> commands = drops.getStringList("commands");
            if (killer != null) {
                for (String cmd : commands) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("%player%", killer.getName()));
                }
            }
        }
    }
}
