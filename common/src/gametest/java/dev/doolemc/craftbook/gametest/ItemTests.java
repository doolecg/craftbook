package dev.doolemc.craftbook.gametest;

import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.book.BookContents;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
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
        tests.put("a_book_with_the_old_id_is_kept", helper -> {
            CompoundTag components = new CompoundTag();
            components.put("craftbook:contents", BookContents.CODEC.encodeStart(NbtOps.INSTANCE, TestSupport.sample()).getOrThrow());
            CompoundTag old = new CompoundTag();
            old.putString("id", "craftbook:craftbook");
            old.putInt("count", 1);
            old.put("components", components);
            ItemStack read = ItemStack.CODEC.parse(helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE), old).getOrThrow();
            helper.assertTrue(read.is(ModContent.book()), "read " + read);
            TestSupport.equal(helper, read.get(ModContent.contents()), TestSupport.sample(), "what is in the book");
            helper.succeed();
        });
        tests.put("does_not_stack", helper -> {
            helper.assertTrue(new ItemStack(ModContent.book()).getMaxStackSize() == 1, "the book stacks");
            helper.succeed();
        });
    }
}
