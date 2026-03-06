package com.springevo.ui.components;

import com.springevo.model.*;
import com.springevo.physics.*;
import com.springevo.ui.util.UIConstants;
import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

public class HallOfFameCanvas extends Pane {

    private static class Cell {
        HallOfFame.Entry entry;
        Creature         creature;
        PhysicsWorld     world;
        double           simTime  = 0;
        double           accum    = 0;
        double           startX   = 0;
        double           camSmooth = 0;
        final Deque<double[]> trail = new ArrayDeque<>();  // [x,y,speed]
        static final int TRAIL_MAX = 200;
        static final double SIM_CYCLE = 14.0;
    }

    private final List<Cell>     cells     = new ArrayList<>();
    private final PhysicsConfig  physics;
    private final CreatureFactory factory;
    private Terrain              terrain   = Terrain.flat();

    private final AtomicReference<HallOfFame> pendingHof = new AtomicReference<>();
    private HallOfFame currentHof = null;

    private volatile double timeScale = 0.30;
    private static final double SCALE = 220.0;

    private final Canvas        canvas;
    private AnimationTimer      timer;
    private long                lastNanos = -1;

    public HallOfFameCanvas(PhysicsConfig physics) {
        this.physics = physics;
        this.factory = new CreatureFactory(physics);

        canvas = new Canvas(1000, 600);
        getChildren().add(canvas);
        setStyle("-fx-background-color:" + UIConstants.BG_DARK + ";");
        widthProperty() .addListener((o,ov,nv) -> canvas.setWidth(nv.doubleValue()));
        heightProperty().addListener((o,ov,nv) -> canvas.setHeight(nv.doubleValue()));

        startTimer();
    }

    public void refresh(HallOfFame hof) { pendingHof.set(hof); }
    public void setTerrain(Terrain t)   { this.terrain = (t!=null)?t:Terrain.flat(); rebuild(); }
    public void setTimeScale(double s)  { this.timeScale = Math.max(0.05, Math.min(4.0, s)); }

    private void startTimer() {
        timer = new AnimationTimer() {
            @Override public void handle(long nowNanos) {
                if (lastNanos < 0) { lastNanos = nowNanos; return; }
                double dt = Math.min((nowNanos - lastNanos) / 1e9, 0.12);
                lastNanos = nowNanos;

                HallOfFame pending = pendingHof.getAndSet(null);
                if (pending != null && pending != currentHof) {
                    currentHof = pending;
                    rebuild();
                }

                double physDt = physics.getTimeStep();
                for (Cell cell : cells) {
                    if (cell.creature == null) continue;
                    cell.accum += dt * timeScale;
                    int steps = 0;
                    while (cell.accum >= physDt && steps < 25) {
                        cell.world.step(cell.creature, cell.simTime);
                        cell.simTime += physDt;
                        cell.accum   -= physDt;
                        steps++;
                    }

                    double cx = cell.creature.computeCenterX();
                    double cy = cell.creature.computeCenterY();
                    double speed = steps > 0 ? Math.abs(cx - cell.camSmooth) / (physDt * steps + 1e-9) : 0;
                    if (cell.trail.size() >= Cell.TRAIL_MAX) cell.trail.pollFirst();
                    cell.trail.addLast(new double[]{cx, cy, speed});
                    cell.camSmooth += (cx - cell.camSmooth) * 0.05;

                    if (cell.simTime >= Cell.SIM_CYCLE) resetCell(cell);
                }

                draw();
            }
        };
        timer.start();
    }

    private void rebuild() {
        cells.clear();
        if (currentHof == null) return;
        List<HallOfFame.Entry> entries = currentHof.snapshot();
        for (HallOfFame.Entry e : entries) {
            Cell cell = new Cell();
            cell.entry = e;
            PhysicsWorld w = new PhysicsWorld(physics);
            w.setTerrain(terrain);
            cell.world = w;
            resetCell(cell);
            cells.add(cell);
        }
    }

    private void resetCell(Cell cell) {
        cell.trail.clear(); cell.simTime = 0; cell.accum = 0;
        cell.creature = factory.createWithTopology(cell.entry.genome, cell.entry.generation,
                                                   cell.entry.topology, 0.0);
        cell.startX    = cell.creature.computeCenterX();
        cell.camSmooth = cell.startX;
    }

    private void draw() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double W = canvas.getWidth(), H = canvas.getHeight();
        if (W < 10 || H < 10) return;

        gc.setFill(Color.web(UIConstants.BG_DARK));
        gc.fillRect(0, 0, W, H);

        if (cells.isEmpty()) {
            drawEmpty(gc, W, H);
            return;
        }

        int n = cells.size();

        if (n == 1) {
            drawCell(gc, cells.get(0), 0, 0, W, H, true);
        } else {
            double mainW = W * 0.45;
            drawCell(gc, cells.get(0), 0, 0, mainW, H, true);

            gc.setStroke(Color.web(UIConstants.BORDER));
            gc.setLineWidth(1.5);
            gc.strokeLine(mainW, 0, mainW, H);

            int rest  = n - 1;
            int cols  = rest <= 2 ? 1 : 2;
            int rows  = (int)Math.ceil((double)rest / cols);
            double cW = (W - mainW) / cols;
            double cH = H / rows;

            for (int i = 0; i < rest; i++) {
                int col = i % cols, row = i / cols;
                double x0 = mainW + col * cW, y0 = row * cH;
                drawCell(gc, cells.get(i+1), x0, y0, cW, cH, false);
            }
        }
    }

    private void drawCell(GraphicsContext gc, Cell cell,
                          double x0, double y0, double cW, double cH, boolean big) {
        HallOfFame.Entry e = cell.entry;
        Color specColor = Color.web(e.color);

        gc.setFill(Color.web("#050c14"));
        gc.fillRect(x0+1, y0+1, cW-2, cH-2);

        if (big) {
            for (int g = 3; g >= 1; g--) {
                gc.setStroke(specColor.deriveColor(0,1,1, 0.15/g));
                gc.setLineWidth(g * 2.5);
                gc.strokeRect(x0+1, y0+1, cW-2, cH-2);
            }
        }
        gc.setStroke(specColor.deriveColor(0,1,1, big ? 0.9 : 0.5));
        gc.setLineWidth(big ? 2.0 : 1.2);
        gc.strokeRect(x0+1, y0+1, cW-2, cH-2);

        double groundScreenY = y0 + cH * 0.82;
        drawCellTerrain(gc, cell, x0, y0, cW, cH, groundScreenY, specColor);

        drawCellTrail(gc, cell, x0, cW, groundScreenY);

        if (cell.creature != null) {
            drawCellCreature(gc, cell, x0, cW, groundScreenY, specColor);
        }

        drawCellHeader(gc, cell, e, x0, y0, cW, cH, big, specColor);
    }

    private void drawCellTerrain(GraphicsContext gc, Cell cell,
                                  double x0, double y0, double cW, double cH,
                                  double groundScreenY, Color spec) {
        if (!terrain.isFlat()) {
            double xLeft  = cellWorldX(0, cell, x0, cW);
            double xRight = cellWorldX(cW, cell, x0, cW);
            double[][] profile = terrain.getProfile(xLeft - 0.1, xRight + 0.1);

            gc.setFill(Color.web("#04080f"));
            gc.beginPath();
            gc.moveTo(x0, y0 + cH);
            for (double[] pt : profile) {
                gc.lineTo(cwToSx(pt[0], cell, x0, cW), groundScreenY - pt[1]*SCALE);
            }
            gc.lineTo(x0+cW, y0+cH); gc.closePath(); gc.fill();

            gc.setStroke(spec.deriveColor(0,1,1,0.4)); gc.setLineWidth(1.5);
            for (int i = 1; i < profile.length; i++) {
                gc.strokeLine(
                    cwToSx(profile[i-1][0], cell, x0, cW), groundScreenY - profile[i-1][1]*SCALE,
                    cwToSx(profile[i  ][0], cell, x0, cW), groundScreenY - profile[i  ][1]*SCALE);
            }
        } else {
            gc.setFill(Color.web("#04090f"));
            gc.fillRect(x0+2, groundScreenY, cW-4, y0+cH - groundScreenY);
            gc.setStroke(spec.deriveColor(0,1,1,0.4));
            gc.setLineWidth(1.5);
            gc.strokeLine(x0+2, groundScreenY, x0+cW-2, groundScreenY);
        }
    }

    private void drawCellTrail(GraphicsContext gc, Cell cell, double x0, double cW, double groundY) {
        double[][] pts = cell.trail.toArray(new double[0][]);
        if (pts.length < 2) return;
        double maxSpd = 0.01;
        for (double[] p : pts) maxSpd = Math.max(maxSpd, p[2]);
        gc.setLineWidth(1.8);
        for (int i = 1; i < pts.length; i++) {
            double a = 0.15 + 0.55 * i / pts.length;
            double n = Math.min(1, pts[i][2] / maxSpd);
            gc.setStroke(speedColor(n, a));
            gc.strokeLine(
                cwToSx(pts[i-1][0], cell, x0, cW), groundY - pts[i-1][1]*SCALE,
                cwToSx(pts[i  ][0], cell, x0, cW), groundY - pts[i  ][1]*SCALE);
        }
    }

    private void drawCellCreature(GraphicsContext gc, Cell cell, double x0, double cW,
                                   double groundY, Color spec) {
        Mass[] masses = cell.creature.masses;
        for (Spring s : cell.creature.springs) {
            Mass a = masses[s.indexA], b = masses[s.indexB];
            Color c = s.activation > 0
                ? spec.interpolate(Color.web("#0044ff"), s.activation)
                : spec.interpolate(Color.web("#ff2244"), -s.activation);
            gc.setStroke(c.deriveColor(0,1,0.9,0.9));
            gc.setLineWidth(1.4 + Math.abs(s.activation)*1.8);
            gc.strokeLine(cwToSx(a.x, cell, x0, cW), groundY - a.y*SCALE,
                          cwToSx(b.x, cell, x0, cW), groundY - b.y*SCALE);
        }
        for (Mass m : masses) {
            double sx = cwToSx(m.x, cell, x0, cW);
            double sy = groundY - m.y * SCALE;
            double r  = 5.0;
            Color mc = m.onGround ? Color.web("#ffb700") : spec;
            gc.setFill(mc.deriveColor(0,1,1,0.15)); gc.fillOval(sx-r*2, sy-r*2, r*4, r*4);
            gc.setFill(mc.deriveColor(0,1,1,0.88)); gc.fillOval(sx-r, sy-r, r*2, r*2);
            gc.setStroke(mc); gc.setLineWidth(1.2); gc.strokeOval(sx-r, sy-r, r*2, r*2);
        }
    }

    private void drawCellHeader(GraphicsContext gc, Cell cell, HallOfFame.Entry e,
                                 double x0, double y0, double cW, double cH,
                                 boolean big, Color spec) {
        double dist = cell.creature != null
            ? cell.creature.computeCenterX() - cell.startX : 0;

        String rank = switch(cells.indexOf(cell)) {
            case 0 -> "🥇"; case 1 -> "🥈"; case 2 -> "🥉";
            default -> "#" + (cells.indexOf(cell)+1);
        };

        if (big) {
            gc.setFont(Font.font("Courier New", FontWeight.BOLD, 22));
            gc.setFill(Color.web("#ffd700"));
            gc.fillText(rank + "  " + e.label, x0+10, y0+30);

            gc.setFont(Font.font("Courier New", 13));
            gc.setFill(spec);
            gc.fillText(e.topology.getName(), x0+10, y0+50);

            gc.setFont(Font.font("Courier New", FontWeight.BOLD, 18));
            gc.setFill(Color.web(UIConstants.ACCENT_CYAN));
            gc.fillText(String.format("%.3f m", e.fitness), x0+10, y0+74);

            gc.setFont(Font.font("Courier New", 11));
            gc.setFill(Color.web(UIConstants.TEXT_MUTED));
            gc.fillText(String.format("Simulation : %.2fm", dist), x0+10, y0+92);
        } else {
            gc.setFont(Font.font("Courier New", FontWeight.BOLD, 12));
            gc.setFill(Color.web("#ffd700"));
            gc.fillText(rank + " " + e.label, x0+6, y0+16);
            gc.setFont(Font.font("Courier New", 10));
            gc.setFill(spec);
            gc.fillText(e.topology.getName(), x0+6, y0+28);
            gc.setFill(Color.web(UIConstants.ACCENT_CYAN));
            gc.fillText(String.format("%.3f m", e.fitness), x0+6, y0+42);
        }

        double prog = Math.min(1.0, cell.simTime / Cell.SIM_CYCLE);
        double bw = cW - 12, bh = 4, bx = x0+6, by = y0+cH-10;
        gc.setFill(Color.web("#101e2e")); gc.fillRoundRect(bx, by, bw, bh, 2, 2);
        gc.setFill(spec.deriveColor(0,1,1,0.7)); gc.fillRoundRect(bx, by, bw*prog, bh, 2, 2);
    }

    private Color speedColor(double norm, double alpha) {
        norm  = Math.max(0.0, Math.min(1.0, norm));
        alpha = Math.max(0.0, Math.min(1.0, alpha));
        double r, g, b;
        if (norm < 0.33)      { r = 0;                       g = c(norm/0.33);              b = 1; }
        else if (norm < 0.66) { r = 0;                       g = 1;                         b = c(1-(norm-0.33)/0.33); }
        else if (norm < 0.85) { r = c((norm-0.66)/0.19);     g = 1;                         b = 0; }
        else                  { r = 1;                       g = c(1-(norm-0.85)/0.15);     b = 0; }
        return Color.color(r, g, b, alpha);
    }
    private static double c(double v) { return Math.max(0.0, Math.min(1.0, v)); }

    private void drawEmpty(GraphicsContext gc, double W, double H) {
        gc.setFill(Color.web(UIConstants.TEXT_MUTED));
        gc.setFont(Font.font("Courier New", 14));
        String msg = "Le Hall of Fame est vide.  Lancez l'évolution pour y voir apparaître les champions !";
        gc.fillText(msg, 40, H/2);
    }

    private double cwToSx(double wx, Cell cell, double x0, double cW) {
        return x0 + cW/2 + (wx - cell.camSmooth) * SCALE;
    }
    private double cellWorldX(double sx, Cell cell, double x0, double cW) {
        return cell.camSmooth + (sx - x0 - cW/2) / SCALE;
    }

    public void stopTimer() { if (timer != null) timer.stop(); }
}
