package dev.doolemc.craftbook.client;

import dev.doolemc.craftbook.book.BookContents;
import dev.doolemc.craftbook.book.ItemList;
import dev.doolemc.craftbook.book.RecipeRef;
import dev.doolemc.craftbook.core.CraftRecipe;
import dev.doolemc.craftbook.core.Gathering;
import dev.doolemc.craftbook.core.Goal;
import dev.doolemc.craftbook.core.Ingredient;
import dev.doolemc.craftbook.core.Line;
import dev.doolemc.craftbook.core.ShoppingList;
import dev.doolemc.craftbook.core.Want;
import dev.doolemc.craftbook.recipe.BookList;
import dev.doolemc.craftbook.recipe.ItemKeys;
import dev.doolemc.craftbook.recipe.RecipeEntry;
import dev.doolemc.craftbook.recipe.RecipeIndex;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The list of a book, worked out for what the player carries. */
record BookView(String name, List<SavedRow> saved, List<TotalRow> totals) {
    static final BookView EMPTY = new BookView("", List.of(), List.of());

    /**
     * @param stack empty when the item is not in this game
     * @param done all of it is there or was ticked off before
     */
    record SavedRow(BookContents.Saved saved, ItemStack stack, Goal goal, boolean done) {
        /** Without a recipe it is also a line of the totals, which says the same. */
        boolean gather() {
            return saved.recipe().equals(RecipeRef.NONE);
        }
    }

    /**
     * @param made what the recipe of a broken down line makes, or null while any of them will do
     * @param have for a finished line everything that is carried, which can be more than it needs
     * @param done all of it is there or was ticked off before
     */
    record TotalRow(Line line, Shown shown, @Nullable ItemStack made, long have, boolean done) {
        ItemStack icon() {
            return made != null ? made : shown.now();
        }

        long missing() {
            return line.need() - line.have();
        }

        int stackSize() {
            return shown.stacks().getFirst().getMaxStackSize();
        }
    }

    static BookView of(ItemList contents, RecipeIndex index, Map<String, Integer> carried, Map<String, Long> ticks,
            HolderLookup.Provider registries, ContextMap context) {
        Map<Ingredient, Shown> shown = new HashMap<>();
        List<Want> wants = new ArrayList<>();
        List<ItemStack> stacks = new ArrayList<>();
        for (BookContents.Saved saved : contents.saved()) {
            ItemStack stack = saved.stack(registries);
            stacks.add(stack);
            String key = key(saved, stack);
            if (!stack.isEmpty() && saved.recipe().equals(RecipeRef.NONE)) {
                shown.putIfAbsent(Ingredient.of(key), new Shown(List.of(stack), null));
                wants.add(Want.gather(key, saved.amount()));
                continue;
            }
            wants.add(new Want(key, saved.amount(), stack.isEmpty() ? null : recipe(saved.recipe(), index, context, shown)));
        }
        Map<String, CraftRecipe> opened = new HashMap<>();
        for (BookContents.Opened part : contents.opened()) {
            CraftRecipe recipe = recipe(part.recipe(), index, context, shown);
            if (recipe != null) {
                opened.put(part.ingredient(), recipe);
            }
        }
        ShoppingList.Result result = ShoppingList.of(wants, opened, carried);
        List<SavedRow> rows = new ArrayList<>();
        for (int i = 0; i < stacks.size(); i++) {
            Goal goal = result.goals().get(i);
            BookContents.Saved saved = contents.saved().get(i);
            // One that is gathered has the tick of its line, which the player can take away.
            String tick = saved.recipe().equals(RecipeRef.NONE) ? Ingredient.of(goal.item()).id() : Gathering.key(goal);
            rows.add(new SavedRow(saved, stacks.get(i), goal, goal.done() || !goal.missing() && Gathering.ticked(ticks, tick, goal.amount())));
        }
        List<TotalRow> totals = result.lines().stream().map(line -> {
            long all = line.ingredient().options().stream().mapToLong(item -> carried.getOrDefault(item, 0)).sum();
            Shown any = shown.get(line.ingredient());
            return new TotalRow(line, any, line.open() ? made(any, line.ingredient().id(), contents, index) : null, line.done() ? Math.max(all, line.have()) : line.have(),
                    line.done() || Gathering.ticked(ticks, Gathering.key(line), line.need()));
        }).toList();
        return new BookView(contents.name(), List.copyOf(rows), totals);
    }

    private static @Nullable CraftRecipe recipe(RecipeRef ref, RecipeIndex index, ContextMap context, Map<Ingredient, Shown> shown) {
        RecipeEntry entry = index.find(ref);
        CraftRecipe recipe = entry == null ? null : index.core(entry);
        if (recipe != null) {
            BookList.slots(entry.display()).forEach(slot -> {
                List<ItemStack> stacks = BookList.options(slot, context);
                if (!stacks.isEmpty()) {
                    shown.putIfAbsent(BookList.ingredient(stacks), Shown.of(slot, stacks));
                }
            });
        }
        return recipe;
    }

    private static @Nullable ItemStack made(Shown shown, String part, ItemList contents, RecipeIndex index) {
        List<RecipeRef> recipe = contents.opened().stream().filter(open -> open.ingredient().equals(part)).map(BookContents.Opened::recipe).toList();
        return shown.stacks().stream().filter(stack -> index.makes(stack).stream().anyMatch(entry -> recipe.contains(entry.ref())))
                .findFirst().orElse(null);
    }

    private static String key(BookContents.Saved saved, ItemStack stack) {
        return stack.isEmpty() ? saved.id().toString() : ItemKeys.of(stack);
    }

    /** Every way to make one of these, always in the same order. */
    static List<RecipeRef> ways(Shown shown, RecipeIndex index) {
        return shown.stacks().stream().flatMap(stack -> index.makes(stack).stream())
                .filter(entry -> index.core(entry) != null).map(RecipeEntry::ref).distinct().toList();
    }

    /** Forgets parts that are broken down but no longer belong to any saved item. */
    static ItemList withoutUnused(ItemList contents, RecipeIndex index, HolderLookup.Provider registries) {
        Map<String, RecipeRef> opened = new HashMap<>();
        contents.opened().forEach(part -> opened.put(part.ingredient(), part.recipe()));
        Deque<RecipeRef> open = new ArrayDeque<>();
        Set<String> used = new HashSet<>();
        for (BookContents.Saved saved : contents.saved()) {
            if (!saved.recipe().equals(RecipeRef.NONE)) {
                open.add(saved.recipe());
                continue;
            }
            String part = Ingredient.of(key(saved, saved.stack(registries))).id();
            if (opened.containsKey(part) && used.add(part)) {
                open.add(opened.get(part));
            }
        }
        while (!open.isEmpty()) {
            RecipeEntry entry = index.find(open.poll());
            CraftRecipe recipe = entry == null ? null : index.core(entry);
            if (entry == null) {
                // Its recipe may come back with the mod, so nothing can be called unused.
                return contents;
            }
            if (recipe != null) {
                recipe.parts().stream().map(part -> part.ingredient().id())
                        .filter(id -> opened.containsKey(id) && used.add(id)).forEach(id -> open.add(opened.get(id)));
            }
        }
        ItemList result = contents;
        for (String part : opened.keySet()) {
            result = used.contains(part) ? result : result.close(part);
        }
        return result;
    }
}
