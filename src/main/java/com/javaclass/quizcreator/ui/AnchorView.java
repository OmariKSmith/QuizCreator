package com.javaclass.quizcreator.ui;

import com.javaclass.quizcreator.model.Anchor;
import com.javaclass.quizcreator.model.Chip;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.shape.Circle;

/**
 * How an {@link Anchor} looks. The group's layout position is the anchor's center,
 * which is also where a chip's center lands.
 */
public class AnchorView extends Group {
    public static final double RADIUS = 9;
    private static final int LABEL_LIMIT = 28;

    /** What the anchor looks like right now. */
    public enum State {
        /** Admin mode: movable, labeled with its chip. */
        ADMIN("admin"),
        /** Play mode: a chip may be dropped here now. */
        OPEN("open"),
        /** Play mode: waiting for earlier numbered steps. */
        WAITING("waiting"),
        /** Play mode: already filled, so hidden. */
        FILLED("filled");

        private final String styleClass;

        State(String styleClass) {
            this.styleClass = styleClass;
        }
    }

    private final Anchor anchor;
    private final Chip chip;
    private final Circle dot = new Circle(RADIUS);
    private final Label label = new Label();

    public AnchorView(Anchor anchor, Chip chip, double workTop) {
        this.anchor = anchor;
        this.chip = chip;
        dot.getStyleClass().add("anchor-dot");
        label.getStyleClass().add("anchor-label");
        label.relocate(RADIUS + 6, -10);
        label.setMouseTransparent(true);
        getChildren().addAll(dot, label);
        setLayoutX(anchor.getX());
        setLayoutY(workTop + anchor.getY());
        refreshLabel();
    }

    public Anchor getAnchor() {
        return anchor;
    }

    public Circle getDot() {
        return dot;
    }

    /** Rebuilds the admin label after the chip text or order number changed. */
    public void refreshLabel() {
        String text = chip.getText().replace('\n', ' ');
        if (text.length() > LABEL_LIMIT) {
            text = text.substring(0, LABEL_LIMIT - 1) + "…";
        }
        if (anchor.getOrder() != null) {
            text += "   #" + anchor.getOrder();
        }
        label.setText(text);
    }

    public void setLabelVisible(boolean visible) {
        label.setVisible(visible);
    }

    public void setState(State state) {
        for (State s : State.values()) {
            dot.getStyleClass().remove(s.styleClass);
        }
        dot.getStyleClass().add(state.styleClass);
        setVisible(state != State.FILLED);
    }
}
