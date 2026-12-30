package dev.doolemc.craftbook.core;

/**
 * An item saved in the book.
 *
 * @param recipe null when it no longer exists, or when the item is to be gathered
 * @param gather saved without a recipe, as something to find
 */
public record Want(String item, int amount, CraftRecipe recipe, boolean gather) {
    public Want(String item, int amount, CraftRecipe recipe) {
        this(item, amount, recipe, false);
    }

    public static Want gather(String item, int amount) {
        return new Want(item, amount, null, true);
    }

    public boolean missing() {
        return recipe == null && !gather;
    }
}
