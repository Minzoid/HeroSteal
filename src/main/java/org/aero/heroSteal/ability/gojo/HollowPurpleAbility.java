package org.aero.heroSteal.ability.gojo;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.HeroCharacter.AbilityType;
import org.aero.heroSteal.ability.HeroAbility;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.bukkit.util.RayTraceResult;

/**
 * Gojo's Hollow Purple - Devastating energy beam attack
 * Ray-traced damage in straight line up to 50 blocks
 */
public class HollowPurpleAbility implements HeroAbility {

    @Override
    public void execute(Player player, HeroSteal plugin) {
        player.sendMessage("§5§lHollow Purple!");
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WITHER_SHOOT, 2f, 0.5f);

        Location start = player.getEyeLocation();
        Vector direction = start.getDirection();
        final double maxDistance = 50.0;
        final double damage = 17.0;

        new BukkitRunnable() {
            double distance = 0;

            @Override
            public void run() {
                if (distance >= maxDistance) {
                    cancel();
                    return;
                }

                Location current = start.clone().add(direction.clone().multiply(distance));

                // Purple particle beam
                player.getWorld().spawnParticle(Particle.DUST, current, 3,
                        new Particle.DustOptions(Color.fromRGB(128, 0, 128), 2));
                player.getWorld().spawnParticle(Particle.DRAGON_BREATH, current, 2);

                // Check for entities hit
                for (Entity e : current.getWorld().getNearbyEntities(current, 1.5, 1.5, 1.5)) {
                    if (e instanceof LivingEntity && !e.getUniqueId().equals(player.getUniqueId())) {
                        LivingEntity target = (LivingEntity) e;
                        target.damage(damage, player);
                        target.setVelocity(direction.clone().multiply(1.5).setY(0.5));
                        target.getWorld().spawnParticle(Particle.EXPLOSION, target.getLocation(), 1);
                        target.getWorld().playSound(target.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 1f, 1f);
                    }
                }

                // Check for blocks
                if (current.getBlock().getType().isSolid()) {
                    cancel();
                    return;
                }

                distance += 1.0;
            }
        }.runTaskTimer(plugin, 0, 1);
    }

    @Override
    public String getName() {
        return "Hollow Purple";
    }

    @Override
    public AbilityType getType() {
        return AbilityType.HOLLOW_PURPLE;
    }
}
