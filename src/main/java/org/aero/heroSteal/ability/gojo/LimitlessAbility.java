package org.aero.heroSteal.ability.gojo;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.HeroCharacter.AbilityType;
import org.aero.heroSteal.ability.HeroAbility;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

/**
 * Gojo's Limitless - Creates protective infinity barrier
 * Deflects projectiles and knocks back nearby enemies
 */
public class LimitlessAbility implements HeroAbility {

    @Override
    public void execute(Player player, HeroSteal plugin) {
        player.sendMessage("§b§lInfinity: Limitless Activated!");
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.5f);

        final int durationTicks = 600; // 30 seconds
        final double barrierRadius = 3.0;

        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= durationTicks || !player.isOnline()) {
                    if (player.isOnline()) {
                        player.sendMessage("§7Limitless deactivated");
                    }
                    cancel();
                    return;
                }

                Location loc = player.getLocation();

                // Particle barrier
                if (ticks % 10 == 0) { // Every 0.5s
                    for (double angle = 0; angle < Math.PI * 2; angle += Math.PI / 8) {
                        double x = Math.cos(angle) * barrierRadius;
                        double z = Math.sin(angle) * barrierRadius;
                        player.getWorld().spawnParticle(Particle.END_ROD,
                                loc.clone().add(x, 1, z), 1, 0, 0, 0, 0);
                    }
                }

                // Deflect nearby entities
                for (Entity e : loc.getWorld().getNearbyEntities(loc, barrierRadius, barrierRadius, barrierRadius)) {
                    if (e instanceof LivingEntity && !e.getUniqueId().equals(player.getUniqueId())) {
                        // Knockback
                        Vector direction = e.getLocation().toVector().subtract(loc.toVector()).normalize();
                        e.setVelocity(direction.multiply(1.2).setY(0.3));
                        e.getWorld().spawnParticle(Particle.CRIT, e.getLocation(), 5);
                    }
                    // Deflect projectiles
                    if (e instanceof Projectile) {
                        Projectile proj = (Projectile) e;
                        if (proj.getShooter() != player) {
                            Vector direction = proj.getVelocity().multiply(-1);
                            proj.setVelocity(direction);
                            proj.setShooter(player);
                        }
                    }
                }

                ticks++;
            }
        }.runTaskTimer(plugin, 0, 1);
    }

    @Override
    public String getName() {
        return "Limitless";
    }

    @Override
    public AbilityType getType() {
        return AbilityType.LIMITLESS;
    }
}
