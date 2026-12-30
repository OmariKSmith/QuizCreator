package com.javaclass.quizcreator.model;

/**
 * Order set by the admin with optional step numbers.
 * <ul>
 *   <li>No number: the anchor can be filled at any time.</li>
 *   <li>A number: every anchor with a lower number must be filled first.</li>
 *   <li>The same number: those anchors can be filled in any order among themselves.</li>
 * </ul>
 * A layout with no numbers at all is therefore completely free.
 */
public class NumberedOrder implements PlayOrder {

    @Override
    public boolean isAllowed(Anchor anchor, PlaySession session) {
        Integer step = anchor.getOrder();
        if (step == null) {
            return true;
        }
        for (Anchor other : session.getLayout().getAnchors()) {
            Integer otherStep = other.getOrder();
            if (otherStep != null && otherStep < step && !session.isFilled(other)) {
                return false;
            }
        }
        return true;
    }
}
