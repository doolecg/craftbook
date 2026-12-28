package dev.doolemc.craftbook.fabric;

import dev.doolemc.craftbook.Platform;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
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
    public boolean isLoaded(String mod) {
        return FabricLoader.getInstance().isModLoaded(mod);
    }

    @Override
    public List<ItemStack> inside(ItemStack bag) {
        Storage<ItemVariant> storage = ItemStorage.ITEM.find(bag, ContainerItemContext.withConstant(bag));
        if (storage == null) {
            return List.of();
        }
        List<ItemStack> inside = new ArrayList<>();
        for (StorageView<ItemVariant> view : storage) {
            if (!view.isResourceBlank()) {
                inside.add(view.getResource().toStack());
            }
        }
        return inside;
    }

    /** Fabric has no common way for this. */
    @Override
    public List<ItemStack> worn(ServerPlayer player) {
        return List.of();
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
