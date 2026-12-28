package dev.doolemc.craftbook.fabric;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.client.CraftBookClient;
import dev.doolemc.craftbook.client.Keys;
import dev.doolemc.craftbook.client.LecternBookScreen;
import dev.doolemc.craftbook.network.CarriedPayload;
import dev.doolemc.craftbook.network.EditPayload;
import dev.doolemc.craftbook.network.RecipesPayload;
import dev.doolemc.craftbook.recipe.RecipeIndex;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.Registry;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class CraftBookFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CraftBookClient.init(new CraftBookClient.Link() {
            @Override
            public boolean serverHasMod() {
                return ClientPlayNetworking.canSend(EditPayload.TYPE);
            }

            @Override
            public void send(CustomPacketPayload payload) {
                ClientPlayNetworking.send(payload);
            }
        });
        MenuScreens.ScreenConstructor<?, ?> lectern = LecternBookScreen.CONSTRUCTOR;
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, ModContent.LECTERN_ID, lectern);
        ClientPlayNetworking.registerGlobalReceiver(RecipesPayload.TYPE,
                (message, context) -> RecipeIndex.accept(message, context.player().registryAccess()));
        ClientPlayNetworking.registerGlobalReceiver(CarriedPayload.TYPE, (message, context) -> CraftBookClient.accept(message));
        KeyMappingHelper.registerKeyMapping(Keys.create(KeyMapping.Category::register));
        // Not when the player leaves: that is noticed on the network thread, and the game drops what waits for the client thread then.
        ClientPlayConnectionEvents.INIT.register((connection, client) -> RecipeIndex.clear());
        ClientTickEvents.END_CLIENT_TICK.register(CraftBookClient::tick);
        HudElementRegistry.addLast(CraftBook.id("list"), graphics -> CraftBookClient.drawHud(graphics));
    }
}
