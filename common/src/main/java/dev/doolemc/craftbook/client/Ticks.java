package dev.doolemc.craftbook.client;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.CraftBookConfig;
import dev.doolemc.craftbook.book.ItemList;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What this player has ticked off, for every list. It is not kept in the book, because the book can be in a bag of
 * another mod, and changing what is in there is not ours to do.
 */
final class Ticks {
    /** Lists that were not looked at for the longest time are forgotten beyond this. */
    private static final int MAX_LISTS = 500;
    private static final Gson GSON = new Gson();
    private static Map<String, Map<String, Long>> lists;
    private static boolean unsaved;
    private static int generation;

    private Ticks() {
    }

    private static Path file() {
        return CraftBookConfig.file(CraftBook.platform().configDir(), "-ticks.json");
    }

    private static Map<String, Map<String, Long>> lists() {
        if (lists == null) {
            lists = new LinkedHashMap<>(16, 0.75F, true);
            if (Files.isRegularFile(file())) {
                try {
                    Map<String, Map<String, Long>> read = GSON.fromJson(Files.readString(file()), new TypeToken<Map<String, Map<String, Long>>>() {
                    }.getType());
                    read.forEach((list, ticks) -> lists.put(list, new HashMap<>(ticks)));
                } catch (IOException | JsonParseException | NullPointerException e) {
                    CraftBook.LOGGER.warn("Could not read {}, the ticks in it are lost: {}", file().getFileName(), e.toString());
                }
            }
        }
        return lists;
    }

    /** A list from before lists had ids is known by what is on it. */
    private static String key(ItemList list) {
        return list.id() != 0 ? Integer.toHexString(list.id()) : "old " + Integer.toHexString(list.saved().hashCode());
    }

    /** To be changed directly, followed by {@link #changed}. */
    static Map<String, Long> of(ItemList list) {
        return lists().computeIfAbsent(key(list), key -> new HashMap<>());
    }

    static void changed() {
        unsaved = true;
        generation++;
    }

    /** Another number means that something was ticked off, or no longer is. */
    static int generation() {
        return generation;
    }

    /** The list got an id. */
    static void move(ItemList from, ItemList to) {
        of(to).putAll(of(from));
        changed();
    }

    static void save() {
        if (!unsaved) {
            return;
        }
        unsaved = false;
        lists.values().removeIf(Map::isEmpty);
        var oldest = lists.entrySet().iterator();
        for (int tooMany = lists.size() - MAX_LISTS; tooMany > 0; tooMany--) {
            oldest.next();
            oldest.remove();
        }
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(lists));
        } catch (IOException e) {
            CraftBook.LOGGER.warn("Could not write {}: {}", file().getFileName(), e.toString());
        }
    }
}
