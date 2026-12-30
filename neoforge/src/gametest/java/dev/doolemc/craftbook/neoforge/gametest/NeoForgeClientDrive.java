package dev.doolemc.craftbook.neoforge.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.CraftBookConfig;
import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.book.BookContents;
import dev.doolemc.craftbook.book.ItemList;
import dev.doolemc.craftbook.client.BookScreen;
import dev.doolemc.craftbook.client.CraftBookClient;
import dev.doolemc.craftbook.client.Keys;
import dev.doolemc.craftbook.client.LecternBookScreen;
import dev.doolemc.craftbook.client.MoveListScreen;
import dev.doolemc.craftbook.gametest.OtherModPlaces;
import dev.doolemc.craftbook.network.EditPayload;
import dev.doolemc.craftbook.recipe.RecipeIndex;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/**
 * NeoForge has no client test API like Fabric's, so this plays the main steps in a real client, takes pictures and
 * closes the game. Started by {@code runClientDrive}, or {@code runClientJoin} for a server. The log says whether it passed. The Fabric test goes further.
 */
@Mod(value = NeoForgeGameTests.MOD_ID, dist = Dist.CLIENT)
public final class NeoForgeClientDrive {
    private static final int LOADING_TICKS = 100;
    private static final int GUI_SCALE = 3;
    /** How long it may take to get into the world. */
    private static final int JOIN_TICKS = 800;
    /** How long the server may take to answer. */
    private static final int ANSWER_TICKS = 40;

    /** @param tries how many ticks in a row the action is tried until it no longer fails */
    private record Step(int delay, Runnable action, int tries) {
    }

    private final Queue<Step> steps = new ArrayDeque<>();
    private int wait = LOADING_TICKS;
    private int outside;
    /** Of the current step. */
    private int failures;

    public NeoForgeClientDrive() {
        String drive = System.getProperty("craftbook.drive");
        if (drive == null) {
            return;
        }
        if (drive.equals("join")) {
            join();
        } else {
            script();
        }
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> tick());
    }

    private void script() {
        then(20, () -> {
            Minecraft.getInstance().options.guiScale().set(GUI_SCALE);
            Minecraft.getInstance().options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
            Minecraft.getInstance().resizeGui();
            command("gamemode survival @a");
            command("gamerule show_advancement_messages false");
            command("time set noon");
            command("clear @a");
            command("setblock 0 -60 2 air");
            command("item replace entity @a weapon.mainhand with doolemc_craftbook:craftbook");
            command("tp @a 0.5 -60 0.5 0 60");
        });
        use();
        eventually(() -> check(screen() instanceof BookScreen, "using the book opened " + screen()));
        add("piston", 207);
        add("lectern", 64);
        add("hopper", 20);
        then(10, () -> {
            command("give @a oak_planks 60");
            command("give @a cobblestone 200");
            command("give @a redstone 207");
            command("give @a oak_log 30");
        });
        click(400, 170);
        then(3, () -> point(495, 162));
        then(5, () -> picture("neoforge-1-book"));
        eventually(() -> check(contents().list().opened().size() == 1, "broken down on the server: " + contents().list().opened()));
        otherMods();
        tabs();
        then(5, this::escape);
        then(20, () -> {
            command("tp @a 0.5 -60 0.5 0 0");
            command("item replace entity @a weapon.offhand from entity @p weapon.mainhand");
            command("item replace entity @a weapon.mainhand with air");
        });
        then(5, () -> picture("neoforge-2-list-on-screen"));
        then(5, NeoForgeClientDrive::hideEverything);
        then(5, () -> picture("neoforge-2b-hidden"));
        then(5, NeoForgeClientDrive::hideEverything);
        then(3, () -> Minecraft.getInstance().setScreen(ModList.get().getModContainerById(CraftBook.MOD_ID).orElseThrow()
                .getCustomExtension(IConfigScreenFactory.class).orElseThrow()
                .createScreen(ModList.get().getModContainerById(CraftBook.MOD_ID).orElseThrow(), null)));
        then(5, () -> picture("neoforge-3-settings"));
        then(3, () -> Minecraft.getInstance().setScreen(new MoveListScreen(null)));
        then(3, () -> mouse("onScroll", new Class<?>[] {long.class, double.class, double.class},
                Minecraft.getInstance().getWindow().handle(), 0.0, -1.0));
        then(5, () -> picture("neoforge-4-moving"));
        then(5, this::escape);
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
        then(5, () -> point(20, 20));
        then(5, () -> picture("neoforge-5-lectern"));
        click(213, 299);
        eventually(() -> check(!(screen() instanceof LecternBookScreen) && saved().size() == 3, "after taking the book: " + screen() + saved()));
        carried();
        finish();
    }

    /** The list while the book is in no hand, the key for it, and what is said while gathering. */
    private void carried() {
        then(10, () -> {
            command("setblock 0 -60 2 air");
            command("tp @a 0.5 -60 0.5 0 0");
            command("item replace entity @a inventory.20 from entity @p weapon.mainhand");
            command("item replace entity @a weapon.mainhand with air");
            command("give @a iron_ingot 243");
        });
        eventually(() -> check(listed().equals(List.of(207, 64, 20)), "from the inventory the list has " + listed()));
        then(5, () -> picture("neoforge-8-in-inventory"));
        then(3, () -> KeyMapping.click(Keys.list().getKey()));
        then(3, () -> check(!savedSettings().list(), "the key did not switch the list off"));
        then(3, () -> picture("neoforge-8b-switched-off"));
        then(3, () -> KeyMapping.click(Keys.list().getKey()));
        then(3, () -> check(savedSettings().list(), "the key did not switch the list on"));
        then(25, () -> command("give @a iron_ingot 64"));
        then(5, () -> grab("neoforge-8c-gathered"));
        then(120, () -> List.of("oak_log 111", "cobblestone 628", "oak_slab 256", "bookshelf 64", "chest 20").forEach(items -> command("give @a " + items)));
        then(5, () -> grab("neoforge-8d-complete"));
        then(10, () -> command("give @a piston 207"));
        then(5, () -> picture("neoforge-8e-made"));
        then(10, () -> List.of("cobblestone", "iron_ingot", "redstone").forEach(item -> command("clear @a " + item)));
        then(5, () -> picture("neoforge-8f-ticks-stay"));
        int amount = 0;
        for (var place : OtherModPlaces.ALL.entrySet()) {
            int expected = ++amount;
            then(5, () -> server().execute(() -> {
                ServerPlayer player = server().getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                place.getValue().accept(player, OtherModPlaces.book("minecraft:piston", expected));
            }));
            eventually(() -> check(listed().equals(List.of(expected)), place.getKey() + ": the list has " + listed()));
            then(5, () -> picture("neoforge-9-" + place.getKey()));
            then(1, () -> CraftBook.LOGGER.info("FOUND THE BOOK IN {}", place.getKey()));
        }
    }

    /** The amounts on the list the client shows. */
    private static List<Integer> listed() {
        try {
            var field = CraftBookClient.class.getDeclaredField("source");
            field.setAccessible(true);
            Object source = field.get(null);
            var contents = source == null ? null : source.getClass().getDeclaredMethod("list");
            if (contents == null) {
                return List.of();
            }
            contents.setAccessible(true);
            return ((ItemList) contents.invoke(source)).saved().stream().map(BookContents.Saved::amount).toList();
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static CraftBookConfig savedSettings() {
        return CraftBookConfig.load(CraftBook.platform().configDir().resolve("doolemc_craftbook.json"));
    }

    /** The tabs of the creative menu on the left, and a second list on the right. */
    private void tabs() {
        click(135, 24);
        then(5, () -> point(20, 20));
        then(5, () -> picture("neoforge-1b-everything"));
        click(161, 24);
        then(5, () -> point(187, 24));
        then(5, () -> picture("neoforge-1b-tab"));
        click(311, 27);
        then(5, () -> point(20, 20));
        then(5, () -> picture("neoforge-1b-more-tabs"));
        click(115, 27);
        for (String search : List.of("#planks", "@minecraft", "efficiency")) {
            click(210, 80);
            type(search);
            then(5, () -> point(20, 20));
            then(5, () -> picture("neoforge-1b-search-" + search.replaceAll("[^a-z]", "")));
            click(135, 24);
        }
        click(375, 24);
        click(350, 74);
        type("Beacon");
        add("beacon", 2, 1);
        // Neither has a recipe, and the barrier is not in the creative menu either.
        add("barrier", 3, 1);
        add("elytra", 1, 1);
        then(5, () -> command("give @a elytra"));
        then(10, () -> {
        });
        then(3, () -> check(contents().active() == 0 && contents().lists().get(1).name().equals("Beacon"), "the second list: " + contents()));
        then(5, () -> point(375, 24));
        then(5, () -> picture("neoforge-1c-second-list"));
        click(488, 74);
        eventually(() -> check(contents().active() == 1, "the second list was not made active"));
        then(5, () -> picture("neoforge-1c-active"));
        click(349, 24);
        click(488, 74);
        eventually(() -> check(contents().active() == 0 && saved().size() == 3, "the first list was not made active again: " + saved()));
        // Ticked off by hand, and back.
        then(3, () -> press(400, 192, InputConstants.MOUSE_BUTTON_RIGHT));
        then(5, () -> picture("neoforge-1d-ticked-by-hand"));
        then(3, () -> press(400, 192, InputConstants.MOUSE_BUTTON_RIGHT));
    }

    /** Looks up something of each of these mods that is in the mods folder. Nothing is saved. */
    private void otherMods() {
        Map.of("ae2", "inscriber", "computercraft", "monitor").forEach((mod, item) -> {
            if (ModList.get().isLoaded(mod)) {
                click(210, 80);
                type(item);
                click(134, 106);
                then(5, () -> point(20, 20));
                then(5, () -> picture("neoforge-1-" + mod));
            }
        });
    }

    /** On a server with the mod, someone has to give this player a book from the console. */
    private void join() {
        then(5, () -> {
            boolean known = Minecraft.getInstance().getConnection().hasChannel(EditPayload.TYPE);
            int items = RecipeIndex.current().items().size();
            CraftBook.LOGGER.info("JOINED a server with CraftBook: {}, items with recipes: {}", known, items);
            check(known == items > 0, "recipes and server do not match");
            picture("neoforge-6-joined");
            if (known) {
                onServerWithMod();
            } else {
                finish();
            }
        });
    }

    private void onServerWithMod() {
        steps.add(new Step(5, () -> check(Minecraft.getInstance().player.getMainHandItem().is(ModContent.book()), "no book was given"), 600));
        use();
        eventually(() -> check(screen() instanceof BookScreen, "using the book opened " + screen()));
        enter("piston", 207);
        then(20, () -> picture("neoforge-7-on-server"));
        then(20, this::escape);
        finish();
    }

    private void finish() {
        then(2, () -> {
            CraftBook.LOGGER.info("CLIENT DRIVE PASSED");
            Minecraft.getInstance().stop();
        });
    }

    private void add(String item, int amount) {
        add(item, amount, 0);
    }

    private void add(String item, int amount, int list) {
        enter(item, amount);
        eventually(() -> check(!saved(list).isEmpty() && saved(list).getLast().equals("minecraft:" + item + " " + amount), "the book on the server holds " + saved(list)));
    }

    private void enter(String item, int amount) {
        click(210, 80);
        type(item);
        click(134, 106);
        click(168, 227);
        type(String.valueOf(amount));
        click(250, 227);
    }

    private void type(String text) {
        then(3, () -> text.chars().forEach(letter -> screen().charTyped(new CharacterEvent(letter))));
    }

    private void use() {
        then(3, () -> KeyMapping.click(Minecraft.getInstance().options.keyUse.getKey()));
    }

    /** What F1 does, and does again. */
    private static void hideEverything() {
        var options = Minecraft.getInstance().options;
        options.hideGui = !options.hideGui;
    }

    private void escape() {
        screen().onClose();
    }

    /** In GUI pixels of the approved pictures. */
    private static void point(int x, int y) {
        Minecraft minecraft = Minecraft.getInstance();
        mouse("onMove", new Class<?>[] {long.class, double.class, double.class},
                minecraft.getWindow().handle(), (x + 0.5) * GUI_SCALE, (y + 0.5) * GUI_SCALE);
    }

    private void click(int x, int y) {
        then(2, () -> press(x, y, InputConstants.MOUSE_BUTTON_LEFT));
    }

    private static void press(int x, int y, int button) {
        point(x, y);
        for (int action : new int[] {InputConstants.PRESS, InputConstants.RELEASE}) {
            Minecraft minecraft = Minecraft.getInstance();
            mouse("onButton", new Class<?>[] {long.class, MouseButtonInfo.class, int.class},
                    minecraft.getWindow().handle(), new MouseButtonInfo(button, 0), action);
        }
    }

    /** What the window calls. These methods are private in this version of the game. */
    private static void mouse(String name, Class<?>[] types, Object... values) {
        try {
            var method = MouseHandler.class.getDeclaredMethod(name, types);
            method.setAccessible(true);
            method.invoke(Minecraft.getInstance().mouseHandler, values);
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
            picture("neoforge-failed");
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
            return player.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.is(ModContent.book())).findFirst()
                    .orElse(player.getOffhandItem()).getOrDefault(ModContent.contents(), BookContents.EMPTY);
        }).join();
    }

    private static List<String> saved() {
        return saved(contents().active());
    }

    private static List<String> saved(int list) {
        return contents().lists().get(list).saved().stream().map(row -> row.id() + " " + row.amount()).toList();
    }

    private static void picture(String name) {
        Minecraft.getInstance().getToastManager().clear();
        grab(name);
    }

    /** With the notes in the corner. */
    private static void grab(String name) {
        Minecraft minecraft = Minecraft.getInstance();
        Screenshot.grab(minecraft.gameDirectory, name + ".png", minecraft.getMainRenderTarget(), 1, message -> {
        });
    }
}
