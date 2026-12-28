package net.sopamc.motd.config;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.jetbrains.annotations.NotNull;

/**
 * Adds the keys the user's file lacks, copied as text from the shipped template
 * with their comments.
 *
 * Nothing the user wrote is moved or rewritten: a key goes at the end of its
 * table, a missing table goes at the end of the file. Every value in the
 * template is one line.
 */
public final class ConfigMerger {

    private static final Pattern TABLE_HEADER = Pattern.compile("^\\s*\\[([^\\[\\]]+)]\\s*(#.*)?$");

    private static final Pattern KEY_LINE = Pattern.compile("^\\s*([A-Za-z0-9_-]+)\\s*=.*$");

    private ConfigMerger() {}

    public static @NotNull String mergeMissing(
            @NotNull String userText, @NotNull String templateText, @NotNull UnmodifiableConfig user) {
        final var missingByTable = missingBlocks(templateText, user);

        if (missingByTable.isEmpty()) {
            return userText;
        }

        final var userLines = new ArrayList<>(List.of(userText.split("\\R", -1)));

        while (!userLines.isEmpty() && userLines.get(userLines.size() - 1).isBlank()) {
            userLines.remove(userLines.size() - 1);
        }

        final var insertions = insertionPoints(userLines);
        final var output = new ArrayList<String>(userLines.size() + 16);

        for (var index = 0; index <= userLines.size(); index++) {
            for (final var entry : insertions.entrySet()) {
                if (entry.getValue() == index && missingByTable.containsKey(entry.getKey())) {
                    output.addAll(missingByTable.remove(entry.getKey()));
                }
            }

            if (index < userLines.size()) {
                output.add(userLines.get(index));
            }
        }

        for (final var entry : missingByTable.entrySet()) {
            output.add("");
            output.add("[" + entry.getKey() + "]");
            output.addAll(entry.getValue());
        }

        return String.join("\n", output) + "\n";
    }

    private static @NotNull Map<String, List<String>> missingBlocks(
            @NotNull String templateText, @NotNull UnmodifiableConfig user) {
        final var missing = new LinkedHashMap<String, List<String>>();
        final var pendingComments = new ArrayList<String>();
        var table = "";

        for (final var line : templateText.split("\\R", -1)) {
            final var header = TABLE_HEADER.matcher(line);
            final var key = KEY_LINE.matcher(line);

            if (line.isBlank()) {
                pendingComments.clear();
            } else if (line.stripLeading().startsWith("#")) {
                pendingComments.add(line);
            } else if (header.matches()) {
                table = header.group(1).trim();
                pendingComments.clear();
            } else if (key.matches()) {
                if (!table.isEmpty() && !user.contains(table + "." + key.group(1))) {
                    final var block = missing.computeIfAbsent(table, ignored -> new ArrayList<>());

                    block.addAll(pendingComments);
                    block.add(line);
                }

                pendingComments.clear();
            }
        }

        return missing;
    }

    private static @NotNull Map<String, Integer> insertionPoints(@NotNull List<String> userLines) {
        final var points = new LinkedHashMap<String, Integer>();
        String table = null;

        for (var index = 0; index < userLines.size(); index++) {
            final var line = userLines.get(index);
            final var header = TABLE_HEADER.matcher(line);

            if (header.matches()) {
                table = header.group(1).trim();
                points.put(table, index + 1);
            } else if (table != null && !line.isBlank()) {
                points.put(table, index + 1);
            }
        }

        return points;
    }
}
