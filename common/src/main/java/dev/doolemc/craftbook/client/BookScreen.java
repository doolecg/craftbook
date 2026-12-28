package dev.doolemc.craftbook.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.doolemc.craftbook.ModContent;
import dev.doolemc.craftbook.book.BookContents;
import dev.doolemc.craftbook.book.ItemList;
import dev.doolemc.craftbook.network.EditPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import org.jspecify.annotations.Nullable;

/** The open book: recipes on the left page, the shopping list on the right one. */
public class BookScreen extends Screen {
    static final int PAGE_WIDTH = 182;
    static final int INK = 0xFF22160E;
    static final int PALE_INK = 0xFF68503A;
    static final int FAINT_INK = 0xFFA28E74;
    private static final int RULE = 0xFFC8B494;
    private static final float FAINT_ARROW = 0.45F;
    /** Room kept free around the book. */
    private static final int MARGIN = 4;
    private static final int TABS_HEIGHT = TabButton.HEIGHT + 1;

    private final int slot;
    private final boolean readOnly;
    private final RecipePage recipes;
    private final ListPage list;
    private BookContents contents;
    /** The list on the page, which need not be the active one. */
    private int shown;
    private final List<TabButton> listTabs = new ArrayList<>();
    private float scale = 1;
    private int left;
    private int top;

    /** @param slot where the book is in the player's inventory */
    public BookScreen(int slot, BookContents contents) {
        this(slot, contents, false);
    }

    BookScreen(int slot, BookContents contents, boolean readOnly) {
        super(Component.translatable("item.doolemc_craftbook.craftbook"));
        this.slot = slot;
        this.contents = contents;
        shown = contents.active();
        this.readOnly = readOnly;
        recipes = new RecipePage(this, font);
        list = new ListPage(this, font);
    }

    @Override
    protected void init() {
        scale = BookGraphics.fit(BookPaper.WIDTH + 2 * MARGIN, BookPaper.HEIGHT + TABS_HEIGHT + 2 * MARGIN);
        left = ((int) (width / scale) - BookPaper.WIDTH) / 2;
        top = Math.max(((int) (height / scale) - BookPaper.HEIGHT) / 2, TABS_HEIGHT + MARGIN);
        recipes.init(left + 18, top + 14);
        list.init(left + 232, top + 14);
        listTabs.clear();
        for (int i = 0; i < BookContents.MAX_LISTS; i++) {
            int index = i;
            listTabs.add(add(new TabButton(left + 232 + i * TabButton.WIDTH, top, button -> openList(index))));
        }
        recipes.tick();
        showTabs();
    }

    <T extends GuiEventListener & Renderable & NarratableEntry> T add(T widget) {
        return addRenderableWidget(widget);
    }

    BookContents contents() {
        return contents;
    }

    void setContents(BookContents contents) {
        this.contents = contents;
        shown = contents.active();
        showTabs();
    }

    /** The list on the page. */
    ItemList list() {
        return contents.lists().get(shown);
    }

    boolean active() {
        return shown == contents.active();
    }

    void activate() {
        change(contents.activate(shown));
    }

    /** The name of the list on the page, or its number while it has none. */
    Component listName() {
        return listName(shown);
    }

    private Component listName(int index) {
        String name = contents.lists().get(index).name();
        return name.isEmpty() ? Component.translatable("doolemc_craftbook.list.number", index + 1) : Component.literal(name);
    }

    private void openList(int index) {
        if (index == contents.lists().size()) {
            change(contents.withNew(ItemList.EMPTY.withId(newId())));
        }
        if (index < contents.lists().size()) {
            shown = index;
        }
        unfocus();
        showTabs();
        list.opened();
    }

    private static int newId() {
        int id = ThreadLocalRandom.current().nextInt();
        return id == 0 ? 1 : id;
    }

    private void showTabs() {
        boolean more = usable() && contents.lists().size() < BookContents.MAX_LISTS;
        for (int i = 0; i < listTabs.size(); i++) {
            TabButton tab = listTabs.get(i);
            if (i < contents.lists().size()) {
                var saved = contents.lists().get(i).saved();
                ItemStack icon = saved.isEmpty() ? ItemStack.EMPTY : saved.getFirst().stack(registries());
                List<Component> tooltip = new ArrayList<>(List.of(listName(i)));
                if (i == contents.active()) {
                    tooltip.add(Component.translatable("doolemc_craftbook.list.active.tooltip").withStyle(ChatFormatting.GOLD));
                }
                if (usable()) {
                    tooltip.add(Component.translatable("doolemc_craftbook.list.delete").withStyle(ChatFormatting.GRAY));
                }
                tab.show(icon.isEmpty() ? new ItemStack(Items.PAPER) : icon, tooltip, i == shown, i == contents.active());
            } else if (i == contents.lists().size() && more) {
                tab.show(ItemStack.EMPTY, List.of(Component.translatable("doolemc_craftbook.list.new")), false, false);
            } else {
                tab.visible = false;
            }
        }
    }

    private boolean deleteList(MouseButtonEvent event) {
        for (int i = 0; usable() && i < contents.lists().size(); i++) {
            if (listTabs.get(i).isMouseOver(event.x(), event.y())) {
                click();
                BookContents without = contents.without(i);
                shown = Math.min(i < shown ? shown - 1 : shown, without.lists().size() - 1);
                change(without);
                list.opened();
                return true;
            }
        }
        return false;
    }

    boolean readOnly() {
        return readOnly;
    }

    /** Whether the list can be changed: not on a lectern, on a server without the mod, or when a newer version wrote it. */
    boolean usable() {
        return !readOnly && CraftBookClient.link().serverHasMod() && contents.newer().isEmpty();
    }

    void change(ItemList changed) {
        ItemList before = list();
        if (changed == before) {
            return;
        }
        ItemList known = changed.id() == 0 ? changed.withId(newId()) : changed;
        BookContents next = contents.with(shown, known);
        if (usable() && next != contents && before.id() == 0) {
            Ticks.move(before, known);
        }
        boolean added = changed.saved().size() > before.saved().size();
        change(next);
        if (added) {
            list.showLast();
        }
    }

    /** Shows the change at once and tells the server, which has the last word. */
    private void change(BookContents changed) {
        if (!usable() || changed == contents || !changed.valid()) {
            return;
        }
        contents = changed;
        inventory().getItem(slot).set(ModContent.contents(), changed);
        CraftBookClient.link().send(new EditPayload(slot, changed));
        showTabs();
        list.tick();
    }

    int top() {
        return top;
    }

    int bottom() {
        return top + BookPaper.HEIGHT;
    }

    int leftPageMiddle() {
        return left + 18 + PAGE_WIDTH / 2;
    }

    Inventory inventory() {
        return minecraft.player.getInventory();
    }

    HolderLookup.Provider registries() {
        return minecraft.level.registryAccess();
    }

    ContextMap context() {
        return SlotDisplayContext.fromLevel(minecraft.level);
    }

    /** One more, or a whole stack with Shift. */
    int raised(int amount, @Nullable ItemStack stack) {
        return Math.min(BookContents.MAX_AMOUNT, amount + step(stack));
    }

    int lowered(int amount, @Nullable ItemStack stack) {
        return Math.max(1, amount - step(stack));
    }

    private int step(@Nullable ItemStack stack) {
        return minecraft.hasShiftDown() && stack != null && !stack.isEmpty() ? stack.getMaxStackSize() : 1;
    }

    void moveList() {
        minecraft.gui.setScreen(new MoveListScreen(this));
    }

    void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    void unfocus() {
        setFocused(null);
    }

    void title(GuiGraphicsExtractor graphics, Component title, int x, int width) {
        graphics.text(font, title, x + (width - font.width(title)) / 2, top + 16, INK, false);
    }

    void rule(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x, y, x + PAGE_WIDTH, y + 1, RULE);
    }

    /** An arrow that leads nowhere is only drawn faintly. The game's own button cannot do that. */
    void faintArrows(GuiGraphicsExtractor graphics, PageButton back, PageButton forward) {
        if (!back.visible) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("widget/page_backward"),
                    back.getX(), back.getY(), back.getWidth(), back.getHeight(), FAINT_ARROW);
        }
        if (!forward.visible) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("widget/page_forward"),
                    forward.getX(), forward.getY(), forward.getWidth(), forward.getHeight(), FAINT_ARROW);
        }
    }

    @Override
    public void tick() {
        if (!stillThere()) {
            onClose();
            return;
        }
        recipes.tick();
        list.tick();
    }

    /** The book can be lost while it is open, for example by dying. */
    protected boolean stillThere() {
        return inventory().getItem(slot).is(ModContent.book());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        BookGraphics book = new BookGraphics(graphics, scale, mouseX, mouseY);
        BookPaper.draw(book, left, top);
        recipes.draw(book);
        list.draw(book);
        super.extractRenderState(book, book.mouseX(), book.mouseY(), partialTick);
        book.extractDeferredElements(book.mouseX(), book.mouseY(), partialTick);
    }

    private MouseButtonEvent inBook(MouseButtonEvent event) {
        return new MouseButtonEvent(event.x() / scale, event.y() / scale, event.buttonInfo());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        MouseButtonEvent here = inBook(event);
        if (getFocused() instanceof EditBox field && !field.isMouseOver(here.x(), here.y())) {
            unfocus();
        }
        if (here.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            return minecraft.hasShiftDown() && deleteList(here) || list.rightClicked(here.x(), here.y());
        }
        return super.mouseClicked(here, doubleClick)
                || here.button() == InputConstants.MOUSE_BUTTON_LEFT && (recipes.clicked(here.x(), here.y()) || list.clicked(here.x(), here.y()));
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return super.mouseReleased(inBook(event));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return super.mouseDragged(inBook(event), dx / scale, dy / scale);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int pages = -(int) Math.signum(scrollY);
        if (y / scale < top) {
            recipes.turnTabs(pages);
        } else if (x / scale < left + BookPaper.WIDTH / 2.0) {
            recipes.turn(pages);
        } else {
            list.scrolled(y / scale, pages);
        }
        return true;
    }

    /** The list must go on following what the player carries, and the server has to save changes. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
