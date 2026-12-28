package dev.doolemc.craftbook.fabric.gametest;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.client.SettingsScreen;
import dev.doolemc.craftbook.gametest.client.ClientDrive;
import dev.doolemc.craftbook.network.EditPayload;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;

public final class FabricClientDrive implements ClientModInitializer, ClientDrive.Loader {
    @Override
    public void onInitializeClient() {
        FabricModPlaces.add();
        Runnable tick = ClientDrive.start(this, () -> ClientPlayNetworking.canSend(EditPayload.TYPE));
        if (tick != null) {
            ClientTickEvents.END_CLIENT_TICK.register(client -> tick.run());
        }
    }

    @Override
    public String name() {
        return "fabric";
    }

    @Override
    public boolean isLoaded(String mod) {
        return FabricLoader.getInstance().isModLoaded(mod);
    }

    /** The way Mod Menu opens it when that is there: -Pmodmenu */
    @Override
    public Screen settings() {
        if (!isLoaded("modmenu")) {
            return new SettingsScreen(null);
        }
        try {
            return (Screen) Class.forName("com.terraformersmc.modmenu.ModMenu").getMethod("getConfigScreen", String.class, Screen.class)
                    .invoke(null, CraftBook.MOD_ID, null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The jar for players runs with the names of Fabric instead of those of the game. */
    @Override
    public String mouseMethod(String name, String descriptor) {
        String known = Map.of("onScroll", "method_1598", "onMove", "method_1600", "onPress", "method_1601").get(name);
        return FabricLoader.getInstance().getMappingResolver().mapMethodName("intermediary", "net.minecraft.class_312", known, descriptor);
    }
}
