package dev.craftbook;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

public final class CraftBook {
    public static final String MOD_ID = "craftbook";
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

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
