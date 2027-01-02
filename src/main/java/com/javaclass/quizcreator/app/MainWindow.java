package com.javaclass.quizcreator.app;

import com.javaclass.quizcreator.dial.VolumeDialView;
import com.javaclass.quizcreator.feedback.SoundEffects;
import com.javaclass.quizcreator.model.*;
import com.javaclass.quizcreator.ui.*;
import javafx.scene.Node;
import com.javaclass.quizcreator.feedback.SoundCues;
import com.javaclass.quizcreator.mode.AdminMode;
import com.javaclass.quizcreator.mode.PlayMode;
import com.javaclass.quizcreator.persistence.JsonQuizStore;
import com.javaclass.quizcreator.persistence.QuizStore;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Window;
import javafx.util.StringConverter;
import javafx.scene.input.KeyCombination;
import javafx.stage.FileChooser;
import javafx.stage.Stage;



/**
 * The application window: menus, a mode bar, the scaled board and a status area.
 * It owns the current quiz and switches the board between play and admin mode.
 * In play mode it chains the quiz's pages into one run; in admin mode it edits one page at a time.
 */
public class MainWindow extends BorderPane implements PlayMode.Listener {

    private enum Mode { PLAY, ADMIN }

    private static final String UNTITLED = "Untitled";
    private static final Path STARTUP_QUIZ = Path.of("src", "main", "resources",
            "com", "javaclass", "quizcreator", "quizzes", "Void method QuizCreator 2.json");

    private final Stage stage;
    private final QuizStore store = new JsonQuizStore();
    private final BoardView board = new BoardView();
    private final PlayMode playMode;
    private final AdminMode adminMode;



    private final Label modeLabel = new Label();
    private final Label hintLabel = new Label();
    private final Label statusLabel = new Label();
    private final HBox modeBar = new HBox(8);
    private final VBox endPanel = new VBox(14);
    private final Label endSummary = new Label();
    private final Label endTitle = new Label();
    private final Label pageLabel = new Label();
    private final HBox pageBar = new HBox(8);
    private final ComboBox<Layout> pageBox = new ComboBox<>();
    private final ComboBox<Layout> playPageBox = new ComboBox<>();
    private boolean updatingPages;
    private final BooleanProperty adminActive = new SimpleBooleanProperty(false);
    private final TextField chipText = new TextField();
    private final TextField chipHint = new TextField();
    private final HBox adminBar = new HBox(8);
    private final HBox playBar = new HBox(8);
    private final SnapGrid grid = new SnapGrid();

    private final Node volumeControl;      // null when the sounds cannot be turned up or down

    private Quiz quiz;
    /** The page shown in admin mode (and the one an empty quiz falls back to in play mode). */
    private Layout page;
    private QuizRun run;
    private Path file;
    private boolean dirty;
    private Mode mode = Mode.PLAY;


    public MainWindow(Stage stage, SoundCues sounds) {
        this.stage = stage;
        this.volumeControl = createVolumeControl(sounds);
        this.playMode = new PlayMode(sounds, this);
        this.adminMode = new AdminMode(this::status, grid);

        buildTop();
        buildCenter();
        buildBottom();

        stage.setOnCloseRequest(e -> {
            if (!confirmDiscard()) {
                e.consume();
            }
        });

        openStartupQuiz();
        enterPlay();
    }
    private void openStartupQuiz() {
        try {
            useQuiz(store.load(STARTUP_QUIZ), STARTUP_QUIZ);
        } catch (IOException e) {
            useQuiz(Quiz.blank(UNTITLED), null);
            System.err.println("Could not open " + STARTUP_QUIZ + ": " + e.getMessage());
        }
    }
    // ----- building the window -----

    private void buildTop() {
        MenuBar menuBar = new MenuBar(fileMenu());

        Button playButton = new Button("Play");
        playButton.setOnAction(e -> enterPlay());
        Button adminButton = new Button("Admin");
        adminButton.setOnAction(e -> enterAdmin());

        buildAdminBar();
        buildPlayBar();

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        modeLabel.getStyleClass().add("mode-label");
        HBox topBar = new HBox(10, playButton, adminButton,
                new Separator(Orientation.VERTICAL), modeBar, spacer);
        if (volumeControl != null) {
            topBar.getChildren().add(volumeControl);
        }
        topBar.getChildren().add(modeLabel);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(8, 12, 8, 12));

        hintLabel.getStyleClass().add("hint-label");
        HBox hintBar = new HBox(hintLabel);
        hintBar.getStyleClass().add("hint-bar");
        hintBar.setAlignment(Pos.CENTER_LEFT);
        buildPageBar();
        setTop(new VBox(menuBar, topBar, pageBar, hintBar));
        hint("");
    }

    private Menu fileMenu() {
        MenuItem newItem = item("New", "Shortcut+N", this::newQuiz);
        MenuItem openItem = item("Open…", "Shortcut+O", this::open);
        MenuItem saveItem = item("Save", "Shortcut+S", this::save);
        MenuItem saveAsItem = item("Save As…", "Shortcut+Shift+S", this::saveAs);
        MenuItem passwordItem = item("Set Admin Password…", null, this::setPassword);
        passwordItem.disableProperty().bind(adminActive.not());
        MenuItem exitItem = item("Exit", null, () -> {
            if (confirmDiscard()) {
                Platform.exit();
            }
        });
        Menu menu = new Menu("File");
        menu.getItems().addAll(newItem, openItem, saveItem, saveAsItem,
                new javafx.scene.control.SeparatorMenuItem(), passwordItem,
                new javafx.scene.control.SeparatorMenuItem(), exitItem);
        return menu;
    }

    private static MenuItem item(String text, String shortcut, Runnable action) {
        MenuItem item = new MenuItem(text);
        if (shortcut != null) {
            item.setAccelerator(KeyCombination.keyCombination(shortcut));
        }
        item.setOnAction(e -> action.run());
        return item;
    }

    private void buildAdminBar() {
        chipText.setPromptText("Chip text, for example: public");
        chipText.setPrefColumnCount(24);
        chipHint.setPromptText("Hint (optional)");
        chipHint.setPrefColumnCount(24);
        Button btAddChip = new Button("Add Chip");
        Runnable add = () -> {
            ChipDialog dialog = new ChipDialog(owner(), "Add chip", "", "",Caption.DEFAULT_COLOR);
            if (!dialog.showAndConfirm()) {
                return;
            }

            board.refresh();
            String text = dialog.text();
            if (text.isEmpty()) {
                status("Type the chip's text first.");
                return;
            }
            adminMode.addChip(text, dialog.hint(),dialog.color());
        };
        btAddChip.setOnAction(e -> add.run());

        Button btAddText = new Button("Add Text…");
        btAddText.setOnAction(e -> adminMode.addCaption());
        adminBar.setAlignment(Pos.CENTER_LEFT);
        CheckBox snap = new CheckBox("Snap to grid");
        snap.selectedProperty().bindBidirectional(grid.enabledProperty());
        CheckBox cbQuizTimer = new CheckBox("Enable quiz timer");
        CheckBox cbQuizTimeLimit = new CheckBox("Enable quiz time limit");
        CheckBox cbQuizPageTimer = new CheckBox("Enable quiz page timer");
        CheckBox cbQuizPageTimeLimit = new CheckBox("Enable quiz page time limit");

        Spinner<Integer> spnHours = new Spinner<>(0, 99, 0, 1);
        spnHours.setEditable(true);
        spnHours.setMaxWidth(50);
        spnHours.setMinWidth(50);
        spnHours.disableProperty().bind(cbQuizTimeLimit.selectedProperty().not());

        Spinner<Integer> spnMinutes = new Spinner<>(0, 9, 0, 1);
        spnMinutes.setEditable(true);
        spnMinutes.setMaxWidth(50);
        spnMinutes.setMinWidth(50);
        spnMinutes.disableProperty().bind(cbQuizTimeLimit.selectedProperty().not());

        Spinner<Integer> spnSeconds = new Spinner<>(0, 99, 0, 1);
        spnSeconds.setEditable(true);
        spnSeconds.setMaxWidth(50);
        spnSeconds.setMinWidth(50);
        spnSeconds.disableProperty().bind(cbQuizTimeLimit.selectedProperty().not());

        Spinner<Integer> spnNnSeconds = new Spinner<>(0, 99, 0, 1);
        spnNnSeconds.setEditable(true);
        spnNnSeconds.setMaxWidth(50);
        spnNnSeconds.setMinWidth(50);
        spnNnSeconds.disableProperty().bind(cbQuizTimeLimit.selectedProperty().not());

        Spinner<Integer> spnPageHours = new Spinner<>(0, 99, 0, 1);
        spnPageHours.setEditable(true);
        spnPageHours.setMaxWidth(50);
        spnPageHours.setMinWidth(50);
        spnPageHours.disableProperty().bind(cbQuizPageTimeLimit.selectedProperty().not());

        Spinner<Integer> spnPageMinutes = new Spinner<>(0, 9, 0, 1);
        spnPageMinutes.setEditable(true);
        spnPageMinutes.setMaxWidth(50);
        spnPageMinutes.setMinWidth(50);
        spnPageMinutes.disableProperty().bind(cbQuizPageTimeLimit.selectedProperty().not());

        Spinner<Integer> spnPageSeconds = new Spinner<>(0, 99, 0, 1);
        spnPageSeconds.setEditable(true);
        spnPageSeconds.setMaxWidth(50);
        spnPageSeconds.setMinWidth(50);
        spnPageSeconds.disableProperty().bind(cbQuizPageTimeLimit.selectedProperty().not());

        Spinner<Integer> spnPageNnSeconds = new Spinner<>(0, 99, 0, 1);
        spnPageNnSeconds.setEditable(true);
        spnPageNnSeconds.setMaxWidth(50);
        spnPageNnSeconds.setMinWidth(50);
        spnPageNnSeconds.disableProperty().bind(cbQuizPageTimeLimit.selectedProperty().not());




        GridPane grid= new GridPane();
        grid.setHgap(5);
        grid.setVgap(5);
        grid.addRow(0,cbQuizTimer);
        grid.addColumn(1,cbQuizTimeLimit);
        grid.addColumn(2,spnHours);
        grid.addColumn(3,spnMinutes);
        grid.addColumn(4,spnSeconds);
        grid.addColumn(5,spnNnSeconds);

        grid.addRow(1,cbQuizPageTimer);
        grid.addColumn(1,cbQuizPageTimeLimit);
        grid.addColumn(2,spnPageHours);
        grid.addColumn(3,spnPageMinutes);
        grid.addColumn(4,spnPageSeconds);
        grid.addColumn(5,spnPageNnSeconds);
        grid.setHgap(5);
        grid.setVgap(5);




//        adminBar.getChildren().addAll(chipText, chipHint, addChip,
//                new Separator(Orientation.VERTICAL), addText,
//                new Separator(Orientation.VERTICAL), snap, spacing, new Label("px"));
        adminBar.getChildren().addAll(btAddChip,
                new Separator(Orientation.VERTICAL), btAddText,
                new Separator(Orientation.VERTICAL),grid,new Separator(Orientation.VERTICAL));
    }


    private Window owner() {
        return board.getScene() == null ? null : board.getScene().getWindow();
    }
    private void buildPageBar() {
        Label caption = new Label("Page:");
        pageBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Layout item) {
                return item == null ? "" : (quiz.indexOf(item) + 1) + ". " + item.getName();
            }

            @Override
            public Layout fromString(String text) {
                return null;
            }
        });
        pageBox.setOnAction(e -> {
            Layout chosen = pageBox.getValue();
            if (!updatingPages && chosen != null && chosen != page) {
                page = chosen;
                board.display(page, adminMode);
                hint("");
            }
        });
        Button add = new Button("Add Page");
        add.setOnAction(e -> {
            page = quiz.addPage("Page " + (quiz.getPageCount() + 1));
            showAdminPage();
            status("Added " + page.getName() + ". Add its chips above.");
        });

        Button duplicate = new Button("Duplicate");
        duplicate.setOnAction(e -> {
            page = quiz.duplicatePage(page);
            showAdminPage();
            status("Copied to \"" + page.getName() + "\". Rename it if you like.");
        });

        CheckBox snap = new CheckBox("Snap to grid");
        snap.selectedProperty().bindBidirectional(grid.enabledProperty());

        Spinner<Integer> spinnerSnapGrid = new Spinner<>(SnapGrid.MIN, SnapGrid.MAX, SnapGrid.DEFAULT, 5);
        spinnerSnapGrid.setEditable(true);
        spinnerSnapGrid.setPrefWidth(85);
        spinnerSnapGrid.disableProperty().bind(snap.selectedProperty().not());
        spinnerSnapGrid.valueProperty().addListener((o, was, is) -> grid.setSpacing(is));
// A typed value is only applied when committed, so commit it when the field loses focus.
        spinnerSnapGrid.focusedProperty().addListener((o, was, focused) -> {
            if (!focused) {
                spinnerSnapGrid.increment(0);
            }
        });
        Button rename = new Button("Rename…");
        rename.setOnAction(e -> renamePage());
        Button earlier = new Button("◀ Earlier");
        earlier.setOnAction(e -> movePage(-1));
        Button later = new Button("Later ▶");
        later.setOnAction(e -> movePage(1));
        Button delete = new Button("Delete Page");
        delete.setOnAction(e -> deletePage());
        pageBar.setAlignment(Pos.CENTER_LEFT);
        pageBar.setPadding(new Insets(0, 12, 8, 12));
        pageBar.getChildren().addAll(caption, pageBox, add, rename, earlier, later, delete, duplicate, snap,spinnerSnapGrid, new Label("px"));
        setPageBarVisible(false);
    }

    private void setPageBarVisible(boolean visible) {
        pageBar.setVisible(visible);
        pageBar.setManaged(visible);
    }

    /** Refreshes the page list and shows the current page on the board in admin mode. */
    private void showAdminPage() {
        refreshPageBox();
        board.display(page, adminMode);
        hint("");
        updateTitle();
    }

    private void refreshPageBox() {
        updatingPages = true;
        pageBox.getItems().setAll(quiz.getPages());
        pageBox.setValue(page);
        updatingPages = false;
    }

    private void renamePage() {
        TextInputDialog dialog = new TextInputDialog(page.getName());
        dialog.initOwner(stage);
        dialog.setTitle("Rename page");
        dialog.setHeaderText(null);
        dialog.setContentText("Page name:");
        dialog.showAndWait().map(String::strip).filter(n -> !n.isEmpty()).ifPresent(name -> {
            quiz.renamePage(page, name);
            refreshPageBox();
        });
    }

    private void movePage(int offset) {
        quiz.movePage(page, offset);
        refreshPageBox();
        status("\"" + page.getName() + "\" is now page " + (quiz.indexOf(page) + 1) + ".");
    }

    private void deletePage() {
        if (quiz.getPageCount() <= 1) {
            status("A quiz needs at least one page, so the last page stays.");
            return;
        }
        if (!Dialogs.confirm(stage, "Delete \"" + page.getName() + "\" and everything on it?")) {
            return;
        }
        int at = quiz.indexOf(page);
        quiz.removePage(page);
        page = quiz.getPages().get(Math.min(at, quiz.getPageCount() - 1));
        showAdminPage();
        status("Page deleted.");
    }

    private void buildPlayBar() {
        Button restart = new Button("Re-Start");
        restart.setOnAction(e -> enterPlay());
        pageLabel.getStyleClass().add("page-label");

        playPageBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Layout item) {
                return item == null || run == null ? ""
                        : (run.getPages().indexOf(item) + 1) + ". " + item.getName();
            }

            @Override
            public Layout fromString(String text) {
                return null;
            }
        });
        playPageBox.setOnAction(e -> {
            Layout chosen = playPageBox.getValue();
            if (!updatingPages && chosen != null && run != null) {
                run.jumpTo(run.getPages().indexOf(chosen));
                endPanel.setVisible(false);
                showPlayPage();
            }
        });

        playBar.setAlignment(Pos.CENTER_LEFT);
        playBar.getChildren().addAll(restart, new Label("Go to:"), playPageBox, pageLabel);
    }

    /** The "Volume" label and dial, wired to the real sounds. Silent sounds get no dial. */
    private static Node createVolumeControl(SoundCues sounds) {
        if (!(sounds instanceof SoundEffects effects)) {
            return null;
        }
        VolumeDialView dialView = new VolumeDialView();
        var dial = dialView.getDial();
        dial.setStepIndex(dial.getStepCount() - 1);   // start at full volume, as before
        dial.setMasterGainControl(effects);
        Label label = new Label("Volume");
        HBox box = new HBox(6, label, dialView);
        box.setAlignment(Pos.CENTER);
        HBox.setMargin(box, new Insets(0, 14, 0, 0));
        return box;
    }

    private void buildCenter() {
        Button again = new Button("Play Again");
        again.setOnAction(e -> enterPlay());
        Button close = new Button("Close");
        close.setOnAction(e -> endPanel.setVisible(false));
        endTitle.getStyleClass().add("end-title");
        ScrollPane summaryScroll = new ScrollPane(endSummary);
        summaryScroll.setFitToWidth(true);
        summaryScroll.setMaxHeight(220);
        summaryScroll.getStyleClass().add("end-scroll");
        HBox choices = new HBox(16, again, close);
        choices.setAlignment(Pos.CENTER);
        endPanel.getChildren().addAll(endTitle, summaryScroll, choices);
        endPanel.setAlignment(Pos.CENTER);
        endPanel.getStyleClass().add("end-panel");
        endPanel.setMaxSize(440, Region.USE_PREF_SIZE);
        endPanel.setVisible(false);

        StackPane center = new StackPane(new Group(board), endPanel);
        center.getStyleClass().add("center-pane");
        center.setMinSize(0, 0);
        center.setPrefSize(1200, 700);

        // Scale the board, whatever its height, to fit the space available.
        var scale = Bindings.createDoubleBinding(() -> {
            double w = board.getPrefWidth();
            double h = board.getPrefHeight();
            if (w <= 0 || h <= 0) {
                return 1.0;
            }
            return Math.max(0.1, Math.min(center.getWidth() / w, center.getHeight() / h));
        }, center.widthProperty(), center.heightProperty(),
                board.prefWidthProperty(), board.prefHeightProperty());
        board.scaleXProperty().bind(scale);
        board.scaleYProperty().bind(scale);
        setCenter(center);
    }

    private void buildBottom() {
        statusLabel.getStyleClass().add("status-label");
        VBox bottom = new VBox(statusLabel);
        bottom.setPadding(new Insets(8, 14, 10, 14));
        bottom.setMinHeight(36);
        setBottom(bottom);
    }

    // ----- play mode listener -----

    @Override
    public void status(String message) {
        statusLabel.setText(message);
    }

    @Override
    public void hint(String hint) {
        boolean empty = hint == null || hint.isBlank();
        if (empty) {
            hintLabel.setText(mode == Mode.ADMIN
                    ? "A chip's hint is shown here when a player hovers over or drags it."
                    : "Hover over or drag a chip to see its hint here.");
        } else {
            hintLabel.setText(hint);
        }
        // A fainter style tells the player this is only a reminder, not a hint.
        hintLabel.getStyleClass().remove("placeholder");
        if (empty) {
            hintLabel.getStyleClass().add("placeholder");
        }
    }

    @Override
    public void finished(PlaySession session) {
        run.recordFinished(session);
        if (run.hasNext()) {
            run.advance();               // straight on to the next page of the same run
            showPlayPage();
            return;
        }
        showResults();
    }

    private void showPlayPage() {
        updatingPages = true;
        playPageBox.getItems().setAll(run.getPages());
        playPageBox.setValue(run.current());
        updatingPages = false;
        boolean several = run.getPageCount() > 1;
        playPageBox.setVisible(several);
        playPageBox.setManaged(several);

        board.display(run.current(), playMode);
        pageLabel.setText(several
                ? "Page " + run.getPageNumber() + " of " + run.getPageCount()
                : "");
        updateTitle();
    }

    private void showResults() {
        StringBuilder text = new StringBuilder();
        if (run.getPageCount() > 1) {
            endTitle.setText("Quiz complete!");
            for (int i = 0; i < run.getPageCount(); i++) {
                text.append(i + 1).append(". ").append(run.getPageName(i)).append(": ")
                        .append(run.isPlayed(i) ? run.getPageMisses(i) + " missed" : "not played")
                        .append('\n');
            }
            text.append("\nTotal missed drops: ").append(run.getTotalMisses());
        } else {
            endTitle.setText("All chips placed!");
            text.append("Missed drops: ").append(run.getTotalMisses());
        }
        endSummary.setText(text.toString());
        endPanel.setVisible(true);
        endPanel.toFront();
    }

    // ----- switching modes -----

    void enterPlay() {
        mode = Mode.PLAY;
        adminActive.set(false);
        endPanel.setVisible(false);
        modeBar.getChildren().setAll(playBar);
        modeLabel.setText("Play mode");
        setPageBarVisible(false);
        run = new QuizRun(quiz);
        if (run.isPlayable()) {
            showPlayPage();
        } else {
            pageLabel.setText("");
            board.display(page, playMode);   // shows the "no chips yet" message
            updateTitle();
        }
    }

    void enterAdmin() {
        if (quiz.hasPassword() && !unlock()) {
            return;
        }
        mode = Mode.ADMIN;
        adminActive.set(true);
        endPanel.setVisible(false);
        modeBar.getChildren().setAll(adminBar);
        modeLabel.setText("Admin mode");
        setPageBarVisible(true);
        pageLabel.setText("");
        showAdminPage();
        status("Admin mode: add chips above, then drag each orange anchor into place. "
                + "Right-click anything to edit it. Use the page bar to add more pages.");
    }

    /** Asks for the quiz's admin password. Returns true if the admin may continue. */
    private boolean unlock() {
        Optional<char[]> typed = Dialogs.askPassword(stage, "Enter the admin password for this quiz.");
        if (typed.isEmpty()) {
            return false;
        }
        if (quiz.checkPassword(typed.get())) {
            return true;
        }
        Dialogs.error(stage, "That password is not correct.");
        return false;
    }

    // ----- the current quiz and its file -----

    void useQuiz(Quiz newQuiz, Path newFile) {
        quiz = newQuiz;
        page = quiz.getPages().get(0);
        file = newFile;
        dirty = false;
        quiz.addChangeListener(() -> {
            dirty = true;
            updateTitle();
        });
        updateTitle();
    }

    private void updateTitle() {
        stage.setTitle("QuizCreator - " + quiz.getName() + (dirty ? " *" : "")
                + (mode == Mode.ADMIN ? "  [Admin: " + page.getName() + "]" : ""));
    }

    private void newQuiz() {
        if (!confirmDiscard()) {
            return;
        }
        useQuiz(Quiz.blank(UNTITLED), null);
        enterAdmin();
    }

    private void open() {
        if (!confirmDiscard()) {
            return;
        }
        FileChooser chooser = chooser("Open quiz");
        chooser.setInitialDirectory(new File("src/main/resources/com/javaclass/quizcreator/quizzes"));
        java.io.File chosen = chooser.showOpenDialog(stage);
        if (chosen == null) {
            return;
        }
        try {
            Quiz loaded = store.load(chosen.toPath());
            useQuiz(loaded, chosen.toPath());
            enterPlay();
            status("Opened " + chosen.getName() + ".");
        } catch (IOException e) {
            Dialogs.error(stage, "Could not open the file.\n" + e.getMessage());
        }
    }

    /** Saves to the current file, asking for one if there is none. Returns true if saved. */
    private boolean save() {
        return file == null ? saveAs() : write(file);
    }

    private boolean saveAs() {
        FileChooser chooser = chooser("Save quiz");
        chooser.setInitialFileName(quiz.getName() + ".json");
        java.io.File chosen = chooser.showSaveDialog(stage);
        if (chosen == null) {
            return false;
        }
        Path path = chosen.toPath();
        if (!path.getFileName().toString().toLowerCase().endsWith(".json")) {
            path = path.resolveSibling(path.getFileName() + ".json");
        }
        return write(path);
    }

    private boolean write(Path path) {
        try {
            if (UNTITLED.equals(quiz.getName())) {
                String name = path.getFileName().toString();
                quiz.setName(name.endsWith(".json") ? name.substring(0, name.length() - 5) : name);
            }
            store.save(quiz, path);
            file = path;
            dirty = false;
            updateTitle();
            status("Saved " + path.getFileName() + ".");
            return true;
        } catch (IOException e) {
            Dialogs.error(stage, "Could not save the file.\n" + e.getMessage());
            return false;
        }
    }

    private static FileChooser chooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Quizzes (*.json)", "*.json"));
        return chooser;
    }

    /** True if it is fine to replace or close the layout: saved, discarded, or nothing changed. */
    private boolean confirmDiscard() {
        if (!dirty) {
            return true;
        }
        return switch (Dialogs.askUnsaved(stage,
                "Save changes to \"" + quiz.getName() + "\" first?")) {
            case SAVE -> save();
            case DISCARD -> true;
            case CANCEL -> false;
        };
    }

    private void setPassword() {
        Optional<char[]> typed = Dialogs.askNewPassword(stage);
        if (typed.isEmpty()) {
            return;
        }
        quiz.setPassword(typed.get());
        status(quiz.hasPassword()
                ? "Admin password set. Save the quiz to keep it."
                : "Admin password removed. Save the quiz to keep that.");
    }

    // ----- access for tests in this package -----

    BoardView board() {
        return board;
    }

    AdminMode adminMode() {
        return adminMode;
    }

    /** The page being edited in admin mode. */
    Layout currentLayout() {
        return page;
    }

    Quiz quiz() {
        return quiz;
    }

    QuizRun playRun() {
        return run;
    }

    String statusText() {
        return statusLabel.getText();
    }

    String hintText() {
        return hintLabel.getText();
    }

    String endSummaryText() {
        return endSummary.getText();
    }

    boolean isEndPanelVisible() {
        return endPanel.isVisible();
    }
}
