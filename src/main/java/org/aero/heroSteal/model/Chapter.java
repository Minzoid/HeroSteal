package org.aero.heroSteal.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents a story chapter with progression requirements
 */
public class Chapter {

    private final String id;
    private final String name;
    private final String description;
    private final List<String> objectives;
    private final List<String> availableTokens;
    private final boolean revivesEnabled;
    private final boolean tokenStealingEnabled;
    private final Map<String, String> unlockRequirements; // type -> value

    // New features for full Chapter system
    private final int unlockedAbilityTiers;
    private final List<String> broadcastMessages;
    private final List<String> worldEvents;
    private final List<String> baseRewards;
    private final String bossRaid;

    public Chapter(String id, String name, String description, List<String> objectives,
            List<String> availableTokens, boolean revivesEnabled, boolean tokenStealingEnabled,
            Map<String, String> unlockRequirements, int unlockedAbilityTiers, List<String> broadcastMessages,
            List<String> worldEvents, List<String> baseRewards, String bossRaid) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.objectives = objectives != null ? objectives : new ArrayList<>();
        this.availableTokens = availableTokens != null ? availableTokens : new ArrayList<>();
        this.revivesEnabled = revivesEnabled;
        this.tokenStealingEnabled = tokenStealingEnabled;
        this.unlockRequirements = unlockRequirements != null ? unlockRequirements : new HashMap<>();
        this.unlockedAbilityTiers = unlockedAbilityTiers;
        this.broadcastMessages = broadcastMessages != null ? broadcastMessages : new ArrayList<>();
        this.worldEvents = worldEvents != null ? worldEvents : new ArrayList<>();
        this.baseRewards = baseRewards != null ? baseRewards : new ArrayList<>();
        this.bossRaid = bossRaid;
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

    public List<String> getObjectives() {
        return objectives;
    }

    public List<String> getAvailableTokens() {
        return availableTokens;
    }

    public boolean isRevivesEnabled() {
        return revivesEnabled;
    }

    public boolean isTokenStealingEnabled() {
        return tokenStealingEnabled;
    }

    public Map<String, String> getUnlockRequirements() {
        return unlockRequirements;
    }

    /**
     * Check if a token is available in this chapter
     */
    public boolean isTokenAvailable(String tokenId) {
        return availableTokens.isEmpty() || availableTokens.contains(tokenId);
    }

    public int getUnlockedAbilityTiers() {
        return unlockedAbilityTiers;
    }

    public List<String> getBroadcastMessages() {
        return broadcastMessages;
    }

    public List<String> getWorldEvents() {
        return worldEvents;
    }

    public List<String> getBaseRewards() {
        return baseRewards;
    }

    public String getBossRaid() {
        return bossRaid;
    }
}
