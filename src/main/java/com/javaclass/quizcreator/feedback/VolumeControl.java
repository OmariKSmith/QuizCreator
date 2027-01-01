package com.javaclass.quizcreator.feedback;

/** Something whose loudness can be set, as a percentage from 0 (silent) to 100 (full). */
public interface VolumeControl {

    void setVolume(int percent);
}