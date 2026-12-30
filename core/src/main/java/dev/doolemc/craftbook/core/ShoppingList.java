package dev.doolemc.craftbook.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Works out what to gather for the items saved in a book. */
public final class ShoppingList {
    public record Result(List<Goal> goals, List<Line> lines) {
    }

    private final Map<Ingredient, CraftRecipe> wanted = new HashMap<>();
    private final Map<String, CraftRecipe> opened;
    private final Map<String, Integer> pool;
    private final Map<Ingredient, Part> open = new HashMap<>();
    private final Map<Ingredient, Part> closed = new HashMap<>();
    private final List<Part> finished = new ArrayList<>();
    private final List<Part> listed = new ArrayList<>();

    private ShoppingList(Map<String, CraftRecipe> opened, Map<String, Integer> carried) {
        this.opened = opened;
        this.pool = new HashMap<>(carried);
    }

    /** @param opened recipes of the broken down parts, by {@link Ingredient#id()} */
    public static Result of(List<Want> wants, Map<String, CraftRecipe> opened, Map<String, Integer> carried) {
        return new ShoppingList(opened, carried).work(wants);
    }

    private Result work(List<Want> wants) {
        for (Want want : wants) {
            if (want.recipe() != null) {
                wanted.putIfAbsent(Ingredient.of(want.item()), want.recipe());
            }
        }
        List<Goal> goals = new ArrayList<>();
        for (Want want : wants) {
            Ingredient item = Ingredient.of(want.item());
            // Before anything else, or a group such as any planks could use up the finished items.
            long have = take(item, want.amount());
            goals.add(new Goal(want.item(), want.amount(), have, want.missing()));
            if (!want.missing()) {
                Part part = find(item);
                part.used = cap(part.used + want.amount());
                part.have += have;
            }
        }
        // A part finishes after everything it is made of, so backwards all demand on it is known.
        for (Part part : finished.reversed()) {
            craft(part);
        }
        for (Want want : wants) {
            Ingredient item = Ingredient.of(want.item());
            Part part = open.getOrDefault(item, want.gather() ? closed.get(item) : null);
            if (part != null && !part.listed) {
                part.listed = true;
                if (want.gather()) {
                    // It has no recipe to stand for it, so it is a line of its own.
                    listed.add(part);
                }
                list(part, want.gather() ? 1 : 0);
            }
        }
        // The sort is stable: lines with as many options keep the order of the list.
        listed.stream().filter(part -> part.recipe == null)
                .sorted(Comparator.comparingInt(part -> part.ingredient.options().size()))
                .forEach(part -> part.have += take(part.ingredient, part.need() - part.have));
        List<Line> lines = listed.stream()
                .map(part -> new Line(part.ingredient, part.need(), part.have, part.depth, part.recipe != null)).toList();
        return new Result(List.copyOf(goals), lines);
    }

    private Part find(Ingredient ingredient) {
        Part known = open.get(ingredient);
        if (known != null && !known.onPath) {
            return known;
        }
        CraftRecipe recipe = known != null ? null : wanted.getOrDefault(ingredient, opened.get(ingredient.id()));
        if (recipe == null) {
            return closed.computeIfAbsent(ingredient, key -> new Part(key, null));
        }
        Part part = new Part(ingredient, recipe);
        open.put(ingredient, part);
        part.onPath = true;
        for (CraftRecipe.Part needed : recipe.parts()) {
            part.parts.add(find(needed.ingredient()));
        }
        part.onPath = false;
        finished.add(part);
        return part;
    }

    private void craft(Part part) {
        part.have += take(part.ingredient, part.need() - part.have);
        part.crafts = Math.ceilDiv(part.need() - part.have, Math.max(1, part.recipe.yield()));
        if (part.crafts == 0) {
            return;
        }
        Map<Part, Long> returned = new HashMap<>();
        for (int i = 0; i < part.parts.size(); i++) {
            CraftRecipe.Part needed = part.recipe.parts().get(i);
            if (needed.returned()) {
                returned.merge(part.parts.get(i), (long) needed.count(), Long::sum);
            } else {
                Part target = part.parts.get(i);
                target.used = cap(target.used + needed.count() * part.crafts);
            }
        }
        returned.forEach((target, count) -> target.returned = Math.max(target.returned, count));
    }

    /** Parts of something that needs no craft are passed over, or a line could end up below a heading that is left out. */
    private void list(Part parent, int depth) {
        if (parent.crafts == 0) {
            return;
        }
        for (Part part : parent.parts) {
            boolean saved = part.recipe != null && wanted.containsKey(part.ingredient);
            // The parts of a saved item have no depth, so below a heading they would cut it in two. They get their own turn.
            if (part.listed || part.need() == 0 || saved && depth > 0) {
                continue;
            }
            part.listed = true;
            if (!saved) {
                part.depth = depth;
                listed.add(part);
            }
            list(part, saved ? 0 : depth + 1);
        }
    }

    private long take(Ingredient ingredient, long need) {
        long taken = 0;
        for (String item : ingredient.options()) {
            int here = (int) Math.clamp(need - taken, 0L, (long) Math.max(0, pool.getOrDefault(item, 0)));
            if (here > 0) {
                pool.merge(item, -here, Integer::sum);
                taken += here;
            }
        }
        return taken;
    }

    private static long cap(long need) {
        return Math.min(need, Integer.MAX_VALUE);
    }

    private static final class Part {
        final Ingredient ingredient;
        /** Null when closed. */
        final CraftRecipe recipe;
        final List<Part> parts = new ArrayList<>();
        boolean onPath;
        boolean listed;
        int depth;
        long used;
        long returned;
        long have;
        long crafts;

        Part(Ingredient ingredient, CraftRecipe recipe) {
            this.ingredient = ingredient;
            this.recipe = recipe;
        }

        long need() {
            return cap(used + returned);
        }
    }
}
