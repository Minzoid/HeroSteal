package org.aero.heroSteal.listener;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.manager.AbilityManager;
import org.aero.heroSteal.manager.DataManager;
import org.aero.heroSteal.manager.TokenManager;
import org.aero.heroSteal.model.HeroToken;
import org.aero.heroSteal.model.HeroToken.TokenAbility;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public class TokenInteractListener implements Listener {

    private final HeroSteal plugin;
    private final DataManager dataManager;
    private final TokenManager tokenManager;
    private final AbilityManager abilityManager;
    private final NamespacedKey tokenKey;

    public TokenInteractListener(HeroSteal plugin, DataManager dataManager, TokenManager tokenManager,
            AbilityManager abilityManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.tokenManager = tokenManager;
        this.abilityManager = abilityManager;
        this.tokenKey = new NamespacedKey(plugin, "hero_token_id");
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        // Only handle item interactions
        if (!event.hasItem())
            return;

        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta())
            return;

        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        if (!pdc.has(tokenKey, PersistentDataType.STRING))
            return;

        // Cancel default use (don't place block or consume immediately)
        // But allow Left Click (for hitting entities?) - wait,
        // Action.LEFT_CLICK_AIR/BLOCK
        // If we cancel LEFT_CLICK, they can't hit players?
        // Actually, we should only process the ability logic, maybe cancel if it's a
        // specific action that needs cancelling.
        // For shift-right click, definitely cancel.
        // For Left Click, proceed but maybe don't cancel event so they can still hit?
        // But user says "By left click ... activity activate".
        // It's usually annoying if you trigger ability every time you hit someone.
        // Usually detection is "Left Click AIR" vs "Left Click BLOCK".
        // Or "Left Click" generally.
        // Let's implement strictly on clicks.

        String tokenId = pdc.get(tokenKey, PersistentDataType.STRING);
        Player player = event.getPlayer();
        HeroToken token = tokenManager.getToken(tokenId);

        if (token == null)
            return;

        // Check if this token is currently active
        boolean isActive = false;
        HeroToken activeToken = tokenManager.getActiveToken(player.getUniqueId());
        if (activeToken != null && activeToken.getId().equals(tokenId)) {
            isActive = true;
        }

        // Activation Logic (Right Click to Equip/Activate if not active)
        if (!isActive
                && (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK)) {
            // Grant ownership if missing (Pickup logic)
            if (!dataManager.getPlayerData(player.getUniqueId()).hasToken(tokenId)) {
                tokenManager.giveToken(player.getUniqueId(), tokenId, "pickup");
            }

            // Activate
            tokenManager.activateToken(player.getUniqueId(), tokenId);
            event.setCancelled(true);
            return; // Prevent ability usage on the same click as activation
        }

        // If not active and they Left Clicked, maybe warn them?
        // Or just let them activate it with Right Click first.
        if (!isActive) {
            player.sendMessage("§eRight-click to activate this token first!");
            return;
        }

        // Determine Form/Tier based on input
        int formToActivate = -1;

        if (event.getAction() == Action.LEFT_CLICK_AIR || event.getAction() == Action.LEFT_CLICK_BLOCK) {
            // Left Click: Form 1
            formToActivate = 1;
        } else if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            if (player.isSneaking()) {
                formToActivate = 3;
            } else {
                formToActivate = 2;
            }
            event.setCancelled(true); // Cancel block placement/eating
        }

        if (formToActivate == -1)
            return;

        // Get abilities
        List<TokenAbility> abilities = token.getAbilities();
        // Sort by tier to ensure mapping? Assuming list is ordered or we find by tier.

        TokenAbility targetAbility = null;
        for (TokenAbility a : abilities) {
            if (a.getTier() == formToActivate) {
                targetAbility = a;
                break;
            }
        }

        if (targetAbility == null) {
            // No ability for this form/tier
            // Maybe notify?
            return;
        }

        // Execute Ability
        // Logic for "Can't activate another form while active" should be in
        // AbilityManager
        abilityManager.attemptAbility(player, tokenId, targetAbility);
    }
}
