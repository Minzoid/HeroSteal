package org.aero.heroSteal.model;

import java.util.*;

/**
 * Represents all persistent data for a player
 */
public class PlayerData {

    private UUID uuid;
    private String name;
    private int lives;
    private boolean soulLocked;
    private long firstJoin;
    private long lastSeen;

    // Token data
    private String activeToken; // null if no token active
    private List<OwnedToken> ownedTokens;

    // Ability progression
    private Map<String, AbilityProgress> abilityProgress; // Key: token_id

    // Statistics
    private int totalKills;
    private int totalDeaths;
    private long totalSurvivalTime; // in seconds
    private int tokensObtained;

    public PlayerData(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
        this.lives = 10; // Default, will be overridden
        this.soulLocked = false;
        this.firstJoin = 0;
        this.lastSeen = System.currentTimeMillis();
        this.activeToken = null;
        this.ownedTokens = new ArrayList<>();
        this.abilityProgress = new HashMap<>();
        this.totalKills = 0;
        this.totalDeaths = 0;
        this.totalSurvivalTime = 0;
        this.tokensObtained = 0;
    }

    // Getters and Setters

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getLives() {
        return lives;
    }

    public void setLives(int lives) {
        this.lives = lives;
    }

    public boolean isSoulLocked() {
        return soulLocked;
    }

    public void setSoulLocked(boolean soulLocked) {
        this.soulLocked = soulLocked;
    }

    public long getFirstJoin() {
        return firstJoin;
    }

    public void setFirstJoin(long firstJoin) {
        this.firstJoin = firstJoin;
    }

    public long getLastSeen() {
        return lastSeen;
    }

    public void setLastSeen(long lastSeen) {
        this.lastSeen = lastSeen;
    }

    public String getActiveToken() {
        return activeToken;
    }

    public void setActiveToken(String activeToken) {
        this.activeToken = activeToken;
    }

    public List<OwnedToken> getOwnedTokens() {
        return ownedTokens;
    }

    public void addToken(OwnedToken token) {
        this.ownedTokens.add(token);
    }

    public boolean hasToken(String tokenId) {
        return ownedTokens.stream().anyMatch(t -> t.getTokenId().equals(tokenId));
    }

    public void removeToken(String tokenId) {
        ownedTokens.removeIf(t -> t.getTokenId().equals(tokenId));
    }

    public Map<String, AbilityProgress> getAbilityProgress() {
        return abilityProgress;
    }

    public AbilityProgress getAbilityProgressForToken(String tokenId) {
        return abilityProgress.computeIfAbsent(tokenId, k -> new AbilityProgress());
    }

    public void setAbilityProgress(String tokenId, AbilityProgress progress) {
        this.abilityProgress.put(tokenId, progress);
    }

    // Statistics

    public int getTotalKills() {
        return totalKills;
    }

    public void setTotalKills(int totalKills) {
        this.totalKills = totalKills;
    }

    public void incrementKills() {
        this.totalKills++;
    }

    public int getTotalDeaths() {
        return totalDeaths;
    }

    public void setTotalDeaths(int totalDeaths) {
        this.totalDeaths = totalDeaths;
    }

    public void incrementDeaths() {
        this.totalDeaths++;
    }

    public long getTotalSurvivalTime() {
        return totalSurvivalTime;
    }

    public void setTotalSurvivalTime(long totalSurvivalTime) {
        this.totalSurvivalTime = totalSurvivalTime;
    }

    public void addSurvivalTime(long seconds) {
        this.totalSurvivalTime += seconds;
    }

    public int getTokensObtained() {
        return tokensObtained;
    }

    public void setTokensObtained(int tokensObtained) {
        this.tokensObtained = tokensObtained;
    }

    public void incrementTokensObtained() {
        this.tokensObtained++;
    }

    /**
     * Represents a token owned by a player
     */
    public static class OwnedToken {
        private String tokenId;
        private long obtainedDate;
        private String obtainedFrom; // "pvp_kill", "boss", "quest", "admin"

        public OwnedToken(String tokenId, long obtainedDate, String obtainedFrom) {
            this.tokenId = tokenId;
            this.obtainedDate = obtainedDate;
            this.obtainedFrom = obtainedFrom;
        }

        public String getTokenId() {
            return tokenId;
        }

        public long getObtainedDate() {
            return obtainedDate;
        }

        public String getObtainedFrom() {
            return obtainedFrom;
        }
    }

    /**
     * Represents ability progression for a specific token
     */
    public static class AbilityProgress {
        private int tier;
        private long unlockDate;
        private int killsWhileActive;
        private long survivalTime; // in seconds

        public AbilityProgress() {
            this.tier = 1; // Start at tier 1
            this.unlockDate = System.currentTimeMillis();
            this.killsWhileActive = 0;
            this.survivalTime = 0;
        }

        public int getTier() {
            return tier;
        }

        public void setTier(int tier) {
            this.tier = tier;
        }

        public long getUnlockDate() {
            return unlockDate;
        }

        public void setUnlockDate(long unlockDate) {
            this.unlockDate = unlockDate;
        }

        public int getKillsWhileActive() {
            return killsWhileActive;
        }

        public void setKillsWhileActive(int killsWhileActive) {
            this.killsWhileActive = killsWhileActive;
        }

        public void incrementKills() {
            this.killsWhileActive++;
        }

        public long getSurvivalTime() {
            return survivalTime;
        }

        public void setSurvivalTime(long survivalTime) {
            this.survivalTime = survivalTime;
        }

        public void addSurvivalTime(long seconds) {
            this.survivalTime += seconds;
        }
    }
}
