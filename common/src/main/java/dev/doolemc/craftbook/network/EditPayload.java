package dev.doolemc.craftbook.network;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.book.BookContents;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * To the server: the player changed the list in a book.
 *
 * @param slot where the book is in the player's inventory: 0 to 8, or 40 for the off hand
 */
public record EditPayload(int slot, BookContents contents) implements CustomPacketPayload {
    public static final Type<EditPayload> TYPE = new Type<>(CraftBook.id("edit"));
    private static final EditPayload UNREADABLE = new EditPayload(-1, BookContents.EMPTY);
    private static final StreamCodec<ByteBuf, EditPayload> FIELDS = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EditPayload::slot,
            BookContents.STREAM_CODEC, EditPayload::contents,
            EditPayload::new);
    /** Turns a message that cannot be read into one the server ignores. An error here would throw the player out. */
    public static final StreamCodec<ByteBuf, EditPayload> CODEC = StreamCodec.of(FIELDS::encode, EditPayload::read);

    private static EditPayload read(ByteBuf input) {
        EditPayload edit;
        try {
            edit = FIELDS.decode(input);
        } catch (RuntimeException e) {
            edit = UNREADABLE;
        }
        if (input.isReadable()) {
            input.skipBytes(input.readableBytes());
            return UNREADABLE;
        }
        return edit;
    }

    @Override
    public Type<EditPayload> type() {
        return TYPE;
    }
}
