package dev.doolemc.craftbook.mixin;

import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.lectern.LecternBookMenu;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A lectern only knows the game's own two books by their contents, so it is told about ours. */
@Mixin(LecternBlockEntity.class)
public abstract class LecternBlockEntityMixin {
    @Shadow
    @Final
    private Container bookAccess;
    @Shadow
    private ItemStack book;

    @Inject(method = "hasBook", at = @At("HEAD"), cancellable = true)
    private void doolemc_craftbook$hasBook(CallbackInfoReturnable<Boolean> cir) {
        if (book.is(ModContent.book())) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "createMenu", at = @At("HEAD"), cancellable = true)
    private void doolemc_craftbook$createMenu(int containerId, Inventory inventory, Player player,
            CallbackInfoReturnable<AbstractContainerMenu> cir) {
        if (book.is(ModContent.book())) {
            cir.setReturnValue(new LecternBookMenu(containerId, bookAccess));
        }
    }
}
