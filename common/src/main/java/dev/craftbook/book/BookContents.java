package dev.craftbook.book;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.craftbook.CraftBook;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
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
 * The shopping list in a book. Items are kept as plain ids and raw data, so a list outlives the mods it names.
 *
 * @param newer the whole data when a newer version of the mod wrote it, otherwise empty. Such a list is read as far as
 *              it can be and never changed, because what this version does not know would be lost.
 */
public record BookContents(int version, List<Saved> saved, List<Opened> opened, CustomData newer) {
    public static final int VERSION = 1;
    public static final int MAX_SAVED = 100;
    public static final int MAX_OPENED = 128;
    public static final int MAX_AMOUNT = 99_999;
    /** The game reads at most 32767 bytes of a message to the server. The rest is room for what is sent with the list. */
    public static final int MAX_BYTES = 32_700;
    public static final BookContents EMPTY = new BookContents(VERSION, List.of(), List.of());

    private static final Codec<BookContents> CURRENT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("version").forGetter(BookContents::version),
            Saved.CODEC.listOf().optionalFieldOf("saved", List.of()).forGetter(BookContents::saved),
            Opened.CODEC.listOf().optionalFieldOf("opened", List.of()).forGetter(BookContents::opened)
    ).apply(instance, BookContents::new));
    public static final Codec<BookContents> CODEC = CompoundTag.CODEC.flatXmap(BookContents::read, BookContents::write);
    /** Sets no limits, because a list that a client refuses to read would throw the player out of the game. */
    public static final StreamCodec<ByteBuf, BookContents> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BookContents::version,
            Saved.STREAM_CODEC.apply(ByteBufCodecs.list()), BookContents::saved,
            Opened.STREAM_CODEC.apply(ByteBufCodecs.list()), BookContents::opened,
            Saved.DATA_STREAM_CODEC, BookContents::newer,
            BookContents::new);

    public BookContents {
        saved = List.copyOf(saved);
        opened = List.copyOf(opened);
    }

    public BookContents(int version, List<Saved> saved, List<Opened> opened) {
        this(version, saved, opened, CustomData.EMPTY);
    }

    private static DataResult<BookContents> read(CompoundTag data) {
        DataResult<BookContents> current = CURRENT_CODEC.parse(NbtOps.INSTANCE, data);
        int version = data.contains("version", Tag.TAG_ANY_NUMERIC) ? data.getInt("version") : VERSION;
        if (version <= VERSION) {
            return current;
        }
        BookContents readable = current.result().orElse(EMPTY);
        return DataResult.success(new BookContents(version, readable.saved, readable.opened, CustomData.of(data)));
    }

    private static DataResult<CompoundTag> write(BookContents contents) {
        return contents.newer.isEmpty()
                ? CURRENT_CODEC.encodeStart(NbtOps.INSTANCE, contents).map(CompoundTag.class::cast)
                : DataResult.success(contents.newer.copyTag());
    }

    /** Whether a player may have made this list. */
    public boolean valid() {
        return version == VERSION && newer.isEmpty()
                && saved.size() <= MAX_SAVED && opened.size() <= MAX_OPENED
                && saved.stream().allMatch(row -> row.amount >= 1 && row.amount <= MAX_AMOUNT)
                && saved.stream().map(row -> List.of(row.id, row.data)).distinct().count() == saved.size()
                && opened.stream().map(Opened::ingredient).distinct().count() == opened.size()
                && bytes() <= MAX_BYTES;
    }

    private int bytes() {
        ByteBuf buffer = Unpooled.buffer();
        STREAM_CODEC.encode(buffer, this);
        return buffer.readableBytes();
    }

    /** Adds an item, or adds to its amount when it is there already. The recipe chosen last is the one that counts. */
    public BookContents withSaved(Saved added) {
        if (added.amount < 1) {
            return this;
        }
        List<Saved> rows = new ArrayList<>(saved);
        int index = indexOf(rows, added::sameItem);
        if (index < 0) {
            rows.add(added.withAmount(Math.min(added.amount, MAX_AMOUNT)));
        } else {
            rows.set(index, added.withAmount((int) Math.min((long) rows.get(index).amount + added.amount, MAX_AMOUNT)));
        }
        return changed(rows, opened);
    }

    /** An amount of 0 removes the row. */
    public BookContents withAmount(int index, int amount) {
        if (index < 0 || index >= saved.size()) {
            return this;
        }
        List<Saved> rows = new ArrayList<>(saved);
        if (amount < 1) {
            rows.remove(index);
        } else {
            rows.set(index, rows.get(index).withAmount(Math.min(amount, MAX_AMOUNT)));
        }
        return changed(rows, opened);
    }

    /** Breaks an ingredient down with this recipe, also when it was already broken down with another. */
    public BookContents open(String ingredient, RecipeRef recipe) {
        List<Opened> parts = new ArrayList<>(opened);
        int index = indexOf(parts, part -> part.ingredient.equals(ingredient));
        if (index < 0) {
            parts.add(new Opened(ingredient, recipe));
        } else {
            parts.set(index, new Opened(ingredient, recipe));
        }
        return changed(saved, parts);
    }

    public BookContents close(String ingredient) {
        return changed(saved, opened.stream().filter(part -> !part.ingredient.equals(ingredient)).toList());
    }

    private BookContents changed(List<Saved> saved, List<Opened> opened) {
        BookContents next = new BookContents(version, saved, opened, newer);
        return next.valid() ? next : this;
    }

    private static <T> int indexOf(List<T> list, Predicate<T> wanted) {
        for (int i = 0; i < list.size(); i++) {
            if (wanted.test(list.get(i))) {
                return i;
            }
        }
        return -1;
    }

    /**
     * An item the player wants to make.
     *
     * @param data the item's own data as the game saves it, such as an enchantment on a book
     */
    public record Saved(ResourceLocation id, CustomData data, int amount, RecipeRef recipe) {
        private static final StreamCodec<ByteBuf, CustomData> DATA_STREAM_CODEC =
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

        private boolean sameItem(Saved other) {
            return id.equals(other.id) && data.equals(other.data);
        }

        private Saved withAmount(int amount) {
            return new Saved(id, data, amount, recipe);
        }
    }

    /**
     * A part that is broken down into its own parts.
     *
     * @param ingredient the id of the {@link dev.craftbook.core.Ingredient}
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
