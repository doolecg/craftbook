package dev.doolemc.craftbook.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A tab on top of the book, of the same leather as its cover. */
final class TabButton extends Button {
    static final int WIDTH = 26;
    static final int HEIGHT = 25;
    /** A tab that is not open sits this much lower. */
    private static final int LOWER = 3;
    // The colours of the cover in the game's own picture of a book, from its edge inwards.
    private static final int EDGE = 0xFF1C0F00;
    private static final int RIM = 0xFF4C1A0B;
    private static final int LEATHER = 0xFF823D28;
    private static final int LIGHT = 0xFF9A4E37;
    private static final int SHADE = 0xFF6D2D1A;
    private static final int CLOSED_LEATHER = 0xFF652816;
    private static final int CLOSED_LIGHT = 0xFF75321E;
    private static final int CLOSED_SHADE = 0xFF5B2312;
    private static final int GOLD = 0xFFE8B84A;
    private static final int GOLD_SHADE = 0xFFB07F24;

    private ItemStack icon = ItemStack.EMPTY;
    private List<Component> tooltip = List.of();
    private boolean open;
    private boolean marked;

    /** @param bottom the upper edge of the book */
    TabButton(int x, int bottom, OnPress onPress) {
        super(x, bottom - HEIGHT, WIDTH, HEIGHT, Component.empty(), onPress, DEFAULT_NARRATION);
    }

    /**
     * @param icon a plus is drawn when this is empty
     * @param marked gets a golden ribbon
     */
    void show(ItemStack icon, List<Component> tooltip, boolean open, boolean marked) {
        this.icon = icon;
        this.tooltip = tooltip;
        this.open = open;
        this.marked = marked;
        setMessage(tooltip.getFirst());
        visible = true;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int right = x + WIDTH;
        int top = getY() + (open ? 0 : LOWER);
        int bottom = getY() + HEIGHT;
        boolean bright = open || isHoveredOrFocused();
        graphics.fill(x + 1, top, right - 1, bottom, EDGE);
        graphics.fill(x, top + 1, right, bottom, EDGE);
        graphics.fill(x + 1, top + 1, right - 1, bottom, RIM);
        graphics.fill(x + 2, top + 2, right - 2, bottom, bright ? LEATHER : CLOSED_LEATHER);
        graphics.fill(x + 2, top + 2, right - 2, top + 3, bright ? LIGHT : CLOSED_LIGHT);
        graphics.fill(x + 2, top + 2, x + 3, bottom, bright ? LIGHT : CLOSED_LIGHT);
        graphics.fill(right - 3, top + 3, right - 2, bottom, bright ? SHADE : CLOSED_SHADE);
        if (open) {
            // Over the edge of the cover, so that the two are one piece.
            graphics.fill(x + 1, bottom, right - 1, bottom + 2, RIM);
            graphics.fill(x + 2, bottom, right - 2, bottom + 3, LEATHER);
        }
        if (icon.isEmpty()) {
            int middleX = x + WIDTH / 2;
            int middleY = top + 12;
            graphics.fill(middleX - 4, middleY - 1, middleX + 4, middleY + 1, 0xFFF4E3C0);
            graphics.fill(middleX - 1, middleY - 4, middleX + 1, middleY + 4, 0xFFF4E3C0);
        } else {
            graphics.item(icon, x + 5, top + 5);
        }
        if (marked) {
            graphics.fill(right - 8, top - 1, right - 3, top + 7, GOLD_SHADE);
            graphics.fill(right - 8, top - 1, right - 4, top + 6, GOLD);
            graphics.fill(right - 6, top + 6, right - 5, top + 7, bright ? LEATHER : CLOSED_LEATHER);
        }
        if (isHovered()) {
            Font font = Minecraft.getInstance().font;
            graphics.setComponentTooltipForNextFrame(font, tooltip, mouseX, mouseY);
        }
    }

    @Override
    public boolean shouldTakeFocusAfterInteraction() {
        return false;
    }
}
