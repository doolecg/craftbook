package dev.doolemc.craftbook;

import java.nio.file.Path;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** What the mod needs from the loader outside its entry points. */
public interface Platform {
    Path configDir();

    boolean isLoaded(String mod);

    /** Sends nothing to a player whose game does not know the message. */
    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);
}
