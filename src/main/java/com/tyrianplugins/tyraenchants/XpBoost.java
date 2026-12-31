package com.tyrianplugins.tyraenchants;

import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

/** Multiplies the XP of mined blocks, those of the drill included. */
record XpBoost(TyraEnchants plugin) implements Listener {

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(final BlockBreakEvent event) {
        final int xp = event.getExpToDrop();
        if (xp <= 0) {
            return;
        }
        final int level = TyraEnchant.XP_BOOST.level(event.getPlayer().getInventory().getItemInMainHand());
        if (level > 0) {
            event.setExpToDrop(multiply(xp, this.plugin.settings().multiplier(level), ThreadLocalRandom.current().nextDouble()));
        }
    }

    /** 1.5 times 1 XP is sometimes 1 and sometimes 2, so small amounts get the full boost on average. */
    static int multiply(final int xp, final double multiplier, final double random) {
        return (int) Math.floor(xp * multiplier + random);
    }
}
