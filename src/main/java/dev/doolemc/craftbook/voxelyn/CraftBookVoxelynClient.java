package dev.doolemc.craftbook.voxelyn;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.client.CraftBookClient;
import dev.doolemc.craftbook.client.Keys;
import dev.doolemc.craftbook.client.LecternBookScreen;
import dev.doolemc.craftbook.client.SettingsScreen;
import dev.doolemc.craftbook.network.CarriedPayload;
import dev.doolemc.craftbook.network.EditPayload;
import dev.doolemc.craftbook.network.RecipesPayload;
import dev.doolemc.craftbook.recipe.RecipeIndex;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.voxelyn.api.client.ClientContext;
import net.voxelyn.api.client.ClientEvents;
import net.voxelyn.api.client.ClientLifecycleEvents;
import net.voxelyn.api.client.ClientModInitializer;
import net.voxelyn.api.client.ClientNetwork;
import net.voxelyn.api.client.hud.HudPlacement;

public final class CraftBookVoxelynClient implements ClientModInitializer {
    @Override
    public void onInitializeClient(ClientContext context) {
        CraftBookClient.init(new CraftBookClient.Link() {
            @Override
            public boolean serverHasMod() {
                return context.network().canSend(EditPayload.TYPE);
            }

            @Override
            public void send(CustomPacketPayload payload) {
                ClientNetwork.sendToServer(payload);
            }
        });
        context.menuScreen(ModContent::lecternMenu, LecternBookScreen.CONSTRUCTOR);
        context.configScreen(SettingsScreen::new);
        context.keyMapping(Keys.create());
        context.hud().add(CraftBook.id("list"), HudPlacement.top(), (graphics, frame) -> CraftBookClient.drawHud(graphics));

        context.network().receivePlay(RecipesPayload.TYPE,
                (message, connection) -> RecipeIndex.accept(message, Minecraft.getInstance().player.registryAccess()));
        context.network().receivePlay(CarriedPayload.TYPE, (message, connection) -> CraftBookClient.accept(message));
        context.events().listen(ClientLifecycleEvents.LeaveWorld.class, event -> RecipeIndex.clear());
        context.events().listen(ClientEvents.TickEnd.class, event -> CraftBookClient.tick(event.minecraft()));
    }
}
