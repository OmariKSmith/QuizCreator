package com.javaclass.quizcreator.ui;

import javafx.geometry.Point2D;
import javafx.scene.Node;

/**
 * Makes a node draggable with the primary mouse button. Positions are the node's
 * layout position inside its parent, so dragging stays correct when the board is scaled.
 * Play mode uses it for chips and admin mode uses it for anchors and captions.
 */
public final class Draggable {

    /** Hooks the owner can use to control and react to a drag. All are optional. */
    public interface Callbacks {
        default boolean canDrag() {
            return true;
        }

        default void started() {
        }

        /** Adjusts the position the node is about to take, for example to keep it on the board. */
        default Point2D constrain(Point2D proposed) {
            return proposed;
        }

        /** Called once when the mouse button is released after a drag. */
        default void released() {
        }
    }

    private Draggable() {
    }

    public static void install(Node node, Callbacks callbacks) {
        double[] grab = new double[2];   // offset from the node's corner to the grab point
        boolean[] active = new boolean[1];

        node.setOnMousePressed(e -> {
            active[0] = e.isPrimaryButtonDown() && callbacks.canDrag();
            if (!active[0]) {
                return;
            }
            Point2D mouse = node.getParent().sceneToLocal(e.getSceneX(), e.getSceneY());
            grab[0] = mouse.getX() - node.getLayoutX();
            grab[1] = mouse.getY() - node.getLayoutY();
            callbacks.started();
            e.consume();
        });

        node.setOnMouseDragged(e -> {
            if (!active[0]) {
                return;
            }
            Point2D mouse = node.getParent().sceneToLocal(e.getSceneX(), e.getSceneY());
            Point2D position = callbacks.constrain(
                    new Point2D(mouse.getX() - grab[0], mouse.getY() - grab[1]));
            node.setLayoutX(position.getX());
            node.setLayoutY(position.getY());
            e.consume();
        });

        node.setOnMouseReleased(e -> {
            if (!active[0]) {
                return;
            }
            active[0] = false;
            callbacks.released();
            e.consume();
        });
    }
}
