package net.sopamc.motd.render;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ObjectComponent;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.object.PlayerHeadObjectContents;
import net.kyori.adventure.text.object.SpriteObjectContents;
import org.junit.jupiter.api.Test;
import org.slf4j.helpers.NOPLogger;

class HeadlessClientTest {

    private static final String LINE = "<skin:fire> <gray>Hello</gray> <skin:plain>";

    private static final SkinTags SKINS = SkinTags.of(
            Map.of("fire", "dGV4dHVyZQ==", "fire-fallback", "<sprite:block/campfire_fire>", "plain", "dGV4dHVyZQ=="),
            NOPLogger.NOP_LOGGER);

    @Test
    void headsRenderWhenTheClientDrawsThem() {
        final var line =
                MessageTemplate.of(LINE, 0, SKINS.resolver(), ObjectSupport.ALL).render(0, 0);

        assertThat(countObjects(line, PlayerHeadObjectContents.class)).isEqualTo(2);
    }

    @Test
    void headlessClientGetsTheFallbackOrNothing() {
        final var line = MessageTemplate.of(LINE, 0, SKINS.headlessResolver(), ObjectSupport.SPRITES_ONLY)
                .render(0, 0);

        assertThat(countObjects(line, PlayerHeadObjectContents.class)).isZero();
        assertThat(countObjects(line, SpriteObjectContents.class)).isEqualTo(1);
        assertThat(plain(line)).isEqualTo(" Hello");
    }

    @Test
    void headlessClientLosesHeadsFromOtherTagsToo() {
        final var line = MessageTemplate.of(
                        "<head:Notch> <sprite:block/stone>", 0, SKINS.headlessResolver(), ObjectSupport.SPRITES_ONLY)
                .render(0, 0);

        assertThat(countObjects(line, PlayerHeadObjectContents.class)).isZero();
        assertThat(countObjects(line, SpriteObjectContents.class)).isEqualTo(1);
    }

    @Test
    void oldClientGetsNoObjectsAtAll() {
        final var line = MessageTemplate.of(LINE, 0, SKINS.headlessResolver(), ObjectSupport.NONE)
                .render(0, 0);

        assertThat(countObjects(line, Object.class)).isZero();
        assertThat(plain(line)).isEqualTo("Hello");
    }

    @Test
    void fallbackKeyIsNeverASkinName() {
        final var line = MessageTemplate.of("<skin:fire-fallback>", 0, SKINS.resolver(), ObjectSupport.ALL)
                .render(0, 0);

        assertThat(countObjects(line, Object.class)).isZero();
    }

    private static String plain(Component component) {
        final var builder = new StringBuilder();

        if (component instanceof TextComponent text) {
            builder.append(text.content());
        }

        for (final var child : component.children()) {
            builder.append(plain(child));
        }

        return builder.toString();
    }

    private static int countObjects(Component component, Class<?> contentsType) {
        var count = component instanceof ObjectComponent object && contentsType.isInstance(object.contents()) ? 1 : 0;

        for (final var child : component.children()) {
            count += countObjects(child, contentsType);
        }

        return count;
    }
}
