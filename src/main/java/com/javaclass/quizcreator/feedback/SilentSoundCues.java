package com.javaclass.quizcreator.feedback;

/** Makes no sound. Useful for tests and machines without audio. */
public class SilentSoundCues implements SoundCues {

    @Override
    public void success() {
    }

    @Override
    public void tryAgain() {
    }

    @Override
    public void complete() {
    }
}
