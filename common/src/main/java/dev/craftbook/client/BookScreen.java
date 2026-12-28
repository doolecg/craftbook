package dev.craftbook.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.craftbook.ModContent;
import dev.craftbook.book.BookContents;
import dev.craftbook.network.EditPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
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
        // The field of the game is only filled in when the screen opens.
        Font font = Minecraft.getInstance().font;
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

    /** One more, or a whole stack with Shift. */
    int raised(int amount, @Nullable ItemStack stack) {
        return Math.min(BookContents.MAX_AMOUNT, amount + step(stack));
    }

    int lowered(int amount, @Nullable ItemStack stack) {
        return Math.max(1, amount - step(stack));
    }

    private int step(@Nullable ItemStack stack) {
        return hasShiftDown() && stack != null && !stack.isEmpty() ? stack.getMaxStackSize() : 1;
    }

    void moveList() {
        minecraft.setScreen(new MoveListScreen(this));
    }

    void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    void unfocus() {
        setFocused(null);
    }

    void title(GuiGraphics graphics, Component title, int x, int width) {
        graphics.drawString(font, title, x + (width - font.width(title)) / 2, top + 16, INK, false);
    }

    void rule(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + PAGE_WIDTH, y + 1, RULE);
    }

    /** An arrow that leads nowhere is only drawn faintly. The game's own button cannot do that. */
    void faintArrows(GuiGraphics graphics, PageButton back, PageButton forward) {
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, FAINT_ARROW);
        if (!back.visible) {
            graphics.blitSprite(ResourceLocation.withDefaultNamespace("widget/page_backward"),
                    back.getX(), back.getY(), back.getWidth(), back.getHeight());
        }
        if (!forward.visible) {
            graphics.blitSprite(ResourceLocation.withDefaultNamespace("widget/page_forward"),
                    forward.getX(), forward.getY(), forward.getWidth(), forward.getHeight());
        }
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        BookGraphics book = new BookGraphics(graphics, scale, mouseX, mouseY);
        super.render(book, book.mouseX(), book.mouseY(), partialTick);
        book.drawTooltip();
    }

    /** The game calls this before it draws the buttons, so what is written on the pages goes here too. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (graphics instanceof BookGraphics book) {
            super.renderBackground(book.outer(), mouseX, mouseY, partialTick);
            BookPaper.draw(book, left, top);
            recipes.draw(book);
            list.draw(book);
        }
    }

    /** Without this, a second click on a field would select all of it again. */
    @Override
    public void setFocused(@Nullable GuiEventListener widget) {
        if (widget != getFocused()) {
            super.setFocused(widget);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mouseX / scale;
        double y = mouseY / scale;
        if (getFocused() instanceof EditBox field && !field.isMouseOver(x, y)) {
            unfocus();
        }
        if (super.mouseClicked(x, y, button)) {
            // They would stay lit up after the click.
            if (getFocused() instanceof StepButton || getFocused() instanceof PageButton) {
                unfocus();
            }
            return true;
        }
        return button == InputConstants.MOUSE_BUTTON_LEFT && (recipes.clicked(x, y) || list.clicked(x, y));
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        return super.mouseReleased(x / scale, y / scale, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return super.mouseDragged(x / scale, y / scale, button, dx / scale, dy / scale);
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
