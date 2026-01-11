package org.aero.heroSteal.ability.naruto;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.HeroCharacter.AbilityType;
import org.aero.heroSteal.ability.HeroAbility;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Naruto's Sage Mode - Massive power boost
 * Strength III, Speed II, Resistance II for 60 seconds
 */
public class SageModeAbility implements HeroAbility {

    @Override
    public void execute(Player player, HeroSteal plugin) {
        player.sendMessage("§6§lSage Mode Activated!");
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1f, 1.5f);

        final int durationTicks = 1200; // 60 seconds

        // Apply sage mode effects
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, durationTicks, 2, false, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, durationTicks, 1, false, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, durationTicks, 1, false, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, durationTicks, 0, false, false));

        // Orange particle aura
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= durationTicks || !player.isOnline()) {
                    if (player.isOnline()) {
                        player.sendMessage("§7Sage Mode deactivated");
                    }
                    cancel();
                    return;
                }

                // Orange flame particles
                for (int i = 0; i < 3; i++) {
                    double offsetX = (Math.random() - 0.5) * 0.5;
                    double offsetY = Math.random() * 2;
                    double offsetZ = (Math.random() - 0.5) * 0.5;
                    player.getWorld().spawnParticle(Particle.FLAME,
                            player.getLocation().add(offsetX, offsetY, offsetZ), 1, 0, 0, 0, 0);
                }

                ticks += 10;
            }
        }.runTaskTimer(plugin, 0, 10);
    }

    @Override
    public String getName() {
        return "Sage Mode";
    }

    @Override
    public AbilityType getType() {
        return AbilityType.SAGE_MODE;
    }
}
