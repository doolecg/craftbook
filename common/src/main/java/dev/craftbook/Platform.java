package dev.craftbook;

import java.nio.file.Path;
import java.util.function.IntFunction;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.jspecify.annotations.Nullable;

/** What the two loaders do differently. */
public interface Platform {
    Path configDir();

    /** Sends nothing to a player whose game does not know the message. */
    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    /** What a craft leaves of this item. Each loader has its own way for mods to say so. */
    @Nullable ItemStackTemplate craftingRemainder(ItemStack stack);

    /** The game keeps the constructor of menu types to itself. The function gets the number of the menu. */
    <T extends AbstractContainerMenu> MenuType<T> menuType(IntFunction<T> onClient);
}
