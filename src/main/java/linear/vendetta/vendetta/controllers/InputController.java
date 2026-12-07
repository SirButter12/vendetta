/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 * Github: https://github.com/SirButter12/vendetta
 */
package linear.vendetta.vendetta.controllers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import linear.vendetta.vendetta.model.Helpers;
import linear.vendetta.vendetta.model.dsl.CommandException;
import linear.vendetta.vendetta.model.dsl.Interpreter;
import linear.vendetta.vendetta.model.linear_algebra.Matrix;
import linear.vendetta.vendetta.model.linear_algebra.Vector;

/**
 *
 * @author Matthew Lincz
 */
public class InputController {

    /** Container of the matrix cards (inside a ScrollPane). */
    private final VBox matricesBox;

    /** Container of the vector cards (inside a ScrollPane). */
    private final VBox vectorsBox;

    /** Input lines go here. Empty in the FXML, lines are created by code. */
    private final VBox commandsBox;

    private final ScrollPane inputScroll;

    private final OutputController output;

    private final GraphController graph;

    // State

    /** Accepted commands, in the order the user entered them. */
    private final List<String> commands = new ArrayList<>();

    /** Names declared with Matrix(...) / Vector(...): editable cells, sent as manualValues. */
    private final Set<String> manualNames = new LinkedHashSet<>();

    /** name -> cells of its matrix card, [row][col]. */
    private final Map<String, TextField[][]> matrixCells = new HashMap<>();

    /** name -> cells of its vector card, [component]. */
    private final Map<String, TextField[]> vectorCells = new HashMap<>();

    /** name -> its card (to replace or remove it). */
    private final Map<String, HBox> cards = new HashMap<>();

    /** The active (last) Input line. */
    private TextField currentLine;

    public InputController(VBox matricesBox, VBox vectorsBox, VBox commandsBox, ScrollPane inputScroll,
            OutputController output, GraphController graph) {
        this.matricesBox = matricesBox;
        this.vectorsBox = vectorsBox;
        this.commandsBox = commandsBox;
        this.inputScroll = inputScroll;
        this.output = output;
        this.graph = graph;
    }

    List<String> getCommands() {
        return commands;
    }

    Set<String> getManualNames() {
        return manualNames;
    }

    TextField getCurrentLine() {
        return currentLine;
    }

    void reset() {
        commands.clear();
        manualNames.clear();
        matrixCells.clear();
        vectorCells.clear();
        cards.clear();
        matricesBox.getChildren().clear();
        vectorsBox.getChildren().clear();
        commandsBox.getChildren().clear();
        addInputLine();
    }

    /** First single letter A..Z not used by a card, by memory or by an accepted command. */
    String nextFreeName() {
        for (char c = 'A'; c <= 'Z'; c++) {
            String name = String.valueOf(c);
            boolean used = Interpreter.getMemory().containsKey(name) || cards.containsKey(name);
            for (String command : commands) {
                if (name.equals(extractName(command))) {
                    used = true;
                }
            }
            if (!used) {
                return name;
            }
        }
        return "X1";
    }

    // Input lines

    /** Creates a new empty Input line at the end of commandsBox and focuses it. */
    void addInputLine() {
        TextField field = new TextField();
        field.getStyleClass().add("command-line");
        field.setMaxWidth(Double.MAX_VALUE);
        field.setOnAction(ev -> {
            if (onEnter(field)) {
                field.setEditable(false);
                addInputLine();
            }
        });
        commandsBox.getChildren().add(field);
        currentLine = field;
        Platform.runLater(() -> {
            field.requestFocus();
            inputScroll.setVvalue(1.0);
        });
    }

    /**
     * Processes the command typed in a line (Enter, or Compile with a pending line).
     *
     * @return true if the command was accepted and added to commands
     */
    boolean onEnter(TextField line) {
        String text = line.getText().trim();
        if (text.isEmpty()) {
            return false;
        }
        line.getStyleClass().remove("field-error");

        try {
            if (!handleConstructor(text) && isDirectAssignment(text)) {
                handleDirectAssignment(text);
            }
        } catch (Exception e) {
            output.addError(text, OutputController.errorMessage(e));
            line.getStyleClass().add("field-error");
            return false;
        }

        commands.add(text);
        return true;
    }

    /**
     * NAME = Matrix(r, c) / NAME = Vector(n): calls prepareVariables with
     * (commands + text) and shows a zero-filled editable card.
     *
     * @return false if the command is not a constructor
     * @throws CommandException bad declaration, constant or duplicated name
     */
    private boolean handleConstructor(String text) {
        if (!isConstructor(text)) {
            return false;
        }
        String name = extractName(text);
        if (name == null) {
            return false;
        }

        List<String> all = new ArrayList<>(commands);
        all.add(text);
        Object template = Interpreter.prepareVariables(all).get(name);
        if (template == null) {
            return false;
        }

        manualNames.add(name);
        showCard(name, template, true);
        return true;
    }

    /**
     * NAME = [ ... ]: evaluates it and shows a read-only card with its values.
     *
     * @return true if a card was shown
     * @throws CommandException (or other exceptions from the API) if it can't be evaluated
     */
    private boolean handleDirectAssignment(String text) {
        String name = extractName(text);
        Object result = Interpreter.interprete(List.of(text)).get(0).getResult();
        if (name == null || !(result instanceof Matrix || result instanceof Vector)) {
            return false;
        }
        manualNames.remove(name);
        showCard(name, result, false);
        return true;
    }

    /** True if text has '=' and what follows (trimmed) starts with '['. */
    private boolean isDirectAssignment(String text) {
        int eq = text.indexOf('=');
        return eq >= 0 && text.substring(eq + 1).trim().startsWith("[");
    }

    /** True if text looks like NAME = Matrix(...) / NAME = Vector(...). */
    boolean isConstructor(String text) {
        return text.matches("\\s*[A-Za-z][A-Za-z0-9]*\\s*=\\s*(Matrix|Vector)\\s*\\(.*");
    }

    /**
     * Variable name before the first '=', trimmed.
     *
     * @return null if there is no '=' or it's not a valid name (letter followed by letters/digits)
     */
    String extractName(String text) {
        int eq = text.indexOf('=');
        if (eq < 0) {
            return null;
        }
        String name = text.substring(0, eq).trim();
        return name.matches("[A-Za-z][A-Za-z0-9]*") ? name : null;
    }

    // Cards (Matrices / Vectors sections)

    /**
     * Creates the card of a variable, or replaces it if it already exists
     * (also if it changed from matrix to vector or the other way around).
     *
     * @param value    Matrix or Vector
     * @param editable true for constructor variables (manualNames)
     */
    void showCard(String name, Object value, boolean editable) {
        // remove any previous card (and cells) of this name
        HBox old = cards.remove(name);
        if (old != null && old.getParent() instanceof Pane parent) {
            parent.getChildren().remove(old);
        }
        matrixCells.remove(name);
        vectorCells.remove(name);

        if (!(value instanceof Vector pv && pv.getDimension() == 2)) {
            graph.setPlotted(name, false);
        }

        HBox card;
        VBox target;
        if (value instanceof Matrix m) {
            card = buildMatrixCard(name, m, editable);
            target = matricesBox;
        } else if (value instanceof Vector v) {
            card = buildVectorCard(name, v, editable);
            target = vectorsBox;
        } else {
            return;
        }
        cards.put(name, card);
        target.getChildren().add(card);
    }

    /**
     * "A =" + left bracket + GridPane of TextFields + right bracket.
     * Stores the cells in matrixCells.
     */
    private HBox buildMatrixCard(String name, Matrix matrix, boolean editable) {
        int rows = matrix.getNumRows();
        int cols = matrix.getNumCols();
        TextField[][] cells = new TextField[rows][cols];
        GridPane grid = new GridPane();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                cells[r][c] = newCell(matrix.get(r, c), editable);
                grid.add(cells[r][c], c, r);
            }
        }
        matrixCells.put(name, cells);
        return assembleCard(name, grid);
    }

    /**
     * Same as buildMatrixCard but one column, plus a RadioButton (no ToggleGroup)
     * if the vector is 2D. Stores the cells in vectorCells.
     */
    private HBox buildVectorCard(String name, Vector vector, boolean editable) {
        int n = vector.getDimension();
        TextField[] cells = new TextField[n];
        GridPane grid = new GridPane();
        for (int i = 0; i < n; i++) {
            cells[i] = newCell(vector.get(i), editable);
            grid.add(cells[i], 0, i);
        }
        vectorCells.put(name, cells);

        HBox card = assembleCard(name, grid);

        // Radio button to plot the vector. Only 2D vectors get one.
        // Without being ToggleGroup so several vectors can be plotted at the same time.
        if (n == 2) {
            RadioButton radio = new RadioButton();
            radio.getStyleClass().add("vector-radio");
            radio.setSelected(graph.isPlotted(name));
            radio.setOnAction(ev -> {
                graph.setPlotted(name, radio.isSelected());
                graph.drawPlane();
            });
            card.getChildren().add(radio);
        }
        return card;
    }

    private TextField newCell(double value, boolean editable) {
        TextField cell = new TextField(Helpers.formatNumber(value));
        cell.getStyleClass().add(editable ? "cell-field" : "cell-readonly");
        cell.setEditable(editable);
        cell.setPrefColumnCount(4);
        cell.textProperty().addListener((obs, a, b) -> cell.getStyleClass().remove("field-error"));
        return cell;
    }

    private HBox assembleCard(String name, GridPane grid) {
        Label label = new Label(name + " =");
        label.getStyleClass().add("card-name");
        HBox card = new HBox(label, OutputController.bracket("bracket-left"), grid,
                OutputController.bracket("bracket-right"));
        card.getStyleClass().add("card");
        return card;
    }

    /**
     * Reads every cell of every manual variable with Interpreter.evaluateEntry.
     *
     * @return name -> Matrix/Vector with the typed values
     * @throws CommandException if a cell is invalid (mark the cell with "field-error"
     *         and say which variable, row and column in the message)
     */
    Map<String, Object> readManualValues() {
        Map<String, Object> values = new HashMap<>();
        for (String name : manualNames) {
            TextField[][] mCells = matrixCells.get(name);
            TextField[] vCells = vectorCells.get(name);
            if (mCells != null) {
                List<Vector> rows = new ArrayList<>();
                for (int r = 0; r < mCells.length; r++) {
                    List<Double> row = new ArrayList<>();
                    for (int c = 0; c < mCells[r].length; c++) {
                        row.add(readCell(name, mCells[r][c], "row " + (r + 1) + ", column " + (c + 1)));
                    }
                    rows.add(new Vector(row));
                }
                values.put(name, Matrix.build(rows));
            } else if (vCells != null) {
                List<Double> comps = new ArrayList<>();
                for (int i = 0; i < vCells.length; i++) {
                    comps.add(readCell(name, vCells[i], "component " + (i + 1)));
                }
                values.put(name, new Vector(comps));
            }
        }
        return values;
    }

    /**
     * It reads a cell or throws error
     * @param name 
     * @param cell what cell
     * @param where which cell
     * @return the text 
     */
    private double readCell(String name, TextField cell, String where) {
        try {
            return Interpreter.evaluateEntry(cell.getText());
        } catch (Exception e) {
            if (!cell.getStyleClass().contains("field-error")) {
                cell.getStyleClass().add("field-error");
            }
            throw new CommandException(name + " (" + where + "): " + OutputController.errorMessage(e));
        }
    }
}

