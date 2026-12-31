# TyraEnchants

Three pickaxe enchantments for Purpur and Paper 1.21.11.

| Enchantment | I | II | III |
|---|---|---|---|
| **Drill** `drill` | 3x3 | 4x4 | 6x6 |
| **Haste** `haste` | Haste I | Haste II | |
| **XP Boost** `xp_boost` | 1.5x | 2x | 3x |

They are real Minecraft enchantments, not text in the lore: books, anvils, grindstones and `/enchant` work with them. Two books of the same level make the next one in an anvil. They can be combined with each other and with Fortune, Silk Touch, Unbreaking and the rest. Players don't find them by themselves, only through commands (or your shop, crates and so on).

## Install

Put the jar from [Releases](https://github.com/tyrianplugins/TyraEnchants/releases) into `plugins` and **restart** the server. Plugin managers like PlugMan can't load it, because Minecraft only accepts new enchantments while it starts.

> **Before you remove the plugin**, make a backup. Without it Minecraft doesn't know the enchantments anymore, and items that have them can be damaged or lost.

## Drill

- The area is one block deep, on the side you hit. 4x4 and 6x6 have no middle block, so they grow toward the part of the block you aim at.
- Sneak to mine only one block.
- Mining a wall doesn't dig into the floor you stand on.
- Every block counts as mined by the player: protection plugins are asked, and Fortune and Silk Touch work as usual.
- The whole area costs 1 durability. With `area-costs-one-block: false` every block costs durability, and the extra blocks never break the pickaxe.
- It takes every block that needs a pickaxe and that yours can mine, obsidian included (`break-harder-blocks: false` stops people from getting obsidian by mining stone). Blocks with contents, like furnaces and spawners, stay.

## Commands

`/tyraenchants` or `/tenchants`, with the permission `tyraenchants.admin` (operators have it).

| Command | |
|---|---|
| `/tenchants` | Lists the enchantments |
| `/tenchants add <enchant> [level]` | Puts it on the pickaxe in your hand, without a level the highest one |
| `/tenchants remove <enchant>` | Takes it off |
| `/tenchants book <enchant> <level> [player]` | Gives a book |
| `/tenchants pickaxe [player]` | Gives a netherite pickaxe with all three at the highest level |
| `/tenchants reload` | Reloads the config |

For shops and kits: `/give <player> diamond_pickaxe[enchantments={"tyraenchants:drill":2,"tyraenchants:haste":2}]`

## Config

`plugins/TyraEnchants/config.yml` has the sizes, levels, XP multipliers, durability rules and disabled worlds, all explained there. `language: hu` makes it Hungarian. Texts are in `lang/`.

## Build

GitHub Actions builds every push, runs the tests and lets a bot mine on a real Purpur server. A new version in `build.gradle.kts` with its section in `CHANGELOG.md` becomes a release. By hand: `./gradlew build` with JDK 25.
