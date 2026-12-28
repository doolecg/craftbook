package dev.doolemc.craftbook.neoforge.gametest;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.gametest.client.ClientDrive;
import dev.doolemc.craftbook.network.EditPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = NeoForgeGameTests.MOD_ID, dist = Dist.CLIENT)
public final class NeoForgeClientDrive implements ClientDrive.Loader {
    public NeoForgeClientDrive() {
        NeoForgeModPlaces.add();
        Runnable tick = ClientDrive.start(this, () -> Minecraft.getInstance().getConnection().hasChannel(EditPayload.TYPE));
        if (tick != null) {
            NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> tick.run());
        }
    }

    @Override
    public String name() {
        return "neoforge";
    }

    @Override
    public boolean isLoaded(String mod) {
        return ModList.get().isLoaded(mod);
    }

    @Override
    public Screen settings() {
        var container = ModList.get().getModContainerById(CraftBook.MOD_ID).orElseThrow();
        return container.getCustomExtension(IConfigScreenFactory.class).orElseThrow().createScreen(container, null);
    }

    @Override
    public String mouseMethod(String name, String descriptor) {
        return name;
    }
}
