package dev.doolemc.craftbook.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Ticks off what was gathered for a list. A tick stays when the items are put away or used, as long as the list does not
 * ask for more. What was there when the list was made or changed is ticked off without news.
 */
public final class Gathering {
    /**
     * @param gathered parts that are all there now
     * @param made saved items that are all there now
     * @param complete the last part of the list is there now
     */
    public record News(List<Line> gathered, List<Goal> made, boolean complete) {
        public static final News NONE = new News(List.of(), List.of(), false);
    }

    private Object list;
    private boolean complete;

    /** What a tick for a line is kept under. */
    public static String key(Line line) {
        return line.ingredient().id();
    }

    public static String key(Goal goal) {
        return "saved " + goal.item();
    }

    /** @param ticks how many of each thing were gathered when it was ticked off */
    public static boolean ticked(Map<String, Long> ticks, String key, long need) {
        return ticks.getOrDefault(key, 0L) >= need;
    }

    /**
     * @param list anything that is equal as long as the list is the same
     * @param ticks of this list, gets the new ones
     */
    public News look(Object list, Map<String, Long> ticks, List<Goal> goals, List<Line> lines) {
        List<Line> gathered = new ArrayList<>();
        boolean all = !goals.isEmpty();
        for (Line line : lines) {
            if (line.done() && !ticked(ticks, key(line), line.need())) {
                ticks.put(key(line), line.need());
                gathered.add(line);
            }
            // The parts of a broken down line are listed themselves.
            all &= line.open() || ticked(ticks, key(line), line.need());
        }
        List<Goal> made = new ArrayList<>();
        for (Goal goal : goals) {
            if (goal.done() && !ticked(ticks, key(goal), goal.amount())) {
                ticks.put(key(goal), (long) goal.amount());
                made.add(goal);
            }
            // Nobody can say the parts of a missing item.
            all &= !goal.missing();
        }
        boolean same = list.equals(this.list);
        News news = same ? new News(List.copyOf(gathered), List.copyOf(made), all && !complete) : News.NONE;
        this.list = list;
        complete = all || same && complete;
        return news;
    }
}
