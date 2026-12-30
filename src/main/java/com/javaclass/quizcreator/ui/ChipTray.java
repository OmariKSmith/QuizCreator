package com.javaclass.quizcreator.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Arranges chips in rows inside the component area. The area grows with the
 * number of chips, so nothing can overflow it.
 */
final class ChipTray {
    private static final double SIDE_MARGIN = 24;
    private static final double TOP_PADDING = 18;
    private static final double BOTTOM_PADDING = 18;
    private static final double GAP = 14;
    private static final double ROW_GAP = 12;
    private static final double MIN_HEIGHT = 90;

    /**
     * Sets every chip's home position and returns the height the area needs.
     *
     * @param shuffle true to scatter the chips in random order (play mode)
     */
    double arrange(List<ChipView> chips, double width, boolean shuffle) {
        List<ChipView> ordered = new ArrayList<>(chips);
        if (shuffle) {
            Collections.shuffle(ordered);
        }

        double usable = width - 2 * SIDE_MARGIN;
        List<List<ChipView>> rows = new ArrayList<>();
        List<ChipView> row = new ArrayList<>();
        double used = 0;
        for (ChipView chip : ordered) {
            double chipWidth = chip.getPrefWidth();
            if (!row.isEmpty() && used + GAP + chipWidth > usable) {
                rows.add(row);
                row = new ArrayList<>();
                used = 0;
            }
            used += (row.isEmpty() ? 0 : GAP) + chipWidth;
            row.add(chip);
        }
        if (!row.isEmpty()) {
            rows.add(row);
        }

        double y = TOP_PADDING;
        for (List<ChipView> line : rows) {
            double lineWidth = line.stream().mapToDouble(ChipView::getPrefWidth).sum()
                    + GAP * (line.size() - 1);
            double x = (width - lineWidth) / 2;
            for (ChipView chip : line) {
                chip.setHome(x, y);
                x += chip.getPrefWidth() + GAP;
            }
            y += ChipView.HEIGHT + ROW_GAP;
        }
        return rows.isEmpty() ? MIN_HEIGHT : Math.max(MIN_HEIGHT, y - ROW_GAP + BOTTOM_PADDING);
    }
}
