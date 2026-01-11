package org.aero.heroSteal.ability.sukuna;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.HeroCharacter.AbilityType;
import org.aero.heroSteal.ability.HeroAbility;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

/**
 * Sukuna's Dismantle - Rapid slashing attacks
 * 5 quick slashes dealing 4 HP each
 */
public class DismantleAbility implements HeroAbility {

    @Override
    public void execute(Player player, HeroSteal plugin) {
        player.sendMessage("§4§lDismantle!");
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_TRIDENT_RETURN, 2f, 0.5f);

        final double damage = 4.0;
        final int slashes = 5;

        new BukkitRunnable() {
            int count = 0;

            @Override
            public void run() {
                if (count >= slashes || !player.isOnline()) {
                    cancel();
                    return;
                }

                Location eyeLoc = player.getEyeLocation();
                Vector direction = eyeLoc.getDirection();

                // Find targets in front
                for (Entity e : player.getWorld().getNearbyEntities(eyeLoc, 4, 4, 4)) {
                    if (e instanceof LivingEntity && !e.getUniqueId().equals(player.getUniqueId())) {
                        Vector toEntity = e.getLocation().toVector().subtract(player.getLocation().toVector())
                                .normalize();
                        double angle = direction.angle(toEntity);

                        if (angle < Math.toRadians(40)) {
                            LivingEntity target = (LivingEntity) e;
                            target.damage(damage, player);
                            target.getWorld().spawnParticle(Particle.SWEEP_ATTACK, target.getLocation().add(0, 1, 0),
                                    2);
                        }
                    }
                }

                // Red slash effect
                for (double i = 0; i < 4; i += 0.3) {
                    Location particleLoc = eyeLoc.clone().add(direction.clone().multiply(i));
                    player.getWorld().spawnParticle(Particle.DUST, particleLoc, 1,
                            new Particle.DustOptions(Color.fromRGB(139, 0, 0), 1));
                }

                player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 1.2f);
                count++;
            }
        }.runTaskTimer(plugin, 0, 3); // 0.15 second intervals
    }

    @Override
    public String getName() {
        return "Dismantle";
    }

    @Override
    public AbilityType getType() {
        return AbilityType.DISMANTLE;
    }
}
