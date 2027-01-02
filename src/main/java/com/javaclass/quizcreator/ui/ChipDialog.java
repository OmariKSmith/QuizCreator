package com.javaclass.quizcreator.ui;

import com.javaclass.quizcreator.model.Caption;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;
import javafx.stage.Window;

/** Asks for a chip's text and its optional hint. */
public class ChipDialog extends Dialog<ButtonType> {
    private final TextField textField = new TextField();
    private final TextField hintField = new TextField();
    private final ColorPicker colorPicker = new ColorPicker();
    private final CheckBox boldBox = new CheckBox("Bold");

    public ChipDialog(Window owner, String title, String text, String hint) {
        initOwner(owner);
        setTitle(title);
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        textField.setText(text);
        textField.setPrefColumnCount(26);
        hintField.setText(hint);
        hintField.setPrefColumnCount(26);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(14));
        grid.addRow(0, new Label("Chip text"), textField);
        grid.addRow(1, new Label("Hint (optional)"), hintField);
        getDialogPane().setContent(grid);

        getDialogPane().lookupButton(ButtonType.OK).disableProperty().bind(
                Bindings.createBooleanBinding(() -> textField.getText().isBlank(),
                        textField.textProperty()));
        Platform.runLater(textField::requestFocus);
    }

    public ChipDialog(Window owner, String title, String text, String hint, String color) {
        initOwner(owner);
        setTitle(title);
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        textField.setText(text);
        textField.setPrefColumnCount(26);
        hintField.setText(hint);
        hintField.setPrefColumnCount(26);
        colorPicker.setValue(Color.web(Caption.normalizeColor(color)));

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(14));
        grid.addRow(0, new Label("Chip text"), textField);
        grid.addRow(1, new Label("Hint (optional)"), hintField);
        grid.addRow(2,colorPicker);
        getDialogPane().setContent(grid);

        getDialogPane().lookupButton(ButtonType.OK).disableProperty().bind(
                Bindings.createBooleanBinding(() -> textField.getText().isBlank(),
                        textField.textProperty()));
        Platform.runLater(textField::requestFocus);
    }


    /** Shows the dialog and returns true if the admin pressed OK. */
    public boolean showAndConfirm() {
        return showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }
    public String color() {
        return ColorTools.toHex(colorPicker.getValue());
    }
    public String text() {
        return textField.getText().strip();
    }

    public String hint() {
        return hintField.getText().strip();
    }
}
