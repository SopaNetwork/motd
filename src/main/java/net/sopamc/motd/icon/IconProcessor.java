package net.sopamc.motd.icon;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import org.jetbrains.annotations.NotNull;

public final class IconProcessor {

    public static final int ICON_SIZE = 64;

    private static final double RED_WEIGHT = 0.2126;
    private static final double GREEN_WEIGHT = 0.7152;
    private static final double BLUE_WEIGHT = 0.0722;

    private IconProcessor() {}

    /**
     * Fits any image inside a 64x64 transparent canvas, keeping the aspect ratio.
     *
     * A big image is halved with a box filter until it is near the target, then
     * resampled once with bicubic, which keeps fine detail where a single big jump
     * would alias.
     */
    public static @NotNull BufferedImage fitToIcon(@NotNull BufferedImage source) {
        final var canvas = new BufferedImage(ICON_SIZE, ICON_SIZE, BufferedImage.TYPE_INT_ARGB);

        final var scale = Math.min((double) ICON_SIZE / source.getWidth(), (double) ICON_SIZE / source.getHeight());

        final var targetWidth = Math.max(1, (int) Math.round(source.getWidth() * scale));

        final var targetHeight = Math.max(1, (int) Math.round(source.getHeight() * scale));

        final var scaled = resample(source, targetWidth, targetHeight);
        final var graphics = canvas.createGraphics();

        try {
            graphics.drawImage(scaled, (ICON_SIZE - targetWidth) / 2, (ICON_SIZE - targetHeight) / 2, null);
        } finally {
            graphics.dispose();
        }

        return canvas;
    }

    /** Luminance gray (Rec. 709 weights) with the alpha channel untouched. */
    public static @NotNull BufferedImage toGrayscale(@NotNull BufferedImage source) {
        final var width = source.getWidth();
        final var height = source.getHeight();
        final var result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

        for (var row = 0; row < height; row++) {
            for (var column = 0; column < width; column++) {
                final var argb = source.getRGB(column, row);
                final var red = (argb >> 16) & 0xFF;
                final var green = (argb >> 8) & 0xFF;
                final var blue = argb & 0xFF;

                final var gray = (int) Math.round(red * RED_WEIGHT + green * GREEN_WEIGHT + blue * BLUE_WEIGHT);

                result.setRGB(column, row, (argb & 0xFF000000) | (gray << 16) | (gray << 8) | gray);
            }
        }

        return result;
    }

    private static @NotNull BufferedImage resample(@NotNull BufferedImage source, int targetWidth, int targetHeight) {
        var current = toPremultiplied(source);

        if (current.getWidth() == targetWidth && current.getHeight() == targetHeight) {
            return current;
        }

        while (current.getWidth() > targetWidth * 2 || current.getHeight() > targetHeight * 2) {
            final var nextWidth = halveToward(current.getWidth(), targetWidth);
            final var nextHeight = halveToward(current.getHeight(), targetHeight);
            current = draw(current, nextWidth, nextHeight, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        }

        return draw(current, targetWidth, targetHeight, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    }

    private static int halveToward(int current, int target) {
        return current > target * 2 ? Math.max(target, current / 2) : current;
    }

    private static @NotNull BufferedImage toPremultiplied(@NotNull BufferedImage source) {
        final var copy = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB_PRE);

        final var graphics = copy.createGraphics();

        try {
            graphics.drawImage(source, 0, 0, null);
        } finally {
            graphics.dispose();
        }

        return copy;
    }

    private static @NotNull BufferedImage draw(
            @NotNull BufferedImage source, int width, int height, @NotNull Object interpolation) {
        final var target = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB_PRE);

        final Graphics2D graphics = target.createGraphics();

        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, interpolation);

            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }

        return target;
    }
}
