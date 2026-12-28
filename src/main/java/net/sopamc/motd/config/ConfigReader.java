package net.sopamc.motd.config;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Typed reads over the user's config, falling back to the shipped defaults only
 * for an absent key.
 */
public final class ConfigReader {

    private final UnmodifiableConfig user;
    private final UnmodifiableConfig defaults;

    public ConfigReader(@NotNull UnmodifiableConfig user, @NotNull UnmodifiableConfig defaults) {
        this.user = user;
        this.defaults = defaults;
    }

    public @NotNull String string(@NotNull String path) {
        final var value = value(path);

        if (value instanceof String text) {
            return text;
        }

        throw wrongType(path, "text", value);
    }

    public boolean bool(@NotNull String path) {
        final var value = value(path);

        if (value instanceof Boolean flag) {
            return flag;
        }

        throw wrongType(path, "true or false", value);
    }

    public int integer(@NotNull String path) {
        final var value = value(path);

        if (value instanceof Number number) {
            return number.intValue();
        }

        throw wrongType(path, "number", value);
    }

    public @NotNull List<String> stringList(@NotNull String path) {
        final var value = value(path);

        if (!(value instanceof List<?> elements)) {
            throw wrongType(path, "list of texts", value);
        }

        final var texts = new ArrayList<String>(elements.size());

        for (final var element : elements) {
            if (!(element instanceof String text)) {
                throw wrongType(path, "list of texts", element);
            }

            texts.add(text);
        }

        return List.copyOf(texts);
    }

    /**
     * A table of text values, read from the user's file only: an absent or empty
     * table means no entries, and the defaults never add any.
     */
    public @NotNull Map<String, String> stringTable(@NotNull String path) {
        final @Nullable Object table = this.user.get(path);

        if (table == null) {
            return Map.of();
        }

        if (!(table instanceof UnmodifiableConfig config)) {
            throw wrongType(path, "a table of texts", table);
        }

        final var entries = new LinkedHashMap<String, String>();

        for (final var entry : config.entrySet()) {
            if (!(entry.getValue() instanceof String text)) {
                throw wrongType(path + "." + entry.getKey(), "text", entry.getValue());
            }

            entries.put(entry.getKey(), text.trim());
        }

        return Map.copyOf(entries);
    }

    private @NotNull Object value(@NotNull String path) {
        final @Nullable Object fromUser = this.user.get(path);

        if (fromUser != null) {
            return fromUser;
        }

        final @Nullable Object fromDefaults = this.defaults.get(path);

        if (fromDefaults != null) {
            return fromDefaults;
        }

        throw new ConfigException("missing key '" + path + "'");
    }

    private static @NotNull ConfigException wrongType(
            @NotNull String path, @NotNull String expected, @Nullable Object actual) {
        final var found = actual == null ? "nothing" : actual.getClass().getSimpleName();

        return new ConfigException("key '" + path + "' must be " + expected + " but is " + found);
    }
}
