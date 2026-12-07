/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 * Github: https://github.com/SirButter12/vendetta
 */
package linear.vendetta.vendetta.controllers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Polyline;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import linear.vendetta.vendetta.model.dsl.Interpreter;
import linear.vendetta.vendetta.model.linear_algebra.Vector;

/**
 *
 * @author Matthew Lincz
 */
public class GraphController {

    /** Pixels per unit on the Cartesian plane (one grid square). */
    private static final int SCALE = 15;

    /** Color of the vector arrows and their names. */
    private static final Color ARROW_COLOR = Color.web("#E53935");

    /** Cartesian plane. Empty in the FXML, everything is drawn here by code. */
    private final Pane graphPane;

    /** Names of the vectors whose radio button is selected. */
    private final Set<String> plotted = new HashSet<>();

    /** Pixels per unit used by the last drawPlane() (shrinks if a vector is too big to fit). */
    private double planeScale = SCALE;

    public GraphController(Pane graphPane) {
        this.graphPane = graphPane;
    }

    void setup() {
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

    // Plotted vectors

    boolean isPlotted(String name) {
        return plotted.contains(name);
    }

    void setPlotted(String name, boolean isPlotted) {
        if (isPlotted) {
            plotted.add(name);
        } else {
            plotted.remove(name);
        }
    }

    void clearPlotted() {
        plotted.clear();
    }

    // Cartesian plane

    /**
     * Clears graphPane and draws: dashed grid every SCALE px, x and y axes through
     * the center, and every vector in plotted that is a 2D Vector in Interpreter.getMemory().
     * If a vector does not fit with SCALE px per unit, the whole plane zooms out
     * (planeScale) so every selected arrow stays visible.
     */
    void drawPlane() {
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

