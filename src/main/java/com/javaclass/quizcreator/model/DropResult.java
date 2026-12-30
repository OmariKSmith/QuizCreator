package com.javaclass.quizcreator.model;

/** What happened when the player dropped a chip on an anchor. */
public enum DropResult {
    /** The chip belongs to that anchor. */
    CORRECT,
    /** The anchor is open but belongs to a different chip. Counts as a miss. */
    WRONG,
    /** The anchor is already filled, or an earlier step has to be finished first. No penalty. */
    NOT_AVAILABLE
}
