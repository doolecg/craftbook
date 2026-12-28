package dev.doolemc.craftbook.neoforge.gametest;

import dev.doolemc.craftbook.gametest.OtherModPlaces;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.EntityCapability;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Adds the mods that are only on NeoForge to {@link OtherModPlaces}. */
final class NeoForgeModPlaces {
    private static final EntityCapability<ResourceHandler<ItemResource>, Void> CURIOS =
            EntityCapability.createVoid(Identifier.fromNamespaceAndPath("curios", "item_handler"), ResourceHandler.asClass());

    private NeoForgeModPlaces() {
    }

    static void add() {
        boolean backpacks = ModList.get().isLoaded("sophisticatedbackpacks");
        if (backpacks) {
            OtherModPlaces.ALL.putFirst("sophisticatedbackpacks_carried", (player, book) -> player.getInventory().setItem(20, backpack(book)));
        }
        if (ModList.get().isLoaded("curios")) {
            if (backpacks) {
                OtherModPlaces.ALL.put("curios_back", (player, book) -> put(player.getCapability(CURIOS), backpack(book)));
            }
            OtherModPlaces.ALL.put("curios_charm", (player, book) -> put(player.getCapability(CURIOS), book));
        }
    }

    private static ItemStack backpack(ItemStack book) {
        ItemStack backpack = OtherModPlaces.item("sophisticatedbackpacks:backpack");
        // The first time it is opened, the backpack gets the number its items are kept under.
        open(backpack);
        put(backpack.getCapability(Capabilities.Item.ITEM, ItemAccess.forStack(backpack)), book);
        return backpack;
    }

    private static void open(ItemStack backpack) {
        try {
            Class<?> wrapper = Class.forName("net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper");
            Object bag = wrapper.getMethod("fromStack", ItemStack.class).invoke(null, backpack);
            bag.getClass().getMethod("getInventoryHandler").invoke(bag);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void put(ResourceHandler<ItemResource> handler, ItemStack book) {
        try (Transaction transaction = Transaction.openRoot()) {
            if (handler.insert(ItemResource.of(book), 1, transaction) != 1) {
                throw new AssertionError("the book does not go into " + handler);
            }
            transaction.commit();
        }
    }
}
