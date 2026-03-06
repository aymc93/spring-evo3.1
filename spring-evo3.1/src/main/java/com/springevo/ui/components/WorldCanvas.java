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

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;

public class WorldCanvas extends Pane {

    private PhysicsWorld    physicsWorld;
    private PhysicsConfig   physicsConfig;
    private CreatureFactory factory;
    private Creature        displayCreature;
    private Terrain         terrain = Terrain.flat();
    private Wind            wind    = Wind.NONE;

    private double simTime     = 0;
    private double accumulator = 0;
    private long   lastNanos   = -1;
    private static final double SIM_CYCLE = 16.0;

    private volatile double timeScale = 0.28;

    private final AtomicReference<Genome> pendingGenome   = new AtomicReference<>();
    private final AtomicReference<Genome> pendingGhost    = new AtomicReference<>();
    private Genome  currentGenome   = null;
    private Genome  ghostGenome     = null;
    private int     displayGenNum   = 0;
    private double  displayBestEver = 0;
    private double  displayGenBest  = 0;
    private double  groundOriginX   = 0;

    private Creature ghostCreature  = null;
    private boolean  showGhost      = true;
    private double   ghostSimTime   = 0;
    private double   ghostAccum     = 0;

    private double cameraTarget = 0, cameraSmooth = 0;
    private static final double SCALE = 280.0;

    private static class TP { final double x, y, spd; TP(double x,double y,double s){this.x=x;this.y=y;this.spd=s;} }
    private final Deque<TP> trail = new ArrayDeque<>();
    private static final int TRAIL_MAX = 320;
    private double prevCX = 0, prevCY = 0;

    private static class Particle {
        double x, y, vx, vy, alpha, size; boolean dead;
        boolean gold;  // true = particule de record (or), false = poussière
    }
    private final Particle[] particles = new Particle[120];
    private final Random pRng = new Random(42);
    private double dustTimer = 0;

    private double recordFlashAlpha   = 0;  // flash doré écran
    private double recordTextAlpha    = 0;  // texte "NOUVEAU RECORD"
    private double recordTextY        = 0;
    private double lastBroadcastBest  = 0;

    private EmgPanel emgPanel = null;

    private final Canvas       canvas;
    private AnimationTimer     timer;

    public WorldCanvas(PhysicsConfig cfg) {
        this.physicsConfig = cfg;
        this.physicsWorld  = new PhysicsWorld(cfg);
        this.factory       = new CreatureFactory(cfg);

        canvas = new Canvas(800, 440);
        getChildren().add(canvas);
        setStyle("-fx-background-color:" + UIConstants.BG_DARK + ";"
               + "-fx-border-color:" + UIConstants.BORDER + ";-fx-border-width:1;");
        widthProperty() .addListener((o,ov,nv) -> canvas.setWidth(nv.doubleValue()));
        heightProperty().addListener((o,ov,nv) -> canvas.setHeight(nv.doubleValue()));

        for (int i = 0; i < particles.length; i++) particles[i] = new Particle();
        startTimer();
    }

    public void showGenome(Genome genome, int generation, double genBest, double allTimeBest) {
        pendingGenome.set(genome);
        displayGenNum   = generation;
        displayGenBest  = genBest;
        displayBestEver = allTimeBest;
        if (allTimeBest > lastBroadcastBest + 0.005) {
            lastBroadcastBest = allTimeBest;
            triggerRecordEffect();
        }
    }

    public void setGhostGenome(Genome ghost) { pendingGhost.set(ghost); }
    public void setShowGhost(boolean v)      { showGhost = v;          }
    public void setEmgPanel(EmgPanel p)      { emgPanel  = p;          }
    public void setTimeScale(double s)       { timeScale = Math.max(0.05, Math.min(4.0, s)); }
    public double getTimeScale()             { return timeScale; }

    public void setTerrain(Terrain t) {
        terrain = (t != null) ? t : Terrain.flat();
        physicsWorld = new PhysicsWorld(physicsConfig);
        physicsWorld.setTerrain(terrain);
        physicsWorld.setWind(wind);
        if (currentGenome != null) spawnCreature();
        if (ghostGenome   != null) spawnGhost();
    }

    public void setWind(Wind w) {
        wind = (w != null) ? w : Wind.NONE;
        physicsWorld.setWind(wind);
    }

    private void startTimer() {
        timer = new AnimationTimer() {
            @Override public void handle(long nowNanos) {
                if (lastNanos < 0) { lastNanos = nowNanos; return; }
                double dt = Math.min((nowNanos - lastNanos) / 1e9, 0.15);
                lastNanos = nowNanos;

                Genome pg = pendingGenome.getAndSet(null);
                if (pg != null && pg != currentGenome) { currentGenome = pg; spawnCreature(); }

                Genome ghost = pendingGhost.getAndSet(null);
                if (ghost != null && ghost != ghostGenome) { ghostGenome = ghost; spawnGhost(); }

                double physDt = physicsConfig.getTimeStep();
                int maxSteps  = 30;

                if (displayCreature != null) {
                    accumulator += dt * timeScale;
                    int steps = 0;
                    while (accumulator >= physDt && steps < maxSteps) {
                        physicsWorld.step(displayCreature, simTime);
                        simTime    += physDt;
                        accumulator -= physDt;
                        steps++;
                    }
                    double cx = displayCreature.computeCenterX();
                    double cy = displayCreature.computeCenterY();
                    double spd = Math.sqrt((cx-prevCX)*(cx-prevCX)+(cy-prevCY)*(cy-prevCY))
                               / (physDt * Math.max(1, steps) + 1e-9);
                    prevCX = cx; prevCY = cy;
                    if (trail.size() >= TRAIL_MAX) trail.pollFirst();
                    trail.addLast(new TP(cx, cy, spd));

                    cameraTarget  = cx;
                    cameraSmooth += (cameraTarget - cameraSmooth) * 0.055;

                    if (emgPanel != null && steps > 0) {
                        double[] activations = new double[displayCreature.springs.length];
                        for (int i = 0; i < activations.length; i++)
                            activations[i] = displayCreature.springs[i].activation;
                        emgPanel.pushSample(activations);
                    }

                    if (simTime >= SIM_CYCLE) spawnCreature();
                }

                if (ghostCreature != null && showGhost) {
                    ghostAccum += dt * timeScale;
                    int gs = 0;
                    while (ghostAccum >= physDt && gs < maxSteps) {
                        physicsWorld.step(ghostCreature, ghostSimTime);
                        ghostSimTime += physDt;
                        ghostAccum   -= physDt;
                        gs++;
                    }
                    if (ghostSimTime >= SIM_CYCLE) spawnGhost();
                }

                updateParticles(dt);
                if (recordFlashAlpha > 0) recordFlashAlpha = Math.max(0, recordFlashAlpha - dt * 2.5);
                if (recordTextAlpha  > 0) { recordTextAlpha = Math.max(0, recordTextAlpha - dt * 0.9); recordTextY -= dt * 45; }

                draw();
            }
        };
        timer.start();
    }

    private void spawnCreature() {
        trail.clear(); simTime = 0; accumulator = 0;
        if (emgPanel != null) emgPanel.reset();
        if (currentGenome != null) {
            displayCreature = factory.createWithTopology(currentGenome, displayGenNum,
                factory.getDefaultTopology(), cameraSmooth - 0.25);
            groundOriginX = displayCreature.computeCenterX();
            prevCX = groundOriginX; prevCY = 0;
        }
    }

    private void spawnGhost() {
        ghostSimTime = 0; ghostAccum = 0;
        if (ghostGenome != null) {
            ghostCreature = factory.createWithTopology(ghostGenome, 0,
                factory.getDefaultTopology(), cameraSmooth - 0.25);
        }
    }

    private void triggerRecordEffect() {
        recordFlashAlpha = 0.55;
        recordTextAlpha  = 1.0;
        recordTextY      = canvas.getHeight() * 0.40;
        double cx = displayCreature != null ? displayCreature.computeCenterX() : cameraSmooth;
        double cy = displayCreature != null ? displayCreature.computeCenterY() : 0.2;
        for (Particle p : particles) {
            if (p.dead) {
                double angle = Math.PI * 2 * pRng.nextDouble();
                double speed = 0.8 + pRng.nextDouble() * 2.2;
                p.x    = cx; p.y = cy;
                p.vx   = Math.cos(angle) * speed;
                p.vy   = Math.abs(Math.sin(angle)) * speed + 0.5;
                p.alpha = 0.9 + pRng.nextDouble() * 0.1;
                p.size  = 3 + pRng.nextDouble() * 5;
                p.gold  = true; p.dead  = false;
            }
        }
    }

    private void updateParticles(double dt) {
        dustTimer += dt;
        if (dustTimer > 0.04 && wind.isActive() && displayCreature != null) {
            dustTimer = 0; spawnDust();
        }
        for (Particle p : particles) {
            if (p.dead) continue;
            if (p.gold) {
                p.x   += p.vx * dt;
                p.y   += p.vy * dt;
                p.vy  -= 3.5 * dt;   // gravité forte pour arc balistique
                p.alpha -= dt * 1.1;
            } else {
                p.x   += p.vx * dt;
                p.y   += p.vy * dt;
                p.vy  += 0.3 * dt;
                p.alpha -= dt * 1.3;
            }
            if (p.alpha <= 0) p.dead = true;
        }
    }

    private void spawnDust() {
        for (Particle p : particles) {
            if (!p.dead) continue;
            p.x   = cameraSmooth + (pRng.nextDouble()-0.5)*0.8;
            p.y   = terrain.getHeight(p.x) + pRng.nextDouble() * 0.03;
            double wx = wind.forceX(simTime)*0.05;
            p.vx  = wx + (pRng.nextDouble()-0.5)*0.12;
            p.vy  = 0.06 + pRng.nextDouble()*0.1;
            p.alpha = 0.3 + pRng.nextDouble()*0.3;
            p.size  = 1.5 + pRng.nextDouble()*2.5;
            p.gold  = false; p.dead = false;
            break;
        }
    }

    private void draw() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double W = canvas.getWidth(), H = canvas.getHeight();
        if (W < 10 || H < 10) return;

        gc.setFill(new LinearGradient(0,0,0,1, true, CycleMethod.NO_CYCLE,
            new Stop(0, Color.web("#020507")), new Stop(1, Color.web("#050d18"))));
        gc.fillRect(0, 0, W, H);

        if (displayCreature == null) { drawIdle(gc, W, H); return; }

        drawStars(gc, W, H);
        drawTerrain(gc, W, H);
        drawRecordLine(gc, W, H);
        drawParticles(gc, W, H);
        if (showGhost && ghostCreature != null) drawGhost(gc, W, H);
        drawTrail(gc, W, H);
        drawSprings(gc, W, H);
        drawMasses(gc, W, H);

        if (recordFlashAlpha > 0.005) {
            gc.setFill(Color.web("#ffd700", recordFlashAlpha * 0.18));
            gc.fillRect(0, 0, W, H);
        }

        drawHUD(gc, W, H);
        drawRecordText(gc, W, H);
        drawWindIndicator(gc, W, H);
    }

    private void drawStars(GraphicsContext gc, double W, double H) {
        long[] s = {17,31,53,67,83,97,113,127,149,163,179,193,211,223};
        gc.setFill(Color.web("#ffffff22"));
        for (long seed : s) {
            double sx = ((seed*937+(long)(cameraSmooth*12)) % (long)W + W) % W;
            double sy = seed*421 % (H * 0.65);
            gc.fillOval(sx, sy, 1.5, 1.5);
        }
    }

    private void drawTerrain(GraphicsContext gc, double W, double H) {
        double gsy = toSy(0, H);
        if (terrain.isFlat()) {
            gc.setFill(Color.web("#04090f")); gc.fillRect(0, gsy, W, H - gsy);
            gc.setStroke(Color.web("#1e5080")); gc.setLineWidth(2);
            gc.strokeLine(0, gsy, W, gsy);
        } else {
            double xL  = toWorldX(0, W), xR = toWorldX(W, W);
            double[][] prof = terrain.getProfile(xL - 0.1, xR + 0.1);
            if (prof.length < 2) return;
            gc.setFill(Color.web("#040910"));
            gc.beginPath();
            gc.moveTo(toSx(prof[0][0], W), H);
            for (double[] p : prof) gc.lineTo(toSx(p[0], W), toSy(p[1], H));
            gc.lineTo(toSx(prof[prof.length-1][0], W), H);
            gc.closePath(); gc.fill();

            gc.setLineWidth(2.0);
            for (int i = 1; i < prof.length; i++) {
                double slope = Math.abs(terrain.getSlope(prof[i][0]));
                Color lc = Color.web("#1e5080").interpolate(Color.web("#00ff8866"), Math.min(1, slope*4));
                gc.setStroke(lc);
                gc.strokeLine(toSx(prof[i-1][0],W), toSy(prof[i-1][1],H),
                              toSx(prof[i  ][0],W), toSy(prof[i  ][1],H));
            }
        }
        gc.setFont(Font.font("Courier New", 9));
        gc.setLineWidth(0.7);
        for (int dm = 0; dm <= 100; dm++) {
            double wx = dm * 0.5;
            double sx = toSx(wx, W);
            if (sx < -5 || sx > W+5) continue;
            double gy = toSy(terrain.getHeight(wx), H);
            gc.setStroke(Color.web(dm%2==0 ? "#2a5a8a" : "#183040"));
            gc.strokeLine(sx, gy, sx, gy + (dm%2==0 ? 10 : 5));
            if (dm%4==0 && dm>0) {
                gc.setFill(Color.web("#3a6a9a80"));
                gc.fillText(dm/2+"m", sx-6, gy+22);
            }
        }
    }

    private void drawRecordLine(GraphicsContext gc, double W, double H) {
        if (displayBestEver < 0.1) return;
        double sx = toSx(groundOriginX + displayBestEver, W);
        if (sx < 0 || sx > W) return;
        double[] dash = {6, 4};
        gc.setLineDashes(dash);
        gc.setStroke(Color.web("#ffd700b0")); gc.setLineWidth(1.5);
        gc.strokeLine(sx, 20, sx, canvas.getHeight() * 0.83);
        gc.setLineDashes((double[])null);
        gc.setFill(Color.web("#ffd700")); gc.setFont(Font.font("Courier New", FontWeight.BOLD, 10));
        gc.fillText(String.format("%.2fm", displayBestEver), sx+3, 32);
    }

    private void drawParticles(GraphicsContext gc, double W, double H) {
        for (Particle p : particles) {
            if (p.dead) continue;
            double sx = toSx(p.x, W), sy = toSy(p.y, H);
            if (p.gold) {
                gc.setFill(Color.web("#ffd700", p.alpha));
                gc.fillOval(sx-p.size/2, sy-p.size/2, p.size, p.size);
                gc.setStroke(Color.web("#fff8b0", p.alpha*0.6));
                gc.setLineWidth(0.8);
                gc.strokeLine(sx, sy, sx - p.vx*0.06, sy - p.vy*0.06);
            } else {
                gc.setFill(Color.web("#c8a870", p.alpha * 0.6));
                gc.fillOval(sx-p.size/2, sy-p.size/2, p.size, p.size);
            }
        }
    }

    private void drawGhost(GraphicsContext gc, double W, double H) {
        Mass[] gm = ghostCreature.masses;
        for (Spring s : ghostCreature.springs) {
            gc.setStroke(Color.web("#88ccff", 0.22));
            gc.setLineWidth(1.4);
            gc.strokeLine(toSx(gm[s.indexA].x,W), toSy(gm[s.indexA].y,H),
                          toSx(gm[s.indexB].x,W), toSy(gm[s.indexB].y,H));
        }
        for (Mass m : gm) {
            double sx = toSx(m.x,W), sy = toSy(m.y,H);
            gc.setFill(Color.web("#88ccff", 0.20));
            gc.fillOval(sx-7, sy-7, 14, 14);
            gc.setStroke(Color.web("#88ccff", 0.38));
            gc.setLineWidth(1.0);
            gc.strokeOval(sx-7, sy-7, 14, 14);
        }
        double gcx = ghostCreature.computeCenterX();
        double gcy = ghostCreature.computeCenterY() + 0.10;
        gc.setFill(Color.web("#88ccff60"));
        gc.setFont(Font.font("Courier New", 9));
        gc.fillText("Champion", toSx(gcx,W)-22, toSy(gcy,H));
    }

    private void drawTrail(GraphicsContext gc, double W, double H) {
        TP[] pts = trail.toArray(new TP[0]);
        if (pts.length < 2) return;
        double maxSpd = 0.01;
        for (TP p : pts) maxSpd = Math.max(maxSpd, p.spd);
        gc.setLineWidth(2.2);
        for (int i = 1; i < pts.length; i++) {
            double a = 0.1 + 0.65 * i / pts.length;
            gc.setStroke(speedColor(Math.min(1, pts[i].spd/maxSpd), a));
            gc.strokeLine(toSx(pts[i-1].x,W), toSy(pts[i-1].y,H),
                          toSx(pts[i  ].x,W), toSy(pts[i  ].y,H));
        }
        TP h = pts[pts.length-1];
        gc.setFill(Color.WHITE);
        gc.fillOval(toSx(h.x,W)-3, toSy(h.y,H)-3, 6, 6);
    }

    private void drawSprings(GraphicsContext gc, double W, double H) {
        Mass[] ms = displayCreature.masses;
        for (Spring s : displayCreature.springs) {
            Color c = s.activation > 0
                ? Color.web("#2a4a6a").interpolate(Color.web("#0066ff"), s.activation)
                : Color.web("#2a4a6a").interpolate(Color.web("#ff3355"), -s.activation);
            gc.setStroke(c); gc.setLineWidth(2.0 + Math.abs(s.activation)*2.5);
            gc.strokeLine(toSx(ms[s.indexA].x,W), toSy(ms[s.indexA].y,H),
                          toSx(ms[s.indexB].x,W), toSy(ms[s.indexB].y,H));
        }
    }

    private void drawMasses(GraphicsContext gc, double W, double H) {
        for (Mass m : displayCreature.masses) {
            double sx = toSx(m.x,W), sy = toSy(m.y,H);
            Color b = m.onGround ? Color.web("#ffb700") : Color.web("#c8e8ff");
            gc.setFill(b.deriveColor(0,1,1,0.15)); gc.fillOval(sx-16,sy-16,32,32);
            gc.setFill(b.deriveColor(0,1,1,0.88)); gc.fillOval(sx-8,sy-8,16,16);
            gc.setStroke(b); gc.setLineWidth(1.6); gc.strokeOval(sx-8,sy-8,16,16);
        }
    }

    private void drawHUD(GraphicsContext gc, double W, double H) {
        double dist = displayCreature.computeCenterX() - groundOriginX;
        gc.setFill(Color.web("#040810c0")); gc.fillRoundRect(8,6,360,96,8,8);
        gc.setFont(Font.font("Courier New", FontWeight.BOLD, 13));
        gc.setFill(Color.web(UIConstants.ACCENT_GREEN));
        gc.fillText("Génération " + displayGenNum, 16, 25);
        gc.setFont(Font.font("Courier New", 11));
        gc.setFill(Color.web(UIConstants.ACCENT_CYAN));
        gc.fillText(String.format("Distance : %.3f m", dist), 16, 42);
        gc.setFill(Color.web("#ffd700"));
        gc.fillText(String.format("Best gén : %.3fm   Record : %.3fm", displayGenBest, displayBestEver), 16, 59);
        gc.setFill(Color.web(UIConstants.ACCENT_AMBER));
        gc.fillText(String.format("×%.2f  %s  %s  %s",
            timeScale, terrain.getLabel(), wind.label(),
            showGhost && ghostCreature != null ? "👻" : ""), 16, 76);
        double prog = Math.min(1, simTime / SIM_CYCLE);
        gc.setFill(Color.web("#101e2e")); gc.fillRoundRect(W-134,10,124,7,4,4);
        gc.setFill(Color.web(UIConstants.ACCENT_GREEN, 0.8)); gc.fillRoundRect(W-134,10,124*prog,7,4,4);
        gc.setStroke(Color.web(UIConstants.BORDER)); gc.setLineWidth(0.8);
        gc.strokeRoundRect(W-134,10,124,7,4,4);
    }

    private void drawRecordText(GraphicsContext gc, double W, double H) {
        if (recordTextAlpha < 0.01) return;
        double a = recordTextAlpha;
        gc.setFont(Font.font("Courier New", FontWeight.BOLD, 28));
        gc.setFill(Color.web("#000000", a * 0.5));
        gc.fillText("✦ NOUVEAU RECORD ✦", W/2 - 172, recordTextY + 2);
        gc.setFill(Color.web("#ffd700", a));
        gc.fillText("✦ NOUVEAU RECORD ✦", W/2 - 172, recordTextY);
        gc.setFont(Font.font("Courier New", FontWeight.BOLD, 14));
        gc.setFill(Color.web("#ffffff", a * 0.7));
        gc.fillText(String.format("%.3f m", displayBestEver), W/2 - 30, recordTextY + 24);
    }

    private void drawWindIndicator(GraphicsContext gc, double W, double H) {
        if (!wind.isActive()) return;
        double wx = wind.forceX(simTime);
        double norm = wx / Math.max(0.1, wind.getStrength());
        double aLen = 40 * Math.abs(norm);
        double ax = W - 35, ay = H * 0.22;
        gc.setStroke(Color.web("#88ccff88")); gc.setLineWidth(1.8);
        for (int i = -2; i <= 2; i++) {
            double y = ay + i * 16;
            double sX = norm>0 ? ax-aLen : ax, eX = norm>0 ? ax : ax-aLen;
            gc.strokeLine(sX, y, eX, y);
            double tip = norm>0?eX:sX; int d=norm>0?1:-1;
            gc.strokeLine(tip,y,tip-d*7,y-5); gc.strokeLine(tip,y,tip-d*7,y+5);
        }
    }

    private void drawIdle(GraphicsContext gc, double W, double H) {
        gc.setFill(Color.web(UIConstants.TEXT_MUTED));
        gc.setFont(Font.font("Courier New", 13));
        gc.fillText("Avancez d'une génération pour voir les créatures évoluer.", 40, H/2);
    }

    private double toSx(double wx, double W) { return W/2 + (wx - cameraSmooth)*SCALE; }
    private double toSy(double wy, double H) { return H*0.82 - wy*SCALE; }
    private double toWorldX(double sx, double W) { return cameraSmooth + (sx - W/2)/SCALE; }

    private Color speedColor(double n, double a) {
        n = Math.max(0.0, Math.min(1.0, n));
        a = Math.max(0.0, Math.min(1.0, a));
        double r, g, b;
        if (n < 0.33)      { r = 0;                    g = clamp(n/0.33);              b = 1; }
        else if (n < 0.66) { r = 0;                    g = 1;                          b = clamp(1-(n-0.33)/0.33); }
        else if (n < 0.85) { r = clamp((n-0.66)/0.19); g = 1;                          b = 0; }
        else               { r = 1;                    g = clamp(1-(n-0.85)/0.15);     b = 0; }
        return Color.color(r, g, b, a);
    }
    private static double clamp(double v) { return Math.max(0.0, Math.min(1.0, v)); }

    public void stopTimer() { if (timer != null) timer.stop(); }
}
