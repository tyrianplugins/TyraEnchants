package com.tyrianplugins.tyraenchants;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.constructor.SafeConstructor;

/**
 * A yml file of the plugin folder. Anything missing in it comes from the copy inside the jar.
 * Reads the file without Bukkit, because enchantments are registered before Bukkit is ready.
 */
final class Yaml {

    private final Map<String, Object> values;

    private Yaml(final Map<String, Object> values) {
        this.values = values;
    }

    /** Creates the file if it doesn't exist yet. */
    static Yaml load(final Path folder, final String name) throws IOException {
        final Path file = folder.resolve(name);
        if (Files.notExists(file)) {
            Files.createDirectories(file.getParent());
            try (InputStream bundled = bundled(name)) {
                Files.copy(bundled, file);
            }
        }
        final Map<String, Object> values = defaults(name).values;
        try (Reader reader = Files.newBufferedReader(file)) {
            values.putAll(parse(reader));
        }
        return new Yaml(values);
    }

    static Yaml defaults(final String name) throws IOException {
        try (Reader reader = new InputStreamReader(bundled(name), StandardCharsets.UTF_8)) {
            return new Yaml(parse(reader));
        }
    }

    private static InputStream bundled(final String name) throws IOException {
        final InputStream stream = Yaml.class.getResourceAsStream("/" + name);
        if (stream == null) {
            throw new IOException(name + " is not part of the plugin");
        }
        return stream;
    }

    private static Map<String, Object> parse(final Reader reader) {
        final Map<String, Object> result = new LinkedHashMap<>();
        final Object root = new org.yaml.snakeyaml.Yaml(new SafeConstructor(new LoaderOptions())).load(reader);
        if (root instanceof final Map<?, ?> map) {
            flatten("", map, result);
        } else if (root != null) {
            throw new IllegalArgumentException("this is not a settings file");
        }
        return result;
    }

    private static void flatten(final String prefix, final Map<?, ?> map, final Map<String, Object> result) {
        map.forEach((key, value) -> {
            if (value instanceof final Map<?, ?> child) {
                flatten(prefix + key + ".", child, result);
            } else if (value != null) {
                result.put(prefix + key, value);
            }
        });
    }

    String text(final String key) {
        return String.valueOf(this.values.getOrDefault(key, key));
    }

    boolean flag(final String key) {
        if (this.values.get(key) instanceof final Boolean flag) {
            return flag;
        }
        throw new IllegalArgumentException(key + " must be true or false");
    }

    int integer(final String key, final int min, final int max) {
        return number(key, this.values.get(key), min, max).intValue();
    }

    List<Integer> integers(final String key, final int min, final int max) {
        return this.numbers(key, min, max).stream().map(Number::intValue).toList();
    }

    List<Double> decimals(final String key, final double min, final double max) {
        return this.numbers(key, min, max).stream().map(Number::doubleValue).toList();
    }

    private List<Number> numbers(final String key, final double min, final double max) {
        if (!(this.values.get(key) instanceof final List<?> list) || list.isEmpty() || list.size() > 255) {
            throw new IllegalArgumentException(key + " must be a list of numbers, like [1, 2]");
        }
        return list.stream().map(value -> number(key, value, min, max)).toList();
    }

    private static Number number(final String key, final Object value, final double min, final double max) {
        if (value instanceof final Number number && number.doubleValue() >= min && number.doubleValue() <= max) {
            return number;
        }
        throw new IllegalArgumentException(key + ": " + value + " is not a number from " + min + " to " + max);
    }

    List<String> texts(final String key) {
        if (this.values.get(key) instanceof final List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        throw new IllegalArgumentException(key + " must be a list, like [a, b]");
    }
}
