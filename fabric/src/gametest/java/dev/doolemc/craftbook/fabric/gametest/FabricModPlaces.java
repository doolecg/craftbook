package dev.doolemc.craftbook.fabric.gametest;

import com.tiviacz.travelersbackpack.components.BackpackContainerContents;
import dev.doolemc.craftbook.gametest.OtherModPlaces;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

final class FabricModPlaces {
    private FabricModPlaces() {
    }

    static void add() {
        boolean trinkets = FabricLoader.getInstance().isModLoaded("trinkets");
        if (FabricLoader.getInstance().isModLoaded("travelersbackpack")) {
            OtherModPlaces.ALL.put("travelersbackpack_carried", (player, book) -> player.getInventory().setItem(20, bag(book)));
            // With Trinkets it is worn in a slot of that mod.
            if (!trinkets) {
                OtherModPlaces.ALL.put("travelersbackpack_worn", (player, book) -> wear(player, bag(book)));
            }
        }
        if (trinkets) {
            OtherModPlaces.ALL.put("trinkets_belt", FabricModPlaces::putOnBelt);
        }
    }

    @SuppressWarnings("unchecked")
    private static ItemStack bag(ItemStack book) {
        ItemStack bag = OtherModPlaces.item("travelersbackpack:standard");
        var contents = (DataComponentType<BackpackContainerContents>) BuiltInRegistries.DATA_COMPONENT_TYPE
                .get(ResourceLocation.parse("travelersbackpack:backpack_container"));
        List<ItemStack> items = List.of(ItemStack.EMPTY, book);
        bag.set(contents, BackpackContainerContents.fromItems(items.size(), items));
        return bag;
    }

    private static void wear(ServerPlayer player, ItemStack bag) {
        try {
            Class.forName("com.tiviacz.travelersbackpack.component.ComponentUtils")
                    .getMethod("equipBackpack", Player.class, ItemStack.class).invoke(null, player, bag);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void putOnBelt(ServerPlayer player, ItemStack book) {
        try {
            var trinkets = (Optional<?>) Class.forName("dev.emi.trinkets.api.TrinketsApi")
                    .getMethod("getTrinketComponent", LivingEntity.class).invoke(null, player);
            var slots = (Map<?, ?>) Class.forName("dev.emi.trinkets.api.TrinketComponent").getMethod("getInventory").invoke(trinkets.orElseThrow());
            ((Container) ((Map<?, ?>) slots.get("legs")).get("belt")).setItem(0, book);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
