package dev.doolemc.craftbook.recipe;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.book.RecipeRef;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

/** Reads the recipes on the server, the only side that knows them. */
public final class RecipeSource {
    private RecipeSource() {
    }

    public static List<RecipeEntry> all(MinecraftServer server) {
        return read(server.getRecipeManager().getRecipes(), server.getWorldData().enabledFeatures(),
                SlotDisplayContext.fromLevel(server.overworld()));
    }

    public static List<RecipeEntry> read(Collection<RecipeHolder<?>> recipes, FeatureFlagSet features, ContextMap context) {
        List<RecipeEntry> entries = new ArrayList<>();
        for (RecipeHolder<?> recipe : recipes) {
            // Special recipes, such as the one for fireworks, have no fixed result or ingredients to show.
            if (recipe.value().isSpecial()) {
                continue;
            }
            try {
                entries.addAll(read(recipe, features, context));
            } catch (RuntimeException | LinkageError | StackOverflowError e) {
                CraftBook.LOGGER.warn("Left out recipe {}, it cannot be read: {}", recipe.id().identifier(), e.toString());
            }
        }
        return entries;
    }

    private static List<RecipeEntry> read(RecipeHolder<?> recipe, FeatureFlagSet features, ContextMap context) {
        List<RecipeEntry> entries = new ArrayList<>();
        List<RecipeDisplay> displays = recipe.value().display();
        for (int i = 0; i < displays.size(); i++) {
            RecipeEntry entry = new RecipeEntry(new RecipeRef(recipe.id().identifier(), i), displays.get(i));
            if (entry.display().isEnabled(features) && !entry.results(context).isEmpty()) {
                entries.add(entry);
            }
        }
        return entries;
    }
}
