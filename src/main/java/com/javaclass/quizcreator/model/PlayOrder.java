package com.javaclass.quizcreator.model;

/** The rule for when an anchor may be filled. */
public interface PlayOrder {

    /**
     * Whether the order rules allow this anchor to be filled right now.
     * Whether it is already filled is checked separately by the session.
     */
    boolean isAllowed(Anchor anchor, PlaySession session);
}
