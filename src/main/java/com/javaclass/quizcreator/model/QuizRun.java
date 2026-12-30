package com.javaclass.quizcreator.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One play-through of a whole quiz: the pages that have chips, and the missed drops
 * of each page that was played. The player may jump to any page, so results are kept
 * per page; a page that was not played has no result.
 */
public class QuizRun {
    private final List<Layout> pages = new ArrayList<>();
    private final Integer[] misses;          // null = not played (or being replayed)
    private int index;

    public QuizRun(Quiz quiz) {
        for (Layout page : quiz.getPages()) {
            if (!page.getChips().isEmpty()) {
                pages.add(page);
            }
        }
        misses = new Integer[pages.size()];
    }

    public boolean isPlayable() {
        return !pages.isEmpty();
    }

    public List<Layout> getPages() {
        return Collections.unmodifiableList(pages);
    }

    public Layout current() {
        return pages.get(index);
    }

    /** Zero-based index of the current page. */
    public int getCurrentIndex() {
        return index;
    }

    /** The current page's number, counting from 1. */
    public int getPageNumber() {
        return index + 1;
    }

    public int getPageCount() {
        return pages.size();
    }

    /** Goes to any page. Its earlier result, if any, is cleared because it is played again. */
    public void jumpTo(int pageIndex) {
        if (pageIndex < 0 || pageIndex >= pages.size()) {
            throw new IllegalArgumentException("No page " + pageIndex);
        }
        index = pageIndex;
        misses[index] = null;
    }

    /** Stores the misses of the current page, when it is complete. */
    public void recordFinished(PlaySession session) {
        misses[index] = session.getMisses();
    }

    public boolean hasNext() {
        return index + 1 < pages.size();
    }

    /** Moves to the next page. The current page must be finished first. */
    public void advance() {
        if (!hasNext() || misses[index] == null) {
            throw new IllegalStateException("There is no next page to move to yet");
        }
        index++;
        misses[index] = null;
    }

    public String getPageName(int pageIndex) {
        return pages.get(pageIndex).getName();
    }

    public boolean isPlayed(int pageIndex) {
        return misses[pageIndex] != null;
    }

    /** Misses on a played page. Check {@link #isPlayed(int)} first. */
    public int getPageMisses(int pageIndex) {
        if (misses[pageIndex] == null) {
            throw new IllegalStateException("Page " + pageIndex + " was not played");
        }
        return misses[pageIndex];
    }

    public int getTotalMisses() {
        int total = 0;
        for (Integer m : misses) {
            total += m == null ? 0 : m;
        }
        return total;
    }
}