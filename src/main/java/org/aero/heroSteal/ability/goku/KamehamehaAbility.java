package org.aero.heroSteal.ability.goku;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.HeroCharacter.AbilityType;
import org.aero.heroSteal.ability.HeroAbility;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Goku's Kamehameha - Fires fireballs
 * Gives player the Kamehameha Rod item
 */
public class KamehamehaAbility implements HeroAbility {

    @Override
    public void execute(Player player, HeroSteal plugin) {
        // Give Kamehameha Rod item
        ItemStack blazeRod = new ItemStack(Material.BLAZE_ROD);
        ItemMeta meta = blazeRod.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§e⚡ Kamehameha Rod");
            blazeRod.setItemMeta(meta);
        }

        player.getInventory().addItem(blazeRod);
        player.sendMessage("§e✦ Left-click with the Blaze Rod to fire Kamehameha!");
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
    }

    @Override
    public String getName() {
        return "Kamehameha";
    }

    @Override
    public AbilityType getType() {
        return AbilityType.KAMEHAMEHA;
    }
}
