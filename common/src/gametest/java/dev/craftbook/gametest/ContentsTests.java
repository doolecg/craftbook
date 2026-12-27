package dev.craftbook.gametest;

import static dev.craftbook.gametest.TestSupport.equal;
import static dev.craftbook.gametest.TestSupport.ref;
import static dev.craftbook.gametest.TestSupport.sample;
import static dev.craftbook.gametest.TestSupport.sameStack;
import static dev.craftbook.gametest.TestSupport.saved;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.craftbook.CraftBook;
import dev.craftbook.ModContent;
import dev.craftbook.book.BookContents;
import dev.craftbook.network.EditPayload;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.HashOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

/** What a book stores, and that nothing of it is lost. */
final class ContentsTests {
    private static final int GAME_LIMIT = 32767;
    private static final int LONG_ID = 80;

    private ContentsTests() {
    }

    private static Tag save(BookContents contents) {
        return BookContents.CODEC.encodeStart(NbtOps.INSTANCE, contents).getOrThrow();
    }

    private static BookContents load(Tag tag) {
        return BookContents.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }

    private static CompoundTag parse(String data) {
        try {
            return TagParser.parseCompoundFully(data);
        } catch (CommandSyntaxException e) {
            throw new IllegalArgumentException(data, e);
        }
    }

    private static BookContents throughNetwork(BookContents contents) {
        ByteBuf buffer = Unpooled.buffer();
        BookContents.STREAM_CODEC.encode(buffer, contents);
        return BookContents.STREAM_CODEC.decode(buffer);
    }

    /** An id of exactly the length that is asked for. */
    private static String longId(String start, int number) {
        String end = start + number;
        return "longmodname:" + "x".repeat(LONG_ID - "longmodname:".length() - end.length()) + end;
    }

    private static BookContents largest() {
        List<BookContents.Saved> saved = new ArrayList<>();
        List<BookContents.Opened> opened = new ArrayList<>();
        for (int i = 0; i < BookContents.MAX_SAVED; i++) {
            saved.add(new BookContents.Saved(Identifier.parse(longId("item", i)), CustomData.EMPTY, BookContents.MAX_AMOUNT,
                    ref(longId("saved", i))));
        }
        for (int i = 0; i < BookContents.MAX_OPENED; i++) {
            opened.add(new BookContents.Opened(String.format("%016x", i), ref(longId("opened", i))));
        }
        return new BookContents(BookContents.VERSION, saved, opened);
    }

    static void addTo(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("round_trip", helper -> {
            var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
            ItemStack book = new ItemStack(ModContent.book());
            book.set(ModContent.contents(), sample());
            Tag tag = ItemStack.CODEC.encodeStart(ops, book).getOrThrow();
            ItemStack loaded = ItemStack.CODEC.parse(ops, tag).getOrThrow();
            sameStack(helper, loaded, book, "the loaded book");
            equal(helper, loaded.get(ModContent.contents()), sample(), "the list");
            equal(helper, throughNetwork(sample()), sample(), "the list sent");
            // The game compares items of the two sides by a hash made with this codec.
            helper.assertTrue(BookContents.CODEC.encodeStart(HashOps.CRC32C_INSTANCE, sample()).isSuccess(), "no hash");
            helper.succeed();
        });
        tests.put("unknown_item_survives", helper -> {
            CompoundTag data = parse("""
                    {version:1,saved:[{id:"gonemod:widget",components:{"gonemod:charge":{level:7b,tiers:[1L,2L]}},amount:5,
                    recipe:{recipe:"gonemod:widget_from_gears",display:1}},
                    {id:"minecraft:piston",amount:16,recipe:{recipe:"gonemod:cheap_piston"}}],
                    opened:[{ingredient:"0123456789abcdef",recipe:{recipe:"gonemod:gear"}}]}""");
            BookContents contents = load(data);
            equal(helper, save(contents), data, "the data saved again");
            equal(helper, save(throughNetwork(contents)), data, "the data sent and saved again");
            ByteBuf buffer = Unpooled.buffer();
            EditPayload.CODEC.encode(buffer, new EditPayload(0, contents));
            equal(helper, save(EditPayload.CODEC.decode(buffer).contents()), data, "the data edited and saved again");
            var registries = helper.getLevel().registryAccess();
            equal(helper, contents.saved().get(0).unknownId(), Identifier.parse("gonemod:widget"), "the missing id");
            helper.assertTrue(contents.saved().get(0).stack(registries).isEmpty(), "a missing item has a stack");
            helper.assertTrue(contents.saved().get(1).unknownId() == null, "the piston is missing");
            helper.assertTrue(contents.saved().get(1).stack(registries).is(Items.PISTON), "the piston has no stack");
            helper.succeed();
        });
        tests.put("item_data_is_kept", helper -> {
            var registries = helper.getLevel().registryAccess();
            ItemStack named = new ItemStack(Items.DIAMOND_SWORD);
            named.set(DataComponents.CUSTOM_NAME, Component.literal("Sting"));
            var row = BookContents.Saved.of(named, 3, ref("minecraft:diamond_sword"), registries);
            BookContents contents = load(save(BookContents.EMPTY.withSaved(row)));
            sameStack(helper, contents.saved().getFirst().stack(registries), named, "the item");
            equal(helper, contents.withSaved(saved("minecraft:diamond_sword", 1)).saved().size(), 2,
                    "rows with a named and a plain sword");
            helper.succeed();
        });
        tests.put("newer_version_is_kept", helper -> {
            CompoundTag readable = parse("""
                    {version:2,colour:"red",saved:[{id:"minecraft:piston",amount:16,note:"door",
                    recipe:{recipe:"minecraft:piston",display:0}}],opened:[]}""");
            CompoundTag strange = parse("{version:3,saved:{piston:16}}");
            for (CompoundTag data : List.of(readable, strange)) {
                BookContents contents = load(data);
                equal(helper, save(contents), data, "the data saved again");
                equal(helper, save(throughNetwork(contents)), data, "the data sent and saved again");
                equal(helper, contents.withSaved(saved("minecraft:lectern", 1)), contents, "a newer list that was added to");
                equal(helper, contents.withAmount(0, 0), contents, "a newer list that was cut");
                helper.assertFalse(contents.valid(), "a newer list may be sent as an edit");
            }
            equal(helper, load(readable).saved().size(), 1, "rows that can still be read");
            helper.succeed();
        });
        tests.put("largest_fits", helper -> {
            BookContents largest = largest();
            ByteBuf buffer = Unpooled.buffer();
            EditPayload.CODEC.encode(buffer, new EditPayload(40, largest));
            CraftBook.LOGGER.info("The largest book with ids of {} characters takes {} bytes", LONG_ID, buffer.readableBytes());
            helper.assertTrue(buffer.readableBytes() < GAME_LIMIT, "the largest book takes " + buffer.readableBytes() + " bytes");
            helper.assertTrue(largest.valid(), "the largest book is refused");

            // Item data has no limit of its own, so the size as a whole must have one.
            CompoundTag big = new CompoundTag();
            big.putString("minecraft:item_name", "x".repeat(GAME_LIMIT));
            var heavy = new BookContents.Saved(Identifier.parse("minecraft:stick"), CustomData.of(big), 1, ref("minecraft:stick"));
            helper.assertFalse(new BookContents(BookContents.VERSION, List.of(heavy), List.of()).valid(), "a huge item is accepted");
            equal(helper, sample().withSaved(heavy), sample(), "the list after adding a huge item");
            helper.succeed();
        });
        tests.put("limits", helper -> {
            BookContents largest = largest();
            var many = new ArrayList<>(largest.saved());
            many.add(saved("minecraft:piston", 1));
            var deep = new ArrayList<>(largest.opened());
            deep.add(new BookContents.Opened("ffffffffffffffff", ref("minecraft:piston")));
            helper.assertFalse(new BookContents(BookContents.VERSION, many, List.of()).valid(), "101 items are accepted");
            helper.assertFalse(new BookContents(BookContents.VERSION, List.of(), deep).valid(), "129 opened parts are accepted");
            for (int amount : new int[] {-1, 0, 100_000}) {
                helper.assertFalse(new BookContents(BookContents.VERSION, List.of(saved("minecraft:piston", amount)), List.of()).valid(),
                        "an amount of " + amount + " is accepted");
            }
            equal(helper, largest.withSaved(saved("minecraft:piston", 1)), largest, "a full list that was added to");
            equal(helper, largest.open("ffffffffffffffff", ref("minecraft:piston")), largest, "a list with a 129th opened part");

            BookContents one = BookContents.EMPTY.withSaved(saved("minecraft:piston", 99_990));
            equal(helper, one.withSaved(saved("minecraft:piston", 20)).saved().getFirst().amount(), 99_999, "the amount after adding");
            equal(helper, one.withSaved(saved("minecraft:piston", Integer.MAX_VALUE)).saved().getFirst().amount(), 99_999,
                    "the amount after adding far too many");
            equal(helper, one.withSaved(saved("minecraft:piston", -5)), one, "a list after adding less than nothing");
            equal(helper, one.withAmount(0, 100_000).saved().getFirst().amount(), 99_999, "the amount that was set");
            equal(helper, one.withAmount(0, 0), BookContents.EMPTY, "the list without its only row");
            equal(helper, one.withAmount(1, 5), one, "a list with an amount for a row it does not have");
            equal(helper, BookContents.EMPTY.withSaved(saved("minecraft:lectern", 100_000)).saved().getFirst().amount(), 99_999,
                    "the amount of a new row");
            helper.succeed();
        });
        tests.put("same_item_adds", helper -> {
            BookContents contents = BookContents.EMPTY.withSaved(saved("minecraft:piston", 16)).withSaved(saved("minecraft:piston", 4));
            equal(helper, contents.saved(), List.of(saved("minecraft:piston", 20)), "the rows");
            helper.succeed();
        });
        tests.put("open_replaces_and_close_removes", helper -> {
            BookContents contents = BookContents.EMPTY.open("a", ref("minecraft:one")).open("b", ref("minecraft:two"))
                    .open("a", ref("minecraft:three"));
            equal(helper, contents.opened(), List.of(new BookContents.Opened("a", ref("minecraft:three")),
                    new BookContents.Opened("b", ref("minecraft:two"))), "the opened parts");
            equal(helper, contents.close("a").opened(), List.of(new BookContents.Opened("b", ref("minecraft:two"))), "the parts left");
            equal(helper, contents.close("c"), contents, "the list after closing what is not open");
            helper.succeed();
        });
    }
}
