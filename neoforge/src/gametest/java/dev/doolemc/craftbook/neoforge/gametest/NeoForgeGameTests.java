package dev.doolemc.craftbook.neoforge.gametest;

import dev.doolemc.craftbook.book.RecipeRef;
import dev.doolemc.craftbook.gametest.CraftBookGameTests;
import dev.doolemc.craftbook.recipe.BookList;
import dev.doolemc.craftbook.recipe.RecipeEntry;
import dev.doolemc.craftbook.recipe.RecipeIndex;
import dev.doolemc.craftbook.recipe.RecipeShape;
import dev.doolemc.craftbook.recipe.RecipeShape.Slot;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(NeoForgeGameTests.MOD_ID)
public final class NeoForgeGameTests {
    static final String MOD_ID = "craftbook_test";
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredItem<HammerItem> HAMMER = ITEMS.registerItem("hammer", HammerItem::new);

    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);
    private static final Supplier<DataComponentType<Endless>> ENDLESS =
            COMPONENTS.registerComponentType("endless", builder -> builder.persistent(Endless.CODEC));

    public NeoForgeGameTests(IEventBus modBus) {
        ITEMS.register(modBus);
        COMPONENTS.register(modBus);
        modBus.addListener(RegisterGameTestsEvent.class, event -> {
            event.register(CraftBookGameTests.class);
            event.register(NeoForgeGameTests.class);
        });
    }

    @GameTestGenerator
    public static List<TestFunction> own() {
        return List.of(CraftBookGameTests.function("worn_tool_stays_in_the_grid", helper -> {
            var ref = new RecipeRef(ResourceLocation.fromNamespaceAndPath(MOD_ID, "plate"), 0);
            var recipe = new RecipeEntry(ref, new RecipeShape(RecipeShape.Kind.CRAFTING, 0,
                    List.of(slot(HAMMER.toStack()), slot(new ItemStack(Items.IRON_INGOT))), List.of(new ItemStack(Items.IRON_NUGGET)), ItemStack.EMPTY));
            var parts = BookList.toCore(recipe).parts();
            helper.assertTrue(parts.getFirst().returned() && !parts.getLast().returned(), "the hammer should stay: " + parts);
            helper.succeed();
        }), CraftBookGameTests.function("endless_data_costs_no_recipes", helper -> {
            ItemStack endless = new ItemStack(Items.STICK);
            endless.set(ENDLESS.get(), Endless.VALUE);
            var first = new RecipeEntry(new RecipeRef(ResourceLocation.fromNamespaceAndPath(MOD_ID, "endless"), 0), new RecipeShape(RecipeShape.Kind.CRAFTING, 0,
                    List.of(slot(new ItemStack(Items.DIRT))), List.of(endless), ItemStack.EMPTY));
            var second = new RecipeEntry(new RecipeRef(ResourceLocation.fromNamespaceAndPath(MOD_ID, "good"), 0), new RecipeShape(RecipeShape.Kind.CRAFTING, 0,
                    List.of(slot(new ItemStack(Items.DIRT))), List.of(new ItemStack(Items.IRON_NUGGET)), ItemStack.EMPTY));
            var index = RecipeIndex.of(List.of(first, second));
            helper.assertTrue(index.makes(endless.copy()).equals(List.of(first)), "the item with endless data is lost");
            helper.assertTrue(index.makes(new ItemStack(Items.IRON_NUGGET)).equals(List.of(second)), "the other recipe is lost");
            helper.succeed();
        }));
    }

    private static Slot slot(ItemStack stack) {
        return new Slot(List.of(stack), List.of(), false);
    }

    /** Says only by its stack what is left of it, which NeoForge allows. */
    private static final class HammerItem extends Item {
        HammerItem(Properties properties) {
            super(properties);
        }

        @Override
        public boolean hasCraftingRemainingItem(ItemStack stack) {
            return true;
        }

        @Override
        public ItemStack getCraftingRemainingItem(ItemStack stack) {
            return stack.copy();
        }
    }
}
