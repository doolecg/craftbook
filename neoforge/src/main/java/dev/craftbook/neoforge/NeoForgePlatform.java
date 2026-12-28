package dev.craftbook.neoforge;

import dev.craftbook.Platform;
import java.nio.file.Path;
import java.util.function.IntFunction;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;

final class NeoForgePlatform implements Platform {
    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public ItemStack craftingRemainder(ItemStack stack) {
        return stack.getCraftingRemainingItem();
    }

    @Override
    public <T extends AbstractContainerMenu> MenuType<T> menuType(IntFunction<T> onClient) {
        return IMenuTypeExtension.create((id, inventory, data) -> onClient.apply(id));
    }
}
