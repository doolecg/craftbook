package dev.doolemc.craftbook.client;

import dev.doolemc.craftbook.book.BookContents;
import dev.doolemc.craftbook.book.ItemList;
import dev.doolemc.craftbook.book.RecipeRef;
import dev.doolemc.craftbook.core.Gathering;
import dev.doolemc.craftbook.recipe.BookList;
import dev.doolemc.craftbook.recipe.RecipeIndex;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The right page: the saved items with their amounts, and everything they need together. */
final class ListPage {
    private static final Component TITLE = Component.translatable("doolemc_craftbook.list");
    private static final Component ACTIVE = Component.translatable("doolemc_craftbook.list.active");
    private static final int ACTIVE_INK = 0xFF2E7D1E;
    private static final int NAME_WIDTH = 76;
    private static final Component TOTAL = Component.translatable("doolemc_craftbook.total");
    private static final Component EMPTY = Component.translatable("doolemc_craftbook.empty");
    private static final int SAVED_ROWS = 3;
    private static final int SAVED_TOP = 31;
    private static final int SAVED_PITCH = 18;
    private static final int TOTAL_ROWS = 6;
    private static final int TOTAL_TOP = 101;
    private static final int TOTAL_PITCH = 22;
    /** Where "Have" ends, left of the tick. */
    private static final int HAVE_RIGHT = 169;
    private static final int INDENT = 12;
    private static final int MAX_INDENT = 3;

    /** The controls of one saved item. */
    private record Controls(StepButton less, AmountField amount, StepButton more) {
        void setVisible(boolean visible) {
            less.visible = visible;
            amount.visible = visible;
            more.visible = visible;
        }
    }

    private record Arrows(StepButton back, StepButton next) {
    }

    private final BookScreen screen;
    private final Font font;
    private final List<Controls> controls = new ArrayList<>();
    private final List<Arrows> arrows = new ArrayList<>();
    private int x;
    private int y;
    private EditBox name;
    private Button activate;
    private StepButton savedBack;
    private StepButton savedNext;
    private PageButton pageBack;
    private PageButton pageForward;
    private int savedPage;
    private int page;

    private BookView view = BookView.EMPTY;
    private Map<String, Integer> carried = Map.of();
    private @Nullable ItemList shownContents;
    private int ticks;
    private int generation = -1;

    ListPage(BookScreen screen, Font font) {
        this.screen = screen;
        this.font = font;
    }

    void init(int x, int y) {
        this.x = x;
        this.y = y;
        controls.clear();
        arrows.clear();
        if (!screen.readOnly()) {
            screen.add(Button.builder(Component.translatable("doolemc_craftbook.move"), button -> screen.moveList())
                    .bounds(x + BookScreen.PAGE_WIDTH - 54, y - 1, 54, 15).build());
        }
        name = screen.add(new EditBox(font, x, y + 21, NAME_WIDTH, 9, Component.translatable("doolemc_craftbook.list.name")) {
            @Override
            public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                if (graphics instanceof BookGraphics book) {
                    book.withoutShadow(() -> super.renderWidget(graphics, mouseX, mouseY, partialTick));
                }
            }
        });
        name.setBordered(false);
        name.setMaxLength(ItemList.MAX_NAME);
        name.setTextColor(BookScreen.INK);
        // This is also called when only the cursor moves.
        name.setResponder(typed -> {
            if (!typed.equals(screen.list().name())) {
                screen.change(screen.list().named(typed));
            }
        });
        activate = screen.add(Button.builder(Component.translatable("doolemc_craftbook.list.activate"), button -> screen.activate())
                .bounds(x + BookScreen.PAGE_WIDTH - 60, y + 18, 60, 13).build());
        savedBack = screen.add(new StepButton(x + 80, y + 20, 9, 9, StepButton.Sign.BACK, button -> turnSaved(-1)));
        savedNext = screen.add(new StepButton(x + 111, y + 20, 9, 9, StepButton.Sign.NEXT, button -> turnSaved(1)));
        for (int i = 0; i < SAVED_ROWS; i++) {
            int row = i;
            int top = y + SAVED_TOP + 1 + i * SAVED_PITCH;
            controls.add(new Controls(
                    screen.add(new StepButton(x + 118, top, 11, 14, StepButton.Sign.MINUS, button -> lower(row))),
                    screen.add(new AmountField(font, x + 131, top, 38, 14, typed -> setAmount(row, typed))),
                    screen.add(new StepButton(x + 171, top, 11, 14, StepButton.Sign.PLUS, button -> raise(row)))));
        }
        for (int i = 0; i < TOTAL_ROWS; i++) {
            int row = i;
            arrows.add(new Arrows(
                    screen.add(new StepButton(x, y + TOTAL_TOP + 1 + i * TOTAL_PITCH, 9, 9, StepButton.Sign.BACK, button -> turnWay(row, -1))),
                    screen.add(new StepButton(x, y + TOTAL_TOP + 1 + i * TOTAL_PITCH, 9, 9, StepButton.Sign.NEXT, button -> turnWay(row, 1)))));
        }
        pageBack = screen.add(new PageButton(x + 4, y + 245, false, button -> turn(-1), true));
        pageForward = screen.add(new PageButton(x + BookScreen.PAGE_WIDTH - 27, y + 245, true, button -> turn(1), true));
        shownContents = null;
        opened();
    }

    /** Another list is on the page. */
    void opened() {
        page = 0;
        savedPage = 0;
        name.setValue(screen.list().name());
        name.moveCursorToStart(false);
        tick();
    }

    /** Works the list out again when the book, the recipes or what the player carries changed. */
    void tick() {
        Map<String, Integer> now = BookList.carried(screen.inventory());
        RecipeIndex index = RecipeIndex.current();
        showName();
        if (screen.list() == shownContents && index.generation() == generation && Ticks.generation() == ticks && now.equals(carried)) {
            return;
        }
        shownContents = screen.list();
        ticks = Ticks.generation();
        generation = index.generation();
        carried = now;
        view = BookView.of(shownContents, index, carried, Ticks.of(shownContents), screen.registries());
        update();
    }

    private void showName() {
        name.visible = !screen.readOnly();
        name.setEditable(screen.usable());
        activate.visible = screen.usable() && !screen.active();
    }

    private static int pages(int rows, int perPage) {
        return Math.max(1, (rows + perPage - 1) / perPage);
    }

    private void update() {
        int savedPages = pages(view.saved().size(), SAVED_ROWS);
        savedPage = Math.min(savedPage, savedPages - 1);
        savedBack.visible = savedPages > 1;
        savedNext.visible = savedPages > 1;
        savedBack.active = savedPage > 0;
        savedNext.active = savedPage < savedPages - 1;
        for (int i = 0; i < SAVED_ROWS; i++) {
            BookView.SavedRow row = savedRow(i);
            controls.get(i).setVisible(row != null && !screen.readOnly());
            if (row != null) {
                controls.get(i).amount.show(row.saved().amount());
                controls.get(i).amount.setEditable(screen.usable());
                controls.get(i).less.active = screen.usable();
                controls.get(i).more.active = screen.usable() && row.saved().amount() < BookContents.MAX_AMOUNT;
            }
        }
        int pages = pages(view.totals().size(), TOTAL_ROWS);
        page = Math.min(page, pages - 1);
        pageBack.visible = page > 0;
        pageForward.visible = page < pages - 1;
        for (int i = 0; i < TOTAL_ROWS; i++) {
            BookView.TotalRow row = totalRow(i);
            boolean choice = row != null && row.line().open() && screen.usable() && ways(row).size() > 1;
            arrows.get(i).back.visible = choice;
            arrows.get(i).next.visible = choice;
            if (choice) {
                int left = textLeft(row) + font.width(name(row)) + 4;
                arrows.get(i).back.setX(left);
                arrows.get(i).next.setX(left + 11);
            }
        }
    }

    private BookView.@Nullable SavedRow savedRow(int row) {
        int index = savedPage * SAVED_ROWS + row;
        return index < view.saved().size() ? view.saved().get(index) : null;
    }

    private BookView.@Nullable TotalRow totalRow(int row) {
        int index = page * TOTAL_ROWS + row;
        return index < view.totals().size() ? view.totals().get(index) : null;
    }

    private void setAmount(int row, int amount) {
        ItemList changed = screen.list().withAmount(savedPage * SAVED_ROWS + row, amount);
        if (amount == 0) {
            changed = BookView.withoutUnused(changed, RecipeIndex.current(), screen.registries());
        }
        screen.change(changed);
    }

    private void lower(int row) {
        BookView.SavedRow saved = savedRow(row);
        // From 1 it goes to 0, which takes the item off the list.
        setAmount(row, saved.saved().amount() == 1 ? 0 : screen.lowered(saved.saved().amount(), saved.stack()));
    }

    private void raise(int row) {
        BookView.SavedRow saved = savedRow(row);
        setAmount(row, screen.raised(saved.saved().amount(), saved.stack()));
    }

    private List<RecipeRef> ways(BookView.TotalRow row) {
        return BookView.ways(row.shown(), RecipeIndex.current());
    }

    private void turnWay(int row, int steps) {
        BookView.TotalRow total = totalRow(row);
        List<RecipeRef> ways = ways(total);
        String part = total.line().ingredient().id();
        RecipeRef now = screen.list().opened().stream().filter(open -> open.ingredient().equals(part)).findFirst().orElseThrow().recipe();
        screen.change(screen.list().open(part, ways.get(Math.floorMod(ways.indexOf(now) + steps, ways.size()))));
    }

    void turn(int pages) {
        page = Math.clamp((long) page + pages, 0, pages(view.totals().size(), TOTAL_ROWS) - 1);
        update();
    }

    void turnSaved(int pages) {
        savedPage = Math.clamp((long) savedPage + pages, 0, pages(view.saved().size(), SAVED_ROWS) - 1);
        screen.unfocus();
        update();
    }

    /** Shows the newest saved item after one was added. */
    void showLast() {
        savedPage = pages(screen.list().saved().size(), SAVED_ROWS) - 1;
    }

    void draw(BookGraphics graphics) {
        screen.title(graphics, TITLE, x, screen.readOnly() ? BookScreen.PAGE_WIDTH : BookScreen.PAGE_WIDTH - 58);
        screen.rule(graphics, x, y + 16);
        // The hint of the field itself would have a shadow, which is hard to read on paper.
        if (screen.readOnly() || screen.list().name().isEmpty() && !name.isFocused()) {
            graphics.drawString(font, Shown.fitted(screen.listName(), NAME_WIDTH), x, y + 21, BookScreen.INK, false);
        }
        if (screen.usable()) {
            graphics.fill(x, y + 30, x + NAME_WIDTH, y + 31, name.isFocused() ? BookScreen.PALE_INK : 0xFFD8C8AA);
        }
        if (screen.active()) {
            graphics.drawString(font, ACTIVE, x + BookScreen.PAGE_WIDTH - font.width(ACTIVE), y + 21, ACTIVE_INK, false);
        }
        int savedPages = pages(view.saved().size(), SAVED_ROWS);
        if (savedPages > 1) {
            String text = savedPage + 1 + "/" + savedPages;
            graphics.drawString(font, text, x + 100 - font.width(text) / 2, y + 21, BookScreen.PALE_INK, false);
        }
        for (int i = 0; i < SAVED_ROWS; i++) {
            BookView.SavedRow row = savedRow(i);
            if (row != null) {
                draw(graphics, row, y + SAVED_TOP + i * SAVED_PITCH);
            }
        }
        if (view.saved().isEmpty()) {
            graphics.drawWordWrap(font, EMPTY, x, y + SAVED_TOP + 2, BookScreen.PAGE_WIDTH, BookScreen.PALE_INK);
        }
        screen.rule(graphics, x, y + 86);
        graphics.drawString(font, TOTAL, x, y + 90, BookScreen.PALE_INK, false);
        for (int i = 0; i < TOTAL_ROWS; i++) {
            BookView.TotalRow row = totalRow(i);
            if (row != null) {
                draw(graphics, row, y + TOTAL_TOP + i * TOTAL_PITCH, i);
            }
        }
        int pages = pages(view.totals().size(), TOTAL_ROWS);
        if (pages > 1) {
            String text = page + 1 + " / " + pages;
            graphics.drawString(font, text, x + (BookScreen.PAGE_WIDTH - font.width(text)) / 2, y + 248, BookScreen.PALE_INK, false);
            screen.faintArrows(graphics, pageBack, pageForward);
        }
    }

    private void draw(BookGraphics graphics, BookView.SavedRow row, int top) {
        int width = screen.readOnly() ? 118 : 95;
        boolean gone = row.stack().isEmpty() || row.goal().missing();
        Component name = row.stack().isEmpty() ? Component.literal(row.saved().id().toString()) : row.stack().getHoverName();
        if (!row.stack().isEmpty()) {
            graphics.renderItem(row.stack(), x, top);
        }
        graphics.drawString(font, Shown.fitted(name, width), x + 19, top + 4,
                gone ? BookScreen.FAINT_INK : row.done() ? BookScreen.PALE_INK : BookScreen.INK, false);
        if (row.done()) {
            Tick.draw(graphics, x + 9, top + 9);
        }
        if (screen.readOnly()) {
            String amount = String.valueOf(row.saved().amount());
            graphics.drawString(font, amount, x + BookScreen.PAGE_WIDTH - font.width(amount), top + 4, BookScreen.INK, false);
        }
        if (inside(graphics, x, top, 19 + width, 16)) {
            if (gone) {
                graphics.tooltip(List.of(Component.translatable("doolemc_craftbook.missing", row.saved().id().toString())));
            } else {
                graphics.tooltip(row.stack());
            }
        }
    }

    private void draw(BookGraphics graphics, BookView.TotalRow row, int top, int index) {
        boolean over = inside(graphics, x - 2, top, BookScreen.PAGE_WIDTH + 4, TOTAL_PITCH - 1);
        if (over && screen.usable() && clickable(row)) {
            graphics.fill(x - 2, top, x + BookScreen.PAGE_WIDTH + 2, top + TOTAL_PITCH - 1, 0xFFEEE0C2);
            graphics.fill(x - 2, top, x + BookScreen.PAGE_WIDTH + 2, top + 1, 0xFFC4AE8A);
            graphics.fill(x - 2, top + TOTAL_PITCH - 2, x + BookScreen.PAGE_WIDTH + 2, top + TOTAL_PITCH - 1, 0xFFC4AE8A);
        }
        int left = iconLeft(row);
        if (row.line().depth() > 0 && index > 0) {
            graphics.fill(left - 5, top - 1, left - 4, top + 11, 0xFF8A6E52);
            graphics.fill(left - 5, top + 10, left - 1, top + 11, 0xFF8A6E52);
        }
        ItemStack stack = row.icon();
        graphics.renderItem(stack, left, top + 2);
        int ink = row.done() ? BookScreen.PALE_INK : BookScreen.INK;
        graphics.drawString(font, name(row), textLeft(row), top + 1, ink, false);
        String have = have(row);
        graphics.drawString(font, have, x + HAVE_RIGHT - font.width(have), top + 1, ink, false);
        graphics.drawString(font, Amounts.text(row.line().need(), row.stackSize()), textLeft(row), top + 11, BookScreen.PALE_INK, false);
        if (row.done()) {
            Tick.draw(graphics, x + 173, top + 6);
        }
        if (inside(graphics, left, top + 2, 16, 16)) {
            graphics.tooltip(stack);
        } else if (over && !screen.readOnly() && !arrows.get(index).back.isHovered() && !arrows.get(index).next.isHovered()) {
            String text = row.line().open() ? "doolemc_craftbook.join" : openAbove(row) ? "doolemc_craftbook.open_above"
                    : clickable(row) ? "doolemc_craftbook.break_down" : "doolemc_craftbook.gather";
            List<Component> lines = new ArrayList<>(List.of(Component.translatable(text)));
            if (!row.line().done() && !row.line().open()) {
                lines.add(Component.translatable(row.done() ? "doolemc_craftbook.untick" : "doolemc_craftbook.tick").withStyle(ChatFormatting.GRAY));
            }
            graphics.tooltip(lines);
        }
    }

    private static String have(BookView.TotalRow row) {
        return Component.translatable("doolemc_craftbook.have", row.have()).getString();
    }

    private int iconLeft(BookView.TotalRow row) {
        return x + Math.min(row.line().depth(), MAX_INDENT) * INDENT;
    }

    private int textLeft(BookView.TotalRow row) {
        return iconLeft(row) + 20;
    }

    private String name(BookView.TotalRow row) {
        int arrowRoom = row.line().open() ? 26 : 0;
        return Shown.fitted(row.shown().name(), x + HAVE_RIGHT - font.width(have(row)) - 4 - arrowRoom - textLeft(row));
    }

    /**
     * A recipe that leads back to a part that is already broken down stays closed. A part whose recipe is gone with its
     * mod is closed as well, but can be broken down again.
     */
    private boolean openAbove(BookView.TotalRow row) {
        RecipeIndex index = RecipeIndex.current();
        return !row.line().open() && screen.list().opened().stream()
                .filter(open -> open.ingredient().equals(row.line().ingredient().id()))
                .map(open -> index.find(open.recipe()))
                .anyMatch(entry -> entry != null && index.core(entry) != null);
    }

    private boolean clickable(BookView.TotalRow row) {
        RecipeIndex index = RecipeIndex.current();
        // Asked in every frame while the mouse is over the line, so it stops at the first recipe.
        return row.line().open() || !openAbove(row) && row.shown().stacks().stream()
                .anyMatch(stack -> index.makes(stack).stream().anyMatch(entry -> index.core(entry) != null));
    }

    private static boolean inside(BookGraphics graphics, int left, int top, int width, int height) {
        return graphics.mouseX() >= left && graphics.mouseX() < left + width && graphics.mouseY() >= top && graphics.mouseY() < top + height;
    }

    private BookView.@Nullable TotalRow totalAt(double mouseX, double mouseY) {
        double row = (mouseY - y - TOTAL_TOP) / TOTAL_PITCH;
        return row < 0 || row >= TOTAL_ROWS || mouseX < x - 2 || mouseX >= x + BookScreen.PAGE_WIDTH + 2 ? null : totalRow((int) row);
    }

    /** Ticks a line off by hand, or takes the tick away. What is carried is always ticked. */
    boolean rightClicked(double mouseX, double mouseY) {
        BookView.TotalRow total = totalAt(mouseX, mouseY);
        if (total == null || screen.readOnly() || total.line().done() || total.line().open()) {
            return false;
        }
        screen.click();
        Map<String, Long> ticked = Ticks.of(screen.list());
        if (total.done()) {
            ticked.remove(Gathering.key(total.line()));
        } else {
            ticked.put(Gathering.key(total.line()), total.line().need());
        }
        Ticks.changed();
        tick();
        return true;
    }

    boolean clicked(double mouseX, double mouseY) {
        BookView.TotalRow total = totalAt(mouseX, mouseY);
        if (total == null || !screen.usable() || !clickable(total)) {
            return false;
        }
        screen.click();
        String part = total.line().ingredient().id();
        if (total.line().open()) {
            screen.change(BookView.withoutUnused(screen.list().close(part), RecipeIndex.current(), screen.registries()));
        } else {
            BookList.bestFor(total.line().ingredient(), RecipeIndex.current(), carried).stream().findFirst()
                    .ifPresent(best -> screen.change(screen.list().open(part, best)));
        }
        return true;
    }

    /** The upper half of the page turns the saved items, the lower half the totals. */
    void scrolled(double mouseY, int pages) {
        if (mouseY < y + 86) {
            turnSaved(pages);
        } else {
            turn(pages);
        }
    }
}
