package dev.doolemc.craftbook.client;

import dev.doolemc.craftbook.book.BookContents;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Takes a number from 1 to the largest amount a book can hold. */
final class AmountField extends SelectingField {
    private static final int DIGITS = String.valueOf(BookContents.MAX_AMOUNT).length();
    private int amount = 1;
    /** Not while the book itself fills the field in. */
    private boolean typing = true;

    AmountField(Font font, int x, int y, int width, int height, IntConsumer onChange) {
        super(font, x, y, width, height, Component.translatable("doolemc_craftbook.amount"));
        setMaxLength(DIGITS);
        // The box is drawn below. The game would put the text at its left edge.
        setBordered(false);
        setResponder(text -> {
            int typed = text.isEmpty() ? 0 : Integer.parseInt(text);
            if (typing && typed > 0 && typed != amount) {
                amount = typed;
                onChange.accept(typed);
            }
        });
        show(1);
    }

    int amount() {
        return amount;
    }

    /** Leaves the text alone when it already says so, because the cursor would jump, and while a new number is being typed. */
    void show(int newAmount) {
        boolean same = getValue().isEmpty() ? isFocused() : newAmount == amount;
        amount = newAmount;
        if (!same) {
            typing = false;
            setValue(String.valueOf(newAmount));
            typing = true;
        }
    }

    /** From the left edge to the text, which is in the middle. */
    private int indent() {
        return Math.max(0, (getWidth() - Minecraft.getInstance().font.width(getValue())) / 2);
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.blitSprite(ResourceLocation.withDefaultNamespace(isFocused() ? "widget/text_field_highlighted" : "widget/text_field"),
                getX(), getY(), getWidth(), getHeight());
        graphics.pose().pushPose();
        graphics.pose().translate(indent(), (getHeight() - 8) / 2, 0);
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        graphics.pose().popPose();
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        super.onClick(mouseX - indent(), mouseY);
    }

    @Override
    public void insertText(String input) {
        super.insertText(input.replaceAll("[^0-9]", ""));
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        // An empty field or one with zeros in front goes back to the amount that counts.
        if (!focused && !getValue().equals(String.valueOf(amount))) {
            typing = false;
            setValue(String.valueOf(amount));
            typing = true;
        }
    }
}
