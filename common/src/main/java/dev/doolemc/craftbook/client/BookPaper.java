package dev.doolemc.craftbook.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;

/**
 * An open book with two pages, put together from the game's own book, so it follows resource packs. The cover and the
 * paper are lengthened by repeating a piece of them.
 */
final class BookPaper {
    static final int WIDTH = 432;
    static final int HEIGHT = 288;
    private static final int PAGE = WIDTH / 2;
    private static final int TEXTURE = 256;
    /** Where the book starts in the texture. */
    private static final int U = 20;
    private static final int V = 1;

    /** A strip of the page: where it goes, where it comes from, how long it is. */
    private record Strip(int to, int from, int size) {
    }

    private static final Strip[] COLUMNS = {
            new Strip(0, 46, 22), new Strip(22, 22, 66), new Strip(88, 46, 42), new Strip(130, 46, 28), new Strip(158, 88, 58)};
    private static final Strip[] ROWS = {
            new Strip(0, 0, 99), new Strip(99, 51, 48), new Strip(147, 51, 48), new Strip(195, 51, 12), new Strip(207, 99, 81)};

    private static final int PAPER_TOP = 7;
    private static final int PAPER_BOTTOM = HEIGHT - 10;
    /** The shadow in the fold, from left to right. */
    private static final int[] FOLD = {
            0xFFF4ECD9, 0xFFEEE4CE, 0xFFE6D9BF, 0xFFDACAAD, 0xFFC4B293, 0xFF988266,
            0xFF846E54, 0xFFBAA788, 0xFFD6C6A9, 0xFFE4D7BD, 0xFFEEE4CE, 0xFFF4ECD9};
    private static final int COVER_EDGE = 0xFF34140A;
    private static final int COVER_DEEP = 0xFF4A1D0F;
    private static final int COVER = 0xFF602815;
    private static final int THREAD = 0xFF9A2F21;
    private static final int THREAD_SHADOW = 0xFF7A231A;

    private BookPaper() {
    }

    static void draw(GuiGraphicsExtractor graphics, int left, int top) {
        int fold = left + PAGE;
        for (Strip row : ROWS) {
            for (Strip column : COLUMNS) {
                piece(graphics, fold + column.to, top + row.to, column.from, row.from, column.size, row.size, false);
                piece(graphics, fold - column.to - column.size, top + row.to, column.from, row.from, column.size, row.size, true);
            }
        }
        // Only the right page has a turned corner. The left one gets plain paper from higher up.
        piece(graphics, left, top + HEIGHT - 28, 112, 124, 34, 19, true);
        piece(graphics, left + 12, top + HEIGHT - 11, 88, 169, 22, 3, true);
        fold(graphics, fold, top);
    }

    private static void fold(GuiGraphicsExtractor graphics, int fold, int top) {
        for (int i = 0; i < FOLD.length; i++) {
            int x = fold - FOLD.length / 2 + i;
            graphics.fill(x, top + PAPER_TOP, x + 1, top + PAPER_BOTTOM, FOLD[i]);
        }
        graphics.fill(fold - 2, top + 1, fold + 2, top + PAPER_TOP, COVER);
        graphics.fill(fold - 1, top + 1, fold + 1, top + PAPER_TOP, COVER_DEEP);
        graphics.fill(fold - 2, top + 1, fold + 2, top + 2, COVER_EDGE);
        graphics.fill(fold - 2, top + PAPER_BOTTOM, fold + 2, top + HEIGHT - 1, COVER);
        graphics.fill(fold - 1, top + PAPER_BOTTOM, fold + 1, top + HEIGHT - 1, COVER_DEEP);
        graphics.fill(fold - 2, top + HEIGHT - 2, fold + 2, top + HEIGHT - 1, COVER_EDGE);
        for (int y = 26; y < HEIGHT - 24; y += 24) {
            graphics.fill(fold - 1, top + y, fold + 1, top + y + 1, THREAD);
            graphics.fill(fold - 1, top + y + 1, fold + 1, top + y + 2, THREAD_SHADOW);
        }
    }

    private static void piece(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height, boolean mirrored) {
        float u0 = (float) (U + u) / TEXTURE;
        float u1 = (float) (U + u + width) / TEXTURE;
        graphics.blit(BookViewScreen.BOOK_LOCATION, x, y, x + width, y + height, mirrored ? u1 : u0, mirrored ? u0 : u1,
                (float) (V + v) / TEXTURE, (float) (V + v + height) / TEXTURE);
    }
}
