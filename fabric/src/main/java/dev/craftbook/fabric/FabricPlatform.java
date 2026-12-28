package dev.craftbook.fabric;

import dev.craftbook.Platform;
import java.nio.file.Path;
import java.util.function.IntFunction;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

final class FabricPlatform implements Platform {
    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public ItemStack craftingRemainder(ItemStack stack) {
        return stack.getRecipeRemainder();
    }

    @Override
    public <T extends AbstractContainerMenu> MenuType<T> menuType(IntFunction<T> onClient) {
        return new MenuType<>((id, inventory) -> onClient.apply(id), FeatureFlags.VANILLA_SET);
    }
}
