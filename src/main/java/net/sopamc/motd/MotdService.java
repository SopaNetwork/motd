package net.sopamc.motd;

import java.nio.file.Path;
import java.util.Optional;
import net.sopamc.motd.config.ConfigLoader;
import net.sopamc.motd.config.MotdSettings;
import net.sopamc.motd.icon.IconLibrary;
import net.sopamc.motd.maintenance.MaintenanceState;
import net.sopamc.motd.ping.MotdSnapshot;
import net.sopamc.motd.ping.SnapshotCompiler;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

/**
 * Owns the current snapshot and the maintenance state; the only place that
 * builds a new snapshot.
 */
public final class MotdService {

    private final Path pluginDirectory;
    private final Logger logger;
    private final ConfigLoader configLoader;
    private final MaintenanceState maintenance;

    private volatile MotdSnapshot snapshot;

    public MotdService(@NotNull Path pluginDirectory, @NotNull Path proxyIcon, @NotNull Logger logger) {
        this.pluginDirectory = pluginDirectory;
        this.logger = logger;

        this.configLoader = new ConfigLoader(pluginDirectory.resolve("config.toml"), logger);

        this.maintenance = new MaintenanceState(pluginDirectory.resolve("state.toml"), logger);

        this.maintenance.load();

        IconLibrary.seedDefaultIcon(pluginDirectory.resolve("icons"), proxyIcon, logger);
        this.snapshot = firstSnapshot();
    }

    public @NotNull MotdSnapshot snapshot() {
        return this.snapshot;
    }

    public @NotNull MaintenanceState maintenance() {
        return this.maintenance;
    }

    /**
     * Reloads config and icons.
     *
     * Returns the reason when it failed, and then the previous snapshot stays live.
     */
    public synchronized @NotNull Optional<String> reload() {
        try {
            this.snapshot = compile(this.configLoader.load());
            return Optional.empty();
        } catch (RuntimeException exception) {
            this.logger.error("Could not reload the MOTD, keeping the previous one: {}", exception.getMessage());

            return Optional.of(String.valueOf(exception.getMessage()));
        }
    }

    private @NotNull MotdSnapshot firstSnapshot() {
        try {
            return compile(this.configLoader.load());
        } catch (RuntimeException exception) {
            this.logger.error(
                    "Invalid MOTD config, running on the built-in defaults until it is fixed: {}",
                    exception.getMessage());

            return compile(this.configLoader.defaults());
        }
    }

    private @NotNull MotdSnapshot compile(@NotNull MotdSettings settings) {
        return SnapshotCompiler.compile(
                settings, IconLibrary.load(this.pluginDirectory, settings, this.logger), this.logger);
    }
}
