package dev.doolemc.craftbook.book;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.doolemc.craftbook.CraftBook;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jspecify.annotations.Nullable;

/**
 * The shopping lists in a book. Items are kept as plain ids and raw data, so a list outlives the mods it names.
 *
 * @param active the list that is followed on the screen
 * @param newer the whole data when a newer version of the mod wrote it, otherwise empty. Such a book is read as far as
 *              it can be and never changed, because what this version does not know would be lost.
 */
public record BookContents(int version, List<ItemList> lists, int active, CustomData newer) {
    public static final int VERSION = 2;
    /** Version 1 had a single list, without a name. */
    private static final int ONE_LIST = 1;
    public static final int MAX_LISTS = 7;
    public static final int MAX_AMOUNT = 99_999;
    /** The game reads at most 32767 bytes of a message to the server. The rest is room for what is sent with the lists. */
    public static final int MAX_BYTES = 32_700;
    public static final BookContents EMPTY = of(ItemList.EMPTY);

    private static final Codec<BookContents> CURRENT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("version").forGetter(BookContents::version),
            ItemList.CODEC.listOf().optionalFieldOf("lists", List.of()).forGetter(BookContents::lists),
            Codec.INT.optionalFieldOf("active", 0).forGetter(BookContents::active)
    ).apply(instance, (version, lists, active) -> new BookContents(version, lists, active, CustomData.EMPTY)));
    public static final Codec<BookContents> CODEC = CompoundTag.CODEC.flatXmap(BookContents::read, BookContents::write);
    /** Sets no limits, because a list that a client refuses to read would throw the player out of the game. */
    public static final StreamCodec<ByteBuf, BookContents> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BookContents::version,
            ItemList.STREAM_CODEC.apply(ByteBufCodecs.list()), BookContents::lists,
            ByteBufCodecs.VAR_INT, BookContents::active,
            Saved.DATA_STREAM_CODEC, BookContents::newer,
            BookContents::new);

    /** There is always a list, and always an active one. */
    public BookContents {
        lists = lists.isEmpty() ? List.of(ItemList.EMPTY) : List.copyOf(lists);
        active = Math.clamp(active, 0, lists.size() - 1);
    }

    public static BookContents of(ItemList list) {
        return new BookContents(VERSION, List.of(list), 0, CustomData.EMPTY);
    }

    private static DataResult<BookContents> read(CompoundTag data) {
        int version = data.contains("version", Tag.TAG_ANY_NUMERIC) ? data.getInt("version") : ONE_LIST;
        if (version <= ONE_LIST) {
            return ItemList.CODEC.parse(NbtOps.INSTANCE, data).map(BookContents::of);
        }
        DataResult<BookContents> current = CURRENT_CODEC.parse(NbtOps.INSTANCE, data);
        if (version <= VERSION) {
            return current;
        }
        BookContents readable = current.result().orElse(EMPTY);
        return DataResult.success(new BookContents(version, readable.lists, readable.active, CustomData.of(data)));
    }

    private static DataResult<CompoundTag> write(BookContents contents) {
        return contents.newer.isEmpty()
                ? CURRENT_CODEC.encodeStart(NbtOps.INSTANCE, contents).map(CompoundTag.class::cast)
                : DataResult.success(contents.newer.copyTag());
    }

    /** Whether a player may have made this. */
    public boolean valid() {
        return version == VERSION && newer.isEmpty() && lists.size() <= MAX_LISTS
                && lists.stream().allMatch(ItemList::valid) && bytes() <= MAX_BYTES;
    }

    private int bytes() {
        ByteBuf buffer = Unpooled.buffer();
        STREAM_CODEC.encode(buffer, this);
        return buffer.readableBytes();
    }

    /** The active list. */
    public ItemList list() {
        return lists.get(active);
    }

    /** With another list in this place. What does not fit in a book changes nothing. */
    public BookContents with(int index, ItemList list) {
        List<ItemList> changed = new ArrayList<>(lists);
        changed.set(index, list);
        return changed(changed, active);
    }

    public BookContents withNew(ItemList list) {
        List<ItemList> changed = new ArrayList<>(lists);
        changed.add(list);
        return changed(changed, active);
    }

    /** The last list is not taken out but emptied. */
    public BookContents without(int index) {
        List<ItemList> changed = new ArrayList<>(lists);
        changed.remove(index);
        return changed(changed, index < active ? active - 1 : active);
    }

    public BookContents activate(int index) {
        return changed(lists, index);
    }

    private BookContents changed(List<ItemList> lists, int active) {
        BookContents next = new BookContents(version, lists, active, newer);
        return next.valid() ? next : this;
    }

    /**
     * An item the player wants to make.
     *
     * @param data the item's own data as the game saves it, such as an enchantment on a book
     */
    public record Saved(ResourceLocation id, CustomData data, int amount, RecipeRef recipe) {
        static final StreamCodec<ByteBuf, CustomData> DATA_STREAM_CODEC =
                ByteBufCodecs.COMPOUND_TAG.map(CustomData::of, CustomData::copyTag);
        public static final Codec<Saved> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("id").forGetter(Saved::id),
                CustomData.CODEC.optionalFieldOf("components", CustomData.EMPTY).forGetter(Saved::data),
                Codec.INT.fieldOf("amount").forGetter(Saved::amount),
                RecipeRef.CODEC.fieldOf("recipe").forGetter(Saved::recipe)
        ).apply(instance, Saved::new));
        public static final StreamCodec<ByteBuf, Saved> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, Saved::id,
                DATA_STREAM_CODEC, Saved::data,
                ByteBufCodecs.VAR_INT, Saved::amount,
                RecipeRef.STREAM_CODEC, Saved::recipe,
                Saved::new);

        public static Saved of(ItemStack item, int amount, RecipeRef recipe, HolderLookup.Provider registries) {
            CustomData data = DataComponentPatch.CODEC
                    .encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), item.getComponentsPatch())
                    .resultOrPartial(error -> CraftBook.LOGGER.warn("Part of the data of {} cannot be kept: {}", item, error))
                    .map(tag -> CustomData.of((CompoundTag) tag)).orElse(CustomData.EMPTY);
            return new Saved(BuiltInRegistries.ITEM.getKey(item.getItem()), data, amount, recipe);
        }

        /** The id of an item that no mod in this game has, or null when the item exists. */
        public @Nullable ResourceLocation unknownId() {
            return BuiltInRegistries.ITEM.containsKey(id) ? null : id;
        }

        /** One of the item. Empty when the item, or something its data needs, is not in this game. Reads the data each time. */
        public ItemStack stack(HolderLookup.Provider registries) {
            return BuiltInRegistries.ITEM.getHolder(id).flatMap(item -> DataComponentPatch.CODEC
                            .parse(registries.createSerializationContext(NbtOps.INSTANCE), data.copyTag())
                            .map(patch -> new ItemStack(item, 1, patch))
                            .flatMap(stack -> ItemStack.validateComponents(stack.getComponents()).map(fine -> stack)).result())
                    .orElse(ItemStack.EMPTY);
        }

        boolean sameItem(Saved other) {
            return id.equals(other.id) && data.equals(other.data);
        }

        Saved withAmount(int amount) {
            return new Saved(id, data, amount, recipe);
        }
    }

    /**
     * A part that is broken down into its own parts.
     *
     * @param ingredient the id of the {@link dev.doolemc.craftbook.core.Ingredient}
     */
    public record Opened(String ingredient, RecipeRef recipe) {
        public static final Codec<Opened> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("ingredient").forGetter(Opened::ingredient),
                RecipeRef.CODEC.fieldOf("recipe").forGetter(Opened::recipe)
        ).apply(instance, Opened::new));
        public static final StreamCodec<ByteBuf, Opened> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Opened::ingredient,
                RecipeRef.STREAM_CODEC, Opened::recipe,
                Opened::new);
    }
}
