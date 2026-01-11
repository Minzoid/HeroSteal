package org.aero.heroSteal.ability.luffy;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.HeroCharacter.AbilityType;
import org.aero.heroSteal.ability.HeroAbility;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.util.Vector;

/**
 * Luffy's Gum-Gum Pistol - Long-range punch with knockback
 * 15-block range, medium damage with high knockback
 */
public class GumGumPistolAbility implements HeroAbility {

    @Override
    public void execute(Player player, HeroSteal plugin) {
        player.sendMessage("§c§lGum-Gum Pistol!");
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_IRON_GOLEM_ATTACK, 2f, 1.2f);

        Location eyeLoc = player.getEyeLocation();
        Vector direction = eyeLoc.getDirection();
        final double damage = 6.0;
        final double range = 15.0;

        // Find first entity in line
        for (double i = 0; i < range; i += 0.5) {
            Location checkLoc = eyeLoc.clone().add(direction.clone().multiply(i));

            // Red fist particles
            player.getWorld().spawnParticle(Particle.DUST, checkLoc, 2,
                    new Particle.DustOptions(Color.fromRGB(255, 0, 0), 1.5f));

            for (Entity e : checkLoc.getWorld().getNearbyEntities(checkLoc, 1, 1, 1)) {
                if (e instanceof LivingEntity && !e.getUniqueId().equals(player.getUniqueId())) {
                    LivingEntity target = (LivingEntity) e;
                    target.damage(damage, player);

                    // Massive knockback
                    Vector knockback = direction.clone().multiply(3).setY(1);
                    target.setVelocity(knockback);

                    target.getWorld().spawnParticle(Particle.EXPLOSION, target.getLocation(), 1);
                    target.getWorld().playSound(target.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 1f, 1f);
                    return; // Hit one target
                }
            }
        }
    }

    @Override
    public String getName() {
        return "Gum-Gum Pistol";
    }

    @Override
    public AbilityType getType() {
        return AbilityType.GUM_GUM_PISTOL;
    }
}
