package dev.craftbook.client;

import dev.craftbook.CraftBook;
import dev.craftbook.CraftBookConfig;
import dev.craftbook.ModContent;
import dev.craftbook.book.BookContents;
import dev.craftbook.item.CraftBookItem;
import dev.craftbook.recipe.BookList;
import dev.craftbook.recipe.RecipeIndex;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

/** What the client does outside the screens: opening the book, and the list while it is in the off hand. */
public final class CraftBookClient {
    /** Sending works differently on the two loaders. */
    public interface Link {
        boolean serverHasMod();

        void send(CustomPacketPayload payload);
    }

    /** What the list on the screen was worked out from. */
    private record Source(BookContents contents, int recipes, Map<String, Integer> carried) {
    }

    private static final int LOOK_EVERY_TICKS = 5;
    private static Link link;
    private static CraftBookConfig config;
    private static Source source;
    private static BookView view = BookView.EMPTY;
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
            config = CraftBookConfig.load(CraftBook.platform().configDir().resolve("craftbook.json"));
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
            return;
        }
        ItemStack held = minecraft.player.getOffhandItem();
        if (!config().list() || !held.is(ModContent.book())) {
            source = null;
            view = BookView.EMPTY;
        } else if (source == null || ++ticks % LOOK_EVERY_TICKS == 0) {
            Source now = new Source(contents(held), RecipeIndex.current().generation(), BookList.carried(minecraft.player.getInventory()));
            if (!now.equals(source)) {
                source = now;
                view = BookView.of(now.contents, RecipeIndex.current(), now.carried, minecraft.level.registryAccess(),
                        SlotDisplayContext.fromLevel(minecraft.level));
            }
        }
    }

    static BookView offHand() {
        return view;
    }

    public static void drawHud(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        // On NeoForge this is called even when the player hides everything.
        if (!minecraft.gui.hud.isHidden() && minecraft.gui.screen() == null && !minecraft.getDebugOverlay().showDebugScreen()) {
            MissingList list = MissingList.of(view);
            if (!list.empty()) {
                list.draw(graphics, list.box(graphics, config().listPlace()));
            }
        }
    }
}
