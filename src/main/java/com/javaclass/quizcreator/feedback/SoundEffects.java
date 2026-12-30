package com.javaclass.quizcreator.feedback;

import java.io.BufferedInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

/** Short sound cues. The program stays usable if the machine cannot play audio. */
public class SoundEffects implements SoundCues {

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

    private static Clip load(String name) {
        try (var in = new BufferedInputStream(
                SoundEffects.class.getResourceAsStream("sounds/" + name + ".wav"));
             var audio = AudioSystem.getAudioInputStream(in)) {
            Clip clip = AudioSystem.getClip();
            clip.open(audio);
            return clip;
        } catch (Exception e) {
            System.err.println("Sound unavailable: " + name + " (" + e + ")");
            return null;
        }
    }

    private static void play(Clip clip) {
        if (clip != null) {
            clip.stop();
            clip.setFramePosition(0);   // rewind so it can play again
            clip.start();
        }
    }
}
