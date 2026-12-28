package dev.doolemc.craftbook.recipe;

import dev.doolemc.craftbook.book.RecipeRef;
import dev.doolemc.craftbook.core.CraftRecipe.Part;
import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.core.CraftRecipe;
import dev.doolemc.craftbook.core.Ingredient;
import dev.doolemc.craftbook.recipe.RecipeShape.Kind;
import dev.doolemc.craftbook.recipe.RecipeShape.Slot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Turns recipes and the player's bag into what the sums work with. */
public final class BookList {
    private BookList() {
    }

    /**
     * What one craft needs and gives, or null when that cannot be known. A kind of recipe from another mod says what it
     * makes, but has no common way to ask what goes in. A recipe without parts, or
     * with a slot that nothing fits in, cannot be counted either.
     */
    public static @Nullable CraftRecipe toCore(RecipeEntry entry) {
        // Only a crafting grid gives something back.
        boolean grid = entry.shape().kind() == Kind.CRAFTING;
        Map<Ingredient, Part> parts = new LinkedHashMap<>();
        for (Slot slot : entry.shape().slots()) {
            if (slot.blank()) {
                continue;
            }
            if (slot.stacks().isEmpty()) {
                return null;
            }
            Ingredient ingredient = ingredient(slot.stacks());
            Part part = new Part(ingredient, slot.stacks().getFirst().getCount(), grid && slot.stacks().stream().allMatch(BookList::returned));
            parts.merge(ingredient, part, (a, b) -> new Part(ingredient, a.count() + b.count(), a.returned() && b.returned()));
        }
        if (parts.isEmpty() || entry.results().isEmpty()) {
            return null;
        }
        ItemStack result = entry.results().getFirst();
        return new CraftRecipe(ItemKeys.of(result), result.getCount(), List.copyOf(parts.values()));
    }

    /** Whether the craft leaves this same item in the grid. */
    private static boolean returned(ItemStack stack) {
        ItemStack left = CraftBook.platform().craftingRemainder(stack);
        return !left.isEmpty() && left.is(stack.getItem());
    }

    public static Ingredient ingredient(List<ItemStack> options) {
        return new Ingredient(options.stream().map(ItemKeys::of).toList());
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
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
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
}
