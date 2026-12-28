package dev.doolemc.craftbook.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.HolderSet;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import org.jspecify.annotations.Nullable;

/**
 * An ingredient as the player sees it.
 *
 * @param stacks everything that will do, shown in turn
 * @param group the name for all of them together, or null when there is none
 */
record Shown(List<ItemStack> stacks, @Nullable Component group) {
    private static final long TURN_MILLIS = 1000;
    /** More never fits, and a name made to be endless must not slow the screen down. */
    private static final int MAX_CHARS = 256;

    static Shown of(SlotDisplay slot, List<ItemStack> stacks) {
        return new Shown(stacks, stacks.size() > 1 && slot instanceof SlotDisplay.TagSlotDisplay tag ? name(tag.tag()) : null);
    }

    private static @Nullable Component name(HolderSet<?> set) {
        return set.unwrapKey().map(tag -> {
            Identifier id = tag.location();
            String path = id.getPath().replace('/', '.');
            // Ours for the game's own groups, then the names mods agreed on.
            for (String key : List.of("doolemc_craftbook.group." + id.getNamespace() + "." + path, "tag.item." + id.getNamespace() + "." + path)) {
                if (Language.getInstance().has(key)) {
                    return Component.translatable(key);
                }
            }
            return null;
        }).orElse(null);
    }

    ItemStack now() {
        return stacks.get((int) (Util.getMillis() / TURN_MILLIS % stacks.size()));
    }

    Component name() {
        if (group != null) {
            return group;
        }
        return stacks.size() == 1 ? stacks.getFirst().getHoverName() : Component.translatable("doolemc_craftbook.any", now().getHoverName());
    }

    /** Cut to the width, with three dots when something is missing. */
    static String fitted(Component text, int width) {
        Font font = Minecraft.getInstance().font;
        String whole = text.getString(MAX_CHARS);
        if (font.width(whole) <= width) {
            return whole;
        }
        String dots = CommonComponents.ELLIPSIS.getString();
        return font.plainSubstrByWidth(whole, Math.max(0, width - font.width(dots))).stripTrailing() + dots;
    }
}
