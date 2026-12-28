package dev.doolemc.craftbook.fabric.gametest;

import dev.doolemc.craftbook.gametest.CraftBookGameTests;
import java.util.Set;
import java.util.TreeSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** Fabric finds tests by annotated method, so each shared test has a method of the same name here. */
public final class FabricGameTests {
    private static final String EMPTY = "craftbook_test:empty";

    @GameTest
    public void every_shared_test_is_listed(GameTestHelper helper) {
        Set<String> missing = new TreeSet<>(CraftBookGameTests.ALL.keySet());
        for (var method : FabricGameTests.class.getDeclaredMethods()) {
            missing.remove(method.getName());
        }
        helper.assertTrue(missing.isEmpty(), "Not listed in FabricGameTests: " + missing);
        helper.succeed();
    }

    private static void run(String name, GameTestHelper helper) {
        CraftBookGameTests.ALL.get(name).accept(helper);
    }

    // The item
    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void crafts_from_book_table_ink(GameTestHelper helper) {
        run("crafts_from_book_table_ink", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void does_not_stack(GameTestHelper helper) {
        run("does_not_stack", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void a_book_with_the_old_id_is_kept(GameTestHelper helper) {
        run("a_book_with_the_old_id_is_kept", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void settings_of_the_old_id_are_taken_over(GameTestHelper helper) {
        run("settings_of_the_old_id_are_taken_over", helper);
    }

    // What a book stores, changing it, and the lectern
    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void round_trip(GameTestHelper helper) {
        run("round_trip", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void unknown_item_survives(GameTestHelper helper) {
        run("unknown_item_survives", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void item_data_is_kept(GameTestHelper helper) {
        run("item_data_is_kept", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void newer_version_is_kept(GameTestHelper helper) {
        run("newer_version_is_kept", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void largest_fits(GameTestHelper helper) {
        run("largest_fits", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void limits(GameTestHelper helper) {
        run("limits", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void same_item_adds(GameTestHelper helper) {
        run("same_item_adds", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void open_replaces_and_close_removes(GameTestHelper helper) {
        run("open_replaces_and_close_removes", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void edit_changes_the_book(GameTestHelper helper) {
        run("edit_changes_the_book", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void edit_is_refused(GameTestHelper helper) {
        run("edit_is_refused", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void broken_message_is_ignored(GameTestHelper helper) {
        run("broken_message_is_ignored", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void lectern_takes_and_returns(GameTestHelper helper) {
        run("lectern_takes_and_returns", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void lectern_broken_drops_it(GameTestHelper helper) {
        run("lectern_broken_drops_it", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void lectern_still_takes_written_books(GameTestHelper helper) {
        run("lectern_still_takes_written_books", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void no_build_no_take(GameTestHelper helper) {
        run("no_build_no_take", helper);
    }

    // Recipes
    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void every_vanilla_type(GameTestHelper helper) {
        run("every_vanilla_type", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void piston_parts(GameTestHelper helper) {
        run("piston_parts", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void smelting_has_no_fuel(GameTestHelper helper) {
        run("smelting_has_no_fuel", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void milk_bucket_counts_each(GameTestHelper helper) {
        run("milk_bucket_counts_each", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void returned_only_when_the_same(GameTestHelper helper) {
        run("returned_only_when_the_same", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void either_item_is_one_part(GameTestHelper helper) {
        run("either_item_is_one_part", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void machine_recipe_is_listed(GameTestHelper helper) {
        run("machine_recipe_is_listed", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void special_and_switched_off_are_left_out(GameTestHelper helper) {
        run("special_and_switched_off_are_left_out", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void recipe_that_throws_is_skipped(GameTestHelper helper) {
        run("recipe_that_throws_is_skipped", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void broken_recipe_is_skipped(GameTestHelper helper) {
        run("broken_recipe_is_skipped", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void pieces_fit_and_join(GameTestHelper helper) {
        run("pieces_fit_and_join", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void half_a_batch_is_not_shown(GameTestHelper helper) {
        run("half_a_batch_is_not_shown", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void pieces_are_cut_once(GameTestHelper helper) {
        run("pieces_are_cut_once", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void keys_tell_components_apart(GameTestHelper helper) {
        run("keys_tell_components_apart", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void carried_counts_what_is_worn_and_damaged(GameTestHelper helper) {
        run("carried_counts_what_is_worn_and_damaged", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void items_are_in_order(GameTestHelper helper) {
        run("items_are_in_order", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void sensible_recipe_comes_first(GameTestHelper helper) {
        run("sensible_recipe_comes_first", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void stews_have_their_own_recipes(GameTestHelper helper) {
        run("stews_have_their_own_recipes", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void best_is_what_you_carry(GameTestHelper helper) {
        run("best_is_what_you_carry", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void unreadable_recipe_is_skipped(GameTestHelper helper) {
        run("unreadable_recipe_is_skipped", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void sent_on_join_and_after_the_tags(GameTestHelper helper) {
        run("sent_on_join_and_after_the_tags", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void settings_missing_file_gets_defaults(GameTestHelper helper) {
        run("settings_missing_file_gets_defaults", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void settings_are_read_back(GameTestHelper helper) {
        run("settings_are_read_back", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void settings_left_out_keep_defaults(GameTestHelper helper) {
        run("settings_left_out_keep_defaults", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void settings_out_of_range_are_limited(GameTestHelper helper) {
        run("settings_out_of_range_are_limited", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void settings_broken_file_is_kept(GameTestHelper helper) {
        run("settings_broken_file_is_kept", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void settings_empty_or_huge_file_gives_defaults(GameTestHelper helper) {
        run("settings_empty_or_huge_file_gives_defaults", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void lectern_slot_cannot_be_clicked(GameTestHelper helper) {
        run("lectern_slot_cannot_be_clicked", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void recipe_with_a_faulty_ingredient_is_left_out(GameTestHelper helper) {
        run("recipe_with_a_faulty_ingredient_is_left_out", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void carried_off_hand_then_main_hand_then_the_rest(GameTestHelper helper) {
        run("carried_off_hand_then_main_hand_then_the_rest", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void carried_in_a_bag_and_in_a_bag_in_it(GameTestHelper helper) {
        run("carried_in_a_bag_and_in_a_bag_in_it", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void a_book_from_before_has_one_list(GameTestHelper helper) {
        run("a_book_from_before_has_one_list", helper);
    }

    @GameTest(structure = EMPTY, maxTicks = CraftBookGameTests.MAX_TICKS)
    public void lists_are_added_activated_and_deleted(GameTestHelper helper) {
        run("lists_are_added_activated_and_deleted", helper);
    }
}
