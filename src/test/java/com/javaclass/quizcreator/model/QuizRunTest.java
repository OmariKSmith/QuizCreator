package com.javaclass.quizcreator.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class QuizRunTest {

    /** Plays a page, making the given number of wrong drops on the way. */
    private static PlaySession finish(Layout page, int wrongDrops) {
        PlaySession session = new PlaySession(page, new NumberedOrder());
        Anchor first = page.getAnchors().getFirst();
        for (int i = 0; i < wrongDrops; i++) {
            Chip other = page.getChips().get(page.getChips().size() - 1);
            session.submit(other, first);
        }
        for (Anchor anchor : page.getAnchors()) {
            session.submit(page.chipFor(anchor), anchor);
        }
        return session;
    }

    private static Quiz threePageQuiz() {
        Quiz quiz = new Quiz("q");
        Layout one = quiz.addPage("one");
        Layout empty = quiz.addPage("empty");
        Layout two = quiz.addPage("two");
        one.addChip("a", "", 0, 0);
        one.addChip("b", "", 10, 10);
        two.addChip("c", "", 0, 0);
        return quiz;
    }

    @Test
    void pagesWithoutChipsAreSkipped() {
        QuizRun run = new QuizRun(threePageQuiz());
        assertEquals(2, run.getPageCount());
        assertEquals("one", run.getPageName(0));
        assertEquals("two", run.getPageName(1));
    }

    @Test
    void aQuizWithNoChipsIsNotPlayable() {
        assertFalse(new QuizRun(Quiz.blank("q")).isPlayable());
    }

    @Test
    void movesThroughPagesAndAddsUpTheMisses() {
        Quiz quiz = threePageQuiz();
        QuizRun run = new QuizRun(quiz);
        assertEquals(1, run.getPageNumber());

        run.recordFinished(finish(run.current(), 2));
        assertTrue(run.hasNext());
        run.advance();
        assertEquals(2, run.getPageNumber());
        assertSame(quiz.getPages().get(2), run.current());

        run.recordFinished(finish(run.current(), 0));
        assertFalse(run.hasNext());
        assertEquals(2, run.getPageMisses(0));
        assertEquals(0, run.getPageMisses(1));
        assertEquals(2, run.getTotalMisses());
    }



    @Test
    void cannotAdvanceBeforeThePageIsFinished() {
        QuizRun run = new QuizRun(threePageQuiz());
        assertThrows(IllegalStateException.class, run::advance);
    }

    @Test
    void jumpingToAPageSkipsTheOthersAndReplayClearsItsResult() {
        QuizRun run = new QuizRun(threePageQuiz());

        run.jumpTo(1);                       // go straight to the second page
        assertEquals(2, run.getPageNumber());
        assertFalse(run.isPlayed(0));

        run.jumpTo(0);                       // page "one" has two chips, so wrong drops are possible
        run.recordFinished(finish(run.current(), 3));
        assertTrue(run.isPlayed(0));
        assertEquals(3, run.getPageMisses(0));
        assertEquals(3, run.getTotalMisses());
        assertFalse(run.isPlayed(1), "the page that was skipped has no result");

        run.jumpTo(0);                       // replaying the page clears its old result
        assertFalse(run.isPlayed(0));
        assertEquals(0, run.getTotalMisses());
    }
}
