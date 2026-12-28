package dev.doolemc.craftbook.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** The game's own green tick, for what is there. */
final class Tick {
    static final int WIDTH = 9;
    private static final int HEIGHT = 8;
    private static final ResourceLocation SPRITE = ResourceLocation.withDefaultNamespace("icon/checkmark");

    private Tick() {
    }

    static void draw(GuiGraphics graphics, int x, int y) {
        graphics.blitSprite(SPRITE, x, y, WIDTH, HEIGHT);
    }
}
