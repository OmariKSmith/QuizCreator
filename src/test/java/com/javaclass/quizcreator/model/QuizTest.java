package com.javaclass.quizcreator.model;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QuizTest {

    @Test
    void aBlankQuizHasOnePage() {
        Quiz quiz = Quiz.blank("q");
        assertEquals(1, quiz.getPageCount());
    }

    @Test
    void theLastPageCannotBeRemoved() {
        Quiz quiz = Quiz.blank("q");
        assertFalse(quiz.removePage(quiz.getPages().getFirst()));
        assertEquals(1, quiz.getPageCount());
    }

    @Test
    void pagesCanBeRemovedAndMoved() {
        Quiz quiz = new Quiz("q");
        Layout a = quiz.addPage("a");
        Layout b = quiz.addPage("b");
        Layout c = quiz.addPage("c");

        quiz.movePage(c, -2);
        assertSame(c, quiz.getPages().getFirst());
        quiz.movePage(c, -5);          // clamped, so it stays first
        assertSame(c, quiz.getPages().get(0));
        quiz.movePage(a, 9);
        assertSame(a, quiz.getPages().get(2));

        assertTrue(quiz.removePage(b));
        assertEquals(2, quiz.getPageCount());
    }

    @Test
    void editingAPageCountsAsEditingTheQuiz() {
        Quiz quiz = new Quiz("q");
        Layout page = quiz.addPage("p");
        AtomicInteger changes = new AtomicInteger();
        quiz.addChangeListener(changes::incrementAndGet);

        page.addChip("x", "", 0, 0);
        quiz.renamePage(page, "renamed");
        quiz.addPage("another");

        assertEquals(3, changes.get());
        assertEquals("renamed", page.getName());
    }

    @Test
    void quizWithoutPasswordAlwaysPasses() {
        Quiz quiz = Quiz.blank("q");
        assertFalse(quiz.hasPassword());
        assertTrue(quiz.checkPassword("anything".toCharArray()));
    }

    @Test
    void passwordMustMatchAndAnEmptyOneRemovesIt() {
        Quiz quiz = Quiz.blank("q");
        quiz.setPassword("secret".toCharArray());

        assertTrue(quiz.hasPassword());
        assertTrue(quiz.checkPassword("secret".toCharArray()));
        assertFalse(quiz.checkPassword("wrong".toCharArray()));
        assertFalse(quiz.checkPassword(new char[0]));

        quiz.setPassword(new char[0]);
        assertFalse(quiz.hasPassword());
    }

    @Test
    void duplicatingAPageCopiesItsContentWithNewIds() {
        Quiz quiz = Quiz.blank("q");
        Layout original = quiz.getPages().getFirst();
        Anchor anchor = original.addChip("void", "Return type", 10, 20);
        anchor.setOrder(2);
        original.chipFor(anchor).setColor("#1E88E5");
        original.addCaption("note", "#112233", 20, true, 5, 5);

        Layout copy = quiz.duplicatePage(original);

        assertSame(copy, quiz.getPages().get(1));
        assertEquals("Page 1 (copy)", copy.getName());
        Anchor copiedAnchor = copy.getAnchors().getFirst();
        assertEquals("void", copy.chipFor(copiedAnchor).getText());
        assertEquals("#1E88E5", copy.chipFor(copiedAnchor).getColor());
        assertEquals(2, copiedAnchor.getOrder());
        assertEquals(1, copy.getCaptions().size());
        assertNotEquals(anchor.getChipId(), copiedAnchor.getChipId());

        copy.addChip("extra", "", 0, 0);
        assertEquals(1, original.getChips().size(), "the original is untouched");
    }
}
