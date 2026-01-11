package org.aero.heroSteal.ability.luffy;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.HeroCharacter.AbilityType;
import org.aero.heroSteal.ability.HeroAbility;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Luffy's Gear Second - Speed and attack speed boost
 * Speed III + Haste II for 45 seconds with red steam effect
 */
public class GearSecondAbility implements HeroAbility {

    @Override
    public void execute(Player player, HeroSteal plugin) {
        player.sendMessage("§c§lGear Second!");
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 1f, 1.5f);

        final int durationTicks = 900; // 45 seconds

        // Speed and attack speed boost
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, durationTicks, 2, false, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, durationTicks, 1, false, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, durationTicks, 0, false, true));

        // Red steam particle effect
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= durationTicks || !player.isOnline()) {
                    if (player.isOnline()) {
                        player.sendMessage("§7Gear Second deactivated");
                    }
                    cancel();
                    return;
                }

                // Red steam particles around player
                for (int i = 0; i < 4; i++) {
                    double offsetX = (Math.random() - 0.5) * 0.8;
                    double offsetY = Math.random() * 2;
                    double offsetZ = (Math.random() - 0.5) * 0.8;
                    player.getWorld().spawnParticle(Particle.DUST,
                            player.getLocation().add(offsetX, offsetY, offsetZ), 1,
                            new Particle.DustOptions(Color.fromRGB(255, 0, 0), 1));
                    player.getWorld().spawnParticle(Particle.SMOKE,
                            player.getLocation().add(offsetX, offsetY, offsetZ), 1, 0, 0, 0, 0.01);
                }

                ticks += 5;
            }
        }.runTaskTimer(plugin, 0, 5);
    }

    @Override
    public String getName() {
        return "Gear Second";
    }

    @Override
    public AbilityType getType() {
        return AbilityType.GEAR_SECOND;
    }
}
