package org.aero.heroSteal.model;

import java.util.List;

import org.bukkit.Location;

public class DungeonConfig {

    private final String id;
    private final String name;
    private final String requiredChapter;
    private final Location arenaLocation;
    private final Location exitLocation;
    private final List<Wave> waves;
    private final String bossId;
    private final List<String> rewards;

    public DungeonConfig(String id, String name, String requiredChapter, Location arenaLocation, Location exitLocation, List<Wave> waves, String bossId, List<String> rewards) {
        this.id = id;
        this.name = name;
        this.requiredChapter = requiredChapter;
        this.arenaLocation = arenaLocation;
        this.exitLocation = exitLocation;
        this.waves = waves;
        this.bossId = bossId;
        this.rewards = rewards;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getRequiredChapter() {
        return requiredChapter;
    }

    public Location getArenaLocation() {
        return arenaLocation;
    }

    public Location getExitLocation() {
        return exitLocation;
    }

    public List<Wave> getWaves() {
        return waves;
    }

    public String getBossId() {
        return bossId;
    }

    public List<String> getRewards() {
        return rewards;
    }

    public static class Wave {

        private final String mythicMobId;
        private final int amount;
        private final int delaySeconds;

        public Wave(String mythicMobId, int amount, int delaySeconds) {
            this.mythicMobId = mythicMobId;
            this.amount = amount;
            this.delaySeconds = delaySeconds;
        }

        public String getMythicMobId() {
            return mythicMobId;
        }

        public int getAmount() {
            return amount;
        }

        public int getDelaySeconds() {
            return delaySeconds;
        }
    }
}
