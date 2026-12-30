package dev.doolemc.craftbook.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ShoppingListTest {
    private static final CraftRecipe PISTON = recipe("piston", 1,
            part("planks", 3), part("cobblestone", 4), part("iron", 1), part("redstone", 1));
    private static final CraftRecipe STICKY_PISTON = recipe("sticky_piston", 1, part("piston", 1), part("slime", 1));
    private static final CraftRecipe STICK = recipe("stick", 4, part("planks", 2));
    private static final CraftRecipe PLANKS = recipe("planks", 4, part("log", 1));

    private static CraftRecipe recipe(String result, int yield, CraftRecipe.Part... parts) {
        return new CraftRecipe(result, yield, List.of(parts));
    }

    private static CraftRecipe.Part part(String item, int count) {
        return new CraftRecipe.Part(Ingredient.of(item), count, false);
    }

    private static Map<String, CraftRecipe> open(CraftRecipe... recipes) {
        Map<String, CraftRecipe> opened = new HashMap<>();
        for (CraftRecipe recipe : recipes) {
            opened.put(Ingredient.of(recipe.result()).id(), recipe);
        }
        return opened;
    }

    private static Line line(ShoppingList.Result result, String... options) {
        Ingredient wanted = Ingredient.of(options);
        List<Line> found = result.lines().stream().filter(line -> line.ingredient().equals(wanted)).toList();
        assertEquals(1, found.size(), "lines for " + wanted + " in " + result.lines());
        return found.getFirst();
    }

    private static boolean has(ShoppingList.Result result, String item) {
        return result.lines().stream().anyMatch(line -> line.ingredient().equals(Ingredient.of(item)));
    }

    @Test
    void sixteenPistons() {
        var result = ShoppingList.of(List.of(new Want("piston", 16, PISTON)), Map.of(), Map.of());
        assertEquals(List.of("planks", "cobblestone", "iron", "redstone"),
                result.lines().stream().map(line -> line.ingredient().options().getFirst()).toList());
        assertEquals(List.of(48L, 64L, 16L, 16L), result.lines().stream().map(Line::need).toList());
        assertTrue(result.lines().stream().allMatch(line -> line.have() == 0 && !line.done() && !line.open() && line.depth() == 0));
    }

    @Test
    void whatIsGatheredIsALineOfItsOwn() {
        var result = ShoppingList.of(List.of(Want.gather("diamond", 5)), Map.of(), Map.of("diamond", 2));
        assertEquals(List.of(new Goal("diamond", 5, 2, false)), result.goals());
        assertEquals(List.of(new Line(Ingredient.of("diamond"), 5, 2, 0, false)), result.lines());
        result = ShoppingList.of(List.of(Want.gather("diamond", 5)), Map.of(), Map.of("diamond", 9));
        assertTrue(result.goals().getFirst().done());
        assertTrue(line(result, "diamond").done());
    }

    @Test
    void whatIsGatheredIsAddedToThePartsThatNeedIt() {
        var wants = List.of(new Want("piston", 16, PISTON), Want.gather("iron", 4));
        var result = ShoppingList.of(wants, Map.of(), Map.of("iron", 10));
        assertEquals(20, line(result, "iron").need());
        assertEquals(10, line(result, "iron").have());
    }

    @Test
    void whatIsGatheredCanBeBrokenDown() {
        var result = ShoppingList.of(List.of(Want.gather("planks", 8)), open(PLANKS), Map.of("planks", 4));
        assertEquals(List.of(new Line(Ingredient.of("planks"), 8, 4, 0, true), new Line(Ingredient.of("log"), 1, 0, 1, false)), result.lines());
    }

    @Test
    void craftsAreWhole() {
        var result = ShoppingList.of(List.of(new Want("stick", 5, STICK)), Map.of(), Map.of());
        assertEquals(4, line(result, "planks").need());
    }

    @Test
    void sharedPartRoundsOnce() {
        var wants = List.of(new Want("a", 1, recipe("a", 1, part("stick", 2))), new Want("b", 1, recipe("b", 1, part("stick", 2))));
        var result = ShoppingList.of(wants, open(STICK), Map.of());
        assertEquals(4, line(result, "stick").need());
        assertEquals(2, line(result, "planks").need());
    }

    @Test
    void carriedPartComesOff() {
        var result = ShoppingList.of(List.of(new Want("piston", 16, PISTON)), open(PLANKS), Map.of("planks", 8, "log", 6));
        Line planks = line(result, "planks");
        assertTrue(planks.open());
        assertEquals(48, planks.need());
        assertEquals(8, planks.have());
        Line log = line(result, "log");
        assertEquals(10, log.need());
        assertEquals(6, log.have());
        assertEquals(1, log.depth());
        assertEquals(1, result.lines().indexOf(log), "the part stands right under its heading");
    }

    @Test
    void nothingToGatherForAPartYouHave() {
        var result = ShoppingList.of(List.of(new Want("piston", 16, PISTON)), open(PLANKS), Map.of("planks", 48));
        assertTrue(line(result, "planks").done());
        assertFalse(has(result, "log"));
    }

    @Test
    void finishedItemsCount() {
        var result = ShoppingList.of(List.of(new Want("piston", 16, PISTON)), Map.of(), Map.of("piston", 5));
        assertEquals(44, line(result, "cobblestone").need());
        assertEquals(new Goal("piston", 16, 5, false), result.goals().getFirst());
    }

    @Test
    void wantIsAlsoAPart() {
        for (var wants : List.of(
                List.of(new Want("piston", 16, PISTON), new Want("sticky_piston", 4, STICKY_PISTON)),
                List.of(new Want("sticky_piston", 4, STICKY_PISTON), new Want("piston", 16, PISTON)))) {
            var result = ShoppingList.of(wants, Map.of(), Map.of());
            assertEquals(80, line(result, "cobblestone").need());
            assertEquals(4, line(result, "slime").need());
            assertFalse(has(result, "piston"));
            assertTrue(result.lines().stream().allMatch(line -> line.depth() == 0));
        }
    }

    @Test
    void returnedOnce() {
        var hammer = new CraftRecipe.Part(Ingredient.of("hammer"), 1, true);
        var plate = recipe("plate", 1, part("iron", 1), hammer);
        var gear = recipe("gear", 1, part("gold", 1), hammer);
        var result = ShoppingList.of(List.of(new Want("plate", 3, plate), new Want("gear", 2, gear)), Map.of(), Map.of());
        assertEquals(1, line(result, "hammer").need());
        assertEquals(3, line(result, "iron").need());
    }

    @Test
    void exactBeforeGroup() {
        var anyPlanks = new CraftRecipe.Part(Ingredient.of("spruce", "oak"), 4, false);
        var wants = List.of(new Want("a", 1, recipe("a", 1, anyPlanks)), new Want("b", 1, recipe("b", 1, part("oak", 4))));
        var result = ShoppingList.of(wants, Map.of(), Map.of("oak", 6));
        assertEquals(4, line(result, "oak").have());
        assertEquals(2, line(result, "oak", "spruce").have());
    }

    @Test
    void loopEnds() {
        var ingot = recipe("ingot", 9, part("block", 1));
        var block = recipe("block", 1, part("ingot", 9));
        var tool = recipe("tool", 1, part("ingot", 3));
        assertTimeoutPreemptively(Duration.ofSeconds(1), () -> {
            var result = ShoppingList.of(List.of(new Want("tool", 1, tool)), open(ingot, block), Map.of());
            var ingots = result.lines().stream().filter(line -> line.ingredient().equals(Ingredient.of("ingot"))).toList();
            assertEquals(2, ingots.size());
            assertTrue(ingots.get(0).open());
            assertEquals(3, ingots.get(0).need());
            assertFalse(ingots.get(1).open());
            assertEquals(9, ingots.get(1).need());
            assertEquals(1, line(result, "block").need());
        });
    }

    @Test
    void missingRecipe() {
        var result = ShoppingList.of(List.of(new Want("gone", 3, null), new Want("piston", 16, PISTON)), Map.of(), Map.of());
        assertTrue(result.goals().getFirst().missing());
        assertFalse(result.goals().getLast().missing());
        assertEquals(4, result.lines().size());
        assertEquals(64, line(result, "cobblestone").need());
    }

    @Test
    void hugeAmounts() {
        CraftRecipe[] chain = new CraftRecipe[6];
        for (int i = 0; i < 6; i++) {
            chain[i] = recipe("level" + i, 1, part("level" + (i + 1), 9));
        }
        var result = ShoppingList.of(List.of(new Want("level0", 99999, chain[0])), open(chain), Map.of());
        assertEquals(Integer.MAX_VALUE, line(result, "level6").need());
        assertTrue(result.lines().stream().allMatch(line -> line.need() > 0));
    }

    @Test
    void stacks() {
        assertEquals(new StackCount(3, 15, 207), StackCount.of(207, 64));
        assertEquals(new StackCount(1, 0, 64), StackCount.of(64, 64));
        assertEquals(new StackCount(0, 15, 15), StackCount.of(15, 64));
        assertEquals(new StackCount(1, 4, 20), StackCount.of(20, 16));
        assertEquals(new StackCount(0, 5, 5), StackCount.of(5, 1));
    }

    @Test
    void idIsStable() {
        assertEquals(Ingredient.of("a", "b").id(), Ingredient.of("b", "a", "b").id());
        assertEquals(16, Ingredient.of("a").id().length());
        assertFalse(Ingredient.of("a").id().equals(Ingredient.of("b").id()));
    }
}
