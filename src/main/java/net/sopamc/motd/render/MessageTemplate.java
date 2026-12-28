package net.sopamc.motd.render;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A MiniMessage text parsed ahead of time.
 *
 * Without {@code <online>} or {@code <max>} it is parsed once and
 * {@link #render} returns the same instance, so a ping costs nothing for it.
 */
public final class MessageTemplate {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private final String raw;
    private final int centerWidth;
    private final @NotNull TagResolver extraResolver;
    private final @NotNull ObjectSupport objectSupport;
    private final @Nullable Component fixed;

    private MessageTemplate(
            @NotNull String raw,
            int centerWidth,
            @NotNull TagResolver extraResolver,
            @NotNull ObjectSupport objectSupport) {
        this.raw = raw;
        this.centerWidth = centerWidth;
        this.extraResolver = extraResolver;
        this.objectSupport = objectSupport;

        this.fixed = hasPlaceholders(raw) ? null : build(raw, centerWidth, extraResolver, objectSupport);
    }

    /**
     * A {@code centerWidth} above zero centers the rendered text in an area of that
     * many pixels.
     *
     * The {@code extraResolver} adds tags such as {@code <skin:name>}.
     */
    public static @NotNull MessageTemplate of(
            @NotNull String raw, int centerWidth, @NotNull TagResolver extraResolver) {
        return new MessageTemplate(raw, centerWidth, extraResolver, ObjectSupport.ALL);
    }

    /**
     * Same as {@link #of}, for a client that draws only some object components: the
     * others are removed, the edges trimmed and the line centered for what is left.
     */
    public static @NotNull MessageTemplate of(
            @NotNull String raw,
            int centerWidth,
            @NotNull TagResolver extraResolver,
            @NotNull ObjectSupport objectSupport) {
        return new MessageTemplate(raw, centerWidth, extraResolver, objectSupport);
    }

    public boolean isDynamic() {
        return this.fixed == null;
    }

    public boolean isBlank() {
        return this.raw.isBlank();
    }

    public @NotNull Component render(int online, int max) {
        if (this.fixed != null) {
            return this.fixed;
        }

        return build(
                this.raw,
                this.centerWidth,
                TagResolver.resolver(
                        Placeholder.unparsed("online", Integer.toString(online)),
                        Placeholder.unparsed("max", Integer.toString(max)),
                        this.extraResolver),
                this.objectSupport);
    }

    private static boolean hasPlaceholders(@NotNull String raw) {
        return raw.contains("<online>") || raw.contains("<max>");
    }

    private static @NotNull Component build(
            @NotNull String raw, int centerWidth, @NotNull TagResolver resolver, @NotNull ObjectSupport objectSupport) {
        final var deserialized = MINI_MESSAGE.deserialize(raw, resolver);

        final var parsed = switch (objectSupport) {
            case ALL -> deserialized;
            case SPRITES_ONLY -> ObjectStripping.stripHeadsAndTrim(deserialized);
            case NONE -> ObjectStripping.stripAndTrim(deserialized);
        };

        return centerWidth > 0 ? LineCentering.center(parsed, centerWidth) : parsed;
    }
}
