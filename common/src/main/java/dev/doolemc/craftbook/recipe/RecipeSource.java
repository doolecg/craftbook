package dev.doolemc.craftbook.recipe;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.book.RecipeRef;
import dev.doolemc.craftbook.mixin.SmithingTransformRecipeAccessor;
import dev.doolemc.craftbook.mixin.SmithingTrimRecipeAccessor;
import dev.doolemc.craftbook.recipe.RecipeShape.Kind;
import dev.doolemc.craftbook.recipe.RecipeShape.Slot;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;

/** Reads the game's recipes. The client knows them all as well, also those of a server. */
public final class RecipeSource {
    /** The name NeoForge gives to the item that stands for a tag with nothing in it. */
    private static final String EMPTY_TAG = "Empty Tag: ";

    private final Map<Set<Item>, List<TagKey<Item>>> groups = groups();
    private final FeatureFlagSet features;
    private final HolderLookup.Provider registries;

    private RecipeSource(FeatureFlagSet features, HolderLookup.Provider registries) {
        this.features = features;
        this.registries = registries;
    }

    public static List<RecipeEntry> read(Collection<RecipeHolder<?>> recipes, FeatureFlagSet features, HolderLookup.Provider registries) {
        RecipeSource source = new RecipeSource(features, registries);
        List<RecipeEntry> entries = new ArrayList<>();
        for (RecipeHolder<?> recipe : recipes) {
            // Special recipes, such as the one for fireworks, have no fixed result or ingredients to show.
            if (recipe.value().isSpecial()) {
                continue;
            }
            try {
                RecipeShape shape = source.shape(recipe.value());
                boolean possible = shape.slots().stream().allMatch(source::isEnabled);
                if (possible && !shape.results().isEmpty()) {
                    entries.add(new RecipeEntry(new RecipeRef(recipe.id(), 0), shape));
                }
            } catch (RuntimeException | LinkageError | StackOverflowError e) {
                CraftBook.LOGGER.warn("Left out recipe {}, it cannot be read: {}", recipe.id(), e.toString());
            }
        }
        return entries;
    }

    private RecipeShape shape(Recipe<?> recipe) {
        ItemStack station = recipe.getToastSymbol();
        List<ItemStack> results = enabled(Stream.of(recipe.getResultItem(registries)));
        return switch (recipe) {
            case ShapedRecipe shaped -> new RecipeShape(Kind.CRAFTING, shaped.getWidth(), slots(shaped.getIngredients()), results, station);
            case CraftingRecipe shapeless -> new RecipeShape(Kind.CRAFTING, 0, slots(shapeless.getIngredients()), results, station);
            case AbstractCookingRecipe cooking -> new RecipeShape(Kind.COOKING, 0, slots(cooking.getIngredients()), results, station);
            case StonecutterRecipe stonecutter -> new RecipeShape(Kind.STONECUTTING, 0, slots(stonecutter.getIngredients()), results, station);
            case SmithingTransformRecipeAccessor smithing -> new RecipeShape(Kind.SMITHING, 0,
                    slots(List.of(smithing.doolemc_craftbook$template(), smithing.doolemc_craftbook$base(), smithing.doolemc_craftbook$addition())), results, station);
            // Its result is one example of a trimmed item, so what is put in says more.
            case SmithingTrimRecipeAccessor trim -> new RecipeShape(Kind.SMITHING, 0,
                    slots(List.of(trim.doolemc_craftbook$template(), trim.doolemc_craftbook$base(), trim.doolemc_craftbook$addition())),
                    enabled(Stream.of(trim.doolemc_craftbook$base().getItems())), station);
            // Of another mod. It says what it makes, but not reliably what goes in and how much of it.
            default -> new RecipeShape(Kind.OTHER, 0, List.of(), results, station);
        };
    }

    private List<Slot> slots(List<Ingredient> ingredients) {
        return ingredients.stream().map(this::slot).toList();
    }

    private Slot slot(Ingredient ingredient) {
        if (ingredient.isEmpty()) {
            return Slot.BLANK;
        }
        List<ItemStack> stacks = Stream.of(ingredient.getItems()).filter(stack -> !stack.isEmpty() && !standsForNothing(stack)).toList();
        boolean plain = stacks.size() > 1 && stacks.stream().allMatch(stack -> stack.getComponentsPatch().isEmpty());
        Set<Item> items = stacks.stream().map(ItemStack::getItem).collect(Collectors.toSet());
        return new Slot(stacks, plain ? groups.getOrDefault(items, List.of()) : List.of(), false);
    }

    private static boolean standsForNothing(ItemStack stack) {
        return stack.is(Items.BARRIER) && stack.has(DataComponents.CUSTOM_NAME)
                && stack.get(DataComponents.CUSTOM_NAME).getString().startsWith(EMPTY_TAG);
    }

    private List<ItemStack> enabled(Stream<ItemStack> stacks) {
        return stacks.filter(stack -> !stack.isEmpty() && stack.isItemEnabled(features)).toList();
    }

    /** Whether something of a switched off experiment is needed. */
    private boolean isEnabled(Slot slot) {
        return slot.stacks().isEmpty() || slot.stacks().stream().anyMatch(stack -> stack.isItemEnabled(features));
    }

    /**
     * The tags by what they hold. A server only sends the items that fit, not the tag they came from, so this is how a
     * group gets its name back. The game's own tags come first.
     */
    private static Map<Set<Item>, List<TagKey<Item>>> groups() {
        Map<Set<Item>, List<TagKey<Item>>> groups = new HashMap<>();
        BuiltInRegistries.ITEM.getTags().filter(tag -> tag.getSecond().size() > 1).forEach(tag -> groups
                .computeIfAbsent(tag.getSecond().stream().map(item -> item.value()).collect(Collectors.toSet()), items -> new ArrayList<>())
                .add(tag.getFirst()));
        Comparator<TagKey<Item>> order = Comparator.<TagKey<Item>, Boolean>comparing(
                tag -> !tag.location().getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE)).thenComparing(TagKey::location);
        groups.values().forEach(tags -> tags.sort(order));
        return groups;
    }
}
