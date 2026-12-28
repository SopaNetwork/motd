package net.sopamc.motd.listener;

import com.velocitypowered.api.event.ResultedEvent;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.LoginEvent;
import net.sopamc.motd.MotdService;
import org.jetbrains.annotations.NotNull;

public final class LoginListener {

    public static final String BYPASS_PERMISSION = "motd.maintenance.bypass";

    private final MotdService service;

    public LoginListener(@NotNull MotdService service) {
        this.service = service;
    }

    // Runs last so no other proxy plugin can turn the maintenance denial back into an allow.
    @Subscribe(priority = Short.MIN_VALUE)
    public void onLogin(@NotNull LoginEvent event) {
        if (!this.service.maintenance().isEnabled()) {
            return;
        }

        final var player = event.getPlayer();

        if (player.hasPermission(BYPASS_PERMISSION)
                || this.service.maintenance().isAllowed(player.getUsername())) {
            return;
        }

        event.setResult(
                ResultedEvent.ComponentResult.denied(this.service.snapshot().kickMessage()));
    }
}
