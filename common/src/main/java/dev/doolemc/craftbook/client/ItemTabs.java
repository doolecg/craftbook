package dev.doolemc.craftbook.client;

import dev.doolemc.craftbook.recipe.ItemKeys;
import dev.doolemc.craftbook.recipe.RecipeIndex;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;

/** The tabs of the creative menu, with those of mods, holding only what can be made. The first one has everything. */
final class ItemTabs {
    record Tab(ItemStack icon, Component name, List<ItemStack> items) {
    }

    private static ItemTabs current;

    private final int recipes;
    private final Collection<ItemStack> shownByGame;
    private final Map<String, ItemStack> made = new HashMap<>();
    private final List<String> names;
    private final List<ItemStack> items;
    private final List<Tab> tabs = new ArrayList<>();

    private ItemTabs(RecipeIndex index, Collection<ItemStack> shownByGame) {
        this.recipes = index.generation();
        this.shownByGame = shownByGame;
        items = index.items();
        names = items.stream().map(stack -> stack.getHoverName().getString().toLowerCase(Locale.ROOT)).toList();
        items.forEach(stack -> made.putIfAbsent(ItemKeys.of(stack), stack));
        tabs.add(new Tab(CreativeModeTabs.searchTab().getIconItem(), Component.translatable("doolemc_craftbook.tab.all"), items));
        for (CreativeModeTab tab : CreativeModeTabs.tabs()) {
            List<ItemStack> inTab = tab.getType() == CreativeModeTab.Type.CATEGORY ? made(tab.getDisplayItems()) : List.of();
            if (!inTab.isEmpty()) {
                tabs.add(new Tab(tab.getIconItem(), tab.getDisplayName(), inTab));
            }
        }
    }

    /** Works them out again only when the recipes or the tabs of the game have changed. */
    static ItemTabs current() {
        Minecraft minecraft = Minecraft.getInstance();
        RecipeIndex index = RecipeIndex.current();
        fill(minecraft.player, minecraft.options.operatorItemsTab().get());
        Collection<ItemStack> shown = CreativeModeTabs.searchTab().getDisplayItems();
        if (current == null || current.recipes != index.generation() || current.shownByGame != shown) {
            current = new ItemTabs(index, shown);
        }
        return current;
    }

    /**
     * The game fills its tabs, and the words to search in them, when the creative menu is made. Doing only half of that
     * here would leave the search of that menu empty, so the menu is made and thrown away.
     */
    private static void fill(LocalPlayer player, boolean operatorItems) {
        var menu = player.containerMenu;
        try {
            new CreativeModeInventoryScreen(player, player.connection.enabledFeatures(), operatorItems);
        } finally {
            player.containerMenu = menu;
        }
    }

    List<Tab> tabs() {
        return tabs;
    }

    /** As in the creative menu: names and tooltips, {@code #} for tags and also {@code @} for the mod. */
    List<ItemStack> search(String typed) {
        String text = typed.strip().toLowerCase(Locale.ROOT);
        if (text.isEmpty()) {
            return items;
        }
        if (text.startsWith("@")) {
            String mod = text.substring(1);
            return items.stream().filter(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().contains(mod)).toList();
        }
        var game = Minecraft.getInstance().getConnection().searchTrees();
        if (text.startsWith("#")) {
            return made(game.creativeTagSearch().search(text.substring(1)));
        }
        // What starts with the words is nearly always what is meant.
        Set<ItemStack> found = new LinkedHashSet<>();
        List<ItemStack> inside = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            if (names.get(i).startsWith(text)) {
                found.add(items.get(i));
            } else if (names.get(i).contains(text)) {
                inside.add(items.get(i));
            }
        }
        found.addAll(inside);
        found.addAll(made(game.creativeNameSearch().search(text)));
        return List.copyOf(found);
    }

    private List<ItemStack> made(Collection<ItemStack> stacks) {
        Set<ItemStack> found = new LinkedHashSet<>();
        for (ItemStack stack : stacks) {
            ItemStack known = made.get(ItemKeys.of(stack));
            if (known != null) {
                found.add(known);
            }
        }
        return List.copyOf(found);
    }
}
