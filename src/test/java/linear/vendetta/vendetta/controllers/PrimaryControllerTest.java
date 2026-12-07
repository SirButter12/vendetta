package linear.vendetta.vendetta.controllers;

import static linear.vendetta.vendetta.controllers.FxTestSupport.fx;
import static linear.vendetta.vendetta.controllers.FxTestSupport.waitForFx;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;

import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Line;
import javafx.scene.text.Text;
import linear.vendetta.vendetta.model.dsl.Interpreter;
import linear.vendetta.vendetta.model.linear_algebra.Matrix;
import linear.vendetta.vendetta.model.linear_algebra.Vector;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link PrimaryController}.
 *
 * Each test loads the real view/primary.fxml (so the FXML ↔ controller contract is tested too),
 * then drives the window the way a user would: typing in the Input line and pressing Enter,
 * clicking Compile / Clear, and using the menu items. The checks look at what ends up on
 * screen (cards, Output entries, the plane) and in the Interpreter's memory.
 *
 * @author Vendetta team
 */
class PrimaryControllerTest {

    private static final URL FXML = PrimaryControllerTest.class
            .getResource("/linear/vendetta/vendetta/view/primary.fxml");

    private Parent root;
    private MenuBar menuBar;
    private VBox matricesBox;
    private VBox vectorsBox;
    private VBox commandsBox;
    private VBox outputBox;
    private Pane graphPane;
    private Button compileButton;
    private Button clearButton;

    @BeforeAll
    static void startJavaFx() {
        FxTestSupport.startToolkit();
    }

    @BeforeEach
    void loadWindow() {
        assertNotNull(FXML, "view/primary.fxml was not found in the resources");
        fx(() -> {
            Interpreter.resetMemory();
            FXMLLoader loader = new FXMLLoader(FXML);
            try {
                root = loader.load();
            } catch (java.io.IOException e) {
                throw new RuntimeException(e);
            }
            // a real size, so the plane is laid out and drawn
            new Scene(root, 1030, 580);
            root.applyCss();
            root.layout();

            matricesBox = (VBox) loader.getNamespace().get("matricesBox");
            vectorsBox = (VBox) loader.getNamespace().get("vectorsBox");
            commandsBox = (VBox) loader.getNamespace().get("commandsBox");
            outputBox = (VBox) loader.getNamespace().get("outputBox");
            graphPane = (Pane) loader.getNamespace().get("graphPane");
            compileButton = (Button) loader.getNamespace().get("compileButton");
            clearButton = (Button) loader.getNamespace().get("clearButton");
            menuBar = (MenuBar) root.lookup(".menu-bar");
            assertInstanceOf(PrimaryController.class, loader.getController());
        });
        waitForFx();
    }

    // ------------------------------------------------------------------ helpers

    private TextField currentLine() {
        List<javafx.scene.Node> lines = commandsBox.getChildren();
        return (TextField) lines.get(lines.size() - 1);
    }

    /** Types the text in the active Input line and presses Enter. */
    private void enter(String text) {
        fx(() -> {
            TextField line = currentLine();
            line.setText(text);
            line.fireEvent(new ActionEvent());
        });
        waitForFx();
    }

    /** Types the text in the active Input line without pressing Enter. */
    private void type(String text) {
        fx(() -> currentLine().setText(text));
    }

    private void compile() {
        fx(() -> compileButton.fire());
        waitForFx();
    }

    private void clear() {
        fx(() -> clearButton.fire());
        waitForFx();
    }

    private HBox card(VBox box, int index) {
        return (HBox) box.getChildren().get(index);
    }

    private String cardName(HBox card) {
        return ((Label) card.getChildren().get(0)).getText();
    }

    /** Cell TextFields of a card, row by row. */
    private List<TextField> cells(HBox card) {
        GridPane grid = (GridPane) card.getChildren().get(2);
        List<TextField> cells = new ArrayList<>();
        for (javafx.scene.Node n : grid.getChildren()) {
            cells.add((TextField) n);
        }
        return cells;
    }

    private RadioButton radioOf(HBox card) {
        for (javafx.scene.Node n : card.getChildren()) {
            if (n instanceof RadioButton r) {
                return r;
            }
        }
        return null;
    }

    private VBox outputEntry(int index) {
        return (VBox) outputBox.getChildren().get(index);
    }

    private String outputCommand(int index) {
        return ((Label) outputEntry(index).getChildren().get(0)).getText();
    }

    private javafx.scene.Node outputValue(int index) {
        return outputEntry(index).getChildren().get(1);
    }

    /** Every Label text inside a node, in order. */
    private static List<String> labelTexts(javafx.scene.Node node) {
        List<String> texts = new ArrayList<>();
        if (node instanceof Label l) {
            texts.add(l.getText());
        }
        if (node instanceof Parent p) {
            for (javafx.scene.Node child : p.getChildrenUnmodifiable()) {
                texts.addAll(labelTexts(child));
            }
        }
        return texts;
    }

    private MenuItem menuItemWithData(String userData) {
        for (Menu menu : menuBar.getMenus()) {
            MenuItem found = findItem(menu.getItems(), userData);
            if (found != null) {
                return found;
            }
        }
        throw new AssertionError("No menu item with userData \"" + userData + "\"");
    }

    private MenuItem findItem(List<MenuItem> items, String userData) {
        for (MenuItem item : items) {
            if (userData.equals(item.getUserData())) {
                return item;
            }
            if (item instanceof Menu sub) {
                MenuItem found = findItem(sub.getItems(), userData);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private List<String> plotTexts() {
        List<String> texts = new ArrayList<>();
        for (javafx.scene.Node n : graphPane.getChildren()) {
            if (n instanceof Text t) {
                texts.add(t.getText());
            }
        }
        return texts;
    }

    // ------------------------------------------------------------------ tests

    @Nested
    @DisplayName("initialize()")
    class Initialize {

        @Test
        @DisplayName("starts with one empty, editable Input line and nothing else")
        void startsWithOneEmptyLine() {
            fx(() -> {
                assertEquals(1, commandsBox.getChildren().size());
                assertTrue(currentLine().isEditable());
                assertEquals("", currentLine().getText());
                assertTrue(matricesBox.getChildren().isEmpty());
                assertTrue(vectorsBox.getChildren().isEmpty());
                assertTrue(outputBox.getChildren().isEmpty());
            });
        }

        @Test
        @DisplayName("draws the empty Cartesian plane (axes and their names)")
        void drawsEmptyPlane() {
            fx(() -> {
                assertTrue(graphPane.getChildren().stream().anyMatch(n -> n instanceof Line));
                assertTrue(plotTexts().contains("x"));
                assertTrue(plotTexts().contains("y"));
            });
        }
    }

    @Nested
    @DisplayName("Enter on an Input line")
    class EnterLine {

        @Test
        @DisplayName("a constructor creates an editable, zero-filled matrix card")
        void constructorCreatesEditableMatrixCard() {
            enter("A = Matrix(2, 3)");
            fx(() -> {
                assertEquals(1, matricesBox.getChildren().size());
                HBox card = card(matricesBox, 0);
                assertEquals("A =", cardName(card));
                List<TextField> cells = cells(card);
                assertEquals(6, cells.size());
                for (TextField cell : cells) {
                    assertEquals("0", cell.getText());
                    assertTrue(cell.isEditable());
                    assertTrue(cell.getStyleClass().contains("cell-field"));
                }
            });
        }

        @Test
        @DisplayName("an accepted line is locked and a new empty line is added")
        void acceptedLineIsLockedAndNewLineAdded() {
            enter("A = Matrix(2, 2)");
            fx(() -> {
                assertEquals(2, commandsBox.getChildren().size());
                TextField first = (TextField) commandsBox.getChildren().get(0);
                assertFalse(first.isEditable());
                assertEquals("A = Matrix(2, 2)", first.getText());
                assertTrue(currentLine().isEditable());
                assertEquals("", currentLine().getText());
            });
        }

        @Test
        @DisplayName("NAME = [...] creates a read-only card with its values")
        void directAssignmentCreatesReadOnlyCard() {
            enter("M = [[1, 2], [3, 4]]");
            fx(() -> {
                HBox card = card(matricesBox, 0);
                assertEquals("M =", cardName(card));
                List<String> values = new ArrayList<>();
                for (TextField cell : cells(card)) {
                    values.add(cell.getText());
                    assertFalse(cell.isEditable());
                    assertTrue(cell.getStyleClass().contains("cell-readonly"));
                }
                assertEquals(List.of("1", "2", "3", "4"), values);
            });
        }

        @Test
        @DisplayName("only 2D vectors get a radio button to plot them")
        void onlyTwoDimensionalVectorsGetRadio() {
            enter("v = [3, 4]");
            enter("w = Vector(3)");
            fx(() -> {
                assertEquals(2, vectorsBox.getChildren().size());
                assertNotNull(radioOf(card(vectorsBox, 0)), "2D vector should have a radio");
                assertEquals(null, radioOf(card(vectorsBox, 1)), "3D vector should not have a radio");
            });
        }

        @Test
        @DisplayName("redefining a name replaces its card (matrix -> vector)")
        void redefinitionReplacesCard() {
            enter("A = [[1, 2], [3, 4]]");
            enter("A = [5, 6]");
            fx(() -> {
                assertTrue(matricesBox.getChildren().isEmpty());
                assertEquals(1, vectorsBox.getChildren().size());
                assertEquals("A =", cardName(card(vectorsBox, 0)));
            });
        }

        @Test
        @DisplayName("an invalid line is marked, stays editable and the error goes to Output")
        void invalidLineIsMarked() {
            enter("A = [1, 2");
            fx(() -> {
                assertEquals(1, commandsBox.getChildren().size());
                TextField line = currentLine();
                assertTrue(line.isEditable());
                assertTrue(line.getStyleClass().contains("field-error"));
                assertEquals(1, outputBox.getChildren().size());
                assertEquals("A = [1, 2", outputCommand(0));
                assertTrue(((Label) outputValue(0)).getText().startsWith("Error: "));
            });
        }

        @Test
        @DisplayName("fixing an invalid line removes the error mark")
        void fixingLineRemovesErrorMark() {
            enter("A = [1, 2");
            fx(() -> {
                TextField line = currentLine();
                line.setText("A = [1, 2]");
                line.fireEvent(new ActionEvent());
                assertFalse(line.getStyleClass().contains("field-error"));
                assertFalse(line.isEditable());
            });
        }

        @Test
        @DisplayName("an empty line is ignored")
        void emptyLineIsIgnored() {
            enter("   ");
            fx(() -> {
                assertEquals(1, commandsBox.getChildren().size());
                assertTrue(outputBox.getChildren().isEmpty());
            });
        }
    }

    @Nested
    @DisplayName("Compile")
    class Compile {

        @Test
        @DisplayName("runs every command and shows its result")
        void runsCommands() {
            enter("A = [[1, 2], [3, 4]]");
            enter("det(A)");
            compile();
            fx(() -> {
                assertEquals(2, outputBox.getChildren().size());
                assertEquals("A = [[1, 2], [3, 4]]", outputCommand(0));
                assertEquals(List.of("1", "2", "3", "4"), labelTexts(outputValue(0)));
                assertEquals("det(A)", outputCommand(1));
                assertEquals("-2", ((Label) outputValue(1)).getText());
            });
        }

        @Test
        @DisplayName("accepts the pending line before compiling")
        void acceptsPendingLine() {
            type("2 + 2");
            compile();
            fx(() -> {
                assertEquals(2, commandsBox.getChildren().size());
                assertFalse(((TextField) commandsBox.getChildren().get(0)).isEditable());
                assertEquals(1, outputBox.getChildren().size());
                assertEquals("4", ((Label) outputValue(0)).getText());
            });
        }

        @Test
        @DisplayName("does not compile if the pending line is invalid")
        void stopsOnInvalidPendingLine() {
            enter("x = 1 + 1");
            type("B = [1, 2");
            compile();
            fx(() -> {
                assertEquals(1, outputBox.getChildren().size());
                assertTrue(((Label) outputValue(0)).getText().startsWith("Error: "));
                assertFalse(Interpreter.getMemory().containsKey("x"), "nothing should have run");
            });
        }

        @Test
        @DisplayName("uses the values typed by hand in the cards")
        void usesHandTypedValues() {
            enter("A = Matrix(2, 2)");
            fx(() -> {
                List<TextField> cells = cells(card(matricesBox, 0));
                cells.get(0).setText("1");
                cells.get(1).setText("2");
                cells.get(2).setText("3");
                cells.get(3).setText("2 * 2");
            });
            enter("det(A)");
            compile();
            fx(() -> {
                assertEquals("A = Matrix(2, 2)", outputCommand(0));
                assertEquals(List.of("1", "2", "3", "4"), labelTexts(outputValue(0)));
                assertEquals("-2", ((Label) outputValue(1)).getText());
                Matrix a = (Matrix) Interpreter.getMemory().get("A");
                assertEquals(4.0, a.get(1, 1), 1e-9);
            });
        }

        @Test
        @DisplayName("an invalid cell stops the compile, marks the cell and says where it is")
        void invalidCellStopsCompile() {
            enter("v = Vector(2)");
            fx(() -> cells(card(vectorsBox, 0)).get(1).setText("abc"));
            compile();
            fx(() -> {
                assertEquals(1, outputBox.getChildren().size());
                assertEquals("Compile", outputCommand(0));
                String error = ((Label) outputValue(0)).getText();
                assertTrue(error.contains("v (component 2)"), error);
                assertTrue(cells(card(vectorsBox, 0)).get(1).getStyleClass().contains("field-error"));
            });
        }

        @Test
        @DisplayName("an error in one command does not stop the others")
        void errorDoesNotStopOthers() {
            enter("det(Z)");
            enter("1 + 1");
            compile();
            fx(() -> {
                assertEquals(2, outputBox.getChildren().size());
                assertTrue(((Label) outputValue(0)).getText().startsWith("Error: "));
                assertEquals("2", ((Label) outputValue(1)).getText());
            });
        }

        @Test
        @DisplayName("compiling twice does not duplicate the Output")
        void compilingTwiceClearsOutput() {
            enter("1 + 1");
            compile();
            compile();
            fx(() -> assertEquals(1, outputBox.getChildren().size()));
        }

        @Test
        @DisplayName("a computed matrix/vector gets a read-only card")
        void computedResultGetsCard() {
            enter("A = [[1, 2], [3, 4]]");
            enter("B = trans(A)");
            compile();
            fx(() -> {
                assertEquals(2, matricesBox.getChildren().size());
                HBox b = card(matricesBox, 1);
                assertEquals("B =", cardName(b));
                List<String> values = new ArrayList<>();
                for (TextField cell : cells(b)) {
                    values.add(cell.getText());
                }
                assertEquals(List.of("1", "3", "2", "4"), values);
            });
        }

        @Test
        @DisplayName("gaussJordan shows the row operations and the solution")
        void gaussJordanShowsSteps() {
            enter("A = [[2, 1], [1, 3]]");
            enter("b = [3, 5]");
            enter("gaussJordan(A, b)");
            compile();
            fx(() -> {
                List<String> texts = labelTexts(outputValue(2));
                assertTrue(texts.stream().anyMatch(t -> t.contains("→")), "steps use the arrow " + texts);
                assertTrue(texts.stream().noneMatch(t -> t.contains("R_")), "rows numbered from 1 " + texts);
                assertTrue(texts.containsAll(List.of("x", "y", "=", "0.8", "1.4")), texts.toString());
            });
        }
    }

    @Nested
    @DisplayName("Clear")
    class Clear {

        @Test
        @DisplayName("resets the memory, the cards, the lines and the Output")
        void resetsEverything() {
            enter("A = [[1, 2], [3, 4]]");
            enter("v = [1, 2]");
            compile();
            clear();
            fx(() -> {
                assertFalse(Interpreter.getMemory().containsKey("A"));
                assertFalse(Interpreter.getMemory().containsKey("v"));
                assertTrue(matricesBox.getChildren().isEmpty());
                assertTrue(vectorsBox.getChildren().isEmpty());
                assertTrue(outputBox.getChildren().isEmpty());
                assertEquals(1, commandsBox.getChildren().size());
                assertTrue(currentLine().isEditable());
            });
        }

        @Test
        @DisplayName("removes the plotted vectors from the plane")
        void removesPlottedVectors() {
            enter("v = [3, 4]");
            compile();
            fx(() -> radioOf(card(vectorsBox, 0)).fire());
            clear();
            fx(() -> assertFalse(plotTexts().contains("v")));
        }
    }

    @Nested
    @DisplayName("Menu items")
    class Menus {

        @Test
        @DisplayName("Insert line replaces NAME with the first free letter")
        void insertLineUsesFreeName() {
            enter("A = [1, 2]");
            fx(() -> {
                menuItemWithData("NAME = Matrix(2, 2)").fire();
                assertEquals("B = Matrix(2, 2)", currentLine().getText());
                assertEquals("B = Matrix(2, 2)".length(), currentLine().getCaretPosition());
            });
        }

        @Test
        @DisplayName("Insert types at the caret and puts the caret where '|' was")
        void insertTypesAtCaret() {
            fx(() -> {
                TextField line = currentLine();
                line.setText("2 * ");
                line.positionCaret(4);
                menuItemWithData("det(|)").fire();
                assertEquals("2 * det()", line.getText());
                assertEquals(8, line.getCaretPosition());
            });
        }

        @Test
        @DisplayName("Insert without '|' leaves the caret after the inserted text")
        void insertWithoutMarker() {
            fx(() -> {
                TextField line = currentLine();
                line.setText("A");
                line.positionCaret(1);
                menuItemWithData(" + ").fire();
                assertEquals("A + ", line.getText());
                assertEquals(4, line.getCaretPosition());
            });
        }

        @Test
        @DisplayName("Run menu: Compile and Clear call the same handlers as the buttons")
        void runMenuItems() {
            enter("1 + 1");
            fx(() -> {
                MenuItem compileItem = null;
                MenuItem clearItem = null;
                for (Menu menu : menuBar.getMenus()) {
                    for (MenuItem item : menu.getItems()) {
                        if ("Compile".equals(item.getText())) {
                            compileItem = item;
                        } else if ("Clear all".equals(item.getText())) {
                            clearItem = item;
                        }
                    }
                }
                assertNotNull(compileItem);
                assertNotNull(clearItem);
                compileItem.fire();
                assertEquals(1, outputBox.getChildren().size());
                clearItem.fire();
                assertTrue(outputBox.getChildren().isEmpty());
            });
        }
    }

    @Nested
    @DisplayName("Cartesian plane")
    class Plane {

        @Test
        @DisplayName("selecting a 2D vector's radio draws it, unselecting removes it")
        void radioTogglesVector() {
            enter("v = [3, 4]");
            compile();
            fx(() -> {
                RadioButton radio = radioOf(card(vectorsBox, 0));
                assertFalse(plotTexts().contains("v"));
                radio.fire();
                assertTrue(radio.isSelected());
                assertTrue(plotTexts().contains("v"), "the vector's name is drawn next to its tip");
                radio.fire();
                assertFalse(plotTexts().contains("v"));
            });
        }

        @Test
        @DisplayName("several vectors can be plotted at the same time")
        void severalVectors() {
            enter("u = [1, 0]");
            enter("v = [0, 1]");
            compile();
            fx(() -> {
                radioOf(card(vectorsBox, 0)).fire();
                radioOf(card(vectorsBox, 1)).fire();
                assertTrue(plotTexts().containsAll(List.of("u", "v")));
            });
        }

        @Test
        @DisplayName("a huge vector zooms the plane out instead of leaving the screen")
        void hugeVectorZoomsOut() {
            enter("v = [1000, 1000]");
            compile();
            fx(() -> {
                radioOf(card(vectorsBox, 0)).fire();
                assertTrue(plotTexts().stream().anyMatch(t -> t.startsWith("1 square = ")), plotTexts().toString());
            });
        }

        @Test
        @DisplayName("a vector that becomes 3D is no longer plotted")
        void vectorBecoming3DIsUnplotted() {
            enter("v = [3, 4]");
            compile();
            fx(() -> radioOf(card(vectorsBox, 0)).fire());
            enter("v = [1, 2, 3]");
            compile();
            fx(() -> {
                assertFalse(plotTexts().contains("v"));
                assertInstanceOf(Vector.class, Interpreter.getMemory().get("v"));
            });
        }
    }
}
