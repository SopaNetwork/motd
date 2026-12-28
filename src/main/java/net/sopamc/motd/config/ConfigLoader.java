package net.sopamc.motd.config;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.toml.TomlFormat;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.sopamc.motd.io.AtomicFiles;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

public final class ConfigLoader {

    private static final String TEMPLATE_RESOURCE = "/config.toml";

    private final Path configFile;
    private final Logger logger;
    private final String templateText;
    private final Config templateConfig;

    public ConfigLoader(@NotNull Path configFile, @NotNull Logger logger) {
        this.configFile = configFile;
        this.logger = logger;
        this.templateText = readTemplate();
        this.templateConfig = parse(this.templateText, "built-in defaults");
    }

    /**
     * The shipped defaults alone, used when the very first load fails and there is
     * no snapshot to keep.
     */
    public @NotNull MotdSettings defaults() {
        return MotdSettings.read(new ConfigReader(this.templateConfig, this.templateConfig));
    }

    public @NotNull MotdSettings load() {
        try {
            if (!Files.exists(this.configFile)) {
                AtomicFiles.write(this.configFile, this.templateText);

                this.logger.info("Created {} with the default MOTD", this.configFile.getFileName());
            }

            final var text = Files.readString(this.configFile, StandardCharsets.UTF_8);
            final var user = parse(text, this.configFile.getFileName().toString());
            addMissingKeys(text, user);

            return MotdSettings.read(new ConfigReader(user, this.templateConfig));
        } catch (IOException exception) {
            throw new ConfigException("could not read " + this.configFile.getFileName(), exception);
        }
    }

    // The defaults already cover an absent key at read time, so a failed write only delays the file.
    private void addMissingKeys(@NotNull String text, @NotNull Config user) {
        final var merged = ConfigMerger.mergeMissing(text, this.templateText, user);

        if (merged.equals(text)) {
            return;
        }

        try {
            AtomicFiles.write(this.configFile, merged);
            this.logger.info("Added missing keys to {}", this.configFile.getFileName());
        } catch (IOException exception) {
            this.logger.warn(
                    "Could not add missing keys to {}: {}", this.configFile.getFileName(), exception.getMessage());
        }
    }

    private static @NotNull Config parse(@NotNull String text, @NotNull String origin) {
        try {
            return TomlFormat.instance().createParser().parse(text);
        } catch (RuntimeException exception) {
            throw new ConfigException("invalid TOML in " + origin + ": " + exception.getMessage(), exception);
        }
    }

    private static @NotNull String readTemplate() {
        try (InputStream stream = ConfigLoader.class.getResourceAsStream(TEMPLATE_RESOURCE)) {
            if (stream == null) {
                throw new ConfigException("the plugin jar has no " + TEMPLATE_RESOURCE);
            }

            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new ConfigException("could not read the built-in config", exception);
        }
    }
}
