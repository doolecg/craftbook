package dev.doolemc.craftbook.fabric;

import dev.doolemc.craftbook.Platform;
import dev.doolemc.craftbook.fabric.compat.TravelersBackpackCompat;
import dev.doolemc.craftbook.fabric.compat.TrinketsCompat;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.function.Supplier;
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

final class FabricPlatform implements Platform {
    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public List<ItemStack> inside(ItemStack bag) {
        List<ItemStack> inside = new ArrayList<>();
        Storage<ItemVariant> storage = ItemStorage.ITEM.find(bag, ContainerItemContext.withConstant(bag));
        if (storage != null) {
            for (StorageView<ItemVariant> view : storage) {
                if (!view.isResourceBlank()) {
                    inside.add(view.getResource().toStack());
                }
            }
        }
        if (isLoaded(TravelersBackpackCompat.MOD_ID)) {
            inside.addAll(TravelersBackpackCompat.inside(bag));
        }
        return inside;
    }

    @Override
    public Map<String, Supplier<List<ItemStack>>> worn(ServerPlayer player) {
        Map<String, Supplier<List<ItemStack>>> worn = new LinkedHashMap<>();
        if (isLoaded(TrinketsCompat.MOD_ID)) {
            worn.put(TrinketsCompat.MOD_ID, () -> TrinketsCompat.worn(player));
        }
        if (isLoaded(TravelersBackpackCompat.MOD_ID)) {
            worn.put(TravelersBackpackCompat.MOD_ID, () -> TravelersBackpackCompat.worn(player));
        }
        return worn;
    }

    @Override
    public boolean isLoaded(String mod) {
        return FabricLoader.getInstance().isModLoaded(mod);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (ServerPlayNetworking.canSend(player, payload.type())) {
            ServerPlayNetworking.send(player, payload);
        }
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
