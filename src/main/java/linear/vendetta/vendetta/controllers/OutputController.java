/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 * Github: https://github.com/SirButter12/vendetta
 */
package linear.vendetta.vendetta.controllers;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import linear.vendetta.vendetta.model.Helpers;
import linear.vendetta.vendetta.model.linear_algebra.Matrix;
import linear.vendetta.vendetta.model.linear_algebra.SolutionVector;
import linear.vendetta.vendetta.model.linear_algebra.Vector;

/**
 *
 * @author Matthew Lincz
 */
public class OutputController {

    /** Output entries go here (inside outputScroll). */
    private final VBox outputBox;

    private final ScrollPane outputScroll;

    public OutputController(VBox outputBox, ScrollPane outputScroll) {
        this.outputBox = outputBox;
        this.outputScroll = outputScroll;
    }

    void clear() {
        outputBox.getChildren().clear();
    }

    // Output

    /**
     * Turns any API result into something the UI can show.
     * Matrix -> buildBracketed, Vector -> buildBracketed(Matrix.convertToMatrix(v)),
     * Double -> Label with Vector.formatNumber, anything else -> Label with toString().
     */
    Node toDisplay(Object result) {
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
    void addOutput(String command, Node result) {
        Label cmd = new Label(command);
        cmd.getStyleClass().add("output-command");
        result.getStyleClass().add("output-value");
        outputBox.getChildren().add(new VBox(2, cmd, result));
        scrollOutput();
    }

    /** Adds to outputBox: the command and below it "Error: message" ("output-error"). */
    void addError(String command, String message) {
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
    static String errorMessage(Exception e) {
        return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
    }

    // Shared with the cards built by InputController

    static Region bracket(String styleClass) {
        Region r = new Region();
        r.getStyleClass().add(styleClass);
        r.setMinWidth(8);
        r.setPrefWidth(8);
        return r;
    }
}