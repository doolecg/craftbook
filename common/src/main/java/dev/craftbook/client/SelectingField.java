package dev.craftbook.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Selects its text when it is clicked, so that what is typed next replaces it. */
class SelectingField extends EditBox {
    SelectingField(Font font, int x, int y, int width, int height, Component narration) {
        super(font, x, y, width, height, narration);
    }

    @Override
    public void setFocused(boolean focused) {
        boolean before = isFocused();
        super.setFocused(focused);
        if (focused && !before) {
            moveCursorToEnd(false);
            setHighlightPos(0);
        }
    }
}
