package org.aero.heroSteal.model;

import org.bukkit.potion.PotionEffect;

import java.util.*;

/**
 * Represents a Hero Token (anime character) with abilities and effects
 */
public class HeroToken {

    private final String id;
    private final String name;
    private final String skinUrl;
    private final List<TokenAbility> abilities;
    private final List<PotionEffect> passiveEffects;
    private final double maxHealth;
    private final double attackDamage;
    private final double movementSpeed;
    private final boolean tradeable;
    private final String rarity; // "common", "rare", "epic", "legendary"
    private final int modelData;
    private final List<String> obtainmentMethods; // "pvp", "boss", "quest", "admin"

    public HeroToken(String id, String name, String skinUrl, List<TokenAbility> abilities,
            List<PotionEffect> passiveEffects, double maxHealth, double attackDamage,
            double movementSpeed, boolean tradeable, String rarity, List<String> obtainmentMethods, int modelData) {
        this.id = id;
        this.name = name;
        this.skinUrl = skinUrl;
        this.abilities = abilities != null ? abilities : new ArrayList<>();
        this.passiveEffects = passiveEffects != null ? passiveEffects : new ArrayList<>();
        this.maxHealth = maxHealth;
        this.attackDamage = attackDamage;
        this.movementSpeed = movementSpeed;
        this.tradeable = tradeable;
        this.rarity = rarity;
        this.obtainmentMethods = obtainmentMethods != null ? obtainmentMethods : new ArrayList<>();
        this.modelData = modelData;
    }

    public int getModelData() {
        return modelData;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSkinUrl() {
        return skinUrl;
    }

    public List<TokenAbility> getAbilities() {
        return abilities;
    }

    public List<PotionEffect> getPassiveEffects() {
        return passiveEffects;
    }

    public double getMaxHealth() {
        return maxHealth;
    }

    public double getAttackDamage() {
        return attackDamage;
    }

    public double getMovementSpeed() {
        return movementSpeed;
    }

    public boolean isTradeable() {
        return tradeable;
    }

    public String getRarity() {
        return rarity;
    }

    public List<String> getObtainmentMethods() {
        return obtainmentMethods;
    }

    /**
     * Get abilities for a specific tier
     */
    public List<TokenAbility> getAbilitiesForTier(int tier) {
        List<TokenAbility> result = new ArrayList<>();
        for (TokenAbility ability : abilities) {
            if (ability.getTier() <= tier) {
                result.add(ability);
            }
        }
        return result;
    }

    /**
     * Represents an ability belonging to a token
     */
    public static class TokenAbility {
        private final String id;
        private final String name;
        private final String description;
        private final int tier; // 1-3
        private final int cooldown; // in seconds
        private final int duration; // in seconds
        private final String abilityType; // "RASENGAN", "DOMAIN_EXPANSION", etc.

        public TokenAbility(String id, String name, String description, int tier, int cooldown, int duration,
                String abilityType) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.tier = tier;
            this.cooldown = cooldown;
            this.duration = duration;
            this.abilityType = abilityType;
        }

        public String getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public String getDescription() {
            return description;
        }

        public int getTier() {
            return tier;
        }

        public int getCooldown() {
            return cooldown;
        }

        public int getDuration() {
            return duration;
        }

        public String getAbilityType() {
            return abilityType;
        }
    }
}
