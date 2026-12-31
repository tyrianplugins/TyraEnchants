package com.tyrianplugins.tyraenchants;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.Locale;
import net.kyori.adventure.key.Key;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;

/** The enchantments of this plugin. They are real ones, so anvils, grindstones, books and /enchant know them. */
enum TyraEnchant {
    DRILL,
    HASTE,
    XP_BOOST;

    final String id = this.name().toLowerCase(Locale.ROOT);
    final Key key = Key.key("tyraenchants", this.id);
    private Enchantment enchantment;

    int maxLevel(final Settings settings) {
        return switch (this) {
            case DRILL -> settings.sizes().size();
            case HASTE -> settings.hasteLevels();
            case XP_BOOST -> settings.multipliers().size();
        };
    }

    /** Only once the server has loaded its enchantments. */
    Enchantment enchantment() {
        if (this.enchantment == null) {
            this.enchantment = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT).getOrThrow(this.key);
        }
        return this.enchantment;
    }

    /** 0 when the item doesn't have it. */
    int level(final ItemStack item) {
        return item == null || item.isEmpty() ? 0 : item.getEnchantmentLevel(this.enchantment());
    }
}
