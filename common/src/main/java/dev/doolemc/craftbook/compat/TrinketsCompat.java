package dev.doolemc.craftbook.compat;

import eu.pb4.trinkets.api.TrinketsApi;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Only touched when Trinkets is there. */
public final class TrinketsCompat {
    public static final String MOD_ID = "trinkets_updated";

    private TrinketsCompat() {
    }

    public static List<ItemStack> worn(Player player) {
        List<ItemStack> worn = new ArrayList<>();
        TrinketsApi.getAttachment(player).forEach((slot, stack) -> worn.add(stack));
        return worn;
    }
}
