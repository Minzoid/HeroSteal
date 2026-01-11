package org.aero.heroSteal;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.*;

public class HeroCharacter {

    private final String name;
    private final String ability;
    private final String skinUrl;
    private final AbilityType abilityType;
    private final DifficultySettings difficulty;
    private final PlayerEffects playerEffects;

    public enum AbilityType {
        // Gojo Abilities
        DOMAIN_EXPANSION,
        LIMITLESS,
        HOLLOW_PURPLE,

        // Naruto Abilities
        RASENGAN,
        SHADOW_CLONES,
        SAGE_MODE,

        // Goku Abilities
        KAMEHAMEHA,
        INSTANT_TRANSMISSION,
        ULTRA_INSTINCT,

        // Sukuna Abilities
        CLEAVE,
        DISMANTLE,
        MALEVOLENT_SHRINE,

        // Luffy Abilities
        GUM_GUM_PISTOL,
        GEAR_SECOND,
        GEAR_FIFTH,

        // Legacy/Generic
        WIND_DASH,
        CUSTOM
    }

    public static class DifficultySettings {
        private final int zombieCount;
        private final int skeletonCount;
        private final int creeperCount;
        private final int spiderCount;
        private final int witchCount;
        private final double spawnRadius;
        private final int speedLevel;
        private final int resistanceLevel;

        public DifficultySettings(int zombieCount, int skeletonCount, int creeperCount,
                int spiderCount, int witchCount, double spawnRadius,
                int speedLevel, int resistanceLevel) {
            this.zombieCount = zombieCount;
            this.skeletonCount = skeletonCount;
            this.creeperCount = creeperCount;
            this.spiderCount = spiderCount;
            this.witchCount = witchCount;
            this.spawnRadius = spawnRadius;
            this.speedLevel = speedLevel;
            this.resistanceLevel = resistanceLevel;
        }

        public int getZombieCount() {
            return zombieCount;
        }

        public int getSkeletonCount() {
            return skeletonCount;
        }

        public int getCreeperCount() {
            return creeperCount;
        }

        public int getSpiderCount() {
            return spiderCount;
        }

        public int getWitchCount() {
            return witchCount;
        }

        public double getSpawnRadius() {
            return spawnRadius;
        }

        public int getSpeedLevel() {
            return speedLevel;
        }

        public int getResistanceLevel() {
            return resistanceLevel;
        }
    }

    public static class PlayerEffects {
        private final List<PotionEffect> potionEffects;
        private final double maxHealth;
        private final double attackDamage;
        private final double movementSpeed;

        public PlayerEffects(List<PotionEffect> potionEffects, double maxHealth,
                double attackDamage, double movementSpeed) {
            this.potionEffects = potionEffects != null ? potionEffects : new ArrayList<>();
            this.maxHealth = maxHealth;
            this.attackDamage = attackDamage;
            this.movementSpeed = movementSpeed;
        }

        public void apply(Player player) {
            // Apply potion effects
            for (PotionEffect effect : potionEffects) {
                player.addPotionEffect(effect);
            }

            // Apply attribute modifiers
            AttributeInstance healthAttr = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
            if (healthAttr != null && maxHealth > 0) {
                healthAttr.setBaseValue(maxHealth);
                // Heal player to new max health
                player.setHealth(Math.min(player.getHealth(), maxHealth));
            }

            AttributeInstance attackAttr = player.getAttribute(Attribute.GENERIC_ATTACK_DAMAGE);
            if (attackAttr != null && attackDamage > 0) {
                attackAttr.setBaseValue(attackDamage);
            }

            AttributeInstance speedAttr = player.getAttribute(Attribute.GENERIC_MOVEMENT_SPEED);
            if (speedAttr != null && movementSpeed > 0) {
                speedAttr.setBaseValue(movementSpeed);
            }
        }
    }

    public HeroCharacter(String name, String ability, String skinUrl, AbilityType abilityType,
            DifficultySettings difficulty, PlayerEffects playerEffects) {
        this.name = name;
        this.ability = ability;
        this.skinUrl = skinUrl;
        this.abilityType = abilityType;
        this.difficulty = difficulty;
        this.playerEffects = playerEffects;
    }

    public String getName() {
        return name;
    }

    public String getAbility() {
        return ability;
    }

    public String getSkinUrl() {
        return skinUrl;
    }

    public AbilityType getAbilityType() {
        return abilityType;
    }

    public DifficultySettings getDifficulty() {
        return difficulty;
    }

    public void applyAbility(Player player, HeroSteal plugin) {
        // Apply player effects first (potion effects, health, damage, speed)
        if (playerEffects != null) {
            playerEffects.apply(player);
        }

        // Then apply special ability
        switch (abilityType) {
            case RASENGAN:
                giveRasenganItem(player);
                break;
            case DOMAIN_EXPANSION:
                giveDomainItem(player);
                break;
            case KAMEHAMEHA:
                giveKamehamehaItem(player);
                break;
            case WIND_DASH:
                applyWindDash(player);
                break;
        }
    }

    private void giveRasenganItem(Player player) {
        ItemStack breezeRod = new ItemStack(Material.BREEZE_ROD);
        ItemMeta meta = breezeRod.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§b🌀 Rasengan Rod");
            breezeRod.setItemMeta(meta);
        }
        player.getInventory().addItem(breezeRod);
        player.sendMessage("§b✦ Right-click with the Rasengan Rod to fire Wind Charges!");
    }

    private void giveDomainItem(Player player) {
        ItemStack item = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§5🤞 Domain Expansion: Infinite Void");
            item.setItemMeta(meta);
        }
        player.getInventory().addItem(item);
        player.sendMessage("§5✦ Right-click to open your Domain!");
    }

    private void giveKamehamehaItem(Player player) {
        ItemStack blazeRod = new ItemStack(Material.BLAZE_ROD);
        ItemMeta meta = blazeRod.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§e⚡ Kamehameha Rod");
            blazeRod.setItemMeta(meta); // Apply the metadata back to the item
        }
        player.getInventory().addItem(blazeRod);
        player.sendMessage("§e✦ Left-click with the Blaze Rod to fire Kamehameha!");
    }

    private void applyWindDash(Player player) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 6000, 3, false, true));
        player.sendMessage("§b✦ Wind Dash activated! Speed IV applied!");
    }

    public static class KamehamehaListener implements Listener {

        private final Map<UUID, Long> cooldowns = new HashMap<>();
        private static final long COOLDOWN_MS = 10000; // 10 seconds

        @EventHandler
        public void onPlayerInteract(PlayerInteractEvent event) {
            if (event.getAction() == Action.LEFT_CLICK_AIR || event.getAction() == Action.LEFT_CLICK_BLOCK) {
                Player player = event.getPlayer();
                ItemStack item = player.getInventory().getItemInMainHand();

                if (item != null && item.getType() == Material.BLAZE_ROD &&
                        item.hasItemMeta() && item.getItemMeta().hasDisplayName() &&
                        item.getItemMeta().getDisplayName().contains("Kamehameha")) {

                    long now = System.currentTimeMillis();
                    if (cooldowns.containsKey(player.getUniqueId())) {
                        long lastUse = cooldowns.get(player.getUniqueId());
                        if (now - lastUse < COOLDOWN_MS) {
                            long remaining = (COOLDOWN_MS - (now - lastUse)) / 1000;
                            player.sendMessage("§cCooldown: " + remaining + "s remaining!");
                            return;
                        }
                    }

                    launchKamehameha(player);
                    cooldowns.put(player.getUniqueId(), now);
                }
            }
        }

        private void launchKamehameha(Player player) {
            Location eyeLoc = player.getEyeLocation();
            Vector direction = eyeLoc.getDirection().multiply(2);

            Fireball fireball = player.getWorld().spawn(eyeLoc.add(direction), Fireball.class);
            fireball.setDirection(direction);
            fireball.setYield(3F);
            fireball.setIsIncendiary(false);
            fireball.setShooter(player);

            player.getWorld().playSound(player.getLocation(), Sound.ENTITY_GHAST_SHOOT, 2.0F, 0.5F);
            player.sendMessage("§e⚡ KAMEHAMEHA!");
        }
    }

    public static class RasenganListener implements Listener {
        private final Map<UUID, Integer> shotsFired = new HashMap<>();
        private final Map<UUID, Long> cooldownExpiration = new HashMap<>();
        private static final long COOLDOWN_MS = 10000; // 10 seconds

        @EventHandler
        public void onPlayerInteract(PlayerInteractEvent event) {
            if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                Player player = event.getPlayer();
                ItemStack item = player.getInventory().getItemInMainHand();

                if (item != null && item.getType() == Material.BREEZE_ROD &&
                        item.hasItemMeta() && item.getItemMeta().hasDisplayName() &&
                        item.getItemMeta().getDisplayName().contains("Rasengan Rod")) {

                    event.setCancelled(true); // Prevent default usage if necessary
                    long now = System.currentTimeMillis();

                    // Check Cooldown
                    if (cooldownExpiration.containsKey(player.getUniqueId())) {
                        long expiration = cooldownExpiration.get(player.getUniqueId());
                        if (now < expiration) {
                            long remaining = (expiration - now) / 1000;
                            player.sendMessage("§cRasengan recharging: " + remaining + "s remaining!");
                            return;
                        } else {
                            // Cooldown expired
                            cooldownExpiration.remove(player.getUniqueId());
                            shotsFired.remove(player.getUniqueId());
                        }
                    }

                    // Fire logic
                    int shots = shotsFired.getOrDefault(player.getUniqueId(), 0);
                    if (shots < 5) {
                        launchRasengan(player);
                        shots++;
                        shotsFired.put(player.getUniqueId(), shots);

                        if (shots >= 5) {
                            cooldownExpiration.put(player.getUniqueId(), now + COOLDOWN_MS);
                            player.sendMessage("§cRasengan limit reached! Cooldown started.");
                        }
                    }
                }
            }
        }

        private void launchRasengan(Player player) {
            Location eyeLoc = player.getEyeLocation();
            Vector direction = eyeLoc.getDirection();

            WindCharge windCharge = player.getWorld().spawn(eyeLoc.add(direction), WindCharge.class);
            windCharge.setVelocity(direction.multiply(1.5));
            windCharge.setShooter(player);

            player.getWorld().playSound(player.getLocation(), Sound.ENTITY_BREEZE_SHOOT, 1.0F, 1.0F);
            player.sendMessage("§b🌀 RASENGAN!");
        }
    }

    public static class DomainExpansionListener implements Listener {
        private final Map<UUID, Long> cooldowns = new HashMap<>();
        private final HeroSteal plugin;

        public DomainExpansionListener(HeroSteal plugin) {
            this.plugin = plugin;
        }

        @EventHandler
        public void onUse(PlayerInteractEvent event) {
            if (event.getAction().name().contains("RIGHT_CLICK")) {
                Player player = event.getPlayer();
                ItemStack item = player.getInventory().getItemInMainHand();

                if (item != null && item.getType() == Material.NETHER_STAR &&
                        item.hasItemMeta() && item.getItemMeta().hasDisplayName() &&
                        item.getItemMeta().getDisplayName().contains("Domain Expansion")) {

                    long now = System.currentTimeMillis();
                    if (cooldowns.containsKey(player.getUniqueId())) {
                        long cd = cooldowns.get(player.getUniqueId());
                        if (now < cd) {
                            player.sendMessage("§cDomain Expansion on cooldown! " + (cd - now) / 1000 + "s");
                            return;
                        }
                    }

                    activateDomain(player);
                    cooldowns.put(player.getUniqueId(), now + 60000); // 60s cooldown
                }
            }
        }

        private void activateDomain(Player player) {
            player.sendMessage("§5§lDomain Expansion: Infinite Void!");
            player.getWorld().playSound(player.getLocation(), Sound.BLOCK_RESPAWN_ANCHOR_SET_SPAWN, 1f, 0.5f);

            final Location center = player.getLocation();
            final int durationTicks = 200; // 10 seconds

            new BukkitRunnable() {
                int ticks = 0;

                @Override
                public void run() {
                    if (ticks >= durationTicks) {
                        cancel();
                        return;
                    }

                    // Particles
                    for (double i = 0; i < Math.PI * 2; i += Math.PI / 16) {
                        double x = Math.cos(i) * 15;
                        double z = Math.sin(i) * 15;
                        player.getWorld().spawnParticle(Particle.DUST, center.clone().add(x, 1, z), 1,
                                new Particle.DustOptions(Color.BLACK, 2));
                        player.getWorld().spawnParticle(Particle.DUST, center.clone().add(x, 5, z), 1,
                                new Particle.DustOptions(Color.PURPLE, 2));
                    }

                    // Effects
                    processEntities(player, center);

                    ticks++;
                }
            }.runTaskTimer(plugin, 0, 1);
        }

        private void processEntities(Player caster, Location center) {
            // Caster buffs
            caster.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 5, 255, false, false));

            // Victim debuffs
            for (Entity e : center.getWorld().getNearbyEntities(center, 15, 15, 15)) {
                if (e instanceof LivingEntity && !e.getUniqueId().equals(caster.getUniqueId())) {
                    LivingEntity victim = (LivingEntity) e;
                    victim.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20, 255, false, false));
                    victim.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 20, 1, false, false));
                    victim.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 20, 255, false, false));
                    // Stop movement
                    victim.setVelocity(new Vector(0, 0, 0));
                }
            }
        }
    }

    // Load characters from config
    public static List<HeroCharacter> loadCharacters(org.bukkit.configuration.file.FileConfiguration config) {
        List<HeroCharacter> characters = new ArrayList<>();

        if (!config.contains("characters")) {
            return characters;
        }

        for (String key : config.getConfigurationSection("characters").getKeys(false)) {
            String path = "characters." + key + ".";

            try {
                String name = config.getString(path + "name", "Unknown Hero");
                String ability = config.getString(path + "ability", "Unknown Ability");
                String skinUrl = config.getString(path + "skin-url", "");
                String typeStr = config.getString(path + "ability-type", "RASENGAN");
                AbilityType type = AbilityType.valueOf(typeStr.toUpperCase());

                // Load Player Effects
                List<String> rawEffects = config.getStringList(path + "player-effects.potion-effects");
                List<PotionEffect> effects = new ArrayList<>();
                for (String effectStr : rawEffects) {
                    try {
                        String[] parts = effectStr.split(":");
                        PotionEffectType effectType = PotionEffectType.getByName(parts[0]);
                        int amplifier = Integer.parseInt(parts[1]);
                        int duration = Integer.parseInt(parts[2]);
                        if (effectType != null) {
                            effects.add(new PotionEffect(effectType, duration, amplifier));
                        }
                    } catch (Exception e) {
                        Bukkit.getLogger().warning("[HeroSteal] Invalid potion effect for " + key + ": " + effectStr);
                    }
                }

                double maxHealth = config.getDouble(path + "player-effects.max-health", 20.0);
                double attackDamage = config.getDouble(path + "player-effects.attack-damage", 1.0);
                double movementSpeed = config.getDouble(path + "player-effects.movement-speed", 0.1);

                PlayerEffects playerEffects = new PlayerEffects(effects, maxHealth, attackDamage, movementSpeed);

                // Load Difficulty
                int zombieCount = config.getInt(path + "difficulty.zombie-count", 0);
                int skeletonCount = config.getInt(path + "difficulty.skeleton-count", 0);
                int creeperCount = config.getInt(path + "difficulty.creeper-count", 0);
                int spiderCount = config.getInt(path + "difficulty.spider-count", 0);
                int witchCount = config.getInt(path + "difficulty.witch-count", 0);
                double spawnRadius = config.getDouble(path + "difficulty.spawn-radius", 10.0);
                int speedLevel = config.getInt(path + "difficulty.speed-level", 0);
                int resistanceLevel = config.getInt(path + "difficulty.resistance-level", 0);

                DifficultySettings difficulty = new DifficultySettings(
                        zombieCount, skeletonCount, creeperCount, spiderCount, witchCount,
                        spawnRadius, speedLevel, resistanceLevel);

                characters.add(new HeroCharacter(name, ability, skinUrl, type, difficulty, playerEffects));

            } catch (Exception e) {
                Bukkit.getLogger().severe("[HeroSteal] Error loading character '" + key + "': " + e.getMessage());
                e.printStackTrace();
            }
        }

        return characters;
    }
}