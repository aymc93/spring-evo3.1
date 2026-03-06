package com.springevo.ui.components;

import com.springevo.model.GenerationSnapshot;
import com.springevo.model.MuscleGene;
import com.springevo.physics.Terrain;
import com.springevo.ui.util.UIConstants;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class ControlPanel extends VBox {

    private final Button btnStart, btnPause, btnReset;
    private final Button btnN1, btnN5, btnN10, btnN100, btnCont;
    private final Label  lblNavStatus;
    private final Slider speedSlider;
    private final Label  lblSpeedVal;

    private final ToggleButton[] terrainBtns;
    private final ToggleGroup    terrainGroup;

    private final ToggleButton   btnGhost;

    private final Label lblGen, lblBestEver, lblBestGen, lblAvg, lblEvalTime, lblPositive, lblDiversity;
    private final Label lblStatus;
    private final ProgressBar pbEval, pbDiversity;

    private final Canvas genomeCanvas;

    private Runnable         onStart, onPause, onReset, onContinuous;
    private IntConsumer      onAdvance;
    private Consumer<Double> onSpeedChange;
    private Consumer<Terrain.Preset> onTerrainChange;
    private Consumer<Boolean>        onGhostToggle;

    public ControlPanel() {
        super(UIConstants.PAD_SM);
        setPadding(new Insets(UIConstants.PAD_MD));
        setPrefWidth(252);
        setStyle("-fx-background-color:" + UIConstants.BG_PANEL
                +";\"-fx-border-color:" + UIConstants.BORDER + ";-fx-border-width:0 0 0 1;");

        Label title = new Label("SPRING-EVO");
        title.getStyleClass().add("title");
        Label sub = new Label("Évolution par masse-ressort");
        sub.setStyle("-fx-text-fill:" + UIConstants.TEXT_MUTED + ";-fx-font-size:10;");

        btnStart = mkBtn("▶  DÉMARRER", "primary");   btnStart.setMaxWidth(Double.MAX_VALUE);
        btnPause = mkBtn("⏸  PAUSE",    "pause");      btnPause.setMaxWidth(Double.MAX_VALUE); btnPause.setDisable(true);
        btnReset = mkBtn("↺  RÉINITIALISER","danger"); btnReset.setMaxWidth(Double.MAX_VALUE);
        btnStart.setOnAction(e -> { if (onStart  != null) onStart.run();  });
        btnPause.setOnAction(e -> { if (onPause  != null) onPause.run();  });
        btnReset.setOnAction(e -> { if (onReset  != null) onReset.run();  });

        btnN1   = navBtn("+1");   btnN5   = navBtn("+5");
        btnN10  = navBtn("+10");  btnN100 = navBtn("+100");
        btnCont = mkBtn("∞  Continu", "");
        btnCont.setMaxWidth(Double.MAX_VALUE);
        btnCont.setStyle("-fx-background-color:#4488ff18;-fx-border-color:#4488ff;"
                       + "-fx-text-fill:#4488ff;-fx-font-weight:bold;-fx-border-width:1;"
                       + "-fx-border-radius:3;-fx-background-radius:3;-fx-cursor:hand;");
        setNavEnabled(false);
        btnN1.setOnAction  (e->{ if(onAdvance!=null) onAdvance.accept(1);   });
        btnN5.setOnAction  (e->{ if(onAdvance!=null) onAdvance.accept(5);   });
        btnN10.setOnAction (e->{ if(onAdvance!=null) onAdvance.accept(10);  });
        btnN100.setOnAction(e->{ if(onAdvance!=null) onAdvance.accept(100); });
        btnCont.setOnAction(e->{ if(onContinuous!=null) onContinuous.run(); });
        lblNavStatus = new Label("En attente du démarrage");
        lblNavStatus.setStyle("-fx-text-fill:"+UIConstants.TEXT_MUTED+";-fx-font-size:10;-fx-wrap-text:true;");
        lblNavStatus.setWrapText(true);
        GridPane navGrid = navGrid();

        speedSlider = new Slider(0.05, 3.0, 0.28); speedSlider.setMaxWidth(Double.MAX_VALUE);
        speedSlider.setShowTickMarks(true); speedSlider.setMajorTickUnit(0.5);
        lblSpeedVal = new Label("×0.28");
        lblSpeedVal.setStyle("-fx-text-fill:"+UIConstants.ACCENT_AMBER+";-fx-font-weight:bold;");
        speedSlider.valueProperty().addListener((o,ov,nv)->{
            lblSpeedVal.setText(String.format("×%.2f",nv.doubleValue()));
            if (onSpeedChange!=null) onSpeedChange.accept(nv.doubleValue());
        });

        terrainGroup = new ToggleGroup();
        Terrain.Preset[] presets = Terrain.Preset.values();
        terrainBtns = new ToggleButton[presets.length];
        HBox terrainRow = new HBox(3);
        for (int i = 0; i < presets.length; i++) {
            Terrain.Preset p = presets[i];
            ToggleButton tb = new ToggleButton(p.label);
            tb.setToggleGroup(terrainGroup);
            tb.setMaxWidth(Double.MAX_VALUE); HBox.setHgrow(tb, Priority.ALWAYS);
            tb.setStyle(terrainBtnStyle(false));
            final Terrain.Preset fp = p;
            tb.setOnAction(e -> { if (onTerrainChange!=null) onTerrainChange.accept(fp); styleTerrainBtns(); });
            terrainBtns[i] = tb;
            terrainRow.getChildren().add(tb);
        }
        terrainBtns[0].setSelected(true); styleTerrainBtns();

        btnGhost = new ToggleButton("👻 Champion fantôme");
        btnGhost.setSelected(true);
        btnGhost.setMaxWidth(Double.MAX_VALUE);
        btnGhost.setStyle(ghostBtnStyle(true));
        btnGhost.setOnAction(e -> {
            boolean on = btnGhost.isSelected();
            btnGhost.setStyle(ghostBtnStyle(on));
            if (onGhostToggle!=null) onGhostToggle.accept(on);
        });

        lblGen      = kpiVal("0");       lblBestEver = kpiVal("0.000 m");
        lblBestGen  = kpiVal("0.000 m"); lblAvg      = kpiVal("0.000 m");
        lblEvalTime = kpiVal("--");      lblPositive = kpiVal("0 %");
        lblDiversity = kpiVal("100 %");
        lblStatus = new Label("Prêt");
        lblStatus.setStyle("-fx-text-fill:"+UIConstants.TEXT_MUTED+";-fx-font-size:10;");
        lblStatus.setWrapText(true);
        pbEval = new ProgressBar(0); pbEval.setMaxWidth(Double.MAX_VALUE); pbEval.setPrefHeight(5);
        pbDiversity = new ProgressBar(1.0); pbDiversity.setMaxWidth(Double.MAX_VALUE); pbDiversity.setPrefHeight(4);
        pbDiversity.setStyle(".progress-bar>.bar{-fx-background-color:linear-gradient(to right,#ff335560,#00ff88);}");

        genomeCanvas = new Canvas(218, 128);

        getChildren().addAll(
            title, sub, sep(),
            btnStart, btnPause, btnReset, sep(),
            section("NAVIGATION"), navGrid, btnCont, lblNavStatus, sep(),
            section("VITESSE"), row("Vitesse :", lblSpeedVal), speedSlider, sep(),
            section("TERRAIN"), terrainRow, sep(),
            section("OPTIONS"), btnGhost, sep(),
            section("ÉVOLUTION"),
            kpiRow("Génération",   lblGen),
            kpiRow("Record absolu",lblBestEver),
            kpiRow("Best gén.",    lblBestGen),
            kpiRow("Moyenne",      lblAvg),
            kpiRow("Éval.",        lblEvalTime),
            kpiRow("Positifs",     lblPositive),
            kpiRow("Diversité",    lblDiversity),
            pbDiversity, sep(),
            section("PROGRESSION"), pbEval, lblStatus, sep(),
            section("GÉNOME ACTUEL"),
            new Label("11 muscles — activation sur 1 cycle") {{
                setStyle("-fx-text-fill:"+UIConstants.TEXT_MUTED+";-fx-font-size:10;");
            }},
            genomeCanvas
        );
    }

    public void update(GenerationSnapshot snap, double allTimeBest) {
        lblGen.setText(String.valueOf(snap.getGeneration()));
        lblBestEver.setText(String.format("%.3f m", allTimeBest));
        lblBestGen.setText(String.format("%.3f m", snap.getBestFitness()));
        lblAvg.setText(String.format("%.3f m", snap.getAvgFitness()));
        lblEvalTime.setText(snap.getEvalTimeMs() + " ms");
        lblPositive.setText(String.format("%.0f %%", snap.positiveRatio()));
        if (snap.getBestGenome() != null) drawGenome(snap.getBestGenome());
    }

    public void updateDiversity(double diversity) {
        lblDiversity.setText(String.format("%.0f %%", diversity * 100));
        pbDiversity.setProgress(diversity);
    }

    public void setEvalProgress(int idx, int total) {
        pbEval.setProgress(total > 0 ? (double)idx/total : 0);
        lblStatus.setText(String.format("Évaluation : %d / %d créatures", idx+1, total));
    }

    public void setStatus(String msg)    { lblStatus.setText(msg);    }
    public void setNavStatus(String msg) { lblNavStatus.setText(msg); }

    public void setNavEnabled(boolean e) {
        btnN1.setDisable(!e); btnN5.setDisable(!e);
        btnN10.setDisable(!e); btnN100.setDisable(!e); btnCont.setDisable(!e);
    }

    public void setStarted(boolean s) { btnStart.setDisable(s); btnPause.setDisable(!s); }

    public void setPaused(boolean p) {
        btnStart.setText(p ? "▶  REPRENDRE" : "▶  DÉMARRER");
        btnStart.setDisable(false); btnPause.setDisable(p);
    }

    private void drawGenome(com.springevo.model.Genome genome) {
        GraphicsContext gc = genomeCanvas.getGraphicsContext2D();
        double W = genomeCanvas.getWidth(), H = genomeCanvas.getHeight();
        gc.setFill(Color.web(UIConstants.BG_DARK)); gc.fillRect(0, 0, W, H);
        int n = genome.size();
        double rowH = H / n;
        int tSteps = 64;
        for (int m = 0; m < n; m++) {
            MuscleGene g = genome.getGene(m);
            double y = m * rowH;
            for (int t = 0; t < tSteps; t++) {
                double act = g.activation((double)t / tSteps / Math.max(0.01, g.getFrequency()));
                Color c = act > 0
                    ? Color.color(act*.85, act*.12, .08, .9)
                    : Color.color(.04, (-act)*.28, (-act)*.88, .9);
                gc.setFill(c);
                gc.fillRect(t * W / tSteps, y, W / tSteps + 1, rowH - .5);
            }
            gc.setFill(Color.web("#ffffffa0"));
            gc.setFont(javafx.scene.text.Font.font("Courier New", 7.5));
            gc.fillText(String.format("M%02d A:%.2f f:%.1fHz", m+1, g.getAmplitude(), g.getFrequency()), 2, y + rowH - 1.5);
        }
        gc.setStroke(Color.web(UIConstants.BORDER)); gc.setLineWidth(1);
        gc.strokeRect(0, 0, W, H);
    }

    public void setOnStart(Runnable r)                  { onStart         = r; }
    public void setOnPause(Runnable r)                  { onPause         = r; }
    public void setOnReset(Runnable r)                  { onReset         = r; }
    public void setOnAdvance(IntConsumer c)             { onAdvance       = c; }
    public void setOnContinuous(Runnable r)             { onContinuous    = r; }
    public void setOnSpeedChange(Consumer<Double> c)    { onSpeedChange   = c; }
    public void setOnTerrainChange(Consumer<Terrain.Preset> c) { onTerrainChange = c; }
    public void setOnGhostToggle(Consumer<Boolean> c)   { onGhostToggle   = c; }

    private static Button mkBtn(String t, String style) {
        Button b = new Button(t);
        if (!style.isEmpty()) b.getStyleClass().add(style);
        return b;
    }
    private static Button navBtn(String t) {
        Button b = new Button(t); b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-background-color:#0d1e30;-fx-border-color:#1e4060;"
                 + "-fx-text-fill:#00d4ff;-fx-font-size:12;-fx-font-weight:bold;"
                 + "-fx-border-width:1;-fx-border-radius:3;-fx-background-radius:3;-fx-cursor:hand;");
        return b;
    }
    private GridPane navGrid() {
        GridPane g = new GridPane(); g.setHgap(4); g.setVgap(4);
        g.add(btnN1,0,0); g.add(btnN5,1,0); g.add(btnN10,0,1); g.add(btnN100,1,1);
        ColumnConstraints cc = new ColumnConstraints(); cc.setPercentWidth(50);
        g.getColumnConstraints().addAll(cc, cc);
        return g;
    }
    private void styleTerrainBtns() {
        for (ToggleButton tb : terrainBtns)
            tb.setStyle(terrainBtnStyle(tb.isSelected()));
    }
    private String terrainBtnStyle(boolean sel) {
        return sel
            ? "-fx-background-color:#00ff8830;-fx-border-color:#00ff88;-fx-text-fill:#00ff88;"
            + "-fx-font-size:9;-fx-font-weight:bold;-fx-border-width:1;-fx-border-radius:3;-fx-background-radius:3;-fx-cursor:hand;-fx-padding:4 4;"
            : "-fx-background-color:#0a1520;-fx-border-color:#1e3550;-fx-text-fill:#5577aa;"
            + "-fx-font-size:9;-fx-border-width:1;-fx-border-radius:3;-fx-background-radius:3;-fx-cursor:hand;-fx-padding:4 4;";
    }
    private String ghostBtnStyle(boolean on) {
        return on
            ? "-fx-background-color:#88ccff18;-fx-border-color:#88ccff;-fx-text-fill:#88ccff;"
            + "-fx-font-weight:bold;-fx-border-width:1;-fx-border-radius:3;-fx-background-radius:3;-fx-cursor:hand;"
            : "-fx-background-color:#0a1520;-fx-border-color:#1e3550;-fx-text-fill:#5577aa;"
            + "-fx-border-width:1;-fx-border-radius:3;-fx-background-radius:3;-fx-cursor:hand;";
    }
    private static Separator sep() { Separator s = new Separator(); s.setPadding(new Insets(3)); return s; }
    private static Label section(String t) {
        Label l = new Label(t);
        l.setStyle("-fx-text-fill:"+UIConstants.TEXT_MUTED+";-fx-font-size:10;-fx-font-weight:bold;-fx-padding:4 0 0 0;");
        return l;
    }
    private static HBox kpiRow(String n, Label val) {
        Label l = new Label(n); l.setStyle("-fx-text-fill:"+UIConstants.TEXT_MUTED+";-fx-font-size:11;"); l.setPrefWidth(95);
        HBox row = new HBox(6, l, val); row.setAlignment(Pos.CENTER_LEFT); return row;
    }
    private static Label kpiVal(String t) {
        Label l = new Label(t);
        l.setStyle("-fx-text-fill:"+UIConstants.ACCENT_CYAN+";-fx-font-weight:bold;-fx-font-size:12;");
        return l;
    }
    private static HBox row(String lbl, Label val) {
        Label l = new Label(lbl); l.setStyle("-fx-text-fill:"+UIConstants.TEXT_MUTED+";-fx-font-size:11;");
        HBox h = new HBox(6, l, val); h.setStyle("-fx-alignment:center-left;"); return h;
    }
}
