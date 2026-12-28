package dev.doolemc.craftbook.client;

import java.util.function.Consumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Selects its text when it is clicked, so that what is typed next replaces it. */
class SelectingField extends EditBox {
    /** What the responder was told last. The game also calls it when only the cursor moves. */
    private String told = "";

    SelectingField(Font font, int x, int y, int width, int height, Component narration) {
        super(font, x, y, width, height, narration);
    }

    @Override
    public void setResponder(Consumer<String> responder) {
        told = getValue();
        super.setResponder(text -> {
            if (!text.equals(told)) {
                told = text;
                responder.accept(text);
            }
        });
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
