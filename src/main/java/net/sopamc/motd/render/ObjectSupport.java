package net.sopamc.motd.render;

/**
 * Which object components a client draws in the server list.
 *
 * Clients older than 1.21.9 draw none. 1.21.9 to 1.21.11 draw heads and
 * sprites. 26.1 and later filter player heads out of the server list
 * description and print placeholder text in their place, but still draw
 * sprites.
 */
public enum ObjectSupport {
    NONE,
    ALL,
    SPRITES_ONLY
}
