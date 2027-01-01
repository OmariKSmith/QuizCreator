package com.javaclass.quizcreator.model;

import com.javaclass.quizcreator.security.PasswordHasher;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A whole quiz: an ordered list of pages (each page is a {@link Layout}) and the
 * optional admin password. This is the object that is saved to and loaded from a file.
 * A player works through the pages one after another in a single run.
 */
//todo 1. change class name to QuizDAO 2. pages to quizPages
public class Quiz {
    private String name;
    private String passwordHash;
    private final List<Layout> pages = new ArrayList<>();
    private final List<Runnable> listeners = new ArrayList<>();

    public Quiz(String name) {
        this.name = Objects.requireNonNull(name, "name");
    }

    /** A new quiz that already has one empty page, so there is always something to edit. */
    public static Quiz blank(String name) {
        Quiz quiz = new Quiz(name);
        quiz.addPage("Page 1");
        return quiz;
    }
    /** Inserts a copy of the page just after it and returns the copy. */
    public Layout duplicatePage(Layout page) {
        int at = pages.indexOf(page);
        if (at < 0) {
            throw new IllegalArgumentException("That page is not part of this quiz");
        }
        Layout copy = page.copy(page.getName() + " (copy)");
        attach(copy);
        pages.add(at + 1, copy);
        markChanged();
        return copy;
    }
    // ----- basic properties -----

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = Objects.requireNonNull(name, "name");
    }

    // ----- pages -----

    public List<Layout> getPages() {
        return Collections.unmodifiableList(pages);
    }

    public int getPageCount() {
        return pages.size();
    }

    public int indexOf(Layout page) {
        return pages.indexOf(page);
    }

    /** Adds a new empty page at the end and returns it. */
    public Layout addPage(String pageName) {
        Layout page = new Layout(pageName);
        attach(page);
        pages.add(page);
        markChanged();
        return page;
    }

    /** Used when loading a file: adds an existing page without raising a change event. */
    public void restorePage(Layout page) {
        attach(page);
        pages.add(page);
    }

    public void renamePage(Layout page, String newName) {
        page.setName(newName);
        markChanged();
    }

    /** Removes a page. A quiz always keeps at least one page, so the last one stays. */
    public boolean removePage(Layout page) {
        if (pages.size() <= 1 || !pages.remove(page)) {
            return false;
        }
        markChanged();
        return true;
    }

    /** Moves a page earlier (negative) or later (positive) in the play order. */
    public void movePage(Layout page, int offset) {
        int from = pages.indexOf(page);
        if (from < 0) {
            return;
        }
        int to = Math.clamp(from + offset, 0, pages.size() - 1);
        if (to == from) {
            return;
        }
        pages.remove(from);
        pages.add(to, page);
        markChanged();
    }

    /** Edits to a page count as edits to the quiz, for example to show unsaved changes. */
    private void attach(Layout page) {
        page.addChangeListener(this::markChanged);
    }

    // ----- admin password -----

    public boolean hasPassword() {
        return passwordHash != null;
    }

    /** Sets the admin password. An empty password removes it. */
    public void setPassword(char[] password) {
        passwordHash = (password == null || password.length == 0)
                ? null
                : PasswordHasher.hash(password);
        markChanged();
    }

    /** True if the quiz has no password, or the typed one matches. */
    public boolean checkPassword(char[] typed) {
        return passwordHash == null || PasswordHasher.matches(typed, passwordHash);
    }

    /** The stored hash, for saving. Null when there is no password. */
    public String getPasswordHash() {
        return passwordHash;
    }

    /** Used when loading a file. */
    public void restorePasswordHash(String hash) {
        this.passwordHash = hash;
    }

    // ----- change notification -----

    public void addChangeListener(Runnable listener) {
        listeners.add(listener);
    }

    public void markChanged() {
        for (Runnable listener : List.copyOf(listeners)) {
            listener.run();
        }
    }
}
