package com.javaclass.quizcreator.mode;

import com.javaclass.quizcreator.feedback.Animations;
import com.javaclass.quizcreator.model.Anchor;
import com.javaclass.quizcreator.model.Caption;
import com.javaclass.quizcreator.model.Chip;
import com.javaclass.quizcreator.model.Layout;
import com.javaclass.quizcreator.ui.*;

import java.util.function.Consumer;
import javafx.geometry.Point2D;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Window;

/**
 * The admin's view: anchors and captions can be dragged into place, and right-clicking
 * anything opens its edit menu. Chips stay in the component area.
 */
public class AdminMode implements BoardMode {

    private final Consumer<String> status;
    private BoardView board;
    private Layout layout;
    private final SnapGrid grid;
    private boolean active;


    public AdminMode(Consumer<String> status, SnapGrid grid) {
        this.status = status;
        this.grid = grid;
        grid.enabledProperty().addListener((o, was, is) -> applyGrid());
        grid.spacingProperty().addListener((o, was, is) -> applyGrid());
    }

    private void applyGrid() {
        if (active && board != null) {
            board.showGrid(grid.isEnabled() ? grid.getSpacing() : 0);
        }
    }

    @Override
    public void install(BoardView board) {
        this.board = board;
        this.layout = board.getLayout();
        active = true;
        applyGrid();

        for (AnchorView view : board.anchorViews()) {
            view.setState(AnchorView.State.ADMIN);
            view.setLabelVisible(true);
            makeMovable(view, () -> {
                Anchor anchor = view.getAnchor();
                anchor.moveTo(view.getLayoutX(), view.getLayoutY() - board.workTop());
            }, 0, 0);
            Chip chip = layout.chipFor(view.getAnchor());
            attachMenu(view, () -> chipMenu(chip));
        }
        for (ChipView view : board.chipViews()) {
            view.setCursor(Cursor.HAND);
            Chip chip = view.getChip();
            attachMenu(view, () -> chipMenu(chip));
        }
        for (CaptionView view : board.captionViews()) {
            makeMovable(view, () -> {
                Caption caption = view.getCaption();
                caption.moveTo(view.getLayoutX(), view.getLayoutY() - board.workTop());
            }, 40, 20);
            attachMenu(view, () -> captionMenu(view.getCaption()));
        }
    }

    @Override
    public void uninstall() {
        active = false;
        if (board != null) {
            board.showGrid(0);       // the grid is an admin tool, so players never see it
        }
    }

    // ----- adding -----

    /** Creates a chip and puts its anchor in the next free spot of the work area. */
    public void addChip(String text, String hint) {
        int count = layout.getChips().size();
        double x = Math.min(80 + (count % 8) * 140, layout.getWorkWidth() - 40);
        double y = Math.min(60 + (count / 8) * 70, layout.getWorkHeight() - 40);
        Anchor anchor = layout.addChip(text, hint, x, y);
        board.refresh();
        board.anchorViews().stream()
                .filter(v -> v.getAnchor() == anchor)
                .findFirst()
                .ifPresent(v -> Animations.pop(v).play());   // draw the eye to the new anchor
        status.accept("Added \"" + text + "\". Drag its orange anchor to where the chip belongs.");
    }

    public void addChip(String text, String hint,String color) {
        int count = layout.getChips().size();
        double x = Math.min(80 + (count % 8) * 140, layout.getWorkWidth() - 40);
        double y = Math.min(60 + (count / 8) * 70, layout.getWorkHeight() - 40);
        Anchor anchor = layout.addChip(text, hint,color, x, y);
        board.refresh();
        board.anchorViews().stream()
                .filter(v -> v.getAnchor() == anchor)
                .findFirst()
                .ifPresent(v -> Animations.pop(v).play());   // draw the eye to the new anchor
        status.accept("Added \"" + text + "\". Drag its orange anchor to where the chip belongs.");
    }
    private void editChip(Chip chip) {
        ChipDialog dialog = new ChipDialog(owner(), "Edit chip", chip.getText(), chip.getHint(),chip.getColor());
        if (dialog.showAndConfirm()) {
            chip.setText(dialog.text());
            chip.setHint(dialog.hint());
            chip.setColor(dialog.color());
            layout.markChanged();
            board.refresh();
            status.accept("Updated the chip.");
        }
    }
    /** Asks for caption details and adds the caption near the top of the work area. */
    public void addCaption() {
        CaptionDialog dialog = new CaptionDialog(owner(), "Add text", "", Caption.DEFAULT_COLOR,
                Caption.DEFAULT_SIZE, false);
        if (!dialog.showAndConfirm()) {
            return;
        }
        int count = layout.getCaptions().size();
        layout.addCaption(dialog.text(), dialog.color(), dialog.fontSize(), dialog.bold(),
                40 + (count % 5) * 30, 20 + (count % 5) * 30);
        board.refresh();
        status.accept("Added text. Drag it into place.");
    }

    // ----- dragging -----

    /**
     * Lets the admin drag a node anywhere in the work area.
     *
     * @param saveSpot stores the node's new position in the model
     * @param insetRight how far from the right edge the node's corner may go
     * @param insetBottom how far from the bottom edge the node's corner may go
     */
    private void makeMovable(Node node, Runnable saveSpot, double insetRight, double insetBottom) {
        node.setCursor(Cursor.MOVE);
        Draggable.install(node, new Draggable.Callbacks() {
            @Override
            public void started() {
                node.toFront();
            }

            @Override
            public Point2D constrain(Point2D p) {
                double top = board.workTop();
                double x = grid.snap(p.getX());
                double y = top + grid.snap(p.getY() - top);   // snap measured from the work area's top
                return new Point2D(
                        Math.clamp(x, 0, layout.getWorkWidth() - insetRight),
                        Math.clamp(y, top, top + layout.getWorkHeight() - insetBottom));
            }

            @Override
            public void released() {
                saveSpot.run();
                layout.markChanged();
            }
        });
    }

    // ----- menus -----

    private void attachMenu(Node node, java.util.function.Supplier<ContextMenu> menu) {
        node.setOnContextMenuRequested(e -> {
            menu.get().show(node, e.getScreenX(), e.getScreenY());
            e.consume();
        });
    }

    private ContextMenu chipMenu(Chip chip) {
        MenuItem edit = new MenuItem("Edit chip…");
        edit.setOnAction(e -> editChip(chip));
        MenuItem color = new MenuItem("Set color…");
        color.setOnAction(e -> editChipColor(chip));
        MenuItem order = new MenuItem("Set order number…");
        order.setOnAction(e -> setOrder(layout.anchorFor(chip)));
        MenuItem delete = new MenuItem("Delete chip");
        delete.setOnAction(e -> deleteChip(chip));
        return new ContextMenu(edit, color, order, new SeparatorMenuItem(), delete);
    }

    private ContextMenu captionMenu(Caption caption) {
        MenuItem edit = new MenuItem("Edit text…");
        edit.setOnAction(e -> editCaption(caption));
        MenuItem delete = new MenuItem("Delete text");
        delete.setOnAction(e -> {
            layout.removeCaption(caption);
            board.refresh();
            status.accept("Deleted the text.");
        });
        return new ContextMenu(edit, new SeparatorMenuItem(), delete);
    }



    private void editChipColor(Chip chip) {
        ChipColorDialog dialog = new ChipColorDialog(owner(), chip.getColor());
        if (dialog.showAndConfirm()) {
            chip.setColor(dialog.color());
            layout.markChanged();
            board.refresh();
            status.accept(chip.getColor() == null ? "The chip uses the default color."
                    : "Changed the chip's color.");
        }
    }

    private void setOrder(Anchor anchor) {
        Integer current = anchor.getOrder();
        TextInputDialog dialog = new TextInputDialog(current == null ? "" : current.toString());
        dialog.initOwner(owner());
        dialog.setTitle("Order number");
        dialog.setHeaderText("Step number for this anchor (1, 2, 3 ...).\n"
                + "Leave blank to allow it at any time. Equal numbers can be filled in any order.");
        String answer = dialog.showAndWait().orElse(null);
        if (answer == null) {
            return;
        }
        answer = answer.strip();
        if (answer.isEmpty()) {
            anchor.setOrder(null);
        } else {
            try {
                int number = Integer.parseInt(answer);
                if (number < 1) {
                    throw new NumberFormatException();
                }
                anchor.setOrder(number);
            } catch (NumberFormatException e) {
                status.accept("The order number must be a whole number, 1 or more.");
                return;
            }
        }
        layout.markChanged();
        board.refresh();
        status.accept(anchor.getOrder() == null
                ? "That anchor can now be filled at any time."
                : "That anchor is now step " + anchor.getOrder() + ".");
    }

    private void deleteChip(Chip chip) {
        if (Dialogs.confirm(owner(), "Delete \"" + chip.getText() + "\" and its anchor?")) {
            layout.removeChip(chip);
            board.refresh();
            status.accept("Deleted the chip and its anchor.");
        }
    }

    private void editCaption(Caption caption) {
        CaptionDialog dialog = new CaptionDialog(owner(), "Edit text", caption.getText(),
                caption.getColor(), caption.getFontSize(), caption.isBold());
        if (dialog.showAndConfirm()) {
            caption.setText(dialog.text());
            caption.setColor(dialog.color());
            caption.setFontSize(dialog.fontSize());
            caption.setBold(dialog.bold());
            layout.markChanged();
            board.refresh();
            status.accept("Updated the text.");
        }
    }

    private Window owner() {
        return board.getScene() == null ? null : board.getScene().getWindow();
    }
}
