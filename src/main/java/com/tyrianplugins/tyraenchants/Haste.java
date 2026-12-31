package com.tyrianplugins.tyraenchants;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Gives the effect while the pickaxe is held. It runs out by itself, so stronger or longer effects like beacons stay. */
record Haste(Server server) implements Runnable {

    private static final int DURATION = 30;

    @Override
    public void run() {
        for (final Player player : this.server.getOnlinePlayers()) {
            final int level = TyraEnchant.HASTE.level(player.getInventory().getItemInMainHand());
            if (level > 0) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, DURATION, level - 1, true, false, false));
            }
        }
    }
}
