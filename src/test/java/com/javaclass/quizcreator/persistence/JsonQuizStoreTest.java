package com.javaclass.quizcreator.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.javaclass.quizcreator.model.Anchor;
import com.javaclass.quizcreator.model.Caption;
import com.javaclass.quizcreator.model.Layout;
import com.javaclass.quizcreator.model.Quiz;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonQuizStoreTest {

    private final JsonQuizStore store = new JsonQuizStore();

    @TempDir
    Path dir;

    /** A one-page quiz that wraps the given page. */
    private static Quiz quizOf(Layout page) {
        Quiz quiz = new Quiz(page.getName());
        quiz.restorePage(page);
        return quiz;
    }

    private Layout loadFirstPage(Path file) throws IOException {
        return store.load(file).getPages().getFirst();
    }

    private Path write(String json) throws IOException {
        Path file = dir.resolve("layout.json");
        Files.writeString(file, json);
        return file;
    }

    @Test
    void roundTripKeepsEverything() throws IOException {
        Layout original = new Layout("Java methods", 1000, 500);
        Anchor first = original.addChip("public", "Access modifier", 120.5, 80);
        Anchor second = original.addChip("}", "", 300, 400);
        Anchor third = original.addChip("}", "closes the loop", 320, 440);
        first.setOrder(1);
        second.setOrder(2);
        original.addCaption("Build the method\nfrom left to right", "#C00000", 22, true, 40, 12);
        Quiz quiz = quizOf(original);
        quiz.setPassword("secret".toCharArray());

        Path file = dir.resolve("saved.json");
        store.save(quiz, file);
        Quiz loadedQuiz = store.load(file);
        Layout loaded = loadedQuiz.getPages().getFirst();

        assertEquals("Java methods", loaded.getName());
        assertEquals(1000, loaded.getWorkWidth());
        assertEquals(500, loaded.getWorkHeight());
        assertEquals(3, loaded.getChips().size());
        assertEquals(3, loaded.getAnchors().size());

        Anchor loadedFirst = loaded.getAnchors().getFirst();
        assertEquals(first.getId(), loadedFirst.getId());
        assertEquals("public", loaded.chipFor(loadedFirst).getText());
        assertEquals("Access modifier", loaded.chipFor(loadedFirst).getHint());
        assertEquals(120.5, loadedFirst.getX());
        assertEquals(1, loadedFirst.getOrder());
        assertNull(loaded.getAnchors().get(2).getOrder());

        // Two chips with the same text stay two separate chips.
        assertEquals("}", loaded.chipFor(loaded.getAnchors().get(1)).getText());
        assertEquals("}", loaded.chipFor(loaded.getAnchors().get(2)).getText());
        assertEquals(second.getChipId(), loaded.getAnchors().get(1).getChipId());
        assertEquals(third.getChipId(), loaded.getAnchors().get(2).getChipId());

        Caption caption = loaded.getCaptions().getFirst();
        assertEquals("Build the method\nfrom left to right", caption.getText());
        assertEquals("#C00000", caption.getColor());
        assertEquals(22, caption.getFontSize());
        assertTrue(caption.isBold());

        assertTrue(loadedQuiz.hasPassword());
        assertTrue(loadedQuiz.checkPassword("secret".toCharArray()));
        assertFalse(loadedQuiz.checkPassword("nope".toCharArray()));
    }

    @Test
    void chipColorsSurviveASaveAndLoad() throws IOException {
        Layout original = new Layout("colors");
        Anchor colored = original.addChip("void", "", 10, 10);
        original.addChip("plain", "", 20, 20);
        original.chipFor(colored).setColor("#1E88E5");

        Path file = dir.resolve("colors.json");
        store.save(quizOf(original), file);
        Layout loaded = loadFirstPage(file);

        assertEquals("#1E88E5", loaded.getChips().get(0).getColor());
        assertNull(loaded.getChips().get(1).getColor(), "no color was set, so none is stored");
    }

    @Test
    void anInvalidChipColorInAFileBecomesTheDefault() throws IOException {
        Path file = write("""
                {"version":1,"name":"c",
                 "chips":[{"id":"c1","text":"x","color":"red; -fx-evil: 1"}],
                 "anchors":[{"id":"a1","chipId":"c1","x":1,"y":2}]}
                """);
        assertNull(loadFirstPage(file).getChips().getFirst().getColor());
    }

    @Test
    void aQuizWithSeveralPagesKeepsThemInOrder() throws IOException {
        Quiz quiz = new Quiz("Chain");
        Layout one = quiz.addPage("Warm-up");
        Layout two = quiz.addPage("Main");
        Layout three = quiz.addPage("Bonus");
        one.addChip("a", "first", 10, 10);
        two.addChip("b", "", 20, 20);
        two.addChip("c", "", 30, 30);
        three.addCaption("note", "#112233", 20, false, 5, 5);
        three.addChip("d", "", 40, 40);

        Path file = dir.resolve("chain.json");
        store.save(quiz, file);
        Quiz loaded = store.load(file);

        assertEquals("Chain", loaded.getName());
        assertEquals(3, loaded.getPageCount());
        assertEquals("Warm-up", loaded.getPages().get(0).getName());
        assertEquals("Main", loaded.getPages().get(1).getName());
        assertEquals("Bonus", loaded.getPages().get(2).getName());
        assertEquals(1, loaded.getPages().get(0).getChips().size());
        assertEquals(2, loaded.getPages().get(1).getChips().size());
        assertEquals(1, loaded.getPages().get(2).getCaptions().size());
    }

    @Test
    void rejectsAQuizWithoutPages() throws IOException {
        assertThrows(LayoutFormatException.class,
                () -> store.load(write("{\"version\":2,\"name\":\"x\",\"pages\":[]}")));
        assertThrows(LayoutFormatException.class,
                () -> store.load(write("{\"version\":2,\"name\":\"x\"}")));
    }

    @Test
    void aBadPageIsRejectedEvenWhenOthersAreFine() throws IOException {
        Path file = write("""
                {"version":2,"name":"x","pages":[
                  {"name":"ok","chips":[],"anchors":[]},
                  {"name":"bad","chips":[{"id":"c","text":"t"}],"anchors":[]}]}
                """);
        assertThrows(LayoutFormatException.class, () -> store.load(file));
    }

    @Test
    void savingLeavesNoTemporaryFile() throws IOException {
        store.save(Quiz.blank("x"), dir.resolve("a.json"));
        try (var files = Files.list(dir)) {
            assertEquals(1, files.count());
        }
    }

    @Test
    void layoutsSavedBeforeCaptionsExistedStillLoad() throws IOException {
        Path file = write("""
                {"version":1,"name":"old",
                 "chips":[{"id":"c1","text":"void","hint":"h"}],
                 "anchors":[{"id":"a1","chipId":"c1","x":10,"y":20}]}
                """);
        Quiz quiz = store.load(file);
        Layout layout = quiz.getPages().getFirst();

        assertEquals(1, quiz.getPageCount());
        assertEquals("old", quiz.getName(), "a version 1 file becomes a quiz with one page");
        assertEquals(1, layout.getChips().size());
        assertTrue(layout.getCaptions().isEmpty());
        assertEquals(Layout.DEFAULT_WORK_WIDTH, layout.getWorkWidth());
        assertFalse(quiz.hasPassword());
    }

    @Test
    void anInvalidCaptionColorFallsBackToTheDefault() throws IOException {
        Path file = write("""
                {"version":1,"name":"c","chips":[],"anchors":[],
                 "captions":[{"id":"t","text":"hi","color":"red; -fx-x: 1","x":0,"y":0}]}
                """);
        assertEquals(Caption.DEFAULT_COLOR, loadFirstPage(file).getCaptions().getFirst().getColor());
    }

    @Test
    void rejectsFilesFromANewerVersion() throws IOException {
        Path file = write("{\"version\":99,\"name\":\"future\"}");
        assertThrows(LayoutFormatException.class, () -> store.load(file));
    }

    @Test
    void rejectsAnAnchorWhoseChipIsMissing() throws IOException {
        Path file = write("""
                {"version":1,"name":"bad","chips":[],
                 "anchors":[{"id":"a1","chipId":"ghost","x":1,"y":2}]}
                """);
        assertThrows(LayoutFormatException.class, () -> store.load(file));
    }

    @Test
    void rejectsAChipWithoutAnAnchor() throws IOException {
        Path file = write("""
                {"version":1,"name":"bad",
                 "chips":[{"id":"c1","text":"void"}],"anchors":[]}
                """);
        assertThrows(LayoutFormatException.class, () -> store.load(file));
    }

    @Test
    void rejectsDuplicateIds() throws IOException {
        Path file = write("""
                {"version":1,"name":"bad",
                 "chips":[{"id":"x","text":"a"},{"id":"x","text":"b"}],
                 "anchors":[]}
                """);
        assertThrows(LayoutFormatException.class, () -> store.load(file));
    }

    @Test
    void rejectsGarbageAndEmptyFiles() throws IOException {
        assertThrows(LayoutFormatException.class, () -> store.load(write("not json at all")));
        assertThrows(LayoutFormatException.class, () -> store.load(write("")));
        assertThrows(LayoutFormatException.class, () -> store.load(write("[1,2,3]")));
    }

    @Test
    void aMissingFileIsAnOrdinaryIoError() {
        assertThrows(IOException.class, () -> store.load(dir.resolve("missing.json")));
    }
}
