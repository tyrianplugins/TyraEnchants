package com.tyrianplugins.tyraenchants;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import java.io.IOException;
import java.util.Arrays;
import java.util.function.BiConsumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;

/** /tyraenchants */
record TyraEnchantsCommand(TyraEnchants plugin) {

    LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("tyraenchants")
            .requires(source -> source.getSender().hasPermission("tyraenchants.admin"))
            .executes(this::list)
            .then(Commands.literal("add").then(enchant()
                .executes(context -> this.withEnchant(context, (enchant, level) -> this.add(context, enchant, level)))
                .then(level().executes(context -> this.withEnchant(context, (enchant, level) -> this.add(context, enchant, level))))))
            .then(Commands.literal("remove").then(enchant()
                .executes(context -> this.withEnchant(context, (enchant, level) -> this.remove(context, enchant)))))
            .then(Commands.literal("book").then(enchant().then(level()
                .executes(context -> this.withEnchant(context, (enchant, level) -> this.book(context, self(context), enchant, level)))
                .then(player().executes(context -> {
                    final Player target = target(context);
                    return this.withEnchant(context, (enchant, level) -> this.book(context, target, enchant, level));
                })))))
            .then(Commands.literal("pickaxe")
                .executes(context -> this.pickaxe(context, self(context)))
                .then(player().executes(context -> this.pickaxe(context, target(context)))))
            .then(Commands.literal("reload").executes(this::reload))
            .build();
    }

    // ---- arguments ----

    private static RequiredArgumentBuilder<CommandSourceStack, String> enchant() {
        return Commands.argument("enchant", StringArgumentType.word()).suggests((context, builder) -> {
            for (final TyraEnchant enchant : TyraEnchant.values()) {
                if (enchant.id.startsWith(builder.getRemainingLowerCase())) {
                    builder.suggest(enchant.id);
                }
            }
            return builder.buildFuture();
        });
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Integer> level() {
        return Commands.argument("level", IntegerArgumentType.integer(1));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, PlayerSelectorArgumentResolver> player() {
        return Commands.argument("player", ArgumentTypes.player());
    }

    private static Player target(final CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return context.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(context.getSource()).getFirst();
    }

    /** null for the console */
    private static Player self(final CommandContext<CommandSourceStack> context) {
        return context.getSource().getSender() instanceof final Player player ? player : null;
    }

    /** Without a level it is the highest one. */
    private int withEnchant(final CommandContext<CommandSourceStack> context, final BiConsumer<TyraEnchant, Integer> action) {
        final String id = StringArgumentType.getString(context, "enchant");
        final TyraEnchant enchant = Arrays.stream(TyraEnchant.values()).filter(it -> it.id.equalsIgnoreCase(id)).findFirst().orElse(null);
        if (enchant == null) {
            return this.send(context, "unknown-enchant");
        }
        final int max = enchant.enchantment().getMaxLevel();
        final int level = context.getNodes().stream().anyMatch(node -> node.getNode().getName().equals("level"))
            ? IntegerArgumentType.getInteger(context, "level") : max;
        if (level > max) {
            return this.send(context, "level-too-high", Placeholder.unparsed("max", String.valueOf(max)));
        }
        action.accept(enchant, level);
        return Command.SINGLE_SUCCESS;
    }

    // ---- subcommands ----

    private int list(final CommandContext<CommandSourceStack> context) {
        this.send(context, "list-title");
        final Settings settings = this.plugin.settings();
        for (final TyraEnchant enchant : TyraEnchant.values()) {
            for (int level = 1; level <= enchant.enchantment().getMaxLevel(); level++) {
                this.send(context, "list-" + enchant.id,
                    Placeholder.unparsed("level", String.valueOf(level)),
                    Placeholder.unparsed("size", String.valueOf(settings.size(level))),
                    Placeholder.unparsed("multiplier", String.valueOf(settings.multiplier(level))));
            }
        }
        return this.send(context, "list-help");
    }

    private void add(final CommandContext<CommandSourceStack> context, final TyraEnchant enchant, final int level) {
        final ItemStack pickaxe = this.heldPickaxe(context);
        if (pickaxe != null) {
            pickaxe.addUnsafeEnchantment(enchant.enchantment(), level);
            this.send(context, "added", Placeholder.component("enchant", enchant.enchantment().displayName(level)));
        }
    }

    private void remove(final CommandContext<CommandSourceStack> context, final TyraEnchant enchant) {
        final ItemStack pickaxe = this.heldPickaxe(context);
        if (pickaxe != null) {
            final boolean had = pickaxe.removeEnchantment(enchant.enchantment()) > 0;
            this.send(context, had ? "removed" : "not-on-pickaxe", Placeholder.component("enchant", enchant.enchantment().description()));
        }
    }

    private ItemStack heldPickaxe(final CommandContext<CommandSourceStack> context) {
        final Player player = self(context);
        if (player == null) {
            this.send(context, "players-only");
            return null;
        }
        final ItemStack item = player.getInventory().getItemInMainHand();
        if (!Tag.ITEMS_PICKAXES.isTagged(item.getType())) {
            this.send(context, "hold-pickaxe");
            return null;
        }
        return item;
    }

    private void book(final CommandContext<CommandSourceStack> context, final Player target, final TyraEnchant enchant, final int level) {
        final ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        book.editMeta(EnchantmentStorageMeta.class, meta -> meta.addStoredEnchant(enchant.enchantment(), level, false));
        this.give(context, target, book, this.plugin.messages().get("item-book",
            Placeholder.component("enchant", enchant.enchantment().displayName(level))));
    }

    private int pickaxe(final CommandContext<CommandSourceStack> context, final Player target) {
        final ItemStack pickaxe = new ItemStack(Material.NETHERITE_PICKAXE);
        for (final TyraEnchant enchant : TyraEnchant.values()) {
            pickaxe.addUnsafeEnchantment(enchant.enchantment(), enchant.enchantment().getMaxLevel());
        }
        this.give(context, target, pickaxe, this.plugin.messages().get("item-pickaxe"));
        return Command.SINGLE_SUCCESS;
    }

    private void give(final CommandContext<CommandSourceStack> context, final Player target, final ItemStack item, final Component name) {
        if (target == null) {
            this.send(context, "name-a-player");
            return;
        }
        target.give(item); // drops it when the inventory is full
        this.send(context, "given", Placeholder.component("item", name), Placeholder.unparsed("player", target.getName()));
    }

    private int reload(final CommandContext<CommandSourceStack> context) {
        try {
            this.plugin.reload();
            return this.send(context, "reloaded");
        } catch (final IOException | RuntimeException ex) {
            return this.send(context, "reload-failed", Placeholder.unparsed("error", String.valueOf(ex.getMessage())));
        }
    }

    private int send(final CommandContext<CommandSourceStack> context, final String key, final TagResolver... values) {
        context.getSource().getSender().sendMessage(this.plugin.messages().get(key, values));
        return Command.SINGLE_SUCCESS;
    }
}
