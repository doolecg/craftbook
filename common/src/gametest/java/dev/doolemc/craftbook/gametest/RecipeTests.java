package dev.doolemc.craftbook.gametest;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.Platform;
import dev.doolemc.craftbook.book.RecipeRef;
import dev.doolemc.craftbook.core.CraftRecipe;
import dev.doolemc.craftbook.core.CraftRecipe.Part;
import dev.doolemc.craftbook.core.Ingredient;
import dev.doolemc.craftbook.recipe.BookList;
import dev.doolemc.craftbook.recipe.ItemKeys;
import dev.doolemc.craftbook.recipe.RecipeEntry;
import dev.doolemc.craftbook.recipe.RecipeIndex;
import dev.doolemc.craftbook.recipe.RecipeShape;
import dev.doolemc.craftbook.recipe.RecipeShape.Kind;
import dev.doolemc.craftbook.recipe.RecipeShape.Slot;
import dev.doolemc.craftbook.recipe.RecipeSource;
import io.netty.buffer.Unpooled;
import java.nio.file.Path;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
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
            Set<Kind> kinds = all(helper).stream().map(entry -> entry.shape().kind()).collect(Collectors.toSet());
            same(helper, "kinds", kinds, Set.of(Kind.CRAFTING, Kind.COOKING, Kind.STONECUTTING, Kind.SMITHING));
            helper.succeed();
        });
        tests.put("shapes_are_read", helper -> {
            RecipeShape piston = shape(helper, "piston");
            same(helper, "size", List.of(piston.shaped(), piston.width(), piston.height()), List.of(true, 3, 3));
            same(helper, "made at", piston.station().getItem(), Items.CRAFTING_TABLE);
            RecipeShape hopper = shape(helper, "hopper");
            same(helper, "blank slots", hopper.slots().stream().map(Slot::blank).toList(),
                    List.of(false, true, false, false, false, false, true, false, true));
            helper.assertTrue(!shape(helper, "book").shaped(), "a book needs its parts in places");
            same(helper, "made at", shape(helper, "stone").station().getItem(), Items.FURNACE);
            same(helper, "slots of an upgrade", shape(helper, "netherite_sword_smithing").slots().size(), 3);
            RecipeShape trim = shape(helper, "coast_armor_trim_smithing_template_smithing_trim");
            helper.assertTrue(trim.results().size() > 20, "can be trimmed: " + trim.results());
            helper.succeed();
        });
        tests.put("piston_parts", helper -> {
            CraftRecipe piston = core(helper, "piston");
            Ingredient planks = new Ingredient(BuiltInRegistries.ITEM.getTag(ItemTags.PLANKS).orElseThrow().stream()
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
            Platform real = CraftBook.platform();
            CraftRecipe recipe;
            try {
                CraftBook.init(new Platform() {
                    @Override
                    public Path configDir() {
                        return real.configDir();
                    }

                    @Override
                    public boolean isLoaded(String mod) {
                        return real.isLoaded(mod);
                    }

                    @Override
                    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
                        real.sendToPlayer(player, payload);
                    }

                    @Override
                    public List<ItemStack> inside(ItemStack bag) {
                        return real.inside(bag);
                    }

                    @Override
                    public Map<String, Supplier<List<ItemStack>>> worn(ServerPlayer player) {
                        return real.worn(player);
                    }

                    @Override
                    public ItemStack craftingRemainder(ItemStack stack) {
                        return stack.is(Items.MACE) ? stack.copy() : real.craftingRemainder(stack);
                    }

                    @Override
                    public <T extends AbstractContainerMenu> MenuType<T> menuType(IntFunction<T> onClient) {
                        return real.menuType(onClient);
                    }
                });
                recipe = BookList.toCore(shapeless("test", stack("stick"), slot("mace"), slot("lava_bucket"), Slot.BLANK));
            } finally {
                CraftBook.init(real);
            }
            same(helper, "parts", recipe.parts(), List.of(new Part(Ingredient.of("minecraft:mace"), 1, true), part("lava_bucket", 1)));
            helper.succeed();
        });
        tests.put("either_item_is_one_part", helper -> {
            Slot either = slot("coal", "charcoal");
            CraftRecipe recipe = BookList.toCore(shapeless("test", stack("torch"), either, either));
            same(helper, "parts", recipe.parts(),
                    List.of(new Part(Ingredient.of("minecraft:coal", "minecraft:charcoal"), 2, false)));
            helper.succeed();
        });
        tests.put("machine_recipe_is_listed", helper -> {
            RecipeEntry entry = machine("machine", stack("piston"));
            RecipeIndex index = RecipeIndex.of(List.of(entry));
            same(helper, "recipes", index.makes(stack("piston")), List.of(entry));
            helper.assertTrue(BookList.toCore(entry) == null, "its ingredients cannot be known");
            helper.succeed();
        });

        tests.put("special_and_switched_off_are_left_out", helper -> {
            var recipes = helper.getLevel().getRecipeManager().getRecipes();
            Set<ResourceLocation> special = recipes.stream().filter(recipe -> recipe.value().isSpecial())
                    .map(RecipeHolder::id).collect(Collectors.toSet());
            helper.assertTrue(!special.isEmpty(), "the game has no special recipe");
            List<RecipeEntry> read = all(helper);
            helper.assertTrue(read.size() > 1000, "only " + read.size() + " recipes");
            helper.assertTrue(read.stream().noneMatch(entry -> special.contains(entry.ref().recipe())), "a special recipe is listed");
            same(helper, "with every feature off", RecipeSource.read(recipes, FeatureFlagSet.of(), registries(helper)), List.of());
            helper.succeed();
        });
        tests.put("the_same_on_a_client", helper -> {
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries(helper));
            List<RecipeHolder<?>> sent = new ArrayList<>();
            for (RecipeHolder<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
                RecipeHolder.STREAM_CODEC.encode(buffer, recipe);
                sent.add(RecipeHolder.STREAM_CODEC.decode(buffer));
            }
            List<RecipeEntry> here = all(helper);
            List<RecipeEntry> there = RecipeSource.read(sent, helper.getLevel().enabledFeatures(), registries(helper));
            same(helper, "recipes", there.stream().map(RecipeEntry::ref).toList(), here.stream().map(RecipeEntry::ref).toList());
            for (int i = 0; i < here.size(); i++) {
                String recipe = here.get(i).ref().recipe().toString();
                same(helper, recipe, BookList.toCore(there.get(i)), BookList.toCore(here.get(i)));
                same(helper, "groups of " + recipe, there.get(i).shape().slots().stream().map(Slot::groups).toList(),
                        here.get(i).shape().slots().stream().map(Slot::groups).toList());
            }
            helper.assertTrue(shape(helper, "piston").slots().getFirst().groups().contains(ItemTags.PLANKS), "planks have no group");
            helper.succeed();
        });
        tests.put("empty_tag_cannot_be_counted", helper -> {
            var nothing = net.minecraft.world.item.crafting.Ingredient.of(TagKey.create(Registries.ITEM, ref("nothing").recipe()));
            var recipe = new ShapelessRecipe("", CraftingBookCategory.MISC, stack("stick"), NonNullList.of(nothing, nothing));
            List<RecipeEntry> read = RecipeSource.read(List.of(holder("empty", recipe)), helper.getLevel().enabledFeatures(), registries(helper));
            same(helper, "recipes", read.size(), 1);
            helper.assertTrue(BookList.toCore(read.getFirst()) == null, "it asks for " + BookList.toCore(read.getFirst()));
            helper.succeed();
        });
        tests.put("recipe_that_throws_is_skipped", helper -> {
            Recipe<?> good = new TestRecipe(false);
            Recipe<?> bad = new TestRecipe(true);
            List<RecipeEntry> read = new ArrayList<>();
            List<String> log = logged(() -> read.addAll(RecipeSource.read(
                    List.of(holder("bad", bad), holder("good", good)), helper.getLevel().enabledFeatures(), registries(helper))));
            same(helper, "read", read.stream().map(RecipeEntry::ref).toList(), List.of(ref("good")));
            helper.assertTrue(log.size() == 1 && log.getFirst().contains("test:bad"), "logged " + log);
            helper.succeed();
        });
        tests.put("recipe_with_a_faulty_ingredient_is_left_out", helper -> {
            List<ItemStack> faulty = new AbstractList<>() {
                @Override
                public ItemStack get(int index) {
                    throw new IllegalStateException("faulty on purpose");
                }

                @Override
                public int size() {
                    return 1;
                }
            };
            RecipeEntry good = shapeless("good", stack("stick"), slot("oak_planks"));
            List<RecipeEntry> entries = List.of(good, shapeless("faulty", stack("stick"), new Slot(faulty, List.of(), false)));
            List<RecipeIndex> made = new ArrayList<>();
            List<String> log = logged(() -> made.add(RecipeIndex.of(entries)));
            same(helper, "recipes for a stick", made.getFirst().makes(new ItemStack(Items.STICK)), List.of(good));
            helper.assertTrue(log.size() == 1, "logged " + log);
            helper.succeed();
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
                    same(helper, item, first(index, item).ref().recipe(), ResourceLocation.withDefaultNamespace(recipe)));
            List<RecipeEntry> ingot = index.makes(stack("iron_ingot"));
            same(helper, "last for iron", ingot.subList(ingot.size() - 2, ingot.size()).stream()
                    .map(entry -> entry.ref().recipe().getPath()).collect(Collectors.toSet()),
                    Set.of("iron_ingot_from_iron_block", "iron_ingot_from_nuggets"));
            List<RecipeEntry> copper = index.makes(stack("copper_ingot"));
            Set<String> unpacked = copper.subList(copper.size() - 2, copper.size()).stream()
                    .map(entry -> entry.ref().recipe().getPath()).collect(Collectors.toSet());
            same(helper, "last for copper", unpacked, Set.of("copper_ingot", "copper_ingot_from_waxed_copper_block"));
            helper.succeed();
        });
        tests.put("renamed_item_is_made_like_a_plain_one", helper -> {
            RecipeIndex index = index(helper);
            ItemStack named = stack("piston");
            named.set(DataComponents.CUSTOM_NAME, Component.literal("Pusher"));
            helper.assertTrue(!index.makes(named).isEmpty(), "no recipe");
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

    private static List<RecipeEntry> all(GameTestHelper helper) {
        return RecipeSource.read(helper.getLevel().getRecipeManager().getRecipes(), helper.getLevel().enabledFeatures(), registries(helper));
    }

    private static RecipeIndex index(GameTestHelper helper) {
        return RecipeIndex.of(all(helper));
    }

    /** The vanilla recipe of this name. */
    private static RecipeEntry entry(GameTestHelper helper, String name) {
        RecipeEntry found = all(helper).stream().filter(entry -> entry.ref().equals(vanilla(name))).findFirst().orElse(null);
        helper.assertTrue(found != null, "no recipe " + name);
        return found;
    }

    private static RecipeShape shape(GameTestHelper helper, String name) {
        return entry(helper, name).shape();
    }

    private static CraftRecipe core(GameTestHelper helper, String name) {
        CraftRecipe recipe = BookList.toCore(entry(helper, name));
        helper.assertTrue(recipe != null, "no parts for " + name);
        return recipe;
    }

    private static RecipeEntry first(RecipeIndex index, String item) {
        return index.makes(stack(item)).stream().findFirst()
                .orElse(machine("nothing", stack("dirt")));
    }

    private static RecipeRef vanilla(String name) {
        return new RecipeRef(ResourceLocation.withDefaultNamespace(name), 0);
    }

    private static RecipeRef ref(String name) {
        return new RecipeRef(ResourceLocation.fromNamespaceAndPath("test", name), 0);
    }

    private static RecipeHolder<?> holder(String name, Recipe<?> recipe) {
        return new RecipeHolder<>(ref(name).recipe(), recipe);
    }

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(name));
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

    private static Slot slot(String... names) {
        return new Slot(Stream.of(names).map(RecipeTests::stack).toList(), List.of(), false);
    }

    private static Part part(String name, int count) {
        return new Part(Ingredient.of("minecraft:" + name), count, false);
    }

    private static RecipeEntry shapeless(String name, ItemStack result, Slot... ingredients) {
        return new RecipeEntry(ref(name), new RecipeShape(Kind.CRAFTING, 0, List.of(ingredients), List.of(result), stack("crafting_table")));
    }

    /** Of a kind that the game does not know. */
    private static RecipeEntry machine(String name, ItemStack result) {
        return new RecipeEntry(ref(name), new RecipeShape(Kind.OTHER, 0, List.of(), List.of(result), ItemStack.EMPTY));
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

    private static final class TestRecipe extends ShapelessRecipe {
        private final boolean broken;

        TestRecipe(boolean broken) {
            super("", CraftingBookCategory.MISC, new ItemStack(Items.STICK),
                    NonNullList.of(net.minecraft.world.item.crafting.Ingredient.EMPTY, net.minecraft.world.item.crafting.Ingredient.of(Items.DIRT)));
            this.broken = broken;
        }

        @Override
        public NonNullList<net.minecraft.world.item.crafting.Ingredient> getIngredients() {
            if (broken) {
                throw new IllegalStateException("broken on purpose");
            }
            return super.getIngredients();
        }
    }
}
