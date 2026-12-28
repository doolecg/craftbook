package dev.doolemc.craftbook.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** A small paper button with a sign on it, in the colours of the book. */
final class StepButton extends Button {
    enum Sign {
        MINUS("doolemc_craftbook.less"), PLUS("doolemc_craftbook.more"), BACK("doolemc_craftbook.previous"), NEXT("doolemc_craftbook.next");

        private final Component name;

        Sign(String key) {
            name = Component.translatable(key);
        }
    }

    private final Sign sign;

    StepButton(int x, int y, int width, int height, Sign sign, OnPress onPress) {
        super(x, y, width, height, sign.name, onPress, DEFAULT_NARRATION);
        this.sign = sign;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int right = x + getWidth();
        int bottom = y + getHeight();
        boolean usable = isActive();
        int ink = usable ? 0xFF2E1E12 : 0xFFA28E74;
        graphics.fill(x, y, right, bottom, usable ? isHoveredOrFocused() ? 0xFF2E1E12 : 0xFF6E4E32 : 0xFFA89478);
        graphics.fill(x + 1, y + 1, right - 1, bottom - 1, usable ? isHoveredOrFocused() ? 0xFFF8EFE0 : 0xFFE8D7B7 : 0xFFF2E8D4);
        graphics.fill(x + 1, y + 1, right - 2, y + 2, usable ? 0xFFF8EFE0 : 0xFFF9F2E4);
        graphics.fill(x + 1, y + 1, x + 2, bottom - 2, usable ? 0xFFF8EFE0 : 0xFFF9F2E4);
        graphics.fill(x + 2, bottom - 2, right - 1, bottom - 1, usable ? 0xFFC7AE86 : 0xFFE0D2BA);
        graphics.fill(right - 2, y + 2, right - 1, bottom - 1, usable ? 0xFFC7AE86 : 0xFFE0D2BA);
        int middleX = x + getWidth() / 2;
        int middleY = y + getHeight() / 2;
        if (sign == Sign.MINUS || sign == Sign.PLUS) {
            graphics.fill(middleX - 2, middleY, middleX + 3, middleY + 1, ink);
            if (sign == Sign.PLUS) {
                graphics.fill(middleX, middleY - 2, middleX + 1, middleY + 3, ink);
            }
            return;
        }
        int tip = sign == Sign.BACK ? -1 : 1;
        graphics.fill(middleX + tip, middleY, middleX + tip + 1, middleY + 1, ink);
        graphics.fill(middleX, middleY - 1, middleX + 1, middleY + 2, ink);
        graphics.fill(middleX - tip, middleY - 2, middleX - tip + 1, middleY - 1, ink);
        graphics.fill(middleX - tip, middleY + 2, middleX - tip + 1, middleY + 3, ink);
    }

    @Override
    public boolean shouldTakeFocusAfterInteraction() {
        return false;
    }
}
