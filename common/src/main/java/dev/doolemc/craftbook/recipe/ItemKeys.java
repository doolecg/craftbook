package dev.doolemc.craftbook.recipe;

import com.google.common.collect.MapMaker;
import com.google.common.hash.HashCode;
import com.google.common.hash.Hashing;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.HashOps;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The names by which the sums know items: {@code minecraft:stick}, or {@code minecraft:suspicious_stew#1a2b...} with components. */
public final class ItemKeys {
    private static final char COMPONENTS = '#';
    private static final HashOps HASH = new HashOps(Hashing.murmur3_128());
    /** For data of a mod that leads back to itself and so never ends. Trying each time would be slow. */
    private static final Map<Object, HashCode> ENDLESS = new MapMaker().weakKeys().makeMap();

    private ItemKeys() {
    }

    public static String of(ItemStack stack) {
        DataComponentPatch patch = stack.getComponentsPatch();
        if (patch.isEmpty()) {
            return plain(stack);
        }
        Map<HashCode, HashCode> parts = new HashMap<>();
        var changes = patch.split();
        for (TypedDataComponent<?> component : changes.added()) {
            if (!component.type().isTransient()) {
                parts.put(name(component.type()), hash(component));
            }
        }
        changes.removed().forEach(type -> parts.put(name(type), HASH.empty()));
        return parts.isEmpty() ? plain(stack) : plain(stack) + COMPONENTS + HASH.createMap(parts);
    }

    /** The name without components, which stands for the item in any state. */
    public static String plain(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    static Item item(String key) {
        int end = key.indexOf(COMPONENTS);
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(end < 0 ? key : key.substring(0, end)));
    }

    private static HashCode name(DataComponentType<?> type) {
        return HASH.createString(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type).toString());
    }

    /**
     * Enchantments and other things that belong to a world cannot be written without its registries. Their own hash
     * tells them apart just as well, but only until the game is closed.
     */
    private static HashCode hash(TypedDataComponent<?> component) {
        HashCode endless = ENDLESS.get(component.value());
        if (endless != null) {
            return endless;
        }
        try {
            return component.encodeValue(HASH).result().orElseGet(() -> HASH.createInt(component.value().hashCode()));
        } catch (StackOverflowError e) {
            HashCode own = HASH.createInt(ownHash(component.value()));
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
