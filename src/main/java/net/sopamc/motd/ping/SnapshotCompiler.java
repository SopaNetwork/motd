package net.sopamc.motd.ping;

import com.velocitypowered.api.network.ProtocolVersion;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.sopamc.motd.config.ConfigException;
import net.sopamc.motd.config.MotdSettings;
import net.sopamc.motd.icon.IconLibrary;
import net.sopamc.motd.render.LegacyText;
import net.sopamc.motd.render.MessageTemplate;
import net.sopamc.motd.render.ObjectSupport;
import net.sopamc.motd.render.SkinTags;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public final class SnapshotCompiler {

    private SnapshotCompiler() {}

    public static @NotNull MotdSnapshot compile(
            @NotNull MotdSettings settings, @NotNull IconLibrary.Icons icons, @NotNull Logger logger) {
        final var width = settings.center() ? settings.widthPixels() : 0;
        final var maintenance = settings.maintenance();
        final var skinTags = SkinTags.of(settings.skins(), logger);
        final var skins = skinTags.resolver();
        final var skinFallbacks = skinTags.headlessResolver();

        return new MotdSnapshot(
                normalProfile(settings, icons, width, skins, ObjectSupport.ALL),
                maintenanceProfile(settings, icons, width, skins, ObjectSupport.ALL),
                normalProfile(settings, icons, width, skins, ObjectSupport.NONE),
                maintenanceProfile(settings, icons, width, skins, ObjectSupport.NONE),
                normalProfile(settings, icons, width, skinFallbacks, ObjectSupport.SPRITES_ONLY),
                maintenanceProfile(settings, icons, width, skinFallbacks, ObjectSupport.SPRITES_ONLY),
                MiniMessage.miniMessage().deserialize(maintenance.kickMessage(), skins),
                maintenance.kickOnlineOnEnable(),
                settings.messages(),
                parseVersion(settings.minimumVersion()),
                settings.unsupportedVersionText().isBlank()
                        ? null
                        : LegacyText.of(MiniMessage.miniMessage()
                                .deserialize(settings.unsupportedVersionText(), skinFallbacks)));
    }

    private static @Nullable ProtocolVersion parseVersion(@NotNull String name) {
        final var trimmed = name.trim();

        if (trimmed.isEmpty()) {
            return null;
        }

        for (final var version : ProtocolVersion.values()) {
            if (version.getVersionsSupportedBy().contains(trimmed)) {
                return version;
            }
        }

        throw new ConfigException("key 'version.minimum' has unknown version '" + name + "'");
    }

    private static @NotNull PingProfile normalProfile(
            @NotNull MotdSettings settings,
            @NotNull IconLibrary.Icons icons,
            int width,
            @NotNull TagResolver skins,
            @NotNull ObjectSupport objectSupport) {
        final var variants =
                new ArrayList<PingProfile.Lines>(1 + settings.variantLinesOne().size());

        variants.add(new PingProfile.Lines(
                template(settings.lineOne(), width, skins, objectSupport),
                template(settings.lineTwo(), width, skins, objectSupport)));

        for (var index = 0; index < settings.variantLinesOne().size(); index++) {
            variants.add(new PingProfile.Lines(
                    template(settings.variantLinesOne().get(index), width, skins, objectSupport),
                    template(settings.variantLinesTwo().get(index), width, skins, objectSupport)));
        }

        return new PingProfile(
                variants,
                settings.sampleEnabled(),
                templates(settings.sample(), skins, objectSupport),
                settings.customVersionEnabled()
                        ? template(settings.customVersionText(), 0, skins, objectSupport)
                        : null,
                icons.normal(),
                settings.iconMode(),
                settings.maxPlayers());
    }

    private static @NotNull PingProfile maintenanceProfile(
            @NotNull MotdSettings settings,
            @NotNull IconLibrary.Icons icons,
            int width,
            @NotNull TagResolver skins,
            @NotNull ObjectSupport objectSupport) {
        final var maintenance = settings.maintenance();

        return new PingProfile(
                List.of(new PingProfile.Lines(
                        template(maintenance.lineOne(), width, skins, objectSupport),
                        template(maintenance.lineTwo(), width, skins, objectSupport))),
                settings.sampleEnabled(),
                templates(maintenance.sample(), skins, objectSupport),
                maintenance.versionText().isBlank()
                        ? null
                        : template(maintenance.versionText(), 0, skins, objectSupport),
                icons.maintenance(),
                settings.iconMode(),
                settings.maxPlayers());
    }

    private static @NotNull MessageTemplate template(
            @NotNull String text, int width, @NotNull TagResolver skins, @NotNull ObjectSupport objectSupport) {
        return MessageTemplate.of(text, width, skins, objectSupport);
    }

    private static @NotNull List<MessageTemplate> templates(
            @NotNull List<String> texts, @NotNull TagResolver skins, @NotNull ObjectSupport objectSupport) {
        return texts.stream()
                .map(text -> template(text, 0, skins, objectSupport))
                .toList();
    }
}
