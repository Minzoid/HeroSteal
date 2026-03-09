package org.aero.heroSteal.ability.gojo;

import org.aero.heroSteal.HeroCharacter.AbilityType;
import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.ability.HeroAbility;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

/**
 * Gojo's Domain Expansion: Infinite Void Freezes and blinds all enemies within
 * 15-block radius for 10 seconds
 */
public class DomainExpansionAbility implements HeroAbility {

    @Override
    public void execute(Player player, HeroSteal plugin) {
        player.sendMessage("§5§lDomain Expansion: Infinite Void!");
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_RESPAWN_ANCHOR_SET_SPAWN, 1f, 0.5f);

        final Location center = player.getLocation();
        final int durationTicks = 200; // 10 seconds
        final double radius = 15.0;

        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= durationTicks) {
                    cancel();
                    return;
                }

                // Particle effects
                for (double i = 0; i < Math.PI * 2; i += Math.PI / 16) {
                    double x = Math.cos(i) * radius;
                    double z = Math.sin(i) * radius;
                    player.getWorld().spawnParticle(Particle.DUST, center.clone().add(x, 1, z), 1,
                            new Particle.DustOptions(Color.BLACK, 2));
                    player.getWorld().spawnParticle(Particle.DUST, center.clone().add(x, 5, z), 1,
                            new Particle.DustOptions(Color.PURPLE, 2));
                }

                // Apply effects to entities
                processEntities(player, center, radius);

                ticks++;
            }
        }.runTaskTimer(plugin, 0, 1);
    }

    private void processEntities(Player caster, Location center, double radius) {
        // Caster gets resistance
        caster.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 5, 255, false, false));

        // Apply debuffs to all entities in radius
        for (Entity e : center.getWorld().getNearbyEntities(center, radius, radius, radius)) {
            if (e instanceof LivingEntity && !e.getUniqueId().equals(caster.getUniqueId())) {
                LivingEntity victim = (LivingEntity) e;
                // Blindness and freeze
                victim.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20, 255, false, false));
                victim.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 20, 1, false, false));
                victim.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 20, 255, false, false));
                // Stop movement
                victim.setVelocity(new Vector(0, 0, 0));
            }
        }
    }

    @Override
    public String getName() {
        return "Domain Expansion: Infinite Void";
    }

    @Override
    public AbilityType getType() {
        return AbilityType.DOMAIN_EXPANSION;
    }
}
