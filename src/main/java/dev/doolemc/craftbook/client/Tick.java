package dev.doolemc.craftbook.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/** The game's own green tick, for what is there. */
final class Tick {
    static final int WIDTH = 9;
    private static final int HEIGHT = 8;
    private static final Identifier SPRITE = Identifier.withDefaultNamespace("icon/checkmark");

    private Tick() {
    }

    static void draw(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.blitSprite(GuiPipeline.TEXTURED, SPRITE, x, y, WIDTH, HEIGHT);
    }
}
