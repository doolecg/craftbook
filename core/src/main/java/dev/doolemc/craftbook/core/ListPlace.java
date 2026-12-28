package dev.doolemc.craftbook.core;

/**
 * Where the list on the screen stands and how large it is.
 *
 * @param x share of the free space that is left of the list, 0 to 1, so that a list at an edge stays there in any window
 * @param y the same for the space above it
 */
public record ListPlace(double x, double y, int percent) {
    public static final int MIN_PERCENT = 30;
    public static final int MAX_PERCENT = 200;
    public static final ListPlace DEFAULT = new ListPlace(1, 0.4, 100);

    /** In GUI pixels. The list is drawn at its own size times the scale. */
    public record Box(int left, int top, int width, int height, float scale) {
    }

    public ListPlace {
        x = Double.isNaN(x) ? DEFAULT.x : Math.clamp(x, 0.0, 1.0);
        y = Double.isNaN(y) ? DEFAULT.y : Math.clamp(y, 0.0, 1.0);
        percent = Math.clamp(percent, MIN_PERCENT, MAX_PERCENT);
    }

    public Box box(int screenW, int screenH, int listW, int listH, int guiScale) {
        long fits = Math.min((long) screenW * guiScale / Math.max(1, listW), (long) screenH * guiScale / Math.max(1, listH));
        int pixels = (int) Math.max(1, Math.min(pixels(guiScale), fits));
        int width = scaled(listW, pixels, guiScale);
        int height = scaled(listH, pixels, guiScale);
        return new Box((int) Math.round(x * Math.max(0, screenW - width)), (int) Math.round(y * Math.max(0, screenH - height)),
                width, height, (float) pixels / guiScale);
    }

    public ListPlace movedTo(double left, double top, int screenW, int screenH, int listW, int listH, int guiScale) {
        Box box = box(screenW, screenH, listW, listH, guiScale);
        return new ListPlace(share(left, screenW - box.width, x), share(top, screenH - box.height, y), percent);
    }

    public ListPlace resized(int steps, int guiScale) {
        long wanted = Math.round(100.0 * ((long) pixels(guiScale) + steps) / guiScale);
        return new ListPlace(x, y, Math.clamp(wanted, MIN_PERCENT, MAX_PERCENT));
    }

    /** Screen pixels for each pixel of the list. Only whole ones keep the text sharp. */
    private int pixels(int guiScale) {
        return (int) Math.max(1, Math.round(percent * guiScale / 100.0));
    }

    private static int scaled(int size, int pixels, int guiScale) {
        return (int) Math.ceil((double) size * pixels / guiScale);
    }

    /** Without free space there is nowhere to move, so the old share is kept for a larger window. */
    private static double share(double position, int free, double old) {
        return free <= 0 ? old : position / free;
    }
}
