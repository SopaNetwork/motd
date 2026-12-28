package net.sopamc.motd.ping;

import com.velocitypowered.api.proxy.server.ServerPing;
import com.velocitypowered.api.util.Favicon;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReferenceArray;
import net.kyori.adventure.text.Component;
import net.sopamc.motd.config.MotdSettings;
import net.sopamc.motd.render.LegacyText;
import net.sopamc.motd.render.MessageTemplate;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * One complete look of the server list (normal or maintenance), compiled on
 * load.
 *
 * It holds one or more variants of the two MOTD lines; every ping draws one at
 * random. A ping asks it for a {@link PingFrame}: a field read when the texts
 * have no counters, or when the counts have not changed since that variant's
 * last ping, and one MiniMessage parse when they have.
 */
public final class PingProfile {

    /** The two MOTD lines of one variant. */
    public record Lines(
            @NotNull MessageTemplate lineOne, @NotNull MessageTemplate lineTwo) {}

    private final List<Lines> variants;
    private final List<MessageTemplate> sample;
    private final @Nullable MessageTemplate versionText;
    private final List<Favicon> favicons;
    private final MotdSettings.IconMode iconMode;
    private final int maxPlayers;
    private final boolean sampleEnabled;
    private final AtomicInteger rotation = new AtomicInteger();
    private final @Nullable List<PingFrame> fixedFrames;
    private final AtomicReferenceArray<PingFrame> lastFrames;

    public PingProfile(
            @NotNull List<Lines> variants,
            boolean sampleEnabled,
            @NotNull List<MessageTemplate> sample,
            @Nullable MessageTemplate versionText,
            @NotNull List<Favicon> favicons,
            @NotNull MotdSettings.IconMode iconMode,
            int maxPlayers) {
        if (variants.isEmpty()) {
            throw new IllegalArgumentException("a profile needs at least one variant");
        }

        this.variants = List.copyOf(variants);
        this.sampleEnabled = sampleEnabled;
        this.sample = List.copyOf(sample);
        this.versionText = versionText;
        this.favicons = List.copyOf(favicons);
        this.iconMode = iconMode;
        this.maxPlayers = maxPlayers;
        this.lastFrames = new AtomicReferenceArray<>(this.variants.size());

        this.fixedFrames = isDynamic()
                ? null
                : this.variants.stream().map(lines -> buildFrame(lines, 0, 0)).toList();
    }

    public boolean sampleEnabled() {
        return this.sampleEnabled;
    }

    /**
     * The shown maximum: the configured one, or the proxy's own when the config
     * says 0.
     */
    public int resolveMax(int proxyMax) {
        return this.maxPlayers > 0 ? this.maxPlayers : proxyMax;
    }

    public @NotNull PingFrame frame(int online, int max) {
        final var variant =
                this.variants.size() == 1 ? 0 : ThreadLocalRandom.current().nextInt(this.variants.size());

        if (this.fixedFrames != null) {
            return this.fixedFrames.get(variant);
        }

        final var cached = this.lastFrames.get(variant);

        if (cached != null && cached.online() == online && cached.max() == max) {
            return cached;
        }

        final var built = buildFrame(this.variants.get(variant), online, max);
        this.lastFrames.set(variant, built);
        return built;
    }

    public @Nullable Favicon nextFavicon() {
        final var size = this.favicons.size();

        if (size == 0) {
            return null;
        }

        return switch (this.iconMode) {
            case FIXED -> this.favicons.get(0);
            case RANDOM -> this.favicons.get(ThreadLocalRandom.current().nextInt(size));

            case ROTATE -> this.favicons.get(Math.floorMod(this.rotation.getAndIncrement(), size));
        };
    }

    private boolean isDynamic() {
        return this.variants.stream()
                        .anyMatch(lines ->
                                lines.lineOne().isDynamic() || lines.lineTwo().isDynamic())
                || (this.versionText != null && this.versionText.isDynamic())
                || (this.sampleEnabled && this.sample.stream().anyMatch(MessageTemplate::isDynamic));
    }

    private @NotNull PingFrame buildFrame(@NotNull Lines lines, int online, int max) {
        final var description = Component.text().append(lines.lineOne().render(online, max));

        if (!lines.lineTwo().isBlank()) {
            description.append(Component.newline()).append(lines.lineTwo().render(online, max));
        }

        final var players = new ArrayList<ServerPing.SamplePlayer>(this.sample.size());

        if (this.sampleEnabled) {
            for (var index = 0; index < this.sample.size(); index++) {
                final var name = LegacyText.of(this.sample.get(index).render(online, max));

                players.add(new ServerPing.SamplePlayer(name, new UUID(0L, index)));
            }
        }

        final var version = this.versionText == null ? null : LegacyText.of(this.versionText.render(online, max));

        return new PingFrame(online, max, description.build(), List.copyOf(players), version);
    }
}
