package net.sopamc.motd;

import co.aikar.commands.VelocityCommandManager;
import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import java.nio.file.Path;
import net.sopamc.motd.command.MaintenanceCommand;
import net.sopamc.motd.command.MotdCommand;
import net.sopamc.motd.listener.LoginListener;
import net.sopamc.motd.listener.PingListener;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

@Plugin(
        id = "motd",
        name = "Motd",
        version = BuildVersion.VERSION,
        description = "Server list MOTD with centered lines, icons and maintenance mode",
        url = "https://github.com/SopaNetwork/motd",
        authors = {"SopaNetwork"})
public final class MotdPlugin {

    private static final Path PROXY_ICON = Path.of("server-icon.png");

    private final ProxyServer proxy;
    private final Logger logger;
    private final Path dataDirectory;

    private @Nullable VelocityCommandManager commandManager;

    @Inject
    public MotdPlugin(@NotNull ProxyServer proxy, @NotNull Logger logger, @NotNull @DataDirectory Path dataDirectory) {
        this.proxy = proxy;
        this.logger = logger;
        this.dataDirectory = dataDirectory;
    }

    @Subscribe
    public void onProxyInitialize(@NotNull ProxyInitializeEvent event) {
        final var service = new MotdService(this.dataDirectory, PROXY_ICON, this.logger);
        this.proxy.getEventManager().register(this, new PingListener(this.proxy, service));

        this.proxy.getEventManager().register(this, new LoginListener(service));

        final var manager = new VelocityCommandManager(this.proxy, this);

        manager.getCommandCompletions()
                .registerAsyncCompletion(
                        MaintenanceCommand.ALLOWED_COMPLETION,
                        context -> service.maintenance().allowedNames());

        manager.registerCommand(new MotdCommand(this.proxy, this, service));
        manager.registerCommand(new MaintenanceCommand(this.proxy, service));
        this.commandManager = manager;

        this.logger.info("MOTD ready");
    }

    @Subscribe
    public void onProxyShutdown(@NotNull ProxyShutdownEvent event) {
        final var manager = this.commandManager;

        if (manager != null) {
            manager.unregisterCommands();
            this.commandManager = null;
        }
    }
}
