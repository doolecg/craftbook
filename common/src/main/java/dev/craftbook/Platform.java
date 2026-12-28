package dev.craftbook;

import java.nio.file.Path;
import java.util.function.IntFunction;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

/** What the two loaders do differently. */
public interface Platform {
    Path configDir();

    /** What a craft leaves of this item, or an empty stack. Each loader has its own way for mods to say so. */
    ItemStack craftingRemainder(ItemStack stack);

    /** The game keeps the constructor of menu types to itself. The function gets the number of the menu. */
    <T extends AbstractContainerMenu> MenuType<T> menuType(IntFunction<T> onClient);
}
