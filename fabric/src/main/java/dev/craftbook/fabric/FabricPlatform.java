package dev.craftbook.fabric;

import dev.craftbook.Platform;
import java.nio.file.Path;
import java.util.function.IntFunction;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.jspecify.annotations.Nullable;

final class FabricPlatform implements Platform {
    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (ServerPlayNetworking.canSend(player, payload.type())) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    @Override
    public @Nullable ItemStackTemplate craftingRemainder(ItemStack stack) {
        return stack.getItem().getCraftingRemainder(stack);
    }

    @Override
    public <T extends AbstractContainerMenu> MenuType<T> menuType(IntFunction<T> onClient) {
        return new MenuType<>((id, inventory) -> onClient.apply(id), FeatureFlags.VANILLA_SET);
    }
}
