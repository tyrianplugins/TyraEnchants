package com.tyrianplugins.tyraenchants;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SettingsTest {

    @TempDir
    Path folder;

    private Settings load(final String text) throws IOException {
        Files.writeString(this.folder.resolve("config.yml"), text);
        return Settings.from(Yaml.load(this.folder, "config.yml"));
    }

    @Test
    void createsTheFile() throws IOException {
        final Settings settings = Settings.from(Yaml.load(this.folder, "config.yml"));
        assertTrue(Files.exists(this.folder.resolve("config.yml")));
        assertEquals(List.of(3, 4, 6), settings.sizes());
        assertEquals(2, settings.hasteLevels());
    }

    @Test
    void missingSettingsAreDefaults() throws IOException {
        final Settings settings = this.load("drill:\n  sizes: [5]\n");
        assertEquals(5, settings.size(1));
        assertEquals(5, settings.size(3)); // a pickaxe from before the list got shorter
        assertEquals(2.0, settings.multiplier(2));
        assertTrue(settings.keepFloor());
        assertEquals(6, this.load("").size(3));
    }

    @Test
    void mistakesAreNamed() {
        assertTrue(assertThrows(IllegalArgumentException.class, () -> this.load("drill:\n  sizes: [50]")).getMessage().contains("drill.sizes"));
        assertThrows(IllegalArgumentException.class, () -> this.load("drill:\n  sizes: []"));
        assertThrows(IllegalArgumentException.class, () -> this.load("language: de"));
        assertThrows(IllegalArgumentException.class, () -> this.load("drill:\n  keep-floor: maybe"));
    }

    @Test
    void xpIsRightOnAverage() {
        assertEquals(1, XpBoost.multiply(1, 1.5, 0.4));
        assertEquals(2, XpBoost.multiply(1, 1.5, 0.6));
        assertEquals(6, XpBoost.multiply(3, 2, 0.99));
    }

    @Test
    void languagesHaveTheSameTextsAndPlaceholders() throws IOException {
        final Pattern line = Pattern.compile("(?m)^([a-z_-]+): '(.*)'$");
        final List<MatchResult> english = line.matcher(resource("en")).results().toList();
        assertTrue(english.size() > 20);
        final Yaml hungarian = Yaml.defaults("lang/hu.yml");
        for (final MatchResult text : english) {
            assertEquals(placeholders(text.group(2)), placeholders(hungarian.text(text.group(1))), text.group(1));
        }
        assertEquals(english.size(), line.matcher(resource("hu")).results().count());
    }

    private static String resource(final String language) throws IOException {
        try (var stream = SettingsTest.class.getResourceAsStream("/lang/" + language + ".yml")) {
            return new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    private static Set<String> placeholders(final String text) {
        return Pattern.compile("<[a-z]+>").matcher(text).results().map(MatchResult::group).collect(Collectors.toSet());
    }
}
