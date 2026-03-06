package com.springevo.ui.components;

import com.springevo.model.SpeciesResult;
import com.springevo.model.Topology;
import com.springevo.ui.util.UIConstants;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class CompetitionPanel extends VBox {

    private final Spinner<Integer> spnCount;
    private final Button           btnGenerate;
    private final Button           btnStart;
    private final Button           btnStop;

    private final Button  btnN1, btnN5, btnN10, btnN100, btnCont;
    private final Label   lblNavStatus;

    private final Slider speedSlider;
    private final Label  lblSpeed;

    private final VBox leaderboardBox;

    private final LineChart<Number, Number> chart;
    private final Map<Integer, XYChart.Series<Number, Number>> seriesMap = new LinkedHashMap<>();
    private static final int MAX_CHART_POINTS = 200;

    private Consumer<Integer> onGenerate;   // générer N espèces
    private Runnable          onStart;
    private Runnable          onStop;
    private IntConsumer       onAdvance;
    private Runnable          onContinuous;
    private Consumer<Double>  onSpeedChange;

    public CompetitionPanel() {
        super(8);
        setPadding(new Insets(12));
        setPrefWidth(260);
        setStyle("-fx-background-color:" + UIConstants.BG_PANEL + ";"
               + "-fx-border-color:" + UIConstants.BORDER + ";-fx-border-width:0 0 0 1;");

        Label title = new Label("COMPÉTITION");
        title.setStyle("-fx-text-fill:" + UIConstants.ACCENT_GREEN
                     + ";-fx-font-size:18;-fx-font-weight:bold;");
        Label sub = new Label("Évolution multi-espèces");
        sub.setStyle("-fx-text-fill:" + UIConstants.TEXT_MUTED + ";-fx-font-size:10;");

        spnCount   = new Spinner<>(2, 9, 4);
        spnCount.setEditable(true);
        spnCount.setPrefWidth(70);

        btnGenerate = new Button("⚡ Générer");
        btnGenerate.setStyle("-fx-background-color:#00ff8820;-fx-border-color:#00ff88;"
                           + "-fx-text-fill:#00ff88;-fx-font-weight:bold;-fx-border-width:1;"
                           + "-fx-border-radius:3;-fx-background-radius:3;-fx-cursor:hand;");
        btnGenerate.setOnAction(e -> { if (onGenerate != null) onGenerate.accept(spnCount.getValue()); });

        btnStart = new Button("▶ Lancer");
        btnStart.setStyle("-fx-background-color:#4488ff20;-fx-border-color:#4488ff;"
                        + "-fx-text-fill:#4488ff;-fx-font-weight:bold;-fx-border-width:1;"
                        + "-fx-border-radius:3;-fx-background-radius:3;-fx-cursor:hand;");
        btnStart.setDisable(true);
        btnStart.setOnAction(e -> { if (onStart != null) onStart.run(); });

        btnStop = new Button("■ Stop");
        btnStop.setStyle("-fx-background-color:#ff335520;-fx-border-color:#ff3355;"
                       + "-fx-text-fill:#ff3355;-fx-font-weight:bold;-fx-border-width:1;"
                       + "-fx-border-radius:3;-fx-background-radius:3;-fx-cursor:hand;");
        btnStop.setDisable(true);
        btnStop.setOnAction(e -> { if (onStop != null) onStop.run(); });

        HBox genRow = new HBox(6, new Label("Espèces :"), spnCount, btnGenerate);
        genRow.setStyle("-fx-alignment:center-left;");
        ((Label)genRow.getChildren().get(0))
            .setStyle("-fx-text-fill:" + UIConstants.TEXT_MUTED + ";-fx-font-size:11;");

        HBox ctrlRow = new HBox(6, btnStart, btnStop);
        ctrlRow.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btnStart, Priority.ALWAYS);
        HBox.setHgrow(btnStop,  Priority.ALWAYS);
        btnStart.setMaxWidth(Double.MAX_VALUE);
        btnStop.setMaxWidth(Double.MAX_VALUE);

        btnN1   = navBtn("+1");
        btnN5   = navBtn("+5");
        btnN10  = navBtn("+10");
        btnN100 = navBtn("+100");
        btnCont = new Button("∞ Continu");
        styleContBtn(btnCont);
        btnCont.setMaxWidth(Double.MAX_VALUE);

        setNavEnabled(false);

        btnN1.setOnAction  (e -> { if (onAdvance != null) onAdvance.accept(1);   });
        btnN5.setOnAction  (e -> { if (onAdvance != null) onAdvance.accept(5);   });
        btnN10.setOnAction (e -> { if (onAdvance != null) onAdvance.accept(10);  });
        btnN100.setOnAction(e -> { if (onAdvance != null) onAdvance.accept(100); });
        btnCont.setOnAction(e -> { if (onContinuous != null) onContinuous.run(); });

        lblNavStatus = new Label("Générez des espèces pour commencer.");
        lblNavStatus.setStyle("-fx-text-fill:" + UIConstants.TEXT_MUTED
                            + ";-fx-font-size:10;-fx-wrap-text:true;");
        lblNavStatus.setWrapText(true);

        GridPane navGrid = new GridPane();
        navGrid.setHgap(4); navGrid.setVgap(4);
        navGrid.add(btnN1, 0, 0); navGrid.add(btnN5,   1, 0);
        navGrid.add(btnN10,0, 1); navGrid.add(btnN100, 1, 1);
        ColumnConstraints cc = new ColumnConstraints(); cc.setPercentWidth(50);
        navGrid.getColumnConstraints().addAll(cc, cc);

        speedSlider = new Slider(0.05, 3.0, 0.30);
        speedSlider.setMaxWidth(Double.MAX_VALUE);
        speedSlider.setShowTickMarks(true);
        speedSlider.setMajorTickUnit(1.0);

        lblSpeed = new Label("×0.30");
        lblSpeed.setStyle("-fx-text-fill:" + UIConstants.ACCENT_AMBER + ";-fx-font-weight:bold;");
        speedSlider.valueProperty().addListener((o, ov, nv) -> {
            lblSpeed.setText(String.format("×%.2f", nv.doubleValue()));
            if (onSpeedChange != null) onSpeedChange.accept(nv.doubleValue());
        });
        HBox speedRow = new HBox(6, new Label("Vitesse :"), lblSpeed);
        speedRow.setStyle("-fx-alignment:center-left;");
        ((Label)speedRow.getChildren().get(0))
            .setStyle("-fx-text-fill:" + UIConstants.TEXT_MUTED + ";-fx-font-size:11;");

        leaderboardBox = new VBox(3);
        leaderboardBox.setStyle("-fx-background-color:" + UIConstants.BG_DARK
                              + ";-fx-padding:6;-fx-border-color:" + UIConstants.BORDER
                              + ";-fx-border-width:1;");

        NumberAxis xAxis = new NumberAxis(); xAxis.setLabel("Génération");
        NumberAxis yAxis = new NumberAxis(); yAxis.setLabel("Best fitness (m)");
        xAxis.setForceZeroInRange(false); xAxis.setAutoRanging(true);
        yAxis.setAutoRanging(true);
        chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle("Évolution comparative");
        chart.setCreateSymbols(false);
        chart.setAnimated(false);
        chart.setPrefHeight(220);
        chart.setStyle("-fx-background-color:transparent;");

        ScrollPane scroll = new ScrollPane(leaderboardBox);
        scroll.setFitToWidth(true);
        scroll.setMaxHeight(220);
        scroll.setStyle("-fx-background:" + UIConstants.BG_DARK
                      + ";-fx-background-color:" + UIConstants.BG_DARK + ";");

        getChildren().addAll(
            title, sub, sep(),
            section("ESPÈCES"), genRow, ctrlRow, sep(),
            section("NAVIGATION"), navGrid, btnCont, lblNavStatus, sep(),
            section("VITESSE AFFICHAGE"), speedRow, speedSlider, sep(),
            section("CLASSEMENT"), scroll, sep(),
            section("GRAPHIQUE"), chart
        );
    }

    public void updateLeaderboard(List<SpeciesResult> results) {
        leaderboardBox.getChildren().clear();
        double maxFit = results.stream().mapToDouble(SpeciesResult::getBestFitness).max().orElse(1.0);
        for (SpeciesResult r : results) {
            leaderboardBox.getChildren().add(buildLeaderRow(r, maxFit));
        }
    }

    public void addChartPoint(SpeciesResult r) {
        XYChart.Series<Number, Number> series = seriesMap.computeIfAbsent(
            r.getSpeciesIndex(), idx -> {
                XYChart.Series<Number, Number> s = new XYChart.Series<>();
                s.setName(r.getName());
                chart.getData().add(s);
                javafx.application.Platform.runLater(() -> {
                    if (s.getNode() != null) {
                        s.getNode().setStyle("-fx-stroke:" + r.getColor() + ";");
                    }
                });
                return s;
            });

        series.getData().add(new XYChart.Data<>(r.getGeneration(), r.getBestFitness()));
        if (series.getData().size() > MAX_CHART_POINTS) series.getData().remove(0);
    }

    public void clearChart() {
        chart.getData().clear();
        seriesMap.clear();
    }

    public void setNavEnabled(boolean enabled) {
        btnN1.setDisable(!enabled); btnN5.setDisable(!enabled);
        btnN10.setDisable(!enabled); btnN100.setDisable(!enabled);
        btnCont.setDisable(!enabled);
    }

    public void setNavStatus(String msg) { lblNavStatus.setText(msg); }
    public void setStartEnabled(boolean e) { btnStart.setDisable(!e); }
    public void setStopEnabled(boolean e)  { btnStop.setDisable(!e);  }

    public void setOnGenerate(Consumer<Integer> c)   { onGenerate   = c; }
    public void setOnStart(Runnable r)               { onStart      = r; }
    public void setOnStop(Runnable r)                { onStop       = r; }
    public void setOnAdvance(IntConsumer c)          { onAdvance    = c; }
    public void setOnContinuous(Runnable r)          { onContinuous = r; }
    public void setOnSpeedChange(Consumer<Double> c) { onSpeedChange = c; }

    private HBox buildLeaderRow(SpeciesResult r, double maxFit) {
        String rankIcon = r.getRank() == 1 ? "🥇" : r.getRank() == 2 ? "🥈"
                        : r.getRank() == 3 ? "🥉" : "#" + r.getRank();
        Circle dot = new Circle(6, Color.web(r.getColor()));
        Label rankLbl = new Label(rankIcon);
        rankLbl.setStyle("-fx-font-size:13;");
        rankLbl.setPrefWidth(28);

        Label nameLbl = new Label(r.getName());
        nameLbl.setStyle("-fx-text-fill:" + r.getColor()
                       + ";-fx-font-size:10;-fx-font-weight:bold;");
        nameLbl.setPrefWidth(100);
        nameLbl.setEllipsisString("…");

        Label fitLbl = new Label(String.format("%.3fm", r.getBestFitness()));
        fitLbl.setStyle("-fx-text-fill:" + UIConstants.ACCENT_CYAN
                      + ";-fx-font-weight:bold;-fx-font-size:11;");
        fitLbl.setPrefWidth(58);

        Label genLbl = new Label("G" + r.getGeneration());
        genLbl.setStyle("-fx-text-fill:" + UIConstants.TEXT_MUTED + ";-fx-font-size:9;");

        double barMaxW = 80.0;
        double barW    = maxFit > 0 ? Math.max(2, r.getBestFitness() / maxFit * barMaxW) : 2;
        Rectangle bar  = new Rectangle(barW, 5);
        bar.setFill(Color.web(r.getColor(), 0.65));

        VBox nameAndBar = new VBox(1, nameLbl, bar);
        nameAndBar.setPrefWidth(106);

        HBox row = new HBox(4, rankLbl, dot, nameAndBar, fitLbl, genLbl);
        row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        row.setStyle("-fx-padding:3 0;");
        return row;
    }

    private static Button navBtn(String text) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-background-color:#0d1e30;-fx-border-color:#1e4060;"
                 + "-fx-text-fill:#00d4ff;-fx-font-size:12;-fx-font-weight:bold;"
                 + "-fx-border-width:1;-fx-border-radius:3;-fx-background-radius:3;-fx-cursor:hand;");
        return b;
    }

    private static void styleContBtn(Button b) {
        b.setStyle("-fx-background-color:#4488ff18;-fx-border-color:#4488ff;"
                 + "-fx-text-fill:#4488ff;-fx-font-weight:bold;-fx-border-width:1;"
                 + "-fx-border-radius:3;-fx-background-radius:3;-fx-cursor:hand;");
    }

    private static Label section(String t) {
        Label l = new Label(t);
        l.setStyle("-fx-text-fill:" + UIConstants.TEXT_MUTED
                 + ";-fx-font-size:10;-fx-font-weight:bold;-fx-padding:4 0 0 0;");
        return l;
    }

    private static Separator sep() {
        Separator s = new Separator(); s.setPadding(new Insets(2)); return s;
    }
}
