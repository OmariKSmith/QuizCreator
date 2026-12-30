package com.javaclass.quizcreator.persistence;

import com.javaclass.quizcreator.model.Quiz;
import java.io.IOException;
import java.nio.file.Path;

/** Saves and loads quizzes. Another file format means another implementation. */
public interface QuizStore {

    void save(Quiz quiz, Path file) throws IOException;

    /** @throws LayoutFormatException if the file is not a usable quiz */
    Quiz load(Path file) throws IOException;
}
