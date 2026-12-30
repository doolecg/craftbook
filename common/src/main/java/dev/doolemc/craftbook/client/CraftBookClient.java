package dev.doolemc.craftbook.client;

import dev.doolemc.craftbook.CraftBook;
import dev.doolemc.craftbook.CraftBookConfig;
import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.book.BookContents;
import dev.doolemc.craftbook.book.CarriedBooks;
import dev.doolemc.craftbook.book.ItemList;
import dev.doolemc.craftbook.core.Gathering;
import dev.doolemc.craftbook.item.CraftBookItem;
import dev.doolemc.craftbook.network.CarriedPayload;
import dev.doolemc.craftbook.recipe.BookList;
import dev.doolemc.craftbook.recipe.RecipeIndex;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

/** What the client does outside the screens: opening the book, and the list while the player has one. */
public final class CraftBookClient {
    /** Sending works differently on the two loaders. */
    public interface Link {
        boolean serverHasMod();

        void send(CustomPacketPayload payload);
    }

    /** What the list on the screen was worked out from. */
    private record Source(ItemList list, int recipes, Map<String, Integer> carried, int ticks) {
    }

    private static final int LOOK_EVERY_TICKS = 5;
    private static final int SAVE_EVERY_TICKS = 200;
    private static Link link;
    private static CraftBookConfig config;
    private static Source source;
    private static BookView view = BookView.EMPTY;
    private static Gathering gathering = new Gathering();
    /** Of a book in a bag or in a slot of another mod. Only the server can see all of those. */
    private static ItemList elsewhere = ItemList.EMPTY;
    private static int ticks;

    private CraftBookClient() {
    }

    public static void init(Link loader) {
        link = loader;
        CraftBookItem.opener = (stack, hand) -> {
            Minecraft minecraft = Minecraft.getInstance();
            int slot = hand == InteractionHand.OFF_HAND ? Inventory.SLOT_OFFHAND : minecraft.player.getInventory().getSelectedSlot();
            minecraft.gui.setScreen(new BookScreen(slot, contents(stack)));
        };
    }

    static Link link() {
        return link;
    }

    static CraftBookConfig config() {
        if (config == null) {
            config = CraftBookConfig.load(CraftBookConfig.file(CraftBook.platform().configDir(), ".json"));
        }
        return config;
    }

    static BookContents contents(ItemStack book) {
        return book.getOrDefault(ModContent.contents(), BookContents.EMPTY);
    }

    public static void tick(Minecraft minecraft) {
        if (minecraft.player == null) {
            source = null;
            view = BookView.EMPTY;
            gathering = new Gathering();
            elsewhere = ItemList.EMPTY;
            Ticks.save();
            return;
        }
        while (Keys.list().consumeClick()) {
            toggle(minecraft);
        }
        ticks++;
        if (source == null || ticks % LOOK_EVERY_TICKS == 0) {
            look(minecraft);
        }
        if (ticks % SAVE_EVERY_TICKS == 0) {
            Ticks.save();
        }
    }

    /** The book in the inventory comes first, because its list is up to date at once. */
    private static ItemList carriedList(Inventory inventory) {
        ItemList found = CarriedBooks.inInventory(inventory);
        return found.saved().isEmpty() ? elsewhere : found;
    }

    private static void look(Minecraft minecraft) {
        Source now = new Source(carriedList(minecraft.player.getInventory()), RecipeIndex.current().generation(), BookList.carried(minecraft.player.getInventory()),
                Ticks.generation());
        if (now.equals(source)) {
            return;
        }
        source = now;
        Map<String, Long> ticked = Ticks.of(now.list);
        view = BookView.of(now.list, RecipeIndex.current(), now.carried, ticked, minecraft.level.registryAccess(),
                SlotDisplayContext.fromLevel(minecraft.level));
        int before = ticked.hashCode();
        Gathering.News news = gathering.look(List.of(now.list, now.recipes), ticked,
                view.saved().stream().map(BookView.SavedRow::goal).toList(), view.totals().stream().map(BookView.TotalRow::line).toList());
        if (ticked.hashCode() != before) {
            Ticks.changed();
        }
        if (config().toasts()) {
            // First, because only a few fit on the screen and the others wait.
            if (news.complete()) {
                minecraft.gui.toastManager().addToast(GatheredToast.list());
            }
            view.totals().stream().filter(row -> news.gathered().contains(row.line()))
                    .forEach(row -> minecraft.gui.toastManager().addToast(GatheredToast.item(row.shown().now(), row.shown().name())));
            view.saved().stream().filter(row -> !row.gather() && news.made().contains(row.goal()))
                    .forEach(row -> minecraft.gui.toastManager().addToast(GatheredToast.item(row.stack(), row.stack().getHoverName())));
        }
    }

    private static void toggle(Minecraft minecraft) {
        boolean on = !config().list();
        config().setList(on);
        config().save();
        String message = !on ? "doolemc_craftbook.list.off"
                : carriedList(minecraft.player.getInventory()).saved().isEmpty() ? "doolemc_craftbook.list.none" : "doolemc_craftbook.list.on";
        minecraft.gui.hud.setOverlayMessage(Component.translatable(message), false);
    }

    /** From the server: the list of a book that the inventory does not show. */
    public static void accept(CarriedPayload message) {
        elsewhere = message.list();
    }

    /** The list the player carries. */
    static BookView view() {
        return view;
    }

    public static void drawHud(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        // On NeoForge this is called even when the player hides everything.
        if (config().list() && !minecraft.gui.hud.isHidden() && minecraft.gui.screen() == null && !minecraft.getDebugOverlay().showDebugScreen()) {
            MissingList list = MissingList.of(view, config().ticks());
            if (!list.empty()) {
                list.draw(graphics, list.box(graphics, config().listPlace()));
            }
        }
    }
}
