package dev.doolemc.craftbook.gametest;

import dev.doolemc.craftbook.CraftBookConfig;
import dev.doolemc.craftbook.core.ListPlace;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;

final class ConfigTests {
    private interface FileTest {
        void run(GameTestHelper helper, Path file) throws IOException;
    }

    private ConfigTests() {
    }

    static void addTo(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("settings_missing_file_gets_defaults", inFolder((helper, file) -> {
            assertDefaults(helper, CraftBookConfig.load(file));
            helper.assertTrue(Files.readString(file).contains("\"listSize\": 100"), "the file says " + Files.readString(file));
        }));
        tests.put("settings_are_read_back", inFolder((helper, file) -> {
            CraftBookConfig config = CraftBookConfig.load(file);
            config.setList(false);
            config.setTicks(false);
            config.setToasts(false);
            config.setListPlace(new ListPlace(0.25, 0.75, 67));
            config.save();
            CraftBookConfig again = CraftBookConfig.load(file);
            helper.assertTrue(!again.list() && !again.ticks() && !again.toasts() && again.listPlace().equals(new ListPlace(0.25, 0.75, 67)), "read back " + again.listPlace());
        }));
        tests.put("settings_of_the_old_id_are_taken_over", inFolder((helper, file) -> {
            Files.writeString(file.resolveSibling("craftbook.json"), "{\"list\": false}");
            CraftBookConfig config = CraftBookConfig.load(CraftBookConfig.file(file.getParent(), ".json"));
            helper.assertTrue(!config.list() && config.ticks(), "the old settings are lost");
            config.setList(true);
            config.save();
            helper.assertTrue(CraftBookConfig.load(CraftBookConfig.file(file.getParent(), ".json")).list(), "taken over again");
        }));
        tests.put("settings_left_out_keep_defaults", inFolder((helper, file) -> {
            Files.writeString(file, "{\"list\": false}");
            CraftBookConfig config = CraftBookConfig.load(file);
            helper.assertTrue(!config.list() && config.ticks() && config.toasts() && config.listPlace().equals(ListPlace.DEFAULT), "place " + config.listPlace());
        }));
        tests.put("settings_out_of_range_are_limited", inFolder((helper, file) -> {
            Files.writeString(file, "{\"listX\": -4, \"listY\": 1e300, \"listSize\": 2000000000}");
            ListPlace place = CraftBookConfig.load(file).listPlace();
            helper.assertTrue(place.equals(new ListPlace(0, 1, ListPlace.MAX_PERCENT)), "place " + place);
        }));
        tests.put("settings_broken_file_is_kept", inFolder((helper, file) -> {
            Files.writeString(file, "{\"list\": fal");
            CraftBookConfig config = CraftBookConfig.load(file);
            assertDefaults(helper, config);
            helper.assertTrue(Files.readString(file).equals("{\"list\": fal"), "loading changed the file");
            config.setList(false);
            config.save();
            helper.assertTrue(Files.readString(file.resolveSibling("doolemc_craftbook.json.broken")).equals("{\"list\": fal"), "the old file is lost");
            helper.assertTrue(!CraftBookConfig.load(file).list(), "the new settings were not saved");
        }));
        tests.put("settings_empty_or_huge_file_gives_defaults", inFolder((helper, file) -> {
            Files.writeString(file, "");
            assertDefaults(helper, CraftBookConfig.load(file));
            Files.writeString(file, "{\"list\": false}" + " ".repeat(17 * 1024));
            assertDefaults(helper, CraftBookConfig.load(file));
        }));
    }

    private static void assertDefaults(GameTestHelper helper, CraftBookConfig config) {
        helper.assertTrue(config.list() && config.listPlace().equals(ListPlace.DEFAULT), "not the defaults: " + config.listPlace());
    }

    private static Consumer<GameTestHelper> inFolder(FileTest test) {
        return helper -> {
            try {
                Path folder = Files.createTempDirectory("craftbook");
                try {
                    test.run(helper, folder.resolve("doolemc_craftbook.json"));
                } finally {
                    try (var files = Files.list(folder)) {
                        for (Path file : files.toList()) {
                            Files.delete(file);
                        }
                    }
                    Files.delete(folder);
                }
            } catch (IOException e) {
                throw new GameTestAssertException("files: " + e);
            }
            helper.succeed();
        };
    }
}
