package com.javaclass.quizcreator.ui;

/**
 * How the board behaves right now. The board builds its views and then hands them
 * to the current mode, which decides what can be dragged, clicked or edited.
 */
public interface BoardMode {

    /** Called after the board has built its views. Attach behavior to them here. */
    void install(BoardView board);

    /** Called before the board rebuilds or switches away. Stop animations here. */
    void uninstall();

    /** True if the component area should show its chips in random order. */
    default boolean shufflesTray() {
        return false;
    }
}
