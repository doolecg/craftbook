package dev.doolemc.craftbook;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;

public final class CraftBook {
    public static final String MOD_ID = "doolemc_craftbook";
    public static final Logger LOGGER = LogUtils.getLogger();
    private static Platform platform;

    private CraftBook() {
    }

    public static void init(Platform loader) {
        platform = loader;
        LOGGER.info("CraftBook is loaded");
    }

    public static Platform platform() {
        return platform;
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
