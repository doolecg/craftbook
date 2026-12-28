package dev.doolemc.craftbook.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Cases where saved items, groups and broken down parts meet. */
class ShoppingListEdgesTest {
    private static final Ingredient ANY_PLANKS = Ingredient.of("oak", "spruce");
    private static final CraftRecipe OAK = recipe("oak", 4, part("log", 1));
    private static final CraftRecipe STICK = recipe("stick", 4, part("planks", 2));

    private static CraftRecipe recipe(String result, int yield, CraftRecipe.Part... parts) {
        return new CraftRecipe(result, yield, List.of(parts));
    }

    private static CraftRecipe.Part part(String item, int count) {
        return new CraftRecipe.Part(Ingredient.of(item), count, false);
    }

    private static Line line(String item, long need, long have, int depth, boolean open) {
        return new Line(Ingredient.of(item), need, have, depth, open);
    }

    @Test
    void savedItemInsideABrokenDownPart() {
        var handle = recipe("handle", 1, part("stick", 2), part("glue", 1));
        var wants = List.of(new Want("tool", 1, recipe("tool", 1, part("handle", 1), part("iron", 1))), new Want("stick", 3, STICK));
        var result = ShoppingList.of(wants, Map.of(Ingredient.of("handle").id(), handle), Map.of());
        assertEquals(List.of(line("handle", 1, 0, 0, true), line("glue", 1, 0, 1, false), line("iron", 1, 0, 0, false),
                line("planks", 4, 0, 0, false)), result.lines());
    }

    @Test
    void savedItemLeadsBackToItself() {
        var ingot = recipe("ingot", 9, part("block", 1));
        var block = recipe("block", 1, part("ingot", 9));
        var result = ShoppingList.of(List.of(new Want("ingot", 9, ingot)), Map.of(Ingredient.of("block").id(), block), Map.of());
        assertEquals(List.of(line("block", 1, 0, 0, true), line("ingot", 9, 0, 1, false)), result.lines());
    }

    @Test
    void savedItemTwice() {
        var result = ShoppingList.of(List.of(new Want("stick", 3, STICK), new Want("stick", 4, STICK)), Map.of(), Map.of("stick", 5));
        assertEquals(List.of(new Goal("stick", 3, 3, false), new Goal("stick", 4, 2, false)), result.goals());
        assertEquals(List.of(line("planks", 2, 0, 0, false)), result.lines());
    }

    @Test
    void savedItemBeforeAnOpenGroup() {
        var chest = recipe("chest", 1, new CraftRecipe.Part(ANY_PLANKS, 8, false));
        var result = ShoppingList.of(List.of(new Want("oak", 8, OAK), new Want("chest", 1, chest)),
                Map.of(ANY_PLANKS.id(), OAK), Map.of("oak", 8));
        assertEquals(8, result.goals().getFirst().have());
        assertEquals(List.of(new Line(ANY_PLANKS, 8, 0, 0, true), line("log", 2, 0, 1, false)), result.lines());
    }

    @Test
    void partOfAFinishedItemDoesNotHideTheHeading() {
        var plate = recipe("plate", 1, part("iron", 1));
        var wants = List.of(new Want("a", 1, recipe("a", 1, part("plate", 1))), new Want("b", 1, recipe("b", 1, part("iron", 5))));
        var result = ShoppingList.of(wants, Map.of(Ingredient.of("plate").id(), plate), Map.of("a", 1));
        assertEquals(List.of(line("iron", 5, 0, 0, false)), result.lines());
    }

    @Test
    void returnedInTwoSlots() {
        var mould = new CraftRecipe.Part(Ingredient.of("mould"), 1, true);
        var wants = List.of(new Want("a", 5, recipe("a", 1, mould, mould)), new Want("b", 5, recipe("b", 1, mould, part("mould", 1))));
        assertEquals(List.of(line("mould", 7, 0, 0, false)), ShoppingList.of(wants, Map.of(), Map.of()).lines());
    }

    @Test
    void missingItemIsStillNeededElsewhere() {
        var wants = List.of(new Want("gone", 3, null), new Want("a", 2, recipe("a", 1, part("gone", 1))));
        var result = ShoppingList.of(wants, Map.of(), Map.of("gone", 4));
        assertEquals(new Goal("gone", 3, 3, true), result.goals().getFirst());
        assertEquals(List.of(line("gone", 2, 1, 0, false)), result.lines());
    }

    @Test
    void badYield() {
        var result = ShoppingList.of(List.of(new Want("a", 3, recipe("a", 0, part("iron", 1)))), Map.of(), Map.of());
        assertEquals(List.of(line("iron", 3, 0, 0, false)), result.lines());
    }
}
