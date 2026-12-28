package dev.doolemc.craftbook.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ListPlaceTest {
    private static final int[][] SCREENS = {{320, 240}, {640, 360}};
    private static final int LIST_W = 120;
    private static final int LIST_H = 90;

    private static void assertOnScreen(ListPlace.Box box, int screenW, int screenH) {
        assertTrue(box.left() >= 0 && box.top() >= 0
                && box.left() + box.width() <= screenW && box.top() + box.height() <= screenH, box.toString());
    }

    @Test
    void stays_on_screen() {
        for (int[] screen : SCREENS) {
            for (int percent : new int[] {30, 200}) {
                for (double x = 0; x <= 1; x++) {
                    for (double y = 0; y <= 1; y++) {
                        var place = new ListPlace(x, y, percent);
                        for (int guiScale = 1; guiScale <= 6; guiScale++) {
                            var box = place.box(screen[0], screen[1], LIST_W, LIST_H, guiScale);
                            assertOnScreen(box, screen[0], screen[1]);
                            assertEquals(x == 0 ? 0 : screen[0] - box.width(), box.left());
                            assertEquals(y == 0 ? 0 : screen[1] - box.height(), box.top());
                        }
                    }
                }
            }
        }
    }

    @Test
    void shrinks_in_steps_to_fit() {
        var place = new ListPlace(1, 1, 200);
        var box = place.box(320, 240, 200, 150, 3);
        assertEquals(4 / 3f, box.scale());
        assertOnScreen(box, 320, 240);
        // At 1/3 this is still wider than the screen: it stays at the left edge and gets no smaller.
        var huge = place.box(320, 240, 3000, 150, 3);
        assertEquals(1 / 3f, huge.scale());
        assertEquals(0, huge.left());
    }

    @Test
    void keeps_place_when_resized() {
        for (int percent : new int[] {33, 100, 167}) {
            for (int[] screen : SCREENS) {
                var box = new ListPlace(1, 0.4, percent).box(screen[0], screen[1], LIST_W, LIST_H, 3);
                assertEquals(screen[0], box.left() + box.width());
            }
        }
        var smaller = ListPlace.DEFAULT.resized(-2, 3);
        assertEquals(1, smaller.x());
        assertEquals(0.4, smaller.y());
        var box = smaller.box(640, 360, LIST_W, LIST_H, 3);
        assertEquals(40, box.width());
        assertEquals(640, box.left() + box.width());
    }

    @Test
    void whole_pixels() {
        for (int guiScale = 1; guiScale <= 6; guiScale++) {
            for (int percent = 30; percent <= 200; percent++) {
                float pixels = new ListPlace(0, 0, percent).box(640, 360, 10, 10, guiScale).scale() * guiScale;
                assertEquals(Math.round(pixels), pixels, 1e-4);
                assertTrue(pixels > 0.5);
            }
        }
    }

    @Test
    void every_step_changes_the_size() {
        var place = new ListPlace(0, 0, 30);
        for (int pixels = 1; pixels <= 6; pixels++) {
            assertEquals(pixels / 3f, place.box(640, 360, 10, 10, 3).scale());
            place = place.resized(1, 3);
        }
        assertEquals(2, place.box(640, 360, 10, 10, 3).scale(), "the limit");

        for (int guiScale = 1; guiScale <= 6; guiScale++) {
            for (int percent = 30; percent <= 200; percent++) {
                var start = new ListPlace(0, 0, percent);
                for (int step : new int[] {-1, 1}) {
                    var next = start.resized(step, guiScale);
                    float change = next.box(640, 360, 10, 10, guiScale).scale() - start.box(640, 360, 10, 10, guiScale).scale();
                    boolean limit = next.percent() == (step < 0 ? 30 : 200);
                    assertTrue(limit || Math.abs(change - (float) step / guiScale) < 1e-4,
                            percent + "% at GUI scale " + guiScale + " changed by " + change);
                }
            }
        }
    }

    @Test
    void moved_round_trip() {
        for (int[] screen : SCREENS) {
            for (int guiScale = 1; guiScale <= 6; guiScale++) {
                for (double left = 0; left <= 200; left += 12.5) {
                    double top = left / 2;
                    var box = ListPlace.DEFAULT.movedTo(left, top, screen[0], screen[1], LIST_W, LIST_H, guiScale)
                            .box(screen[0], screen[1], LIST_W, LIST_H, guiScale);
                    assertEquals(left, box.left(), 1);
                    assertEquals(top, box.top(), 1);
                }
            }
        }
        var outside = ListPlace.DEFAULT.movedTo(-50, 9999, 320, 240, LIST_W, LIST_H, 3);
        assertEquals(new ListPlace(0, 1, 100), outside);
        // Nowhere to go sideways, so the old place is kept for a bigger window.
        assertEquals(1, ListPlace.DEFAULT.movedTo(0, 0, 120, 240, LIST_W, LIST_H, 3).x());
    }

    @Test
    void bad_values() {
        assertEquals(ListPlace.DEFAULT, new ListPlace(Double.NaN, Double.NaN, 100));
        assertEquals(new ListPlace(0, 1, 30), new ListPlace(-3, 7, -5));
        assertEquals(new ListPlace(1, 0, 200), new ListPlace(Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 5000));
        assertEquals(200, ListPlace.DEFAULT.resized(Integer.MAX_VALUE, 1).percent());
        assertEquals(30, ListPlace.DEFAULT.resized(Integer.MIN_VALUE, 1).percent());
        assertEquals(new ListPlace.Box(0, 0, 40, 30, 1 / 3f), ListPlace.DEFAULT.box(0, 0, LIST_W, LIST_H, 3));
    }
}
