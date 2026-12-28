package dev.doolemc.craftbook.recipe;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.book.RecipeRef;
import dev.doolemc.craftbook.network.RecipesPayload;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.VarInt;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import org.jspecify.annotations.Nullable;

/** Cuts the recipes into messages and reads them again. Every recipe has its length in front, so a broken one can be skipped. */
public final class RecipePieces {
    public static final int MAX_BYTES = 256 * 1024;
    /** The four numbers of {@link RecipesPayload} at their longest. */
    private static final int HEADER = 4 * 5;
    private static int batches;
    private static @Nullable RecipeManager cutFrom;
    private static @Nullable RecipeManager seen;
    private static List<RecipesPayload> ready = List.of();

    private RecipePieces() {
    }

    /**
     * Sends all recipes a moment later, when the game has sent its own data. The client cannot read a recipe with a tag
     * it does not know yet.
     */
    public static void send(MinecraftServer server, List<ServerPlayer> players) {
        server.schedule(server.wrapRunnable(() -> {
            for (RecipesPayload piece : of(server)) {
                players.forEach(player -> CraftBook.platform().sendToPlayer(player, piece));
            }
        }));
    }

    /**
     * To be called every tick. Voxelyn does not say when a reload is done, but the recipe manager is another one then,
     * and the players already have the new tags.
     */
    public static void sendAfterReload(MinecraftServer server) {
        RecipeManager now = server.getRecipeManager();
        if (seen != null && seen != now) {
            send(server, List.copyOf(server.getPlayerList().getPlayers()));
        }
        seen = now;
    }

    /** The recipes of this server. A reload makes a new recipe manager, so that is how an old set is noticed. */
    public static List<RecipesPayload> of(MinecraftServer server) {
        if (cutFrom != server.getRecipeManager()) {
            ready = cut(RecipeSource.all(server), server.registryAccess());
            cutFrom = server.getRecipeManager();
        }
        return ready;
    }

    public static void clear() {
        cutFrom = null;
        seen = null;
        ready = List.of();
    }

    public static List<RecipesPayload> cut(List<RecipeEntry> entries, RegistryAccess registries) {
        List<byte[]> pieces = new ArrayList<>();
        Set<Identifier> broken = new HashSet<>();
        var piece = Unpooled.buffer();
        var one = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        for (RecipeEntry entry : entries) {
            one.clear();
            try {
                RecipeRef.STREAM_CODEC.encode(one, entry.ref());
                RecipeDisplay.STREAM_CODEC.encode(one, entry.display());
            } catch (RuntimeException | LinkageError | StackOverflowError e) {
                if (broken.add(entry.ref().recipe())) {
                    CraftBook.LOGGER.warn("Left out recipe {}, it cannot be sent: {}", entry.ref().recipe(), e.toString());
                }
                continue;
            }
            int size = VarInt.getByteSize(one.readableBytes()) + one.readableBytes();
            if (size > MAX_BYTES - HEADER) {
                CraftBook.LOGGER.warn("Left out recipe {}, it is too large to send: {} bytes", entry.ref().recipe(), size);
                continue;
            }
            if (piece.readableBytes() + size > MAX_BYTES - HEADER) {
                pieces.add(ByteBufUtil.getBytes(piece));
                piece.clear();
            }
            VarInt.write(piece, one.readableBytes());
            piece.writeBytes(one);
        }
        // Sent even when empty, so that a client drops the recipes from before a reload.
        pieces.add(ByteBufUtil.getBytes(piece));

        int batch = ++batches;
        List<RecipesPayload> payloads = new ArrayList<>();
        for (byte[] data : pieces) {
            payloads.add(new RecipesPayload(batch, payloads.size(), pieces.size(), data));
        }
        return List.copyOf(payloads);
    }

    static List<RecipeEntry> read(RecipesPayload payload, RegistryAccess registries) {
        List<RecipeEntry> entries = new ArrayList<>();
        var data = Unpooled.wrappedBuffer(payload.data());
        while (data.isReadable()) {
            var one = new RegistryFriendlyByteBuf(data.readSlice(VarInt.read(data)), registries);
            RecipeRef ref = RecipeRef.STREAM_CODEC.decode(one);
            try {
                entries.add(new RecipeEntry(ref, RecipeDisplay.STREAM_CODEC.decode(one)));
            } catch (RuntimeException | LinkageError | StackOverflowError e) {
                CraftBook.LOGGER.warn("Left out recipe {}, it cannot be received: {}", ref.recipe(), e.toString());
            }
        }
        return entries;
    }
}
