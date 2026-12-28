package dev.doolemc.craftbook.recipe;

import java.util.List;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What a recipe looks like. Later versions of the game have this themselves.
 *
 * @param width how many slots are in a row, for a shaped recipe only
 * @param slots what goes in, in the order of the recipe. Empty for a kind of recipe from another mod.
 * @param results everything it can make, never empty stacks
 * @param station the block it is made at
 */
public record RecipeShape(Kind kind, int width, List<Slot> slots, List<ItemStack> results, ItemStack station) {
    /** In the order in which they are offered. */
    public enum Kind {
        CRAFTING, COOKING, STONECUTTING, SMITHING, OTHER
    }

    /**
     * @param stacks everything that fits, empty when nothing in this game does
     * @param groups the tags that hold exactly these items
     * @param blank a place in the grid that stays empty
     */
    public record Slot(List<ItemStack> stacks, List<TagKey<Item>> groups, boolean blank) {
        public static final Slot BLANK = new Slot(List.of(), List.of(), true);
    }

    public boolean shaped() {
        return width > 0;
    }

    public int height() {
        return shaped() ? slots.size() / width : 0;
    }
}
