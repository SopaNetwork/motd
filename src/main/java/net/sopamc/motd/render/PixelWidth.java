package net.sopamc.motd.render;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ObjectComponent;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextDecoration;
import org.jetbrains.annotations.NotNull;

/**
 * Pixel advance of text in the default Minecraft font: glyph width plus one
 * pixel of spacing, bold adds one.
 */
public final class PixelWidth {

    public static final int SPACE_ADVANCE = 4;

    private static final int DEFAULT_ADVANCE = 6;

    /** Chinese, Japanese and Korean letters and emoji start here and take a full square. */
    private static final int FIRST_FULL_WIDTH = 0x2E80;

    private static final int FULL_WIDTH_ADVANCE = 9;

    /** The glyphs that are not {@link #DEFAULT_ADVANCE} wide, one line per width, as hexadecimal code points. */
    private static final Map<Integer, Integer> ADVANCES = readAdvances();

    /**
     * A sprite or player head drawn inline: an 8 pixel square plus one pixel of
     * spacing.
     */
    private static final int OBJECT_ADVANCE = 9;

    private PixelWidth() {}

    public static int of(@NotNull Component component) {
        return measure(component, false);
    }

    public static int ofText(@NotNull String text, boolean bold) {
        var width = 0;

        for (final var character : text.codePoints().toArray()) {
            width += advance(character) + (bold ? 1 : 0);
        }

        return width;
    }

    private static int measure(@NotNull Component component, boolean inheritedBold) {
        final var bold = switch (component.style().decoration(TextDecoration.BOLD)) {
            case TRUE -> true;
            case FALSE -> false;
            case NOT_SET -> inheritedBold;
        };

        var width = switch (component) {
            case TextComponent text -> ofText(text.content(), bold);
            case ObjectComponent ignored -> OBJECT_ADVANCE;
            default -> 0;
        };

        for (final var child : component.children()) {
            width += measure(child, bold);
        }

        return width;
    }

    private static int advance(int character) {
        final var known = ADVANCES.get(character);

        if (known != null) {
            return known;
        }

        return character >= FIRST_FULL_WIDTH ? FULL_WIDTH_ADVANCE : DEFAULT_ADVANCE;
    }

    private static @NotNull Map<Integer, Integer> readAdvances() {
        final var advances = new HashMap<Integer, Integer>();
        advances.put((int) ' ', SPACE_ADVANCE);

        try (var stream = PixelWidth.class.getResourceAsStream("/glyph-widths.txt")) {
            final var text = new String(Objects.requireNonNull(stream).readAllBytes(), StandardCharsets.UTF_8);

            for (final var line : text.lines().toList()) {
                final var fields = line.split(" ");

                for (var index = 1; index < fields.length; index++) {
                    advances.put(Integer.parseInt(fields[index], 16), Integer.parseInt(fields[0]));
                }
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }

        return Map.copyOf(advances);
    }
}
