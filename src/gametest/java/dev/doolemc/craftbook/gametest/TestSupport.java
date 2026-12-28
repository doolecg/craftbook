package dev.doolemc.craftbook.gametest;

import com.mojang.authlib.GameProfile;
import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.book.BookContents;
import dev.doolemc.craftbook.book.ItemList;
import dev.doolemc.craftbook.book.RecipeRef;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;

/** What the tests of the stored list and of the lectern share. */
final class TestSupport {
    private TestSupport() {
    }

    static RecipeRef ref(String recipe) {
        return new RecipeRef(Identifier.parse(recipe), 0);
    }

    static BookContents.Saved saved(String item, int amount) {
        return new BookContents.Saved(Identifier.parse(item), CustomData.EMPTY, amount, ref(item));
    }

    /** A book with a list of this item. */
    static ItemStack book(String item, int amount) {
        ItemStack book = new ItemStack(ModContent.book());
        book.set(ModContent.contents(), BookContents.of(ItemList.EMPTY.withSaved(saved(item, amount))));
        return book;
    }

    /** Two saved items and one that is broken down. */
    static BookContents sample() {
        return BookContents.of(new ItemList(7, "Farm", List.of(), List.of()).withSaved(saved("minecraft:piston", 16))
                .withSaved(saved("minecraft:lectern", 2)).open("0123456789abcdef", ref("minecraft:oak_planks")));
    }

    /** A connected player, standing on the given spot. */
    static ServerPlayer player(GameTestHelper helper, BlockPos relative, GameType gameType) {
        var server = helper.getLevel().getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "doolemc_craftbook-test"), false);
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(gameType);
        BlockPos pos = helper.absolutePos(relative);
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        return player;
    }

    /** Players stay in the world after a test unless they are taken out. */
    static void done(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    static void equal(GameTestHelper helper, Object actual, Object expected, String what) {
        helper.assertTrue(expected.equals(actual), what + " should be " + expected + " but is " + actual);
    }

    static void sameStack(GameTestHelper helper, ItemStack actual, ItemStack expected, String what) {
        helper.assertTrue(ItemStack.matches(actual, expected), what + " should be " + expected + " but is " + actual);
    }
}
