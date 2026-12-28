package dev.doolemc.craftbook;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.doolemc.craftbook.core.ListPlace;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * The settings in {@code config/craftbook.json}. A file that cannot be used is left alone and the defaults apply,
 * until settings are saved from the game. It is then kept under another name.
 */
public final class CraftBookConfig {
    private static final long MAX_FILE_BYTES = 16 * 1024;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Path file;
    private final FileLayout values;
    private boolean fileUnusable;

    private CraftBookConfig(Path file, FileLayout values, boolean fileUnusable) {
        this.file = file;
        this.values = values;
        this.fileUnusable = fileUnusable;
    }

    /** Whether the list is on the screen while the player has a CraftBook. */
    public boolean list() {
        return values.list;
    }

    public void setList(boolean list) {
        values.list = list;
    }

    /** Whether a gathered item stays on the list with a tick. */
    public boolean ticks() {
        return values.ticks;
    }

    public void setTicks(boolean ticks) {
        values.ticks = ticks;
    }

    /** Whether the game says when an item is gathered and when the list is complete. */
    public boolean toasts() {
        return values.toasts;
    }

    public void setToasts(boolean toasts) {
        values.toasts = toasts;
    }

    public ListPlace listPlace() {
        return new ListPlace(values.listX, values.listY, values.listSize);
    }

    public void setListPlace(ListPlace place) {
        values.listX = place.x();
        values.listY = place.y();
        values.listSize = place.percent();
    }

    /** A file of this mod. What is in the one from before the mod had its present id is taken over once. */
    public static Path file(Path folder, String name) {
        Path file = folder.resolve(CraftBook.MOD_ID + name);
        Path old = folder.resolve(CraftBook.OLD_ID + name);
        if (Files.notExists(file) && Files.isRegularFile(old)) {
            try {
                Files.copy(old, file);
            } catch (IOException e) {
                CraftBook.LOGGER.warn("Could not take over {}: {}", old.getFileName(), e.toString());
            }
        }
        return file;
    }

    public static CraftBookConfig load(Path file) {
        if (!Files.isRegularFile(file)) {
            CraftBookConfig defaults = new CraftBookConfig(file, new FileLayout(), false);
            defaults.save();
            return defaults;
        }
        FileLayout layout = read(file);
        return new CraftBookConfig(file, layout != null ? layout : new FileLayout(), layout == null);
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            if (fileUnusable) {
                Files.move(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
                fileUnusable = false;
            }
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(values, writer);
            }
        } catch (IOException | RuntimeException e) {
            CraftBook.LOGGER.warn("Could not write {}: {}", file.getFileName(), e.toString());
        }
    }

    private static FileLayout read(Path file) {
        try {
            if (Files.size(file) > MAX_FILE_BYTES) {
                CraftBook.LOGGER.warn("{} is too large to be a settings file, using defaults", file.getFileName());
                return null;
            }
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                return GSON.fromJson(reader, FileLayout.class);
            }
        } catch (IOException | RuntimeException e) {
            CraftBook.LOGGER.warn("Could not read {}, using defaults: {}", file.getFileName(), e.toString());
            return null;
        }
    }

    /** The file as Gson reads and writes it. An option missing from the file keeps the value given here. */
    private static final class FileLayout {
        boolean list = true;
        boolean ticks = true;
        boolean toasts = true;
        double listX = ListPlace.DEFAULT.x();
        double listY = ListPlace.DEFAULT.y();
        int listSize = ListPlace.DEFAULT.percent();
    }
}
