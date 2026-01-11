package org.aero.heroSteal.ability.sukuna;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.HeroCharacter.AbilityType;
import org.aero.heroSteal.ability.HeroAbility;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.util.Vector;

/**
 * Sukuna's Cleave - Slash attack in front of player
 * 5-block cone damage
 */
public class CleaveAbility implements HeroAbility {

    @Override
    public void execute(Player player, HeroSteal plugin) {
        player.sendMessage("§c§lCleave!");
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_TRIDENT_THROW, 2f, 0.8f);

        Location eyeLoc = player.getEyeLocation();
        Vector direction = eyeLoc.getDirection();
        final double damage = 10.0;
        final double range = 5.0;

        // Check entities in cone in front
        for (Entity e : player.getWorld().getNearbyEntities(eyeLoc, range, range, range)) {
            if (e instanceof LivingEntity && !e.getUniqueId().equals(player.getUniqueId())) {
                Vector toEntity = e.getLocation().toVector().subtract(player.getLocation().toVector()).normalize();
                double angle = direction.angle(toEntity);

                // 60 degree cone
                if (angle < Math.toRadians(30)) {
                    LivingEntity target = (LivingEntity) e;
                    target.damage(damage, player);
                    target.getWorld().spawnParticle(Particle.SWEEP_ATTACK, target.getLocation().add(0, 1, 0), 3);
                    target.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, target.getLocation().add(0, 1, 0), 5);
                }
            }
        }

        // Red slash particles
        for (double i = 0; i < range; i += 0.5) {
            Location particleLoc = eyeLoc.clone().add(direction.clone().multiply(i));
            player.getWorld().spawnParticle(Particle.DUST, particleLoc, 2,
                    new Particle.DustOptions(Color.RED, 1.5f));
        }
    }

    @Override
    public String getName() {
        return "Cleave";
    }

    @Override
    public AbilityType getType() {
        return AbilityType.CLEAVE;
    }
}
