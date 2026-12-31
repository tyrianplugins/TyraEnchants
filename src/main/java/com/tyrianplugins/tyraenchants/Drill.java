package com.tyrianplugins.tyraenchants;

import java.util.List;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Axis;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/** Mines an area instead of one block. */
final class Drill implements Listener {

    /** Without break-harder-blocks, blocks more than this many times harder than the mined one stay. */
    private static final float HARDER = 10;
    private static final double REACH = 8;

    private final TyraEnchants plugin;
    /** Whose area is being mined right now. Its blocks must not start areas of their own. */
    private Player drilling;

    Drill(final TyraEnchants plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(final BlockBreakEvent event) {
        final Player player = event.getPlayer();
        final Block block = event.getBlock();
        // Other plugins use subclasses to ask whether a block could be broken. Those aren't real breaks.
        if (this.drilling != null || event.getClass() != BlockBreakEvent.class) {
            return;
        }
        final int level = TyraEnchant.DRILL.level(player.getInventory().getItemInMainHand());
        final Settings settings = this.plugin.settings();
        final float hardness = block.getType().getHardness();
        if (level == 0 || hardness <= 0 || !Tag.MINEABLE_PICKAXE.isTagged(block.getType())
            || settings.sneakForSingleBlock() && player.isSneaking()
            || settings.disabledWorlds().contains(block.getWorld().getName())) {
            return;
        }
        final List<Block> area = area(player, block, settings.size(level), settings.keepFloor());
        final float maxHardness = settings.breakHarderBlocks() ? Float.MAX_VALUE : hardness * HARDER;
        // After this block is really gone.
        this.plugin.getServer().getScheduler().runTask(this.plugin, () -> this.mine(player, area, level, maxHardness));
    }

    private static List<Block> area(final Player player, final Block block, final int size, final boolean keepFloor) {
        final RayTraceResult hit = player.rayTraceBlocks(REACH);
        final Axis facing;
        final Vector position;
        if (hit != null && block.equals(hit.getHitBlock()) && hit.getHitBlockFace() != null) {
            facing = axis(hit.getHitBlockFace().getDirection());
            position = hit.getHitPosition().subtract(block.getLocation().toVector());
        } else { // the player looked away already
            facing = axis(player.getEyeLocation().getDirection());
            position = new Vector(1, 1, 1);
        }
        // A little higher, so that standing on something like a dirt path doesn't count as standing in it.
        final int feet = (int) Math.floor(player.getY() + 0.1);
        final int floor = keepFloor ? feet - block.getY() : Integer.MIN_VALUE;
        return Area.around(facing, size, position.getX(), position.getY(), position.getZ(), floor).stream()
            .map(offset -> block.getRelative(offset.x(), offset.y(), offset.z())).toList();
    }

    private static Axis axis(final Vector direction) {
        final double x = Math.abs(direction.getX());
        final double y = Math.abs(direction.getY());
        final double z = Math.abs(direction.getZ());
        return y >= x && y >= z ? Axis.Y : x >= z ? Axis.X : Axis.Z;
    }

    private void mine(final Player player, final List<Block> area, final int level, final float maxHardness) {
        this.drilling = player;
        try {
            for (final Block block : area) {
                final ItemStack tool = player.getInventory().getItemInMainHand();
                if (!player.isOnline() || player.isDead() || !player.getWorld().equals(block.getWorld())
                    || TyraEnchant.DRILL.level(tool) != level || !this.plugin.settings().areaCostsOneBlock() && lastUse(tool)) {
                    return;
                }
                if (this.belongs(block, tool, maxHardness)) {
                    // Like a normal break: asks protection plugins, drops with Fortune or Silk Touch, costs durability.
                    player.breakBlock(block);
                }
            }
        } finally {
            this.drilling = null;
        }
    }

    private boolean belongs(final Block block, final ItemStack tool, final float maxHardness) {
        final Material type = block.getType();
        final float hardness = type.getHardness();
        return Tag.MINEABLE_PICKAXE.isTagged(type) && hardness >= 0 && hardness <= maxHardness
            && this.plugin.settings().mayBreak(type)
            && block.isPreferredTool(tool)
            && !(block.getState(false) instanceof TileState);
    }

    /** The extra blocks never break the pickaxe. */
    private static boolean lastUse(final ItemStack tool) {
        if (!(tool.getItemMeta() instanceof final Damageable meta) || meta.isUnbreakable()) {
            return false;
        }
        final int max = meta.hasMaxDamage() ? meta.getMaxDamage() : tool.getType().getMaxDurability();
        return max - meta.getDamage() <= 1;
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(final PlayerItemDamageEvent event) {
        if (event.getPlayer() == this.drilling && this.plugin.settings().areaCostsOneBlock()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHold(final PlayerItemHeldEvent event) {
        final Settings settings = this.plugin.settings();
        final int level = TyraEnchant.DRILL.level(event.getPlayer().getInventory().getItem(event.getNewSlot()));
        if (level > 0 && settings.showSize()) {
            event.getPlayer().sendActionBar(this.plugin.messages().get(
                settings.sneakForSingleBlock() ? "drill-size-sneak" : "drill-size",
                Placeholder.unparsed("size", String.valueOf(settings.size(level)))));
        }
    }
}
