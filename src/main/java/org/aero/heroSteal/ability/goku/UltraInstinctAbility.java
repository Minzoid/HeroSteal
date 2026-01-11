package org.aero.heroSteal.ability.goku;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.HeroCharacter.AbilityType;
import org.aero.heroSteal.ability.HeroAbility;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Goku's Ultra Instinct - Auto-dodge attacks with massive speed boost
 * 90% dodge chance + Speed IV for 45 seconds
 */
public class UltraInstinctAbility implements HeroAbility {

    private static final Map<UUID, Long> activeUI = new HashMap<>();

    @Override
    public void execute(Player player, HeroSteal plugin) {
        player.sendMessage("§f§lUltra Instinct!");
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 1f, 2f);

        final int durationTicks = 900; // 45 seconds
        activeUI.put(player.getUniqueId(), System.currentTimeMillis() + (durationTicks * 50));

        // Massive speed boost
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, durationTicks, 3, false, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, durationTicks, 2, false, true));

        // Silver/white particle aura
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= durationTicks || !player.isOnline()) {
                    activeUI.remove(player.getUniqueId());
                    if (player.isOnline()) {
                        player.sendMessage("§7Ultra Instinct deactivated");
                    }
                    cancel();
                    return;
                }

                // Silver particle aura
                for (int i = 0; i < 5; i++) {
                    double offsetX = (Math.random() - 0.5);
                    double offsetY = Math.random() * 2;
                    double offsetZ = (Math.random() - 0.5);
                    player.getWorld().spawnParticle(Particle.FIREWORK,
                            player.getLocation().add(offsetX, offsetY, offsetZ), 1, 0, 0, 0, 0);
                    player.getWorld().spawnParticle(Particle.END_ROD,
                            player.getLocation().add(offsetX, offsetY, offsetZ), 1, 0, 0, 0, 0);
                }

                ticks += 5;
            }
        }.runTaskTimer(plugin, 0, 5);
    }

    /**
     * Check if player should auto-dodge
     * Call this from a damage listener
     */
    public static boolean shouldDodge(UUID playerId) {
        Long expiry = activeUI.get(playerId);
        if (expiry != null && System.currentTimeMillis() < expiry) {
            return Math.random() < 0.9; // 90% dodge chance
        }
        return false;
    }

    @Override
    public String getName() {
        return "Ultra Instinct";
    }

    @Override
    public AbilityType getType() {
        return AbilityType.ULTRA_INSTINCT;
    }
}
