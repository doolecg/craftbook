package dev.doolemc.craftbook.core;

/**
 * One line of the shopping list.
 *
 * @param have what is carried and not already counted for another line, at most the need
 * @param open broken down, with its own parts below it
 */
public record Line(Ingredient ingredient, long need, long have, int depth, boolean open) {
    public boolean done() {
        return have >= need;
    }
}
