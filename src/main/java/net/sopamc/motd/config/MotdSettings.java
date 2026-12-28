package net.sopamc.motd.config;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jetbrains.annotations.NotNull;

public record MotdSettings(
        @NotNull String lineOne,
        @NotNull String lineTwo,
        @NotNull List<String> variantLinesOne,
        @NotNull List<String> variantLinesTwo,
        boolean center,
        int widthPixels,
        int maxPlayers,
        boolean sampleEnabled,
        @NotNull List<String> sample,
        boolean customVersionEnabled,
        @NotNull String customVersionText,
        @NotNull String minimumVersion,
        @NotNull String unsupportedVersionText,
        @NotNull String iconDirectory,
        @NotNull List<String> iconFiles,
        @NotNull IconMode iconMode,
        @NotNull Maintenance maintenance,
        @NotNull Messages messages,
        @NotNull Map<String, String> skins) {

    public enum IconMode {
        FIXED,
        RANDOM,
        ROTATE
    }

    public enum MaintenanceIconMode {
        GRAYSCALE,
        IMAGE
    }

    public record Maintenance(
            @NotNull String lineOne,
            @NotNull String lineTwo,
            @NotNull List<String> sample,
            @NotNull String versionText,
            @NotNull MaintenanceIconMode iconMode,
            @NotNull String iconFile,
            @NotNull String kickMessage,
            boolean kickOnlineOnEnable) {}

    public record Messages(
            @NotNull String reloaded,
            @NotNull String reloadFailed,
            @NotNull String maintenanceEnabled,
            @NotNull String maintenanceDisabled,
            @NotNull String maintenanceAlreadyEnabled,
            @NotNull String maintenanceAlreadyDisabled,
            @NotNull String maintenanceStatusOn,
            @NotNull String maintenanceStatusOff,
            @NotNull String playerAdded,
            @NotNull String playerAlreadyAllowed,
            @NotNull String playerRemoved,
            @NotNull String playerNotAllowed,
            @NotNull String stateSaveFailed,
            @NotNull String usageMotd,
            @NotNull String usageMaintenance) {}

    public static @NotNull MotdSettings read(@NotNull ConfigReader reader) {
        final var maxPlayers = reader.integer("players.max");

        if (maxPlayers < 0) {
            throw new ConfigException("key 'players.max' cannot be negative");
        }

        final var iconFiles = reader.stringList("icon.files");

        if (iconFiles.isEmpty()) {
            throw new ConfigException("key 'icon.files' needs at least one file");
        }

        final var variantLinesOne = reader.stringList("motd.variants-line-1");
        final var variantLinesTwo = reader.stringList("motd.variants-line-2");

        if (variantLinesOne.size() != variantLinesTwo.size()) {
            throw new ConfigException("keys 'motd.variants-line-1' and 'motd.variants-line-2' need the same"
                    + " number of entries (" + variantLinesOne.size() + " and "
                    + variantLinesTwo.size() + ")");
        }

        return new MotdSettings(
                reader.string("motd.line-1"),
                reader.string("motd.line-2"),
                variantLinesOne,
                variantLinesTwo,
                reader.bool("motd.center"),
                reader.integer("motd.width-pixels"),
                maxPlayers,
                reader.bool("players.sample-enabled"),
                reader.stringList("players.sample"),
                reader.bool("version.custom-text-enabled"),
                reader.string("version.text"),
                reader.string("version.minimum"),
                reader.string("version.unsupported-text"),
                reader.string("icon.directory"),
                iconFiles,
                parseEnum(reader.string("icon.mode"), IconMode.values(), "icon.mode"),
                new Maintenance(
                        reader.string("maintenance.line-1"),
                        reader.string("maintenance.line-2"),
                        reader.stringList("maintenance.sample"),
                        reader.string("maintenance.version-text"),
                        parseEnum(
                                reader.string("maintenance.icon-mode"),
                                MaintenanceIconMode.values(),
                                "maintenance.icon-mode"),
                        reader.string("maintenance.icon-file"),
                        reader.string("maintenance.kick-message"),
                        reader.bool("maintenance.kick-online-on-enable")),
                new Messages(
                        reader.string("messages.reloaded"),
                        reader.string("messages.reload-failed"),
                        reader.string("messages.maintenance-enabled"),
                        reader.string("messages.maintenance-disabled"),
                        reader.string("messages.maintenance-already-enabled"),
                        reader.string("messages.maintenance-already-disabled"),
                        reader.string("messages.maintenance-status-on"),
                        reader.string("messages.maintenance-status-off"),
                        reader.string("messages.player-added"),
                        reader.string("messages.player-already-allowed"),
                        reader.string("messages.player-removed"),
                        reader.string("messages.player-not-allowed"),
                        reader.string("messages.state-save-failed"),
                        reader.string("messages.usage-motd"),
                        reader.string("messages.usage-maintenance")),
                reader.stringTable("skins"));
    }

    private static <E extends Enum<E>> @NotNull E parseEnum(
            @NotNull String text, @NotNull E[] values, @NotNull String path) {
        for (final var value : values) {
            if (value.name().equals(text.trim().toUpperCase(Locale.ROOT))) {
                return value;
            }
        }

        throw new ConfigException("key '" + path + "' has unknown value '" + text + "'");
    }
}
