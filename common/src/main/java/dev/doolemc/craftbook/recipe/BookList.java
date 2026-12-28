package dev.doolemc.craftbook.recipe;

import dev.doolemc.craftbook.book.RecipeRef;
import dev.doolemc.craftbook.core.CraftRecipe.Part;
import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.core.CraftRecipe;
import dev.doolemc.craftbook.core.Ingredient;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.display.DisplayContentsFactory;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.crafting.display.StonecutterRecipeDisplay;
import org.jspecify.annotations.Nullable;

/** Turns recipes and the player's bag into what the sums work with. */
public final class BookList {
    private static final Options OPTIONS = new Options();

    private BookList() {
    }

    /**
     * What one craft needs and gives, or null when that cannot be known. A display type of another mod says what it
     * makes and where, but has no common way to ask what goes in. A recipe without parts, or
     * with a slot that nothing fits in, cannot be counted either.
     */
    public static @Nullable CraftRecipe toCore(RecipeEntry entry, ContextMap context) {
        List<SlotDisplay> slots = slots(entry.display());
        List<ItemStack> results = entry.results(context);
        if (results.isEmpty()) {
            return null;
        }
        // Only a crafting grid gives something back.
        boolean grid = entry.display() instanceof ShapedCraftingRecipeDisplay || entry.display() instanceof ShapelessCraftingRecipeDisplay;
        Map<Ingredient, Part> parts = new LinkedHashMap<>();
        for (SlotDisplay slot : slots) {
            if (slot instanceof SlotDisplay.Empty) {
                continue;
            }
            List<Option> options = resolve(slot, context);
            if (options.isEmpty()) {
                return null;
            }
            Ingredient ingredient = ingredient(options.stream().map(Option::stack).toList());
            Part part = new Part(ingredient, options.getFirst().stack().getCount(), grid && options.stream().allMatch(Option::returned));
            parts.merge(ingredient, part, (a, b) -> new Part(ingredient, a.count() + b.count(), a.returned() && b.returned()));
        }
        if (parts.isEmpty()) {
            return null;
        }
        ItemStack result = results.getFirst();
        return new CraftRecipe(ItemKeys.of(result), result.getCount(), List.copyOf(parts.values()));
    }

    /** What goes in, in the order of the recipe. Empty for a display type of another mod. */
    public static List<SlotDisplay> slots(RecipeDisplay display) {
        return switch (display) {
            case ShapedCraftingRecipeDisplay shaped -> shaped.ingredients();
            case ShapelessCraftingRecipeDisplay shapeless -> shapeless.ingredients();
            case FurnaceRecipeDisplay furnace -> List.of(furnace.ingredient());
            case StonecutterRecipeDisplay stonecutter -> List.of(stonecutter.input());
            case SmithingRecipeDisplay smithing -> List.of(smithing.template(), smithing.base(), smithing.addition());
            default -> List.of();
        };
    }

    /** Everything that fits in a slot, without what is left over after the craft. */
    public static List<ItemStack> options(SlotDisplay slot, ContextMap context) {
        return resolve(slot, context).stream().map(Option::stack).toList();
    }

    public static Ingredient ingredient(List<ItemStack> options) {
        return new Ingredient(options.stream().map(ItemKeys::of).toList());
    }

    private static List<Option> resolve(SlotDisplay slot, ContextMap context) {
        return slot.resolve(context, OPTIONS).filter(option -> !option.stack().isEmpty()).toList();
    }

    /** The ways to make any of these items. First come those that the carried parts are enough for most often. */
    public static List<RecipeRef> bestFor(Ingredient ingredient, RecipeIndex index, Map<String, Integer> carried) {
        Map<RecipeRef, Double> crafts = new LinkedHashMap<>();
        ingredient.options().stream()
                .sorted(Comparator.comparingInt(option -> BuiltInRegistries.ITEM.getId(ItemKeys.item(option))))
                .flatMap(option -> index.makes(option).stream())
                .forEach(entry -> {
                    CraftRecipe recipe = index.core(entry);
                    if (recipe != null) {
                        crafts.putIfAbsent(entry.ref(), crafts(recipe, carried));
                    }
                });
        List<RecipeRef> best = new ArrayList<>(crafts.keySet());
        best.sort(Comparator.comparing(crafts::get, Comparator.reverseOrder()));
        return best;
    }

    /** How often the carried parts are enough. Below one it is the share of the parts that is there. */
    private static double crafts(CraftRecipe recipe, Map<String, Integer> carried) {
        double least = Double.MAX_VALUE;
        double share = 0;
        for (Part part : recipe.parts()) {
            long have = part.ingredient().options().stream().mapToLong(option -> carried.getOrDefault(option, 0)).sum();
            double times = (double) have / part.count();
            least = Math.min(least, times);
            share += Math.min(times, 1) / recipe.parts().size();
        }
        return least >= 1 ? least : share;
    }

    /**
     * What the player has on them. An item with components, such as a damaged or renamed tool, counts under its own key
     * and under the plain one, because a recipe that asks for the plain item takes it in any state.
     */
    public static Map<String, Integer> carried(Inventory inventory) {
        Map<String, Integer> carried = new HashMap<>();
        for (ItemStack stack : inventory) {
            if (stack.isEmpty()) {
                continue;
            }
            String key = ItemKeys.of(stack);
            String plain = ItemKeys.plain(stack);
            carried.merge(key, stack.getCount(), Integer::sum);
            if (!key.equals(plain)) {
                carried.merge(plain, stack.getCount(), Integer::sum);
            }
        }
        return carried;
    }

    /** @param returned the craft leaves this same item in the grid */
    private record Option(ItemStack stack, boolean returned) {
    }

    private static final class Options implements DisplayContentsFactory.ForStacks<Option>, DisplayContentsFactory.ForRemainders<Option> {
        @Override
        public Option forStack(ItemStack stack) {
            ItemStackTemplate remainder = CraftBook.platform().craftingRemainder(stack);
            return new Option(stack, remainder != null && stack.is(remainder.item().value()));
        }

        @Override
        public Option addRemainder(Option option, List<Option> remainders) {
            return new Option(option.stack(), remainders.stream().anyMatch(left -> left.stack().is(option.stack().getItem())));
        }
    }
}
