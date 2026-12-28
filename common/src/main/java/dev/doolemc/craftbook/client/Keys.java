package dev.doolemc.craftbook.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.doolemc.craftbook.CraftBook;
import java.util.function.Function;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class Keys {
    private static KeyMapping list;

    private Keys() {
    }

    /** Each loader registers the category its own way. */
    public static KeyMapping create(Function<Identifier, KeyMapping.Category> register) {
        list = new KeyMapping("key.doolemc_craftbook.list", InputConstants.Type.KEYBOARD, InputConstants.KEY_N, register.apply(CraftBook.id("main")));
        return list;
    }

    /** Switches the list on the screen. */
    public static KeyMapping list() {
        return list;
    }
}
