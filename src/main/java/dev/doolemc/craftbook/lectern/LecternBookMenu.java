package dev.doolemc.craftbook.lectern;

import dev.doolemc.craftbook.ModContent;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.LecternMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** A CraftBook on a lectern. Its one slot holds the book, and the game sends slots to the client by itself. */
public final class LecternBookMenu extends AbstractContainerMenu {
    private final Container lectern;

    /** On the client, where the book arrives after the menu is opened. */
    public LecternBookMenu(int containerId) {
        this(containerId, new SimpleContainer(1));
    }

    public LecternBookMenu(int containerId, Container lectern) {
        super(ModContent.lecternMenu(), containerId);
        checkContainerSize(lectern, 1);
        this.lectern = lectern;
        // Only the button takes the book. A changed game could click the slot, and the lectern would keep the book too.
        addSlot(new Slot(lectern, 0, 0, 0, Slot.Section.CONTAINER) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return false;
            }
        });
    }

    public ItemStack getBook() {
        return lectern.getItem(0);
    }

    /** Taking the book works as in {@link LecternMenu}. There are no pages to turn. */
    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId != LecternMenu.BUTTON_TAKE_BOOK || !player.mayBuild()) {
            return false;
        }
        ItemStack book = lectern.removeItemNoUpdate(0);
        lectern.setChanged();
        if (!player.getInventory().add(book)) {
            player.drop(book, false, Prediction.PREDICTED);
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return lectern.stillValid(player);
    }
}
