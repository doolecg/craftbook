package dev.doolemc.craftbook.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.doolemc.craftbook.core.ListPlace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Shows the game with the list in it, to drag it somewhere else and change its size. */
public final class MoveListScreen extends Screen {
    private static final Component HINT = Component.translatable("doolemc_craftbook.move.hint");
    private static final int HANDLE = 7;
    private static final int ABOVE_ITEMS = 200;

    private final @Nullable Screen parent;
    private ListPlace place = CraftBookClient.config().listPlace();
    private MissingList list = MissingList.example(CraftBookClient.config().ticks());
    private boolean moving;
    private boolean resizing;
    /** From the corner of the list to the mouse. */
    private double grabX;
    private double grabY;

    public MoveListScreen(@Nullable Screen parent) {
        super(Component.translatable("doolemc_craftbook.move"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int y = height - 74;
        addRenderableWidget(Button.builder(Component.translatable("doolemc_craftbook.move.reset"), button -> place = ListPlace.DEFAULT)
                .bounds(width / 2 - 84, y, 80, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).bounds(width / 2 + 4, y, 80, 20).build());
    }

    private ListPlace.Box box() {
        return place.box(width, height, list.width(), list.height(), guiScale());
    }

    /** The frame goes around the list, but stays in the window when the list is at its edge. */
    private int right(ListPlace.Box box) {
        return Math.min(width, box.left() + box.width() + 1);
    }

    private int bottom(ListPlace.Box box) {
        return Math.min(height, box.top() + box.height() + 1);
    }

    private static int guiScale() {
        return (int) Minecraft.getInstance().getWindow().getGuiScale();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // The game stays clear, to see what the list would cover.
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean ticks = CraftBookClient.config().ticks();
        MissingList missing = MissingList.of(CraftBookClient.view(), ticks);
        list = missing.empty() ? MissingList.example(ticks) : missing;
        ListPlace.Box box = box();
        list.draw(graphics, box);
        // Items stand out towards the player, and the rest has to be in front of them.
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, ABOVE_ITEMS);
        int left = Math.max(0, box.left() - 1);
        int top = Math.max(0, box.top() - 1);
        int right = right(box);
        int bottom = bottom(box);
        graphics.renderOutline(left - 1, top - 1, right - left + 2, bottom - top + 2, 0xB4141414);
        graphics.renderOutline(left, top, right - left, bottom - top, 0xFFFFFFFF);
        graphics.fill(right - HANDLE, bottom - HANDLE, right, bottom, 0xFF141414);
        graphics.fill(right - HANDLE + 1, bottom - HANDLE + 1, right - 1, bottom - 1, 0xFFFFFFFF);
        for (int i = 0; i < 3; i++) {
            graphics.fill(right - 5 + i, bottom - 3 - i, right - 4 + i, bottom - 2 - i, 0xFF141414);
        }
        int hint = font.width(HINT);
        int y = height - 97;
        graphics.fill((width - hint) / 2 - 6, y, (width + hint) / 2 + 6, y + 14, 0x8C000000);
        graphics.drawString(font, HINT, (width - hint) / 2, y + 3, 0xFFFFFFFF, true);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.pose().popPose();
    }

    private boolean inside(double x, double y) {
        ListPlace.Box box = box();
        return x >= box.left() && x < box.left() + box.width() && y >= box.top() && y < box.top() + box.height();
    }

    private boolean onHandle(double x, double y) {
        ListPlace.Box box = box();
        int right = right(box);
        int bottom = bottom(box);
        return x >= right - HANDLE && x < right && y >= bottom - HANDLE && y < bottom;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) {
            return true;
        }
        if (button != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }
        resizing = onHandle(x, y);
        moving = !resizing && inside(x, y);
        grabX = x - box().left();
        grabY = y - box().top();
        return moving || resizing;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (moving) {
            place = place.movedTo(x - grabX, y - grabY, width, height, list.width(), list.height(), guiScale());
            return true;
        }
        if (resizing) {
            // The size at which the corner is nearest to the mouse.
            ListPlace.Box box = box();
            int wanted = (int) Math.round((x - box.left()) / list.width() * guiScale());
            resize(Math.max(1, wanted) - Math.round(box.scale() * guiScale()));
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        moving = false;
        resizing = false;
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        resize((int) Math.signum(scrollY));
        return true;
    }

    /** The upper left corner stays where it is. */
    private void resize(int steps) {
        if (steps != 0) {
            ListPlace.Box old = box();
            place = place.resized(steps, guiScale())
                    .movedTo(old.left(), old.top(), width, height, list.width(), list.height(), guiScale());
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void removed() {
        CraftBookClient.config().setListPlace(place);
        CraftBookClient.config().save();
    }
}
