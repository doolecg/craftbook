package dev.craftbook.neoforge;

import dev.craftbook.CraftBook;
import dev.craftbook.ModContent;
import dev.craftbook.book.CarriedBooks;
import dev.craftbook.network.CarriedPayload;
import dev.craftbook.network.EditPayload;
import dev.craftbook.network.RecipesPayload;
import dev.craftbook.recipe.RecipePieces;
import dev.craftbook.server.BookEdits;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(CraftBook.MOD_ID)
public final class CraftBookNeoForge {
    public CraftBookNeoForge(IEventBus modBus) {
        CraftBook.init(new NeoForgePlatform());
        modBus.addListener(RegisterEvent.class, event -> {
            event.register(Registries.ITEM, ModContent.BOOK_ID, ModContent::createBook);
            event.register(Registries.DATA_COMPONENT_TYPE, ModContent.CONTENTS_ID, ModContent::createContents);
            event.register(Registries.MENU, ModContent.LECTERN_ID, ModContent::createLecternMenu);
        });
        // Optional, so that a player with the mod can join a server without it.
        modBus.addListener(RegisterPayloadHandlersEvent.class, event -> event.registrar("2").optional()
                .playToClient(RecipesPayload.TYPE, RecipesPayload.CODEC)
                .playToClient(CarriedPayload.TYPE, CarriedPayload.CODEC)
                .playToServer(EditPayload.TYPE, EditPayload.CODEC,
                        (edit, context) -> BookEdits.apply((ServerPlayer) context.player(), edit)));
        modBus.addListener(BuildCreativeModeTabContentsEvent.class, event -> {
            if (event.getTabKey().equals(ModContent.TAB)) {
                event.insertAfter(Items.WRITABLE_BOOK.getDefaultInstance(), ModContent.book().getDefaultInstance(),
                        CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            }
        });
        NeoForge.EVENT_BUS.addListener(OnDatapackSyncEvent.class, event ->
                RecipePieces.send(event.getPlayerList().getServer(), event.getRelevantPlayers().toList()));
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, event -> RecipePieces.clear());
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, event -> CarriedBooks.tick(event.getServer()));
    }
}
