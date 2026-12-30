package com.javaclass.quizcreator.ui;

import com.javaclass.quizcreator.model.Caption;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;
import javafx.stage.Window;

/** Asks for a caption's text (several lines allowed), color, size and weight. */
public class CaptionDialog extends Dialog<ButtonType> {
    private final TextArea textArea = new TextArea();
    private final ColorPicker colorPicker = new ColorPicker();
    private final Spinner<Integer> sizeSpinner =
            new Spinner<>(Caption.MIN_SIZE, Caption.MAX_SIZE, Caption.DEFAULT_SIZE);
    private final CheckBox boldBox = new CheckBox("Bold");

    public CaptionDialog(Window owner, String title, String text, String color, int size,
                         boolean bold) {
        initOwner(owner);
        setTitle(title);
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        textArea.setText(text);
        textArea.setPrefRowCount(5);
        textArea.setPrefColumnCount(30);
        colorPicker.setValue(Color.web(Caption.normalizeColor(color)));
        sizeSpinner.getValueFactory().setValue(Math.clamp(size, Caption.MIN_SIZE, Caption.MAX_SIZE));
        sizeSpinner.setEditable(true);
        boldBox.setSelected(bold);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(14));
        grid.addRow(0, new Label("Text"), textArea);
        grid.addRow(1, new Label("Color"), colorPicker);
        grid.addRow(2, new Label("Size"), sizeSpinner);
        grid.addRow(3, new Label(""), boldBox);
        getDialogPane().setContent(grid);

        getDialogPane().lookupButton(ButtonType.OK).disableProperty().bind(
                Bindings.createBooleanBinding(() -> textArea.getText().isBlank(),
                        textArea.textProperty()));
        Platform.runLater(textArea::requestFocus);
    }

    public boolean showAndConfirm() {
        return showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    public String text() {
        return textArea.getText().stripTrailing();
    }

    /** The chosen color as #RRGGBB. */
    public String color() {
        return ColorTools.toHex(colorPicker.getValue());
    }

    public int fontSize() {
        // Commit text typed into the spinner's editor before reading it.
        sizeSpinner.increment(0);
        return sizeSpinner.getValue();
    }

    public boolean bold() {
        return boldBox.isSelected();
    }
}
