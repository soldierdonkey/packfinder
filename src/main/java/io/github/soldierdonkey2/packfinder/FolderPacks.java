package io.github.soldierdonkey2.packfinder;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.FolderRepositorySource;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;

/** Every pack in one folder, as required packs placed by the folder's order file ({@link Placement}). */
public class FolderPacks implements RepositorySource {
    private final Path folder;
    private final Path orderFile;
    private final PackType type;
    private final String idPrefix;
    /** The order file as of the last {@link #loadPacks}. */
    private Placement placement = Placement.parse(List.of(), Map.of(), message -> { });
    /** Anchors last reported as unknown, so each change is logged once rather than on every rebuild. */
    private Set<String> reportedMissing = Set.of();

    FolderPacks(Path folder, Path orderFile, PackType type, String idPrefix) {
        this.folder = folder;
        this.orderFile = orderFile;
        this.type = type;
        this.idPrefix = idPrefix;
    }

    @Override
    public void loadPacks(Consumer<Pack> consumer) {
        Map<String, Pack> found = new TreeMap<>();
        try {
            Files.createDirectories(folder);
            FolderRepositorySource.discoverPacks(folder, false, (path, resources) -> {
                String name = path.getFileName().toString();
                Pack pack = Pack.readMetaAndCreate(idPrefix + name, Component.literal(name), true, resources, type,
                        Pack.Position.TOP, PackSource.DEFAULT);
                if (pack != null) {
                    found.put(name, pack);
                } else {
                    PackFinder.LOGGER.warn("[PackFinder] Skipping unreadable pack {}", path);
                }
            });
        } catch (IOException e) {
            PackFinder.LOGGER.error("[PackFinder] Can't list {}", folder, e);
        }

        Map<String, String> ids = new TreeMap<>();
        found.forEach((name, pack) -> ids.put(name, pack.getId()));
        placement = Placement.parse(readOrder(), ids,
                problem -> PackFinder.LOGGER.warn("[PackFinder] {} {} in {}", orderFile, problem, folder));
        reportedMissing = Set.of();
        found.values().forEach(consumer);
        PackFinder.LOGGER.info("[PackFinder] Found {} packs in {}", found.size(), folder);
    }

    private List<String> readOrder() {
        if (!Files.isRegularFile(orderFile)) {
            return List.of();
        }
        try (Reader reader = Files.newBufferedReader(orderFile)) {
            List<String> names = new ArrayList<>();
            for (JsonElement name : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("loadOrder")) {
                names.add(name.getAsString());
            }
            return names;
        } catch (IOException | RuntimeException e) {
            PackFinder.LOGGER.error("[PackFinder] Can't read {}; loading alphabetically", orderFile, e);
            return List.of();
        }
    }

    /**
     * Moves this folder's packs to their places in the selection: below their anchors, or at the top.
     *
     * @param available ids of every pack the repository knows, selected or not
     */
    public List<Pack> reorder(List<Pack> selected, Collection<String> available) {
        Set<String> missing = new LinkedHashSet<>();
        List<Pack> result = placement.apply(selected, Pack::getId, missing::add);
        // Vanilla also rebuilds partial selections (e.g. while a world loads), so an anchor that exists but isn't
        // selected right now is normal. Only an anchor no pack has is a mistake in the order file.
        Set<String> unknown = new LinkedHashSet<>();
        for (String anchor : missing) {
            if (available.contains(anchor)) {
                PackFinder.LOGGER.debug("[PackFinder] {}: anchor {} is not selected in this rebuild", orderFile, anchor);
            } else {
                unknown.add(anchor);
            }
        }
        if (!unknown.equals(reportedMissing)) {
            reportedMissing = Set.copyOf(unknown);
            for (String anchor : unknown) {
                PackFinder.LOGGER.warn("[PackFinder] {} anchors on {}, which is not a pack; the packs listed before it"
                                + " load below the next anchor instead. Available packs: {}", orderFile, anchor,
                        String.join(", ", available.stream().filter(id -> !placement.ownIds().contains(id)).sorted()
                                .toList()));
            }
        }
        return result;
    }
}
