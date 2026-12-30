package com.javaclass.quizcreator.ui;

import com.javaclass.quizcreator.model.Caption;
import javafx.scene.control.Label;

/** How a {@link Caption} looks. The layout position is the text's top-left corner. */
public class CaptionView extends Label {
    private final Caption caption;

    public CaptionView(Caption caption, double workTop) {
        this.caption = caption;
        getStyleClass().add("caption");
        setLayoutX(caption.getX());
        setLayoutY(workTop + caption.getY());
        refresh();
    }

    public Caption getCaption() {
        return caption;
    }

    /** Applies the caption's current text, color, size and weight. */
    public final void refresh() {
        setText(caption.getText());
        // The color is validated by Caption, so it is safe to place in a style string.
        setStyle("-fx-text-fill: " + caption.getColor()
                + "; -fx-font-size: " + caption.getFontSize() + "px"
                + "; -fx-font-weight: " + (caption.isBold() ? "bold" : "normal") + ";");
    }
}
