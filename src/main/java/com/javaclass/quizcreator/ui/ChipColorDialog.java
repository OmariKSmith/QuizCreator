package com.javaclass.quizcreator.ui;

import com.javaclass.quizcreator.model.ColorCode;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;
import javafx.stage.Window;

/** Asks for a chip's background color, or a return to the default gray. */
public class ChipColorDialog extends Dialog<ButtonType> {
    private static final Color DEFAULT_GRAY = Color.web("#E7E7E7");

    private final ColorPicker picker = new ColorPicker();
    private final CheckBox useDefault = new CheckBox("Use the default gray");

    /** @param current the chip's color as #RRGGBB, or null for the default */
    public ChipColorDialog(Window owner, String current) {
        initOwner(owner);
        setTitle("Chip color");
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        boolean isDefault = !ColorCode.isValid(current);
        picker.setValue(isDefault ? DEFAULT_GRAY : Color.web(current));
        useDefault.setSelected(isDefault);
        picker.disableProperty().bind(useDefault.selectedProperty());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(14));
        grid.addRow(0, new Label("Background"), picker);
        grid.add(useDefault, 1, 1);
        getDialogPane().setContent(grid);
    }

    public boolean showAndConfirm() {
        return showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    /** The chosen color as #RRGGBB, or null for the default. */
    public String color() {
        return useDefault.isSelected() ? null : ColorTools.toHex(picker.getValue());
    }
}
