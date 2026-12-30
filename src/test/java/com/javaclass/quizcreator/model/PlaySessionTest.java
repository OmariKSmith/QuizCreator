package com.javaclass.quizcreator.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PlaySessionTest {

    private final Layout layout = new Layout("test");

    private PlaySession session() {
        return new PlaySession(layout, new NumberedOrder());
    }

    @Test
    void chipsWithTheSameTextAreIndependent() {
        Anchor first = layout.addChip("}", "", 10, 10);
        Anchor second = layout.addChip("}", "", 50, 50);
        PlaySession session = session();

        // The first "}" does not fit the second "}" anchor.
        assertEquals(DropResult.WRONG, session.submit(layout.chipFor(first), second));
        assertEquals(1, session.getMisses());
        assertEquals(DropResult.CORRECT, session.submit(layout.chipFor(first), first));
    }

    @Test
    void rightChipOnRightAnchorIsCorrectAndCostsNothing() {
        Anchor anchor = layout.addChip("public", "", 10, 10);
        PlaySession session = session();

        assertEquals(DropResult.CORRECT, session.submit(layout.chipFor(anchor), anchor));
        assertEquals(0, session.getMisses());
        assertTrue(session.isFilled(anchor));
        assertTrue(session.isComplete());
    }

    @Test
    void unnumberedAnchorsCanBeFilledInAnyOrder() {
        Anchor a = layout.addChip("a", "", 0, 0);
        Anchor b = layout.addChip("b", "", 0, 0);
        PlaySession session = session();

        assertTrue(session.isOpen(a));
        assertTrue(session.isOpen(b));
        assertEquals(DropResult.CORRECT, session.submit(layout.chipFor(b), b));
        assertEquals(DropResult.CORRECT, session.submit(layout.chipFor(a), a));
        assertTrue(session.isComplete());
    }

    @Test
    void numberedAnchorWaitsForLowerNumbers() {
        Anchor one = layout.addChip("one", "", 0, 0);
        Anchor two = layout.addChip("two", "", 0, 0);
        one.setOrder(1);
        two.setOrder(2);
        PlaySession session = session();

        assertEquals(DropResult.NOT_AVAILABLE, session.submit(layout.chipFor(two), two));
        assertEquals(0, session.getMisses(), "an early drop is not a miss");

        session.submit(layout.chipFor(one), one);
        assertEquals(DropResult.CORRECT, session.submit(layout.chipFor(two), two));
    }

    @Test
    void sameNumberFormsAGroupThatMustFinishBeforeTheNext() {
        Anchor a = layout.addChip("a", "", 0, 0);
        Anchor b = layout.addChip("b", "", 0, 0);
        Anchor c = layout.addChip("c", "", 0, 0);
        a.setOrder(1);
        b.setOrder(1);
        c.setOrder(2);
        PlaySession session = session();

        assertTrue(session.isOpen(a));
        assertTrue(session.isOpen(b));
        assertFalse(session.isOpen(c));

        session.submit(layout.chipFor(b), b);
        assertFalse(session.isOpen(c), "group 1 is not finished yet");

        session.submit(layout.chipFor(a), a);
        assertTrue(session.isOpen(c));
    }

    @Test
    void unnumberedAnchorsIgnoreTheSequence() {
        Anchor numbered = layout.addChip("n", "", 0, 0);
        Anchor free = layout.addChip("f", "", 0, 0);
        numbered.setOrder(5);
        assertTrue(session().isOpen(free));
    }

    @Test
    void aFilledAnchorCannotBeFilledAgain() {
        Anchor anchor = layout.addChip("x", "", 0, 0);
        PlaySession session = session();
        session.submit(layout.chipFor(anchor), anchor);

        assertEquals(DropResult.NOT_AVAILABLE, session.submit(layout.chipFor(anchor), anchor));
    }

    @Test
    void wrongChipOnAnOpenAnchorCountsAsAMiss() {
        Anchor a = layout.addChip("a", "", 0, 0);
        Anchor b = layout.addChip("b", "", 0, 0);
        PlaySession session = session();

        assertEquals(DropResult.WRONG, session.submit(layout.chipFor(a), b));
        assertEquals(DropResult.WRONG, session.submit(layout.chipFor(b), a));
        assertEquals(2, session.getMisses());
        assertFalse(session.isComplete());
    }
}
