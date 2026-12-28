package dev.doolemc.craftbook.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

public final class Keys {
    private static final KeyMapping LIST =
            new KeyMapping("key.doolemc_craftbook.list", InputConstants.Type.KEYSYM, InputConstants.KEY_N, "key.categories.craftbook");

    private Keys() {
    }

    /** Switches the list on the screen. */
    public static KeyMapping list() {
        return LIST;
    }
}
