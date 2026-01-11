package org.aero.heroSteal.ability.naruto;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.HeroCharacter.AbilityType;
import org.aero.heroSteal.ability.HeroAbility;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Naruto's Rasengan - Fires wind charges
 * Gives player the Rasengan Rod item
 */
public class RasenganAbility implements HeroAbility {

    @Override
    public void execute(Player player, HeroSteal plugin) {
        // Give Rasengan Rod item
        ItemStack breezeRod = new ItemStack(Material.BREEZE_ROD);
        ItemMeta meta = breezeRod.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§b🌀 Rasengan Rod");
            breezeRod.setItemMeta(meta);
        }

        player.getInventory().addItem(breezeRod);
        player.sendMessage("§b✦ Right-click with the Rasengan Rod to fire Wind Charges!");
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
    }

    @Override
    public String getName() {
        return "Rasengan";
    }

    @Override
    public AbilityType getType() {
        return AbilityType.RASENGAN;
    }
}
