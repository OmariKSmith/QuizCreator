package com.javaclass.quizcreator.feedback;

import java.io.BufferedInputStream;
import java.util.ArrayList;
import java.util.List;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.Control;
import javax.sound.sampled.FloatControl;

/** Short sound cues. The program stays usable if the machine cannot play audio. */
public class SoundEffects implements SoundCues, VolumeControl {

    /** Every clip that loaded, so one volume setting reaches all of them. Declared first: load() fills it. */
    private final List<Clip> clips = new ArrayList<>();
    private int volume = 100;

    private final Clip success = load("success");
    private final Clip tryAgain = load("try-again");
    private final Clip complete = load("complete");

    @Override
    public void success() {
        play(success);
    }

    @Override
    public void tryAgain() {
        play(tryAgain);
    }

    @Override
    public void complete() {
        play(complete);
    }

    private  Clip load(String name) {
        try (var in = new BufferedInputStream(
                SoundEffects.class.getResourceAsStream("sounds/" + name + ".wav"));
             var audio = AudioSystem.getAudioInputStream(in)) {
            Clip clip = AudioSystem.getClip();
            clip.open(audio);
            clips.add(clip);
            applyVolume(clip);
            return clip;
        } catch (Exception e) {
            System.err.println("Sound unavailable: " + name + " (" + e + ")");
            return null;
        }
    }
    /**
     * Sets the master gain of every sound, 0 (silent) to 100 (full). The scale is logarithmic
     * because loudness is heard that way: 50 percent is about 6 dB quieter, not half as loud.
     */
    @Override
    public void setVolume(int percent) {
        volume = Math.clamp(percent, 0, 100);
        clips.forEach(this::applyVolume);
    }

    private void applyVolume(Clip clip) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float decibels = volume == 0
                ? gain.getMinimum()
                : (float) (20 * Math.log10(volume / 100.0));
        gain.setValue(Math.clamp(decibels, gain.getMinimum(), gain.getMaximum()));
    }


    private static void play(Clip clip) {
        if (clip != null) {
            clip.stop();
            clip.setFramePosition(0);   // rewind so it can play again
            clip.start();
            for (Control control : clip.getControls()) {
                System.out.println(control.toString());
            }
        }
    }
}
