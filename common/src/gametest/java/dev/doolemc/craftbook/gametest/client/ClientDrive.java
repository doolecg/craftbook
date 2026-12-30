package dev.doolemc.craftbook.gametest.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.CraftBookConfig;
import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.book.BookContents;
import dev.doolemc.craftbook.book.RecipeRef;
import dev.doolemc.craftbook.book.ItemList;
import dev.doolemc.craftbook.client.BookScreen;
import dev.doolemc.craftbook.client.CraftBookClient;
import dev.doolemc.craftbook.client.LecternBookScreen;
import dev.doolemc.craftbook.client.MoveListScreen;
import dev.doolemc.craftbook.client.SettingsScreen;
import dev.doolemc.craftbook.core.Line;
import dev.doolemc.craftbook.core.ListPlace;
import dev.doolemc.craftbook.gametest.OtherModPlaces;
import dev.doolemc.craftbook.recipe.RecipeEntry;
import dev.doolemc.craftbook.recipe.RecipeIndex;
import java.lang.invoke.MethodType;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Neither loader can test a client in this version of the game, so this uses the book in a real client, takes pictures
 * and closes the game. Started by {@code runClientDrive}, or {@code runClientJoin} for a server. The log says whether it
 * passed. Places are those of the approved pictures.
 */
public final class ClientDrive {
    private static final int LOADING_TICKS = 100;
    private static final int GUI_SCALE = 3;
    /** How long it may take to get into the world. */
    private static final int JOIN_TICKS = 800;
    /** How long the server may take to answer. */
    private static final int ANSWER_TICKS = 40;

    /** What is different on the two loaders. */
    public interface Loader {
        String name();

        boolean isLoaded(String mod);

        /** The way the player opens the settings. */
        Screen settings();

        /** What a method of {@link MouseHandler} is called while the game runs. */
        String mouseMethod(String name, String descriptor);
    }

    /** @param tries how many ticks in a row the action is tried until it no longer fails */
    private record Step(int delay, Runnable action, int tries) {
    }

    private final Loader loader;
    private final BooleanSupplier serverHasMod;
    private final Queue<Step> steps = new ArrayDeque<>();
    private int wait = LOADING_TICKS;
    private int outside;
    /** Of the current step. */
    private int failures;
    /** What a book calls the planks it has broken down. */
    private String planks;
    private RecipeIndex before;

    private ClientDrive(Loader loader, BooleanSupplier serverHasMod) {
        this.loader = loader;
        this.serverHasMod = serverHasMod;
    }

    /** @return what to do in every tick of the client, or null when nothing is to be driven */
    public static Runnable start(Loader loader, BooleanSupplier serverHasMod) {
        String mode = System.getProperty("craftbook.drive");
        if (mode == null) {
            return null;
        }
        ClientDrive drive = new ClientDrive(loader, serverHasMod);
        if (mode.equals("join")) {
            drive.join();
        } else {
            drive.script();
        }
        return drive::tick;
    }

    private void script() {
        then(20, () -> {
            guiScale(GUI_SCALE);
            Minecraft.getInstance().options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
            command("gamemode survival @a");
            command("difficulty peaceful");
            command("gamerule announceAdvancements false");
            command("time set noon");
            command("clear @a");
            command("setblock 0 -60 2 air");
            command("item replace entity @a weapon.mainhand with doolemc_craftbook:craftbook");
            command("tp @a 0.5 -60 0.5 0 60");
        });
        recipes();
        list();
        otherMods();
        breakingDown();
        reload();
        onScreen();
        moving();
        smallWindow();
        missing();
        recipeGone();
        lectern();
        tabs();
        carried();
        settings();
        finish();
    }

    private void recipes() {
        open();
        picture("0-open");
        click(210, 80);
        type("PISTON");
        click(134, 106);
        point(20, 20);
        picture("1-recipes");
        // The iron ingot in the middle, and back.
        click(179, 175);
        picture("1b-ingredient");
        then(1, () -> check(chosen().getItem().toString().endsWith("iron_ingot"), "the ingredient did not open but " + chosen()));
        click(213, 253);
        then(1, () -> check(chosen().getItem().toString().endsWith(":piston"), "Back went to " + chosen()));
        click(168, 227);
        type("2x07");
        click(250, 227);
        expectSaved("minecraft:piston 207");
        // Again, which goes to the same row.
        click(250, 227);
        expectSaved("minecraft:piston 414");
        click(486, 89);
        type("207");
        expectSaved("minecraft:piston 207");
        // Picking something up while the field is empty must not fill it in again.
        click(20, 20);
        click(486, 89);
        key(InputConstants.KEY_BACKSPACE);
        then(10, () -> command("give @a dirt"));
        type("207");
        expectSaved("minecraft:piston 207");
        then(1, () -> command("clear @a dirt"));
        // The second click puts the cursor somewhere in the number.
        click(20, 20);
        click(486, 89);
        click(486, 89);
        type("1");
        eventually(() -> check(saved().getFirst().length() == "minecraft:piston 2107".length(), "after a second click the book holds " + saved()));
        click(20, 20);
        click(486, 89);
        type("207");
        expectSaved("minecraft:piston 207");
        // One more and one less.
        click(512, 89);
        expectSaved("minecraft:piston 208");
        click(459, 89);
        expectSaved("minecraft:piston 207");
    }

    private void list() {
        add("lectern", 64);
        add("hopper", 20);
        then(10, () -> {
            command("give @a oak_planks 640");
            command("give @a cobblestone 200");
            command("give @a iron_ingot 64");
            command("give @a redstone 207");
            command("give @a bookshelf 12");
        });
        point(20, 20);
        expect("621/621", "828/200", "307/64", "207/207", "256/0", "64/12", "20/0");
        picture("2-list");
    }

    /** Looks up something of each of these mods that is in the mods folder. Nothing is saved. */
    private void otherMods() {
        Map.of("ae2", "inscriber", "computercraft", "monitor").forEach((mod, item) -> {
            if (loader.isLoaded(mod)) {
                click(210, 80);
                type(item);
                click(134, 106);
                then(1, () -> check(chosen().getItem().toString().startsWith(mod), "a search for " + item + " found " + chosen()));
                point(20, 20);
                picture("1c-" + mod);
            }
        });
    }

    private void breakingDown() {
        then(10, () -> {
            command("clear @a oak_planks 580");
            command("give @a oak_log 30");
        });
        click(400, 170);
        point(495, 162);
        picture("3-broken-down");
        expect("621/60", "141/30", "828/200", "307/64", "207/207", "256/0", "64/12", "20/0");
        then(1, () -> planks = contents().list().opened().getFirst().ingredient());
        // Another wood, and oak again.
        click(406, 157);
        eventually(() -> check(lines().get(1).endsWith("/0"), "another wood should need logs that are not there: " + lines()));
        click(395, 157);
        expect("621/60", "141/30", "828/200", "307/64", "207/207", "256/0", "64/12", "20/0");
        escape();
        open();
        then(1, () -> check(lines().get(1).equals("141/30"), "the book forgot what was broken down: " + lines()));
        click(400, 162);
        expect("621/60", "828/200", "307/64", "207/207", "256/0", "64/12", "20/0");
    }

    private void reload() {
        then(1, () -> before = RecipeIndex.current());
        then(1, () -> command("reload"));
        steps.add(new Step(1, () -> check(RecipeIndex.current() != before, "the recipes did not arrive again"), 200));
        expect("621/60", "828/200", "307/64", "207/207", "256/0", "64/12", "20/0");
        escape();
    }

    private void onScreen() {
        then(15, () -> {
            command("tp @a 0.5 -60 0.5 0 0");
            command("item replace entity @a weapon.offhand from entity @p weapon.mainhand");
            command("item replace entity @a weapon.mainhand with air");
        });
        picture("6-list-on-screen");
        then(5, ClientDrive::hideEverything);
        picture("6b-hidden");
        then(5, ClientDrive::hideEverything);
    }

    private void moving() {
        open();
        click(491, 56);
        then(1, () -> check(screen() instanceof MoveListScreen, "Move list opened " + screen()));
        // An earlier run may have left the list somewhere else.
        click(276, 296);
        picture("7-moving");
        // From the right side to the upper left corner.
        point(560, 100);
        then(2, () -> button(InputConstants.PRESS));
        point(300, 60);
        point(5, 5);
        then(2, () -> button(InputConstants.RELEASE));
        then(2, () -> mouse("onScroll", 0.0, -1.0));
        picture("8-moved");
        click(364, 296);
        then(1, () -> check(screen() instanceof BookScreen, "Done went to " + screen()));
        escape();
        picture("8b-small");
        then(1, () -> {
            ListPlace kept = CraftBookConfig.load(CraftBook.platform().configDir().resolve("doolemc_craftbook.json")).listPlace();
            check(kept.x() == 0 && kept.y() == 0 && kept.percent() == 67, "the file with the settings has the list at " + kept);
        });
    }

    /** At the largest scale the book is larger than the window and has to shrink. */
    private void smallWindow() {
        then(3, () -> guiScale(4));
        open();
        picture("9-scale-4");
        // The mouse has to follow: the same screen pixels as at scale 3.
        click(512, 89);
        expectFirst("minecraft:piston 208");
        // A tooltip on an item, which must not leave the window.
        point(395, 162);
        picture("9b-tooltip");
        escape();
        then(3, () -> guiScale(GUI_SCALE));
    }

    private void missing() {
        then(5, () -> server().execute(() -> {
            ServerPlayer player = server().getPlayerList().getPlayers().getFirst();
            BookContents contents = player.getOffhandItem().get(ModContent.contents());
            List<BookContents.Saved> saved = new ArrayList<>(contents.list().saved().subList(0, 1));
            ResourceLocation gone = ResourceLocation.fromNamespaceAndPath("gonemod", "widget");
            saved.add(new BookContents.Saved(gone, CustomData.EMPTY, 3, new RecipeRef(gone, 0)));
            player.getOffhandItem().set(ModContent.contents(), contents.with(0, new ItemList(contents.list().id(), "",
                    saved, List.of(new BookContents.Opened(planks, new RecipeRef(gone, 0))))));
        }));
        open();
        point(20, 20);
        picture("5-missing");
        expect("624/60", "832/200", "208/64", "208/207");
        // They were broken down with a recipe that is gone, and can be again with another one.
        click(400, 162);
        expect("624/60", "141/30", "832/200", "208/64", "208/207");
        escape();
    }

    /** The recipe the player came from is gone after a reload. */
    private void recipeGone() {
        open();
        click(210, 80);
        type("piston");
        click(134, 106);
        click(179, 175);
        then(3, () -> {
            before = RecipeIndex.current();
            Collection<?> all = ((Map<?, ?>) field(before, "byRef")).values();
            current(RecipeIndex.of(all.stream().map(RecipeEntry.class::cast)
                    .filter(entry -> !entry.ref().recipe().getPath().equals("piston")).toList()));
        });
        click(213, 253);
        // It can still be gathered.
        then(1, () -> check(chosen() != null && chosen().getItem().toString().endsWith("piston"), "Back went to " + chosen()));
        then(3, () -> current(before));
        escape();
    }

    private void lectern() {
        then(20, () -> {
            command("setblock 0 -60 2 lectern[facing=north]");
            command("item replace entity @a weapon.mainhand from entity @p weapon.offhand");
            command("item replace entity @a weapon.offhand with air");
            command("tp @a 0.5 -60 0.5 0 35");
        });
        use();
        then(10, () -> {
        });
        use();
        eventually(() -> check(screen() instanceof LecternBookScreen, "the lectern opened " + screen()));
        expect("624/60", "141/30", "832/200", "208/64", "208/207");
        point(20, 20);
        picture("4-lectern");
        click(400, 162);
        expect("624/60", "141/30", "832/200", "208/64", "208/207");
        click(213, 299);
        eventually(() -> check(!(screen() instanceof LecternBookScreen) && saved().size() == 2, "after taking the book: " + screen() + saved()));
    }

    /** The tabs of the creative menu on the left, and a second list on the right. */
    private void tabs() {
        then(20, () -> {
            command("setblock 0 -60 2 air");
            command("tp @a 0.5 -60 0.5 0 60");
        });
        open();
        click(135, 24);
        point(20, 20);
        picture("13-everything");
        click(161, 24);
        point(187, 24);
        picture("13-tab");
        click(311, 27);
        point(20, 20);
        picture("13-more-tabs");
        click(115, 27);
        for (String search : List.of("#planks", "@minecraft")) {
            click(210, 80);
            type(search);
            then(1, () -> check(!((List<?>) field(field(screen(), BookScreen.class, "recipes"), "found")).isEmpty(), "nothing was found for " + search));
            point(20, 20);
            picture("13b-search-" + search.replaceAll("[^a-z]", ""));
            click(135, 24);
        }
        click(375, 24);
        click(350, 74);
        type("Beacon");
        click(488, 74);
        add("beacon", 2);
        // Neither has a recipe, and the barrier is not in the creative menu either.
        add("barrier", 3);
        add("elytra", 1);
        then(5, () -> command("give @a elytra"));
        then(10, () -> {
        });
        then(1, () -> check(contents().active() == 1 && contents().list().name().equals("Beacon"), "the second list is " + contents()));
        point(375, 24);
        picture("14-second-list");
        // Ticked off by hand, and back.
        rightClick(400, 192);
        picture("14b-ticked-by-hand");
        rightClick(400, 192);
        // Deleting the active list makes the other one active. Shift cannot be held down here, so it is asked directly.
        then(3, ClientDrive::deleteSecondList);
        eventually(() -> check(contents().lists().size() == 1 && saved().size() == 2, "after deleting the second list: " + contents()));
        escape();
    }

    private static void deleteSecondList() {
        try {
            var method = BookScreen.class.getDeclaredMethod("deleteList", double.class, double.class);
            method.setAccessible(true);
            check((boolean) method.invoke(screen(), 375.0, 24.0), "there was no list to delete");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The list while the book is in no hand, the key for it, and what is said while gathering. */
    private void carried() {
        then(10, () -> {
            command("tp @a 0.5 -60 0.5 0 0");
            carry((player, book) -> player.getInventory().setItem(20, book), 1);
        });
        eventually(() -> check(listed().equals(List.of(1)), "from the inventory the list has " + listed()));
        picture("15-in-inventory");
        for (boolean on : new boolean[] {false, true}) {
            then(3, () -> KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(InputConstants.KEY_N)));
            then(3, () -> check(CraftBookConfig.load(CraftBook.platform().configDir().resolve("doolemc_craftbook.json")).list() == on,
                    "the key did not switch the list to " + on));
        }
        then(20, () -> command("give @a cobblestone 4"));
        then(20, () -> {
            command("clear @a cobblestone");
            List.of("oak_planks 3", "iron_ingot 1", "redstone 1").forEach(items -> command("give @a " + items));
        });
        // With the notes in the corner.
        then(1, () -> grab("15b-complete"));
        int amount = 1;
        for (var place : OtherModPlaces.ALL.entrySet()) {
            int expected = ++amount;
            then(5, () -> carry(place.getValue(), expected));
            eventually(() -> check(listed().equals(List.of(expected)), place.getKey() + ": the list has " + listed()));
            picture("16-" + place.getKey());
            then(1, () -> CraftBook.LOGGER.info("FOUND THE BOOK IN {}", place.getKey()));
        }
    }

    private static void carry(BiConsumer<ServerPlayer, ItemStack> place, int amount) {
        server().execute(() -> {
            ServerPlayer player = server().getPlayerList().getPlayers().getFirst();
            player.getInventory().clearContent();
            place.accept(player, OtherModPlaces.book("minecraft:piston", amount));
        });
    }

    /** The amounts on the list the client shows. */
    private static List<Integer> listed() {
        Object source = field(null, CraftBookClient.class, "source");
        return source == null ? List.of() : ((ItemList) field(source, "list")).saved().stream().map(BookContents.Saved::amount).toList();
    }

    private void settings() {
        then(3, () -> Minecraft.getInstance().setScreen(loader.settings()));
        picture("10-settings");
        click(320, 122);
        then(1, () -> check(screen() instanceof MoveListScreen, "Move list in the settings opened " + screen()));
        escape();
        then(1, () -> check(screen() instanceof SettingsScreen, "Escape went to " + screen()));
        escape();
    }

    /** On a server with the mod, someone has to give this player a book from the console. */
    private void join() {
        then(5, () -> {
            boolean known = serverHasMod.getAsBoolean();
            int items = RecipeIndex.current().items().size();
            CraftBook.LOGGER.info("JOINED a server with CraftBook: {}, items with recipes: {}", known, items);
            check(items > 0, "there are no recipes");
            if (known) {
                onServerWithMod();
            } else {
                picture("12-plain-server");
                finish();
            }
        });
    }

    private void onServerWithMod() {
        steps.add(new Step(5, () -> check(Minecraft.getInstance().player.getMainHandItem().is(ModContent.book()), "no book was given"), 600));
        open();
        enter("piston", 207);
        expect("621/0", "828/0", "207/0", "207/0");
        // The names of groups are not sent, so they have to be found again.
        then(1, () -> check(((List<?>) field(field(screen(), BookScreen.class, "list"), "view", "totals")).getFirst().toString()
                .contains("doolemc_craftbook.group.minecraft.planks"), "the planks have lost their name"));
        picture("11-server");
        escape();
        finish();
    }

    private void finish() {
        then(2, () -> {
            CraftBook.LOGGER.info("CLIENT DRIVE PASSED");
            Minecraft.getInstance().stop();
        });
    }

    private void add(String item, int amount) {
        enter(item, amount);
        eventually(() -> check(!saved().isEmpty() && saved().getLast().equals("minecraft:" + item + " " + amount), "the book on the server holds " + saved()));
    }

    private void enter(String item, int amount) {
        click(210, 80);
        type(item);
        click(134, 106);
        click(168, 227);
        type(String.valueOf(amount));
        click(250, 227);
    }

    private void expectSaved(String... rows) {
        eventually(() -> check(saved().equals(List.of(rows)), "the book on the server holds " + saved() + " and not " + List.of(rows)));
    }

    private void expectFirst(String row) {
        eventually(() -> check(saved().getFirst().equals(row), "the book on the server holds " + saved()));
    }

    /** The totals the open book shows, as need/have. */
    private void expect(String... lines) {
        eventually(() -> check(lines().equals(List.of(lines)), "the list says " + lines() + " and not " + List.of(lines)));
    }

    private void type(String text) {
        then(3, () -> text.chars().forEach(letter -> screen().charTyped((char) letter, 0)));
    }

    private void key(int key) {
        then(2, () -> screen().keyPressed(key, 0, 0));
    }

    private void open() {
        use();
        eventually(() -> check(screen() instanceof BookScreen, "using the book opened " + screen()));
        then(5, () -> {
        });
    }

    private void use() {
        then(3, () -> KeyMapping.click(InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_RIGHT)));
    }

    private void escape() {
        then(5, () -> screen().keyPressed(InputConstants.KEY_ESCAPE, 0, 0));
    }

    /** What F1 does, and does again. */
    private static void hideEverything() {
        var options = Minecraft.getInstance().options;
        options.hideGui = !options.hideGui;
    }

    private static void guiScale(int scale) {
        Minecraft.getInstance().options.guiScale().set(scale);
        Minecraft.getInstance().resizeDisplay();
    }

    /** In GUI pixels of the approved pictures. */
    private void point(int x, int y) {
        then(2, () -> move(x, y));
    }

    private void click(int x, int y) {
        then(2, () -> {
            move(x, y);
            button(InputConstants.PRESS);
            button(InputConstants.RELEASE);
        });
    }

    private void move(int x, int y) {
        mouse("onMove", (x + 0.5) * GUI_SCALE, (y + 0.5) * GUI_SCALE);
    }

    private void rightClick(int x, int y) {
        then(2, () -> {
            move(x, y);
            button(InputConstants.MOUSE_BUTTON_RIGHT, InputConstants.PRESS);
            button(InputConstants.MOUSE_BUTTON_RIGHT, InputConstants.RELEASE);
        });
    }

    private void button(int action) {
        button(InputConstants.MOUSE_BUTTON_LEFT, action);
    }

    private void button(int button, int action) {
        mouse("onPress", button, action, 0);
    }

    /** What the window calls. These methods are private. */
    private void mouse(String name, Object... values) {
        List<Object> all = new ArrayList<>(List.of(values));
        all.addFirst(Minecraft.getInstance().getWindow().getWindow());
        MethodType type = MethodType.methodType(void.class)
                .appendParameterTypes(all.stream().<Class<?>>map(Object::getClass).toList()).unwrap();
        try {
            var method = MouseHandler.class.getDeclaredMethod(loader.mouseMethod(name, type.descriptorString()), type.parameterArray());
            method.setAccessible(true);
            method.invoke(Minecraft.getInstance().mouseHandler, all.toArray());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Runs the action, then waits before the next one. */
    private void then(int ticksAfter, Runnable action) {
        steps.add(new Step(ticksAfter, action, 1));
    }

    /** Waits for something the server does. */
    private void eventually(Runnable check) {
        steps.add(new Step(1, check, ANSWER_TICKS));
    }

    private void tick() {
        if (Minecraft.getInstance().player == null) {
            if (++outside == JOIN_TICKS) {
                CraftBook.LOGGER.error("CLIENT DRIVE FAILED: not in a world, the screen is {}", screen());
                Minecraft.getInstance().stop();
            }
            return;
        }
        if (steps.isEmpty() || --wait > 0) {
            return;
        }
        Step step = steps.element();
        wait = step.delay();
        try {
            step.action().run();
            steps.remove();
            failures = 0;
        } catch (AssertionError | RuntimeException e) {
            if (++failures < step.tries()) {
                wait = 1;
                return;
            }
            CraftBook.LOGGER.error("CLIENT DRIVE FAILED: {}", e.toString());
            take("failed");
            steps.clear();
            failures = 0;
            steps.add(new Step(1, () -> Minecraft.getInstance().stop(), 1));
            wait = 5;
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static Screen screen() {
        return Minecraft.getInstance().screen;
    }

    private static MinecraftServer server() {
        return Minecraft.getInstance().getSingleplayerServer();
    }

    private static void command(String command) {
        server().execute(() -> server().getCommands().performPrefixedCommand(server().createCommandSourceStack(), command));
    }

    /** What the book holds on the server. */
    private static BookContents contents() {
        return server().submit(() -> {
            ServerPlayer player = server().getPlayerList().getPlayers().getFirst();
            return player.getInventory().items.stream().filter(stack -> stack.is(ModContent.book())).findFirst()
                    .orElse(player.getOffhandItem()).getOrDefault(ModContent.contents(), BookContents.EMPTY);
        }).join();
    }

    private static List<String> saved() {
        return contents().list().saved().stream().map(row -> row.id() + " " + row.amount()).toList();
    }

    private static ItemStack chosen() {
        return (ItemStack) field(field(screen(), BookScreen.class, "recipes"), "chosen");
    }

    private static List<String> lines() {
        return ((List<?>) field(field(screen(), BookScreen.class, "list"), "view", "totals")).stream()
                .map(row -> (Line) field(row, "line")).map(line -> line.need() + "/" + line.have()).toList();
    }

    private static Object field(Object owner, String... names) {
        for (String name : names) {
            owner = field(owner, owner.getClass(), name);
        }
        return owner;
    }

    private static Object field(Object owner, Class<?> type, String name) {
        try {
            var field = type.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(owner);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void current(RecipeIndex index) {
        try {
            var field = RecipeIndex.class.getDeclaredField("current");
            field.setAccessible(true);
            field.set(null, index);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private void picture(String name) {
        then(3, () -> {
        });
        then(1, () -> take(name));
    }

    /** Without the notes about new recipes, which cover the book. */
    private void take(String name) {
        Minecraft.getInstance().getToasts().clear();
        grab(name);
    }

    private void grab(String name) {
        Minecraft minecraft = Minecraft.getInstance();
        Screenshot.grab(minecraft.gameDirectory, loader.name() + "-" + name + ".png", minecraft.getMainRenderTarget(), message -> {
        });
    }
}
