package com.tyrianplugins.tyraenchants;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.data.EnchantmentRegistryEntry.EnchantmentCost;
import io.papermc.paper.registry.event.RegistryEvents;
import io.papermc.paper.registry.keys.tags.ItemTypeTagKeys;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import org.bukkit.inventory.EquipmentSlotGroup;

/** Adds the enchantments while the server starts, the only time Minecraft accepts them. */
public final class TyraEnchantsBootstrap implements PluginBootstrap {

    @Override
    public void bootstrap(final BootstrapContext context) {
        final Settings settings = settings(context);
        final Messages messages = messages(context, settings);
        context.getLifecycleManager().registerEventHandler(RegistryEvents.ENCHANTMENT.compose().newHandler(event -> {
            for (final TyraEnchant enchant : TyraEnchant.values()) {
                event.registry().register(TypedKey.create(RegistryKey.ENCHANTMENT, enchant.key), builder -> builder
                    .description(messages.get("enchant-" + enchant.id))
                    .supportedItems(event.getOrCreateTag(ItemTypeTagKeys.PICKAXES))
                    .maxLevel(enchant.maxLevel(settings))
                    .anvilCost(4)
                    // Only for enchanting tables, which don't offer these: they are in none of Minecraft's tags.
                    .weight(1)
                    .minimumCost(EnchantmentCost.of(20, 10))
                    .maximumCost(EnchantmentCost.of(60, 10))
                    .activeSlots(EquipmentSlotGroup.MAINHAND));
            }
        }));
    }

    // A mistake in a file must not take the enchantments away: pickaxes would lose them.

    private static Settings settings(final BootstrapContext context) {
        final Path folder = context.getDataDirectory();
        try {
            return Settings.from(Yaml.load(folder, "config.yml"));
        } catch (final IOException | RuntimeException ex) {
            context.getLogger().error("config.yml has a mistake, using the default settings: {}", ex.getMessage());
            return Settings.from(defaults("config.yml"));
        }
    }

    private static Messages messages(final BootstrapContext context, final Settings settings) {
        final String file = Messages.file(settings);
        try {
            return new Messages(Yaml.load(context.getDataDirectory(), file));
        } catch (final IOException | RuntimeException ex) {
            context.getLogger().error("{} has a mistake, using the default texts: {}", file, ex.getMessage());
            return new Messages(defaults(file));
        }
    }

    static Yaml defaults(final String file) {
        try {
            return Yaml.defaults(file);
        } catch (final IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
