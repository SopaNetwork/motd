package net.sopamc.motd.render;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.jetbrains.annotations.NotNull;

/**
 * Only for the two ping fields the protocol defines as plain strings: the
 * version name and the sample names.
 */
public final class LegacyText {

    private static final LegacyComponentSerializer SERIALIZER = LegacyComponentSerializer.builder()
            .character(LegacyComponentSerializer.SECTION_CHAR)
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private LegacyText() {}

    public static @NotNull String of(@NotNull Component component) {
        return SERIALIZER.serialize(component);
    }
}
