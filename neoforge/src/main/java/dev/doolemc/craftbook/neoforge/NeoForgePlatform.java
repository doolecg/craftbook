package dev.doolemc.craftbook.neoforge;

import dev.doolemc.craftbook.Platform;
import dev.doolemc.craftbook.neoforge.compat.TravelersBackpackCompat;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.EntityCapability;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

final class NeoForgePlatform implements Platform {
    /** Curios offers its slots under this name to mods that do not depend on it. */
    private static final EntityCapability<IItemHandler, @Nullable Void> CURIOS =
            EntityCapability.createVoid(ResourceLocation.fromNamespaceAndPath("curios", "item_handler"), IItemHandler.class);

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public boolean isLoaded(String mod) {
        return ModList.get().isLoaded(mod);
    }

    @Override
    public List<ItemStack> inside(ItemStack bag) {
        return stacks(bag.getCapability(Capabilities.ItemHandler.ITEM));
    }

    @Override
    public Map<String, Supplier<List<ItemStack>>> worn(ServerPlayer player) {
        Map<String, Supplier<List<ItemStack>>> worn = new LinkedHashMap<>();
        worn.put("curios", () -> stacks(player.getCapability(CURIOS)));
        if (isLoaded(TravelersBackpackCompat.MOD_ID)) {
            worn.put(TravelersBackpackCompat.MOD_ID, () -> TravelersBackpackCompat.worn(player));
        }
        return worn;
    }

    private static List<ItemStack> stacks(@Nullable IItemHandler handler) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; handler != null && i < handler.getSlots(); i++) {
            if (!handler.getStackInSlot(i).isEmpty()) {
                stacks.add(handler.getStackInSlot(i));
            }
        }
        return stacks;
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection.hasChannel(payload.type())) {
            PacketDistributor.sendToPlayer(player, payload);
        }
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
