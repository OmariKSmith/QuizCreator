package com.javaclass.quizcreator.ui;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;

/** The admin's snap-grid settings: on or off, and the spacing in board pixels. */
public class SnapGrid {
    public static final int MIN = 5;
    public static final int MAX = 200;
    public static final int DEFAULT = 20;

    private final BooleanProperty enabled = new SimpleBooleanProperty(false);
    private final IntegerProperty spacing = new SimpleIntegerProperty(DEFAULT);

    public BooleanProperty enabledProperty() {
        return enabled;
    }

    public IntegerProperty spacingProperty() {
        return spacing;
    }

    public boolean isEnabled() {
        return enabled.get();
    }

    public int getSpacing() {
        return spacing.get();
    }

    public void setSpacing(int value) {
        spacing.set(Math.clamp(value, MIN, MAX));
    }

    /** The nearest grid line to the value, or the value itself when snapping is off. */
    public double snap(double value) {
        if (!enabled.get()) {
            return value;
        }
        int step = spacing.get();
        return Math.round(value / step) * (double) step;
    }
}