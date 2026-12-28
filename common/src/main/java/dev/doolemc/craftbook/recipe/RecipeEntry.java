package dev.doolemc.craftbook.recipe;

import dev.doolemc.craftbook.book.RecipeRef;
import java.util.List;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;

/** One way to make something, as the game would draw it. */
public record RecipeEntry(RecipeRef ref, RecipeDisplay display) {
    /** Everything it can make, never empty stacks. */
    public List<ItemStack> results(ContextMap context) {
        // These two show random colours and trims of an item that is put in, so what is put in says more.
        SlotDisplay shown = switch (display.result()) {
            case SlotDisplay.DyedSlotDemo dyed -> dyed.target();
            case SlotDisplay.SmithingTrimDemoSlotDisplay trimmed -> trimmed.base();
            case SlotDisplay other -> other;
        };
        return shown.resolveForStacks(context).stream().filter(stack -> !stack.isEmpty()).toList();
    }
}
