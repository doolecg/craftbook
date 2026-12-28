package dev.doolemc.craftbook.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Selects its text when it is clicked, so that what is typed next replaces it. */
class SelectingField extends EditBox {
    /** How far a hand may slip while it clicks. */
    private static final double SLIP = 4;
    /** The click that selected everything, until the mouse is dragged on purpose. */
    private @Nullable MouseButtonEvent press;
    private boolean selected;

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
            selected = true;
        }
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        super.onClick(event, doubleClick);
        press = event;
        selected = false;
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        if (selected && press != null) {
            if (Math.abs(event.x() - press.x()) < SLIP) {
                return;
            }
            // From where the button went down, as in any other field.
            super.onClick(press, false);
            selected = false;
        }
        super.onDrag(event, dx, dy);
    }
}
