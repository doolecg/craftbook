package dev.doolemc.craftbook.client;

import dev.doolemc.craftbook.core.StackCount;
import net.minecraft.network.chat.Component;

final class Amounts {
    private Amounts() {
    }

    /** For example {@code 3 Stacks + 15 (207)}. Less than a stack is only the number. */
    static Component text(long amount, int stackSize) {
        StackCount count = StackCount.of(amount, stackSize);
        if (count.stacks() == 0) {
            return Component.literal(String.valueOf(amount));
        }
        String key = count.stacks() == 1 ? "doolemc_craftbook.stack" : "doolemc_craftbook.stacks";
        return count.rest() == 0
                ? Component.translatable(key, count.stacks(), amount)
                : Component.translatable(key + ".rest", count.stacks(), count.rest(), amount);
    }
}
