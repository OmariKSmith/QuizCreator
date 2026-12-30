package com.javaclass.quizcreator.model;

import java.util.Objects;

/**
 * Plain text placed on the board. It is not an answer: the player cannot move it.
 * The text may contain line breaks.
 */
public class Caption extends BoardElement {
    public static final String DEFAULT_COLOR = "#222222";
    public static final int DEFAULT_SIZE = 18;
    public static final int MIN_SIZE = 8;
    public static final int MAX_SIZE = 96;

    private String text;
    private String color;
    private int fontSize;
    private boolean bold;

    public Caption(String id, double x, double y, String text, String color, int fontSize,
                   boolean bold) {
        super(id, x, y);
        this.text = Objects.requireNonNull(text, "text");
        this.color = normalizeColor(color);
        this.fontSize = clampSize(fontSize);
        this.bold = bold;
    }

    /** Returns the color if it looks like #RRGGBB, otherwise the default color. */
    public static String normalizeColor(String color) {
        return ColorCode.normalize(color, DEFAULT_COLOR);
    }

    private static int clampSize(int size) {
        return Math.clamp(size, MIN_SIZE, MAX_SIZE);
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = Objects.requireNonNull(text, "text");
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = normalizeColor(color);
    }

    public int getFontSize() {
        return fontSize;
    }

    public void setFontSize(int fontSize) {
        this.fontSize = clampSize(fontSize);
    }

    public boolean isBold() {
        return bold;
    }

    public void setBold(boolean bold) {
        this.bold = bold;
    }
}
