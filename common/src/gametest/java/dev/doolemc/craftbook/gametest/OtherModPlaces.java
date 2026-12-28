package dev.doolemc.craftbook.gametest;

import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.book.BookContents;
import dev.doolemc.craftbook.book.ItemList;
import java.util.LinkedHashMap;
import java.util.function.BiConsumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Ways to put a book into bags and slots of other mods, for the tests with a client. Each loader adds those of the mods
 * that are there. A later place is looked at before an earlier one, so nothing has to be taken out again.
 */
public final class OtherModPlaces {
    public static final LinkedHashMap<String, BiConsumer<ServerPlayer, ItemStack>> ALL = new LinkedHashMap<>();

    private OtherModPlaces() {
    }

    /** A book with a list of this item. */
    public static ItemStack book(String item, int amount) {
        ItemStack book = new ItemStack(ModContent.book());
        book.set(ModContent.contents(), BookContents.of(ItemList.EMPTY.withSaved(TestSupport.saved(item, amount))));
        return book;
    }

    public static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }
}
