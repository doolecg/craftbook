package dev.doolemc.craftbook.fabric;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.book.CarriedBooks;
import dev.doolemc.craftbook.network.CarriedPayload;
import dev.doolemc.craftbook.network.EditPayload;
import dev.doolemc.craftbook.network.RecipesPayload;
import dev.doolemc.craftbook.recipe.RecipePieces;
import dev.doolemc.craftbook.server.BookEdits;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;

public final class CraftBookFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        CraftBook.init(new FabricPlatform());
        Registry.register(BuiltInRegistries.ITEM, ModContent.BOOK_ID, ModContent.createBook());
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, ModContent.CONTENTS_ID, ModContent.createContents());
        Registry.register(BuiltInRegistries.MENU, ModContent.LECTERN_ID, ModContent.createLecternMenu());
        if (CraftBook.keepsOldIds()) {
            BuiltInRegistries.ITEM.addAlias(CraftBook.oldId("craftbook"), ModContent.BOOK_ID);
            BuiltInRegistries.DATA_COMPONENT_TYPE.addAlias(CraftBook.oldId("contents"), ModContent.CONTENTS_ID);
        }
        PayloadTypeRegistry.serverboundPlay().register(EditPayload.TYPE, EditPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(EditPayload.TYPE, (edit, context) -> BookEdits.apply(context.player(), edit));
        CreativeModeTabEvents.modifyOutputEvent(ModContent.TAB)
                .register(output -> output.insertAfter(Items.WRITABLE_BOOK, ModContent.book()));
        PayloadTypeRegistry.clientboundPlay().register(RecipesPayload.TYPE, RecipesPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(CarriedPayload.TYPE, CarriedPayload.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(CarriedBooks::tick);
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS
                .register((player, joined) -> RecipePieces.send(player.level().getServer(), List.of(player)));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> RecipePieces.clear());
    }
}
