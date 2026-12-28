package dev.doolemc.craftbook.gametest;

import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.book.CarriedBooks;
import dev.doolemc.craftbook.book.ItemList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.voxelyn.api.transfer.Transfer;
import net.voxelyn.api.transfer.TransferLookups;

/** Finding the book a player has on them. */
final class CarriedTests {
    /** Stands in for a bag of another mod that keeps its items in a way only that mod knows. */
    private static final Item OPEN_BAG = Items.BRICK;

    private CarriedTests() {
    }

    static void registerBag() {
        TransferLookups.ITEM_ITEM_STORAGE.registerForItem(() -> OPEN_BAG, (stack, lookup) ->
                Transfer.wrap(new SimpleContainer(ItemStack.EMPTY, TestSupport.book("minecraft:lever", 3))));
    }

    static void addTo(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("carried_off_hand_then_main_hand_then_the_rest", with((helper, player) -> {
            Inventory inventory = player.getInventory();
            inventory.setItem(20, TestSupport.book("minecraft:lever", 3));
            is(helper, CarriedBooks.inInventory(inventory), "minecraft:lever");
            inventory.setItem(inventory.getSelectedSlot(), TestSupport.book("minecraft:hopper", 3));
            is(helper, CarriedBooks.inInventory(inventory), "minecraft:hopper");
            inventory.setItem(Inventory.SLOT_OFFHAND, new ItemStack(ModContent.book()));
            is(helper, CarriedBooks.inInventory(inventory), "minecraft:hopper");
            inventory.setItem(Inventory.SLOT_OFFHAND, TestSupport.book("minecraft:piston", 3));
            is(helper, CarriedBooks.inInventory(inventory), "minecraft:piston");
        }));
        tests.put("carried_in_a_bag_and_in_a_bag_in_it", with((helper, player) -> {
            Inventory inventory = player.getInventory();
            helper.assertTrue(CarriedBooks.elsewhere(player).saved().isEmpty(), "a list out of nothing");
            ItemStack box = box(new ItemStack(Items.DIRT), new ItemStack(ModContent.book()), TestSupport.book("minecraft:lever", 3));
            inventory.setItem(20, box);
            helper.assertTrue(CarriedBooks.inInventory(inventory).saved().isEmpty(), "the box counts as the inventory");
            is(helper, CarriedBooks.elsewhere(player), "minecraft:lever");
            inventory.setItem(20, box(box));
            is(helper, CarriedBooks.elsewhere(player), "minecraft:lever");
            inventory.setItem(20, box(box(box)));
            helper.assertTrue(CarriedBooks.elsewhere(player).saved().isEmpty(), "looked too deep");
        }));
        tests.put("carried_in_a_bag_that_lets_others_look", with((helper, player) -> {
            player.getInventory().setItem(20, new ItemStack(OPEN_BAG));
            is(helper, CarriedBooks.elsewhere(player), "minecraft:lever");
            player.getInventory().setItem(20, box(new ItemStack(OPEN_BAG)));
            is(helper, CarriedBooks.elsewhere(player), "minecraft:lever");
        }));
    }

    private static Consumer<GameTestHelper> with(BiConsumer<GameTestHelper, ServerPlayer> test) {
        return helper -> {
            ServerPlayer player = TestSupport.player(helper, new BlockPos(1, 1, 1), GameType.SURVIVAL);
            player.getInventory().clearContent();
            test.accept(helper, player);
            TestSupport.done(helper, player);
        };
    }

    private static ItemStack box(ItemStack... items) {
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(items)));
        return box;
    }

    private static void is(GameTestHelper helper, ItemList found, String item) {
        TestSupport.equal(helper, found.saved().stream().map(row -> row.id().toString()).toList(), List.of(item), "the list");
    }
}
