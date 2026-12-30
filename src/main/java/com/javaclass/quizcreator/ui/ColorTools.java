package com.javaclass.quizcreator.ui;

import javafx.scene.paint.Color;

/** Conversions between JavaFX colors and the #RRGGBB text stored in layouts. */
final class ColorTools {

    private ColorTools() {
    }

    static String toHex(Color color) {
        return String.format("#%02X%02X%02X",
                Math.round(color.getRed() * 255), Math.round(color.getGreen() * 255),
                Math.round(color.getBlue() * 255));
    }

    /** Dark text on a light background and white text on a dark one. */
    static String readableTextOn(String backgroundHex) {
        Color c = Color.web(backgroundHex);
        double brightness = 0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue();
        return brightness > 0.6 ? "#222222" : "#FFFFFF";
    }
}
