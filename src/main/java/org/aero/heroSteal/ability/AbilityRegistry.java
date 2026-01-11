package org.aero.heroSteal.ability;

import org.aero.heroSteal.HeroCharacter.AbilityType;
import org.aero.heroSteal.ability.gojo.*;
import org.aero.heroSteal.ability.naruto.*;
import org.aero.heroSteal.ability.goku.*;
import org.aero.heroSteal.ability.sukuna.*;
import org.aero.heroSteal.ability.luffy.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Registry to map AbilityType to concrete ability implementations
 */
public class AbilityRegistry {

    private static final Map<String, HeroAbility> abilities = new HashMap<>();

    /**
     * Initialize all ability mappings
     */
    public static void registerAbilities() {
        // Gojo Abilities
        register(new DomainExpansionAbility());
        register(new LimitlessAbility());
        register(new HollowPurpleAbility());

        // Naruto Abilities
        register(new RasenganAbility());
        register(new ShadowClonesAbility());
        register(new SageModeAbility());

        // Goku Abilities
        register(new KamehamehaAbility());
        register(new InstantTransmissionAbility());
        register(new UltraInstinctAbility());

        // Sukuna Abilities
        register(new CleaveAbility());
        register(new DismantleAbility());
        register(new MalevolentShrineAbility());

        // Luffy Abilities
        register(new GumGumPistolAbility());
        register(new GearSecondAbility());
        register(new GearFifthAbility());
    }

    /**
     * Register an ability
     */
    private static void register(HeroAbility ability) {
        abilities.put(ability.getType().name(), ability);
    }

    /**
     * Get an ability by type name
     * 
     * @param abilityTypeName The ability type name (from config)
     * @return The ability implementation or null
     */
    public static HeroAbility getAbility(String abilityTypeName) {
        return abilities.get(abilityTypeName.toUpperCase());
    }

    /**
     * Get an ability by AbilityType enum
     * 
     * @param type The ability type
     * @return The ability implementation or null
     */
    public static HeroAbility getAbility(AbilityType type) {
        return abilities.get(type.name());
    }
}
