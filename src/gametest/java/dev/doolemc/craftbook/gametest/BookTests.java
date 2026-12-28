package dev.doolemc.craftbook.gametest;

import static dev.doolemc.craftbook.gametest.TestSupport.done;
import static dev.doolemc.craftbook.gametest.TestSupport.equal;
import static dev.doolemc.craftbook.gametest.TestSupport.player;
import static dev.doolemc.craftbook.gametest.TestSupport.sameStack;
import static dev.doolemc.craftbook.gametest.TestSupport.sample;
import static dev.doolemc.craftbook.gametest.TestSupport.saved;

import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.book.BookContents;
import dev.doolemc.craftbook.book.ItemList;
import dev.doolemc.craftbook.lectern.LecternBookMenu;
import dev.doolemc.craftbook.network.EditPayload;
import dev.doolemc.craftbook.server.BookEdits;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.LecternMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.phys.AABB;

/** Changing the book from a client, and the book on a lectern. */
final class BookTests {
    private static final BlockPos LECTERN = new BlockPos(5, 1, 5);
    private static final BlockPos STAND = new BlockPos(5, 1, 3);

    private BookTests() {
    }

    private static ItemStack book(BookContents contents) {
        ItemStack book = new ItemStack(ModContent.book());
        book.set(ModContent.contents(), contents);
        return book;
    }

    private static LecternBlockEntity lectern(GameTestHelper helper) {
        return helper.getBlockEntity(LECTERN, LecternBlockEntity.class);
    }

    /** A player who has just put the item on a new lectern. */
    private static ServerPlayer placed(GameTestHelper helper, ItemStack item) {
        helper.setBlock(LECTERN, Blocks.LECTERN);
        ServerPlayer player = player(helper, STAND, GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        helper.useBlock(LECTERN, player);
        return player;
    }

    private static int signal(GameTestHelper helper) {
        return helper.getBlockState(LECTERN).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(LECTERN), Direction.NORTH);
    }

    private static List<ItemStack> onGround(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(LECTERN)).inflate(4)).stream()
                .map(ItemEntity::getItem).toList();
    }

    private static List<ItemStack> bag(ServerPlayer player) {
        Inventory bag = player.getInventory();
        return IntStream.range(0, bag.getContainerSize()).mapToObj(slot -> bag.getItem(slot).copy()).toList();
    }

    private static void refused(GameTestHelper helper, ServerPlayer player, int slot, BookContents contents, String what) {
        List<ItemStack> before = bag(player);
        helper.assertFalse(BookEdits.apply(player, new EditPayload(slot, contents)), what + " is accepted");
        List<ItemStack> after = bag(player);
        for (int i = 0; i < before.size(); i++) {
            sameStack(helper, after.get(i), before.get(i), "slot " + i + " after " + what);
        }
    }

    private static BookContents with(BookContents.Saved... saved) {
        return BookContents.of(new ItemList(1, "", List.of(saved), List.of()));
    }

    static void addTo(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("edit_changes_the_book", helper -> {
            ServerPlayer player = player(helper, STAND, GameType.SURVIVAL);
            for (int slot : new int[] {0, 8, 40}) {
                player.getInventory().setItem(slot, new ItemStack(ModContent.book()));
                helper.assertTrue(BookEdits.apply(player, new EditPayload(slot, sample())), "slot " + slot + " is refused");
                sameStack(helper, player.getInventory().getItem(slot), book(sample()), "slot " + slot);
            }
            done(helper, player);
        });
        tests.put("edit_is_refused", helper -> {
            ServerPlayer player = player(helper, STAND, GameType.SURVIVAL);
            Inventory bag = player.getInventory();
            bag.setItem(0, book(sample()));
            bag.setItem(1, new ItemStack(Items.DIRT, 5));
            bag.setItem(12, book(sample()));
            var newer = new CompoundTag();
            newer.putInt("version", BookContents.VERSION + 1);
            bag.setItem(3, book(new BookContents(BookContents.VERSION + 1, List.of(), 0, CustomData.of(newer))));

            BookContents fine = with(saved("minecraft:piston", 1));
            refused(helper, player, 1, fine, "a slot with dirt");
            refused(helper, player, 2, fine, "an empty slot");
            refused(helper, player, 12, fine, "slot 12");
            for (int slot : new int[] {-1, 9, 36, 39, 41, 1000, Integer.MAX_VALUE, Integer.MIN_VALUE}) {
                refused(helper, player, slot, fine, "slot " + slot);
            }
            refused(helper, player, 3, fine, "a book of a newer version");
            refused(helper, player, 0, with(IntStream.range(0, 101).mapToObj(i -> saved("some:item" + i, 1))
                    .toArray(BookContents.Saved[]::new)), "a list of 101 items");
            refused(helper, player, 0, with(saved("minecraft:piston", 100_000)), "an amount of 100000");
            refused(helper, player, 0, with(saved("minecraft:piston", 0)), "an amount of 0");
            refused(helper, player, 0, with(saved("minecraft:piston", 1), saved("minecraft:piston", 2)), "a row that is there twice");
            refused(helper, player, 0, new BookContents(BookContents.VERSION + 1, List.of(), 0, CustomData.EMPTY), "a newer version");
            done(helper, player);
        });
        tests.put("broken_message_is_ignored", helper -> {
            ServerPlayer player = player(helper, STAND, GameType.SURVIVAL);
            player.getInventory().setItem(0, book(sample()));
            ByteBuf whole = Unpooled.buffer();
            EditPayload.CODEC.encode(whole, new EditPayload(0, with(saved("minecraft:piston", 1))));
            List<ByteBuf> broken = new ArrayList<>(List.of(
                    Unpooled.wrappedBuffer(new byte[] {0, 1, -1, -1, -1, -1, 7}),
                    Unpooled.wrappedBuffer(new byte[] {0, 1, -1, -1, -1, -1, 15}),
                    whole.copy().writeByte(0)));
            for (int length = 0; length < whole.readableBytes(); length++) {
                broken.add(whole.copy(0, length));
            }
            for (ByteBuf message : broken) {
                EditPayload read = EditPayload.CODEC.decode(message);
                helper.assertFalse(message.isReadable(), "bytes are left over, which the game punishes with a disconnect");
                refused(helper, player, read.slot(), read.contents(), "a broken message");
            }
            done(helper, player);
        });
        tests.put("lectern_takes_and_returns", helper -> {
            ServerPlayer player = placed(helper, book(sample()));
            helper.assertTrue(player.getMainHandItem().isEmpty(), "the book is still in the hand");
            helper.assertBlockProperty(LECTERN, LecternBlock.HAS_BOOK, true);

            var registries = helper.getLevel().registryAccess();
            BlockPos pos = helper.absolutePos(LECTERN);
            CompoundTag data = lectern(helper).saveWithFullMetadata(registries);
            helper.getLevel().removeBlockEntity(pos);
            helper.getLevel().setBlockEntity(BlockEntity.loadStatic(pos, helper.getBlockState(LECTERN), data, registries));
            sameStack(helper, lectern(helper).getBook(), book(sample()), "the book on the loaded lectern");
            equal(helper, signal(helper), 15, "the comparator signal");

            helper.useBlock(LECTERN, player);
            helper.assertTrue(player.containerMenu instanceof LecternBookMenu, "opened " + player.containerMenu);
            LecternBookMenu menu = (LecternBookMenu) player.containerMenu;
            helper.assertTrue(menu.stillValid(player), "the menu closes at once");
            LecternBookMenu onClient = ModContent.lecternMenu().create(menu.containerId, player.getInventory());
            onClient.initializeContents(menu.getStateId(), menu.getItems(), ItemStack.EMPTY);
            sameStack(helper, onClient.getBook(), book(sample()), "the book the client sees");

            helper.assertFalse(menu.clickMenuButton(player, LecternMenu.BUTTON_NEXT_PAGE), "a page was turned");
            helper.assertTrue(menu.clickMenuButton(player, LecternMenu.BUTTON_TAKE_BOOK), "the book cannot be taken");
            helper.assertBlockProperty(LECTERN, LecternBlock.HAS_BOOK, false);
            equal(helper, signal(helper), 0, "the comparator signal without a book");
            helper.assertFalse(menu.stillValid(player), "the menu stays open without a book");
            helper.assertTrue(lectern(helper).getBook().isEmpty() && onGround(helper).isEmpty(), "there is a second book");
            equal(helper, player.getInventory().countItem(ModContent.book()), 1, "books in the bag");
            sameStack(helper, player.getMainHandItem(), book(sample()), "the book taken back");
            done(helper, player);
        });
        tests.put("lectern_broken_drops_it", helper -> {
            ServerPlayer player = placed(helper, book(sample()));
            helper.destroyBlock(LECTERN);
            List<ItemStack> dropped = onGround(helper);
            equal(helper, dropped.size(), 1, "items on the ground");
            sameStack(helper, dropped.getFirst(), book(sample()), "the dropped item");
            done(helper, player);
        });
        tests.put("lectern_still_takes_written_books", helper -> {
            ItemStack written = new ItemStack(Items.WRITTEN_BOOK);
            var pages = IntStream.range(0, 3).mapToObj(i -> Filterable.<Component>passThrough(Component.literal("page " + i))).toList();
            written.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Tale"), "someone", 0, pages, true));
            ServerPlayer player = placed(helper, written.copy());
            equal(helper, signal(helper), 1, "the signal on the first page");
            helper.useBlock(LECTERN, player);
            helper.assertTrue(player.containerMenu instanceof LecternMenu, "opened " + player.containerMenu);
            helper.assertTrue(player.containerMenu.clickMenuButton(player, LecternMenu.BUTTON_NEXT_PAGE), "the page does not turn");
            equal(helper, lectern(helper).getPage(), 1, "the page");
            equal(helper, signal(helper), 8, "the signal on the second page");
            helper.assertTrue(player.containerMenu.clickMenuButton(player, LecternMenu.BUTTON_TAKE_BOOK), "the book cannot be taken");
            sameStack(helper, player.getMainHandItem(), written, "the book taken back");
            done(helper, player);
        });
        tests.put("lectern_slot_cannot_be_clicked", helper -> {
            ServerPlayer player = placed(helper, book(sample()));
            helper.useBlock(LECTERN, player);
            for (ContainerInput input : List.of(ContainerInput.SWAP, ContainerInput.PICKUP, ContainerInput.THROW, ContainerInput.QUICK_MOVE)) {
                player.containerMenu.clicked(0, 0, input, player);
                helper.assertTrue(bag(player).stream().allMatch(ItemStack::isEmpty) && player.containerMenu.getCarried().isEmpty(),
                        input + " took the book");
                sameStack(helper, lectern(helper).getBook(), book(sample()), "the book on the lectern after " + input);
            }
            done(helper, player);
        });
        tests.put("no_build_no_take", helper -> {
            ServerPlayer player = placed(helper, book(sample()));
            player.setGameMode(GameType.ADVENTURE);
            helper.useBlock(LECTERN, player);
            helper.assertTrue(player.containerMenu instanceof LecternBookMenu, "the book cannot be read");
            helper.assertFalse(player.containerMenu.clickMenuButton(player, LecternMenu.BUTTON_TAKE_BOOK), "the book was taken");
            sameStack(helper, lectern(helper).getBook(), book(sample()), "the book on the lectern");
            equal(helper, player.getInventory().countItem(ModContent.book()), 0, "books in the bag");
            done(helper, player);
        });
    }
}
