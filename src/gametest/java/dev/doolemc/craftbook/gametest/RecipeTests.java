package dev.doolemc.craftbook.gametest;

import com.mojang.serialization.MapCodec;
import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.Platform;
import dev.doolemc.craftbook.book.RecipeRef;
import dev.doolemc.craftbook.core.CraftRecipe;
import dev.doolemc.craftbook.core.CraftRecipe.Part;
import dev.doolemc.craftbook.core.Ingredient;
import dev.doolemc.craftbook.network.RecipesPayload;
import dev.doolemc.craftbook.recipe.BookList;
import dev.doolemc.craftbook.recipe.ItemKeys;
import dev.doolemc.craftbook.recipe.RecipeEntry;
import dev.doolemc.craftbook.recipe.RecipeIndex;
import dev.doolemc.craftbook.recipe.RecipePieces;
import dev.doolemc.craftbook.recipe.RecipeSource;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.VarInt;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.display.DisplayContentsFactory;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.crafting.display.StonecutterRecipeDisplay;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

final class RecipeTests {
    private RecipeTests() {
    }

    static void addTo(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("every_vanilla_type", helper -> {
            Set<Class<?>> kinds = all(helper).stream().map(entry -> entry.display().getClass()).collect(Collectors.toSet());
            for (Class<?> kind : List.of(ShapedCraftingRecipeDisplay.class, ShapelessCraftingRecipeDisplay.class,
                    FurnaceRecipeDisplay.class, StonecutterRecipeDisplay.class, SmithingRecipeDisplay.class)) {
                helper.assertTrue(kinds.contains(kind), "no " + kind.getSimpleName());
            }
            helper.succeed();
        });
        tests.put("piston_parts", helper -> {
            CraftRecipe piston = core(helper, "piston");
            Ingredient planks = new Ingredient(BuiltInRegistries.ITEM.getOrThrow(ItemTags.PLANKS).stream()
                    .map(item -> BuiltInRegistries.ITEM.getKey(item.value()).toString()).toList());
            helper.assertTrue(planks.options().size() > 8, "the planks tag is not loaded");
            same(helper, "result", piston.result(), "minecraft:piston");
            same(helper, "yield", piston.yield(), 1);
            same(helper, "parts", Set.copyOf(piston.parts()), Set.of(new Part(planks, 3, false),
                    part("cobblestone", 4), part("iron_ingot", 1), part("redstone", 1)));
            helper.succeed();
        });
        tests.put("smelting_has_no_fuel", helper -> {
            same(helper, "parts", core(helper, "stone").parts(), List.of(part("cobblestone", 1)));
            helper.succeed();
        });
        tests.put("milk_bucket_counts_each", helper -> {
            List<Part> parts = core(helper, "cake").parts();
            helper.assertTrue(parts.contains(part("milk_bucket", 3)), "cake asks for " + parts);
            helper.succeed();
        });
        tests.put("returned_only_when_the_same", helper -> {
            var hammer = new SlotDisplay.WithRemainder(slot("mace"), slot("mace"));
            var bucket = new SlotDisplay.WithRemainder(slot("lava_bucket"), slot("bucket"));
            CraftRecipe recipe = BookList.toCore(shapeless("test", slot("stick"), hammer, bucket, SlotDisplay.Empty.INSTANCE),
                    context(helper));
            same(helper, "parts", recipe.parts(), List.of(new Part(Ingredient.of("minecraft:mace"), 1, true), part("lava_bucket", 1)));
            helper.succeed();
        });
        tests.put("either_item_is_one_part", helper -> {
            var either = new SlotDisplay.Composite(List.of(slot("coal"), slot("charcoal")));
            CraftRecipe recipe = BookList.toCore(shapeless("test", slot("torch"), either, either), context(helper));
            same(helper, "parts", recipe.parts(),
                    List.of(new Part(Ingredient.of("minecraft:coal", "minecraft:charcoal"), 2, false)));
            helper.succeed();
        });
        tests.put("machine_recipe_is_listed", helper -> {
            RecipeEntry entry = new RecipeEntry(ref("machine"), new UnknownDisplay(slot("piston")));
            RecipeIndex index = RecipeIndex.of(List.of(entry), registries(helper));
            same(helper, "recipes", index.makes(stack("piston")), List.of(entry));
            helper.assertTrue(BookList.toCore(entry, context(helper)) == null, "its ingredients cannot be known");
            helper.succeed();
        });

        tests.put("special_and_switched_off_are_left_out", helper -> {
            var recipes = helper.getLevel().getServer().getRecipeManager().getRecipes();
            Set<Identifier> special = recipes.stream().filter(recipe -> recipe.value().isSpecial())
                    .map(recipe -> recipe.id().identifier()).collect(Collectors.toSet());
            helper.assertTrue(!special.isEmpty(), "the game has no special recipe");
            List<RecipeEntry> read = RecipeSource.read(recipes, helper.getLevel().enabledFeatures(), context(helper));
            helper.assertTrue(read.size() > 1000, "only " + read.size() + " recipes");
            helper.assertTrue(read.stream().noneMatch(entry -> special.contains(entry.ref().recipe())), "a special recipe is listed");
            same(helper, "with every feature off", RecipeSource.read(recipes, FeatureFlagSet.of(), context(helper)), List.of());
            helper.succeed();
        });
        tests.put("recipe_that_throws_is_skipped", helper -> {
            Recipe<?> good = new TestRecipe(false);
            Recipe<?> bad = new TestRecipe(true);
            List<RecipeEntry> read = new ArrayList<>();
            List<String> log = logged(() -> read.addAll(RecipeSource.read(
                    List.of(holder("bad", bad), holder("good", good)), helper.getLevel().enabledFeatures(), context(helper))));
            same(helper, "read", read.stream().map(RecipeEntry::ref).toList(), List.of(ref("good")));
            helper.assertTrue(log.size() == 1 && log.getFirst().contains("test:bad"), "logged " + log);
            helper.succeed();
        });
        tests.put("broken_recipe_is_skipped", helper -> {
            List<RecipeEntry> entries = new ArrayList<>(all(helper));
            int whole = entries.size();
            entries.add(whole / 2, new RecipeEntry(ref("broken"), new UnknownDisplay(slot("piston"))));
            entries.add(new RecipeEntry(new RecipeRef(ref("broken").recipe(), 1), new UnknownDisplay(slot("piston"))));
            List<RecipesPayload> pieces = new ArrayList<>();
            List<String> log = logged(() -> pieces.addAll(RecipePieces.cut(entries, registries(helper))));
            helper.assertTrue(log.size() == 1 && log.getFirst().contains("test:broken"), "logged " + log);
            RecipeIndex.clear();
            pieces.forEach(piece -> RecipeIndex.accept(piece, registries(helper)));
            RecipeIndex index = RecipeIndex.current();
            RecipeIndex.clear();
            helper.assertTrue(whole > 1000, "only " + whole + " recipes");
            entries.stream().filter(entry -> !entry.ref().recipe().equals(ref("broken").recipe())).forEach(entry ->
                    same(helper, "arrived", index.find(entry.ref()), entry));
            helper.assertTrue(index.find(ref("broken")) == null, "the broken recipe arrived");
            helper.succeed();
        });

        tests.put("unreadable_recipe_is_skipped", helper -> {
            RecipeEntry good = all(helper).getFirst();
            RecipesPayload piece = RecipePieces.cut(List.of(good), registries(helper)).getFirst();
            var unreadable = Unpooled.buffer();
            RecipeRef.STREAM_CODEC.encode(unreadable, ref("unreadable"));
            VarInt.write(unreadable, 9999);
            var data = Unpooled.buffer();
            VarInt.write(data, unreadable.readableBytes());
            data.writeBytes(unreadable).writeBytes(piece.data());
            RecipeIndex.clear();
            List<String> log = logged(() -> RecipeIndex.accept(
                    new RecipesPayload(piece.batch(), 0, 1, ByteBufUtil.getBytes(data)), registries(helper)));
            RecipeIndex index = RecipeIndex.current();
            RecipeIndex.clear();
            helper.assertTrue(log.size() == 1 && log.getFirst().contains("test:unreadable"), "logged " + log);
            same(helper, "the recipe after it", index.find(good.ref()), good);
            helper.succeed();
        });

        tests.put("recipe_with_a_faulty_ingredient_is_left_out", helper -> {
            SlotDisplay faulty = new SlotDisplay() {
                @Override
                public <T> Stream<T> resolve(ContextMap context, DisplayContentsFactory<T> builder) {
                    throw new IllegalStateException("faulty on purpose");
                }

                @Override
                public SlotDisplay.Type<? extends SlotDisplay> type() {
                    return SlotDisplay.Empty.TYPE;
                }
            };
            RecipeEntry good = shapeless("good", slot("stick"), slot("oak_planks"));
            List<RecipeEntry> entries = List.of(good, shapeless("faulty", slot("stick"), faulty),
                    new RecipeEntry(ref("station"), new ShapelessCraftingRecipeDisplay(List.of(slot("dirt")), slot("stick"), faulty)));
            List<RecipeIndex> made = new ArrayList<>();
            List<String> log = logged(() -> made.add(RecipeIndex.of(entries, registries(helper))));
            same(helper, "recipes for a stick", made.getFirst().makes(new ItemStack(Items.STICK)), List.of(good));
            helper.assertTrue(log.size() == 2, "logged " + log);
            helper.succeed();
        });

        tests.put("pieces_fit_and_join", helper -> {
            List<RecipeEntry> vanilla = all(helper);
            helper.assertTrue(!vanilla.isEmpty(), "no recipes");
            List<RecipeEntry> many = new ArrayList<>();
            for (int i = 0; i < 20000; i++) {
                many.add(new RecipeEntry(ref("copy_" + i), vanilla.get(i % vanilla.size()).display()));
            }
            long start = System.nanoTime();
            List<RecipesPayload> pieces = RecipePieces.cut(many, registries(helper));
            RecipeIndex.clear();
            pieces.forEach(piece -> RecipeIndex.accept(piece, registries(helper)));
            long millis = (System.nanoTime() - start) / 1_000_000;
            RecipeIndex index = RecipeIndex.current();
            RecipeIndex.clear();
            helper.assertTrue(pieces.size() > 1, pieces.size() + " pieces");
            for (RecipesPayload piece : pieces) {
                var buffer = Unpooled.buffer();
                RecipesPayload.CODEC.encode(buffer, piece);
                helper.assertTrue(buffer.readableBytes() <= 256 * 1024, "a piece of " + buffer.readableBytes() + " bytes");
            }
            long found = many.stream().filter(entry -> index.find(entry.ref()) != null).count();
            same(helper, "arrived", found, 20000L);
            helper.assertTrue(millis < 1000, "took " + millis + " ms");
            helper.succeed();
        });
        tests.put("half_a_batch_is_not_shown", helper -> {
            List<RecipeEntry> entries = all(helper);
            helper.assertTrue(!entries.isEmpty(), "no recipes");
            RecipeIndex.clear();
            RecipePieces.cut(entries.subList(0, 10), registries(helper)).forEach(piece -> RecipeIndex.accept(piece, registries(helper)));
            RecipeIndex first = RecipeIndex.current();
            helper.assertTrue(first.find(entries.getFirst().ref()) != null, "the first batch is not there");

            List<RecipesPayload> unfinished = halves(entries.subList(10, 20), registries(helper));
            RecipeIndex.accept(unfinished.getFirst(), registries(helper));
            helper.assertTrue(RecipeIndex.current() == first, "half a batch is shown");
            List<RecipesPayload> next = halves(entries.subList(20, 30), registries(helper));
            RecipeIndex.accept(next.getLast(), registries(helper));
            helper.assertTrue(RecipeIndex.current() == first, "halves of two batches are shown as one");
            RecipeIndex.accept(next.getFirst(), registries(helper));
            RecipeIndex second = RecipeIndex.current();
            helper.assertTrue(second.generation() != first.generation(), "the number did not change");
            helper.assertTrue(entries.subList(20, 30).stream().allMatch(entry -> second.find(entry.ref()) != null), "a recipe is missing");
            helper.assertTrue(second.find(entries.getFirst().ref()) == null, "an old recipe is still there");

            RecipeIndex.accept(unfinished.getFirst(), registries(helper));
            RecipeIndex.clear();
            RecipeIndex.accept(unfinished.getLast(), registries(helper));
            helper.assertTrue(RecipeIndex.current().items().isEmpty(), "something is left after leaving the server");
            RecipeIndex.clear();
            helper.succeed();
        });
        tests.put("pieces_are_cut_once", helper -> {
            var server = helper.getLevel().getServer();
            List<RecipesPayload> pieces = RecipePieces.of(server);
            helper.assertTrue(!pieces.isEmpty(), "no pieces");
            helper.assertTrue(RecipePieces.of(server) == pieces, "cut again for the next player");
            RecipePieces.clear();
            helper.assertTrue(RecipePieces.of(server).getFirst().batch() != pieces.getFirst().batch(), "still the old batch");
            helper.succeed();
        });

        tests.put("sent_on_join_and_after_the_tags", helper -> {
            Platform real = CraftBook.platform();
            List<ServerPlayer> joined = new ArrayList<>();
            List<RecipesPayload> sent = new ArrayList<>();
            CraftBook.init((Platform) Proxy.newProxyInstance(Platform.class.getClassLoader(), new Class<?>[] {Platform.class},
                    (proxy, method, arguments) -> {
                        if (method.getName().equals("sendToPlayer") && joined.contains(arguments[0])
                                && arguments[1] instanceof RecipesPayload piece) {
                            sent.add(piece);
                        }
                        return method.invoke(real, arguments);
                    }));
            joined.add(helper.makeMockServerPlayerInLevel());
            var server = helper.getLevel().getServer();
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(isOneBatch(sent), sent.size() + " pieces after joining");
                sent.clear();
                // Sends the new tags before it returns.
                server.reloadResources(server.getPackRepository().getSelectedIds());
                helper.assertTrue(sent.isEmpty(), "the recipes were sent before the tags");
            });
            helper.runAfterDelay(20, () -> {
                CraftBook.init(real);
                server.getPlayerList().remove(joined.getFirst());
                helper.assertTrue(isOneBatch(sent), sent.size() + " pieces after a reload");
                helper.succeed();
            });
        });

        tests.put("keys_tell_components_apart", helper -> {
            ItemStack poison = stew(100);
            same(helper, "plain", ItemKeys.of(stack("stick")), "minecraft:stick");
            same(helper, "a full stack", ItemKeys.of(new ItemStack(Items.STICK, 64)), "minecraft:stick");
            same(helper, "the same stew", ItemKeys.of(poison), ItemKeys.of(stew(100)));
            helper.assertTrue(!ItemKeys.of(poison).equals(ItemKeys.of(stew(200))), "two stews have one key");
            helper.assertTrue(ItemKeys.of(poison).startsWith("minecraft:suspicious_stew"), "key " + ItemKeys.of(poison));

            ItemStack one = stack("iron_pickaxe");
            one.set(DataComponents.DAMAGE, 5);
            one.set(DataComponents.CUSTOM_NAME, Component.literal("Digger"));
            ItemStack other = stack("iron_pickaxe");
            other.set(DataComponents.CUSTOM_NAME, Component.literal("Digger"));
            other.set(DataComponents.DAMAGE, 5);
            same(helper, "set in another order", ItemKeys.of(one), ItemKeys.of(other));
            other.remove(DataComponents.TOOL);
            helper.assertTrue(!ItemKeys.of(one).equals(ItemKeys.of(other)), "a component taken away does not count");

            helper.assertTrue(!ItemKeys.of(sharp(helper, 1)).equals(ItemKeys.of(sharp(helper, 2))), "two enchantments have one key");
            same(helper, "the same enchantment", ItemKeys.of(sharp(helper, 2)), ItemKeys.of(sharp(helper, 2)));
            helper.succeed();
        });
        tests.put("carried_counts_what_is_worn_and_damaged", helper -> {
            var inventory = helper.makeMockPlayer(GameType.SURVIVAL).getInventory();
            ItemStack used = stack("iron_pickaxe");
            used.setDamageValue(7);
            ItemStack box = stack("shulker_box");
            box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 5))));
            inventory.setItem(0, new ItemStack(Items.COBBLESTONE, 20));
            inventory.setItem(30, new ItemStack(Items.COBBLESTONE, 64));
            inventory.setItem(1, used);
            inventory.setItem(2, stack("iron_pickaxe"));
            inventory.setItem(3, stew(100));
            inventory.setItem(4, box);
            inventory.setItem(38, stack("iron_chestplate"));
            inventory.setItem(40, new ItemStack(Items.TORCH, 3));
            Map<String, Integer> carried = BookList.carried(inventory);
            same(helper, "cobblestone", carried.get("minecraft:cobblestone"), 84);
            same(helper, "pickaxes", carried.get("minecraft:iron_pickaxe"), 2);
            same(helper, "worn", carried.get("minecraft:iron_chestplate"), 1);
            same(helper, "off hand", carried.get("minecraft:torch"), 3);
            same(helper, "this stew", carried.get(ItemKeys.of(stew(100))), 1);
            same(helper, "another stew", carried.get(ItemKeys.of(stew(200))), null);
            same(helper, "in a box", carried.get("minecraft:diamond"), null);
            helper.succeed();
        });

        tests.put("items_are_in_order", helper -> {
            List<ItemStack> items = index(helper).items();
            helper.assertTrue(items.size() > 800, "only " + items.size() + " items");
            List<Integer> places = items.stream().map(item -> BuiltInRegistries.ITEM.getId(item.getItem())).toList();
            same(helper, "order", places, places.stream().sorted().toList());
            List<String> keys = items.stream().map(ItemKeys::of).toList();
            same(helper, "doubles", keys.size(), Set.copyOf(keys).size());
            helper.assertTrue(items.stream().allMatch(item -> item.getCount() == 1), "an item has a count");
            helper.succeed();
        });
        tests.put("sensible_recipe_comes_first", helper -> {
            RecipeIndex index = index(helper);
            Map.of("coal", "coal_from_smelting_coal_ore", "white_wool", "white_wool_from_string", "red_bed", "red_bed",
                    "red_carpet", "red_carpet", "iron_nugget", "iron_nugget", "iron_ingot", "iron_ingot_from_smelting_raw_iron",
                    "leather_helmet", "leather_helmet", "iron_block", "iron_block", "oak_planks", "oak_planks").forEach((item, recipe) ->
                    same(helper, item, first(index, item).ref().recipe(), Identifier.withDefaultNamespace(recipe)));
            List<RecipeEntry> ingot = index.makes(stack("iron_ingot"));
            same(helper, "last for iron", ingot.subList(ingot.size() - 2, ingot.size()).stream()
                    .map(entry -> entry.ref().recipe().getPath()).collect(Collectors.toSet()),
                    Set.of("iron_ingot_from_iron_block", "iron_ingot_from_nuggets"));
            List<RecipeEntry> copper = index.makes(stack("copper_ingot"));
            Set<String> unpacked = copper.subList(copper.size() - 3, copper.size()).stream()
                    .map(entry -> entry.ref().recipe().getPath()).collect(Collectors.toSet());
            same(helper, "last for copper", unpacked, Set.of("copper_ingot", "copper_ingot_from_nuggets", "copper_ingot_from_waxed_copper_block"));
            helper.succeed();
        });
        tests.put("stews_have_their_own_recipes", helper -> {
            RecipeIndex index = index(helper);
            List<ItemStack> stews = index.items().stream().filter(item -> item.is(Items.SUSPICIOUS_STEW)).toList();
            helper.assertTrue(stews.size() > 5, stews.size() + " stews");
            long recipes = stews.stream().flatMap(stew -> index.makes(stew).stream()).map(RecipeEntry::ref).distinct().count();
            same(helper, "recipes of all stews", stews.stream().mapToLong(stew -> index.makes(stew).size()).sum(), recipes);
            ItemStack named = stack("piston");
            named.set(DataComponents.CUSTOM_NAME, Component.literal("Pusher"));
            same(helper, "a renamed piston", index.makes(named), index.makes(stack("piston")));
            ItemStack other = stack("piston");
            other.set(DataComponents.MAX_STACK_SIZE, 7);
            same(helper, "a piston with other data", index.makes(other), List.of());
            helper.succeed();
        });
        tests.put("best_is_what_you_carry", helper -> {
            RecipeIndex index = index(helper);
            Ingredient planks = core(helper, "piston").parts().stream().map(Part::ingredient)
                    .filter(part -> part.options().size() > 1).findFirst().orElseThrow();
            same(helper, "with nothing", BookList.bestFor(planks, index, Map.of()).getFirst(), vanilla("oak_planks"));
            var logs = Map.of("minecraft:oak_log", 3, "minecraft:birch_log", 20);
            List<RecipeRef> best = BookList.bestFor(planks, index, logs);
            same(helper, "most logs", best.subList(0, 2), List.of(vanilla("birch_planks"), vanilla("oak_planks")));
            same(helper, "doubles", best.size(), Set.copyOf(best).size());
            same(helper, "nothing makes it", BookList.bestFor(Ingredient.of("minecraft:dirt"), index, Map.of()), List.of());
            helper.succeed();
        });
    }

    private static RegistryAccess registries(GameTestHelper helper) {
        return helper.getLevel().registryAccess();
    }

    private static ContextMap context(GameTestHelper helper) {
        return SlotDisplayContext.fromLevel(helper.getLevel());
    }

    private static List<RecipeEntry> all(GameTestHelper helper) {
        return RecipeSource.all(helper.getLevel().getServer());
    }

    private static RecipeIndex index(GameTestHelper helper) {
        return RecipeIndex.of(all(helper), registries(helper));
    }

    /** The vanilla recipe of this name. */
    private static CraftRecipe core(GameTestHelper helper, String name) {
        RecipeEntry found = all(helper).stream().filter(entry -> entry.ref().equals(vanilla(name))).findFirst().orElse(null);
        helper.assertTrue(found != null, "no recipe " + name);
        CraftRecipe recipe = BookList.toCore(found, context(helper));
        helper.assertTrue(recipe != null, "no parts for " + name);
        return recipe;
    }

    private static RecipeEntry first(RecipeIndex index, String item) {
        return index.makes(stack(item)).stream().findFirst()
                .orElse(new RecipeEntry(ref("nothing"), new UnknownDisplay(SlotDisplay.Empty.INSTANCE)));
    }

    /** The same recipes as a batch of two pieces. */
    private static List<RecipesPayload> halves(List<RecipeEntry> entries, RegistryAccess registries) {
        int half = entries.size() / 2;
        RecipesPayload first = RecipePieces.cut(entries.subList(0, half), registries).getFirst();
        RecipesPayload second = RecipePieces.cut(entries.subList(half, entries.size()), registries).getFirst();
        return List.of(new RecipesPayload(first.batch(), 0, 2, first.data()), new RecipesPayload(first.batch(), 1, 2, second.data()));
    }

    private static boolean isOneBatch(List<RecipesPayload> sent) {
        return !sent.isEmpty() && sent.size() == sent.getFirst().pieces()
                && sent.stream().allMatch(piece -> piece.batch() == sent.getFirst().batch());
    }

    private static RecipeRef vanilla(String name) {
        return new RecipeRef(Identifier.withDefaultNamespace(name), 0);
    }

    private static RecipeRef ref(String name) {
        return new RecipeRef(Identifier.fromNamespaceAndPath("test", name), 0);
    }

    private static RecipeHolder<?> holder(String name, Recipe<?> recipe) {
        return new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, ref(name).recipe()), recipe);
    }

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(name));
    }

    private static ItemStack stack(String name) {
        return new ItemStack(item(name));
    }

    private static ItemStack stew(int duration) {
        ItemStack stew = stack("suspicious_stew");
        stew.set(DataComponents.SUSPICIOUS_STEW_EFFECTS,
                new SuspiciousStewEffects(List.of(new SuspiciousStewEffects.Entry(MobEffects.POISON, duration))));
        return stew;
    }

    private static ItemStack sharp(GameTestHelper helper, int level) {
        ItemStack sword = stack("iron_sword");
        sword.enchant(registries(helper).lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), level);
        return sword;
    }

    private static SlotDisplay slot(String name) {
        return new SlotDisplay.ItemSlotDisplay(item(name));
    }

    private static Part part(String name, int count) {
        return new Part(Ingredient.of("minecraft:" + name), count, false);
    }

    private static RecipeEntry shapeless(String name, SlotDisplay result, SlotDisplay... ingredients) {
        return new RecipeEntry(ref(name), new ShapelessCraftingRecipeDisplay(List.of(ingredients), result, slot("crafting_table")));
    }

    private static void same(GameTestHelper helper, String what, Object actual, Object expected) {
        helper.assertTrue(Objects.equals(actual, expected), what + ": " + actual + " instead of " + expected);
    }

    /** What the mod writes to the log meanwhile. */
    private static List<String> logged(Runnable action) {
        List<String> lines = new ArrayList<>();
        var appender = new AbstractAppender("craftbook_test", null, null, true, Property.EMPTY_ARRAY) {
            @Override
            public void append(LogEvent event) {
                if (event.getLoggerName().equals(CraftBook.class.getName())) {
                    lines.add(event.getMessage().getFormattedMessage());
                }
            }
        };
        appender.start();
        Logger logger = (Logger) LogManager.getRootLogger();
        logger.addAppender(appender);
        try {
            action.run();
        } finally {
            logger.removeAppender(appender);
        }
        return lines;
    }

    /** A kind of display that the game does not know, so it cannot be written. */
    private record UnknownDisplay(SlotDisplay result) implements RecipeDisplay {
        private static final RecipeDisplay.Type<UnknownDisplay> TYPE = new RecipeDisplay.Type<>(
                MapCodec.unit(new UnknownDisplay(SlotDisplay.Empty.INSTANCE)),
                StreamCodec.unit(new UnknownDisplay(SlotDisplay.Empty.INSTANCE)));

        @Override
        public SlotDisplay craftingStation() {
            return SlotDisplay.Empty.INSTANCE;
        }

        @Override
        public RecipeDisplay.Type<UnknownDisplay> type() {
            return TYPE;
        }
    }

    private static final class TestRecipe extends ShapelessRecipe {
        private final boolean broken;

        TestRecipe(boolean broken) {
            super(new Recipe.CommonInfo(true), new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""),
                    new ItemStackTemplate(Items.STICK), List.of(net.minecraft.world.item.crafting.Ingredient.of(Items.DIRT)));
            this.broken = broken;
        }

        @Override
        public List<RecipeDisplay> display() {
            if (broken) {
                throw new IllegalStateException("broken on purpose");
            }
            return super.display();
        }
    }
}
