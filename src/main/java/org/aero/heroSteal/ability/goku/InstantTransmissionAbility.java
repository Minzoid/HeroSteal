package org.aero.heroSteal.ability.goku;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.HeroCharacter.AbilityType;
import org.aero.heroSteal.ability.HeroAbility;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.block.Block;
import org.bukkit.util.Vector;

/**
 * Goku's Instant Transmission - Teleport to target location
 * Teleports to the block the player is looking at (up to 50 blocks away)
 */
public class InstantTransmissionAbility implements HeroAbility {

    @Override
    public void execute(Player player, HeroSteal plugin) {
        Block targetBlock = player.getTargetBlockExact(50);

        if (targetBlock == null || targetBlock.getType() == Material.AIR) {
            player.sendMessage("§cNo valid location to teleport to!");
            return;
        }

        Location targetLoc = targetBlock.getLocation().add(0, 1, 0);
        Location startLoc = player.getLocation();

        // Particles at start
        player.getWorld().spawnParticle(Particle.PORTAL, startLoc, 50, 0.5, 1, 0.5, 0.5);
        player.getWorld().playSound(startLoc, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.2f);

        // Teleport
        player.teleport(targetLoc);

        // Particles at destination
        player.getWorld().spawnParticle(Particle.PORTAL, targetLoc, 50, 0.5, 1, 0.5, 0.5);
        player.getWorld().playSound(targetLoc, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.2f);

        player.sendMessage("§e§lInstant Transmission!");
    }

    @Override
    public String getName() {
        return "Instant Transmission";
    }

    @Override
    public AbilityType getType() {
        return AbilityType.INSTANT_TRANSMISSION;
    }
}
