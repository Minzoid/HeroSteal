package org.aero.heroSteal.ability.sukuna;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.HeroCharacter.AbilityType;
import org.aero.heroSteal.ability.HeroAbility;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Sukuna's Malevolent Shrine - Domain expansion with continuous slashing
 * 20-block radius, continuous damage for 8 seconds
 */
public class MalevolentShrineAbility implements HeroAbility {

    @Override
    public void execute(Player player, HeroSteal plugin) {
        player.sendMessage("§4§lDomain Expansion: Malevolent Shrine!");
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_BELL_RESONATE, 2f, 0.5f);

        final Location center = player.getLocation();
        final int durationTicks = 160; // 8 seconds
        final double radius = 20.0;
        final double damagePerTick = 0.5;

        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= durationTicks) {
                    cancel();
                    return;
                }

                // Red shrine particles
                for (double i = 0; i < Math.PI * 2; i += Math.PI / 12) {
                    double x = Math.cos(i) * radius;
                    double z = Math.sin(i) * radius;
                    player.getWorld().spawnParticle(Particle.DUST, center.clone().add(x, 0, z), 1,
                            new Particle.DustOptions(Color.fromRGB(139, 0, 0), 2.5f));
                    player.getWorld().spawnParticle(Particle.DUST, center.clone().add(x, 4, z), 1,
                            new Particle.DustOptions(Color.RED, 2.5f));
                }

                // Continuous slashing damage
                for (Entity e : center.getWorld().getNearbyEntities(center, radius, radius, radius)) {
                    if (e instanceof LivingEntity && !e.getUniqueId().equals(player.getUniqueId())) {
                        LivingEntity victim = (LivingEntity) e;
                        victim.damage(damagePerTick, player);

                        if (ticks % 5 == 0) { // Every 0.25s
                            victim.getWorld().spawnParticle(Particle.SWEEP_ATTACK, victim.getLocation().add(0, 1, 0),
                                    3);
                            victim.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR,
                                    victim.getLocation().add(0, 1, 0), 2);
                        }
                    }
                }

                ticks++;
            }
        }.runTaskTimer(plugin, 0, 1);
    }

    @Override
    public String getName() {
        return "Malevolent Shrine";
    }

    @Override
    public AbilityType getType() {
        return AbilityType.MALEVOLENT_SHRINE;
    }
}
