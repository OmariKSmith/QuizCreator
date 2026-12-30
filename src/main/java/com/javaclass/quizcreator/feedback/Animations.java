package com.javaclass.quizcreator.feedback;

import java.util.Random;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

/** Reusable visual effects. Each method returns an animation for the caller to play. */
public final class Animations {

    private static final Color[] SPARK_COLORS = {
        Color.GOLD, Color.ORANGERED, Color.MEDIUMSEAGREEN, Color.DODGERBLUE, Color.MEDIUMORCHID
    };

    private Animations() {
    }

    /** Slides a node to a new layout position. */
    public static Timeline glide(Node node, double x, double y) {
        return new Timeline(new KeyFrame(Duration.millis(240),
                new KeyValue(node.layoutXProperty(), x, Interpolator.EASE_BOTH),
                new KeyValue(node.layoutYProperty(), y, Interpolator.EASE_BOTH)));
    }

    /** Wiggles a node left and right, ending exactly where it started. */
    public static Timeline shake(Node node) {
        double[] offsets = {-10, 10, -8, 8, -4, 0};
        Timeline shake = new Timeline();
        for (int i = 0; i < offsets.length; i++) {
            shake.getKeyFrames().add(new KeyFrame(Duration.millis(50 * (i + 1)),
                    new KeyValue(node.translateXProperty(), offsets[i])));
        }
        return shake;
    }

    /** A quick grow-and-shrink. */
    public static ScaleTransition pop(Node node) {
        ScaleTransition pop = new ScaleTransition(Duration.millis(160), node);
        pop.setToX(1.15);
        pop.setToY(1.15);
        pop.setAutoReverse(true);
        pop.setCycleCount(2);
        return pop;
    }

    /** Fades a node in and out until stopped. */
    public static FadeTransition blink(Node node) {
        FadeTransition blink = new FadeTransition(Duration.millis(450), node);
        blink.setFromValue(1.0);
        blink.setToValue(0.15);
        blink.setAutoReverse(true);
        blink.setCycleCount(Animation.INDEFINITE);
        return blink;
    }

    /** A spray of colored dots that fade away. They remove themselves when done. */
    public static void burst(Group effects, double x, double y, int count, Random random) {
        for (int i = 0; i < count; i++) {
            Circle spark = new Circle(x, y, 3 + random.nextDouble() * 4,
                    SPARK_COLORS[random.nextInt(SPARK_COLORS.length)]);
            spark.setMouseTransparent(true);
            effects.getChildren().add(spark);

            double angle = random.nextDouble() * 2 * Math.PI;
            double distance = 50 + random.nextDouble() * (count * 2.5);
            Duration time = Duration.millis(600 + random.nextInt(600));
            TranslateTransition fly = new TranslateTransition(time, spark);
            fly.setByX(Math.cos(angle) * distance);
            fly.setByY(Math.sin(angle) * distance);
            FadeTransition fade = new FadeTransition(time, spark);
            fade.setToValue(0);
            ParallelTransition spray = new ParallelTransition(fly, fade);
            spray.setOnFinished(e -> effects.getChildren().remove(spark));
            spray.play();
        }
    }
}
