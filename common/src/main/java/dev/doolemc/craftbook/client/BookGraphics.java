package dev.doolemc.craftbook.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Draws smaller than the rest of the interface. The open book is larger than the window at a large GUI scale, and at
 * whole screen pixels it stays sharp. Everything drawn here, tooltips too, uses the coordinates of the book.
 */
final class BookGraphics extends GuiGraphics {
    private final GuiGraphics outer;
    private final Font font = Minecraft.getInstance().font;
    private final float scale;
    private final int mouseX;
    private final int mouseY;
    private boolean shadows = true;
    /** Waits until everything else is drawn, to be on top of it. */
    private @Nullable Runnable tooltip;

    BookGraphics(GuiGraphics outer, float scale, int mouseX, int mouseY) {
        super(Minecraft.getInstance(), outer.bufferSource());
        this.outer = outer;
        this.scale = scale;
        this.mouseX = (int) Math.floor(mouseX / scale);
        this.mouseY = (int) Math.floor(mouseY / scale);
        pose().mulPose(outer.pose().last().pose());
        pose().scale(scale, scale, 1);
    }

    /** The largest share of the normal size, in whole screen pixels, at which something fits the window. */
    static float fit(int width, int height) {
        var window = Minecraft.getInstance().getWindow();
        int guiScale = (int) window.getGuiScale();
        int pixels = Math.min(window.getWidth() / width, window.getHeight() / height);
        return (float) Math.clamp(pixels, 1, guiScale) / guiScale;
    }

    /** What the book lies on. */
    GuiGraphics outer() {
        return outer;
    }

    int mouseX() {
        return mouseX;
    }

    int mouseY() {
        return mouseY;
    }

    void tooltip(ItemStack stack) {
        tooltip = () -> renderTooltip(font, stack, mouseX, mouseY);
    }

    void tooltip(List<Component> lines) {
        tooltip = () -> renderComponentTooltip(font, lines, mouseX, mouseY);
    }

    void drawTooltip() {
        if (tooltip != null) {
            tooltip.run();
        }
    }

    /** For the text fields of the game, which always draw one. It is hard to read on paper. */
    void withoutShadow(Runnable text) {
        shadows = false;
        text.run();
        shadows = true;
    }

    @Override
    public int drawString(Font font, @Nullable String text, int x, int y, int color, boolean shadow) {
        return super.drawString(font, text, x, y, color, shadow && shadows);
    }

    @Override
    public int drawString(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        return super.drawString(font, text, x, y, color, shadow && shadows);
    }

    @Override
    public int guiWidth() {
        return (int) (super.guiWidth() / scale);
    }

    @Override
    public int guiHeight() {
        return (int) (super.guiHeight() / scale);
    }

    /** The game cuts off at places in the window, whatever the size things are drawn at. */
    @Override
    public void enableScissor(int left, int top, int right, int bottom) {
        super.enableScissor((int) Math.floor(left * scale), (int) Math.floor(top * scale),
                (int) Math.ceil(right * scale), (int) Math.ceil(bottom * scale));
    }

    @Override
    public boolean containsPointInScissor(int x, int y) {
        return super.containsPointInScissor((int) (x * scale), (int) (y * scale));
    }
}
