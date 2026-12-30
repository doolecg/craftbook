package dev.doolemc.craftbook.client;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.recipe.ItemKeys;
import dev.doolemc.craftbook.recipe.RecipeIndex;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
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
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The tabs of the creative menu, with those of mods. The first one has every item of the game. */
final class ItemTabs {
    record Tab(ItemStack icon, Component name, List<ItemStack> items) {
    }

    private static ItemTabs current;

    private final int recipes;
    private final Collection<ItemStack> shownByGame;
    private final Map<String, ItemStack> known = new HashMap<>();
    private final List<String> names;
    private final List<ItemStack> items;
    private final List<Tab> tabs = new ArrayList<>();

    private ItemTabs(RecipeIndex index, Collection<ItemStack> shownByGame, FeatureFlagSet features) {
        this.recipes = index.generation();
        this.shownByGame = shownByGame;
        // Without recipes something is wrong, and the page says what.
        items = index.items().isEmpty() ? List.of() : all(index, shownByGame, features);
        names = items.stream().map(stack -> stack.getHoverName().getString().toLowerCase(Locale.ROOT)).toList();
        items.forEach(stack -> known.putIfAbsent(ItemKeys.of(stack), stack));
        tabs.add(new Tab(CreativeModeTabs.searchTab().getIconItem(), Component.translatable("doolemc_craftbook.tab.all"), items));
        for (CreativeModeTab tab : CreativeModeTabs.tabs()) {
            List<ItemStack> inTab = tab.getType() == CreativeModeTab.Type.CATEGORY ? known(tab.getDisplayItems()) : List.of();
            if (!inTab.isEmpty()) {
                tabs.add(new Tab(tab.getIconItem(), tab.getDisplayName(), inTab));
            }
        }
    }

    /** What has a recipe, what the creative menu shows, and what is in neither, such as a command block. In the game's own order. */
    private static List<ItemStack> all(RecipeIndex index, Collection<ItemStack> shownByGame, FeatureFlagSet features) {
        Map<String, ItemStack> all = new HashMap<>();
        List<ItemStack> found = new ArrayList<>(index.items());
        found.forEach(stack -> all.put(ItemKeys.of(stack), stack));
        for (ItemStack stack : shownByGame) {
            if (all.putIfAbsent(ItemKeys.of(stack), stack) == null) {
                found.add(stack.copyWithCount(1));
            }
        }
        Set<Item> seen = new HashSet<>();
        found.forEach(stack -> seen.add(stack.getItem()));
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack stack = new ItemStack(item);
            if (stack.isEmpty() || seen.contains(item) || !stack.isItemEnabled(features)) {
                continue;
            }
            try {
                // A mod may hide an item because it does not work on its own.
                stack.getHoverName().getString();
                found.add(stack);
            } catch (RuntimeException | LinkageError e) {
                CraftBook.LOGGER.warn("Left out item {}, it has no name: {}", BuiltInRegistries.ITEM.getKey(item), e.toString());
            }
        }
        found.sort(Comparator.comparingInt(stack -> BuiltInRegistries.ITEM.getId(stack.getItem())));
        return List.copyOf(found);
    }

    /** Works them out again only when the recipes or the tabs of the game have changed. */
    static ItemTabs current() {
        Minecraft minecraft = Minecraft.getInstance();
        RecipeIndex index = RecipeIndex.current();
        fill(minecraft.player, minecraft.options.operatorItemsTab().get());
        Collection<ItemStack> shown = CreativeModeTabs.searchTab().getDisplayItems();
        if (current == null || current.recipes != index.generation() || current.shownByGame != shown) {
            current = new ItemTabs(index, shown, minecraft.player.connection.enabledFeatures());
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
            return known(game.creativeTagSearch().search(text.substring(1)));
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
        found.addAll(known(game.creativeNameSearch().search(text)));
        return List.copyOf(found);
    }

    private List<ItemStack> known(Collection<ItemStack> stacks) {
        Set<ItemStack> found = new LinkedHashSet<>();
        for (ItemStack stack : stacks) {
            ItemStack same = known.get(ItemKeys.of(stack));
            if (same != null) {
                found.add(same);
            }
        }
        return List.copyOf(found);
    }
}
