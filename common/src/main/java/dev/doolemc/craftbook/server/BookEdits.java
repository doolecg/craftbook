package dev.doolemc.craftbook.server;

import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.book.BookContents;
import dev.doolemc.craftbook.network.EditPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Changes to a book that a client asks for. */
public final class BookEdits {
    private BookEdits() {
    }

    /** Puts the new lists in the book, or changes nothing and returns false when the client may not ask for this. */
    public static boolean apply(ServerPlayer player, EditPayload edit) {
        if (!Inventory.isHotbarSlot(edit.slot()) && edit.slot() != Inventory.SLOT_OFFHAND) {
            return false;
        }
        ItemStack book = player.getInventory().getItem(edit.slot());
        if (!book.is(ModContent.book()) || !edit.contents().valid()
                || book.getOrDefault(ModContent.contents(), BookContents.EMPTY).version() > BookContents.VERSION) {
            return false;
        }
        book.set(ModContent.contents(), edit.contents());
        return true;
    }
}
