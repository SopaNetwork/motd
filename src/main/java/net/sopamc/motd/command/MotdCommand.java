package net.sopamc.motd.command;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Description;
import co.aikar.commands.annotation.Subcommand;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.sopamc.motd.MotdService;
import org.jetbrains.annotations.NotNull;

@CommandAlias("motd")
@CommandPermission("motd.reload")
public final class MotdCommand extends BaseCommand {

    private final ProxyServer proxy;
    private final Object plugin;
    private final MotdService service;

    public MotdCommand(@NotNull ProxyServer proxy, @NotNull Object plugin, @NotNull MotdService service) {
        this.proxy = proxy;
        this.plugin = plugin;
        this.service = service;
    }

    @Default
    @Subcommand("help")
    @Description("Shows the MOTD commands")
    public void help(@NotNull CommandSource source) {
        Feedback.send(source, this.service.snapshot().messages().usageMotd());
    }

    @Subcommand("reload")
    @Description("Reloads the config and the icons")
    public void reload(@NotNull CommandSource source) {
        this.proxy
                .getScheduler()
                .buildTask(this.plugin, () -> reloadAndReply(source))
                .schedule();
    }

    private void reloadAndReply(@NotNull CommandSource source) {
        final var failure = this.service.reload();
        final var messages = this.service.snapshot().messages();

        if (failure.isEmpty()) {
            Feedback.send(source, messages.reloaded());
            return;
        }

        Feedback.send(source, messages.reloadFailed(), Placeholder.unparsed("reason", failure.get()));
    }
}
