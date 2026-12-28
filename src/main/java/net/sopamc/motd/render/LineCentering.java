package net.sopamc.motd.render;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

public final class LineCentering {

    private LineCentering() {}

    /**
     * Number of leading spaces that puts the text's center on the center of an area
     * of the given width.
     */
    public static int paddingSpaces(int textWidth, int areaWidth) {
        final var free = areaWidth - textWidth;

        if (free <= 0) {
            return 0;
        }

        return (free / 2 + PixelWidth.SPACE_ADVANCE / 2) / PixelWidth.SPACE_ADVANCE;
    }

    public static @NotNull Component center(@NotNull Component line, int areaWidth) {
        final var spaces = paddingSpaces(PixelWidth.of(line), areaWidth);

        if (spaces == 0) {
            return line;
        }

        return Component.text(" ".repeat(spaces)).append(line);
    }
}
