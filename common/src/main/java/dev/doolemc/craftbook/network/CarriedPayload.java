package dev.doolemc.craftbook.network;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.book.ItemList;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * To the client: the list of a book in a bag or in a slot of another mod, which the client may not be able to see.
 *
 * @param list empty when there is none
 */
public record CarriedPayload(ItemList list) implements CustomPacketPayload {
    public static final Type<CarriedPayload> TYPE = new Type<>(CraftBook.id("carried"));
    public static final StreamCodec<ByteBuf, CarriedPayload> CODEC = ItemList.STREAM_CODEC.map(CarriedPayload::new, CarriedPayload::list);

    @Override
    public Type<CarriedPayload> type() {
        return TYPE;
    }
}
