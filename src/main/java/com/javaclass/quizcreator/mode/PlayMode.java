package com.javaclass.quizcreator.mode;

import com.javaclass.quizcreator.feedback.Animations;
import com.javaclass.quizcreator.feedback.SoundCues;
import com.javaclass.quizcreator.model.Anchor;
import com.javaclass.quizcreator.model.DropResult;
import com.javaclass.quizcreator.model.Layout;
import com.javaclass.quizcreator.model.NumberedOrder;
import com.javaclass.quizcreator.model.PlaySession;
import com.javaclass.quizcreator.ui.AnchorView;
import com.javaclass.quizcreator.ui.BoardMode;
import com.javaclass.quizcreator.ui.BoardView;
import com.javaclass.quizcreator.ui.CaptionView;
import com.javaclass.quizcreator.ui.ChipView;
import com.javaclass.quizcreator.ui.Draggable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javafx.animation.Animation;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.geometry.Point2D;
import javafx.scene.Cursor;
import javafx.util.Duration;

/**
 * The player's view: chips are draggable, anchors and captions are locked.
 * A chip dropped near an open anchor is checked by the {@link PlaySession}.
 */
public class PlayMode implements BoardMode {

    /** How play mode reports to the window around it. */
    public interface Listener {
        void status(String message);

        void hint(String hint);

        void finished(PlaySession session);
    }

    /** How close (in board pixels) a chip's center must be to an anchor to count as dropped on it. */
    private static final double SNAP_DISTANCE = 70;

    private final SoundCues sounds;
    private final Listener listener;
    private final Random random = new Random();
    private final List<Animation> running = new ArrayList<>();
    private final List<Animation> blinkers = new ArrayList<>();

    private BoardView board;
    private PlaySession session;
    private boolean busy;
    private boolean finished;

    public PlayMode(SoundCues sounds, Listener listener) {
        this.sounds = sounds;
        this.listener = listener;
    }

    @Override
    public boolean shufflesTray() {
        return true;
    }

    @Override
    public void install(BoardView board) {
        this.board = board;
        busy = false;
        finished = false;
        Layout layout = board.getLayout();
        listener.hint("");
        if (layout.getChips().isEmpty()) {
            session = null;
            listener.status("This layout has no chips yet. Choose Admin to add some, or open a file.");
            return;
        }

        session = new PlaySession(layout, new NumberedOrder());
        for (AnchorView view : board.anchorViews()) {
            view.setMouseTransparent(true);
            view.setLabelVisible(false);
        }
        for (CaptionView view : board.captionViews()) {
            view.setMouseTransparent(true);   // text never blocks a drop
        }
        for (ChipView view : board.chipViews()) {
            wire(view);
        }
        updateAnchors();
        listener.status("Drag each chip onto its anchor.");
    }

    @Override
    public void uninstall() {
        stopAll();
        session = null;
    }

    private void stopAll() {
        for (Animation animation : List.copyOf(running)) {
            animation.stop();
        }
        running.clear();
        stopBlinking();
    }

    // ----- dragging -----

    private void wire(ChipView view) {
        view.setCursor(Cursor.OPEN_HAND);
        view.setOnMouseEntered(e -> {
            if (!view.isPlaced() && !busy) {
                listener.hint(hintText(view));
            }
        });
        Draggable.install(view, new Draggable.Callbacks() {
            @Override
            public boolean canDrag() {
                return session != null && !busy && !finished && !view.isPlaced();
            }

            @Override
            public void started() {
                view.toFront();
                view.setCursor(Cursor.CLOSED_HAND);
                listener.hint(hintText(view));
            }

            @Override
            public Point2D constrain(Point2D p) {
                return new Point2D(
                        Math.clamp(p.getX(), 0, board.getPrefWidth() - view.getPrefWidth()),
                        Math.clamp(p.getY(), 0, board.getPrefHeight() - view.getPrefHeight()));
            }

            @Override
            public void released() {
                view.setCursor(Cursor.OPEN_HAND);
                drop(view);
            }
        });
    }

    private static String hintText(ChipView view) {
        String hint = view.getChip().getHint();
        return hint.isBlank() ? "" : "Hint: " + hint;
    }

    // ----- checking a drop -----

    private void drop(ChipView chip) {
        AnchorView target = nearestUnfilledAnchor(chip);
        if (target == null) {
            goHome(chip);   // dropped in empty space: not an answer, not a miss
            return;
        }
        DropResult result = session.submit(chip.getChip(), target.getAnchor());
        switch (result) {
            case CORRECT -> accept(chip, target);
            case WRONG -> reject(chip);
            case NOT_AVAILABLE -> {
                listener.status("That spot is not open yet. Finish the earlier numbered steps first.");
                goHome(chip);
            }
        }
    }

    /** The unfilled anchor closest to the chip's center, if one is within snapping distance. */
    private AnchorView nearestUnfilledAnchor(ChipView chip) {
        double cx = chip.getLayoutX();
        double cy = chip.getLayoutY()- chip.getPrefHeight() / 2;
        AnchorView best = null;
        double bestDistance = SNAP_DISTANCE;
        for (AnchorView view : board.anchorViews()) {
            if (session.isFilled(view.getAnchor())) {
                continue;
            }
            double distance = Math.hypot(view.getLayoutX() - cx, view.getLayoutY() - cy);
            if (distance <= bestDistance) {
                best = view;
                bestDistance = distance;
            }
        }
        return best;
    }

    private void accept(ChipView chip, AnchorView target) {
        busy = true;
        chip.markPlaced();
        chip.setCursor(Cursor.DEFAULT);
        listener.hint("");
        listener.status("Correct!");
        sounds.success();
        Animations.burst(board.effects(), target.getLayoutX(), target.getLayoutY(), 14, random);

        // The chip's center lands on the anchor.
        double x = target.getLayoutX();
        double y = target.getLayoutY()- chip.getPrefHeight() / 2;
        play(new SequentialTransition(Animations.glide(chip, x, y), Animations.pop(chip)), () -> {
            busy = false;
            updateAnchors();
            if (session.isComplete()) {
                finish();
            }
        });
        target.setState(AnchorView.State.FILLED);
    }

    private void reject(ChipView chip) {
        busy = true;
        listener.status("Not quite. That chip belongs somewhere else. Missed drops: "
                + session.getMisses());
        sounds.tryAgain();
        chip.getStyleClass().add("wrong");
        play(new SequentialTransition(Animations.shake(chip),
                Animations.glide(chip, chip.getHomeX(), chip.getHomeY())), () -> {
                    chip.getStyleClass().remove("wrong");
                    busy = false;
                });
    }

    private void goHome(ChipView chip) {
        busy = true;
        play(Animations.glide(chip, chip.getHomeX(), chip.getHomeY()), () -> busy = false);
    }

    private void finish() {
        finished = true;
        listener.status("Every chip is in place!");
        sounds.complete();
        Animations.burst(board.effects(), board.getPrefWidth() / 2, board.getPrefHeight() / 2,
                90, random);
        play(new PauseTransition(Duration.millis(1400)), () -> listener.finished(session));
    }

    // ----- anchors -----

    /** Shows which anchors are open, waiting or filled. Numbered open anchors blink. */
    private void updateAnchors() {
        stopBlinking();
        for (AnchorView view : board.anchorViews()) {
            Anchor anchor = view.getAnchor();
            if (session.isFilled(anchor)) {
                view.setState(AnchorView.State.FILLED);
            } else if (session.isOpen(anchor)) {
                view.setState(AnchorView.State.OPEN);
                if (anchor.getOrder() != null) {
                    Animation blink = Animations.blink(view.getDot());
                    blinkers.add(blink);
                    blink.play();
                }
            } else {
                view.setState(AnchorView.State.WAITING);
            }
        }
    }

    private void stopBlinking() {
        for (Animation blink : blinkers) {
            blink.stop();
        }
        blinkers.clear();
        if (board != null) {
            board.anchorViews().forEach(v -> v.getDot().setOpacity(1));
        }
    }

    private void play(Animation animation, Runnable whenDone) {
        running.add(animation);
        animation.setOnFinished(e -> {
            running.remove(animation);
            whenDone.run();
        });
        animation.play();
    }
}
