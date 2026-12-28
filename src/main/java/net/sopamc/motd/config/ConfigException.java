package net.sopamc.motd.config;

import org.jetbrains.annotations.NotNull;

public final class ConfigException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ConfigException(@NotNull String message) {
        super(message);
    }

    public ConfigException(@NotNull String message, @NotNull Throwable cause) {
        super(message, cause);
    }
}
