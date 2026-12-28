package net.sopamc.motd.ping;

import com.velocitypowered.api.network.ProtocolVersion;
import net.kyori.adventure.text.Component;
import net.sopamc.motd.config.MotdSettings;
import net.sopamc.motd.render.ObjectSupport;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The immutable result of one load.
 *
 * Listeners read it through one volatile field and never see a half built
 * state.
 */
public record MotdSnapshot(
        @NotNull PingProfile normal,
        @NotNull PingProfile maintenance,
        @NotNull PingProfile legacyNormal,
        @NotNull PingProfile legacyMaintenance,
        @NotNull PingProfile headlessNormal,
        @NotNull PingProfile headlessMaintenance,
        @NotNull Component kickMessage,
        boolean kickOnlineOnEnable,
        @NotNull MotdSettings.Messages messages,
        @Nullable ProtocolVersion minimumVersion,
        @Nullable String unsupportedVersionName) {

    /**
     * The version text for a client the network refuses: older than the minimum, or
     * newer than the proxy knows.
     *
     * Null when the client is accepted or the text is turned off.
     */
    public @Nullable String unsupportedVersionName(@NotNull ProtocolVersion client) {
        if (this.unsupportedVersionName == null || this.minimumVersion == null) {
            return null;
        }

        final var refused = client == ProtocolVersion.UNKNOWN || client.lessThan(this.minimumVersion);

        return refused ? this.unsupportedVersionName : null;
    }

    public @NotNull PingProfile profile(boolean maintenanceEnabled) {
        return maintenanceEnabled ? this.maintenance : this.normal;
    }

    /**
     * The profile compiled for what the client draws: without objects (older than
     * 1.21.9), with heads replaced by their fallback (26.1 and later), or whole.
     */
    public @NotNull PingProfile profile(boolean maintenanceEnabled, @NotNull ObjectSupport objectSupport) {
        return switch (objectSupport) {
            case ALL -> profile(maintenanceEnabled);
            case NONE -> maintenanceEnabled ? this.legacyMaintenance : this.legacyNormal;

            case SPRITES_ONLY -> maintenanceEnabled ? this.headlessMaintenance : this.headlessNormal;
        };
    }
}
