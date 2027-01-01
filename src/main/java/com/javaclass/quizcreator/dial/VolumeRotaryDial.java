package com.javaclass.quizcreator.dial;

import com.javaclass.quizcreator.feedback.VolumeControl;
import javafx.scene.image.Image;

/** A dial that sets the loudness of the app's sound effects, from minVolume to maxVolume (percent). */
public class VolumeRotaryDial extends RotaryDial {
    private final int minVolume;
    private final int maxVolume;
    private VolumeControl masterGain;
    private int volume;

    public VolumeRotaryDial(int[] stepRange, int minVolume, int maxVolume, Image image) {
        super(stepRange, image);
        if (minVolume < 0 || maxVolume > 100 || minVolume >= maxVolume) {
            throw new IllegalArgumentException("Volumes must satisfy 0 <= min < max <= 100");
        }
        this.minVolume = minVolume;
        this.maxVolume = maxVolume;
        this.volume = minVolume;         // the dial starts at its first position
    }

    /** Connects the dial to the sounds it controls, and applies the current setting at once. */
    public void setMasterGainControl(VolumeControl control) {
        this.masterGain = control;
        encode();
    }

    /** The current volume in percent. */
    public int getVolume() {
        return volume;
    }

    @Override
    protected void encode() {
        int first = getStepValue(0);
        int last = getStepValue(getStepCount() - 1);
        double fraction = (getStepValue() - first) / (double) (last - first);
        volume = minVolume + (int) Math.round(fraction * (maxVolume - minVolume));
        if (masterGain != null) {
            masterGain.setVolume(volume);
        }
    }
}