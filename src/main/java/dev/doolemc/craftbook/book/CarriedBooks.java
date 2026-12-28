package dev.doolemc.craftbook.book;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.compat.TravelersBackpackCompat;
import dev.doolemc.craftbook.network.CarriedPayload;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.voxelyn.api.inventory.PlayerSlots;
import net.voxelyn.api.transfer.ItemStorage;
import net.voxelyn.api.transfer.TransferLookups;

/** Finds the active list of the book a player carries. A book in which it is empty is passed over. */
public final class CarriedBooks {
    private static final int LOOK_EVERY_TICKS = 10;
    /** A pouch in a backpack is looked into, a bag in that pouch is not. */
    private static final int MAX_DEPTH = 2;
    private static final Map<ServerPlayer, ItemList> SENT = new WeakHashMap<>();
    private static final Set<String> REPORTED = new HashSet<>();

    private CarriedBooks() {
    }

    /** In the off hand first, then in the main hand, then anywhere else. Empty when there is no list. */
    public static ItemList inInventory(Inventory inventory) {
        ItemList held = list(inventory.getItem(Inventory.SLOT_OFFHAND));
        if (held.saved().isEmpty()) {
            held = list(inventory.getSelectedItem());
        }
        return held.saved().isEmpty() ? first(inventory) : held;
    }

    /**
     * Tells each player about a book the inventory does not show. Bags do not say when they change, so they are looked
     * through now and then, and only while there is no list in the inventory itself.
     */
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % LOOK_EVERY_TICKS != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ItemList found = inInventory(player.getInventory()).saved().isEmpty() ? elsewhere(player) : ItemList.EMPTY;
            if (!found.equals(SENT.put(player, found))) {
                CraftBook.platform().sendToPlayer(player, new CarriedPayload(found));
            }
        }
    }

    /** In a slot of another mod, or in a bag that is carried or worn. Empty when there is no list. */
    public static ItemList elsewhere(ServerPlayer player) {
        List<ItemStack> worn = worn(player);
        ItemList found = first(worn);
        if (found.saved().isEmpty()) {
            found = inBags(worn, MAX_DEPTH);
        }
        return found.saved().isEmpty() ? inBags(player.getInventory(), MAX_DEPTH) : found;
    }

    private static ItemList list(ItemStack stack) {
        return stack.is(ModContent.book()) ? stack.getOrDefault(ModContent.contents(), BookContents.EMPTY).list() : ItemList.EMPTY;
    }

    private static ItemList first(Iterable<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            ItemList found = list(stack);
            if (!found.saved().isEmpty()) {
                return found;
            }
        }
        return ItemList.EMPTY;
    }

    private static ItemList inBags(Iterable<ItemStack> bags, int depth) {
        for (ItemStack bag : bags) {
            List<ItemStack> inside = bag.isEmpty() ? List.of() : inside(bag);
            ItemList found = first(inside);
            if (found.saved().isEmpty() && depth > 1) {
                found = inBags(inside, depth - 1);
            }
            if (!found.saved().isEmpty()) {
                return found;
            }
        }
        return ItemList.EMPTY;
    }

    private static List<ItemStack> inside(ItemStack bag) {
        List<ItemStack> inside = new ArrayList<>();
        // Backpacks often keep their items the way shulker boxes do, but under a name of their own.
        for (TypedDataComponent<?> component : bag.getComponents()) {
            if (component.value() instanceof ItemContainerContents contents) {
                contents.nonEmptyItemCopyStream().forEach(inside::add);
            } else if (component.value() instanceof BundleContents contents) {
                contents.itemCopies().forEach(inside::add);
            }
        }
        inside.addAll(ask(bag.getItem().toString(), () -> shown(bag)));
        return inside;
    }

    /** What the mod of the bag lets other mods see. */
    private static List<ItemStack> shown(ItemStack bag) {
        ItemStorage storage = TransferLookups.ITEM_ITEM_STORAGE.find(bag);
        return storage == null ? List.of() : IntStream.range(0, storage.size()).mapToObj(storage::get).toList();
    }

    private static List<ItemStack> worn(ServerPlayer player) {
        List<ItemStack> worn = new ArrayList<>(ask("worn items", () -> slots(player)));
        if (CraftBook.platform().isLoaded(TravelersBackpackCompat.MOD_ID)) {
            worn.addAll(ask(TravelersBackpackCompat.MOD_ID, () -> TravelersBackpackCompat.worn(player)));
        }
        return worn;
    }

    /** The slots that Voxelyn gives players for the mods that ask for them. */
    private static List<ItemStack> slots(ServerPlayer player) {
        return PlayerSlots.types().stream().flatMap(type -> PlayerSlots.get(player, type).stream()).toList();
    }

    /** A fault in another mod costs the player this list and not the game. */
    private static List<ItemStack> ask(String what, Supplier<List<ItemStack>> mod) {
        try {
            return mod.get();
        } catch (RuntimeException | LinkageError | StackOverflowError e) {
            if (REPORTED.add(what)) {
                CraftBook.LOGGER.warn("Could not look for a book in {}: {}", what, e.toString());
            }
            return List.of();
        }
    }
}
