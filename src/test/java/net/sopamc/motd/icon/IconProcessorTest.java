package net.sopamc.motd.icon;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

class IconProcessorTest {

    private static BufferedImage filled(int width, int height, int argb) {
        final var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

        for (var row = 0; row < height; row++) {
            for (var column = 0; column < width; column++) {
                image.setRGB(column, row, argb);
            }
        }

        return image;
    }

    @Test
    void bigSquareImageBecomesSixtyFourBySixtyFour() {
        final var result = IconProcessor.fitToIcon(filled(1024, 1024, 0xFF3DDC84));

        assertThat(result.getWidth()).isEqualTo(64);
        assertThat(result.getHeight()).isEqualTo(64);
        assertThat(result.getRGB(32, 32) >>> 24).isEqualTo(255);
    }

    @Test
    void smallImageIsScaledUpToTheCanvas() {
        final var result = IconProcessor.fitToIcon(filled(16, 16, 0xFFFFFFFF));

        assertThat(result.getWidth()).isEqualTo(64);
        assertThat(result.getHeight()).isEqualTo(64);
        assertThat(result.getRGB(0, 0) >>> 24).isEqualTo(255);
    }

    @Test
    void wideImageKeepsAspectWithTransparentPadding() {
        final var result = IconProcessor.fitToIcon(filled(400, 100, 0xFFFF0000));

        assertThat(result.getRGB(32, 0) >>> 24).isZero();
        assertThat(result.getRGB(32, 63) >>> 24).isZero();
        assertThat(result.getRGB(32, 32) >>> 24).isEqualTo(255);
        assertThat(result.getRGB(0, 32) >>> 24).isEqualTo(255);
    }

    @Test
    void grayscaleKeepsAlphaAndEqualizesChannels() {
        final var source = filled(2, 2, 0x80FF0000);
        source.setRGB(1, 1, 0x00123456);

        final var result = IconProcessor.toGrayscale(source);
        final var gray = result.getRGB(0, 0);

        assertThat(gray >>> 24).isEqualTo(0x80);

        assertThat((gray >> 16) & 0xFF).isEqualTo((gray >> 8) & 0xFF).isEqualTo(gray & 0xFF);

        assertThat(result.getRGB(1, 1) >>> 24).isZero();
    }

    @Test
    void grayscaleOfWhiteStaysWhite() {
        final var result = IconProcessor.toGrayscale(filled(1, 1, 0xFFFFFFFF));

        assertThat(result.getRGB(0, 0) & 0xFFFFFF).isEqualTo(0xFFFFFF);
    }
}
