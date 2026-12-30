package dev.doolemc.craftbook.client;

import dev.doolemc.craftbook.core.ListPlace;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The small list on the screen of what is still missing, and with ticks of what is already there. */
final class MissingList {
    private static final int MAX_ROWS = 8;
    private static final int HEADER = 13;
    private static final int ROW = 21;
    private static final int TEXT_LEFT = 24;
    private static final int MIN_WIDTH = 128;

    private record Row(ItemStack stack, Component name, Component amount, boolean done) {
    }

    private final Font font = Minecraft.getInstance().font;
    private final Component title;
    private final List<Row> rows;
    private final int more;
    private final int width;
    private final int height;

    private MissingList(String name, List<Row> all, boolean ticks) {
        title = name.isEmpty() ? Component.translatable("doolemc_craftbook.list") : Component.literal(name);
        if (all.size() > MAX_ROWS) {
            // What is there must not push out what is missing.
            all.sort(Comparator.comparing(Row::done));
        }
        rows = all.subList(0, Math.min(MAX_ROWS, all.size()));
        more = all.size() - rows.size();
        int text = font.width(title) - TEXT_LEFT;
        for (Row row : rows) {
            text = Math.max(text, Math.max(font.width(row.name), font.width(row.amount)));
        }
        width = Math.max(MIN_WIDTH, TEXT_LEFT + text + 6 + (ticks ? Tick.WIDTH + 3 : 0));
        height = HEADER + 3 + rows.size() * ROW + (more > 0 ? font.lineHeight + 2 : 0) + 3;
    }

    static MissingList of(BookView view, boolean ticks) {
        List<Row> rows = new ArrayList<>();
        for (BookView.TotalRow total : view.totals()) {
            // The parts of a broken down line are listed themselves.
            if (total.line().open()) {
                continue;
            }
            boolean done = total.done();
            if (!done || ticks) {
                rows.add(new Row(total.shown().now(), total.shown().name(),
                        Amounts.text(done ? total.line().need() : total.missing(), total.stackSize()), done));
            }
        }
        if (ticks) {
            view.saved().stream().filter(saved -> saved.done() && !saved.gather()).forEach(saved -> rows.add(new Row(saved.stack(),
                    saved.stack().getHoverName(), Amounts.text(saved.saved().amount(), saved.stack().getMaxStackSize()), true)));
        }
        return new MissingList(view.name(), rows, ticks);
    }

    /** To have something to move when nothing is missing. */
    static MissingList example(boolean ticks) {
        List<Row> rows = new ArrayList<>();
        example(rows, new ItemStack(Items.COBBLESTONE), 628, false);
        example(rows, new ItemStack(Items.IRON_INGOT), 243, false);
        example(rows, new ItemStack(Items.BOOKSHELF), 52, ticks);
        return new MissingList("", rows, ticks);
    }

    private static void example(List<Row> rows, ItemStack stack, int amount, boolean done) {
        rows.add(new Row(stack, stack.getHoverName(), Amounts.text(amount, stack.getMaxStackSize()), done));
    }

    boolean empty() {
        return rows.isEmpty();
    }

    int width() {
        return width;
    }

    int height() {
        return height;
    }

    ListPlace.Box box(GuiGraphics graphics, ListPlace place) {
        return place.box(graphics.guiWidth(), graphics.guiHeight(), width, height, (int) Minecraft.getInstance().getWindow().getGuiScale());
    }

    void draw(GuiGraphics graphics, ListPlace.Box box) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(box.left(), box.top(), 0);
        pose.scale(box.scale(), box.scale(), 1);
        graphics.fill(0, 0, width, HEADER, 0x98000000);
        graphics.fill(0, HEADER, width, height, 0x72000000);
        graphics.drawString(font, title, (width - font.width(title)) / 2, 3, 0xFFFFF0C8, true);
        int y = HEADER + 3;
        for (Row row : rows) {
            graphics.renderItem(row.stack, 4, y + 2);
            graphics.drawString(font, row.name, TEXT_LEFT, y + 1, row.done ? 0xFFA8A8A8 : 0xFFFFFFFF, true);
            graphics.drawString(font, row.amount, TEXT_LEFT, y + 11, row.done ? 0xFF8C8A84 : 0xFFD8D4CA, true);
            if (row.done) {
                Tick.draw(graphics, width - Tick.WIDTH - 5, y + 6);
            }
            y += ROW;
        }
        if (more > 0) {
            graphics.drawString(font, Component.translatable("doolemc_craftbook.list.more", more), TEXT_LEFT, y + 1, 0xFFD8D4CA, true);
        }
        pose.popPose();
    }
}
