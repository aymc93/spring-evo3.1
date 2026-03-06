package com.springevo.ui;

import com.springevo.evolution.EvolutionConfig;
import com.springevo.model.*;
import com.springevo.observer.EvolutionObserver;
import com.springevo.physics.*;
import com.springevo.simulation.EvolutionEngine;
import com.springevo.ui.components.*;
import com.springevo.ui.util.UIConstants;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Orientation;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class MainApp extends Application {

    private PhysicsConfig   physicsConfig;
    private EvolutionConfig evoConfig;
    private final HallOfFame hallOfFame = new HallOfFame();

    private EvolutionEngine soloEngine;
    private WorldCanvas     soloCanvas;
    private FitnessChartPanel soloChart;
    private ControlPanel    soloPanel;
    private EmgPanel        emgPanel;
    private boolean         soloStarted  = false;
    private double          soloAllBest  = 0;
    private Terrain         soloTerrain  = Terrain.flat();

    private com.springevo.simulation.CompetitionEngine compEngine;
    private com.springevo.ui.components.CompetitionCanvas compCanvas;
    private com.springevo.ui.components.CompetitionPanel  compPanel;
    private boolean         compStarted = false;
    private final com.springevo.physics.TopologyGenerator topoGen = new com.springevo.physics.TopologyGenerator(99L);

    private HallOfFameCanvas hofCanvas;

    @Override
    public void start(Stage stage) {
        physicsConfig = new PhysicsConfig.Builder()
            .gravity(-9.81).groundFriction(0.65)
            .springStiffness(650).springDamping(14)
            .settleTime(1.0).evalDuration(8.0).build();

        evoConfig = new EvolutionConfig.Builder()
            .populationSize(60).eliteRatio(0.10)
            .crossoverRatio(0.50).mutationRatio(0.30).seed(42L).build();

        Tab soloTab = new Tab("⚗  SOLO",        buildSoloView());  soloTab.setClosable(false);
        Tab compTab = new Tab("⚔  COMPÉTITION", buildCompView());  compTab.setClosable(false);
        Tab hofTab  = new Tab("🏆  HALL OF FAME",buildHofView());   hofTab.setClosable(false);

        hofTab.setOnSelectionChanged(e -> { if (hofTab.isSelected()) hofCanvas.refresh(hallOfFame); });

        TabPane tabs = new TabPane(soloTab, compTab, hofTab);
        tabs.setTabMinWidth(145);
        tabs.setStyle("-fx-background-color:" + UIConstants.BG_DARK + ";");

        Scene scene = new Scene(tabs, 1360, 900);
        scene.getStylesheets().add("data:text/css,"
            + UIConstants.css().replace("\n"," ").replace("\"","'"));

        stage.setTitle("Spring-Evo — Évolution par systèmes masse-ressort");
        stage.setScene(scene);
        stage.setMinWidth(1000); stage.setMinHeight(700);
        stage.setOnCloseRequest(e -> shutdown());
        stage.show();
    }

    private HBox buildSoloView() {
        soloCanvas = new WorldCanvas(physicsConfig);
        soloChart  = new FitnessChartPanel();
        emgPanel   = new EmgPanel();
        soloPanel  = buildSoloPanel();
        soloCanvas.setEmgPanel(emgPanel);

        ScrollPane chartScroll = new ScrollPane(soloChart);
        chartScroll.setFitToWidth(true);
        chartScroll.setStyle("-fx-background:"+UIConstants.BG_DARK+";-fx-background-color:"+UIConstants.BG_DARK+";");

        VBox canvasStack = new VBox(0, soloCanvas, emgPanel);
        VBox.setVgrow(soloCanvas, Priority.ALWAYS);
        emgPanel.setPrefHeight(140); emgPanel.setMaxHeight(140);

        SplitPane split = new SplitPane(canvasStack, chartScroll);
        split.setOrientation(Orientation.VERTICAL);
        split.setDividerPositions(0.62);
        split.setStyle("-fx-background-color:"+UIConstants.BG_DARK+";");

        createSoloEngine();
        HBox root = new HBox(0, split, soloPanel);
        HBox.setHgrow(split, Priority.ALWAYS);
        return root;
    }

    private ControlPanel buildSoloPanel() {
        ControlPanel cp = new ControlPanel();

        cp.setOnStart(() -> {
            if (!soloStarted) {
                soloStarted = true;
                cp.setStarted(true); cp.setNavEnabled(true);
                cp.setNavStatus("Moteur prêt — cliquez +1 pour démarrer.");
                soloEngine.start();
            } else if (soloEngine.isPaused()) {
                soloEngine.resume(); cp.setPaused(false);
            }
        });

        cp.setOnPause(() -> { soloEngine.pause(); cp.setPaused(true); });

        cp.setOnReset(() -> {
            soloEngine.stop(); soloStarted=false; soloAllBest=0;
            createSoloEngine(); soloChart.clear(); emgPanel.reset();
            cp.setStarted(false); cp.setPaused(false);
            cp.setNavEnabled(false); cp.setNavStatus("Réinitialisé.");
        });

        cp.setOnAdvance(n -> {
            cp.setNavEnabled(false);
            cp.setNavStatus("Calcul de "+n+" gén...");
            soloEngine.advanceGenerations(n);
        });

        cp.setOnContinuous(() -> {
            soloEngine.setContinuousMode(true);
            cp.setNavEnabled(false);
            cp.setNavStatus("Mode continu — Pause pour arrêter.");
        });

        cp.setOnSpeedChange(s -> soloCanvas.setTimeScale(s));

        cp.setOnTerrainChange(preset -> {
            soloTerrain = Terrain.fromPreset(preset);
            soloEngine.setTerrain(soloTerrain);
            soloCanvas.setTerrain(soloTerrain);
            cp.setNavStatus("Terrain : "+preset.label+" — relancez une génération.");
        });

        cp.setOnGhostToggle(on -> soloCanvas.setShowGhost(on));

        return cp;
    }

    private void createSoloEngine() {
        if (soloEngine != null) soloEngine.removeObserver(soloObs);
        soloEngine = new EvolutionEngine(physicsConfig, evoConfig);
        soloEngine.setTerrain(soloTerrain);
        soloEngine.setHallOfFame(hallOfFame, "Solo", "#00ff88");
        soloEngine.setOnDiversity(div -> Platform.runLater(() -> soloPanel.updateDiversity(div)));
        soloEngine.addObserver(soloObs);
    }

    private final EvolutionObserver soloObs = new EvolutionObserver() {
        @Override public void onGenerationComplete(GenerationSnapshot snap) {
            soloAllBest = Math.max(soloAllBest, snap.getBestFitness());
            final double best = soloAllBest;
            final Genome genome = snap.getBestGenome();

            Platform.runLater(() -> {
                soloChart.update(snap);
                soloPanel.update(snap, best);

                if (genome != null) {
                    soloCanvas.showGenome(genome, snap.getGeneration(), snap.getBestFitness(), best);
                    soloCanvas.setGhostGenome(soloEngine.getCurrentBestGenome());
                }

                if (!soloEngine.isContinuousMode()) {
                    soloPanel.setNavEnabled(true);
                    soloPanel.setNavStatus(String.format(
                        "Gén. %d terminée — best: %.3fm", snap.getGeneration(), snap.getBestFitness()));
                } else {
                    soloPanel.setNavStatus(String.format(
                        "Continu — Gén. %d | %.3fm", snap.getGeneration(), snap.getBestFitness()));
                }
            });
        }
        @Override public void onGenerationEvalStart(int gen, int pop) {
            Platform.runLater(() -> soloPanel.setStatus("Gén."+gen+" — évaluation de "+pop+" créatures..."));
        }
        @Override public void onCreatureEvalStart(int idx, int total) {
            Platform.runLater(() -> soloPanel.setEvalProgress(idx, total));
        }
        @Override public void onStopped() {
            Platform.runLater(() -> { soloStarted=false; soloPanel.setStarted(false); soloPanel.setNavEnabled(false); });
        }
    };

    private HBox buildCompView() {
        compCanvas = new com.springevo.ui.components.CompetitionCanvas(physicsConfig);
        compPanel  = buildCompPanel();
        HBox root = new HBox(0, compCanvas, compPanel);
        HBox.setHgrow(compCanvas, Priority.ALWAYS);
        return root;
    }

    private com.springevo.ui.components.CompetitionPanel buildCompPanel() {
        com.springevo.ui.components.CompetitionPanel cp = new com.springevo.ui.components.CompetitionPanel();

        cp.setOnGenerate(count -> {
            if (compStarted) { compEngine.stop(); compStarted=false; }
            compCanvas.clearAll(); cp.clearChart();
            cp.setNavEnabled(false); cp.setStartEnabled(true); cp.setStopEnabled(false);
            cp.setNavStatus(count+" espèces générées — cliquez Lancer.");

            var topos = topoGen.generateBatch(count);
            compEngine = new com.springevo.simulation.CompetitionEngine(physicsConfig, evoConfig, topos);

            compEngine.setOnRoundComplete(results -> Platform.runLater(() -> {
                cp.updateLeaderboard(results);
                for (var r : results) {
                    if (r.getBestGenome() != null)
                        hallOfFame.offer(r.getBestGenome(), r.getTopology(),
                            r.getBestFitness(), r.getGeneration(),
                            r.getName()+" Gén."+r.getGeneration(), r.getColor());
                }
                if (!compEngine.isContinuousMode()) {
                    cp.setNavEnabled(true);
                    if (!results.isEmpty()) {
                        var leader = results.get(0);
                        cp.setNavStatus(String.format("Gén.%d — 🥇 %s (%.3fm)",
                            leader.getGeneration(), leader.getName(), leader.getBestFitness()));
                    }
                }
            }));

            compEngine.setOnSpeciesGenComplete(r -> Platform.runLater(() -> {
                cp.addChartPoint(r);
                compCanvas.updateSpecies(r.getSpeciesIndex(), r.getTopology(),
                    r.getBestGenome(), r.getGeneration(), r.getBestFitness(), r.getRank());
            }));

            compEngine.setOnStatus(msg -> Platform.runLater(() -> cp.setNavStatus(msg)));
        });

        cp.setOnStart(() -> {
            if (compEngine==null) { cp.setNavStatus("Générez d'abord des espèces !"); return; }
            compStarted=true; cp.setStartEnabled(false); cp.setStopEnabled(true);
            cp.setNavStatus("Moteur prêt — cliquez +1 pour lancer.");
            compEngine.start(); cp.setNavEnabled(true);
        });

        cp.setOnStop(() -> {
            if (compEngine!=null) compEngine.stop();
            compStarted=false; cp.setStartEnabled(true); cp.setStopEnabled(false);
            cp.setNavEnabled(false); cp.setNavStatus("Arrêté.");
        });

        cp.setOnAdvance(n -> {
            if (!compStarted||compEngine==null) return;
            cp.setNavEnabled(false);
            cp.setNavStatus("Calcul de "+n+" gén...");
            compEngine.advanceRound(n);
        });

        cp.setOnContinuous(() -> {
            if (!compStarted||compEngine==null) return;
            compEngine.setContinuousMode(true);
            cp.setNavEnabled(false); cp.setNavStatus("Mode continu — Stop pour arrêter.");
        });

        cp.setOnSpeedChange(s -> compCanvas.setTimeScale(s));
        return cp;
    }

    private Pane buildHofView() {
        hofCanvas = new HallOfFameCanvas(physicsConfig);

        VBox info = new VBox(10);
        info.setPrefWidth(220);
        info.setStyle("-fx-background-color:"+UIConstants.BG_PANEL
                    +";-fx-border-color:"+UIConstants.BORDER+";-fx-border-width:0 0 0 1;"
                    +"-fx-padding:16;");

        Label title = new Label("🏆 HALL OF FAME");
        title.setStyle("-fx-text-fill:"+UIConstants.ACCENT_GREEN+";-fx-font-size:16;-fx-font-weight:bold;");
        Label sub = new Label("Les 8 meilleurs champions\nde tous les temps");
        sub.setStyle("-fx-text-fill:"+UIConstants.TEXT_MUTED+";-fx-font-size:11;-fx-wrap-text:true;");
        sub.setWrapText(true);

        Separator sep = new Separator();
        sep.setStyle("-fx-padding:4;");

        Label howTo = new Label("""
            Jouez dans SOLO ou COMPÉTITION pour remplir le Hall of Fame.
            
            Les champions apparaissent automatiquement ici à chaque nouvelle génération.
            
            Chaque cellule rejoue en boucle la meilleure simulation de son champion.
            
            Le trail arc-en-ciel montre la vitesse instantanée (bleu=lent, rouge=rapide).
            """);
        howTo.setStyle("-fx-text-fill:"+UIConstants.TEXT_MUTED+";-fx-font-size:10;-fx-wrap-text:true;");
        howTo.setWrapText(true);

        Button btnRefresh = new Button("↻  Rafraîchir");
        btnRefresh.setStyle("-fx-background-color:#00ff8820;-fx-border-color:#00ff88;"
                          +"-fx-text-fill:#00ff88;-fx-font-weight:bold;-fx-border-width:1;"
                          +"-fx-border-radius:3;-fx-background-radius:3;-fx-cursor:hand;");
        btnRefresh.setMaxWidth(Double.MAX_VALUE);
        btnRefresh.setOnAction(e -> hofCanvas.refresh(hallOfFame));

        Button btnClear = new Button("✕  Vider");
        btnClear.setStyle("-fx-background-color:#ff335520;-fx-border-color:#ff3355;"
                        +"-fx-text-fill:#ff3355;-fx-border-width:1;"
                        +"-fx-border-radius:3;-fx-background-radius:3;-fx-cursor:hand;");
        btnClear.setMaxWidth(Double.MAX_VALUE);
        btnClear.setOnAction(e -> { hallOfFame.clear(); hofCanvas.refresh(hallOfFame); });

        Label spdLabel = new Label("Vitesse :");
        spdLabel.setStyle("-fx-text-fill:"+UIConstants.TEXT_MUTED+";-fx-font-size:11;");
        Slider spdSlider = new Slider(0.05, 3.0, 0.30); spdSlider.setMaxWidth(Double.MAX_VALUE);
        Label spdVal = new Label("×0.30");
        spdVal.setStyle("-fx-text-fill:"+UIConstants.ACCENT_AMBER+";-fx-font-weight:bold;");
        spdSlider.valueProperty().addListener((o,ov,nv) -> {
            spdVal.setText(String.format("×%.2f", nv.doubleValue()));
            hofCanvas.setTimeScale(nv.doubleValue());
        });

        info.getChildren().addAll(title, sub, sep, howTo,
            new HBox(6, spdLabel, spdVal), spdSlider,
            new Separator(), btnRefresh, btnClear);

        HBox root = new HBox(0, hofCanvas, info);
        HBox.setHgrow(hofCanvas, Priority.ALWAYS);
        return root;
    }

    private void shutdown() {
        if (soloEngine != null) soloEngine.stop();
        if (compEngine != null) compEngine.stop();
        if (soloCanvas != null) soloCanvas.stopTimer();
        if (compCanvas != null) compCanvas.stopTimer();
        if (hofCanvas  != null) hofCanvas.stopTimer();
        if (emgPanel   != null) emgPanel.stopTimer();
        Platform.exit();
    }

    public static void launchApp(String[] args) { launch(args); }
}
