package com.javaclass.quizcreator;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import com.javaclass.quizcreator.dial.DialArt;
import javafx.geometry.VPos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.Text;

/**
 * Draws a {@link VolumeRotaryDial}. The dial picture is the knob itself: it is cut to the
 * round knob (no white around it) and turned so its impression points at the current
 * position. Snap points are drawn around it as short lines or as small images.
 * "0" sits at 8 o'clock and the top value (10) at 4 o'clock.
 *
 * <p>Turn it by dragging, with the mouse wheel, or with the arrow keys.
 */
public class VolumeDialView extends Pane {

    public enum TickStyle { LINE, IMAGE }

    private static final String DEFAULT_IMAGE = "volume-dial.png";
    private static final Color TICK_IDLE = Color.web("#8a94a6");
    private static final Color TICK_ACTIVE = Color.web("#1f5fbf");

    private final VolumeRotaryDial dial;
    private final DialArt art;
    private final ImageView knob = new ImageView();
    private final List<Node> ticks = new ArrayList<>();
    private final Tooltip tooltip = new Tooltip();

    private double diameter = 32;
    private int lineLength = 4;
    private TickStyle tickStyle = TickStyle.LINE;
    private Image tickImage;
    private double centerX;
    private double centerY;

    /** A 0-10 dial that controls 0-100 percent, using the bundled dial picture. */
    public VolumeDialView() {
        this(new VolumeRotaryDial(RotaryDial.range(0, 10), 0, 100, loadDefaultImage()));
    }

    public VolumeDialView(VolumeRotaryDial dial) {
        this.dial = dial;
        this.art = DialArt.infer(dial.getImage());
        setCursor(Cursor.HAND);
        setFocusTraversable(true);
        Tooltip.install(this, tooltip);

        dial.addStepListener(index -> refresh());
        setOnMousePressed(e -> {
            requestFocus();
            turnTo(e, false);
        });
        setOnMouseDragged(e -> turnTo(e, true));
        setOnScroll(e -> {
            dial.setStepIndex(dial.getStepIndex() + (e.getDeltaY() > 0 ? 1 : -1));
            e.consume();
        });
        setOnKeyPressed(e -> {
            KeyCode key = e.getCode();
            if (key == KeyCode.UP || key == KeyCode.RIGHT) {
                dial.setStepIndex(dial.getStepIndex() + 1);
            } else if (key == KeyCode.DOWN || key == KeyCode.LEFT) {
                dial.setStepIndex(dial.getStepIndex() - 1);
            } else if (key == KeyCode.HOME) {
                dial.setStepIndex(0);
            } else if (key == KeyCode.END) {
                dial.setStepIndex(dial.getStepCount() - 1);
            } else {
                return;
            }
            e.consume();
        });
        rebuild();
    }

    private static Image loadDefaultImage() {
        InputStream in = VolumeDialView.class.getResourceAsStream(DEFAULT_IMAGE);
        if (in == null) {
            throw new IllegalStateException(DEFAULT_IMAGE + " is missing from the dial package");
        }
        return new Image(in);
    }

    public VolumeRotaryDial getDial() {
        return dial;
    }

    // ----- look -----

    /** The knob's width and height in pixels. */
    public void setDiameter(double diameter) {
        this.diameter = Math.max(16, diameter);
        rebuild();
    }

    /** How long each snap-point line is, in pixels (also the height of a tick image). */
    public void setLineLength(int lineLength) {
        this.lineLength = Math.max(1, lineLength);
        rebuild();
    }

    /** LINE (the default) or IMAGE. IMAGE needs {@link #setTickImage(Image)}, otherwise lines are used. */
    public void setTickStyle(TickStyle tickStyle) {
        this.tickStyle = tickStyle;
        rebuild();
    }

    public void setTickImage(Image tickImage) {
        this.tickImage = tickImage;
        rebuild();
    }

    private void rebuild() {
        getChildren().clear();
        ticks.clear();

        double gap = Math.max(3, diameter * 0.1);
        double inner = diameter / 2 + gap;
        double outer = inner + lineLength;
        double fontSize = Math.max(9, diameter * 0.3);
        double labelRadius = outer + fontSize * 0.6 + 2;

        Text low = label(String.valueOf(dial.getStepValue(0)), fontSize);
        Text high = label(String.valueOf(dial.getStepValue(dial.getStepCount() - 1)), fontSize);
        double textHalfWidth = Math.max(width(low), width(high)) / 2;
        double sin = Math.sin(Math.toRadians(RotaryDial.END_ANGLE));
        double cos = Math.cos(Math.toRadians(RotaryDial.END_ANGLE));

        double halfWidth = Math.max(outer, labelRadius * sin + textHalfWidth) + 1;
        centerX = halfWidth;
        centerY = outer + 1;
        double bottom = Math.max(-cos * outer, -cos * labelRadius + fontSize / 2);
        double height = centerY + bottom + 1;
        setMinSize(2 * halfWidth, height);
        setPrefSize(2 * halfWidth, height);
        setMaxSize(2 * halfWidth, height);

        for (int i = 0; i < dial.getStepCount(); i++) {
            Node tick = tick(dial.angleOf(i), inner, outer);
            ticks.add(tick);
            getChildren().add(tick);
        }

        place(low, RotaryDial.START_ANGLE, labelRadius);     // "0" at 8 o'clock
        place(high, RotaryDial.END_ANGLE, labelRadius);      // "10" at 4 o'clock
        getChildren().addAll(low, high);

        knob.setImage(dial.getImage());
        knob.setViewport(art.knobViewport());      // only the knob, not the white around it
        knob.setFitWidth(diameter);
        knob.setFitHeight(diameter);
        knob.setSmooth(true);
        knob.setClip(new Circle(diameter / 2, diameter / 2, diameter / 2));
        knob.relocate(centerX - diameter / 2, centerY - diameter / 2);
        getChildren().add(knob);
        refresh();
    }

    private Node tick(double angle, double inner, double outer) {
        double dx = Math.sin(Math.toRadians(angle));
        double dy = -Math.cos(Math.toRadians(angle));
        if (tickStyle == TickStyle.IMAGE && tickImage != null) {
            ImageView view = new ImageView(tickImage);
            view.setPreserveRatio(true);
            view.setFitHeight(lineLength);
            double middle = (inner + outer) / 2;
            view.setRotate(angle);
            view.relocate(centerX + dx * middle - view.getLayoutBounds().getWidth() / 2,
                    centerY + dy * middle - view.getLayoutBounds().getHeight() / 2);
            return view;
        }
        Line line = new Line(centerX + dx * inner, centerY + dy * inner,
                centerX + dx * outer, centerY + dy * outer);
        line.setStrokeLineCap(StrokeLineCap.ROUND);
        return line;
    }

    private static Text label(String text, double size) {
        Text label = new Text(text);
        label.setFont(Font.font(size));
        label.setFill(Color.web("#444444"));
        label.setTextOrigin(VPos.CENTER);
        label.setMouseTransparent(true);
        return label;
    }

    private static double width(Text text) {
        return text.getLayoutBounds().getWidth();
    }

    private void place(Text label, double angle, double radius) {
        label.setX(centerX + Math.sin(Math.toRadians(angle)) * radius - width(label) / 2);
        label.setY(centerY - Math.cos(Math.toRadians(angle)) * radius);
    }

    /** Turns the knob to the current position and marks its snap point. */
    private void refresh() {
        // Aim the impression at the position: rotate by the difference between the two angles.
        knob.setRotate(dial.angleOf(dial.getStepIndex()) - art.getImpressionAngle());
        for (int i = 0; i < ticks.size(); i++) {
            boolean current = i == dial.getStepIndex();
            Node tick = ticks.get(i);
            if (tick instanceof Line line) {
                line.setStroke(current ? TICK_ACTIVE : TICK_IDLE);
                line.setStrokeWidth(current ? 2.2 : 1.3);
            } else {
                tick.setOpacity(current ? 1 : 0.45);
            }
        }
        tooltip.setText("Volume: " + dial.getVolume() + "%");
    }

    // ----- turning -----

    /**
     * Snaps the dial to the position nearest the mouse. While dragging, a jump across the
     * gap at the bottom is ignored: the dial has stops and cannot go all the way round.
     */
    private void turnTo(MouseEvent e, boolean dragging) {
        double dx = e.getX() - centerX;
        double dy = e.getY() - centerY;
        if (Math.hypot(dx, dy) < 3) {
            return;
        }
        int target = dial.indexForAngle(Math.toDegrees(Math.atan2(dx, -dy)));
        if (dragging && Math.abs(target - dial.getStepIndex()) > dial.getStepCount() / 2) {
            return;
        }
        dial.setStepIndex(target);
    }
}