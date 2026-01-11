package org.aero.heroSteal.ability.naruto;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.HeroCharacter.AbilityType;
import org.aero.heroSteal.ability.HeroAbility;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/**
 * Naruto's Shadow Clone Jutsu
 * Spawns invisible armor stands that attack nearby enemies
 */
public class ShadowClonesAbility implements HeroAbility {

    @Override
    public void execute(Player player, HeroSteal plugin) {
        player.sendMessage("§6§lShadow Clone Jutsu!");
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 1f, 1f);

        final int cloneCount = 4;
        final int durationTicks = 600; // 30 seconds
        final List<ArmorStand> clones = new ArrayList<>();

        // Spawn clones around player
        Location playerLoc = player.getLocation();
        for (int i = 0; i < cloneCount; i++) {
            double angle = (Math.PI * 2 * i) / cloneCount;
            double x = Math.cos(angle) * 2;
            double z = Math.sin(angle) * 2;

            Location cloneLoc = playerLoc.clone().add(x, 0, z);
            ArmorStand clone = player.getWorld().spawn(cloneLoc, ArmorStand.class);
            clone.setVisible(false);
            clone.setGravity(false);
            clone.setCustomName("§6Clone of " + player.getName());
            clone.setCustomNameVisible(false);
            clones.add(clone);

            // Spawn effect
            player.getWorld().spawnParticle(Particle.EXPLOSION, cloneLoc, 1);
        }

        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= durationTicks) {
                    // Remove clones
                    for (ArmorStand clone : clones) {
                        if (clone != null && !clone.isDead()) {
                            clone.getWorld().spawnParticle(Particle.CLOUD, clone.getLocation(), 10);
                            clone.remove();
                        }
                    }
                    player.sendMessage("§7Shadow clones dispersed");
                    cancel();
                    return;
                }

                // Make clones attack nearby enemies
                for (ArmorStand clone : clones) {
                    if (clone == null || clone.isDead())
                        continue;

                    for (Entity e : clone.getWorld().getNearbyEntities(clone.getLocation(), 5, 5, 5)) {
                        if (e instanceof LivingEntity && !e.equals(player) && e instanceof Monster) {
                            LivingEntity target = (LivingEntity) e;
                            target.damage(4.0, player);
                            target.getWorld().spawnParticle(Particle.CRIT, target.getLocation(), 5);
                            break; // One target per clone per tick
                        }
                    }

                    // Particle trail
                    if (ticks % 10 == 0) {
                        clone.getWorld().spawnParticle(Particle.SMOKE, clone.getLocation(), 1);
                    }
                }

                ticks++;
            }
        }.runTaskTimer(plugin, 0, 10); // Every 0.5 seconds
    }

    @Override
    public String getName() {
        return "Shadow Clone Jutsu";
    }

    @Override
    public AbilityType getType() {
        return AbilityType.SHADOW_CLONES;
    }
}
