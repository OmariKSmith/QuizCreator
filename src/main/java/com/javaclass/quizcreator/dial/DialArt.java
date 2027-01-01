package com.javaclass.quizcreator.dial;

import java.util.ArrayDeque;
import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;

/**
 * What can be worked out from a dial picture: where the round knob is (so the white
 * square and shadow around it can be left out) and where its impression, the small mark
 * that points at a position, sits.
 *
 * <p>The knob is found by filling outwards from the middle over pixels that are about as
 * bright as the face. Whatever lies inside the knob but did not fill is the impression.
 */
public class DialArt {
    /** How far, in brightness levels (0-255), a pixel may differ from the face and still count as face. */
    private static final double FACE_TOLERANCE = 6;
    /** The impression is looked for within this fraction of the radius, away from the rim. */
    private static final double IMPRESSION_ZONE = 0.85;

    private final double centerX;
    private final double centerY;
    private final double radius;
    private final double impressionAngle;

    private DialArt(double centerX, double centerY, double radius, double impressionAngle) {
        this.centerX = centerX;
        this.centerY = centerY;
        this.radius = radius;
        this.impressionAngle = impressionAngle;
    }

    public static DialArt infer(Image image) {
        int w = (int) image.getWidth();
        int h = (int) image.getHeight();
        PixelReader pixels = image.getPixelReader();
        double[] brightness = new double[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = pixels.getArgb(x, y);
                brightness[y * w + x] = 0.299 * ((argb >> 16) & 0xFF)
                        + 0.587 * ((argb >> 8) & 0xFF)
                        + 0.114 * (argb & 0xFF);
            }
        }

        // Fill outwards from the middle over everything that looks like the face.
        int middle = (h / 2) * w + w / 2;
        double face = brightness[middle];
        boolean[] knob = new boolean[w * h];
        ArrayDeque<Integer> todo = new ArrayDeque<>();
        knob[middle] = true;
        todo.add(middle);
        int[][] neighbors = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!todo.isEmpty()) {
            int at = todo.poll();
            for (int[] step : neighbors) {
                int nx = at % w + step[0];
                int ny = at / w + step[1];
                if (nx < 0 || ny < 0 || nx >= w || ny >= h) {
                    continue;
                }
                int next = ny * w + nx;
                if (!knob[next] && Math.abs(brightness[next] - face) <= FACE_TOLERANCE) {
                    knob[next] = true;
                    todo.add(next);
                }
            }
        }

        // The knob is a disc: its center of mass is the center and its area gives the radius.
        double sumX = 0;
        double sumY = 0;
        int area = 0;
        for (int i = 0; i < knob.length; i++) {
            if (knob[i]) {
                sumX += i % w + 0.5;
                sumY += i / w + 0.5;
                area++;
            }
        }
        double cx = sumX / area;
        double cy = sumY / area;
        double r = Math.sqrt(area / Math.PI);

        // The impression: inside the knob, but not face-colored.
        double offsetX = 0;
        double offsetY = 0;
        int marks = 0;
        for (int i = 0; i < knob.length; i++) {
            double dx = i % w + 0.5 - cx;
            double dy = i / w + 0.5 - cy;
            if (!knob[i] && Math.hypot(dx, dy) <= r * IMPRESSION_ZONE) {
                offsetX += dx;
                offsetY += dy;
                marks++;
            }
        }
        double angle = marks < 3 ? 0 : Math.toDegrees(Math.atan2(offsetX, -offsetY));
        return new DialArt(cx, cy, r, angle);
    }

    /** The square around the knob, in image pixels. Showing only this leaves out the white around it. */
    public Rectangle2D knobViewport() {
        return new Rectangle2D(centerX - radius, centerY - radius, 2 * radius, 2 * radius);
    }

    public double getCenterX() {
        return centerX;
    }

    public double getCenterY() {
        return centerY;
    }

    public double getRadius() {
        return radius;
    }

    /** Where the impression points on the unrotated picture, in degrees clockwise from 12 o'clock. */
    public double getImpressionAngle() {
        return impressionAngle;
    }
}