package com.example;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.List;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * JavaFX user interface for playing Whack-a-Mole.
 */
public class App extends Application {
    private static final String BACKGROUND_COLOR = "#873400";
    private static final String GRASS_COLOR = "#00864d";
    private static final String BASE_COLOR = "#df4d00";
    private static final String RIM_COLOR = "#98420a";
    private static final String HOLE_COLOR = "#3b1700";

    private final Player player = new Player("Player");
    private final List<Pane> moleVisuals = new ArrayList<>();
    private final GridPane boardGrid = new GridPane();
    private Game game;
    private Label scoreLabel;
    private Label timerLabel;
    private Label missLabel;
    private Label highScoreLabel;
    private Label statusLabel;
    private Label persistenceStatusLabel;
    private Button pauseButton;
    private ComboBox<Difficulty> difficultyPicker;
    private Timeline timeline;
    private boolean paused;
    private Preferences preferences;
    private int persistedHighScore;

    /**
     * Creates and displays the game window.
     *
     * @param stage primary JavaFX window
     */
    @Override
    public void start(Stage stage) {
        statusLabel = new Label("Choose a difficulty and press Start");
        statusLabel.setStyle("-fx-text-fill: #ffe2b8; -fx-font-size: 14px;");
        persistenceStatusLabel = new Label();
        persistenceStatusLabel.setStyle("-fx-text-fill: #ffb199; -fx-font-size: 12px;");
        persistenceStatusLabel.setWrapText(true);
        persistenceStatusLabel.setMaxWidth(480);
        persistenceStatusLabel.setManaged(false);
        persistenceStatusLabel.setVisible(false);
        loadHighScore();
        game = new Game(new Board(Difficulty.EASY), player);

        scoreLabel = createStatLabel("Score: 0");
        timerLabel = createStatLabel("Time: 60");
        missLabel = createStatLabel("Misses: 0");
        highScoreLabel = createStatLabel("Best: " + player.getHighScore());

        VBox root = new VBox(16);
        root.setPadding(new Insets(20));
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: " + BACKGROUND_COLOR + ";");
        root.getChildren().addAll(buildInfoPanel(), buildBoardGrid(), buildControls());

        Scene scene = new Scene(root, 640, 760);
        stage.setTitle("Whack-a-Mole");
        stage.setMinWidth(560);
        stage.setMinHeight(650);
        stage.setOnCloseRequest(event -> saveHighScoreIfNeeded());
        stage.setScene(scene);
        stage.show();
    }

    /**
     * Creates a label styled for displaying a game statistic.
     *
     * @param text initial label text
     * @return the styled statistic label
     */
    private Label createStatLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-text-fill: #fff3da; -fx-font-size: 18px; -fx-font-weight: bold;");
        return label;
    }

    /**
     * Builds the score, timer, and miss-count display above the game board.
     *
     * @return the information panel
     */
    private VBox buildInfoPanel() {
        VBox panel = new VBox(5, scoreLabel, timerLabel, missLabel, highScoreLabel,
                statusLabel, persistenceStatusLabel);
        panel.setAlignment(Pos.CENTER);
        return panel;
    }

    /**
     * Loads the saved high score from user preferences and reports any errors.
     */
    private void loadHighScore() {
        try {
            preferences = Preferences.userNodeForPackage(App.class);
            persistedHighScore = preferences.getInt("highScore", 0);
            if (persistedHighScore < 0) {
                showPersistenceError("The saved high score is invalid; using 0.");
                persistedHighScore = 0;
            } else {
                player.setHighScore(persistedHighScore);
            }
        } catch (IllegalStateException | SecurityException exception) {
            showPersistenceError("Unable to load the saved high score: " + exception.getMessage());
        }
    }

    /**
     * Saves the player's high score if it exceeds the last saved value.
     */
    private void saveHighScoreIfNeeded() {
        int highScore = player.getHighScore();
        if (preferences == null || highScore <= persistedHighScore) {
            return;
        }
        try {
            preferences.putInt("highScore", highScore);
            preferences.flush();
            persistedHighScore = highScore;
            persistenceStatusLabel.setText("");
            persistenceStatusLabel.setVisible(false);
            persistenceStatusLabel.setManaged(false);
        } catch (BackingStoreException | IllegalStateException | SecurityException exception) {
            showPersistenceError("Unable to save the high score: " + exception.getMessage());
        }
    }

    /**
     * Displays a message explaining a high-score persistence error.
     *
     * @param message error message to display
     */
    private void showPersistenceError(String message) {
        persistenceStatusLabel.setText(message);
        persistenceStatusLabel.setVisible(true);
        persistenceStatusLabel.setManaged(true);
    }

    /**
     * Builds the grid of clickable, layered holes.
     *
     * @return the board grid
     */
    private GridPane buildBoardGrid() {
        boardGrid.getChildren().clear();
        moleVisuals.clear();
        boardGrid.setHgap(9);
        boardGrid.setVgap(9);
        boardGrid.setAlignment(Pos.CENTER);

        int size = game.getBoard().getSize();
        double cellSize = Math.min(142, 480.0 / size);
        for (int index = 0; index < size * size; index++) {
            StackPane cell = createHole(cellSize);
            int spotIndex = index;
            cell.setOnMouseClicked(event -> onCellClicked(spotIndex));
            boardGrid.add(cell, index % size, index / size);
        }
        return boardGrid;
    }

    /**
     * Creates one board cell with its hole and hidden mole visual.
     *
     * @param cellSize width and height of the cell
     * @return the layered board cell
     */
    private StackPane createHole(double cellSize) {
        StackPane cell = new StackPane();
        cell.setPrefSize(cellSize, cellSize);
        cell.setMinSize(cellSize, cellSize);
        cell.setMaxSize(cellSize, cellSize);
        cell.setCursor(Cursor.HAND);

        Rectangle orangeBase = new Rectangle(cellSize * 0.96, cellSize * 0.96);
        orangeBase.setArcWidth(cellSize * 0.28);
        orangeBase.setArcHeight(cellSize * 0.28);
        orangeBase.setFill(Color.web(BASE_COLOR));
        orangeBase.setTranslateY(cellSize * 0.055);

        StackPane grass = new StackPane();
        grass.setPrefSize(cellSize * 0.94, cellSize * 0.88);
        grass.setMaxSize(cellSize * 0.94, cellSize * 0.88);
        grass.setMinSize(cellSize * 0.94, cellSize * 0.88);
        grass.setStyle("-fx-background-color: " + GRASS_COLOR
                + "; -fx-background-radius: " + cellSize * 0.19 + "px;");
        grass.setTranslateY(-cellSize * 0.035);

        Circle rim = new Circle(cellSize * 0.405, Color.web(RIM_COLOR));
        Circle hole = new Circle(cellSize * 0.345, Color.web(HOLE_COLOR));
        StackPane pit = new StackPane(rim, hole);
        grass.getChildren().add(pit);

        Pane mole = createMoleVisual(cellSize);
        mole.setVisible(false);
        mole.setMouseTransparent(true);
        mole.setTranslateY(-cellSize * 0.04);
        moleVisuals.add(mole);

        cell.getChildren().addAll(orangeBase, grass, mole);
        return cell;
    }

    /**
     * Creates the JavaFX shapes used to draw a mole.
     *
     * @param cellSize size of the board cell containing the mole
     * @return the pane containing the mole shapes
     */
    private Pane createMoleVisual(double cellSize) {
        Pane face = new Pane();
        face.setPrefSize(cellSize * 0.72, cellSize * 0.72);
        face.setMaxSize(cellSize * 0.72, cellSize * 0.72);
        face.setMinSize(cellSize * 0.72, cellSize * 0.72);
        double center = cellSize * 0.36;

        Circle leftEar = new Circle(center - cellSize * 0.16, center - cellSize * 0.13,
                cellSize * 0.105, Color.web("#9c5e3a"));
        Circle rightEar = new Circle(center + cellSize * 0.16, center - cellSize * 0.13,
                cellSize * 0.105, Color.web("#9c5e3a"));
        Circle head = new Circle(center, center + cellSize * 0.025,
                cellSize * 0.255, Color.web("#bf8152"));
        Circle leftEye = new Circle(center - cellSize * 0.085, center + cellSize * 0.005,
                cellSize * 0.025, Color.web("#21130d"));
        Circle rightEye = new Circle(center + cellSize * 0.085, center + cellSize * 0.005,
                cellSize * 0.025, Color.web("#21130d"));
        Ellipse muzzle = new Ellipse(center, center + cellSize * 0.105,
                cellSize * 0.085, cellSize * 0.06);
        muzzle.setFill(Color.web("#e1b58d"));
        Circle nose = new Circle(center, center + cellSize * 0.08,
                cellSize * 0.025, Color.web("#572a20"));

        face.getChildren().addAll(leftEar, rightEar, head, leftEye, rightEye, muzzle, nose);
        return face;
    }

    /**
     * Builds the start/pause controls and difficulty selector.
     *
     * @return the controls panel
     */
    private HBox buildControls() {
        Button startButton = new Button("Start");
        startButton.setStyle(buttonStyle("#f07818"));
        startButton.setOnAction(event -> startGameTimeline());

        pauseButton = new Button("Pause");
        pauseButton.setStyle(buttonStyle("#b75a1d"));
        pauseButton.setDisable(true);
        pauseButton.setOnAction(event -> togglePause());

        difficultyPicker = new ComboBox<>();
        difficultyPicker.getItems().setAll(Difficulty.values());
        difficultyPicker.setValue(Difficulty.EASY);
        difficultyPicker.setPrefWidth(125);
        difficultyPicker.setConverter(new StringConverter<>() {
            /**
             * Converts a difficulty to its display name.
             *
             * @param difficulty difficulty to display
             * @return capitalized difficulty name, or an empty string for {@code null}
             */
            @Override
            public String toString(Difficulty difficulty) {
                if (difficulty == null) {
                    return "";
                }
                String name = difficulty.name().toLowerCase();
                return Character.toUpperCase(name.charAt(0)) + name.substring(1);
            }

            /**
             * Does not convert displayed text back to a difficulty.
             *
             * @param value displayed text
             * @return always {@code null}
             */
            @Override
            public Difficulty fromString(String value) {
                return null;
            }
        });
        difficultyPicker.setButtonCell(new ListCell<>() {
            /**
             * Updates the button cell to show the selected difficulty.
             *
             * @param difficulty difficulty represented by this cell
             * @param empty whether this cell has no item
             */
            @Override
            protected void updateItem(Difficulty difficulty, boolean empty) {
                super.updateItem(difficulty, empty);
                setText(empty || difficulty == null ? "" : difficultyPicker.getConverter().toString(difficulty));
            }
        });
        difficultyPicker.setOnAction(event -> changeDifficulty());

        HBox controls = new HBox(10, startButton, pauseButton, difficultyPicker);
        controls.setAlignment(Pos.CENTER);
        return controls;
    }

    /**
     * Creates the CSS style used by a game control button.
     *
     * @param color button background color
     * @return CSS declarations for the button
     */
    private String buttonStyle(String color) {
        return "-fx-background-color: " + color
                + "; -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: bold;"
                + " -fx-background-radius: 8px; -fx-padding: 9px 18px;";
    }

    /**
     * Recreates the game board for the selected difficulty when the game is stopped.
     */
    private void changeDifficulty() {
        if (game.isRunning()) {
            return;
        }
        game = new Game(new Board(difficultyPicker.getValue()), player);
        buildBoardGrid();
        updateDisplay();
        statusLabel.setText("Choose a difficulty and press Start");
    }

    /**
     * Resets the game and starts its repeating timer and mole updates.
     */
    private void startGameTimeline() {
        if (timeline != null) {
            timeline.stop();
        }
        saveHighScoreIfNeeded();
        game.startGame();
        paused = false;
        pauseButton.setDisable(false);
        pauseButton.setText("Pause");
        difficultyPicker.setDisable(true);
        statusLabel.setText("Go!");
        updateDisplay();
        refreshMoleVisuals();

        timeline = new Timeline(
                new KeyFrame(Duration.millis(650), event -> showNextMole()),
                new KeyFrame(Duration.seconds(1), event -> {
                    game.countDownTimer();
                    updateDisplay();
                    if (!game.isRunning()) {
                        stopGameTimeline();
                    }
                })
        );
        timeline.setCycleCount(Animation.INDEFINITE);
        timeline.play();
    }

    /**
     * Pauses the running game or resumes a paused game.
     */
    private void togglePause() {
        if (!game.isRunning() || timeline == null) {
            return;
        }
        if (paused) {
            paused = false;
            game.getBoard().resetBoard();
            refreshMoleVisuals();
            statusLabel.setText("Go!");
            pauseButton.setText("Pause");
            timeline.play();
            showNextMole();
        } else {
            paused = true;
            timeline.pause();
            game.getBoard().resetBoard();
            refreshMoleVisuals();
            statusLabel.setText("Paused");
            pauseButton.setText("Resume");
        }
    }

    /**
     * Selects a board spot and displays its mole when the game is running.
     */
    private void showNextMole() {
        if (!game.isRunning() || paused) {
            return;
        }
        refreshMoleVisuals();
        int spot = game.getBoard().chooseNextSpot();
        if (spot >= 0) {
            game.getBoard().getMole(spot).appear(moleDurationForDifficulty());
            moleVisuals.get(spot).setVisible(true);
        }
    }

    /**
     * Returns how long a mole remains visible for the selected difficulty.
     *
     * @return mole visibility duration in milliseconds
     */
    private long moleDurationForDifficulty() {
        return switch (difficultyPicker.getValue()) {
            case EASY -> 1250;
            case MEDIUM -> 950;
            case HARD -> 700;
        };
    }

    /**
     * Synchronizes each mole graphic's visibility with the board state.
     */
    private void refreshMoleVisuals() {
        for (int index = 0; index < moleVisuals.size(); index++) {
            moleVisuals.get(index).setVisible(game.getBoard().getMole(index).isVisible());
        }
    }

    /**
     * Refreshes the labels to reflect the current game state.
     */
    private void updateDisplay() {
        scoreLabel.setText("Score: " + game.getScore());
        timerLabel.setText("Time: " + game.getTimeRemaining());
        missLabel.setText("Misses: " + game.getMissCount());
        highScoreLabel.setText("Best: " + player.getHighScore());
    }

    /**
     * Processes a click on a board cell as a hit or a miss.
     *
     * @param index zero-based board spot index
     */
    private void onCellClicked(int index) {
        if (!game.isRunning() || paused) {
            return;
        }
        game.checkHit(index);
        refreshMoleVisuals();
        updateDisplay();
        if (!game.isRunning()) {
            stopGameTimeline();
        }
    }

    /**
     * Stops game updates, saves the high score, and restores the controls.
     */
    private void stopGameTimeline() {
        if (timeline != null) {
            timeline.stop();
        }
        saveHighScoreIfNeeded();
        paused = false;
        pauseButton.setDisable(true);
        pauseButton.setText("Pause");
        difficultyPicker.setDisable(false);
        refreshMoleVisuals();
        if (game.getTimeRemaining() == 0) {
            statusLabel.setText("Time's up!");
        } else if (game.getMissCount() >= game.getMaxMisses()) {
            statusLabel.setText("Too many misses!");
        }
    }
}
