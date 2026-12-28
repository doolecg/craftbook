package dev.doolemc.craftbook.core;

/**
 * How far a saved item is.
 *
 * @param have at most the amount
 */
public record Goal(String item, int amount, long have, boolean missing) {
    public boolean done() {
        return !missing && have >= amount;
    }
}
