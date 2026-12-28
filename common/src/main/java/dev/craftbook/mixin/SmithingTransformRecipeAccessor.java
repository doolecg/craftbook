package dev.craftbook.mixin;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The game keeps to itself what goes into it. */
@Mixin(SmithingTransformRecipe.class)
public interface SmithingTransformRecipeAccessor {
    @Accessor("template")
    Ingredient craftbook$template();

    @Accessor("base")
    Ingredient craftbook$base();

    @Accessor("addition")
    Ingredient craftbook$addition();
}
