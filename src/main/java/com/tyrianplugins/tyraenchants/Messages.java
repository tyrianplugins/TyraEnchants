package com.tyrianplugins.tyraenchants;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/** lang/en.yml or lang/hu.yml */
record Messages(Yaml yaml) {

    static String file(final Settings settings) {
        return "lang/" + settings.language() + ".yml";
    }

    Component get(final String key, final TagResolver... values) {
        return MiniMessage.miniMessage().deserialize(this.yaml.text(key), values);
    }
}
