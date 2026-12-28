package dev.doolemc.craftbook.client;

import dev.doolemc.craftbook.book.BookContents;
import dev.doolemc.craftbook.lectern.LecternBookMenu;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.LecternMenu;

/** A book on a lectern. Everyone can read it, and nobody can change it there. */
public final class LecternBookScreen extends BookScreen implements MenuAccess<LecternBookMenu> {
    public static final MenuScreens.ScreenConstructor<LecternBookMenu, LecternBookScreen> CONSTRUCTOR = LecternBookScreen::new;
    private static final int BUTTON_WIDTH = 98;
    private final LecternBookMenu menu;

    public LecternBookScreen(LecternBookMenu menu, Inventory inventory, Component title) {
        super(-1, BookContents.EMPTY, true);
        this.menu = menu;
    }

    @Override
    public LecternBookMenu getMenu() {
        return menu;
    }

    @Override
    protected void init() {
        super.init();
        int y = bottom() - 34;
        int middle = leftPageMiddle();
        if (minecraft.player.mayBuild()) {
            add(Button.builder(Component.translatable("lectern.take_book"), button ->
                            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, LecternMenu.BUTTON_TAKE_BOOK))
                    .bounds(middle - BUTTON_WIDTH / 2, y, BUTTON_WIDTH, 18).build());
        }
    }

    /** The book arrives a moment after the screen opens. */
    @Override
    public void tick() {
        if (menu.getBook().isEmpty()) {
            return;
        }
        BookContents now = CraftBookClient.contents(menu.getBook());
        if (!now.equals(contents())) {
            setContents(now);
        }
        super.tick();
    }

    @Override
    protected boolean stillThere() {
        return minecraft.player.containerMenu == menu;
    }

    @Override
    public void onClose() {
        minecraft.player.closeContainer();
        super.onClose();
    }
}
