package dev.craftbook.client;

import dev.craftbook.core.ListPlace;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The small list on the screen of what is still missing. */
final class MissingList {
    private static final int MAX_ROWS = 8;
    private static final int HEADER = 13;
    private static final int ROW = 21;
    private static final int TEXT_LEFT = 24;
    private static final int MIN_WIDTH = 128;
    private static final Component TITLE = Component.translatable("craftbook.list");

    private record Row(ItemStack stack, Component name, Component amount) {
    }

    private final Font font = Minecraft.getInstance().font;
    private final List<Row> rows;
    private final int more;
    private final int width;
    private final int height;

    private MissingList(List<Row> all) {
        rows = all.subList(0, Math.min(MAX_ROWS, all.size()));
        more = all.size() - rows.size();
        int text = 0;
        for (Row row : rows) {
            text = Math.max(text, Math.max(font.width(row.name), font.width(row.amount)));
        }
        width = Math.max(MIN_WIDTH, TEXT_LEFT + text + 6);
        height = HEADER + 3 + rows.size() * ROW + (more > 0 ? font.lineHeight + 2 : 0) + 3;
    }

    static MissingList of(BookView view) {
        List<Row> rows = new ArrayList<>();
        for (BookView.TotalRow total : view.totals()) {
            // The parts of a broken down line are listed themselves.
            if (!total.line().done() && !total.line().open()) {
                rows.add(new Row(total.shown().now(), total.shown().name(), Amounts.text(total.missing(), total.stackSize())));
            }
        }
        return new MissingList(rows);
    }

    /** To have something to move when nothing is missing. */
    static MissingList example() {
        List<Row> rows = new ArrayList<>();
        example(rows, new ItemStack(Items.COBBLESTONE), 628);
        example(rows, new ItemStack(Items.IRON_INGOT), 243);
        example(rows, new ItemStack(Items.BOOKSHELF), 52);
        return new MissingList(rows);
    }

    private static void example(List<Row> rows, ItemStack stack, int amount) {
        rows.add(new Row(stack, stack.getHoverName(), Amounts.text(amount, stack.getMaxStackSize())));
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
        graphics.drawString(font, TITLE, (width - font.width(TITLE)) / 2, 3, 0xFFFFF0C8, true);
        int y = HEADER + 3;
        for (Row row : rows) {
            graphics.renderItem(row.stack, 4, y + 2);
            graphics.drawString(font, row.name, TEXT_LEFT, y + 1, 0xFFFFFFFF, true);
            graphics.drawString(font, row.amount, TEXT_LEFT, y + 11, 0xFFD8D4CA, true);
            y += ROW;
        }
        if (more > 0) {
            graphics.drawString(font, Component.translatable("craftbook.list.more", more), TEXT_LEFT, y + 1, 0xFFD8D4CA, true);
        }
        pose.popPose();
    }
}
