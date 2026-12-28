package dev.doolemc.craftbook.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.doolemc.craftbook.CraftBook;
import net.minecraft.client.KeyMapping;

public final class Keys {
    private static KeyMapping list;

    private Keys() {
    }

    public static KeyMapping create() {
        list = new KeyMapping("key.doolemc_craftbook.list", InputConstants.Type.KEYBOARD, InputConstants.KEY_N, new KeyMapping.Category(CraftBook.id("main")));
        return list;
    }

    /** Switches the list on the screen. */
    public static KeyMapping list() {
        return list;
    }
}
