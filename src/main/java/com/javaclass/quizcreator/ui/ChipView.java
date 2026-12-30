package com.javaclass.quizcreator.ui;

import com.javaclass.quizcreator.model.Chip;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.scene.text.Text;

/** How a {@link Chip} looks on the board. */
public class ChipView extends StackPane {
    public static final double HEIGHT = 36;
    private static final Font FONT = Font.font("Monospaced", 16);
    private static final double PADDING = 14;

    private final Chip chip;
    private double homeX;
    private double homeY;
    private boolean placed;
    Label label;
    public ChipView(Chip chip) {
        this.chip = chip;
        getStyleClass().add("chip");
        label = new Label(chip.getText());

        label.setFont(FONT);
        label.getStyleClass().add("chip-text");
        getChildren().add(label);
        if (chip.getColor() != null) {
            // Inline style wins over the stylesheet, so state changes (placed, wrong)
            // are shown with a border instead of a new background.
            // todo check if color returns are valid
            //setStyle("-fx-background-color: " + chip.getColor() + ";");
            label.setStyle("-fx-text-fill: " + chip.getColor() + ";");

            System.out.println(label.getStyle());
        }



        double width = textWidth(chip.getText()) + 2 * PADDING;
        setMinSize(width, HEIGHT);
        setPrefSize(width, HEIGHT);
        setMaxSize(width, HEIGHT);
    }

    private static double textWidth(String text) {
        Text probe = new Text(text);
        probe.setFont(FONT);
        return Math.ceil(probe.getLayoutBounds().getWidth());
    }

    public Chip getChip() {
        return chip;
    }

    /** Remembers where this chip rests in the component area and moves it there. */
    public void setHome(double x, double y) {
        homeX = x;
        homeY = y;
        setLayoutX(x);
        setLayoutY(y);
    }

    public double getHomeX() {
        return homeX;
    }

    public double getHomeY() {
        return homeY;
    }

    public boolean isPlaced() {
        return placed;
    }

    public void setChipTextColor(String color){
        this.label.setStyle("-fx-text-fill: " + ColorTools.readableTextOn(color));
    }

    public void markPlaced() {
        placed = true;
        getStyleClass().add("placed");
    }
}
