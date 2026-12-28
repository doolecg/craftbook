package dev.doolemc.craftbook.neoforge.gametest;

import com.tiviacz.travelersbackpack.capability.AttachmentUtils;
import dev.doolemc.craftbook.gametest.OtherModPlaces;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.EntityCapability;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

final class NeoForgeModPlaces {
    private static final EntityCapability<IItemHandler, Void> CURIOS =
            EntityCapability.createVoid(ResourceLocation.fromNamespaceAndPath("curios", "item_handler"), IItemHandler.class);

    private NeoForgeModPlaces() {
    }

    static void add() {
        boolean backpacks = ModList.get().isLoaded("sophisticatedbackpacks");
        boolean curios = ModList.get().isLoaded("curios");
        if (backpacks) {
            OtherModPlaces.ALL.put("sophisticatedbackpacks_carried",
                    (player, book) -> player.getInventory().setItem(20, sophisticated(book)));
        }
        if (ModList.get().isLoaded("travelersbackpack")) {
            OtherModPlaces.ALL.put("travelersbackpack_carried",
                    (player, book) -> player.getInventory().setItem(20, with(OtherModPlaces.item("travelersbackpack:standard"), book)));
            // With Curios it is worn in a slot of that mod.
            if (!curios) {
                OtherModPlaces.ALL.put("travelersbackpack_worn",
                        (player, book) -> AttachmentUtils.equipBackpack(player, with(OtherModPlaces.item("travelersbackpack:standard"), book)));
            }
        }
        if (curios) {
            if (backpacks) {
                OtherModPlaces.ALL.put("curios_back", (player, book) -> put(player.getCapability(CURIOS), sophisticated(book)));
            }
            OtherModPlaces.ALL.put("curios_charm", (player, book) -> put(player.getCapability(CURIOS), book));
        }
    }

    private static ItemStack sophisticated(ItemStack book) {
        ItemStack bag = OtherModPlaces.item("sophisticatedbackpacks:backpack");
        try {
            // The first time it is opened, the backpack gets the number its items are kept under.
            Class<?> wrapper = Class.forName("net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper");
            Object opened = wrapper.getMethod("fromStack", ItemStack.class).invoke(null, bag);
            opened.getClass().getMethod("getInventoryHandler").invoke(opened);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        return with(bag, book);
    }

    private static ItemStack with(ItemStack bag, ItemStack book) {
        put(bag.getCapability(Capabilities.ItemHandler.ITEM), book);
        return bag;
    }

    private static void put(IItemHandler handler, ItemStack book) {
        if (!ItemHandlerHelper.insertItem(handler, book, false).isEmpty()) {
            throw new AssertionError("the book does not go into " + handler);
        }
    }
}
