package dev.doolemc.craftbook.network;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.recipe.RecipePieces;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * To the client: a part of all recipes. They stay bytes on the way, so they are written once for all players, and the
 * client reads them when its tags are up to date and with its own registries, in a game of its own as well.
 *
 * @param batch the same for all pieces that belong together
 * @param data made and read by {@link RecipePieces}, never changed
 */
public record RecipesPayload(int batch, int piece, int pieces, byte[] data) implements CustomPacketPayload {
    public static final Type<RecipesPayload> TYPE = new Type<>(CraftBook.id("recipes"));
    public static final StreamCodec<ByteBuf, RecipesPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RecipesPayload::batch,
            ByteBufCodecs.VAR_INT, RecipesPayload::piece,
            ByteBufCodecs.VAR_INT, RecipesPayload::pieces,
            ByteBufCodecs.byteArray(RecipePieces.MAX_BYTES), RecipesPayload::data,
            RecipesPayload::new);

    @Override
    public Type<RecipesPayload> type() {
        return TYPE;
    }
}
