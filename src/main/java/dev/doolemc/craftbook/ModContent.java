package dev.doolemc.craftbook;

import dev.doolemc.craftbook.book.BookContents;
import dev.doolemc.craftbook.item.CraftBookItem;
import dev.doolemc.craftbook.lectern.LecternBookMenu;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.voxelyn.api.ModContext;
import net.voxelyn.api.registry.GameTypes;
import net.voxelyn.api.registry.ItemRef;
import net.voxelyn.api.registry.Ref;
import net.voxelyn.api.registry.Registrar;

/** What the mod adds to the game. */
public final class ModContent {
    private static final Registrar.Items ITEMS = Registrar.items(CraftBook.MOD_ID);
    private static final Registrar.DataComponents COMPONENTS = Registrar.dataComponents(CraftBook.MOD_ID);
    private static final Registrar<MenuType<?>> MENUS = Registrar.create(Registries.MENU, CraftBook.MOD_ID);

    private static final ItemRef<CraftBookItem> BOOK =
            ITEMS.registerItem("craftbook", CraftBookItem::new, properties -> properties.stacksTo(1));
    private static final Ref<DataComponentType<?>, DataComponentType<BookContents>> CONTENTS =
            COMPONENTS.registerComponentType("contents",
                    builder -> builder.persistent(BookContents.CODEC).networkSynchronized(BookContents.STREAM_CODEC));
    private static final Ref<MenuType<?>, MenuType<LecternBookMenu>> LECTERN =
            MENUS.register("lectern", () -> GameTypes.menuType((id, inventory) -> new LecternBookMenu(id)));

    private ModContent() {
    }

    public static void register(ModContext context) {
        ITEMS.register(context);
        COMPONENTS.register(context);
        MENUS.register(context);
    }

    public static Item book() {
        return BOOK.get();
    }

    /** The list on a book. A new book has none, so read it with {@link BookContents#EMPTY} as the default. */
    public static DataComponentType<BookContents> contents() {
        return CONTENTS.get();
    }

    public static MenuType<LecternBookMenu> lecternMenu() {
        return LECTERN.get();
    }
}
