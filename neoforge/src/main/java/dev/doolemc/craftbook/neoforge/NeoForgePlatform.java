package dev.doolemc.craftbook.neoforge;

import dev.doolemc.craftbook.Platform;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.resources.Identifier;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.EntityCapability;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jspecify.annotations.Nullable;

final class NeoForgePlatform implements Platform {
    /** Curios offers its slots under this name to mods that do not depend on it. */
    private static final EntityCapability<ResourceHandler<ItemResource>, @Nullable Void> CURIOS =
            EntityCapability.createVoid(Identifier.fromNamespaceAndPath("curios", "item_handler"), ResourceHandler.asClass());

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
        return stacks(bag.getCapability(Capabilities.Item.ITEM, ItemAccess.forStack(bag)));
    }

    @Override
    public List<ItemStack> worn(ServerPlayer player) {
        return stacks(player.getCapability(CURIOS));
    }

    private static List<ItemStack> stacks(@Nullable ResourceHandler<ItemResource> handler) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; handler != null && i < handler.size(); i++) {
            if (!handler.getResource(i).isEmpty()) {
                stacks.add(handler.getResource(i).toStack());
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
    public @Nullable ItemStackTemplate craftingRemainder(ItemStack stack) {
        return stack.getItem().getCraftingRemainder(stack);
    }

    @Override
    public <T extends AbstractContainerMenu> MenuType<T> menuType(IntFunction<T> onClient) {
        return IMenuTypeExtension.create((id, inventory, data) -> onClient.apply(id));
    }
}
