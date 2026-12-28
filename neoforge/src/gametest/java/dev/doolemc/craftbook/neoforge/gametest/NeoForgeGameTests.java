package dev.doolemc.craftbook.neoforge.gametest;

import dev.doolemc.craftbook.book.RecipeRef;
import dev.doolemc.craftbook.gametest.CraftBookGameTests;
import dev.doolemc.craftbook.recipe.BookList;
import dev.doolemc.craftbook.recipe.RecipeEntry;
import dev.doolemc.craftbook.recipe.RecipeIndex;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(NeoForgeGameTests.MOD_ID)
public final class NeoForgeGameTests {
    static final String MOD_ID = "craftbook_test";
    private static final String WORN_TOOL = "worn_tool_stays_in_the_grid";
    private static final String ENDLESS = "endless_data_costs_no_recipes";

    public NeoForgeGameTests(IEventBus modBus) {
        DeferredRegister<Consumer<GameTestHelper>> functions = DeferredRegister.create(Registries.TEST_FUNCTION, MOD_ID);
        CraftBookGameTests.ALL.forEach((name, test) -> functions.register(name, () -> test));
        DeferredRegister.Items items = DeferredRegister.createItems(MOD_ID);
        var hammer = items.registerItem("hammer", HammerItem::new);
        items.register(modBus);
        functions.register(WORN_TOOL, () -> helper -> {
            var recipe = new RecipeEntry(new RecipeRef(id("plate"), 0), new ShapelessCraftingRecipeDisplay(
                    List.of(new SlotDisplay.ItemSlotDisplay(hammer), new SlotDisplay.ItemSlotDisplay(Items.IRON_INGOT.builtInRegistryHolder())),
                    new SlotDisplay.ItemSlotDisplay(Items.IRON_NUGGET.builtInRegistryHolder()), SlotDisplay.Empty.INSTANCE));
            var parts = BookList.toCore(recipe, SlotDisplayContext.fromLevel(helper.getLevel())).parts();
            helper.assertTrue(parts.getFirst().returned() && !parts.getLast().returned(), "the hammer should stay: " + parts);
            helper.succeed();
        });
        DeferredRegister.DataComponents components = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);
        var data = components.<Endless>registerComponentType("endless", builder -> builder.persistent(Endless.CODEC));
        components.register(modBus);
        functions.register(ENDLESS, () -> helper -> {
            ItemStack endless = new ItemStack(Items.STICK);
            endless.set(data.get(), Endless.VALUE);
            var first = recipe("endless", new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromNonEmptyStack(endless)));
            var second = recipe("good", new SlotDisplay.ItemSlotDisplay(Items.IRON_NUGGET.builtInRegistryHolder()));
            var index = RecipeIndex.of(List.of(first, second), helper.getLevel().registryAccess());
            helper.assertTrue(index.makes(endless.copy()).equals(List.of(first)), "the item with endless data is lost");
            helper.assertTrue(index.makes(new ItemStack(Items.IRON_NUGGET)).equals(List.of(second)), "the other recipe is lost");
            helper.succeed();
        });
        functions.register(modBus);
        NeoForgeModPlaces.add();
        modBus.addListener(RegisterGameTestsEvent.class, event -> {
            var environment = event.registerEnvironment(id("default"));
            List<String> names = new ArrayList<>(CraftBookGameTests.ALL.keySet());
            names.add(WORN_TOOL);
            names.add(ENDLESS);
            for (String name : names) {
                event.registerTest(id(name), new FunctionGameTestInstance(
                        ResourceKey.create(Registries.TEST_FUNCTION, id(name)),
                        new TestData<>(environment, id("empty"), CraftBookGameTests.MAX_TICKS, 0, true)));
            }
        });
    }

    private static RecipeEntry recipe(String name, SlotDisplay result) {
        return new RecipeEntry(new RecipeRef(id(name), 0), new ShapelessCraftingRecipeDisplay(
                List.of(new SlotDisplay.ItemSlotDisplay(Items.DIRT.builtInRegistryHolder())), result, SlotDisplay.Empty.INSTANCE));
    }

    /** Says only by its stack what is left of it, which NeoForge allows. */
    private static final class HammerItem extends Item {
        HammerItem(Properties properties) {
            super(properties);
        }

        @Override
        public ItemStackTemplate getCraftingRemainder(ItemInstance instance) {
            return new ItemStackTemplate(this);
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
