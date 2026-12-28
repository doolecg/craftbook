package dev.doolemc.craftbook.neoforge;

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
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(value = CraftBook.MOD_ID, dist = Dist.CLIENT)
public final class CraftBookNeoForgeClient {
    public CraftBookNeoForgeClient(IEventBus modBus, ModContainer container) {
        IConfigScreenFactory settings = (mod, parent) -> new SettingsScreen(parent);
        container.registerExtensionPoint(IConfigScreenFactory.class, settings);
        CraftBookClient.init(new CraftBookClient.Link() {
            @Override
            public boolean serverHasMod() {
                var connection = Minecraft.getInstance().getConnection();
                return connection != null && connection.hasChannel(EditPayload.TYPE);
            }

            @Override
            public void send(CustomPacketPayload payload) {
                ClientPacketDistributor.sendToServer(payload);
            }
        });
        modBus.addListener(RegisterEvent.class, event ->
                event.register(ClientRegistries.MENU_SCREEN, ModContent.LECTERN_ID, () -> LecternBookScreen.CONSTRUCTOR));
        modBus.addListener(RegisterClientPayloadHandlersEvent.class, event -> {
            event.register(RecipesPayload.TYPE, (message, context) -> RecipeIndex.accept(message, context.player().registryAccess()));
            event.register(CarriedPayload.TYPE, (message, context) -> CraftBookClient.accept(message));
        });
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> {
            KeyMapping list = Keys.create(KeyMapping.Category::new);
            event.registerCategory(list.getCategory());
            event.register(list);
        });
        modBus.addListener(RegisterHudLayersEvent.class, event -> event.registerAboveAll(CraftBook.id("list"), CraftBookClient::drawHud));
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> RecipeIndex.clear());
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> CraftBookClient.tick(Minecraft.getInstance()));
    }
}
