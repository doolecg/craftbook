package dev.doolemc.craftbook.recipe;

import com.google.common.collect.MapMaker;
import com.google.common.hash.Hashing;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The names by which the sums know items: {@code minecraft:stick}, or {@code minecraft:suspicious_stew#1a2b...} with components. */
public final class ItemKeys {
    private static final char COMPONENTS = '#';
    /** For a component that was taken off the item. Nothing that is written looks like this. */
    private static final String REMOVED = "!";
    /** For data of a mod that leads back to itself and so never ends. Trying each time would be slow. */
    private static final Map<Object, String> ENDLESS = new MapMaker().weakKeys().makeMap();

    private ItemKeys() {
    }

    public static String of(ItemStack stack) {
        DataComponentPatch patch = stack.getComponentsPatch();
        if (patch.isEmpty()) {
            return plain(stack);
        }
        Map<String, String> parts = new TreeMap<>();
        var changes = patch.split();
        for (TypedDataComponent<?> component : changes.added()) {
            if (!component.type().isTransient()) {
                parts.put(name(component.type()), value(component));
            }
        }
        changes.removed().forEach(type -> parts.put(name(type), REMOVED));
        return parts.isEmpty() ? plain(stack)
                : plain(stack) + COMPONENTS + Hashing.murmur3_128().hashString(parts.toString(), StandardCharsets.UTF_8);
    }

    /** The name without components, which stands for the item in any state. */
    public static String plain(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    static Item item(String key) {
        int end = key.indexOf(COMPONENTS);
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(end < 0 ? key : key.substring(0, end)));
    }

    private static String name(DataComponentType<?> type) {
        return BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type).toString();
    }

    /**
     * Enchantments and other things that belong to a world cannot be written without its registries. Their own hash
     * tells them apart just as well, but only until the game is closed.
     */
    private static String value(TypedDataComponent<?> component) {
        String endless = ENDLESS.get(component.value());
        if (endless != null) {
            return endless;
        }
        try {
            return component.encodeValue(NbtOps.INSTANCE).result().map(Tag::toString)
                    .orElseGet(() -> String.valueOf(component.value().hashCode()));
        } catch (StackOverflowError e) {
            String own = String.valueOf(ownHash(component.value()));
            ENDLESS.put(component.value(), own);
            return own;
        }
    }

    private static int ownHash(Object value) {
        try {
            return value.hashCode();
        } catch (StackOverflowError e) {
            return 0;
        }
    }
}
