package dev.doolemc.craftbook.recipe;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.book.RecipeRef;
import dev.doolemc.craftbook.core.CraftRecipe;
import dev.doolemc.craftbook.core.CraftRecipe.Part;
import dev.doolemc.craftbook.network.RecipesPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.crafting.display.StonecutterRecipeDisplay;
import org.jspecify.annotations.Nullable;

/** All recipes the client knows. Used on the client's main thread only. */
public final class RecipeIndex {
    private static final Comparator<RecipeEntry> ORDER = Comparator.<RecipeEntry>comparingInt(entry -> kind(entry.display()))
            .thenComparing(entry -> entry.ref().recipe())
            .thenComparingInt(entry -> entry.ref().display());
    private static final Map<Integer, RecipesPayload> WAITING = new HashMap<>();
    private static int waitingBatch;
    private static int generations;
    private static RecipeIndex current = of(List.of(), RegistryAccess.EMPTY);

    private final int generation = ++generations;
    private final ContextMap context;
    private final Map<RecipeRef, RecipeEntry> byRef = new HashMap<>();
    private final Map<RecipeRef, CraftRecipe> cores = new HashMap<>();
    private final Map<String, List<RecipeEntry>> byResult = new HashMap<>();
    private final Map<String, List<RecipeEntry>> sorted = new HashMap<>();
    private final List<ItemStack> items;

    private RecipeIndex(List<RecipeEntry> entries, RegistryAccess registries) {
        context = new ContextMap.Builder().withParameter(SlotDisplayContext.REGISTRIES, registries).create(SlotDisplayContext.CONTEXT);
        List<ItemStack> found = new ArrayList<>();
        for (RecipeEntry entry : entries.stream().sorted(ORDER).toList()) {
            try {
                // Everything a screen asks for later, so that a faulty recipe of a mod shows up here and is left out whole.
                List<ItemStack> results = entry.results(context);
                CraftRecipe core = BookList.toCore(entry, context);
                entry.display().craftingStation().resolveForFirstStack(context);
                if (core != null) {
                    cores.put(entry.ref(), core);
                }
                for (ItemStack result : results) {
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

    public static RecipeIndex of(List<RecipeEntry> entries, RegistryAccess registries) {
        return new RecipeIndex(entries, registries);
    }

    /** Takes in a message. The old recipes stay until the last piece of the new ones is here. */
    public static void accept(RecipesPayload piece, RegistryAccess registries) {
        if (piece.batch() != waitingBatch) {
            WAITING.clear();
            waitingBatch = piece.batch();
        }
        WAITING.put(piece.piece(), piece);
        if (WAITING.size() < piece.pieces()) {
            return;
        }
        List<RecipesPayload> pieces = List.copyOf(WAITING.values());
        WAITING.clear();
        current = of(pieces.stream().flatMap(part -> RecipePieces.read(part, registries).stream()).toList(), registries);
    }

    public static RecipeIndex current() {
        return current;
    }

    /** Forgets everything, for when the player goes to another server. */
    public static void clear() {
        WAITING.clear();
        current = of(List.of(), RegistryAccess.EMPTY);
    }

    /** Another number means that the recipes have changed. */
    public int generation() {
        return generation;
    }

    public ContextMap context() {
        return context;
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
                        .thenComparingInt(entry -> kind(entry.display())).thenComparingInt(this::cookingRank)).toList());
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
        if (!(entry.display() instanceof FurnaceRecipeDisplay furnace)) {
            return 0;
        }
        List<ItemStack> inputs = BookList.options(furnace.ingredient(), context);
        boolean block = !inputs.isEmpty() && inputs.getFirst().getItem() instanceof BlockItem;
        return (block ? 2 : 0) + (furnace.craftingStation().resolveForFirstStack(context).is(Items.FURNACE) ? 0 : 1);
    }

    private static boolean isDye(Part part) {
        List<String> options = part.ingredient().options();
        return options.size() == 1 && ItemKeys.item(options.getFirst()).components().has(DataComponents.DYE);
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

    private static int kind(RecipeDisplay display) {
        return switch (display) {
            case ShapedCraftingRecipeDisplay shaped -> 0;
            case ShapelessCraftingRecipeDisplay shapeless -> 0;
            case FurnaceRecipeDisplay furnace -> 1;
            case StonecutterRecipeDisplay stonecutter -> 2;
            case SmithingRecipeDisplay smithing -> 3;
            default -> 4;
        };
    }
}
