package linear.vendetta.vendetta;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Polyline;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import linear.vendetta.vendetta.api.Helpers;

import linear.vendetta.vendetta.api.dsl.CommandException;
import linear.vendetta.vendetta.api.dsl.CompiledResult;
import linear.vendetta.vendetta.api.dsl.Interpreter;
import linear.vendetta.vendetta.api.linear_algebra.Matrix;
import linear.vendetta.vendetta.api.linear_algebra.SolutionVector;
import linear.vendetta.vendetta.api.linear_algebra.Vector;

/**
 * Controller of primary.fxml.
 *
 * Behavior: INTERFACE.md. Step-by-step tasks: TASKS_MATTHEWS.md. API: README.md.
 *
 * DO NOT import java.util.* : Vector would clash with java.util.Vector.
 *
 * Note: javafx.scene.Node is used here for UI nodes. The API also has a class
 * called Node (api.dsl.Node) but the controller never needs it, so don't import it.
 *
 * @author Matthew Lincz, Adrian, Ian
 */
public class PrimaryController {

    /** Window root. */
    @FXML
    private VBox rootPane;

    /** Container of the matrix cards (inside a ScrollPane). */
    @FXML
    private VBox matricesBox;

    /** Container of the vector cards (inside a ScrollPane). */
    @FXML
    private VBox vectorsBox;

    /** Cartesian plane. Empty in the FXML, everything is drawn here by code. */
    @FXML
    private Pane graphPane;

    @FXML
    private Button clearButton;

    @FXML
    private Button compileButton;

    /** Output entries go here (inside outputScroll). */
    @FXML
    private VBox outputBox;

    @FXML
    private ScrollPane outputScroll;

    /** Input lines go here. Empty in the FXML, lines are created by code. */
    @FXML
    private VBox commandsBox;

    @FXML
    private ScrollPane inputScroll;

    // State

    /** Pixels per unit on the Cartesian plane (one grid square). */
    private static final int SCALE = 15;

    /** Color of the vector arrows and their names. */
    private static final Color ARROW_COLOR = Color.web("#E53935");
    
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

    /** Names of the vectors whose radio button is selected. */
    private final Set<String> plotted = new HashSet<>();

    /** The active (last) Input line. */
    private TextField currentLine;
    
    /** Pixels per unit used by the last drawPlane() (shrinks if a vector is too big to fit). */
    private double planeScale = SCALE;

    // FXML entry points

    /**
     * Called automatically by FXMLLoader after the @FXML fields are filled.
     * The name must be exactly "initialize".
     */
    @FXML
    public void initialize() {
        addInputLine();
        
        // Nothing may be drawn outside the plane.
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(graphPane.widthProperty());
        clip.heightProperty().bind(graphPane.heightProperty());
        graphPane.setClip(clip);

        // Redraw when the window is resized, so the origin stays centered.
        graphPane.widthProperty().addListener((obs, oldV, newV) -> drawPlane());
        graphPane.heightProperty().addListener((obs, oldV, newV) -> drawPlane());
        drawPlane();
    }

    /** Clear button (onAction="#onClear"). Resets everything. */
    @FXML
    private void onClear() {
        Interpreter.resetMemory();
        commands.clear();
        manualNames.clear();
        matrixCells.clear();
        vectorCells.clear();
        cards.clear();
        plotted.clear();
        matricesBox.getChildren().clear();
        vectorsBox.getChildren().clear();
        outputBox.getChildren().clear();
        commandsBox.getChildren().clear();
        addInputLine();
        drawPlane();
    }

    /** Compile button (onAction="#onCompile"). */
    @FXML
    private void onCompile() {
        // 1. pending line
        if (!currentLine.getText().trim().isEmpty()) {
            if (!onEnter(currentLine)) {
                return;
            }
            currentLine.setEditable(false);
            addInputLine();
        }

        // 2. clear output
        outputBox.getChildren().clear();

        // 3. read the hand-typed values
        Map<String, Object> manualValues;
        try {
            manualValues = readManualValues();
        } catch (Exception e) {
            addError("Compile", errorMessage(e));
            return;
        }

        // 4. load them into memory (declarations only)
        List<String> declarations = new ArrayList<>();
        for (String command : commands) {
            if (isConstructor(command) && manualNames.contains(extractName(command))) {
                declarations.add(command);
            }
        }
        try {
            Interpreter.interprete(declarations, manualValues);
        } catch (Exception e) {
            addError("Compile", errorMessage(e));
            return;
        }

        // 5. run the commands one at a time
        for (String command : commands) {
            String name = extractName(command);

            if (isConstructor(command)) {
                if (manualNames.contains(name)) {
                    addOutput(command, toDisplay(manualValues.get(name)));
                }
                continue;   // a declaration that was later overwritten by "NAME = [...]"
            }

            try {
                Object result = Interpreter.interprete(List.of(command)).get(0).getResult();
                addOutput(command, toDisplay(result));
                if (name != null && !manualNames.contains(name)
                        && (result instanceof Matrix || result instanceof Vector)) {
                    showCard(name, result, false);
                }
            } catch (Exception e) {
                addError(command, errorMessage(e));
            }
        }

        // 6. plane
        drawPlane();
    }
    
    // Menu bar

    /** File -> Exit. */
    @FXML
    private void onExit() {
        Platform.exit();
    }

    /**
     * Menu items that TYPE something at the caret of the active Input line
     * (operators and functions). The text comes from the item's userData;
     * a "|" marks where the caret ends up, e.g. "det(|)".
     */
    @FXML
    private void onInsert(ActionEvent event) {
        String snippet = snippetOf(event);
        if (snippet == null) {
            return;
        }
        int caret = snippet.indexOf('|');
        String text = snippet.replace("|", "");
        int pos = currentLine.getCaretPosition();
        currentLine.insertText(pos, text);
        currentLine.requestFocus();
        currentLine.positionCaret(caret >= 0 ? pos + caret : pos + text.length());
    }

    /**
     * Menu items that REPLACE the active Input line with a template
     * ("NAME = Matrix(2, 2)"). NAME becomes the first free letter A..Z.
     * The user can edit it and then presses Enter.
     */
    @FXML
    private void onInsertLine(ActionEvent event) {
        String snippet = snippetOf(event);
        if (snippet == null) {
            return;
        }
        String text = snippet.replace("NAME", nextFreeName());
        currentLine.setText(text);
        currentLine.requestFocus();
        currentLine.positionCaret(text.length());
    }

    /** The userData of the MenuItem that fired the event, or null. */
    private String snippetOf(ActionEvent event) {
        if (event.getSource() instanceof MenuItem item && item.getUserData() != null) {
            return item.getUserData().toString();
        }
        return null;
    }

    /** First single letter A..Z not used by a card, by memory or by an accepted command. */
    private String nextFreeName() {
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
    private void addInputLine() {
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
    private boolean onEnter(TextField line) {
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
            addError(text, errorMessage(e));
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
    private boolean isConstructor(String text) {
        return text.matches("\\s*[A-Za-z][A-Za-z0-9]*\\s*=\\s*(Matrix|Vector)\\s*\\(.*");
    }

    /**
     * Variable name before the first '=', trimmed.
     *
     * @return null if there is no '=' or it's not a valid name (letter followed by letters/digits)
     */
    private String extractName(String text) {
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
    private void showCard(String name, Object value, boolean editable) {
        // remove any previous card (and cells) of this name
        HBox old = cards.remove(name);
        if (old != null && old.getParent() instanceof Pane parent) {
            parent.getChildren().remove(old);
        }
        matrixCells.remove(name);
        vectorCells.remove(name);
        
        if (!(value instanceof Vector pv && pv.getDimension() == 2)) {
            plotted.remove(name);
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
            radio.setSelected(plotted.contains(name));
            radio.setOnAction(ev -> {
                if (radio.isSelected()) {
                    plotted.add(name);
                } else {
                    plotted.remove(name);
                }
                drawPlane();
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
        HBox card = new HBox(label, bracket("bracket-left"), grid, bracket("bracket-right"));
        card.getStyleClass().add("card");
        return card;
    }
    
    private Region bracket(String styleClass) {
        Region r = new Region();
        r.getStyleClass().add(styleClass);
        r.setMinWidth(8);
        r.setPrefWidth(8);
        return r;
    }

    /**
     * Reads every cell of every manual variable with Interpreter.evaluateEntry.
     *
     * @return name -> Matrix/Vector with the typed values
     * @throws CommandException if a cell is invalid (mark the cell with "field-error"
     *         and say which variable, row and column in the message)
     */
    private Map<String, Object> readManualValues() {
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

    private double readCell(String name, TextField cell, String where) {
        try {
            return Interpreter.evaluateEntry(cell.getText());
        } catch (Exception e) {
            if (!cell.getStyleClass().contains("field-error")) {
                cell.getStyleClass().add("field-error");
            }
            throw new CommandException(name + " (" + where + "): " + errorMessage(e));
        }
    }

    // Output

    /**
     * Turns any API result into something the UI can show.
     * Matrix -> buildBracketed, Vector -> buildBracketed(Matrix.convertToMatrix(v)),
     * Double -> Label with Vector.formatNumber, anything else -> Label with toString().
     */
    private Node toDisplay(Object result) {
        if (result instanceof SolutionVector sv) {
            return buildSolution(sv);
        }
        if (result instanceof Matrix m) {
            return buildBracketed(m);
        }
        if (result instanceof Vector v) {
            return buildBracketed(Matrix.convertToMatrix(v));
        }
        if (result instanceof Double d) {
            return new Label(Helpers.formatNumber(d));
        }
        return new Label(String.valueOf(result));
    }

    /** Grid of Labels between two bracket Regions ("bracket-left" / "bracket-right"). */
    private Node buildBracketed(Matrix matrix) {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        for (int r = 0; r < matrix.getNumRows(); r++) {
            for (int c = 0; c < matrix.getNumCols(); c++) {
                grid.add(new Label(Helpers.formatNumber(matrix.get(r, c))), c, r);
            }
        }
        HBox box = new HBox(4, bracket("bracket-left"), grid, bracket("bracket-right"));
        box.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        return box;
    }
    
    /** Puts any grid between a left and a right bracket. */
    private HBox withBrackets(GridPane grid) {
        HBox box = new HBox(4, bracket("bracket-left"), grid, bracket("bracket-right"));
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }
    
    /**
     * Result of gaussJordan: one line per row operation (R2 → R2 - 3 * R1 ...)
     * and below them  [x; y] = [-1; 1]  with brackets, like the mock-up.
     */
    private Node buildSolution(SolutionVector solution) {
        VBox box = new VBox(2);
        for (String step : solution.getSteps()) {
            box.getChildren().add(new Label(prettyStep(step)));
        }

        int n = solution.getDimension();
        GridPane names = new GridPane();
        GridPane values = new GridPane();
        names.setVgap(2);
        values.setVgap(2);
        for (int i = 0; i < n; i++) {
            names.add(new Label(unknownName(i, n)), 0, i);
            values.add(new Label(Helpers.formatNumber(solution.get(i))), 0, i);
        }

        HBox equation = new HBox(6, withBrackets(names), new Label("="), withBrackets(values));
        equation.setAlignment(Pos.CENTER_LEFT);
        box.getChildren().add(equation);
        return box;
    }
    
    /** x, y, z for up to 3 unknowns; x1, x2, ... for more. */
    private String unknownName(int index, int total) {
        if (total <= 3) {
            return new String[]{"x", "y", "z"}[index];
        }
        return "x" + (index + 1);
    }
    
    /**
     * API text -> display text. "R_1 -> R_1 + -3 * R_0"  becomes  "R2 → R2 - 3 * R1"
     * (rows numbered from 1, like on paper).
     */
    private String prettyStep(String raw) {
        String text = java.util.regex.Pattern.compile("R_(\\d+)")
                .matcher(raw.strip())
                .replaceAll(m -> "R" + (Integer.parseInt(m.group(1)) + 1));
        return text.replace("<->", "\u2194").replace("->", "\u2192").replace("+ -", "- ");
    }

    /** Adds to outputBox: the command ("output-command") and below it the result ("output-value"). */
    private void addOutput(String command, Node result) {
        Label cmd = new Label(command);
        cmd.getStyleClass().add("output-command");
        result.getStyleClass().add("output-value");
        outputBox.getChildren().add(new VBox(2, cmd, result));
        scrollOutput();
    }

    /** Adds to outputBox: the command and below it "Error: message" ("output-error"). */
    private void addError(String command, String message) {
        Label cmd = new Label(command);
        cmd.getStyleClass().add("output-command");
        Label err = new Label("Error: " + message);
        err.setWrapText(true);
        err.getStyleClass().add("output-error");
        outputBox.getChildren().add(new VBox(2, cmd, err));
        scrollOutput();
    }

    private void scrollOutput() {
        Platform.runLater(() -> outputScroll.setVvalue(1.0));
    }

    /** The exception's message, or its simple class name if the message is null. */
    private String errorMessage(Exception e) {
        return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
    }

    // Cartesian plane

    /**
     * Clears graphPane and draws: dashed grid every SCALE px, x and y axes through
     * the center, and every vector in plotted that is a 2D Vector in Interpreter.getMemory().
     * If a vector does not fit with SCALE px per unit, the whole plane zooms out
     * (planeScale) so every selected arrow stays visible.
     */
    private void drawPlane() {
        graphPane.getChildren().clear();

        double w = graphPane.getWidth();
        double h = graphPane.getHeight();
        if (w < 20 || h < 20) {
            return; 
        }
        double cx = w / 2.0;
        double cy = h / 2.0;

        // which vectors are to be draw (name -> 2D vector from memory), sorted by name
        List<String> names = new ArrayList<>(plotted);
        Collections.sort(names);
        Map<String, Vector> toDraw = new LinkedHashMap<>();
        double maxX = 0;
        double maxY = 0;
        for (String name : names) {
            Object value = Interpreter.getMemory().get(name);
            if (value instanceof Vector v && v.getDimension() == 2
                    && Double.isFinite(v.get(0)) && Double.isFinite(v.get(1))) {
                toDraw.put(name, v);
                maxX = Math.max(maxX, Math.abs(v.get(0)));
                maxY = Math.max(maxY, Math.abs(v.get(1)));
            }
        }

        double halfW = Math.max(w / 2.0 - 30, 10);
        double halfH = Math.max(h / 2.0 - 30, 10);
        planeScale = SCALE;
        if (maxX > 0) {
            planeScale = Math.min(planeScale, halfW / maxX);
        }
        if (maxY > 0) {
            planeScale = Math.min(planeScale, halfH / maxY);
        }

        // for rhe grid a line every `step` units, never closer than 12 px
        int[] nice = {1, 2, 5, 10, 20, 50, 100, 200, 500, 1000, 10000, 100000, 1000000};
        int step = nice[nice.length - 1];
        for (int n : nice) {
            if (n * planeScale >= 12) {
                step = n;
                break;
            }
        }
        double px = step * planeScale;
        int kMax = (int) Math.ceil(Math.max(cx, cy) / px);
        if (kMax <= 400) {
            for (int k = -kMax; k <= kMax; k++) {
                if (k == 0) {
                    continue;
                }
                double x = cx + k * px;
                double y = cy + k * px;
                if (x >= 0 && x <= w) {
                    graphPane.getChildren().add(gridLine(x, 0, x, h));
                }
                if (y >= 0 && y <= h) {
                    graphPane.getChildren().add(gridLine(0, y, w, y));
                }
            }
            if (step > 1) {
                // zoomed out: sense of scale given
                Text scaleNote = axisName("1 square = " + step + " units", 8, h - 8);
                scaleNote.setFill(Color.web("#555555"));
                graphPane.getChildren().add(scaleNote);
            }
        }

        // for the axes with arrow heads and the names x / y
        Line xAxis = new Line(0, cy, w, cy);
        Line yAxis = new Line(cx, 0, cx, h);
        xAxis.setStroke(Color.BLACK);
        yAxis.setStroke(Color.BLACK);
        xAxis.setStrokeWidth(1.5);
        yAxis.setStrokeWidth(1.5);
        Polygon xHead = new Polygon(w, cy, w - 9, cy - 4, w - 9, cy + 4);
        Polygon yHead = new Polygon(cx, 0, cx - 4, 9, cx + 4, 9);
        xHead.setFill(Color.BLACK);
        yHead.setFill(Color.BLACK);
        graphPane.getChildren().addAll(xAxis, yAxis, xHead, yHead,
                axisName("x", w - 16, cy + 20), axisName("y", cx - 16, 16));

        // for the selected vectors
        for (Map.Entry<String, Vector> e : toDraw.entrySet()) {
            drawVector(e.getKey(), e.getValue().get(0), e.getValue().get(1));
        }
    }
    
    private Line gridLine(double x1, double y1, double x2, double y2) {
        Line line = new Line(x1, y1, x2, y2);
        line.setStroke(Color.web("#B5B5B5"));
        line.setStrokeWidth(1);
        line.getStrokeDashArray().addAll(1.5, 2.5);
        return line;
    }
    
    private Text axisName(String text, double x, double y) {
        Text t = new Text(x, y, text);
        t.setFont(Font.font("System", FontWeight.NORMAL, 14));
        t.setFill(Color.BLACK);
        return t;
    }

    /**
     * Red arrow from the origin to (x, y) with the name next to the tip.
     * Pixel position: (centerX + x * planeScale, centerY - y * planeScale)
     */
    private void drawVector(String name, double x, double y) {
        double cx = graphPane.getWidth() / 2.0;
        double cy = graphPane.getHeight() / 2.0;
        double tipX = cx + x * planeScale;
        double tipY = cy - y * planeScale;      // screen y grows downward

        double dx = tipX - cx;
        double dy = tipY - cy;
        double len = Math.hypot(dx, dy);

        Text label = new Text(name);
        label.setFont(Font.font("System", FontWeight.BOLD, 14));
        label.setFill(ARROW_COLOR);

        if (len > 1) {
            Line shaft = new Line(cx, cy, tipX, tipY);
            shaft.setStroke(ARROW_COLOR);
            shaft.setStrokeWidth(2);

            // open arrow head ( > ), like in the mock-up
            double angle = Math.atan2(dy, dx);
            double head = Math.min(11, len * 0.5);
            double spread = 0.45;
            Polyline arrowHead = new Polyline(
                    tipX - head * Math.cos(angle - spread), tipY - head * Math.sin(angle - spread),
                    tipX, tipY,
                    tipX - head * Math.cos(angle + spread), tipY - head * Math.sin(angle + spread));
            arrowHead.setStroke(ARROW_COLOR);
            arrowHead.setStrokeWidth(2);
            arrowHead.setFill(null);

            // name just beyond the tip, away from the origin
            label.setX(tipX + dx / len * 12 - 4);
            label.setY(tipY + dy / len * 12 + 5);

            graphPane.getChildren().addAll(shaft, arrowHead, label);
        } else {
            // zero vector: no arrow, only the name next to the origin
            label.setX(cx + 6);
            label.setY(cy - 6);
            graphPane.getChildren().add(label);
        }
    }
}
