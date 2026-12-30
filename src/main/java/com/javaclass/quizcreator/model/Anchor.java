package com.javaclass.quizcreator.model;

import java.util.Objects;

/** The spot where exactly one chip belongs. A chip's center lands on its anchor. */
public class Anchor extends BoardElement {
    private final String chipId;
    private Integer order;

    /**
     * @param order the step number, or null if the anchor can be filled at any time
     */
    public Anchor(String id, String chipId, double x, double y, Integer order) {
        super(id, x, y);
        this.chipId = Objects.requireNonNull(chipId, "chipId");
        this.order = order;
    }

    public String getChipId() {
        return chipId;
    }

    /** The step number, or null when the anchor can be filled at any time. */
    public Integer getOrder() {
        return order;
    }

    public void setOrder(Integer order) {
        this.order = order;
    }
}
