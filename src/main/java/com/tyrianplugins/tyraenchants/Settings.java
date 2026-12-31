package com.tyrianplugins.tyraenchants;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Material;

/** config.yml */
record Settings(
    String language,
    List<Integer> sizes,
    boolean sneakForSingleBlock,
    boolean keepFloor,
    boolean areaCostsOneBlock,
    boolean breakHarderBlocks,
    boolean showSize,
    Set<String> neverBreak,
    Set<String> disabledWorlds,
    int hasteLevels,
    List<Double> multipliers
) {

    static Settings from(final Yaml yaml) {
        final String language = yaml.text("language");
        if (!Set.of("en", "hu").contains(language)) {
            throw new IllegalArgumentException("language must be en or hu, not " + language);
        }
        return new Settings(
            language,
            yaml.integers("drill.sizes", 1, 9),
            yaml.flag("drill.sneak-for-single-block"),
            yaml.flag("drill.keep-floor"),
            yaml.flag("drill.area-costs-one-block"),
            yaml.flag("drill.break-harder-blocks"),
            yaml.flag("drill.show-size"),
            yaml.texts("drill.never-break").stream()
                .map(name -> name.toLowerCase(Locale.ROOT).replace("minecraft:", "")).collect(Collectors.toSet()),
            Set.copyOf(yaml.texts("drill.disabled-worlds").stream().distinct().toList()),
            yaml.integer("haste.max-level", 1, 10),
            yaml.decimals("xp-boost.multipliers", 0, 1000)
        );
    }

    int size(final int level) {
        return this.sizes.get(Math.min(level, this.sizes.size()) - 1);
    }

    double multiplier(final int level) {
        return this.multipliers.get(Math.min(level, this.multipliers.size()) - 1);
    }

    boolean mayBreak(final Material type) {
        return !this.neverBreak.contains(type.getKey().getKey());
    }
}
