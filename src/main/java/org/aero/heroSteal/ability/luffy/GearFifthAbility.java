package org.aero.heroSteal.ability.luffy;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.HeroCharacter.AbilityType;
import org.aero.heroSteal.ability.HeroAbility;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Luffy's Gear Fifth (Sun God Nika) - Ultimate transformation
 * Massive stat boosts + immunities for 30 seconds
 */
public class GearFifthAbility implements HeroAbility {

    @Override
    public void execute(Player player, HeroSteal plugin) {
        player.sendMessage("§f§lGear Fifth: Sun God Nika!");
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 2f, 1.5f);
        player.getWorld().strikeLightningEffect(player.getLocation());

        final int durationTicks = 600; // 30 seconds

        // Massive buffs
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, durationTicks, 3, false, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, durationTicks, 2, false, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, durationTicks, 2, false, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, durationTicks, 2, false, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, durationTicks, 3, false, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, durationTicks, 0, false, false));

        // Temp health boost
        var healthAttr = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (healthAttr != null) {
            final double originalHealth = healthAttr.getBaseValue();
            healthAttr.setBaseValue(40.0); // Double health
            player.setHealth(40.0);

            // Restore after duration
            new BukkitRunnable() {
                @Override
                public void run() {
                    if (player.isOnline()) {
                        healthAttr.setBaseValue(originalHealth);
                        player.setHealth(Math.min(player.getHealth(), originalHealth));
                    }
                }
            }.runTaskLater(plugin, durationTicks);
        }

        // White/gold particle aura
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= durationTicks || !player.isOnline()) {
                    if (player.isOnline()) {
                        player.sendMessage("§7Gear Fifth deactivated");
                    }
                    cancel();
                    return;
                }

                // White and gold particles
                for (int i = 0; i < 8; i++) {
                    double offsetX = (Math.random() - 0.5) * 1.2;
                    double offsetY = Math.random() * 2.5;
                    double offsetZ = (Math.random() - 0.5) * 1.2;

                    player.getWorld().spawnParticle(Particle.DUST,
                            player.getLocation().add(offsetX, offsetY, offsetZ), 1,
                            new Particle.DustOptions(Color.WHITE, 2));
                    player.getWorld().spawnParticle(Particle.DUST,
                            player.getLocation().add(offsetX, offsetY, offsetZ), 1,
                            new Particle.DustOptions(Color.fromRGB(255, 215, 0), 2));
                    player.getWorld().spawnParticle(Particle.END_ROD,
                            player.getLocation().add(offsetX, offsetY, offsetZ), 1);
                }

                // Lightning effects
                if (ticks % 40 == 0) {
                    player.getWorld().strikeLightningEffect(player.getLocation());
                }

                ticks += 5;
            }
        }.runTaskTimer(plugin, 0, 5);
    }

    @Override
    public String getName() {
        return "Gear Fifth";
    }

    @Override
    public AbilityType getType() {
        return AbilityType.GEAR_FIFTH;
    }
}
