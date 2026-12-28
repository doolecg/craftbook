package dev.doolemc.craftbook.mixin;

import dev.doolemc.craftbook.recipe.RecipeIndex;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server sends all recipes when the player joins and after each reload, with the new tags before them. */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Shadow
    @Final
    private RecipeManager recipeManager;
    @Shadow
    private ClientLevel level;

    @Inject(method = "handleUpdateRecipes", at = @At("TAIL"))
    private void doolemc_craftbook$readRecipes(ClientboundUpdateRecipesPacket packet, CallbackInfo ci) {
        RecipeIndex.read(recipeManager.getRecipes(), level.enabledFeatures(), level.registryAccess());
    }
}
