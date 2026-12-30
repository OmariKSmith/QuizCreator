package com.javaclass.quizcreator.model;

import java.util.HashSet;
import java.util.Set;

/** One play-through of a layout. It holds the rules and score, and knows nothing about the screen. */
public class PlaySession {
    private final Layout layout;
    private final PlayOrder order;
    private final Set<String> filledAnchorIds = new HashSet<>();
    private int misses;

    public PlaySession(Layout layout, PlayOrder order) {
        this.layout = layout;
        this.order = order;
    }

    public Layout getLayout() {
        return layout;
    }

    public boolean isFilled(Anchor anchor) {
        return filledAnchorIds.contains(anchor.getId());
    }

    /** True if the anchor is empty and the order rules allow it to be filled now. */
    public boolean isOpen(Anchor anchor) {
        return !isFilled(anchor) && order.isAllowed(anchor, this);
    }

    /** Checks a drop and updates the score. */
    public DropResult submit(Chip chip, Anchor anchor) {
        if (!isOpen(anchor)) {
            return DropResult.NOT_AVAILABLE;
        }
        if (anchor.getChipId().equals(chip.getId())) {
            filledAnchorIds.add(anchor.getId());
            return DropResult.CORRECT;
        }
        misses++;
        return DropResult.WRONG;
    }

    public int getMisses() {
        return misses;
    }

    public int getFilledCount() {
        return filledAnchorIds.size();
    }

    public boolean isComplete() {
        return filledAnchorIds.size() == layout.getAnchors().size();
    }
}
