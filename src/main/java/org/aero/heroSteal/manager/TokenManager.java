package org.aero.heroSteal.manager;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.model.HeroToken;
import org.aero.heroSteal.model.HeroToken.TokenAbility;
import org.aero.heroSteal.model.PlayerData;
import org.aero.heroSteal.model.PlayerData.OwnedToken;
import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.io.File;
import java.util.*;

/**
 * Manages Hero Tokens - obtaining, activation, trading, and stealing
 */
public class TokenManager {

    private final HeroSteal plugin;
    private final DataManager dataManager;
    private final SkinManager skinManager;
    private final Map<String, HeroToken> tokens; // key: token_id

    public TokenManager(HeroSteal plugin, DataManager dataManager, SkinManager skinManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.skinManager = skinManager;
        this.tokens = new HashMap<>();

        loadTokens();
    }

    /**
     * Load all tokens from tokens.yml
     */
    public void loadTokens() {
        tokens.clear();

        File tokensFile = new File(plugin.getDataFolder(), "tokens.yml");
        if (!tokensFile.exists()) {
            plugin.saveResource("tokens.yml", false);
        }

        FileConfiguration config = YamlConfiguration.loadConfiguration(tokensFile);

        if (!config.contains("tokens")) {
            plugin.getLogger().warning("No tokens found in tokens.yml!");
            return;
        }

        ConfigurationSection tokensSection = config.getConfigurationSection("tokens");
        for (String tokenId : tokensSection.getKeys(false)) {
            try {
                HeroToken token = loadToken(tokenId, tokensSection.getConfigurationSection(tokenId));
                tokens.put(tokenId, token);
            } catch (Exception e) {
                plugin.getLogger().severe("Failed to load token '" + tokenId + "': " + e.getMessage());
                e.printStackTrace();
            }
        }

        plugin.getLogger().info("Loaded " + tokens.size() + " hero tokens");
    }

    /**
     * Load a single token from configuration
     */
    private HeroToken loadToken(String id, ConfigurationSection section) {
        String name = section.getString("name", "Unknown Hero");
        String skinUrl = section.getString("skin-url", "");
        boolean tradeable = section.getBoolean("tradeable", true);
        String rarity = section.getString("rarity", "common");

        int modelData = section.getInt("model-data", 0);
        List<String> obtainmentMethods = section.getStringList("obtainment-methods");

        // Load passive effects
        List<PotionEffect> passiveEffects = new ArrayList<>();
        if (section.contains("passive-effects.potion-effects")) {
            for (String effectStr : section.getStringList("passive-effects.potion-effects")) {
                try {
                    String[] parts = effectStr.split(":");
                    PotionEffectType effectType = PotionEffectType
                            .getByKey(NamespacedKey.minecraft(parts[0].toLowerCase()));
                    int amplifier = Integer.parseInt(parts[1]);
                    int duration = Integer.parseInt(parts[2]);
                    if (effectType != null) {
                        passiveEffects.add(new PotionEffect(effectType, duration, amplifier));
                    }
                } catch (Exception e) {
                    plugin.getLogger().warning("Invalid potion effect for " + id + ": " + effectStr);
                }
            }
        }

        double maxHealth = section.getDouble("passive-effects.max-health", 20.0);
        double attackDamage = section.getDouble("passive-effects.attack-damage", 1.0);
        double movementSpeed = section.getDouble("passive-effects.movement-speed", 0.1);

        // Load abilities
        List<TokenAbility> abilities = new ArrayList<>();
        if (section.contains("abilities")) {
            ConfigurationSection abilitiesSection = section.getConfigurationSection("abilities");
            for (String abilityKey : abilitiesSection.getKeys(false)) {
                ConfigurationSection abilitySection = abilitiesSection.getConfigurationSection(abilityKey);
                String abilityName = abilitySection.getString("name", "Unknown Ability");
                String description = abilitySection.getString("description", "");
                int tier = abilitySection.getInt("tier", 1);
                int cooldown = abilitySection.getInt("cooldown", 10);
                int duration = abilitySection.getInt("duration", 30);
                String abilityType = abilitySection.getString("type", "CUSTOM");

                abilities.add(
                        new TokenAbility(abilityKey, abilityName, description, tier, cooldown, duration, abilityType));
            }
        }

        return new HeroToken(id, name, skinUrl, abilities, passiveEffects, maxHealth,
                attackDamage, movementSpeed, tradeable, rarity, obtainmentMethods, modelData);
    }

    /**
     * Get a token by ID
     */
    public HeroToken getToken(String tokenId) {
        return tokens.get(tokenId);
    }

    /**
     * Get all tokens
     */
    public Collection<HeroToken> getAllTokens() {
        return tokens.values();
    }

    /**
     * Give a token to a player
     */
    public void giveToken(UUID uuid, String tokenId, String obtainedFrom) {
        PlayerData data = dataManager.getPlayerData(uuid);

        if (data.hasToken(tokenId)) {
            return; // Already has this token
        }

        HeroToken token = getToken(tokenId);
        if (token == null) {
            plugin.getLogger().warning("Tried to give non-existent token: " + tokenId);
            return;
        }

        data.addToken(new OwnedToken(tokenId, System.currentTimeMillis(), obtainedFrom));
        data.incrementTokensObtained();
        dataManager.savePlayerData(uuid, data);

        // Notify player
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) {
            String title = plugin.getConfig().getString("token-system.messages.token-obtained-title",
                    "§6§lNEW TOKEN OBTAINED");
            String subtitle = plugin.getConfig().getString("token-system.messages.token-obtained-subtitle", "§e%token%")
                    .replace("%token%", token.getName());
            player.sendTitle(title, subtitle, 10, 70, 20);

            player.sendMessage(plugin.getConfig().getString("token-system.messages.token-obtained",
                    "§a§l[!] You obtained the %token% token!").replace("%token%", token.getName()));

            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
            player.spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.1);
        }

        plugin.getLogger().info("Player " + data.getName() + " obtained token: " + tokenId);
    }

    /**
     * Activate a token for a player
     */
    public boolean activateToken(UUID uuid, String tokenId) {
        PlayerData data = dataManager.getPlayerData(uuid);
        Player player = Bukkit.getPlayer(uuid);

        if (player == null) {
            return false;
        }

        // Check if player owns the token
        if (!data.hasToken(tokenId)) {
            player.sendMessage("§cYou don't own this token!");
            return false;
        }

        HeroToken token = getToken(tokenId);
        if (token == null) {
            player.sendMessage("§cInvalid token!");
            return false;
        }

        // Deactivate current token if any
        if (data.getActiveToken() != null) {
            deactivateToken(uuid);
        }

        // Activate new token
        data.setActiveToken(tokenId);
        dataManager.savePlayerData(uuid, data);

        // Apply effects
        applyTokenEffects(player, token, data);

        // NOTE: Skin is now changed only when using abilities
        // skinManager.applySkin(player, token.getSkinUrl());

        // Initialize ability progress if not exists
        if (!data.getAbilityProgress().containsKey(tokenId)) {
            data.setAbilityProgress(tokenId, new PlayerData.AbilityProgress());
            dataManager.savePlayerData(uuid, data);
        }

        // Send messages
        String title = plugin.getConfig().getString("token-system.messages.token-activated-title",
                "§d§lTOKEN ACTIVATED");
        String subtitle = plugin.getConfig().getString("token-system.messages.token-activated-subtitle", "§e%token%")
                .replace("%token%", token.getName());
        player.sendTitle(title, subtitle, 10, 60, 20);

        player.sendMessage(plugin.getConfig().getString("token-system.messages.token-activated",
                "§a§l[!] %token% token activated!").replace("%token%", token.getName()));

        player.playSound(player.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 1.0f);

        return true;
    }

    /**
     * Deactivate current token for a player
     */
    public void deactivateToken(UUID uuid) {
        PlayerData data = dataManager.getPlayerData(uuid);
        Player player = Bukkit.getPlayer(uuid);

        if (data.getActiveToken() == null) {
            return; // No active token
        }

        data.setActiveToken(null);
        dataManager.savePlayerData(uuid, data);

        if (player != null) {
            // Clear effects
            for (PotionEffect effect : player.getActivePotionEffects()) {
                player.removePotionEffect(effect.getType());
            }

            // Reset attributes
            resetPlayerAttributes(player);

            // Restore original skin if not already handled by ability end
            // skinManager.restoreOriginalSkin(player);

            player.sendMessage("§7Token deactivated");
        }
    }

    /**
     * Apply token effects to a player
     */
    private void applyTokenEffects(Player player, HeroToken token, PlayerData data) {
        // Apply passive potion effects
        for (PotionEffect effect : token.getPassiveEffects()) {
            player.addPotionEffect(effect);
        }

        // Apply attribute modifiers
        if (token.getMaxHealth() > 0) {
            var healthAttr = player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH);
            if (healthAttr != null) {
                healthAttr.setBaseValue(token.getMaxHealth());
                player.setHealth(Math.min(player.getHealth(), token.getMaxHealth()));
            }
        }

        if (token.getAttackDamage() > 0) {
            var attackAttr = player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_ATTACK_DAMAGE);
            if (attackAttr != null) {
                attackAttr.setBaseValue(token.getAttackDamage());
            }
        }

        if (token.getMovementSpeed() > 0) {
            var speedAttr = player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MOVEMENT_SPEED);
            if (speedAttr != null) {
                speedAttr.setBaseValue(token.getMovementSpeed());
            }
        }
    }

    /**
     * Reset player attributes to default
     */
    private void resetPlayerAttributes(Player player) {
        var healthAttr = player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH);
        if (healthAttr != null) {
            healthAttr.setBaseValue(20.0);
            player.setHealth(Math.min(player.getHealth(), 20.0));
        }

        var attackAttr = player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_ATTACK_DAMAGE);
        if (attackAttr != null) {
            attackAttr.setBaseValue(1.0);
        }

        var speedAttr = player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(0.1);
        }
    }

    /**
     * Check if player has active token
     */
    public boolean hasActiveToken(UUID uuid) {
        return dataManager.getPlayerData(uuid).getActiveToken() != null;
    }

    /**
     * Get active token for a player
     */
    public HeroToken getActiveToken(UUID uuid) {
        String tokenId = dataManager.getPlayerData(uuid).getActiveToken();
        return tokenId != null ? getToken(tokenId) : null;
    }

    /**
     * Steal token from a player (called on death if enabled)
     */
    public void stealToken(UUID victimUuid, UUID killerUuid) {
        PlayerData victimData = dataManager.getPlayerData(victimUuid);
        String activeToken = victimData.getActiveToken();

        if (activeToken == null) {
            return; // No active token
        }

        HeroToken token = getToken(activeToken);
        if (token == null || !token.isTradeable()) {
            return; // Can't steal this token
        }

        // Remove from victim
        victimData.removeToken(activeToken);
        victimData.setActiveToken(null);
        dataManager.savePlayerData(victimUuid, victimData);

        // Give to killer
        giveToken(killerUuid, activeToken, "stolen");

        // Notify players
        Player victim = Bukkit.getPlayer(victimUuid);
        Player killer = Bukkit.getPlayer(killerUuid);

        if (victim != null) {
            victim.sendMessage(plugin.getConfig().getString("token-system.messages.token-stolen",
                    "§c§l[!] Your %token% token was stolen!").replace("%token%", token.getName()));
        }

        if (killer != null) {
            killer.sendMessage(plugin.getConfig().getString("token-system.messages.token-steal-success",
                    "§a§l[!] You stole the %token% token!").replace("%token%", token.getName()));
        }
    }

    /**
     * Withdraw active token to an item
     */
    public void withdrawActiveToken(Player player) {
        UUID uuid = player.getUniqueId();
        PlayerData data = dataManager.getPlayerData(uuid);
        String activeTokenId = data.getActiveToken();

        if (activeTokenId == null) {
            return;
        }

        HeroToken token = getToken(activeTokenId);
        if (token == null)
            return;

        // Check inventory space
        if (player.getInventory().firstEmpty() == -1) {
            player.sendMessage("§cInventory full! Cannot withdraw token.");
            return;
        }

        // Deactivate token
        deactivateToken(uuid);

        // Remove from owned tokens and give item
        data.removeToken(activeTokenId);
        dataManager.savePlayerData(uuid, data);

        // Give item
        player.getInventory().addItem(getTokenItem(activeTokenId));
        player.sendMessage("§aYou withdrew your " + token.getName() + " Token!");
    }

    /**
     * Get ItemStack for a token
     */
    public org.bukkit.inventory.ItemStack getTokenItem(String tokenId) {
        HeroToken token = getToken(tokenId);
        if (token == null)
            return null;

        org.bukkit.inventory.ItemStack item = new org.bukkit.inventory.ItemStack(Material.NETHER_STAR);
        org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            String rarityColor = "§f";
            if (token.getRarity().equalsIgnoreCase("legendary"))
                rarityColor = "§6";
            else if (token.getRarity().equalsIgnoreCase("epic"))
                rarityColor = "§5";
            else if (token.getRarity().equalsIgnoreCase("rare"))
                rarityColor = "§b";

            meta.setDisplayName(rarityColor + "§l" + token.getName() + " Token");

            List<String> lore = new ArrayList<>();
            lore.add("§7Rarity: " + rarityColor + token.getRarity().toUpperCase());
            lore.add("");
            lore.add("§7Right-click to activate!");

            meta.setLore(lore);
            meta.getPersistentDataContainer().set(
                    new NamespacedKey(plugin, "hero_token_id"),
                    org.bukkit.persistence.PersistentDataType.STRING,
                    tokenId);

            if (token.getModelData() > 0) {
                meta.setCustomModelData(token.getModelData());
            }

            item.setItemMeta(meta);
        }

        return item;
    }

    /**
     * Get a random token based on rarity
     */
    public HeroToken getRandomToken() {
        if (tokens.isEmpty())
            return null;

        // Weights
        Map<String, Integer> weights = new HashMap<>();
        weights.put("legendary", 5);
        weights.put("epic", 15);
        weights.put("rare", 30);
        weights.put("common", 50);

        List<HeroToken> weightedList = new ArrayList<>();
        for (HeroToken token : tokens.values()) {
            int weight = weights.getOrDefault(token.getRarity().toLowerCase(), 50);
            for (int i = 0; i < weight; i++) {
                weightedList.add(token);
            }
        }

        if (weightedList.isEmpty())
            return null;
        return weightedList.get(new Random().nextInt(weightedList.size()));
    }
}
