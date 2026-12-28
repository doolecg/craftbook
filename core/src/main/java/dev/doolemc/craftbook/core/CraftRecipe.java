package dev.doolemc.craftbook.core;

import java.util.List;

/** @param yield how many of the result one craft gives */
public record CraftRecipe(String result, int yield, List<Part> parts) {
    public CraftRecipe {
        parts = List.copyOf(parts);
    }

    /** @param returned the craft gives it back, so it is needed once and not for every craft */
    public record Part(Ingredient ingredient, int count, boolean returned) {
    }
}
