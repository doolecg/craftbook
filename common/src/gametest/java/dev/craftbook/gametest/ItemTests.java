package dev.craftbook.gametest;

import dev.craftbook.ModContent;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

final class ItemTests {
    private ItemTests() {
    }

    static void addTo(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("crafts_from_book_table_ink", helper -> {
            var grid = CraftingInput.of(2, 2, List.of(new ItemStack(Items.INK_SAC), ItemStack.EMPTY,
                    new ItemStack(Items.CRAFTING_TABLE), new ItemStack(Items.BOOK)));
            var recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel());
            helper.assertTrue(recipe.isPresent(), "nothing can be crafted");
            ItemStack made = recipe.get().value().assemble(grid, helper.getLevel().registryAccess());
            helper.assertTrue(made.is(ModContent.book()) && made.getCount() == 1, "crafted " + made);
            helper.succeed();
        });
        tests.put("does_not_stack", helper -> {
            helper.assertTrue(new ItemStack(ModContent.book()).getMaxStackSize() == 1, "the book stacks");
            helper.succeed();
        });
    }
}
