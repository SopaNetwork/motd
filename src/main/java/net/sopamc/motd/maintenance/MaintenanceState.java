package net.sopamc.motd.maintenance;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.toml.TomlFormat;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import net.sopamc.motd.io.AtomicFiles;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

/**
 * Whether maintenance is on and who may join anyway.
 *
 * Kept in its own state.toml and written atomically on every change, so the
 * user's config.toml is never rewritten by a command.
 */
public final class MaintenanceState {

    private final Path stateFile;
    private final Logger logger;
    private final Set<String> allowedNames = ConcurrentHashMap.newKeySet();

    private volatile boolean enabled;

    public MaintenanceState(@NotNull Path stateFile, @NotNull Logger logger) {
        this.stateFile = stateFile;
        this.logger = logger;
    }

    public void load() {
        if (!Files.isRegularFile(this.stateFile)) {
            return;
        }

        try {
            final Config config = TomlFormat.instance()
                    .createParser()
                    .parse(Files.readString(this.stateFile, StandardCharsets.UTF_8));

            this.enabled = Boolean.TRUE.equals(config.get("maintenance.enabled"));

            final Object names = config.get("maintenance.allowed");
            this.allowedNames.clear();

            if (names instanceof List<?> elements) {
                for (final var element : elements) {
                    if (element instanceof String name) {
                        this.allowedNames.add(normalize(name));
                    }
                }
            }
        } catch (IOException | RuntimeException exception) {
            this.logger.error(
                    "Could not read {}, maintenance stays as it was: {}", this.stateFile, exception.getMessage());
        }
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public boolean isAllowed(@NotNull String playerName) {
        return this.allowedNames.contains(normalize(playerName));
    }

    public @NotNull List<String> allowedNames() {
        return List.copyOf(new TreeSet<>(this.allowedNames));
    }

    /**
     * Returns false when the change could not be saved; memory is rolled back so
     * disk and memory agree.
     */
    public synchronized boolean setEnabled(boolean value) {
        final var previous = this.enabled;
        this.enabled = value;

        if (save()) {
            return true;
        }

        this.enabled = previous;
        return false;
    }

    public synchronized boolean allow(@NotNull String playerName) {
        final var added = this.allowedNames.add(normalize(playerName));

        if (added && !save()) {
            this.allowedNames.remove(normalize(playerName));
            return false;
        }

        return true;
    }

    public synchronized boolean disallow(@NotNull String playerName) {
        final var removed = this.allowedNames.remove(normalize(playerName));

        if (removed && !save()) {
            this.allowedNames.add(normalize(playerName));
            return false;
        }

        return true;
    }

    private boolean save() {
        final var config = TomlFormat.newConfig();
        config.set("maintenance.enabled", this.enabled);

        config.set("maintenance.allowed", new ArrayList<>(new TreeSet<>(this.allowedNames)));

        try {
            final var writer = new StringWriter();
            TomlFormat.instance().createWriter().write(config, writer);
            AtomicFiles.write(this.stateFile, writer.toString());
            return true;
        } catch (IOException | RuntimeException exception) {
            this.logger.error("Could not save {}: {}", this.stateFile, exception.getMessage());

            return false;
        }
    }

    private static @NotNull String normalize(@NotNull String playerName) {
        return playerName.toLowerCase(Locale.ROOT);
    }
}
