package net.sopamc.motd.render;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.object.ObjectContents;
import net.kyori.adventure.text.object.PlayerHeadObjectContents;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * The {@code <skin:name>} tag: a player head object component built from the
 * base64 {@code textures} property configured under {@code [skins]}.
 *
 * Clients from 26.1 on print placeholder text for a head in the server list, so
 * {@link #headlessResolver} puts the optional {@code <name>-fallback}
 * MiniMessage text in its place instead, or nothing. An unknown name renders
 * nothing and logs one warning per name for the life of this instance, which is
 * rebuilt on every reload.
 */
public final class SkinTags {

    private static final String TEXTURES_PROPERTY = "textures";
    private static final String SIGNATURE_SUFFIX = "-signature";
    private static final String FALLBACK_SUFFIX = "-fallback";

    private final Map<String, Component> heads;
    private final Map<String, Component> fallbacks;
    private final Logger logger;
    private final Set<String> warnedNames = ConcurrentHashMap.newKeySet();

    private SkinTags(
            @NotNull Map<String, Component> heads, @NotNull Map<String, Component> fallbacks, @NotNull Logger logger) {
        this.heads = heads;
        this.fallbacks = fallbacks;
        this.logger = logger;
    }

    public static @NotNull SkinTags of(@NotNull Map<String, String> textureByName, @NotNull Logger logger) {
        final var heads = new HashMap<String, Component>();
        final var fallbacks = new HashMap<String, Component>();

        textureByName.forEach((name, texture) -> {
            if (name.endsWith(SIGNATURE_SUFFIX) || name.endsWith(FALLBACK_SUFFIX)) {
                return;
            }

            heads.put(name, head(texture, textureByName.get(name + SIGNATURE_SUFFIX)));

            final var fallback = textureByName.get(name + FALLBACK_SUFFIX);

            if (fallback != null && !fallback.isBlank()) {
                // Standard tags only: a fallback can hold a sprite, never another skin.
                fallbacks.put(name, MiniMessage.miniMessage().deserialize(fallback));
            }
        });

        return new SkinTags(Map.copyOf(heads), Map.copyOf(fallbacks), logger);
    }

    /** The heads themselves, for clients that draw them. */
    public @NotNull TagResolver resolver() {
        return resolver(this.heads);
    }

    /**
     * Each head's {@code -fallback} text, or nothing when it has none, for clients
     * that do not draw heads in the server list.
     */
    public @NotNull TagResolver headlessResolver() {
        return resolver(this.fallbacks);
    }

    private @NotNull TagResolver resolver(@NotNull Map<String, Component> componentByName) {
        return TagResolver.resolver("skin", (arguments, context) -> {
            final var name = arguments
                    .popOr("the skin tag needs a name, like <skin:name>")
                    .value();

            if (!this.heads.containsKey(name)) {
                if (this.warnedNames.add(name)) {
                    this.logger.warn("Unknown skin '{}' used in a MOTD text, rendering nothing", name);
                }

                return Tag.selfClosingInserting(Component.empty());
            }

            return Tag.selfClosingInserting(componentByName.getOrDefault(name, Component.empty()));
        });
    }

    private static @NotNull Component head(@NotNull String texture, @Nullable String signature) {
        final var property = signature == null || signature.isBlank()
                ? PlayerHeadObjectContents.property(TEXTURES_PROPERTY, texture)
                : PlayerHeadObjectContents.property(TEXTURES_PROPERTY, texture, signature);

        return Component.object(
                ObjectContents.playerHead().profileProperty(property).hat(true).build());
    }
}
