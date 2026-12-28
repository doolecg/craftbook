package dev.doolemc.craftbook.recipe;

import dev.doolemc.craftbook.book.RecipeRef;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/** One way to make something. */
public record RecipeEntry(RecipeRef ref, RecipeShape shape) {
    /** Everything it can make, never empty stacks. */
    public List<ItemStack> results() {
        return shape.results();
    }
}
