package com.javaclass.quizcreator.ui;

import com.javaclass.quizcreator.model.Anchor;
import com.javaclass.quizcreator.model.Caption;
import com.javaclass.quizcreator.model.Chip;
import com.javaclass.quizcreator.model.Layout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javafx.scene.Group;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;

/**
 * Draws a {@link Layout}: the component area on top and the work area below it.
 * The board is as wide as the work area and as tall as both areas together, and the
 * window scales it to fit. Behavior comes from the current {@link BoardMode}.
 */
public class BoardView extends Pane {
    /** Space between the component area and the work area. */
    public static final double GAP = 18;

    private final Rectangle trayBox = new Rectangle();
    private final Rectangle workBox = new Rectangle();
    private final Pane captionLayer = layer();
    private final Pane anchorLayer = layer();
    private final Pane chipLayer = layer();
    private final Group effects = new Group();
    private final ChipTray tray = new ChipTray();

    private final List<ChipView> chipViews = new ArrayList<>();
    private final List<AnchorView> anchorViews = new ArrayList<>();
    private final List<CaptionView> captionViews = new ArrayList<>();

    private final Path gridLines = new Path();
    private double gridSpacing;          // 0 = hidden

    private Layout layout;
    private BoardMode mode;
    private double workTop;

    public BoardView() {
        getStyleClass().add("board");
        trayBox.getStyleClass().add("tray");
        workBox.getStyleClass().add("work-area");
        trayBox.setMouseTransparent(true);
        workBox.setMouseTransparent(true);
        effects.setMouseTransparent(true);
        // Order is the stacking order: captions lowest, chips on top.
        gridLines.setMouseTransparent(true);
        gridLines.setStroke(javafx.scene.paint.Color.web("#9fb1d1", 0.45));
        gridLines.setStrokeWidth(1);
        getChildren().addAll(trayBox, workBox, gridLines, captionLayer, anchorLayer, chipLayer, effects);
    }

    /** A transparent layer that only catches the mouse where it has children. */
    private static Pane layer() {
        Pane pane = new Pane();
        pane.setPickOnBounds(false);
        return pane;
    }

    /** Shows a layout in the given mode, rebuilding everything once. */
    public void display(Layout newLayout, BoardMode newMode) {
        uninstallMode();
        layout = newLayout;
        mode = newMode;
        rebuild();
        installMode();
    }

    /** Rebuilds the views from the layout, for example after an edit or to restart play. */
    public void refresh() {
        uninstallMode();
        rebuild();
        installMode();
    }

    private void installMode() {
        if (mode != null && layout != null) {
            mode.install(this);
        }
    }

    private void uninstallMode() {
        if (mode != null) {
            mode.uninstall();
        }
    }
    /** Shows grid lines in the work area every {@code spacing} pixels. Zero or less hides them. */
    public void showGrid(double spacing) {
        gridSpacing = Math.max(0, spacing);
        redrawGrid();
    }

    private void redrawGrid() {
        gridLines.getElements().clear();
        if (gridSpacing <= 0 || layout == null) {
            return;
        }
        double width = layout.getWorkWidth();
        double height = layout.getWorkHeight();
        for (double x = gridSpacing; x < width; x += gridSpacing) {
            gridLines.getElements().addAll(new MoveTo(x, workTop), new LineTo(x, workTop + height));
        }
        for (double y = gridSpacing; y < height; y += gridSpacing) {
            gridLines.getElements().addAll(new MoveTo(0, workTop + y), new LineTo(width, workTop + y));
        }
    }

    private void rebuild() {
        captionLayer.getChildren().clear();
        anchorLayer.getChildren().clear();
        chipLayer.getChildren().clear();
        effects.getChildren().clear();
        chipViews.clear();
        anchorViews.clear();
        captionViews.clear();
        if (layout == null) {
            return;
        }

        for (Chip chip : layout.getChips()) {
            chipViews.add(new ChipView(chip));
        }
        boolean shuffle = mode != null && mode.shufflesTray();
        double trayHeight = tray.arrange(chipViews, layout.getWorkWidth(), shuffle);
        workTop = trayHeight + GAP;

        double width = layout.getWorkWidth();
        double height = workTop + layout.getWorkHeight();
        setMinSize(width, height);
        setPrefSize(width, height);
        setMaxSize(width, height);

        trayBox.setX(2);
        trayBox.setY(2);
        trayBox.setWidth(width - 4);
        trayBox.setHeight(trayHeight - 2);
        trayBox.setArcWidth(40);
        trayBox.setArcHeight(40);
        workBox.setX(2);
        workBox.setY(workTop);
        workBox.setWidth(width - 4);
        workBox.setHeight(layout.getWorkHeight() - 2);

        for (Caption caption : layout.getCaptions()) {
            captionViews.add(new CaptionView(caption, workTop));
        }
        for (Anchor anchor : layout.getAnchors()) {
            anchorViews.add(new AnchorView(anchor, layout.chipFor(anchor), workTop));
        }
        captionLayer.getChildren().addAll(captionViews);
        anchorLayer.getChildren().addAll(anchorViews);
        chipLayer.getChildren().addAll(chipViews);
    }

    // ----- what modes need -----

    public Layout getLayout() {
        return layout;
    }

    public List<ChipView> chipViews() {
        return Collections.unmodifiableList(chipViews);
    }

    public List<AnchorView> anchorViews() {
        return Collections.unmodifiableList(anchorViews);
    }

    public List<CaptionView> captionViews() {
        return Collections.unmodifiableList(captionViews);
    }

    /** Board y of the work area's top edge. Element positions are measured from here. */
    public double workTop() {
        return workTop;
    }

    /** A layer for celebration effects, drawn above everything and ignoring the mouse. */
    public Group effects() {
        return effects;
    }
}
