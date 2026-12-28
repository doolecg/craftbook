package dev.doolemc.craftbook.client;

import com.mojang.blaze3d.platform.cursor.CursorType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Draws smaller than the rest of the interface. The open book is larger than the window at a large GUI scale, and at
 * whole screen pixels it stays sharp. Everything drawn here, tooltips too, uses the coordinates of the book.
 */
final class BookGraphics extends GuiGraphicsExtractor {
    private final GuiGraphicsExtractor outer;
    /** Still 0 while the constructor of the game runs, which asks for the size of the window. */
    private final float scale;
    private final int mouseX;
    private final int mouseY;

    BookGraphics(GuiGraphicsExtractor outer, float scale, int mouseX, int mouseY) {
        super(Minecraft.getInstance(), Minecraft.getInstance().gameRenderer.getGameRenderState().guiRenderState,
                (int) Math.floor(mouseX / scale), (int) Math.floor(mouseY / scale));
        this.outer = outer;
        this.scale = scale;
        this.mouseX = (int) Math.floor(mouseX / scale);
        this.mouseY = (int) Math.floor(mouseY / scale);
        pose().scale(scale, scale);
    }

    /** The largest share of the normal size, in whole screen pixels, at which something fits the window. */
    static float fit(int width, int height) {
        var window = Minecraft.getInstance().getWindow();
        int pixels = Math.min(window.getWidth() / width, window.getHeight() / height);
        return (float) Math.clamp(pixels, 1, window.getGuiScale()) / window.getGuiScale();
    }

    int mouseX() {
        return mouseX;
    }

    int mouseY() {
        return mouseY;
    }

    @Override
    public int guiWidth() {
        return scale == 0 ? super.guiWidth() : (int) (super.guiWidth() / scale);
    }

    @Override
    public int guiHeight() {
        return scale == 0 ? super.guiHeight() : (int) (super.guiHeight() / scale);
    }

    @Override
    public boolean containsPointInScissor(int x, int y) {
        return super.containsPointInScissor((int) (x * scale), (int) (y * scale));
    }

    @Override
    public void requestCursor(CursorType cursor) {
        outer.requestCursor(cursor);
    }
}
