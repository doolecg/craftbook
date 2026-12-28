package dev.doolemc.craftbook;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

public final class CraftBook {
    public static final String MOD_ID = "doolemc_craftbook";
    /** The id up to version 1.1.0. Books and settings from that time are still read. */
    public static final String OLD_ID = "craftbook";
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

    public static ResourceLocation oldId(String path) {
        return ResourceLocation.fromNamespaceAndPath(OLD_ID, path);
    }

    /** Another mod may have the old id for itself. */
    public static boolean keepsOldIds() {
        return !platform.isLoaded(OLD_ID);
    }
}
