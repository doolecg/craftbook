package dev.doolemc.craftbook.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doolemc.craftbook.core.Gathering.News;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class GatheringTest {
    private static final List<Goal> GOALS = List.of(new Goal("piston", 3, 0, false));
    private final Gathering gathering = new Gathering();
    private final Map<String, Long> ticks = new HashMap<>();

    private static Line line(String item, long need, long have) {
        return new Line(Ingredient.of(item), need, have, 0, false);
    }

    private News look(String list, Line... lines) {
        return gathering.look(list, ticks, GOALS, List.of(lines));
    }

    private boolean ticked(String item, long need) {
        return Gathering.ticked(ticks, Gathering.key(line(item, need, 0)), need);
    }

    @Test
    void whatIsThereAtTheStartIsTickedWithoutNews() {
        assertEquals(News.NONE, look("a", line("iron", 5, 5)));
        assertTrue(ticked("iron", 5));
        assertEquals(News.NONE, look("a", line("iron", 5, 5)));
    }

    @Test
    void aTickStaysWhenTheItemsAreGoneAndIsToldOnce() {
        look("a", line("iron", 5, 0), line("gold", 2, 0));
        News news = look("a", line("iron", 5, 5), line("gold", 2, 1));
        assertEquals(List.of(line("iron", 5, 5)), news.gathered());
        assertFalse(news.complete());
        look("a", line("iron", 5, 0), line("gold", 2, 1));
        assertTrue(ticked("iron", 5));
        assertFalse(ticked("gold", 2));
        assertEquals(News.NONE, look("a", line("iron", 5, 5), line("gold", 2, 1)));
    }

    @Test
    void aTickEndsWhenTheListAsksForMore() {
        look("a", line("iron", 5, 5));
        look("b", line("iron", 9, 0));
        assertTrue(ticked("iron", 4));
        assertFalse(ticked("iron", 9));
        assertEquals(List.of(line("iron", 9, 9)), look("b", line("iron", 9, 9)).gathered());
    }

    @Test
    void whatWasPutAwayCountsForTheWholeList() {
        look("a", line("iron", 5, 0), line("gold", 2, 0));
        look("a", line("iron", 5, 5), line("gold", 2, 0));
        News news = look("a", line("iron", 5, 0), line("gold", 2, 2));
        assertTrue(news.complete() && news.gathered().size() == 1);
        look("a", line("iron", 5, 0), line("gold", 2, 0));
        assertEquals(News.NONE, look("a", line("iron", 5, 5), line("gold", 2, 2)));
    }

    @Test
    void theBrokenDownLineNeedNotBeThere() {
        Line planks = new Line(Ingredient.of("planks"), 8, 0, 0, true);
        look("a", planks, line("log", 2, 0));
        assertTrue(look("a", planks, line("log", 2, 2)).complete());
    }

    @Test
    void aMissingItemKeepsTheListOpen() {
        List<Goal> missing = List.of(new Goal("widget", 1, 0, true));
        gathering.look("a", ticks, missing, List.of(line("iron", 5, 0)));
        assertFalse(gathering.look("a", ticks, missing, List.of(line("iron", 5, 5))).complete());
    }

    @Test
    void aSavedItemIsTickedWhenAllOfItIsThere() {
        look("a", line("iron", 5, 5));
        assertEquals(List.of(), gathering.look("a", ticks, List.of(new Goal("piston", 3, 2, false)), List.of(line("iron", 1, 1))).made());
        Goal done = new Goal("piston", 3, 3, false);
        assertEquals(List.of(done), gathering.look("a", ticks, List.of(done), List.of()).made());
        assertEquals(News.NONE, gathering.look("a", ticks, List.of(done), List.of()));
        assertTrue(Gathering.ticked(ticks, Gathering.key(done), 3));
    }

    @Test
    void anEmptyListIsNeverComplete() {
        gathering.look("a", ticks, List.of(), List.of());
        assertEquals(News.NONE, gathering.look("a", ticks, List.of(), List.of()));
    }
}
