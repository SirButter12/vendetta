package linear.vendetta.vendetta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import linear.vendetta.vendetta.api.dsl.Interpreter;
import linear.vendetta.vendetta.api.linear_algebra.Matrix;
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

    // Sub-controllers (created in initialize, once the @FXML fields are filled)

    private InputController input;

    private GraphController graph;

    private OutputController output;

    // FXML entry points

    /**
     * Called automatically by FXMLLoader after the @FXML fields are filled.
     * The name must be exactly "initialize".
     */
    @FXML
    public void initialize() {
        output = new OutputController(outputBox, outputScroll);
        graph = new GraphController(graphPane);
        input = new InputController(matricesBox, vectorsBox, commandsBox, inputScroll, output, graph);

        input.addInputLine();
        graph.setup();
    }

    /** Clear button (onAction="#onClear"). Resets everything. */
    @FXML
    private void onClear() {
        Interpreter.resetMemory();
        input.reset();
        graph.clearPlotted();
        output.clear();
        graph.drawPlane();
    }

    /** Compile button (onAction="#onCompile"). */
    @FXML
    private void onCompile() {
        // 1. pending line
        if (!input.getCurrentLine().getText().trim().isEmpty()) {
            if (!input.onEnter(input.getCurrentLine())) {
                return;
            }
            input.getCurrentLine().setEditable(false);
            input.addInputLine();
        }

        // 2. clear output
        output.clear();

        // 3. read the hand-typed values
        Map<String, Object> manualValues;
        try {
            manualValues = input.readManualValues();
        } catch (Exception e) {
            output.addError("Compile", OutputController.errorMessage(e));
            return;
        }

        // 4. load them into memory (declarations only)
        List<String> declarations = new ArrayList<>();
        for (String command : input.getCommands()) {
            if (input.isConstructor(command) && input.getManualNames().contains(input.extractName(command))) {
                declarations.add(command);
            }
        }
        try {
            Interpreter.interprete(declarations, manualValues);
        } catch (Exception e) {
            output.addError("Compile", OutputController.errorMessage(e));
            return;
        }

        // 5. run the commands one at a time
        for (String command : input.getCommands()) {
            String name = input.extractName(command);

            if (input.isConstructor(command)) {
                if (input.getManualNames().contains(name)) {
                    output.addOutput(command, output.toDisplay(manualValues.get(name)));
                }
                continue;   // a declaration that was later overwritten by "NAME = [...]"
            }

            try {
                Object result = Interpreter.interprete(List.of(command)).get(0).getResult();
                output.addOutput(command, output.toDisplay(result));
                if (name != null && !input.getManualNames().contains(name)
                        && (result instanceof Matrix || result instanceof Vector)) {
                    input.showCard(name, result, false);
                }
            } catch (Exception e) {
                output.addError(command, OutputController.errorMessage(e));
            }
        }

        // 6. plane
        graph.drawPlane();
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
        int pos = input.getCurrentLine().getCaretPosition();
        input.getCurrentLine().insertText(pos, text);
        input.getCurrentLine().requestFocus();
        input.getCurrentLine().positionCaret(caret >= 0 ? pos + caret : pos + text.length());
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
        String text = snippet.replace("NAME", input.nextFreeName());
        input.getCurrentLine().setText(text);
        input.getCurrentLine().requestFocus();
        input.getCurrentLine().positionCaret(text.length());
    }

    /** The userData of the MenuItem that fired the event, or null. */
    private String snippetOf(ActionEvent event) {
        if (event.getSource() instanceof MenuItem item && item.getUserData() != null) {
            return item.getUserData().toString();
        }
        return null;
    }
}
