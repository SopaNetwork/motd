package net.sopamc.motd.command;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Description;
import co.aikar.commands.annotation.Name;
import co.aikar.commands.annotation.Subcommand;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.sopamc.motd.MotdService;
import net.sopamc.motd.config.MotdSettings;
import net.sopamc.motd.listener.LoginListener;
import org.jetbrains.annotations.NotNull;

@CommandAlias("maintenance")
@CommandPermission("motd.maintenance")
public final class MaintenanceCommand extends BaseCommand {

    public static final String ALLOWED_COMPLETION = "motdallowed";

    private final ProxyServer proxy;
    private final MotdService service;

    public MaintenanceCommand(@NotNull ProxyServer proxy, @NotNull MotdService service) {
        this.proxy = proxy;
        this.service = service;
    }

    @Default
    @Subcommand("help")
    @Description("Shows the maintenance commands")
    public void help(@NotNull CommandSource source) {
        Feedback.send(source, messages().usageMaintenance());
    }

    @Subcommand("on")
    @Description("Turns maintenance on")
    public void enable(@NotNull CommandSource source) {
        final var maintenance = this.service.maintenance();

        if (maintenance.isEnabled()) {
            Feedback.send(source, messages().maintenanceAlreadyEnabled());
            return;
        }

        if (!maintenance.setEnabled(true)) {
            Feedback.send(source, messages().stateSaveFailed());
            return;
        }

        final var kicked = this.service.snapshot().kickOnlineOnEnable() ? kickUnallowedPlayers() : 0;

        Feedback.send(
                source, messages().maintenanceEnabled(), Placeholder.unparsed("kicked", Integer.toString(kicked)));
    }

    @Subcommand("off")
    @Description("Turns maintenance off")
    public void disable(@NotNull CommandSource source) {
        final var maintenance = this.service.maintenance();

        if (!maintenance.isEnabled()) {
            Feedback.send(source, messages().maintenanceAlreadyDisabled());
            return;
        }

        if (!maintenance.setEnabled(false)) {
            Feedback.send(source, messages().stateSaveFailed());
            return;
        }

        Feedback.send(source, messages().maintenanceDisabled());
    }

    @Subcommand("status")
    @Description("Shows whether maintenance is on")
    public void status(@NotNull CommandSource source) {
        final var maintenance = this.service.maintenance();
        final var names = maintenance.allowedNames();

        final var template = maintenance.isEnabled()
                ? messages().maintenanceStatusOn()
                : messages().maintenanceStatusOff();

        Feedback.send(
                source,
                template,
                Placeholder.unparsed("count", Integer.toString(names.size())),
                Placeholder.unparsed("players", String.join(", ", names)));
    }

    @Subcommand("allow")
    @CommandCompletion("@players")
    @Description("Adds a player to the maintenance allow list")
    public void allow(@NotNull CommandSource source, @NotNull @Name("player") String playerName) {
        final var maintenance = this.service.maintenance();

        if (maintenance.isAllowed(playerName)) {
            Feedback.send(source, messages().playerAlreadyAllowed(), Placeholder.unparsed("player", playerName));

            return;
        }

        if (!maintenance.allow(playerName)) {
            Feedback.send(source, messages().stateSaveFailed());
            return;
        }

        Feedback.send(source, messages().playerAdded(), Placeholder.unparsed("player", playerName));
    }

    @Subcommand("deny")
    @CommandCompletion("@" + ALLOWED_COMPLETION)
    @Description("Removes a player from the maintenance allow list")
    public void deny(@NotNull CommandSource source, @NotNull @Name("player") String playerName) {
        final var maintenance = this.service.maintenance();

        if (!maintenance.isAllowed(playerName)) {
            Feedback.send(source, messages().playerNotAllowed(), Placeholder.unparsed("player", playerName));

            return;
        }

        if (!maintenance.disallow(playerName)) {
            Feedback.send(source, messages().stateSaveFailed());
            return;
        }

        Feedback.send(source, messages().playerRemoved(), Placeholder.unparsed("player", playerName));
    }

    private int kickUnallowedPlayers() {
        final var kickMessage = this.service.snapshot().kickMessage();
        var kicked = 0;

        for (final Player player : this.proxy.getAllPlayers()) {
            if (player.hasPermission(LoginListener.BYPASS_PERMISSION)
                    || this.service.maintenance().isAllowed(player.getUsername())) {
                continue;
            }

            player.disconnect(kickMessage);
            kicked++;
        }

        return kicked;
    }

    private @NotNull MotdSettings.Messages messages() {
        return this.service.snapshot().messages();
    }
}
