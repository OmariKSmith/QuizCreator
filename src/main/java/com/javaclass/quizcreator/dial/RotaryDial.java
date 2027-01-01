package com.javaclass.quizcreator.dial;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import javafx.scene.image.Image;

/**
 * A dial with a fixed list of snap positions spread over an arc. The arc runs from
 * 8 o'clock clockwise through 12 to 4 o'clock (240 degrees), with the gap at the bottom.
 * Angles are measured in degrees clockwise from 12 o'clock.
 *
 * <p>Subclasses decide what a position means by implementing {@link #encode()}.
 */
public abstract class RotaryDial {
    /** 8 o'clock. */
    public static final double START_ANGLE = -120;
    /** 4 o'clock. */
    public static final double END_ANGLE = 120;

    private final int[] stepRange;
    private final Image image;
    private final List<IntConsumer> listeners = new ArrayList<>();
    private int stepIndex;

    /**
     * @param stepRange the value of each snap position, lowest first, at least two
     * @param image the picture used for the dial; may be null when there is no view
     */
    protected RotaryDial(int[] stepRange, Image image) {
        if (stepRange == null || stepRange.length < 2) {
            throw new IllegalArgumentException("A dial needs at least two positions");
        }
        this.stepRange = stepRange.clone();
        this.image = image;
    }

    /** The values first, first+1 ... last, for example range(0, 10) for a 0-10 dial. */
    public static int[] range(int first, int last) {
        if (last <= first) {
            throw new IllegalArgumentException("last must be greater than first");
        }
        int[] values = new int[last - first + 1];
        for (int i = 0; i < values.length; i++) {
            values[i] = first + i;
        }
        return values;
    }


    /** Turns the current position into whatever this dial controls. Called after every change. */
    protected abstract void encode();

    // ----- positions -----

    public int getStepCount() {
        return stepRange.length;
    }

    public int getStepIndex() {
        return stepIndex;
    }

    /** The value shown at the given position, for example 0 to 10. */
    public int getStepValue(int index) {
        return stepRange[index];
    }

    public int getStepValue() {
        return stepRange[stepIndex];
    }

    public Image getImage() {
        return image;
    }

    /** Moves to a position (kept within the dial's stops), then encodes and tells listeners. */
    public void setStepIndex(int index) {
        int clamped = Math.clamp(index, 0, stepRange.length - 1);
        if (clamped == stepIndex) {
            return;
        }
        stepIndex = clamped;
        encode();
        for (IntConsumer listener : List.copyOf(listeners)) {
            listener.accept(stepIndex);
        }
    }

    /** Called with the new position after the dial has moved. */
    public void addStepListener(IntConsumer listener) {
        listeners.add(listener);
    }

    // ----- geometry -----

    /** The angle of a snap position, clockwise from 12 o'clock. */
    public double angleOf(int index) {
        return START_ANGLE + index * (END_ANGLE - START_ANGLE) / (stepRange.length - 1);
    }

    /**
     * The snap position nearest to an angle. An angle in the gap at the bottom goes to
     * whichever end stop is closer.
     */
    public int indexForAngle(double angle) {
        double sweep = END_ANGLE - START_ANGLE;
        double fromStart = ((angle - START_ANGLE) % 360 + 360) % 360;
        double fraction;
        if (fromStart <= sweep) {
            fraction = fromStart / sweep;
        } else {
            fraction = fromStart < sweep + (360 - sweep) / 2 ? 1 : 0;
        }
        return (int) Math.round(fraction * (stepRange.length - 1));
    }
}