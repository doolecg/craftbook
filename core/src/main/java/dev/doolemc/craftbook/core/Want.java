package dev.doolemc.craftbook.core;

/**
 * An item saved in the book.
 *
 * @param recipe null when it no longer exists
 */
public record Want(String item, int amount, CraftRecipe recipe) {
}
