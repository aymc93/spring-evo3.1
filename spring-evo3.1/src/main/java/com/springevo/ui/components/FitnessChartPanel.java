package com.springevo.ui.components;

import com.springevo.model.GenerationSnapshot;
import com.springevo.ui.util.UIConstants;
import javafx.scene.chart.*;
import javafx.scene.layout.VBox;

public class FitnessChartPanel extends VBox {

    private static final int MAX_POINTS = 300;

    private final LineChart<Number, Number> fitnessChart;
    private final XYChart.Series<Number, Number> seriesBest;
    private final XYChart.Series<Number, Number> seriesAvg;
    private final XYChart.Series<Number, Number> seriesMedian;
    private final XYChart.Series<Number, Number> seriesWorst;

    private final BarChart<String, Number>        popChart;
    private final XYChart.Series<String, Number>  seriesPop;

    public FitnessChartPanel() {
        super(6);
        setStyle("-fx-background-color: " + UIConstants.BG_DARK + ";");

        seriesBest   = series("Meilleur");
        seriesAvg    = series("Moyenne");
        seriesMedian = series("Médiane");
        seriesWorst  = series("Pire");
        fitnessChart = buildLineChart("Fitness par génération", "Génération", "Distance (m)",
                                      seriesBest, seriesAvg, seriesMedian, seriesWorst);
        fitnessChart.setPrefHeight(220);

        seriesPop = new XYChart.Series<>();
        seriesPop.setName("Population");
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis   yAxis = new NumberAxis();
        xAxis.setLabel("Individu (trié)");
        yAxis.setLabel("Fitness (m)");
        popChart = new BarChart<>(xAxis, yAxis);
        popChart.getData().add(seriesPop);
        popChart.setTitle("Distribution de la population courante");
        popChart.setAnimated(false);
        popChart.setLegendVisible(false);
        popChart.setPrefHeight(180);
        popChart.setBarGap(0);
        popChart.setCategoryGap(1);
        popChart.setStyle("-fx-background-color: transparent;");

        getChildren().addAll(fitnessChart, popChart);
    }

    public void update(GenerationSnapshot snap) {
        int g = snap.getGeneration();
        addPoint(seriesBest,   g, snap.getBestFitness());
        addPoint(seriesAvg,    g, snap.getAvgFitness());
        addPoint(seriesMedian, g, snap.getMedianFitness());
        addPoint(seriesWorst,  g, Math.max(0, snap.getWorstFitness()));

        double[] fitnesses = snap.getAllFitnesses();
        seriesPop.getData().clear();
        int step = Math.max(1, fitnesses.length / 40); // max 40 barres
        for (int i = 0; i < fitnesses.length; i += step) {
            seriesPop.getData().add(new XYChart.Data<>(String.valueOf(i), Math.max(0, fitnesses[i])));
        }

        int size = seriesPop.getData().size();
        for (int i = 0; i < size; i++) {
            double ratio = (double) i / Math.max(1, size - 1);
            String color = ratio < 0.2 ? UIConstants.ACCENT_GREEN
                         : ratio > 0.8 ? UIConstants.ACCENT_RED
                         : UIConstants.ACCENT_BLUE;
            XYChart.Data<String, Number> d = seriesPop.getData().get(i);
            if (d.getNode() != null)
                d.getNode().setStyle("-fx-bar-fill: " + color + "60;");
        }
    }

    public void clear() {
        seriesBest.getData().clear();
        seriesAvg.getData().clear();
        seriesMedian.getData().clear();
        seriesWorst.getData().clear();
        seriesPop.getData().clear();
    }

    @SafeVarargs
    private LineChart<Number, Number> buildLineChart(
        String title, String xLabel, String yLabel,
        XYChart.Series<Number, Number>... series) {

        NumberAxis xAxis = new NumberAxis();
        NumberAxis yAxis = new NumberAxis();
        xAxis.setLabel(xLabel);
        yAxis.setLabel(yLabel);
        xAxis.setForceZeroInRange(false);
        xAxis.setAutoRanging(true);
        yAxis.setAutoRanging(true);

        LineChart<Number, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle(title);
        chart.setCreateSymbols(false);
        chart.setAnimated(false);
        chart.setLegendVisible(true);
        chart.setStyle("-fx-background-color: transparent;");

        for (var s : series) chart.getData().add(s);
        return chart;
    }

    private XYChart.Series<Number, Number> series(String name) {
        var s = new XYChart.Series<Number, Number>();
        s.setName(name);
        return s;
    }

    private void addPoint(XYChart.Series<Number, Number> s, int x, double y) {
        s.getData().add(new XYChart.Data<>(x, y));
        if (s.getData().size() > MAX_POINTS) s.getData().remove(0);
    }
}
