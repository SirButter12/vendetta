package linear.vendetta.vendetta.controllers;

import static linear.vendetta.vendetta.controllers.FxTestSupport.fx;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import linear.vendetta.vendetta.model.dsl.Interpreter;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Unit tests for the text helpers of {@link InputController} that PrimaryController relies on.
 *
 * @author Vendetta team
 */
class InputControllerTest {

    private InputController input;

    @BeforeAll
    static void startJavaFx() {
        FxTestSupport.startToolkit();
    }

    @BeforeEach
    void setUp() {
        fx(() -> {
            Interpreter.resetMemory();
            OutputController output = new OutputController(new VBox(), new ScrollPane());
            GraphController graph = new GraphController(new Pane());
            input = new InputController(new VBox(), new VBox(), new VBox(), new ScrollPane(), output, graph);
            input.addInputLine();
        });
    }

    @Test
    void extractNameReturnsTrimmedName() {
        assertEquals("A", input.extractName("A = [1, 2]"));
        assertEquals("M2", input.extractName("  M2   =Matrix(2, 2)"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"det(A)", "2A = [1]", " = [1]", "A B = [1]", "_x = 3"})
    void extractNameReturnsNullWhenThereIsNoValidName(String command) {
        assertNull(input.extractName(command));
    }

    @ParameterizedTest
    @ValueSource(strings = {"A = Matrix(2, 2)", "v=Vector(3)", "  M2 = Matrix (3, 1)"})
    void isConstructorAcceptsDeclarations(String command) {
        assertTrue(input.isConstructor(command));
    }

    @ParameterizedTest
    @ValueSource(strings = {"A = [1, 2]", "det(A)", "Matrix(2, 2)", "A = inv(Matrix)"})
    void isConstructorRejectsOtherCommands(String command) {
        assertFalse(input.isConstructor(command));
    }

    @Test
    void nextFreeNameSkipsNamesInMemoryAndInCommands() {
        fx(() -> {
            assertEquals("A", input.nextFreeName());
            Interpreter.assignToMemory("A", 1.0);
            assertEquals("B", input.nextFreeName());
            input.getCurrentLine().setText("B = Matrix(2, 2)");
            assertTrue(input.onEnter(input.getCurrentLine()));
            assertEquals("C", input.nextFreeName());
        });
    }
}
