package io.github.soldierdonkey2.packfinder;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * One order file ({@code config/packfinder/*_order.json}): {@code loadOrder}, the entries {@link Placement} reads, and
 * {@code exclude}, file or folder names packfinder leaves alone. Both keys are optional.
 */
record OrderFile(List<String> loadOrder, Set<String> exclude) {
    static final OrderFile EMPTY = new OrderFile(List.of(), Set.of());

    OrderFile {
        loadOrder = List.copyOf(loadOrder);
        exclude = Set.copyOf(exclude);
    }

    /**
     * Parses an order file.
     *
     * @throws RuntimeException if the file isn't a JSON object, or a key isn't an array of strings
     */
    static OrderFile parse(Reader reader) {
        JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
        return new OrderFile(strings(json, "loadOrder"), new LinkedHashSet<>(strings(json, "exclude")));
    }

    private static List<String> strings(JsonObject json, String key) {
        if (!json.has(key)) {
            return List.of();
        }
        JsonArray array = json.getAsJsonArray(key);
        List<String> values = new ArrayList<>(array.size());
        for (JsonElement value : array) {
            values.add(value.getAsString());
        }
        return values;
    }

    /** The {@code loadOrder} entries that name an excluded file; they are skipped. */
    List<String> excludedButListed() {
        return loadOrder.stream().filter(exclude::contains).distinct().toList();
    }
}
