package dev.doolemc.craftbook.neoforge.compat;

import com.tiviacz.travelersbackpack.capability.AttachmentUtils;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The backpack on the back, which has a place of its own. Only touched when Traveler's Backpack is there. */
public final class TravelersBackpackCompat {
    public static final String MOD_ID = "travelersbackpack";

    private TravelersBackpackCompat() {
    }

    public static List<ItemStack> worn(Player player) {
        return List.of(AttachmentUtils.getWearingBackpack(player));
    }
}
