package com.javaclass.quizcreator.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class LayoutTest {

    @Test
    void addingAChipCreatesItsAnchor() {
        Layout layout = new Layout("test");
        Anchor anchor = layout.addChip("void", "no return value", 100, 200);

        assertEquals(1, layout.getChips().size());
        assertEquals(1, layout.getAnchors().size());
        assertEquals("void", layout.chipFor(anchor).getText());
        assertEquals(anchor, layout.anchorFor(layout.chipFor(anchor)));
        assertEquals(100, anchor.getX());
        assertEquals(200, anchor.getY());
    }

    @Test
    void removingAChipRemovesItsAnchor() {
        Layout layout = new Layout("test");
        Anchor keep = layout.addChip("keep", "", 0, 0);
        Anchor drop = layout.addChip("drop", "", 0, 0);

        layout.removeChip(layout.chipFor(drop));

        assertEquals(1, layout.getAnchors().size());
        assertEquals(keep, layout.getAnchors().getFirst());
    }

    @Test
    void editsNotifyListeners() {
        Layout layout = new Layout("test");
        AtomicInteger count = new AtomicInteger();
        layout.addChangeListener(count::incrementAndGet);

        Anchor anchor = layout.addChip("a", "", 0, 0);
        layout.addCaption("note", "#112233", 20, true, 5, 5);
        layout.removeChip(layout.chipFor(anchor));

        assertEquals(3, count.get());
    }

    @Test
    void captionKeepsValidColorsAndFixesBadOnes() {
        Layout layout = new Layout("test");
        Caption caption = layout.addCaption("hi", "#c00000", 20, false, 0, 0);
        assertEquals("#C00000", caption.getColor());

        caption.setColor("red; -fx-evil: 1");
        assertEquals(Caption.DEFAULT_COLOR, caption.getColor());

        caption.setFontSize(5000);
        assertEquals(Caption.MAX_SIZE, caption.getFontSize());
    }
}
