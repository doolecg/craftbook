package dev.doolemc.craftbook.book;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.doolemc.craftbook.book.BookContents.Opened;
import dev.doolemc.craftbook.book.BookContents.Saved;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * One of the shopping lists in a book.
 *
 * @param id tells the lists of all books apart, or 0 for one that was never changed since they have ids
 * @param name empty until the player gives it one
 */
public record ItemList(int id, String name, List<Saved> saved, List<Opened> opened) {
    public static final int MAX_NAME = 24;
    public static final int MAX_SAVED = 100;
    public static final int MAX_OPENED = 128;
    public static final ItemList EMPTY = new ItemList(0, "", List.of(), List.of());

    public static final Codec<ItemList> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("id", 0).forGetter(ItemList::id),
            Codec.STRING.optionalFieldOf("name", "").forGetter(ItemList::name),
            Saved.CODEC.listOf().optionalFieldOf("saved", List.of()).forGetter(ItemList::saved),
            Opened.CODEC.listOf().optionalFieldOf("opened", List.of()).forGetter(ItemList::opened)
    ).apply(instance, ItemList::new));
    public static final StreamCodec<ByteBuf, ItemList> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, ItemList::id,
            ByteBufCodecs.STRING_UTF8, ItemList::name,
            Saved.STREAM_CODEC.apply(ByteBufCodecs.list()), ItemList::saved,
            Opened.STREAM_CODEC.apply(ByteBufCodecs.list()), ItemList::opened,
            ItemList::new);

    public ItemList {
        saved = List.copyOf(saved);
        opened = List.copyOf(opened);
    }

    boolean valid() {
        return name.length() <= MAX_NAME && saved.size() <= MAX_SAVED && opened.size() <= MAX_OPENED
                && saved.stream().allMatch(row -> row.amount() >= 1 && row.amount() <= BookContents.MAX_AMOUNT)
                && saved.stream().map(row -> List.of(row.id(), row.data())).distinct().count() == saved.size()
                && opened.stream().map(Opened::ingredient).distinct().count() == opened.size();
    }

    public ItemList withId(int id) {
        return new ItemList(id, name, saved, opened);
    }

    public ItemList named(String name) {
        return changed(name, saved, opened);
    }

    /** Adds an item, or adds to its amount when it is there already. The recipe chosen last is the one that counts. */
    public ItemList withSaved(Saved added) {
        if (added.amount() < 1) {
            return this;
        }
        List<Saved> rows = new ArrayList<>(saved);
        int index = indexOf(rows, added::sameItem);
        if (index < 0) {
            rows.add(added.withAmount(Math.min(added.amount(), BookContents.MAX_AMOUNT)));
        } else {
            rows.set(index, added.withAmount((int) Math.min((long) rows.get(index).amount() + added.amount(), BookContents.MAX_AMOUNT)));
        }
        return changed(rows, opened);
    }

    /** An amount of 0 removes the row. */
    public ItemList withAmount(int index, int amount) {
        if (index < 0 || index >= saved.size()) {
            return this;
        }
        List<Saved> rows = new ArrayList<>(saved);
        if (amount < 1) {
            rows.remove(index);
        } else {
            rows.set(index, rows.get(index).withAmount(Math.min(amount, BookContents.MAX_AMOUNT)));
        }
        return changed(rows, opened);
    }

    /** Breaks an ingredient down with this recipe, also when it was already broken down with another. */
    public ItemList open(String ingredient, RecipeRef recipe) {
        List<Opened> parts = new ArrayList<>(opened);
        int index = indexOf(parts, part -> part.ingredient().equals(ingredient));
        if (index < 0) {
            parts.add(new Opened(ingredient, recipe));
        } else {
            parts.set(index, new Opened(ingredient, recipe));
        }
        return changed(saved, parts);
    }

    public ItemList close(String ingredient) {
        return changed(saved, opened.stream().filter(part -> !part.ingredient().equals(ingredient)).toList());
    }

    /** What a list cannot hold changes nothing. */
    private ItemList changed(List<Saved> saved, List<Opened> opened) {
        return changed(name, saved, opened);
    }

    private ItemList changed(String name, List<Saved> saved, List<Opened> opened) {
        ItemList next = new ItemList(id, name, saved, opened);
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
}
