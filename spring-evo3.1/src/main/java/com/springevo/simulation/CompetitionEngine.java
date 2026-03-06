package com.springevo.simulation;

import com.springevo.evolution.EvolutionConfig;
import com.springevo.model.*;
import com.springevo.observer.EvolutionObserver;
import com.springevo.physics.PhysicsConfig;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

public class CompetitionEngine {

    private final PhysicsConfig   physicsConfig;
    private final EvolutionConfig evoConfig;
    private final List<Topology>  topologies;

    private final List<EvolutionEngine> engines = new ArrayList<>();

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicInteger completedThisRound = new AtomicInteger(0);
    private volatile int speciesCount = 0;

    private final Map<Integer, SpeciesResult> latestResults = new ConcurrentHashMap<>();
    private final Map<Integer, Double>        allTimeBests  = new ConcurrentHashMap<>();

    private Consumer<List<SpeciesResult>> onRoundComplete;
    private Consumer<SpeciesResult>       onSpeciesGenComplete;
    private Consumer<String>              onStatus;

    public CompetitionEngine(PhysicsConfig physicsConfig, EvolutionConfig evoConfig,
                             List<Topology> topologies) {
        this.physicsConfig = physicsConfig;
        this.evoConfig     = evoConfig;
        this.topologies    = Collections.unmodifiableList(new ArrayList<>(topologies));
    }

    public void start() {
        if (running.get()) return;
        running.set(true);
        speciesCount = topologies.size();

        engines.clear();
        latestResults.clear();
        allTimeBests.clear();

        for (int i = 0; i < speciesCount; i++) {
            Topology topo = topologies.get(i);
            EvolutionConfig speciesConfig = new EvolutionConfig.Builder()
                .populationSize(evoConfig.getPopulationSize())
                .eliteRatio(evoConfig.getEliteRatio())
                .crossoverRatio(evoConfig.getCrossoverRatio())
                .mutationRatio(evoConfig.getMutationRatio())
                .seed(evoConfig.getSeed() + i * 997L)
                .build();

            EvolutionEngine eng = new EvolutionEngine(physicsConfig, speciesConfig, topo);
            final int speciesIdx = i;

            eng.addObserver(new EvolutionObserver() {
                @Override
                public void onGenerationComplete(GenerationSnapshot snap) {
                    handleGenComplete(speciesIdx, snap, eng);
                }
                @Override public void onGenerationEvalStart(int gen, int popSize) {
                    if (onStatus != null)
                        onStatus.accept(String.format("[%s] Gén. %d — évaluation...",
                            topo.getName(), gen));
                }
            });

            engines.add(eng);
            eng.start();
        }
        emit("Compétition démarrée — " + speciesCount + " espèces prêtes.");
    }

    public void advanceRound(int generations) {
        if (!running.get()) return;
        for (EvolutionEngine eng : engines) eng.advanceGenerations(generations);
    }

    public boolean isContinuousMode() { return !engines.isEmpty() && engines.get(0).isContinuousMode(); }
    public void setContinuousMode(boolean continuous) {
        for (EvolutionEngine eng : engines) eng.setContinuousMode(continuous);
    }

    public void pause()  { engines.forEach(EvolutionEngine::pause);  }
    public void resume() { engines.forEach(EvolutionEngine::resume); }

    public void stop() {
        running.set(false);
        engines.forEach(EvolutionEngine::stop);
        engines.clear();
        emit("Compétition arrêtée.");
    }

    private void handleGenComplete(int speciesIdx, GenerationSnapshot snap, EvolutionEngine eng) {
        double prev = allTimeBests.getOrDefault(speciesIdx, 0.0);
        double best = Math.max(prev, snap.getBestFitness());
        allTimeBests.put(speciesIdx, best);

        SpeciesResult result = new SpeciesResult(
            speciesIdx,
            eng.getTopology(),
            snap.getGeneration(),
            best,
            snap.getBestFitness(),
            snap.getAvgFitness(),
            snap.getBestGenome(),
            snap.getEvalTimeMs(),
            0
        );
        latestResults.put(speciesIdx, result);

        if (onSpeciesGenComplete != null) onSpeciesGenComplete.accept(result);

        int done = completedThisRound.incrementAndGet();
        if (done % speciesCount == 0) {
            fireRoundComplete();
        }
    }

    private void fireRoundComplete() {
        List<SpeciesResult> results = new ArrayList<>(latestResults.values());
        results.sort(Comparator.comparingDouble(SpeciesResult::getBestFitness).reversed());
        List<SpeciesResult> ranked = new ArrayList<>();
        for (int r = 0; r < results.size(); r++) {
            SpeciesResult s = results.get(r);
            ranked.add(new SpeciesResult(
                s.getSpeciesIndex(), s.getTopology(), s.getGeneration(),
                s.getBestFitness(), s.getGenBestFitness(), s.getAvgFitness(),
                s.getBestGenome(), s.getEvalTimeMs(), r + 1
            ));
        }
        if (onRoundComplete != null) onRoundComplete.accept(ranked);
    }

    public void setOnRoundComplete(Consumer<List<SpeciesResult>> cb)  { onRoundComplete = cb; }
    public void setOnSpeciesGenComplete(Consumer<SpeciesResult> cb)   { onSpeciesGenComplete = cb; }
    public void setOnStatus(Consumer<String> cb)                      { onStatus = cb; }

    public boolean        isRunning()    { return running.get(); }
    public List<Topology> getTopologies(){ return topologies;    }
    public int            speciesCount() { return speciesCount;  }

    private void emit(String msg) { if (onStatus != null) onStatus.accept(msg); }
}
