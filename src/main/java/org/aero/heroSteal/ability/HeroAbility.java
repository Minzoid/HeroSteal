package org.aero.heroSteal.ability;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.HeroCharacter.AbilityType;
import org.bukkit.entity.Player;

/**
 * Base interface for all hero abilities
 */
public interface HeroAbility {

    /**
     * Execute the ability for the player
     * 
     * @param player The player using the ability
     * @param plugin The plugin instance
     */
    void execute(Player player, HeroSteal plugin);

    /**
     * Get the ability name
     * 
     * @return The ability name
     */
    String getName();

    /**
     * Get the ability type
     * 
     * @return The AbilityType enum value
     */
    AbilityType getType();
}
