package dev.doolemc.craftbook.recipe;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.book.RecipeRef;
import dev.doolemc.craftbook.core.CraftRecipe;
import dev.doolemc.craftbook.core.CraftRecipe.Part;
import dev.doolemc.craftbook.recipe.RecipeShape.Kind;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jspecify.annotations.Nullable;

/** All recipes the client knows. Used on the client's main thread only. */
public final class RecipeIndex {
    private static final Comparator<RecipeEntry> ORDER = Comparator.<RecipeEntry, Kind>comparing(entry -> entry.shape().kind())
            .thenComparing(entry -> entry.ref().recipe());
    private static int generations;
    private static RecipeIndex current = of(List.of());

    private final int generation = ++generations;
    private final Map<RecipeRef, RecipeEntry> byRef = new HashMap<>();
    private final Map<RecipeRef, CraftRecipe> cores = new HashMap<>();
    private final Map<String, List<RecipeEntry>> byResult = new HashMap<>();
    private final Map<String, List<RecipeEntry>> sorted = new HashMap<>();
    private final List<ItemStack> items;

    private RecipeIndex(List<RecipeEntry> entries) {
        List<ItemStack> found = new ArrayList<>();
        for (RecipeEntry entry : entries.stream().sorted(ORDER).toList()) {
            try {
                // Everything a screen asks for later, so that a faulty recipe of a mod shows up here and is left out whole.
                CraftRecipe core = BookList.toCore(entry);
                if (core != null) {
                    cores.put(entry.ref(), core);
                }
                for (ItemStack result : entry.results()) {
                    List<RecipeEntry> makes = byResult.computeIfAbsent(ItemKeys.of(result), key -> {
                        found.add(result.copyWithCount(1));
                        return new ArrayList<>();
                    });
                    if (makes.isEmpty() || makes.getLast() != entry) {
                        makes.add(entry);
                    }
                }
                byRef.put(entry.ref(), entry);
            } catch (RuntimeException | LinkageError | StackOverflowError e) {
                CraftBook.LOGGER.warn("Left out recipe {}, it cannot be shown: {}", entry.ref().recipe(), e.toString());
            }
        }
        found.sort(Comparator.comparingInt(stack -> BuiltInRegistries.ITEM.getId(stack.getItem())));
        items = List.copyOf(found);
    }

    public static RecipeIndex of(List<RecipeEntry> entries) {
        return new RecipeIndex(entries);
    }

    /** Takes in the recipes the server sent, after the tags they use. */
    public static void read(Collection<RecipeHolder<?>> recipes, FeatureFlagSet features, HolderLookup.Provider registries) {
        current = of(RecipeSource.read(recipes, features, registries));
    }

    public static RecipeIndex current() {
        return current;
    }

    /** Forgets everything, for when the player goes to another server. */
    public static void clear() {
        current = of(List.of());
    }

    /** Another number means that the recipes have changed. */
    public int generation() {
        return generation;
    }

    /** Everything that can be made, in the order of the game's own item list. Not to be changed. */
    public List<ItemStack> items() {
        return items;
    }

    /** The ways to make this item, the most sensible first. A damaged or renamed item is made like a new one. */
    public List<RecipeEntry> makes(ItemStack stack) {
        List<RecipeEntry> exact = makes(ItemKeys.of(stack));
        if (!exact.isEmpty() || stack.getComponentsPatch().isEmpty()) {
            return exact;
        }
        // Other data makes it another item: nobody gets an ominous banner from the recipe of a white one.
        ItemStack unused = stack.copy();
        reset(unused, DataComponents.DAMAGE);
        reset(unused, DataComponents.CUSTOM_NAME);
        reset(unused, DataComponents.REPAIR_COST);
        return makes(ItemKeys.of(unused));
    }

    private static <T> void reset(ItemStack stack, DataComponentType<T> type) {
        stack.set(type, stack.getPrototype().get(type));
    }

    List<RecipeEntry> makes(String key) {
        return sorted.computeIfAbsent(key, result -> byResult.getOrDefault(result, List.of()).stream()
                .sorted(Comparator.<RecipeEntry, Boolean>comparing(entry -> isDetour(entry, result))
                        .thenComparing(entry -> entry.shape().kind()).thenComparingInt(this::cookingRank)).toList());
    }

    public @Nullable RecipeEntry find(RecipeRef ref) {
        return byRef.get(ref);
    }

    /** The recipe for the sums, or null when it cannot be counted, see {@link BookList#toCore}. */
    public @Nullable CraftRecipe core(RecipeEntry entry) {
        return cores.get(entry.ref());
    }

    /**
     * Whether the recipe starts from the item itself: it mends, dyes or trims it, unpacks a block that is made of it, or
     * puts together the nuggets it can be taken apart into.
     */
    private boolean isDetour(RecipeEntry entry, String result) {
        CraftRecipe recipe = core(entry);
        if (recipe == null) {
            return false;
        }
        List<Part> parts = recipe.parts();
        if (parts.stream().anyMatch(part -> part.ingredient().options().contains(result))) {
            return true;
        }
        // A dye and one of the other colours.
        if (parts.size() == 2 && parts.stream().anyMatch(RecipeIndex::isDye)
                && parts.stream().anyMatch(part -> part.ingredient().options().size() > 1)) {
            return true;
        }
        return parts.size() == 1 && (parts.getFirst().count() == 1 ? isMadeOf(parts.getFirst(), result, 1) : comesFrom(parts.getFirst(), result));
    }

    private boolean comesFrom(Part part, String item) {
        return part.ingredient().options().stream().allMatch(option -> byResult.getOrDefault(option, List.of()).stream()
                .map(this::core)
                .anyMatch(way -> way != null && way.yield() > 1 && way.parts().size() == 1 && way.parts().getFirst().count() == 1
                        && way.parts().getFirst().ingredient().options().equals(List.of(item))));
    }

    /** Raw iron before ore blocks, and an ordinary furnace before the faster ones. */
    private int cookingRank(RecipeEntry entry) {
        if (entry.shape().kind() != Kind.COOKING) {
            return 0;
        }
        List<ItemStack> inputs = entry.shape().slots().getFirst().stacks();
        boolean block = !inputs.isEmpty() && inputs.getFirst().getItem() instanceof BlockItem;
        return (block ? 2 : 0) + (entry.shape().station().is(Items.FURNACE) ? 0 : 1);
    }

    private static boolean isDye(Part part) {
        List<String> options = part.ingredient().options();
        return options.size() == 1 && ItemKeys.item(options.getFirst()) instanceof DyeItem;
    }

    /** @param steps how many crafts may lie between, one for a waxed block of copper */
    private boolean isMadeOf(Part part, String item, int steps) {
        return part.ingredient().options().stream().allMatch(option -> {
            List<RecipeEntry> ways = byResult.getOrDefault(option, List.of());
            return !ways.isEmpty() && ways.stream().allMatch(way -> {
                CraftRecipe recipe = core(way);
                return recipe != null && recipe.parts().stream().anyMatch(needed ->
                        needed.ingredient().options().equals(List.of(item)) || steps > 0 && isMadeOf(needed, item, steps - 1));
            });
        });
    }
}
