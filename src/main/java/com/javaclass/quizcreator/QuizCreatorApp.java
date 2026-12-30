package com.javaclass.quizcreator;

import com.javaclass.quizcreator.app.MainWindow;
import com.javaclass.quizcreator.feedback.SoundEffects;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class QuizCreatorApp extends Application {

    @Override
    public void start(Stage stage) {
        MainWindow window = new MainWindow(stage, new SoundEffects());
        Scene scene = new Scene(window, 1240, 880);
        scene.getStylesheets().add(
                QuizCreatorApp.class.getResource("style.css").toExternalForm());
        stage.setScene(scene);
        stage.setMinWidth(800);
        stage.setMinHeight(560);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
