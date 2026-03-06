package com.springevo.ui.components;

import com.springevo.model.*;
import com.springevo.physics.CreatureFactory;
import com.springevo.physics.PhysicsConfig;
import com.springevo.physics.PhysicsWorld;
import com.springevo.ui.util.UIConstants;
import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class CompetitionCanvas extends Pane {

    private static class SpeciesView {
        Topology   topology;
        Genome     genome;
        Creature   creature;
        double     simTime     = 0;
        double     accumulator = 0;
        double     startX      = 0;
        double     bestDist    = 0;
        double     avgFitness  = 0;
        int        generation  = 0;
        int        rank        = 0;
        final Deque<double[]> trail = new ArrayDeque<>();
        static final int TRAIL_MAX = 120;
    }

    private final List<SpeciesView> views = new CopyOnWriteArrayList<>();
    private final PhysicsWorld physicsWorld;
    private final CreatureFactory factory;
    private final PhysicsConfig physicsConfig;

    private volatile double timeScale  = 0.30;
    private static final double SIM_CYCLE = 12.0; // secondes simulées avant reset
    private static final double SCALE     = 200.0; // px/m par cellule

    private final Canvas canvas;
    private AnimationTimer timer;
    private long lastNanos = -1;

    public CompetitionCanvas(PhysicsConfig physicsConfig) {
        this.physicsConfig = physicsConfig;
        this.physicsWorld  = new PhysicsWorld(physicsConfig);
        this.factory       = new CreatureFactory(physicsConfig);

        canvas = new Canvas(800, 600);
        getChildren().add(canvas);
        setStyle("-fx-background-color:" + UIConstants.BG_DARK + ";");

        widthProperty() .addListener((o, ov, nv) -> canvas.setWidth(nv.doubleValue()));
        heightProperty().addListener((o, ov, nv) -> canvas.setHeight(nv.doubleValue()));

        startTimer();
    }

    public void updateSpecies(int index, Topology topology, Genome genome,
                              int generation, double bestDist, double avgFitness) {
        SpeciesView view = null;
        for (SpeciesView v : views) {
            if (v.topology == topology) { view = v; break; }
        }
        if (view == null) {
            view = new SpeciesView();
            view.topology = topology;
            views.add(view);
        }

        boolean newGenome = (view.genome != genome);
        view.genome      = genome;
        view.generation  = generation;
        view.bestDist    = bestDist;
        view.avgFitness  = avgFitness;
        int rank = 0;
        view.rank        = rank;

        if (newGenome) {
            final SpeciesView sv = view;
            resetSpecies(sv);
        }
    }

    public void clearAll() { views.clear(); lastNanos = -1; }
    public void setTimeScale(double ts) { this.timeScale = Math.max(0.05, Math.min(4.0, ts)); }

    private void resetSpecies(SpeciesView sv) {
        sv.simTime    = 0;
        sv.accumulator = 0;
        sv.trail.clear();
        if (sv.genome != null && sv.topology != null) {
            sv.creature = factory.createWithTopology(sv.genome, sv.generation, sv.topology, 0.0);
            sv.startX   = sv.creature.computeCenterX();
        }
    }

    private void startTimer() {
        timer = new AnimationTimer() {
            @Override public void handle(long nowNanos) {
                if (lastNanos < 0) { lastNanos = nowNanos; return; }
                double dt = Math.min((nowNanos - lastNanos) / 1e9, 0.1);
                lastNanos = nowNanos;

                double physDt = physicsConfig.getTimeStep();
                int maxSteps  = 20;

                for (SpeciesView sv : views) {
                    if (sv.creature == null) { resetSpecies(sv); continue; }
                    sv.accumulator += dt * timeScale;
                    int steps = 0;
                    while (sv.accumulator >= physDt && steps < maxSteps) {
                        physicsWorld.step(sv.creature, sv.simTime);
                        sv.simTime    += physDt;
                        sv.accumulator -= physDt;
                        steps++;
                    }
                    double cx = sv.creature.computeCenterX();
                    double cy = sv.creature.computeCenterY();
                    if (sv.trail.size() >= SpeciesView.TRAIL_MAX) sv.trail.pollFirst();
                    sv.trail.addLast(new double[]{cx, cy});

                    if (sv.simTime >= SIM_CYCLE) resetSpecies(sv);
                }

                draw();
            }
        };
        timer.start();
    }

    private void draw() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double W = canvas.getWidth(), H = canvas.getHeight();
        if (W < 10 || H < 10) return;

        gc.setFill(Color.web(UIConstants.BG_DARK));
        gc.fillRect(0, 0, W, H);

        if (views.isEmpty()) {
            gc.setFill(Color.web(UIConstants.TEXT_MUTED));
            gc.setFont(Font.font("Courier New", 13));
            gc.fillText("Générez des espèces et lancez la compétition.", 40, H / 2);
            return;
        }

        int n    = views.size();
        int cols = n <= 1 ? 1 : n <= 4 ? 2 : n <= 9 ? 3 : 4;
        int rows = (int) Math.ceil((double) n / cols);

        double cellW = W / cols;
        double cellH = H / rows;

        List<SpeciesView> sorted = new ArrayList<>(views);
        sorted.sort(Comparator.comparingInt(sv -> sv.rank));

        for (int i = 0; i < sorted.size(); i++) {
            int col  = i % cols;
            int row  = i / cols;
            double x0 = col * cellW;
            double y0 = row * cellH;
            drawCell(gc, sorted.get(i), x0, y0, cellW, cellH, i);
        }
    }

    private void drawCell(GraphicsContext gc, SpeciesView sv,
                          double x0, double y0, double cW, double cH, int idx) {
        Color specColor = Color.web(sv.topology.getColor());

        gc.setFill(Color.web("#08111c"));
        gc.fillRect(x0 + 1, y0 + 1, cW - 2, cH - 2);

        String borderHex = sv.rank == 1 ? "#ffd700"
                         : sv.rank == 2 ? "#c0c0c0"
                         : sv.rank == 3 ? "#cd7f32"
                         : sv.topology.getColor();
        gc.setStroke(Color.web(borderHex, sv.rank <= 3 ? 0.9 : 0.4));
        gc.setLineWidth(sv.rank <= 3 ? 2.0 : 1.0);
        gc.strokeRect(x0 + 1, y0 + 1, cW - 2, cH - 2);

        double groundY = y0 + cH * 0.82;
        gc.setStroke(Color.web(sv.topology.getColor(), 0.5));
        gc.setLineWidth(1.5);
        gc.strokeLine(x0 + 4, groundY, x0 + cW - 4, groundY);

        double camX = 0;
        if (sv.creature != null) camX = sv.creature.computeCenterX() - sv.startX;

        double[][] trail = sv.trail.toArray(new double[0][]);
        if (trail.length > 1) {
            gc.setLineWidth(1.2);
            for (int t = 1; t < trail.length; t++) {
                double alpha = 0.1 + 0.5 * t / trail.length;
                gc.setStroke(specColor.deriveColor(0, 1, 1, alpha));
                gc.strokeLine(
                    toSx(trail[t-1][0] - sv.startX, camX, x0, cW),
                    toSy(trail[t-1][1], groundY),
                    toSx(trail[t  ][0] - sv.startX, camX, x0, cW),
                    toSy(trail[t  ][1], groundY)
                );
            }
        }

        if (sv.creature != null) {
            Mass[] masses = sv.creature.masses;
            for (Spring s : sv.creature.springs) {
                Mass a = masses[s.indexA], b = masses[s.indexB];
                Color sc = s.activation > 0
                    ? specColor.interpolate(Color.web("#0066ff"), s.activation)
                    : specColor.interpolate(Color.web("#ff3355"), -s.activation);
                gc.setStroke(sc.deriveColor(0, 1, 0.85, 0.9));
                gc.setLineWidth(1.6 + Math.abs(s.activation) * 2.0);
                gc.strokeLine(
                    toSx(a.x - sv.startX, camX, x0, cW), toSy(a.y, groundY),
                    toSx(b.x - sv.startX, camX, x0, cW), toSy(b.y, groundY)
                );
            }
            for (Mass m : sv.creature.masses) {
                double sx = toSx(m.x - sv.startX, camX, x0, cW);
                double sy = toSy(m.y, groundY);
                double r  = 5.0;
                gc.setFill(m.onGround ? Color.web(UIConstants.ACCENT_AMBER, 0.9) : specColor.deriveColor(0, 1, 1.1, 0.88));
                gc.fillOval(sx - r, sy - r, r * 2, r * 2);
                gc.setStroke(m.onGround ? Color.web(UIConstants.ACCENT_AMBER) : specColor);
                gc.setLineWidth(1.2);
                gc.strokeOval(sx - r, sy - r, r * 2, r * 2);
            }
        }

        String rankLabel = sv.rank == 1 ? "🥇" : sv.rank == 2 ? "🥈" : sv.rank == 3 ? "🥉"
                         : "#" + sv.rank;
        gc.setFont(Font.font("Courier New", FontWeight.BOLD, 11));
        gc.setFill(Color.web(borderHex));
        gc.fillText(rankLabel, x0 + 6, y0 + 16);

        gc.setFont(Font.font("Courier New", FontWeight.BOLD, 10));
        gc.setFill(specColor);
        gc.fillText(sv.topology.getName(), x0 + 6, y0 + 29);

        gc.setFont(Font.font("Courier New", 9));
        gc.setFill(Color.web(UIConstants.TEXT_MUTED));
        gc.fillText(String.format("Gén.%d  Best:%.3fm  Moy:%.3fm",
            sv.generation, sv.bestDist, sv.avgFitness), x0 + 6, y0 + 42);

        double prog = Math.min(1.0, sv.simTime / SIM_CYCLE);
        gc.setFill(Color.web("#101e2e"));
        gc.fillRect(x0 + 6, y0 + cH - 12, cW - 12, 5);
        gc.setFill(specColor.deriveColor(0, 1, 1, 0.7));
        gc.fillRect(x0 + 6, y0 + cH - 12, (cW - 12) * prog, 5);

        if (sv.creature != null) {
            double curDist = sv.creature.computeCenterX() - sv.startX;
            gc.setFont(Font.font("Courier New", 8));
            gc.setFill(Color.web(UIConstants.ACCENT_CYAN, 0.8));
            gc.fillText(String.format("%.3fm", curDist), x0 + cW - 50, y0 + cH - 13);
        }
    }

    private double toSx(double relX, double camX, double x0, double cW) {
        return x0 + cW / 2.0 + (relX - camX) * SCALE;
    }
    private double toSy(double worldY, double groundScreenY) {
        return groundScreenY - worldY * SCALE;
    }

    public void stopTimer() { if (timer != null) timer.stop(); }
}
