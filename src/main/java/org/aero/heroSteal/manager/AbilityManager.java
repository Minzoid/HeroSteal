package org.aero.heroSteal.manager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.aero.heroSteal.HeroCharacter;
import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.model.Chapter;
import org.aero.heroSteal.model.HeroToken;
import org.aero.heroSteal.model.HeroToken.TokenAbility;
import org.aero.heroSteal.model.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Manages abilities - tiers, progression, cooldowns, and execution
 */
public class AbilityManager {

    private final HeroSteal plugin;
    private final DataManager dataManager;
    private final TokenManager tokenManager;

    // Cooldown tracking: UUID -> AbilityID -> CooldownExpiry (timestamp)
    private final Map<UUID, Map<String, Long>> cooldowns;

    // Active ability duration tracking: UUID -> AbilityID (prevents using other
    // forms)
    private final Map<UUID, String> activeAbilities;

    // Progression requirements from config
    private final int tier2KillRequirement;
    private final int tier2SurvivalRequirement;
    private final int tier3KillRequirement;
    private final int tier3SurvivalRequirement;

    public AbilityManager(HeroSteal plugin, DataManager dataManager, TokenManager tokenManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.tokenManager = tokenManager;
        this.cooldowns = new ConcurrentHashMap<>();
        this.activeAbilities = new ConcurrentHashMap<>();

        // Load progression requirements from config
        this.tier2KillRequirement = plugin.getConfig().getInt("ability-progression.tier-2-kills", 10);
        this.tier2SurvivalRequirement = plugin.getConfig().getInt("ability-progression.tier-2-survival-time", 3600);
        this.tier3KillRequirement = plugin.getConfig().getInt("ability-progression.tier-3-kills", 25);
        this.tier3SurvivalRequirement = plugin.getConfig().getInt("ability-progression.tier-3-survival-time", 7200);

        plugin.getLogger().info("AbilityManager initialized with tier requirements: "
                + "T2(" + tier2KillRequirement + " kills, " + tier2SurvivalRequirement + "s), "
                + "T3(" + tier3KillRequirement + " kills, " + tier3SurvivalRequirement + "s)");
    }

    /**
     * Check if player can use an ability (not on cooldown)
     */
    public boolean canUseAbility(UUID uuid, String abilityId) {
        Map<String, Long> playerCooldowns = cooldowns.get(uuid);
        if (playerCooldowns == null) {
            return true;
        }

        Long cooldownExpiry = playerCooldowns.get(abilityId);
        if (cooldownExpiry == null) {
            return true;
        }

        return System.currentTimeMillis() >= cooldownExpiry;
    }

    /**
     * Get remaining cooldown time in seconds
     */
    public int getRemainingCooldown(UUID uuid, String abilityId) {
        Map<String, Long> playerCooldowns = cooldowns.get(uuid);
        if (playerCooldowns == null) {
            return 0;
        }

        Long cooldownExpiry = playerCooldowns.get(abilityId);
        if (cooldownExpiry == null) {
            return 0;
        }

        long remaining = cooldownExpiry - System.currentTimeMillis();
        return remaining > 0 ? (int) (remaining / 1000) : 0;
    }

    /**
     * Start cooldown for an ability
     */
    public void startCooldown(UUID uuid, String abilityId, int cooldownSeconds) {
        Map<String, Long> playerCooldowns = cooldowns.computeIfAbsent(uuid, k -> new HashMap<>());
        playerCooldowns.put(abilityId, System.currentTimeMillis() + (cooldownSeconds * 1000L));
    }

    /**
     * Attempt to use an ability (triggered by item interaction)
     */
    public void attemptAbility(Player player, String tokenId, TokenAbility ability) {
        UUID uuid = player.getUniqueId();

        // 1. Check if ANY form is currently active
        if (activeAbilities.containsKey(uuid)) {
            player.sendMessage("§cYou cannot use another ability while one is active!");
            return;
        }

        // 2. Check cooldown
        if (!canUseAbility(uuid, ability.getId())) {
            int remaining = getRemainingCooldown(uuid, ability.getId());
            player.sendMessage(plugin.getConfig().getString("ability-system.messages.cooldown",
                    "§cCooldown: %time%s remaining!").replace("%time%", String.valueOf(remaining)));
            return;
        }

        // 3. Execute logic
        HeroToken token = tokenManager.getToken(tokenId);
        if (token == null) {
            return;
        }

        boolean success = executeAbilityByType(player, ability, token);

        if (success) {
            // Set active state
            activeAbilities.put(uuid, ability.getId());

            // Change skin
            plugin.getSkinManager().applySkin(player, token.getSkinUrl());

            player.sendMessage("§aactivated form: " + ability.getName() + " (" + ability.getDuration() + "s)");

            // Schedule end (Revert skin, clear active state, start cooldown)
            // Note: Cooldown usually starts AFTER execution? Or AFTER duration?
            // "and there will be a cooldown to reuse that ability".
            // If cooldown is 10s and duration is 10s. If cooldown starts at start, you can
            // reuse immediately?
            // Usually cooldown starts AFTER ability ends, or cooldown is duration + actual
            // cooldown.
            // Let's assume cooldown starts AFTER end for balance, or `cooldown` in config
            // includes duration?
            // "cooldown: 60". Usually implies frequency.
            // I'll start cooldown NOW but if it's shorter than duration, they still can't
            // use it because "Active Form".
            // So if duration=30, cooldown=10 -> locked for 30s. Then usable.
            // If duration=10, cooldown=60 -> locked for 10s (active) then 50s (cd).
            // So start CD now is safe.
            startCooldown(uuid, ability.getId(), ability.getCooldown());

            org.bukkit.scheduler.BukkitRunnable cleanupTask = new org.bukkit.scheduler.BukkitRunnable() {
                @Override
                public void run() {
                    if (player.isOnline()) {
                        // Restore skin
                        plugin.getSkinManager().restoreOriginalSkin(player);
                        player.sendMessage("§eForm expired: " + ability.getName());
                    }
                    activeAbilities.remove(uuid);
                }
            };
            cleanupTask.runTaskLater(plugin, ability.getDuration() * 20L);
        }
    }

    /**
     * Execute an ability for a player (Legacy wrapper or internal use)
     */
    public boolean executeAbility(Player player, String abilityId) {
        // ... (Legacy implementation removed or adapted if needed, but attemptAbility
        // replaces main usage)
        return false;
    }

    /**
     * Execute ability based on its type
     */
    private boolean executeAbilityByType(Player player, TokenAbility ability, HeroToken token) {
        // 1. Try to find ability in the new Registry
        org.aero.heroSteal.ability.HeroAbility heroAbility = org.aero.heroSteal.ability.AbilityRegistry
                .getAbility(ability.getAbilityType());

        if (heroAbility != null) {
            heroAbility.execute(player, plugin);
            return true;
        }

        // 2. Fallback to legacy Hardcoded Logic (if not in registry)
        // Use the existing ability execution from HeroCharacter
        HeroCharacter.AbilityType type;
        try {
            type = HeroCharacter.AbilityType.valueOf(ability.getAbilityType());
        } catch (IllegalArgumentException e) {
            player.sendMessage("§cUnknown ability type: " + ability.getAbilityType());
            return false;
        }

        // Create a temporary HeroCharacter to use existing ability logic
        // This allows us to reuse the existing ability implementations
        HeroCharacter tempCharacter = new HeroCharacter(
                token.getName(),
                ability.getName(),
                token.getSkinUrl(),
                type,
                null, // No difficulty for direct ability usage
                null // No player effects for direct ability usage
        );

        tempCharacter.applyAbility(player, plugin);
        return true;
    }

    /**
     * Get current ability tier for a player's active token
     */
    public int getCurrentTier(UUID uuid, String tokenId) {
        PlayerData data = dataManager.getPlayerData(uuid);
        PlayerData.AbilityProgress progress = data.getAbilityProgressForToken(tokenId);

        // Check if should unlock tier 3
        if (progress.getKillsWhileActive() >= tier3KillRequirement
                && progress.getSurvivalTime() >= tier3SurvivalRequirement) {
            if (progress.getTier() < 3) {
                progress.setTier(3);
                dataManager.savePlayerData(uuid, data);

                Player player = Bukkit.getPlayer(uuid);
                if (player != null) {
                    notifyTierUnlock(player, 3);
                }
            }
            return 3;
        }

        // Check if should unlock tier 2
        if (progress.getKillsWhileActive() >= tier2KillRequirement
                && progress.getSurvivalTime() >= tier2SurvivalRequirement) {
            if (progress.getTier() < 2) {
                progress.setTier(2);
                dataManager.savePlayerData(uuid, data);

                Player player = Bukkit.getPlayer(uuid);
                if (player != null) {
                    notifyTierUnlock(player, 2);
                }
            }
            return 2;
        }

        int tier = progress.getTier();

        // Clamp tier to Chapter limit
        Chapter currentChapter = plugin.getStoryManager().getCurrentChapter();
        if (currentChapter != null) {
            int maxTier = currentChapter.getUnlockedAbilityTiers();
            if (tier > maxTier) {
                return maxTier;
            }
        }

        return tier;
    }

    /**
     * Notify player of tier unlock
     */
    private void notifyTierUnlock(Player player, int tier) {
        String title = plugin.getConfig().getString("ability-system.messages.tier-unlock-title", "§6§lTIER UNLOCKED")
                .replace("%tier%", String.valueOf(tier));
        String subtitle = plugin.getConfig()
                .getString("ability-system.messages.tier-unlock-subtitle", "§eTier %tier% Abilities")
                .replace("%tier%", String.valueOf(tier));

        player.sendTitle(title, subtitle, 10, 60, 20);
        player.sendMessage(plugin.getConfig().getString("ability-system.messages.tier-unlocked",
                "§a§l[!] You unlocked Tier %tier% abilities!").replace("%tier%", String.valueOf(tier)));

        player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
    }

    /**
     * Update player progress (called when player gets a kill with active token)
     */
    public void onPlayerKill(UUID uuid) {
        PlayerData data = dataManager.getPlayerData(uuid);
        String activeToken = data.getActiveToken();

        if (activeToken != null) {
            PlayerData.AbilityProgress progress = data.getAbilityProgressForToken(activeToken);
            progress.incrementKills();
            dataManager.savePlayerData(uuid, data);

            // Check for tier unlock
            getCurrentTier(uuid, activeToken);
        }

        data.incrementKills();
        dataManager.savePlayerData(uuid, data);
    }

    /**
     * Update survival time for player (should be called periodically)
     */
    public void updateSurvivalTime(UUID uuid, long seconds) {
        PlayerData data = dataManager.getPlayerData(uuid);
        String activeToken = data.getActiveToken();

        if (activeToken != null) {
            PlayerData.AbilityProgress progress = data.getAbilityProgressForToken(activeToken);
            progress.addSurvivalTime(seconds);
            dataManager.savePlayerData(uuid, data);

            // Check for tier unlock
            getCurrentTier(uuid, activeToken);
        }

        data.addSurvivalTime(seconds);
        dataManager.savePlayerData(uuid, data);
    }

    /**
     * Get all abilities for a player's active token
     */
    public List<TokenAbility> getAvailableAbilities(UUID uuid) {
        PlayerData data = dataManager.getPlayerData(uuid);
        String activeTokenId = data.getActiveToken();

        if (activeTokenId == null) {
            return new ArrayList<>();
        }

        HeroToken token = tokenManager.getToken(activeTokenId);
        if (token == null) {
            return new ArrayList<>();
        }

        int currentTier = getCurrentTier(uuid, activeTokenId);
        return token.getAbilitiesForTier(currentTier);
    }

    /**
     * Clear cooldowns for a player (call on logout)
     */
    public void clearCooldowns(UUID uuid) {
        cooldowns.remove(uuid);
    }
}
