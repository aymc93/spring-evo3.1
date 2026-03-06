package com.springevo.ui.components;

import com.springevo.model.MuscleGene;
import com.springevo.ui.util.UIConstants;
import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

import java.util.ArrayDeque;

public class EmgPanel extends Pane {

    private static final int    HISTORY   = 400;   // échantillons conservés
    private static final int    MAX_MUSCLES = 12;

    private final ArrayDeque<Double>[] history;
    private int muscleCount = 0;

    private static final String[] COLORS = {
        "#00ff88","#00d4ff","#ffb700","#ff4488","#bb88ff",
        "#ff6633","#33ffcc","#ffee44","#88ccff","#ff88aa","#44ff66","#ff9900"
    };

    private final Canvas canvas;
    private AnimationTimer timer;

    @SuppressWarnings("unchecked")
    public EmgPanel() {
        history = new ArrayDeque[MAX_MUSCLES];
        for (int i = 0; i < MAX_MUSCLES; i++) history[i] = new ArrayDeque<>();

        canvas = new Canvas(900, 160);
        getChildren().add(canvas);
        setStyle("-fx-background-color:#050a0f;-fx-border-color:#1a3050;-fx-border-width:1 0 0 0;");
        widthProperty() .addListener((o,ov,nv) -> canvas.setWidth(nv.doubleValue()));
        heightProperty().addListener((o,ov,nv) -> canvas.setHeight(nv.doubleValue()));

        startTimer();
    }

    public void pushSample(double[] activations) {
        muscleCount = Math.min(activations.length, MAX_MUSCLES);
        for (int i = 0; i < muscleCount; i++) {
            if (history[i].size() >= HISTORY) history[i].pollFirst();
            history[i].addLast(activations[i]);
        }
    }

    public void reset() {
        for (ArrayDeque<Double> q : history) q.clear();
        muscleCount = 0;
    }

    private void startTimer() {
        timer = new AnimationTimer() {
            @Override public void handle(long now) { draw(); }
        };
        timer.start();
    }

    private void draw() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double W = canvas.getWidth(), H = canvas.getHeight();
        if (W < 10 || H < 10) return;

        gc.setFill(Color.web("#040810"));
        gc.fillRect(0, 0, W, H);

        if (muscleCount == 0) {
            gc.setFill(Color.web(UIConstants.TEXT_MUTED));
            gc.setFont(Font.font("Courier New", 12));
            gc.fillText("EMG — en attente de la créature...", 20, H/2);
            return;
        }

        double rowH = H / muscleCount;

        for (int m = 0; m < muscleCount; m++) {
            double y0    = m * rowH;
            double midY  = y0 + rowH / 2.0;
            double amp   = rowH * 0.40;
            Color  c     = Color.web(COLORS[m % COLORS.length]);

            gc.setFill(Color.web(m % 2 == 0 ? "#040810" : "#06101a"));
            gc.fillRect(0, y0, W, rowH);

            gc.setStroke(Color.web(COLORS[m % COLORS.length], 0.12));
            gc.setLineWidth(0.8);
            gc.strokeLine(0, midY, W, midY);

            gc.setFill(c.deriveColor(0, 1, 1, 0.7));
            gc.setFont(Font.font("Courier New", Math.max(7, rowH * 0.38)));
            gc.fillText("M" + (m < 9 ? "0" : "") + (m+1), 3, midY + 4);

            Double[] vals = history[m].toArray(new Double[0]);
            if (vals.length < 2) continue;

            double xStep = (W - 32.0) / HISTORY;
            gc.setStroke(c.deriveColor(0, 1, 1, 0.85));
            gc.setLineWidth(1.3);
            gc.beginPath();
            for (int t = 0; t < vals.length; t++) {
                double x = 32 + t * xStep;
                double y = midY - vals[t] * amp;
                if (t == 0) gc.moveTo(x, y); else gc.lineTo(x, y);
            }
            gc.stroke();

            if (vals.length > 0) {
                double last = vals[vals.length - 1];
                double dotX = 32 + (vals.length - 1) * xStep;
                double dotY = midY - last * amp;
                gc.setFill(c);
                gc.fillOval(dotX - 2, dotY - 2, 4, 4);
                gc.setFont(Font.font("Courier New", Math.max(7, rowH * 0.35)));
                gc.fillText(String.format("%.2f", last), dotX + 4, dotY + 4);
            }
        }

        gc.setStroke(Color.web("#ffd70030"));
        gc.setLineWidth(1.5);
        gc.strokeLine(W - 2, 0, W - 2, H);
    }

    public void stopTimer() { if (timer != null) timer.stop(); }
}
