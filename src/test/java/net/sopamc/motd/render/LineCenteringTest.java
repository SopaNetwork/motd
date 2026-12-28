package net.sopamc.motd.render;

import static org.assertj.core.api.Assertions.assertThat;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Test;

class LineCenteringTest {

    @Test
    void textWidthAddsGlyphWidthsAndOnePixelOfSpacing() {
        assertThat(PixelWidth.ofText("Hello", false)).isEqualTo(24);
    }

    @Test
    void lettersOutsideAsciiHaveTheirOwnWidth() {
        assertThat(PixelWidth.ofText("\u00cd", false)).isEqualTo(4);
        assertThat(PixelWidth.ofText("\u0416", false)).isEqualTo(8);
        assertThat(PixelWidth.ofText("\u4f60", false)).isEqualTo(9);
        assertThat(PixelWidth.ofText("\ud83d\ude00", false)).isEqualTo(9);
    }

    @Test
    void boldAddsOnePixelPerCharacter() {
        assertThat(PixelWidth.ofText("Hello", true)).isEqualTo(29);
    }

    @Test
    void boldIsInheritedByChildren() {
        final var line = Component.text("ab").decorate(TextDecoration.BOLD).append(Component.text("cd"));

        assertThat(PixelWidth.of(line)).isEqualTo(PixelWidth.ofText("abcd", true));
    }

    @Test
    void childCanTurnBoldOff() {
        final var line = Component.text("ab")
                .decorate(TextDecoration.BOLD)
                .append(Component.text("cd").decoration(TextDecoration.BOLD, false));

        assertThat(PixelWidth.of(line)).isEqualTo(PixelWidth.ofText("ab", true) + PixelWidth.ofText("cd", false));
    }

    @Test
    void paddingPutsTheCenterOnTheCenterOfTheArea() {
        assertThat(LineCentering.paddingSpaces(24, 270)).isEqualTo(31);
    }

    @Test
    void textWiderThanTheAreaGetsNoPadding() {
        assertThat(LineCentering.paddingSpaces(300, 270)).isZero();
    }

    @Test
    void centeredLineStartsWithTheSpaces() {
        final var centered = LineCentering.center(Component.text("Hello"), 270);

        assertThat(centered).isInstanceOf(TextComponent.class);
        assertThat(((TextComponent) centered).content()).isEqualTo(" ".repeat(31));
    }
}
