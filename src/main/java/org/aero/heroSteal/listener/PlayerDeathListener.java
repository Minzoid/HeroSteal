
package org.aero.heroSteal.listener;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.manager.*;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

/**
 * Handles player death events - ability progression tracking, drops logic
 */
public class PlayerDeathListener implements Listener {

    private final HeroSteal plugin;
    private final AbilityManager abilityManager;
    private final TokenManager tokenManager;
    private final StoryManager storyManager;

    private final Map<UUID, List<ItemStack>> itemsToRestore = new HashMap<>();
    private final NamespacedKey tokenKey;

    public PlayerDeathListener(HeroSteal plugin, AbilityManager abilityManager,
            TokenManager tokenManager, StoryManager storyManager) {
        this.plugin = plugin;
        this.abilityManager = abilityManager;
        this.tokenManager = tokenManager;
        this.storyManager = storyManager;
        this.tokenKey = new NamespacedKey(plugin, "hero_token_id");
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();

        // 1. Ability Progression (Kill Credit)
        if (killer != null) {
            abilityManager.onPlayerKill(killer.getUniqueId());
        }

        // 2. Token Drops Logic
        // "The token will not drop by natural death... But if a mob or Player kill that
        // player the token will drop"
        EntityDamageEvent lastDamage = victim.getLastDamageCause();
        boolean causedByEntity = false;

        if (lastDamage != null) {
            EntityDamageEvent.DamageCause cause = lastDamage.getCause();
            if (cause == EntityDamageEvent.DamageCause.ENTITY_ATTACK ||
                    cause == EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK ||
                    cause == EntityDamageEvent.DamageCause.PROJECTILE ||
                    cause == EntityDamageEvent.DamageCause.MAGIC ||
                    cause == EntityDamageEvent.DamageCause.WITHER) { // Wither effect is mob usually
                causedByEntity = true;
            }
        }

        // If caused by entity, we let it drop.
        // If NOT caused by entity (Natural), we keep it.
        if (!causedByEntity) {
            List<ItemStack> toKeep = new ArrayList<>();
            Iterator<ItemStack> it = event.getDrops().iterator();

            while (it.hasNext()) {
                ItemStack item = it.next();
                if (isHeroToken(item)) {
                    toKeep.add(item);
                    it.remove();
                }
            }

            if (!toKeep.isEmpty()) {
                itemsToRestore.put(victim.getUniqueId(), toKeep);
            }
        }

        // Note: remove legacy token stealing logic (db transfer)
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        if (itemsToRestore.containsKey(uuid)) {
            List<ItemStack> items = itemsToRestore.remove(uuid);
            for (ItemStack item : items) {
                event.getPlayer().getInventory().addItem(item);
            }
        }
    }

    private boolean isHeroToken(ItemStack item) {
        if (item == null || !item.hasItemMeta())
            return false;
        return item.getItemMeta().getPersistentDataContainer().has(tokenKey, PersistentDataType.STRING);
    }
}
