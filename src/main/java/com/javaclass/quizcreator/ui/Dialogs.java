package com.javaclass.quizcreator.ui;

import java.util.Optional;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;

/** Small standard dialogs shared by the program. */
public final class Dialogs {

    /** What the admin chose when asked about unsaved changes. */
    public enum UnsavedChoice { SAVE, DISCARD, CANCEL }

    private Dialogs() {
    }

    public static boolean confirm(Window owner, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL);
        alert.initOwner(owner);
        alert.setHeaderText(null);
        return alert.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    public static void error(Window owner, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.initOwner(owner);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    public static UnsavedChoice askUnsaved(Window owner, String message) {
        ButtonType save = new ButtonType("Save", ButtonBar.ButtonData.YES);
        ButtonType discard = new ButtonType("Don't Save", ButtonBar.ButtonData.NO);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, save, discard,
                ButtonType.CANCEL);
        alert.initOwner(owner);
        alert.setHeaderText(null);
        ButtonType choice = alert.showAndWait().orElse(ButtonType.CANCEL);
        if (choice == save) {
            return UnsavedChoice.SAVE;
        }
        return choice == discard ? UnsavedChoice.DISCARD : UnsavedChoice.CANCEL;
    }

    /** Asks for the existing admin password. Empty if the admin cancels. */
    public static Optional<char[]> askPassword(Window owner, String prompt) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle("Admin password");
        dialog.setHeaderText(prompt);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        PasswordField field = new PasswordField();
        field.setPrefColumnCount(20);
        GridPane grid = new GridPane();
        grid.setPadding(new Insets(14));
        grid.add(field, 0, 0);
        dialog.getDialogPane().setContent(grid);
        Platform.runLater(field::requestFocus);
        return dialog.showAndWait()
                .filter(b -> b == ButtonType.OK)
                .map(b -> field.getText().toCharArray());
    }

    /**
     * Asks for a new admin password, typed twice. Returns an empty array to
     * remove the password, or an empty Optional if the admin cancels.
     */
    public static Optional<char[]> askNewPassword(Window owner) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle("Set admin password");
        dialog.setHeaderText("Leave both boxes empty to remove the password.");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        PasswordField first = new PasswordField();
        PasswordField second = new PasswordField();
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(14));
        grid.addRow(0, new Label("New password"), first);
        grid.addRow(1, new Label("Repeat"), second);
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().lookupButton(ButtonType.OK).disableProperty().bind(
                Bindings.createBooleanBinding(
                        () -> !first.getText().equals(second.getText()),
                        first.textProperty(), second.textProperty()));
        Platform.runLater(first::requestFocus);
        return dialog.showAndWait()
                .filter(b -> b == ButtonType.OK)
                .map(b -> first.getText().toCharArray());
    }
}
