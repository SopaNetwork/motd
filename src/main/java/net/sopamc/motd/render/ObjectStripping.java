package net.sopamc.motd.render;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ObjectComponent;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.object.PlayerHeadObjectContents;
import org.jetbrains.annotations.NotNull;

/**
 * Removes object components (sprites, player heads) for clients that cannot
 * render them, and trims the whitespace the removal leaves at the line edges.
 */
public final class ObjectStripping {

    private static final Predicate<ObjectComponent> EVERY_OBJECT = object -> true;

    private static final Predicate<ObjectComponent> PLAYER_HEADS =
            object -> object.contents() instanceof PlayerHeadObjectContents;

    private ObjectStripping() {}

    /** Removes every object component: for clients older than 1.21.9. */
    public static @NotNull Component stripAndTrim(@NotNull Component component) {
        return stripAndTrim(component, EVERY_OBJECT);
    }

    /**
     * Removes player heads only and keeps sprites: for 26.1+ clients, which replace
     * a head in the server list with placeholder text.
     */
    public static @NotNull Component stripHeadsAndTrim(@NotNull Component component) {
        return stripAndTrim(component, PLAYER_HEADS);
    }

    private static @NotNull Component stripAndTrim(
            @NotNull Component component, @NotNull Predicate<ObjectComponent> removed) {
        final var stripped = strip(component, removed);
        final var leadingTrimmed = trimLeading(stripped, new boolean[1]);

        return trimTrailing(leadingTrimmed, new boolean[1]);
    }

    private static @NotNull Component strip(@NotNull Component component, @NotNull Predicate<ObjectComponent> removed) {
        final var children = stripChildren(component.children(), removed);

        if (component instanceof ObjectComponent object && removed.test(object)) {
            return Component.empty().style(component.style()).children(children);
        }

        return component.children(children);
    }

    private static @NotNull List<Component> stripChildren(
            @NotNull List<Component> children, @NotNull Predicate<ObjectComponent> removed) {
        final var result = new ArrayList<Component>(children.size());

        for (final var child : children) {
            if (child instanceof ObjectComponent object && removed.test(object)) {
                result.addAll(stripChildren(child.children(), removed));
            } else {
                result.add(strip(child, removed));
            }
        }

        return result;
    }

    private static @NotNull Component trimLeading(@NotNull Component component, boolean[] done) {
        if (done[0]) {
            return component;
        }

        var current = component;

        if (current instanceof TextComponent text) {
            final var trimmed = text.content().stripLeading();

            if (!trimmed.isEmpty()) {
                done[0] = true;
            }

            current = text.content(trimmed);
        } else {
            done[0] = true;
            return current;
        }

        final var children = new ArrayList<Component>(current.children().size());

        for (final var child : current.children()) {
            children.add(trimLeading(child, done));
        }

        return current.children(children);
    }

    private static @NotNull Component trimTrailing(@NotNull Component component, boolean[] done) {
        if (done[0]) {
            return component;
        }

        final var original = component.children();
        final var children = new ArrayList<Component>(original);

        for (var index = original.size() - 1; index >= 0; index--) {
            children.set(index, trimTrailing(original.get(index), done));
        }

        var current = component.children(children);

        if (done[0]) {
            return current;
        }

        if (current instanceof TextComponent text) {
            final var trimmed = text.content().stripTrailing();

            if (!trimmed.isEmpty()) {
                done[0] = true;
            }

            current = text.content(trimmed);
        } else {
            done[0] = true;
        }

        return current;
    }
}
