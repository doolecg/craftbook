package dev.doolemc.craftbook.voxelyn;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.Platform;
import dev.doolemc.craftbook.book.CarriedBooks;
import dev.doolemc.craftbook.lectern.BookLectern;
import dev.doolemc.craftbook.network.CarriedPayload;
import dev.doolemc.craftbook.network.EditPayload;
import dev.doolemc.craftbook.network.RecipesPayload;
import dev.doolemc.craftbook.recipe.RecipePieces;
import dev.doolemc.craftbook.server.BookEdits;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.voxelyn.api.ModContext;
import net.voxelyn.api.ModInitializer;
import net.voxelyn.api.event.PlayerEvents;
import net.voxelyn.api.event.ServerEvents;

public final class CraftBookVoxelyn implements ModInitializer {
    @Override
    public void onInitialize(ModContext context) {
        CraftBook.init(platform(context));
        ModContent.register(context);
        BookLectern.register(context);
        context.content().creativeTabContents("minecraft:tools_and_utilities",
                (parameters, output) -> output.acceptAfter(Items.WRITABLE_BOOK, ModContent.book()));

        context.network().playToServer(EditPayload.TYPE, EditPayload.CODEC, (edit, player) -> BookEdits.apply(player, edit));
        context.network().playToClient(RecipesPayload.TYPE, RecipesPayload.CODEC);
        context.network().playToClient(CarriedPayload.TYPE, CarriedPayload.CODEC);

        context.events().listen(PlayerEvents.Joined.class, event -> RecipePieces.send(event.player().level().getServer(), List.of(event.player())));
        context.events().listen(ServerEvents.DataReloaded.class,
                event -> RecipePieces.send(event.server(), List.copyOf(event.server().getPlayerList().getPlayers())));
        context.events().listen(ServerEvents.TickEnd.class, event -> CarriedBooks.tick(event.server()));
        context.events().listen(ServerEvents.Stopping.class, event -> RecipePieces.clear());
    }

    private static Platform platform(ModContext context) {
        return new Platform() {
            @Override
            public Path configDir() {
                return context.configFolder();
            }

            @Override
            public boolean isLoaded(String mod) {
                return context.mods().isLoaded(mod);
            }

            @Override
            public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
                context.serverNetwork().send(player, payload);
            }
        };
    }
}
