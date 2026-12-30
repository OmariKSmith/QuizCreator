package com.javaclass.quizcreator.model;

import java.util.Objects;

/**
 * Something the admin places on the work area. Positions are measured from the
 * work area's top-left corner, so they stay valid when the component area grows.
 */
public abstract class BoardElement {
    private final String id;
    private double x;
    private double y;

    protected BoardElement(String id, double x, double y) {
        this.id = Objects.requireNonNull(id, "id");
        this.x = x;
        this.y = y;
    }

    public String getId() {
        return id;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public void moveTo(double x, double y) {
        this.x = x;
        this.y = y;
    }
}
