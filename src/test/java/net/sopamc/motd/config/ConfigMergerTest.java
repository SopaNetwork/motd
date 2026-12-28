package net.sopamc.motd.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.electronwill.nightconfig.toml.TomlFormat;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class ConfigMergerTest {

    private static String template() throws IOException {
        try (var stream = ConfigMergerTest.class.getResourceAsStream("/config.toml")) {
            assertThat(stream).isNotNull();
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void shippedTemplateReadsIntoSettings() throws IOException {
        final var config = TomlFormat.instance().createParser().parse(template());
        final var settings = MotdSettings.read(new ConfigReader(config, config));

        assertThat(settings.lineOne()).contains("<gradient:#3ddc84:#4fc3f7>");
        assertThat(settings.center()).isTrue();
        assertThat(settings.iconFiles()).containsExactly("server-icon.png");
        assertThat(settings.iconMode()).isEqualTo(MotdSettings.IconMode.FIXED);
    }

    @Test
    void missingKeyIsAppendedWithoutTouchingTheUsersLines() throws IOException {
        final var userText = """
                [motd]
                # my own comment
                line-2 = 'custom'
                line-1 = 'first'

                [icon]
                mode = "random"
                """;

        final var user = TomlFormat.instance().createParser().parse(userText);

        final var merged = ConfigMerger.mergeMissing(userText, template(), user);

        assertThat(merged).contains("# my own comment\nline-2 = 'custom'\nline-1 = 'first'");

        assertThat(merged).contains("mode = \"random\"");
        assertThat(merged).contains("center = true");
        assertThat(merged).contains("[maintenance]");

        assertThat(merged.indexOf("line-2 = 'custom'")).isLessThan(merged.indexOf("line-1 = 'first'"));

        final var reparsed = TomlFormat.instance().createParser().parse(merged);
        assertThat((String) reparsed.get("motd.line-2")).isEqualTo("custom");
        assertThat((Object) reparsed.get("motd.center")).isEqualTo(true);
    }

    @Test
    void completeFileIsReturnedUnchanged() throws IOException {
        final var text = template();
        final var user = TomlFormat.instance().createParser().parse(text);

        assertThat(ConfigMerger.mergeMissing(text, text, user)).isEqualTo(text);
    }
}
