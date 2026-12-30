package dev.doolemc.craftbook.client;

import dev.doolemc.craftbook.book.BookContents;
import dev.doolemc.craftbook.book.RecipeRef;
import dev.doolemc.craftbook.recipe.RecipeEntry;
import dev.doolemc.craftbook.recipe.RecipeIndex;
import dev.doolemc.craftbook.recipe.RecipeShape;
import dev.doolemc.craftbook.recipe.RecipeShape.Slot;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** The left page: find an item, see how it is made, put it on the list. */
final class RecipePage {
    private static final Component TITLE = Component.translatable("doolemc_craftbook.recipes");
    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");
    private static final ResourceLocation RESULT = ResourceLocation.withDefaultNamespace("recipe_book/slot_craftable");
    private static final ResourceLocation SEARCH = ResourceLocation.withDefaultNamespace("icon/search");
    /** The items while no recipe is open, like in the creative menu. */
    private static final int ALL_COLUMNS = 10;
    private static final int ALL_ROWS = 10;
    /** With a recipe open there is a single row above it, of larger items. */
    private static final int COLUMNS = 6;
    private static final int PITCH = 29;
    /** One page of tabs. */
    private static final int TABS = 7;
    private static final int RESULT_SIZE = 25;
    private static final int SLOT_SIZE = 18;
    private static final int GRID = 3;
    private static final int WIDE_COLUMNS = 5;

    /** An item on the page that can be clicked. */
    private record Spot(int x, int y, int size, ItemStack stack) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + size && mouseY >= y && mouseY < y + size;
        }
    }

    private final BookScreen screen;
    private final Font font;
    private int x;
    private int y;
    private EditBox search;
    private AmountField amount;
    private StepButton less;
    private StepButton more;
    private Button add;
    private Button back;
    private PageButton pageBack;
    private PageButton pageForward;
    private StepButton wayBack;
    private StepButton wayForward;

    private final List<TabButton> tabs = new ArrayList<>();
    private StepButton tabsBack;
    private StepButton tabsForward;

    /** Kept from one book to the next. */
    private static int tab;
    private int firstTab;
    private int generation = -1;
    private @Nullable ItemTabs items;
    private List<ItemStack> found = List.of();
    private int first;
    private @Nullable ItemStack chosen;
    private List<RecipeEntry> ways = List.of();
    private int way;
    private final Deque<ItemStack> before = new ArrayDeque<>();
    private final List<Spot> spots = new ArrayList<>();

    RecipePage(BookScreen screen, Font font) {
        this.screen = screen;
        this.font = font;
    }

    /** @param x the left edge of what is written on the page */
    void init(int x, int y) {
        this.x = x;
        this.y = y;
        String text = search == null ? "" : search.getValue();
        int wanted = amount == null ? 1 : amount.amount();
        search = screen.add(new SelectingField(font, x + 18, y + 26, BookScreen.PAGE_WIDTH - 22, 9, Component.translatable("doolemc_craftbook.search")));
        search.setBordered(false);
        search.setMaxLength(50);
        search.setHint(Component.translatable("doolemc_craftbook.search").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        search.setValue(text);
        search.setResponder(typed -> {
            if (!typed.isBlank()) {
                // It looks through everything, so that is the tab to show.
                tab = 0;
                firstTab = 0;
            }
            find();
            choose(null);
        });
        less = screen.add(new StepButton(x + 12, y + 169, 13, 16, StepButton.Sign.MINUS, button -> amount.show(screen.lowered(amount.amount(), chosen))));
        amount = screen.add(new AmountField(font, x + 27, y + 169, 38, 16, typed -> {
        }));
        amount.show(wanted);
        more = screen.add(new StepButton(x + 67, y + 169, 13, 16, StepButton.Sign.PLUS, button -> amount.show(screen.raised(amount.amount(), chosen))));
        add = screen.add(Button.builder(Component.translatable("doolemc_craftbook.add"), button -> add()).bounds(x + 88, y + 168, 82, 18).build());
        back = screen.add(Button.builder(Component.translatable("gui.back"), button -> back()).bounds(x + 64, y + 194, 54, 18).build());
        pageBack = screen.add(new PageButton(x + 4, y + 245, false, button -> turn(-1), true));
        pageForward = screen.add(new PageButton(x + BookScreen.PAGE_WIDTH - 27, y + 245, true, button -> turn(1), true));
        tabs.clear();
        for (int i = 0; i < TABS; i++) {
            int index = i;
            tabs.add(screen.add(new TabButton(x + i * TabButton.WIDTH, screen.top(), button -> openTab(firstTab + index))));
        }
        tabsBack = screen.add(new StepButton(x - 13, screen.top() - 17, 11, 15, StepButton.Sign.BACK, button -> turnTabs(-1)));
        tabsForward = screen.add(new StepButton(x + TABS * TabButton.WIDTH + 2, screen.top() - 17, 11, 15, StepButton.Sign.NEXT, button -> turnTabs(1)));
        wayBack = screen.add(new StepButton(x + BookScreen.PAGE_WIDTH - 44, y + 81, 9, 9, StepButton.Sign.BACK, button -> turnWay(-1)));
        wayForward = screen.add(new StepButton(x + BookScreen.PAGE_WIDTH - 9, y + 81, 9, 9, StepButton.Sign.NEXT, button -> turnWay(1)));
        update();
    }

    /** Reads the recipes again when the server sent new ones. */
    void tick() {
        RecipeIndex index = RecipeIndex.current();
        if (index.generation() == generation) {
            return;
        }
        generation = index.generation();
        items = ItemTabs.current();
        tab = Math.min(tab, items.tabs().size() - 1);
        firstTab = tab / TABS * TABS;
        int oldFirst = first;
        find();
        first = Math.min(oldFirst, lastPageStart());
        if (chosen != null) {
            int oldWay = way;
            ways = index.makes(chosen);
            way = ways.isEmpty() ? 0 : Math.min(oldWay, ways.size() - 1);
            if (index.items().isEmpty()) {
                choose(null);
            }
        }
        update();
    }

    private void find() {
        String text = search.getValue();
        found = items == null ? List.of() : text.isBlank() ? items.tabs().get(tab).items() : items.search(text);
        first = 0;
    }

    private void openTab(int index) {
        tab = index;
        // This finds and shows the items, but only when there was something in the field.
        search.setValue("");
        find();
        choose(null);
        screen.unfocus();
    }

    void turnTabs(int pages) {
        int count = items == null ? 0 : items.tabs().size();
        firstTab = Math.clamp((long) firstTab + (long) pages * TABS, 0, Math.max(0, count - 1) / TABS * TABS);
        update();
    }

    /** Opens an item from the results, with its recipe if it has one, or none. */
    private void choose(@Nullable ItemStack stack) {
        before.clear();
        open(stack);
        if (stack != null) {
            first = first / COLUMNS * COLUMNS;
        } else {
            first = first / pageSize() * pageSize();
        }
        update();
    }

    private void open(@Nullable ItemStack stack) {
        ways = stack == null ? List.of() : RecipeIndex.current().makes(stack);
        chosen = stack;
        way = 0;
    }

    /** Shows how to make an ingredient. Nothing happens for one that has no recipe. */
    void show(ItemStack stack) {
        if (RecipeIndex.current().makes(stack).isEmpty() || chosen != null && ItemStack.isSameItemSameComponents(chosen, stack)) {
            return;
        }
        if (chosen != null) {
            before.push(chosen);
        }
        open(stack);
        update();
    }

    private void back() {
        open(null);
        if (before.isEmpty()) {
            choose(null);
        } else {
            open(before.pop());
        }
        update();
    }

    private void add() {
        if (chosen != null) {
            // A machine from another mod may only say what it makes. Then the item is gathered, like one without a recipe.
            boolean counted = !ways.isEmpty() && RecipeIndex.current().core(ways.get(way)) != null;
            screen.change(screen.list().withSaved(BookContents.Saved.of(chosen.copyWithCount(1), amount.amount(),
                    counted ? ways.get(way).ref() : RecipeRef.NONE, screen.registries())));
        }
    }

    private int pageSize() {
        return chosen == null ? ALL_COLUMNS * ALL_ROWS : COLUMNS;
    }

    private int lastPageStart() {
        return found.isEmpty() ? 0 : (found.size() - 1) / pageSize() * pageSize();
    }

    void turn(int pages) {
        first = Math.clamp((long) first + (long) pages * pageSize(), 0, lastPageStart());
        update();
    }

    private void turnWay(int steps) {
        way = Math.floorMod(way + steps, ways.size());
        update();
    }

    private void update() {
        boolean recipe = chosen != null;
        boolean list = recipe && !screen.readOnly();
        less.visible = list;
        amount.visible = list;
        more.visible = list;
        add.visible = list;
        add.active = recipe && screen.usable();
        back.visible = recipe;
        wayBack.visible = ways.size() > 1;
        wayForward.visible = ways.size() > 1;
        int count = items == null ? 0 : items.tabs().size();
        for (int i = 0; i < TABS; i++) {
            if (firstTab + i < count) {
                ItemTabs.Tab shown = items.tabs().get(firstTab + i);
                tabs.get(i).show(shown.icon(), List.of(shown.name()), firstTab + i == tab, false);
            } else {
                tabs.get(i).visible = false;
            }
        }
        tabsBack.visible = firstTab > 0;
        tabsForward.visible = firstTab + TABS < count;
        pageBack.visible = first > 0;
        pageForward.visible = first < lastPageStart();
    }

    void draw(BookGraphics graphics) {
        spots.clear();
        screen.title(graphics, TITLE, x, BookScreen.PAGE_WIDTH);
        screen.rule(graphics, x, y + 16);
        graphics.blitSprite(ResourceLocation.withDefaultNamespace(search.isFocused()
                ? "widget/text_field_highlighted" : "widget/text_field"), x, y + 22, BookScreen.PAGE_WIDTH, 16);
        graphics.blitSprite(SEARCH, x + 3, y + 24, 12, 12);
        ItemStack hovered = results(graphics);
        if (chosen != null) {
            ItemStack inRecipe = recipe(graphics);
            hovered = hovered.isEmpty() ? inRecipe : hovered;
        }
        if (found.size() > pageSize()) {
            Component page = Component.literal(first / pageSize() + 1 + " / " + (lastPageStart() / pageSize() + 1));
            graphics.drawString(font, page, x + (BookScreen.PAGE_WIDTH - font.width(page)) / 2, y + 248, BookScreen.PALE_INK, false);
            screen.faintArrows(graphics, pageBack, pageForward);
        }
        if (!hovered.isEmpty()) {
            graphics.tooltip(hovered);
        }
    }

    private ItemStack results(BookGraphics graphics) {
        return chosen == null ? all(graphics) : row(graphics);
    }

    private ItemStack all(BookGraphics graphics) {
        if (found.isEmpty()) {
            boolean none = RecipeIndex.current().items().isEmpty();
            Component note = Component.translatable(!none ? "doolemc_craftbook.nothing_found"
                    : CraftBookClient.link().serverHasMod() ? "doolemc_craftbook.recipes_lost" : "doolemc_craftbook.no_recipes");
            graphics.drawWordWrap(font, note, x, y + 48, BookScreen.PAGE_WIDTH, BookScreen.PALE_INK);
            return ItemStack.EMPTY;
        }
        graphics.drawString(font, Shown.fitted(items.tabs().get(tab).name(), BookScreen.PAGE_WIDTH), x, y + 43, BookScreen.PALE_INK, false);
        ItemStack hovered = ItemStack.EMPTY;
        for (int i = 0; i < pageSize(); i++) {
            int left = x + 1 + i % ALL_COLUMNS * SLOT_SIZE;
            int top = y + 54 + i / ALL_COLUMNS * SLOT_SIZE;
            graphics.blitSprite(SLOT, left, top, SLOT_SIZE, SLOT_SIZE);
            if (first + i < found.size()) {
                ItemStack stack = found.get(first + i);
                graphics.renderItem(stack, left + 1, top + 1);
                if (spot(graphics, left, top, SLOT_SIZE, stack)) {
                    hovered = stack;
                }
            }
        }
        return hovered;
    }

    private ItemStack row(BookGraphics graphics) {
        ItemStack hovered = ItemStack.EMPTY;
        int end = Math.min(found.size(), first + pageSize());
        for (int i = first; i < end; i++) {
            int left = x + (i - first) * PITCH;
            int top = y + 44;
            ItemStack stack = found.get(i);
            Spot spot = new Spot(left, top, RESULT_SIZE, stack);
            spots.add(spot);
            graphics.blitSprite(RESULT, left, top, RESULT_SIZE, RESULT_SIZE);
            graphics.renderItem(stack, left + 4, top + 4);
            boolean over = spot.contains(graphics.mouseX(), graphics.mouseY());
            if (over || ItemStack.isSameItemSameComponents(chosen, stack)) {
                graphics.renderOutline(left - 1, top - 1, RESULT_SIZE + 2, RESULT_SIZE + 2, 0xFF3E2A1A);
            }
            if (over) {
                hovered = stack;
            }
        }
        if (!found.isEmpty() && found.size() < COLUMNS - 1) {
            Component count = Component.translatable(found.size() == 1 ? "doolemc_craftbook.result" : "doolemc_craftbook.results", found.size());
            graphics.drawString(font, count, x + BookScreen.PAGE_WIDTH - font.width(count), y + 53, BookScreen.PALE_INK, false);
        }
        return hovered;
    }

    private ItemStack recipe(BookGraphics graphics) {
        screen.rule(graphics, x, y + 75);
        if (ways.isEmpty()) {
            graphics.drawString(font, Shown.fitted(chosen.getHoverName(), BookScreen.PAGE_WIDTH), x, y + 82, BookScreen.INK, false);
            graphics.drawWordWrap(font, Component.translatable("doolemc_craftbook.no_recipe"), x, y + 98, BookScreen.PAGE_WIDTH, BookScreen.PALE_INK);
            return ItemStack.EMPTY;
        }
        String number = way + 1 + "/" + ways.size();
        int numberRight = x + BookScreen.PAGE_WIDTH - (ways.size() > 1 ? 11 : 0);
        graphics.drawString(font, number, numberRight - font.width(number), y + 82, BookScreen.PALE_INK, false);
        graphics.drawString(font, Shown.fitted(chosen.getHoverName(), BookScreen.PAGE_WIDTH - 50), x, y + 82, BookScreen.INK, false);
        RecipeEntry entry = ways.get(way);
        ItemStack hovered = ingredients(graphics, entry.shape());

        ItemStack station = entry.shape().station();
        // Said only when it is something other than the usual table.
        if (!station.isEmpty() && !station.is(Items.CRAFTING_TABLE)) {
            graphics.renderItem(station, x + 97, y + 98);
            if (spot(graphics, x + 97, y + 98, 16, station)) {
                hovered = station;
            }
        }
        arrow(graphics, x + 94, y + 117);
        ItemStack made = made(entry);
        graphics.blitSprite(SLOT, x + 126, y + 112, 26, 26);
        graphics.renderItem(made, x + 131, y + 117);
        if (new Spot(x + 126, y + 112, 26, made).contains(graphics.mouseX(), graphics.mouseY())) {
            hovered = made;
        }
        Component gives = Component.translatable("doolemc_craftbook.gives", made.getCount());
        graphics.drawString(font, gives, x + 139 - font.width(gives) / 2, y + 143, BookScreen.PALE_INK, false);
        return hovered;
    }

    private ItemStack made(RecipeEntry entry) {
        return entry.results().stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, chosen)).findFirst().orElse(chosen);
    }

    /** In their places for a crafting table, otherwise one after the other. */
    private ItemStack ingredients(BookGraphics graphics, RecipeShape shape) {
        List<Slot> slots = shape.slots();
        int left = x + 30;
        int top = y + 98;
        ItemStack hovered = ItemStack.EMPTY;
        boolean shaped = shape.shaped() && shape.width() <= GRID && shape.height() <= GRID;
        boolean large = slots.size() > GRID * GRID;
        if (large) {
            return amounts(graphics, shape);
        }
        int columns = shaped ? shape.width() : GRID;
        boolean single = shape.kind() == RecipeShape.Kind.COOKING || slots.size() == 1;
        int cells = single ? 1 : GRID * GRID;
        for (int cell = 0; cell < cells; cell++) {
            int cellX = left + (single ? SLOT_SIZE : cell % GRID * SLOT_SIZE);
            int cellY = top + (single ? SLOT_SIZE : cell / GRID * SLOT_SIZE);
            graphics.blitSprite(SLOT, cellX, cellY, SLOT_SIZE, SLOT_SIZE);
            int index = shaped ? cell % GRID < columns ? cell / GRID * columns + cell % GRID : -1 : cell;
            if (index < 0 || index >= slots.size()) {
                continue;
            }
            Slot slot = slots.get(index);
            if (!slot.stacks().isEmpty()) {
                ItemStack stack = Shown.of(slot).now();
                graphics.renderItem(stack, cellX + 1, cellY + 1);
                if (spot(graphics, cellX, cellY, SLOT_SIZE, stack)) {
                    hovered = stack;
                }
            }
        }
        return hovered;
    }

    /** A recipe for a larger table of another mod does not fit on the page, so it shows how many of each. */
    private ItemStack amounts(BookGraphics graphics, RecipeShape shape) {
        record Pile(ItemStack stack, int count) {
        }
        List<Pile> piles = new ArrayList<>();
        for (Slot slot : shape.slots()) {
            if (slot.stacks().isEmpty()) {
                continue;
            }
            ItemStack stack = Shown.of(slot).now();
            int known = -1;
            for (int i = 0; i < piles.size(); i++) {
                known = ItemStack.isSameItemSameComponents(piles.get(i).stack, stack) ? i : known;
            }
            if (known < 0) {
                piles.add(new Pile(stack, 1));
            } else {
                piles.set(known, new Pile(stack, piles.get(known).count + 1));
            }
        }
        ItemStack hovered = ItemStack.EMPTY;
        for (int i = 0; i < Math.min(piles.size(), WIDE_COLUMNS * GRID); i++) {
            int left = x + i % WIDE_COLUMNS * SLOT_SIZE;
            int top = y + 98 + i / WIDE_COLUMNS * SLOT_SIZE;
            Pile pile = piles.get(i);
            graphics.blitSprite(SLOT, left, top, SLOT_SIZE, SLOT_SIZE);
            graphics.renderItem(pile.stack, left + 1, top + 1);
            graphics.renderItemDecorations(font, pile.stack, left + 1, top + 1, pile.count > 1 ? String.valueOf(pile.count) : null);
            if (spot(graphics, left, top, SLOT_SIZE, pile.stack)) {
                hovered = pile.stack;
            }
        }
        return hovered;
    }

    /** Remembers the place for clicks and marks it under the mouse. */
    private boolean spot(BookGraphics graphics, int left, int top, int size, ItemStack stack) {
        Spot spot = new Spot(left, top, size, stack);
        spots.add(spot);
        if (!spot.contains(graphics.mouseX(), graphics.mouseY())) {
            return false;
        }
        int inner = size - 16 >> 1;
        graphics.fill(RenderType.guiOverlay(), left + inner, top + inner, left + size - inner, top + size - inner, 0x50FFFFFF);
        return true;
    }

    private static void arrow(BookGraphics graphics, int left, int top) {
        int color = 0xFF8D7356;
        graphics.fill(left, top + 6, left + 14, top + 9, color);
        for (int i = 0; i < 8; i++) {
            graphics.fill(left + 14 + i, top + i, left + 15 + i, top + 15 - i, color);
        }
    }

    boolean clicked(double mouseX, double mouseY) {
        for (int i = 0; i < spots.size(); i++) {
            Spot spot = spots.get(i);
            if (spot.contains(mouseX, mouseY)) {
                screen.click();
                if (i < Math.min(found.size() - first, pageSize())) {
                    choose(spot.stack);
                } else {
                    show(spot.stack);
                }
                return true;
            }
        }
        return false;
    }
}
