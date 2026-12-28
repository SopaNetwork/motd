package net.sopamc.motd.ping;

import com.velocitypowered.api.proxy.server.ServerPing;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Everything a ping shows that depends only on the online and max counts, built
 * once per pair of counts.
 */
public record PingFrame(
        int online,
        int max,
        @NotNull Component description,
        @NotNull List<ServerPing.SamplePlayer> sample,
        @Nullable String versionName) {}
