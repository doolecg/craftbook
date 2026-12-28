package dev.doolemc.craftbook;

import dev.doolemc.craftbook.book.BookContents;
import dev.doolemc.craftbook.item.CraftBookItem;
import dev.doolemc.craftbook.lectern.LecternBookMenu;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

/**
 * What the mod adds to the game. Each loader calls the create methods when its registry is open, because the game
 * refuses new items before that.
 */
public final class ModContent {
    public static final ResourceLocation BOOK_ID = CraftBook.id("craftbook");
    public static final ResourceKey<CreativeModeTab> TAB =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.withDefaultNamespace("tools_and_utilities"));
    public static final ResourceLocation CONTENTS_ID = CraftBook.id("contents");
    public static final ResourceLocation LECTERN_ID = CraftBook.id("lectern");
    private static Item book;
    private static DataComponentType<BookContents> contents;
    private static MenuType<LecternBookMenu> lecternMenu;

    private ModContent() {
    }

    public static Item createBook() {
        book = new CraftBookItem(new Item.Properties().stacksTo(1));
        return book;
    }

    public static Item book() {
        return book;
    }

    public static DataComponentType<BookContents> createContents() {
        contents = DataComponentType.<BookContents>builder()
                .persistent(BookContents.CODEC).networkSynchronized(BookContents.STREAM_CODEC).build();
        return contents;
    }

    /** The list on a book. A new book has none, so read it with {@link BookContents#EMPTY} as the default. */
    public static DataComponentType<BookContents> contents() {
        return contents;
    }

    public static MenuType<LecternBookMenu> createLecternMenu() {
        lecternMenu = CraftBook.platform().menuType(LecternBookMenu::new);
        return lecternMenu;
    }

    public static MenuType<LecternBookMenu> lecternMenu() {
        return lecternMenu;
    }
}
