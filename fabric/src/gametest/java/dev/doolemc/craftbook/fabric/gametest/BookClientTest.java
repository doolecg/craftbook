package dev.doolemc.craftbook.fabric.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.CraftBookConfig;
import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.book.BookContents;
import dev.doolemc.craftbook.book.ItemList;
import dev.doolemc.craftbook.book.RecipeRef;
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
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.LecternBlockEntity;

/** Uses the book with the real mouse and keys, and takes pictures on the way. Places are those of the approved pictures. */
public final class BookClientTest implements FabricClientGameTest {
    private static final int GUI_SCALE = 3;

    private ClientGameTestContext context;
    private TestServerContext server;
    /** What a book calls the planks it has broken down. */
    private String planks;
    /** Collected, so that one run shows everything that is wrong. */
    private final List<String> problems = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext client) {
        context = client;
        client.runOnClient(minecraft -> minecraft.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0));
        guiScale(GUI_SCALE);
        settingsWithoutWorld();
        try (TestSingleplayerContext world = client.worldBuilder().create()) {
            server = world.getServer();
            command("gamemode survival @a");
            command("time set noon");
            command("gamerule show_advancement_messages false");
            command("clear @a");
            command("give @a doolemc_craftbook:craftbook");
            command("tp @a 0.5 -60 0.5 0 60");
            client.waitTicks(10);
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
        }
        onServer();
        onPlainServer();
        if (!problems.isEmpty()) {
            throw new AssertionError(String.join("\n", problems));
        }
    }

    /** Items cannot be used before a world is loaded, so there is no list to move. */
    private void settingsWithoutWorld() {
        context.setScreen(BookClientTest::settingsScreen);
        context.waitTicks(3);
        click(320, 122);
        check(screen() instanceof SettingsScreen, "Move list without a world opened " + screen());
        context.setScreen(TitleScreen::new);
    }

    private void recipes() {
        open();
        picture("0-open");
        click(210, 80);
        context.getInput().typeChars("PISTON");
        context.waitTicks(2);
        click(134, 106);
        point(20, 20);
        context.waitTicks(2);
        picture("1-recipes");
        // The iron ingot in the middle, and back.
        click(179, 175);
        context.waitTicks(2);
        picture("1b-ingredient");
        check(chosen().getItem().toString().endsWith("iron_ingot"), "the ingredient did not open but " + chosen());
        click(213, 253);
        check(chosen().getItem().toString().endsWith(":piston"), "Back went to " + chosen());
        addPiston();
    }

    private void addPiston() {
        click(168, 227);
        context.getInput().typeChars("2x07");
        click(250, 227);
        check(saved().equals(List.of("minecraft:piston 207")), "the book on the server holds " + saved());
        // Again with one stack more, which goes to the same row.
        context.getInput().holdShift();
        click(195, 227);
        context.getInput().releaseShift();
        click(250, 227);
        check(saved().equals(List.of("minecraft:piston 478")), "after adding again the book holds " + saved());
        click(486, 89);
        context.getInput().typeChars("207");
        context.waitTicks(5);
        check(saved().equals(List.of("minecraft:piston 207")), "after typing the book holds " + saved());
        // Picking something up while the field is empty must not fill it in again.
        click(20, 20);
        click(486, 89);
        context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
        command("give @a dirt");
        context.waitTicks(10);
        context.getInput().typeChars("207");
        context.waitTicks(5);
        check(saved().equals(List.of("minecraft:piston 207")), "after typing into the emptied field the book holds " + saved());
        command("clear @a dirt");
        // A hand is never still: the mouse moves a little while the button is down.
        click(20, 20);
        point(486, 89);
        context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
        point(487, 89);
        context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
        context.getInput().typeChars("207");
        context.waitTicks(5);
        check(saved().equals(List.of("minecraft:piston 207")), "after a click with a shaking hand the book holds " + saved());
    }

    private void list() {
        add("lectern", 64);
        add("hopper", 20);
        command("give @a oak_planks 640");
        command("give @a cobblestone 200");
        command("give @a iron_ingot 64");
        command("give @a redstone 207");
        command("give @a bookshelf 12");
        context.waitTicks(10);
        point(20, 20);
        context.waitTicks(2);
        picture("2-list");
        expect("621/621", "828/200", "307/64", "207/207", "256/0", "64/12", "20/0");
    }

    private void breakingDown() {
        command("clear @a oak_planks 580");
        command("give @a oak_log 30");
        context.waitTicks(10);
        click(400, 170);
        point(495, 162);
        context.waitTicks(2);
        picture("3-broken-down");
        expect("621/60", "141/30", "828/200", "307/64", "207/207", "256/0", "64/12", "20/0");
        planks = onServer(player -> player.getMainHandItem().get(ModContent.contents()).list().opened().getFirst().ingredient());
        // Another wood, and oak again.
        click(406, 157);
        check(lines().get(1).endsWith("/0"), "another wood should need logs that are not there: " + lines());
        click(395, 157);
        expect("621/60", "141/30", "828/200", "307/64", "207/207", "256/0", "64/12", "20/0");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        open();
        check(lines().get(1).equals("141/30"), "the book forgot what was broken down: " + lines());
        click(400, 162);
        expect("621/60", "828/200", "307/64", "207/207", "256/0", "64/12", "20/0");
    }

    private void reload() {
        command("reload");
        context.waitTicks(60);
        expect("621/60", "828/200", "307/64", "207/207", "256/0", "64/12", "20/0");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
    }

    private void onScreen() {
        command("tp @a 0.5 -60 0.5 0 0");
        command("item replace entity @a weapon.offhand from entity @p weapon.mainhand");
        command("item replace entity @a weapon.mainhand with air");
        context.waitTicks(15);
        picture("6-list-on-screen");
        context.getInput().pressKey(options -> options.keyToggleGui);
        context.waitTicks(2);
        picture("6b-hidden");
        context.getInput().pressKey(options -> options.keyToggleGui);
    }

    private void moving() {
        use();
        context.waitForScreen(BookScreen.class);
        click(491, 56);
        check(screen() instanceof MoveListScreen, "Move list opened " + screen());
        picture("7-moving");
        // From the right side to the upper left corner.
        point(560, 100);
        context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
        point(300, 60);
        context.waitTick();
        point(5, 5);
        context.waitTick();
        context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.getInput().scroll(-1);
        context.waitTicks(2);
        picture("8-moved");
        click(364, 296);
        check(screen() instanceof BookScreen, "Done went to " + screen());
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(3);
        picture("8b-small");
        ListPlace kept = CraftBookConfig.load(CraftBook.platform().configDir().resolve("doolemc_craftbook.json")).listPlace();
        check(kept.x() == 0 && kept.y() == 0 && kept.percent() == 67, "the file with the settings has the list at " + kept);
    }

    /** At the largest scale the book is larger than the window and has to shrink. */
    private void smallWindow() {
        guiScale(4);
        use();
        context.waitForScreen(BookScreen.class);
        context.waitTicks(3);
        picture("9-scale-4");
        // The mouse has to follow: the same screen pixels as at scale 3.
        context.getInput().setCursorPos(512 * GUI_SCALE, 89 * GUI_SCALE);
        context.waitTick();
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(5);
        check(saved().getFirst().equals("minecraft:piston 208"), "plus at scale 4 gave " + saved());
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        guiScale(GUI_SCALE);
    }

    private void missing() {
        server.runOnServer(minecraft -> {
            ServerPlayer player = minecraft.getPlayerList().getPlayers().getFirst();
            BookContents contents = player.getOffhandItem().get(ModContent.contents());
            List<BookContents.Saved> saved = new ArrayList<>(contents.list().saved().subList(0, 1));
            Identifier gone = Identifier.fromNamespaceAndPath("gonemod", "widget");
            saved.add(new BookContents.Saved(gone, CustomData.EMPTY, 3, new RecipeRef(gone, 0)));
            player.getOffhandItem().set(ModContent.contents(), BookContents.of(new ItemList(contents.list().id(), "", saved,
                    List.of(new BookContents.Opened(planks, new RecipeRef(gone, 0))))));
        });
        context.waitTicks(5);
        use();
        context.waitForScreen(BookScreen.class);
        point(20, 20);
        context.waitTicks(3);
        picture("5-missing");
        expect("624/60", "832/200", "208/64", "208/207");
        // They were broken down with a recipe that is gone, and can be again with another one.
        click(400, 162);
        expect("624/60", "141/30", "832/200", "208/64", "208/207");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
    }

    /** The recipe the player came from is gone after a reload. */
    private void recipeGone() {
        open();
        click(210, 80);
        context.getInput().typeChars("piston");
        context.waitTicks(2);
        click(134, 106);
        click(179, 175);
        RecipeIndex before = RecipeIndex.current();
        Collection<?> all = ((Map<?, ?>) field(before, "byRef")).values();
        context.runOnClient(minecraft -> current(RecipeIndex.of(all.stream().map(RecipeEntry.class::cast)
                .filter(entry -> !entry.ref().recipe().getPath().equals("piston")).toList(), minecraft.level.registryAccess())));
        context.waitTicks(3);
        click(213, 253);
        // It can still be gathered.
        check(chosen() != null && chosen().getItem().toString().endsWith(":piston"), "Back went to " + chosen());
        picture("5b-recipe-gone");
        context.runOnClient(minecraft -> current(before));
        context.waitTicks(3);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
    }

    private static void current(RecipeIndex index) {
        try {
            var field = RecipeIndex.class.getDeclaredField("current");
            field.setAccessible(true);
            field.set(null, index);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private void lectern() {
        command("setblock 0 -60 2 lectern[facing=north]");
        command("item replace entity @a weapon.mainhand from entity @p weapon.offhand");
        command("item replace entity @a weapon.offhand with air");
        command("tp @a 0.5 -60 0.5 0 35");
        context.waitTicks(10);
        use();
        context.waitTicks(10);
        use();
        context.waitForScreen(LecternBookScreen.class);
        context.waitTicks(5);
        point(20, 20);
        context.waitTicks(2);
        picture("4-lectern");
        List<String> before = lines();
        click(400, 162);
        check(before.equals(lines()), "a click changed the book on the lectern");
        click(213, 299);
        context.waitTicks(5);
        check(!(screen() instanceof LecternBookScreen), "the screen stayed after the book was taken");
        boolean left = server.computeOnServer(minecraft ->
                minecraft.overworld().getBlockEntity(new BlockPos(0, -60, 2)) instanceof LecternBlockEntity lectern && lectern.hasBook());
        check(!left && !saved().isEmpty(), "the book was not taken: " + saved());
    }

    /** The tabs of the creative menu on the left, and a second list on the right. */
    private void tabs() {
        // A book used on the lectern goes back on it.
        command("setblock 0 -60 2 air");
        command("tp @a 0.5 -60 0.5 0 60");
        context.waitTicks(10);
        open();
        click(161, 24);
        point(187, 24);
        context.waitTicks(2);
        picture("13-tab");
        click(210, 80);
        context.getInput().typeChars("#planks");
        point(20, 20);
        context.waitTicks(2);
        picture("13b-search");
        click(135, 24);
        List<String> first = saved();
        click(375, 24);
        click(350, 74);
        context.getInput().typeChars("Beacon");
        click(488, 74);
        add("beacon", 2);
        // Neither has a recipe, and the barrier is not in the creative menu either.
        add("barrier", 3);
        add("elytra", 1);
        check(lines().subList(3, lines().size()).equals(List.of("3/0", "1/0")), "before gathering the list says " + lines());
        command("give @a elytra");
        context.waitTicks(10);
        check(lines().subList(3, lines().size()).equals(List.of("3/0", "1/1")), "with the elytra the list says " + lines());
        check(contents().active() == 1 && contents().list().name().equals("Beacon"), "the second list is " + contents());
        point(375, 24);
        context.waitTicks(2);
        picture("14-second-list");
        // Deleting the active list makes another one active.
        context.getInput().holdShift();
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        context.waitTicks(5);
        context.getInput().releaseShift();
        check(contents().lists().size() == 1 && saved().equals(first), "after deleting the second list: " + contents());
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
    }

    private BookContents contents() {
        return onServer(player -> player.getMainHandItem().getOrDefault(ModContent.contents(), BookContents.EMPTY));
    }

    /** The list while the book is in no hand, the key for it, and what is said while gathering. */
    private void carried() {
        onServer(player -> {
            player.getInventory().clearContent();
            player.getInventory().setItem(20, OtherModPlaces.book("minecraft:piston", 1));
            return null;
        });
        command("tp @a 0.5 -60 0.5 0 0");
        context.waitTicks(10);
        check(listed().equals(List.of(1)), "from the inventory the list has " + listed());
        picture("15-in-inventory");
        for (boolean on : new boolean[] {false, true}) {
            context.getInput().pressKey(InputConstants.KEY_N);
            context.waitTicks(3);
            check(CraftBookConfig.load(CraftBook.platform().configDir().resolve("doolemc_craftbook.json")).list() == on, "the key did not switch the list to " + on);
        }
        command("give @a cobblestone 4");
        context.waitTicks(20);
        command("clear @a cobblestone");
        List.of("oak_planks 3", "iron_ingot 1", "redstone 1").forEach(items -> command("give @a " + items));
        context.waitTicks(20);
        // With the notes in the corner.
        context.takeScreenshot("15b-complete");
        int amount = 1;
        for (var place : OtherModPlaces.ALL.entrySet()) {
            int expected = ++amount;
            onServer(player -> {
                player.getInventory().clearContent();
                place.getValue().accept(player, OtherModPlaces.book("minecraft:piston", expected));
                return null;
            });
            context.waitTicks(20);
            check(listed().equals(List.of(expected)), place.getKey() + ": the list has " + listed());
            picture("16-" + place.getKey());
            CraftBook.LOGGER.info("LOOKED FOR THE BOOK IN {}", place.getKey());
        }
    }

    /** The amounts on the list the client shows. */
    private List<Integer> listed() {
        return context.computeOnClient(minecraft -> {
            try {
                var field = CraftBookClient.class.getDeclaredField("source");
                field.setAccessible(true);
                return ((ItemList) field(field.get(null), "list")).saved().stream().map(BookContents.Saved::amount).toList();
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
    }

    private void settings() {
        context.setScreen(BookClientTest::settingsScreen);
        context.waitTicks(3);
        picture("10-settings");
        click(320, 122);
        context.waitForScreen(MoveListScreen.class);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitForScreen(SettingsScreen.class);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitForScreen(null);
    }

    /** The way Mod Menu opens it when that is there: -Pmodmenu */
    private static Screen settingsScreen() {
        if (!FabricLoader.getInstance().isModLoaded("modmenu")) {
            return new SettingsScreen(null);
        }
        try {
            return (Screen) Class.forName("com.terraformersmc.modmenu.ModMenu").getMethod("getConfigScreen", String.class, Screen.class)
                    .invoke(null, CraftBook.MOD_ID, null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** Looks up something of another mod when that is there. Nothing is saved. */
    private void otherMods() {
        if (FabricLoader.getInstance().isModLoaded("computercraft")) {
            click(210, 80);
            context.getInput().typeChars("monitor");
            context.waitTicks(2);
            click(134, 106);
            check(chosen().getItem().toString().startsWith("computercraft:"), "a search for monitor found " + chosen());
            point(20, 20);
            picture("1c-computercraft");
        }
    }

    /** Without the notes about new recipes, which cover the book. */
    private void picture(String name) {
        context.runOnClient(minecraft -> minecraft.gui.toastManager().clear());
        context.takeScreenshot(name);
    }

    private void onServer() {
        Properties properties = new Properties();
        properties.setProperty("online-mode", "false");
        try (TestDedicatedServerContext dedicated = context.worldBuilder().createServer(properties); var connection = dedicated.connect()) {
            server = dedicated;
            command("give @a doolemc_craftbook:craftbook");
            context.waitTicks(10);
            open();
            add("piston", 207);
            picture("11-server");
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        }
    }

    /** Joins a server without the mod, when there is one: CRAFTBOOK_PLAIN_SERVER=localhost:25565 */
    private void onPlainServer() {
        String address = System.getenv("CRAFTBOOK_PLAIN_SERVER");
        if (address == null) {
            return;
        }
        context.runOnClient(minecraft -> ConnectScreen.startConnecting(minecraft.gui.screen(), minecraft, ServerAddress.parseString(address),
                new ServerData("Plain", address, ServerData.Type.OTHER), false, null));
        context.waitFor(minecraft -> minecraft.player != null && minecraft.gui.screen() == null, 600);
        context.waitTicks(40);
        picture("12-plain-server");
        check(context.computeOnClient(minecraft -> minecraft.player != null), "the client lost the plain server");
        int left = context.computeOnClient(minecraft -> RecipeIndex.current().items().size());
        check(left == 0, left + " items of the server before are still there");
        context.runOnClient(minecraft -> minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE));
        context.waitTicks(5);
        context.setScreen(TitleScreen::new);
    }

    private void add(String item, int amount) {
        click(210, 80);
        context.getInput().typeChars(item);
        context.waitTicks(2);
        click(134, 106);
        click(168, 227);
        context.getInput().typeChars(String.valueOf(amount));
        click(250, 227);
        check(saved().getLast().equals("minecraft:" + item + " " + amount), "the book on the server holds " + saved());
    }

    private void open() {
        use();
        context.waitForScreen(BookScreen.class);
        context.waitTicks(5);
    }

    private void use() {
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        context.waitTicks(3);
    }

    /** In GUI pixels of the approved pictures. */
    private void point(int x, int y) {
        context.getInput().setCursorPos((x + 0.5) * GUI_SCALE, (y + 0.5) * GUI_SCALE);
        context.waitTick();
    }

    private void click(int x, int y) {
        point(x, y);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(4);
    }

    private void guiScale(int scale) {
        context.runOnClient(minecraft -> {
            minecraft.options.guiScale().set(scale);
            minecraft.resizeGui();
        });
    }

    private void command(String command) {
        server.runCommand(command);
    }

    private Screen screen() {
        return context.computeOnClient(minecraft -> minecraft.gui.screen());
    }

    private <T> T onServer(Function<ServerPlayer, T> question) {
        return server.computeOnServer(minecraft -> question.apply(minecraft.getPlayerList().getPlayers().getFirst()));
    }

    /** What the book holds on the server. */
    private List<String> saved() {
        return onServer(player -> player.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.is(ModContent.book())).findFirst()
                .orElse(player.getOffhandItem()).getOrDefault(ModContent.contents(), BookContents.EMPTY)
                .list().saved().stream().map(row -> row.id() + " " + row.amount()).toList());
    }

    private ItemStack chosen() {
        return (ItemStack) field(field(screen(), BookScreen.class, "recipes"), "chosen");
    }

    /** The totals the open book shows, as need/have. */
    private List<String> lines() {
        Object view = field(field(screen(), BookScreen.class, "list"), "view");
        return ((List<?>) field(view, "totals")).stream().map(row -> (Line) field(row, "line")).map(line -> line.need() + "/" + line.have()).toList();
    }

    private void expect(String... lines) {
        check(lines().equals(List.of(lines)), "the list says " + lines() + " and not " + List.of(lines));
    }

    private static Object field(Object owner, String name) {
        return field(owner, owner.getClass(), name);
    }

    private static Object field(Object owner, Class<?> type, String name) {
        try {
            var field = type.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(owner);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private void check(boolean fine, String problem) {
        if (!fine) {
            picture("failed");
            problems.add(problem);
        }
    }
}
