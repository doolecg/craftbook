package dev.doolemc.craftbook.client;

import dev.doolemc.craftbook.ModContent;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Looks like the game's note about an advancement, and the last one like that about a challenge, without its music. */
final class GatheredToast implements Toast {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("toast/advancement");
    private static final int TEXT_LEFT = 30;
    private static final int TEXT_WIDTH = 125;

    private final ItemStack icon;
    private final Component title;
    private final Component text;
    private final boolean last;

    private GatheredToast(ItemStack icon, Component title, Component text, boolean last) {
        this.icon = icon;
        this.title = title;
        this.text = text;
        this.last = last;
    }

    static GatheredToast item(ItemStack icon, Component name) {
        return new GatheredToast(icon, Component.translatable("doolemc_craftbook.toast.item"), name, false);
    }

    static GatheredToast list() {
        return new GatheredToast(new ItemStack(ModContent.book()), Component.translatable("doolemc_craftbook.toast.list"),
                Component.translatable("doolemc_craftbook.toast.list.text"), true);
    }

    @Override
    public Visibility render(GuiGraphics graphics, ToastComponent toasts, long shownFor) {
        Font font = toasts.getMinecraft().font;
        graphics.blitSprite(BACKGROUND, 0, 0, width(), height());
        graphics.drawString(font, title, TEXT_LEFT, 7, last ? 0xFFFF88FF : 0xFFFFFF00, false);
        graphics.drawString(font, Shown.fitted(text, TEXT_WIDTH), TEXT_LEFT, 18, 0xFFFFFFFF, false);
        graphics.renderFakeItem(icon, 8, 8);
        return shownFor >= AdvancementToast.DISPLAY_TIME * toasts.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
    }
}
