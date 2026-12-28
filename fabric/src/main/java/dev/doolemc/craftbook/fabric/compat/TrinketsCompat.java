package dev.doolemc.craftbook.fabric.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Only touched when Trinkets is there. Its classes cannot be compiled against without a library that they are built on. */
public final class TrinketsCompat {
    public static final String MOD_ID = "trinkets";

    private TrinketsCompat() {
    }

    public static List<ItemStack> worn(Player player) {
        List<ItemStack> worn = new ArrayList<>();
        BiConsumer<Object, ItemStack> add = (slot, stack) -> worn.add(stack);
        try {
            Optional<?> trinkets = (Optional<?>) Class.forName("dev.emi.trinkets.api.TrinketsApi")
                    .getMethod("getTrinketComponent", LivingEntity.class).invoke(null, player);
            if (trinkets.isPresent()) {
                Class.forName("dev.emi.trinkets.api.TrinketComponent").getMethod("forEach", BiConsumer.class).invoke(trinkets.get(), add);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return worn;
    }
}
