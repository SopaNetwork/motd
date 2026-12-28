package net.sopamc.motd.icon;

import com.velocitypowered.api.util.Favicon;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.imageio.ImageIO;
import net.sopamc.motd.config.MotdSettings;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

public final class IconLibrary {

    public static final String DEFAULT_ICON_NAME = "server-icon.png";

    private IconLibrary() {}

    public record Icons(
            @NotNull List<Favicon> normal, @NotNull List<Favicon> maintenance) {}

    /**
     * Keeps the icon players already see: copies the proxy's own server-icon.png
     * when the folder lacks it.
     */
    public static void seedDefaultIcon(@NotNull Path iconsDirectory, @NotNull Path proxyIcon, @NotNull Logger logger) {
        final var target = iconsDirectory.resolve(DEFAULT_ICON_NAME);

        try {
            Files.createDirectories(iconsDirectory);

            if (!Files.exists(target) && Files.isRegularFile(proxyIcon)) {
                Files.copy(proxyIcon, target);

                logger.info("Copied the proxy {} into {}", DEFAULT_ICON_NAME, iconsDirectory.getFileName());
            }
        } catch (IOException exception) {
            logger.warn("Could not seed the default icon: {}", exception.getMessage());
        }
    }

    public static @NotNull Icons load(
            @NotNull Path pluginDirectory, @NotNull MotdSettings settings, @NotNull Logger logger) {
        final var directory = pluginDirectory.resolve(settings.iconDirectory()).normalize();

        final var normalImages = new ArrayList<BufferedImage>();

        for (final var fileName : settings.iconFiles()) {
            readIcon(directory, fileName, logger).ifPresent(normalImages::add);
        }

        final var normal = new ArrayList<Favicon>(normalImages.size());

        for (final var image : normalImages) {
            normal.add(Favicon.create(image));
        }

        return new Icons(List.copyOf(normal), maintenanceIcons(directory, settings, normalImages, logger));
    }

    private static @NotNull List<Favicon> maintenanceIcons(
            @NotNull Path directory,
            @NotNull MotdSettings settings,
            @NotNull List<BufferedImage> normalImages,
            @NotNull Logger logger) {
        if (settings.maintenance().iconMode() == MotdSettings.MaintenanceIconMode.IMAGE) {
            final var dedicated = readIcon(directory, settings.maintenance().iconFile(), logger);

            if (dedicated.isPresent()) {
                return List.of(Favicon.create(dedicated.get()));
            }

            logger.warn("Maintenance icon image is missing, using the grayscale of the normal icon");
        }

        final var gray = new ArrayList<Favicon>(normalImages.size());

        for (final var image : normalImages) {
            gray.add(Favicon.create(IconProcessor.toGrayscale(image)));
        }

        return List.copyOf(gray);
    }

    private static @NotNull Optional<BufferedImage> readIcon(
            @NotNull Path directory, @NotNull String fileName, @NotNull Logger logger) {
        final var file = directory.resolve(fileName).normalize();

        if (!file.startsWith(directory)) {
            logger.warn("Icon '{}' is outside the icons folder and was ignored", fileName);

            return Optional.empty();
        }

        if (!Files.isRegularFile(file)) {
            logger.warn("Icon '{}' was not found in {}", fileName, directory);
            return Optional.empty();
        }

        try {
            final var source = ImageIO.read(file.toFile());

            if (source == null) {
                logger.warn("Icon '{}' is not an image the JVM can read", fileName);
                return Optional.empty();
            }

            return Optional.of(IconProcessor.fitToIcon(source));
        } catch (IOException | RuntimeException exception) {
            logger.warn("Could not read icon '{}': {}", fileName, exception.getMessage());
            return Optional.empty();
        }
    }
}
