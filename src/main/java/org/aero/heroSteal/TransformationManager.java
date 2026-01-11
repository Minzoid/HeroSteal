package org.aero.heroSteal;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

import net.skinsrestorer.api.SkinsRestorer;
import net.skinsrestorer.api.SkinsRestorerProvider;

import net.skinsrestorer.api.property.SkinVariant;

public class TransformationManager {

    private final HeroSteal plugin;
    private final List<HeroCharacter> availableCharacters;
    private final Map<UUID, ChallengeSession> activeSessions;
    private final int cycleDuration; // in ticks
    private final int totalCycles;
    private SkinsRestorer skinsRestorerApi;

    public TransformationManager(HeroSteal plugin) {
        this.plugin = plugin;
        this.availableCharacters = HeroCharacter.loadCharacters(plugin.getConfig());
        this.activeSessions = new HashMap<>();

        // Load settings from config
        this.cycleDuration = plugin.getConfig().getInt("settings.cycle-duration-minutes", 5) * 1200; // Convert to ticks
        this.totalCycles = plugin.getConfig().getInt("settings.total-cycles", 3);

        try {
            this.skinsRestorerApi = SkinsRestorerProvider.get();
        } catch (Exception e) {
            plugin.getLogger().severe("SkinsRestorer API not found! Skin features will not work.");
        }

        // Register Kamehameha listener
        plugin.getServer().getPluginManager().registerEvents(
                new HeroCharacter.KamehamehaListener(), plugin);
        plugin.getServer().getPluginManager().registerEvents(
                new HeroCharacter.RasenganListener(), plugin);
        plugin.getServer().getPluginManager().registerEvents(
                new HeroCharacter.DomainExpansionListener(plugin), plugin);

        plugin.getLogger().info("Loaded settings: " + totalCycles + " cycles of " +
                (cycleDuration / 1200) + " minutes each");
    }

    public void startChallenge(Player player) {
        if (activeSessions.containsKey(player.getUniqueId())) {
            player.sendMessage(plugin.getConfig().getString("messages.already-active",
                    "§cYou already have an active challenge!"));
            return;
        }

        ChallengeSession session = new ChallengeSession(player);
        activeSessions.put(player.getUniqueId(), session);
        session.start();
    }

    public void cleanup() {
        for (ChallengeSession session : activeSessions.values()) {
            session.cancel();
        }
        activeSessions.clear();
    }

    private class ChallengeSession {

        private final Player player;
        private final List<HeroCharacter> selectedCharacters;
        private int currentCycle = 0;
        private BukkitRunnable cycleTask;

        // BossBar fields
        private org.bukkit.boss.BossBar bossBar;
        private BukkitRunnable bossBarTask;
        private long nextSwitchTime; // Time in millis when the next switch happens

        public ChallengeSession(Player player) {
            this.player = player;
            this.selectedCharacters = selectRandomCharacters();
        }

        private List<HeroCharacter> selectRandomCharacters() {
            List<HeroCharacter> shuffled = new ArrayList<>(availableCharacters);
            Collections.shuffle(shuffled);
            return shuffled.subList(0, Math.min(totalCycles, shuffled.size()));
        }

        public void start() {
            // Initialize BossBar from config
            String title = plugin.getConfig().getString("settings.bossbar.title", "§d§lHeroSteal: %player%");
            title = title.replace("%player%", player.getName());

            String colorStr = plugin.getConfig().getString("settings.bossbar.color", "PURPLE");
            String styleStr = plugin.getConfig().getString("settings.bossbar.style", "SOLID");

            org.bukkit.boss.BarColor color = org.bukkit.boss.BarColor.PURPLE;
            org.bukkit.boss.BarStyle style = org.bukkit.boss.BarStyle.SOLID;

            try {
                color = org.bukkit.boss.BarColor.valueOf(colorStr);
            } catch (Exception ignored) {
            }
            try {
                style = org.bukkit.boss.BarStyle.valueOf(styleStr);
            } catch (Exception ignored) {
            }

            bossBar = Bukkit.createBossBar(title, color, style);
            bossBar.addPlayer(player);

            // Initial next switch time (now + cycleDuration in millis)
            nextSwitchTime = System.currentTimeMillis() + (cycleDuration * 50L);

            // Start the BossBar update task (runs every second)
            bossBarTask = new BukkitRunnable() {
                @Override
                public void run() {
                    updateBossBar();
                }
            };
            bossBarTask.runTaskTimer(plugin, 0L, 20L); // Update every second

            cycleTask = new BukkitRunnable() {
                @Override
                public void run() {
                    if (currentCycle >= totalCycles) {
                        endChallenge();
                        cancel();
                        return;
                    }

                    // Update next switch time for the NEXT cycle
                    if (currentCycle < totalCycles - 1) {
                        nextSwitchTime = System.currentTimeMillis() + (cycleDuration * 50L);
                    } else {
                        nextSwitchTime = 0; // Last cycle, no next switch
                    }

                    transformPlayer(selectedCharacters.get(currentCycle));
                    currentCycle++;
                }
            };

            // Run immediately, then every cycle duration
            cycleTask.runTaskTimer(plugin, 0L, cycleDuration);
        }

        private void updateBossBar() {
            if (cycleTask == null || cycleTask.isCancelled() || bossBar == null)
                return;

            if (currentCycle >= totalCycles) {
                bossBar.setTitle("§c§lChallenge Ending...");
                bossBar.setProgress(1.0);
                return;
            }

            long timeLeftMillis = nextSwitchTime - System.currentTimeMillis();
            if (timeLeftMillis < 0)
                timeLeftMillis = 0;

            long totalDurationMillis = cycleDuration * 50L;
            double progress = (double) timeLeftMillis / totalDurationMillis;

            // Clamp progress
            progress = Math.max(0.0, Math.min(1.0, progress));

            int secondsLeft = (int) (timeLeftMillis / 1000);
            String timeString = String.format("%02d:%02d", secondsLeft / 60, secondsLeft % 60);

            String title = plugin.getConfig().getString("settings.bossbar.title",
                    "§d§lHeroSteal: %player% §7- §eNext Ability: %time%");
            title = title.replace("%player%", player.getName()).replace("%time%", timeString);

            bossBar.setTitle(title);
            bossBar.setProgress(progress);
        }

        private void transformPlayer(HeroCharacter character) {
            // Step 1: Display Title
            String title = plugin.getConfig().getString("messages.ability-unlock", "§6§lNEW ABILITY UNLOCK");
            String subtitleTemplate = plugin.getConfig().getString("messages.ability-subtitle",
                    "§eCharacter: %character% | Ability: %ability%");
            String subtitle = subtitleTemplate
                    .replace("%character%", character.getName())
                    .replace("%ability%", character.getAbility());

            player.sendTitle(title, subtitle, 10, 70, 20);

            // Step 2: Particle Burst (5 seconds)
            new BukkitRunnable() {
                int ticks = 0;

                @Override
                public void run() {
                    if (ticks >= 100 || !player.isOnline()) {
                        cancel();
                        return;
                    }

                    Location loc = player.getLocation().add(0, 1, 0);
                    double angle = ticks * 0.3;
                    double radius = 1.5;

                    for (int i = 0; i < 3; i++) {
                        double x = radius * Math.cos(angle + (i * 2 * Math.PI / 3));
                        double z = radius * Math.sin(angle + (i * 2 * Math.PI / 3));

                        player.getWorld().spawnParticle(
                                Particle.FLAME,
                                loc.clone().add(x, Math.sin(ticks * 0.1) * 0.5, z),
                                1, 0, 0, 0, 0);
                    }

                    ticks++;
                }
            }.runTaskTimer(plugin, 0L, 1L);

            // Step 3: Change Skin (after 1 second)
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                changeSkin(player, character.getSkinUrl());
            }, 20L);

            // Step 4: Play Sound
            player.getWorld().playSound(
                    player.getLocation(),
                    Sound.ENTITY_LIGHTNING_BOLT_THUNDER,
                    1.0F,
                    1.0F);

            // Step 5: Apply Ability (after 5 seconds)
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                character.applyAbility(player, plugin);
                spawnMobAmbush(player, character);
            }, 100L);
        }

        private void changeSkin(Player player, String skinUrl) {
            if (skinsRestorerApi == null)
                return;

            // Run asynchronously to avoid blocking main thread
            new BukkitRunnable() {
                @Override
                public void run() {
                    try {
                        // Generates skin info effectively via MineSkin (blocking)
                        var response = skinsRestorerApi.getMineSkinAPI()
                                .genSkin(skinUrl, SkinVariant.CLASSIC);

                        // Schedule application on main thread
                        new BukkitRunnable() {
                            @Override
                            public void run() {
                                try {
                                    skinsRestorerApi.getSkinApplier(Player.class).applySkin(player,
                                            response.getProperty());
                                    player.sendMessage(plugin.getConfig().getString("messages.skin-transform",
                                            "§aYour appearance has transformed!"));
                                } catch (Exception e) {
                                    plugin.getLogger().warning("Skin apply error: " + e.getMessage());
                                }
                            }
                        }.runTask(plugin);

                    } catch (Exception e) {
                        player.sendMessage("§c[Warning] Skin change failed!");
                        plugin.getLogger().warning("Skin gen error: " + e.getMessage());
                    }
                }
            }.runTaskAsynchronously(plugin);
        }

        private void spawnMobAmbush(Player player, HeroCharacter character) {
            player.sendMessage(plugin.getConfig().getString("messages.ability-warning",
                    "§c§l[!] Ability Acquired... but the shadows have followed you!"));

            HeroCharacter.DifficultySettings difficulty = character.getDifficulty();
            Location loc = player.getLocation();
            World world = player.getWorld();
            double radius = difficulty.getSpawnRadius();

            // Spawn Zombies
            for (int i = 0; i < difficulty.getZombieCount(); i++) {
                Zombie zombie = (Zombie) world.spawnEntity(
                        loc.clone().add(
                                (Math.random() - 0.5) * radius * 2,
                                0,
                                (Math.random() - 0.5) * radius * 2),
                        EntityType.ZOMBIE);
                applyMobEffects(zombie, difficulty, player);
            }

            // Spawn Skeletons
            for (int i = 0; i < difficulty.getSkeletonCount(); i++) {
                Skeleton skeleton = (Skeleton) world.spawnEntity(
                        loc.clone().add(
                                (Math.random() - 0.5) * radius * 2,
                                0,
                                (Math.random() - 0.5) * radius * 2),
                        EntityType.SKELETON);
                applyMobEffects(skeleton, difficulty, player);
            }

            // Spawn Creepers
            for (int i = 0; i < difficulty.getCreeperCount(); i++) {
                Creeper creeper = (Creeper) world.spawnEntity(
                        loc.clone().add(
                                (Math.random() - 0.5) * radius * 2,
                                0,
                                (Math.random() - 0.5) * radius * 2),
                        EntityType.CREEPER);
                applyMobEffects(creeper, difficulty, player);
            }

            // Spawn Spiders
            for (int i = 0; i < difficulty.getSpiderCount(); i++) {
                Spider spider = (Spider) world.spawnEntity(
                        loc.clone().add(
                                (Math.random() - 0.5) * radius * 2,
                                0,
                                (Math.random() - 0.5) * radius * 2),
                        EntityType.SPIDER);
                applyMobEffects(spider, difficulty, player);
            }

            // Spawn Witches
            for (int i = 0; i < difficulty.getWitchCount(); i++) {
                Witch witch = (Witch) world.spawnEntity(
                        loc.clone().add(
                                (Math.random() - 0.5) * radius * 2,
                                0,
                                (Math.random() - 0.5) * radius * 2),
                        EntityType.WITCH);
                applyMobEffects(witch, difficulty, player);
            }

            world.playSound(loc, Sound.ENTITY_WITHER_SPAWN, 1.5F, 0.8F);
        }

        private void applyMobEffects(Monster mob, HeroCharacter.DifficultySettings difficulty, Player player) {
            if (difficulty.getSpeedLevel() > 0) {
                mob.addPotionEffect(new PotionEffect(
                        PotionEffectType.SPEED,
                        999999,
                        difficulty.getSpeedLevel() - 1));
            }

            if (difficulty.getResistanceLevel() > 0) {
                mob.addPotionEffect(new PotionEffect(
                        PotionEffectType.RESISTANCE,
                        999999,
                        difficulty.getResistanceLevel() - 1));
            }

            mob.setTarget(player);
        }

        private void endChallenge() {
            String title = plugin.getConfig().getString("messages.challenge-end-title", "§c§lCHALLENGE COMPLETE");
            String subtitle = plugin.getConfig().getString("messages.challenge-end-subtitle", "§eAll abilities reset");
            String endMsg = plugin.getConfig().getString("messages.challenge-end",
                    "§a§l✦ The Shifting Hero Challenge has ended!");
            player.sendTitle(title, subtitle, 10, 70, 20);
            player.sendMessage(endMsg);

            // Clear all potion effects
            for (PotionEffect effect : player.getActivePotionEffects()) {
                player.removePotionEffect(effect.getType());
            }

            // Reset player attributes to default
            resetPlayerAttributes(player);

            // Clear inventory of ability items
            player.getInventory().remove(Material.BLAZE_ROD);

            if (bossBar != null) {
                bossBar.removeAll();
            }

            activeSessions.remove(player.getUniqueId());
        }

        private void resetPlayerAttributes(Player player) {
            // Reset max health to default (20.0)
            AttributeInstance healthAttr = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
            if (healthAttr != null) {
                healthAttr.setBaseValue(20.0);
                player.setHealth(Math.min(player.getHealth(), 20.0));
            }

            // Reset attack damage to default (1.0)
            AttributeInstance attackAttr = player.getAttribute(Attribute.GENERIC_ATTACK_DAMAGE);
            if (attackAttr != null) {
                attackAttr.setBaseValue(1.0);
            }

            // Reset movement speed to default (0.1)
            AttributeInstance speedAttr = player.getAttribute(Attribute.GENERIC_MOVEMENT_SPEED);
            if (speedAttr != null) {
                speedAttr.setBaseValue(0.1);
            }
        }

        public void cancel() {
            if (cycleTask != null) {
                cycleTask.cancel();
            }
            if (bossBarTask != null) {
                bossBarTask.cancel();
            }
            if (bossBar != null) {
                bossBar.removeAll();
                bossBar = null;
            }
        }
    }
}

// CLASS 3 OF 3 COMPLETE - ERRORS FIXED
// - Fixed method call from getDifficulty() to character.getDifficulty()
// - All HeroCharacter.DifficultySettings methods now accessible
// - Properly integrated with player effects system