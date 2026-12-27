package dev.craftbook.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.craftbook.ModContent;
import dev.craftbook.book.BookContents;
import dev.craftbook.network.EditPayload;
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

    private final int slot;
    private final boolean readOnly;
    private final RecipePage recipes;
    private final ListPage list;
    private BookContents contents;
    private float scale = 1;
    private int left;
    private int top;

    /** @param slot where the book is in the player's inventory */
    public BookScreen(int slot, BookContents contents) {
        this(slot, contents, false);
    }

    BookScreen(int slot, BookContents contents, boolean readOnly) {
        super(Component.translatable("item.craftbook.craftbook"));
        this.slot = slot;
        this.contents = contents;
        this.readOnly = readOnly;
        recipes = new RecipePage(this, font);
        list = new ListPage(this, font);
    }

    @Override
    protected void init() {
        scale = BookGraphics.fit(BookPaper.WIDTH + 2 * MARGIN, BookPaper.HEIGHT + 2 * MARGIN);
        left = ((int) (width / scale) - BookPaper.WIDTH) / 2;
        top = ((int) (height / scale) - BookPaper.HEIGHT) / 2;
        recipes.init(left + 18, top + 14);
        list.init(left + 232, top + 14);
        recipes.tick();
    }

    <T extends GuiEventListener & Renderable & NarratableEntry> T add(T widget) {
        return addRenderableWidget(widget);
    }

    BookContents contents() {
        return contents;
    }

    void setContents(BookContents contents) {
        this.contents = contents;
    }

    boolean readOnly() {
        return readOnly;
    }

    /** Whether the list can be changed: not on a lectern, on a server without the mod, or when a newer version wrote it. */
    boolean usable() {
        return !readOnly && CraftBookClient.link().serverHasMod() && contents.newer().isEmpty();
    }

    /** Shows the change at once and tells the server, which has the last word. */
    void change(BookContents changed) {
        if (!usable() || changed == contents || !changed.valid()) {
            return;
        }
        boolean added = changed.saved().size() > contents.saved().size();
        contents = changed;
        inventory().getItem(slot).set(ModContent.contents(), changed);
        CraftBookClient.link().send(new EditPayload(slot, changed));
        if (added) {
            list.showLast();
        }
        list.tick();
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
        if (x / scale < left + BookPaper.WIDTH / 2.0) {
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
