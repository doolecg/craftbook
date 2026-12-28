package dev.craftbook.fabric;

import dev.craftbook.CraftBook;
import dev.craftbook.ModContent;
import dev.craftbook.network.EditPayload;
import dev.craftbook.server.BookEdits;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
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
        PayloadTypeRegistry.playC2S().register(EditPayload.TYPE, EditPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(EditPayload.TYPE, (edit, context) -> BookEdits.apply(context.player(), edit));
        ItemGroupEvents.modifyEntriesEvent(ModContent.TAB)
                .register(output -> output.addAfter(Items.WRITABLE_BOOK, ModContent.book()));
    }
}
