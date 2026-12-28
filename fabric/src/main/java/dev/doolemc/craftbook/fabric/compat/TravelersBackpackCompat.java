package dev.doolemc.craftbook.fabric.compat;

import com.tiviacz.travelersbackpack.components.BackpackContainerContents;
import java.util.List;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Its backpacks, which do not offer their items in the way of the loader. Only touched when Traveler's Backpack is there. */
public final class TravelersBackpackCompat {
    public static final String MOD_ID = "travelersbackpack";

    private TravelersBackpackCompat() {
    }

    public static List<ItemStack> inside(ItemStack bag) {
        for (TypedDataComponent<?> component : bag.getComponents()) {
            if (component.value() instanceof BackpackContainerContents contents) {
                return contents.getItems().stream().filter(stack -> !stack.isEmpty()).toList();
            }
        }
        return List.of();
    }

    /** The backpack on the back, which has a place of its own. */
    public static List<ItemStack> worn(Player player) {
        try {
            // Its class cannot be compiled against without a library that it is built on.
            return List.of((ItemStack) Class.forName("com.tiviacz.travelersbackpack.component.ComponentUtils")
                    .getMethod("getWearingBackpack", Player.class).invoke(null, player));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
