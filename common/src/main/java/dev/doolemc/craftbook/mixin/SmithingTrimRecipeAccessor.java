package dev.doolemc.craftbook.mixin;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The game keeps to itself what goes into it. */
@Mixin(SmithingTrimRecipe.class)
public interface SmithingTrimRecipeAccessor {
    @Accessor("template")
    Ingredient doolemc_craftbook$template();

    @Accessor("base")
    Ingredient doolemc_craftbook$base();

    @Accessor("addition")
    Ingredient doolemc_craftbook$addition();
}
