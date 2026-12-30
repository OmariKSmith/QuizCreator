package com.javaclass.quizcreator.model;

import java.util.Objects;

/** An answer piece the player drags. Every chip is independent, even if two share the same text. */
public class Chip {
    private final String id;
    private String text;
    private String hint;
    private String color;

    public Chip(String id, String text, String hint) {
        this(id, text, hint, null);
    }

    /** @param color the chip's background as #RRGGBB, or null for the default gray */
    public Chip(String id, String text, String hint, String color) {
        this.id = Objects.requireNonNull(id, "id");
        this.text = Objects.requireNonNull(text, "text");
        this.hint = hint == null ? "" : hint;
        this.color = ColorCode.normalize(color, null);
    }

    public String getId() {
        return id;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = Objects.requireNonNull(text, "text");
    }

    public String getHint() {
        return hint;
    }

    public void setHint(String hint) {
        this.hint = hint == null ? "" : hint;
    }

    /** The chip's background color as #RRGGBB, or null for the default gray. */
    public String getColor() {
        return color;
    }

    /** Sets the background color. Null, or anything that is not #RRGGBB, means the default. */
    public void setColor(String color) {
        this.color = ColorCode.normalize(color, null);
    }
}
