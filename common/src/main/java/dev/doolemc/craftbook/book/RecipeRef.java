package dev.doolemc.craftbook.book;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.doolemc.craftbook.CraftBook;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * Names one way to make something. The game's own numbers for recipes change with every reload, so they cannot be saved.
 *
 * @param display which of the ways the recipe can be shown, nearly always 0
 */
public record RecipeRef(ResourceLocation recipe, int display) {
    /** For an item that is gathered and not made. A name and not nothing, so that older versions can read the book too. */
    public static final RecipeRef NONE = new RecipeRef(CraftBook.id("none"), 0);
    public static final Codec<RecipeRef> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("recipe").forGetter(RecipeRef::recipe),
            Codec.INT.optionalFieldOf("display", 0).forGetter(RecipeRef::display)
    ).apply(instance, RecipeRef::new));
    public static final StreamCodec<ByteBuf, RecipeRef> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, RecipeRef::recipe,
            ByteBufCodecs.VAR_INT, RecipeRef::display,
            RecipeRef::new);
}
