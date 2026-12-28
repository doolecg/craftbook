package dev.doolemc.craftbook.gametest;

import com.tiviacz.travelersbackpack.attachment.AttachmentUtils;
import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.book.BookContents;
import dev.doolemc.craftbook.book.ItemList;
import dev.doolemc.craftbook.compat.TravelersBackpackCompat;
import dev.doolemc.craftbook.compat.TrinketsCompat;
import eu.pb4.trinkets.api.TrinketsApi;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Ways to put a book into bags and slots of other mods, for the tests with a client. Only those of mods that are there
 * are listed. A later place is looked at before an earlier one, so nothing has to be taken out again.
 */
public final class OtherModPlaces {
    public static final LinkedHashMap<String, BiConsumer<ServerPlayer, ItemStack>> ALL = new LinkedHashMap<>();

    static {
        if (CraftBook.platform().isLoaded(TravelersBackpackCompat.MOD_ID)) {
            ALL.put("travelersbackpack_carried", (player, book) -> player.getInventory().setItem(20, travelersBackpack(book)));
            // With one of those mods it is worn in their slot for the back.
            if (!CraftBook.platform().isLoaded(TrinketsCompat.MOD_ID) && !CraftBook.platform().isLoaded("curios")) {
                ALL.put("travelersbackpack_worn", (player, book) -> AttachmentUtils.equipBackpack(player, travelersBackpack(book)));
            }
        }
        if (CraftBook.platform().isLoaded(TrinketsCompat.MOD_ID)) {
            ALL.put("trinkets_belt", (player, book) -> TrinketsApi.getAttachment(player).getInventory("legs/belt").setItem(0, book));
        }
    }

    private OtherModPlaces() {
    }

    /** A book with a list of this item. */
    public static ItemStack book(String item, int amount) {
        ItemStack book = new ItemStack(ModContent.book());
        book.set(ModContent.contents(), BookContents.of(ItemList.EMPTY.withSaved(TestSupport.saved(item, amount))));
        return book;
    }

    public static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)));
    }

    @SuppressWarnings("unchecked")
    private static ItemStack travelersBackpack(ItemStack book) {
        ItemStack bag = item("travelersbackpack:standard");
        var contents = (DataComponentType<ItemContainerContents>) BuiltInRegistries.DATA_COMPONENT_TYPE
                .getValue(Identifier.parse("travelersbackpack:backpack_container"));
        bag.set(contents, ItemContainerContents.fromItems(List.of(ItemStack.EMPTY, book)));
        return bag;
    }
}
