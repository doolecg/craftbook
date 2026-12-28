package dev.doolemc.craftbook.item;

import java.util.function.BiConsumer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class CraftBookItem extends Item {
    /** Opens the screen. Set by the client only, so a server never touches a client class. */
    public static BiConsumer<ItemStack, InteractionHand> opener = (stack, hand) -> {
    };

    public CraftBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            opener.accept(player.getItemInHand(hand), hand);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }
}
