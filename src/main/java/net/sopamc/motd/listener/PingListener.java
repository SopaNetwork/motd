package net.sopamc.motd.listener;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyPingEvent;
import com.velocitypowered.api.network.ProtocolVersion;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.ServerPing;
import net.sopamc.motd.MotdService;
import net.sopamc.motd.render.ObjectSupport;
import org.jetbrains.annotations.NotNull;

public final class PingListener {

    // Negative so every other plugin's ping handler runs first and this one has the last word.
    private static final short LAST_PRIORITY = -100;
    // The protocol number no client speaks: the client then prints the version text instead of the counts.
    private static final int INCOMPATIBLE_PROTOCOL = -1;

    private final ProxyServer proxy;
    private final MotdService service;

    public PingListener(@NotNull ProxyServer proxy, @NotNull MotdService service) {
        this.proxy = proxy;
        this.service = service;
    }

    // Not async: the handler only reads precomputed fields, so a thread hop would cost more than it does.
    @Subscribe(priority = LAST_PRIORITY, async = false)
    public void onProxyPing(@NotNull ProxyPingEvent event) {
        final var clientVersion = event.getConnection().getProtocolVersion();
        final var objectSupport = objectSupport(clientVersion);
        final var snapshot = this.service.snapshot();

        final var profile = snapshot.profile(this.service.maintenance().isEnabled(), objectSupport);

        // Another plugin may have changed the count, so the ping wins over the proxy.
        final var online =
                event.getPing().getPlayers().map(ServerPing.Players::getOnline).orElse(this.proxy.getPlayerCount());

        final var max = profile.resolveMax(this.proxy.getConfiguration().getShowMaxPlayers());

        final var frame = profile.frame(online, max);

        final var builder = event.getPing()
                .asBuilder()
                .description(frame.description())
                .onlinePlayers(online)
                .maximumPlayers(max);

        if (profile.sampleEnabled()) {
            builder.samplePlayers(frame.sample());
        } else {
            builder.clearSamplePlayers();
        }

        // Maintenance or a custom text wins; otherwise a refused client is told which versions to use.
        final var versionName =
                frame.versionName() != null ? frame.versionName() : snapshot.unsupportedVersionName(clientVersion);

        if (versionName != null) {
            builder.version(new ServerPing.Version(INCOMPATIBLE_PROTOCOL, versionName));
        }

        final var favicon = profile.nextFavicon();

        if (favicon != null) {
            builder.favicon(favicon);
        }

        event.setPing(builder.build());
    }

    /**
     * 1.21.9 to 1.21.11 draw heads; 26.1 and later (and a version too new for the
     * proxy to know) filter heads out of the server list and print placeholder
     * text.
     */
    static @NotNull ObjectSupport objectSupport(@NotNull ProtocolVersion version) {
        if (version == ProtocolVersion.UNKNOWN || version.noLessThan(ProtocolVersion.MINECRAFT_26_1)) {
            return ObjectSupport.SPRITES_ONLY;
        }

        return version.noLessThan(ProtocolVersion.MINECRAFT_1_21_9) ? ObjectSupport.ALL : ObjectSupport.NONE;
    }
}
