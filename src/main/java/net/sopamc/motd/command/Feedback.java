package net.sopamc.motd.command;

import com.velocitypowered.api.command.CommandSource;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;

final class Feedback {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private Feedback() {}

    static void send(@NotNull CommandSource target, @NotNull String template, @NotNull TagResolver... resolvers) {
        target.sendMessage(MINI_MESSAGE.deserialize(template, resolvers));
    }
}
