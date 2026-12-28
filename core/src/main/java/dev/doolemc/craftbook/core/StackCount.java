package dev.doolemc.craftbook.core;

/** An amount in stacks: 207 of an item that stacks to 64 is 3 stacks and 15. */
public record StackCount(long stacks, long rest, long total) {
    /** Items that do not stack have no stacks, only a number. */
    public static StackCount of(long count, int stackSize) {
        return stackSize <= 1 ? new StackCount(0, count, count) : new StackCount(count / stackSize, count % stackSize, count);
    }
}
