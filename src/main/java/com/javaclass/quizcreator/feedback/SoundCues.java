package com.javaclass.quizcreator.feedback;

/** The sounds play mode asks for. Real audio is one implementation; silence is another. */
public interface SoundCues {

    void success();

    void tryAgain();

    void complete();
}
