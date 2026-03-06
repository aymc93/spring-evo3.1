package com.springevo.simulation;

import com.springevo.evolution.DiversityMetric;
import com.springevo.evolution.EvolutionConfig;
import com.springevo.evolution.GeneticAlgorithm;
import com.springevo.model.*;
import com.springevo.observer.EvolutionObserver;
import com.springevo.physics.*;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.DoubleConsumer;

public class EvolutionEngine {

    private final PhysicsConfig    physicsConfig;
    private final EvolutionConfig  evoConfig;
    private final PhysicsWorld     physicsWorld;
    private final CreatureFactory  factory;
    private final Topology         topology;
    private final GeneticAlgorithm ga;

    private final AtomicReference<Genome> currentBestGenome = new AtomicReference<>();
    private final AtomicReference<Genome> lastGenBestGenome = new AtomicReference<>();
    private volatile double  allTimeBestFitness = Double.NEGATIVE_INFINITY;
    private final AtomicInteger currentGeneration = new AtomicInteger(0);
    private final AtomicBoolean running           = new AtomicBoolean(false);
    private final AtomicBoolean paused            = new AtomicBoolean(false);

    private final Semaphore generationSemaphore = new Semaphore(0);
    private volatile boolean continuousMode = false;

    private HallOfFame  hallOfFame    = null;
    private String      speciesLabel  = "Solo";
    private String      speciesColor  = "#00ff88";

    private DoubleConsumer onDiversity = null;

    private final List<EvolutionObserver> observers = new CopyOnWriteArrayList<>();
    private Thread evolutionThread;

    public EvolutionEngine(PhysicsConfig pc, EvolutionConfig ec, Topology topology) {
        this.physicsConfig = pc; this.evoConfig = ec;
        this.physicsWorld  = new PhysicsWorld(pc);
        this.factory       = new CreatureFactory(pc);
        this.topology      = (topology != null) ? topology : factory.getDefaultTopology();
        this.ga            = new GeneticAlgorithm(ec, factory, this.topology);
    }

    public EvolutionEngine(PhysicsConfig pc, EvolutionConfig ec) { this(pc, ec, null); }

    public void setTerrain(Terrain t) { physicsWorld.setTerrain(t); }
    public void setWind(Wind w)       { physicsWorld.setWind(w);    }
    public void setHallOfFame(HallOfFame h, String lbl, String col) { hallOfFame=h; speciesLabel=lbl; speciesColor=col; }
    public void setOnDiversity(DoubleConsumer c) { onDiversity = c; }

    public void start() {
        if (running.get()) return;
        running.set(true); paused.set(false);
        evolutionThread = new Thread(this::runEvolution, "evo-" + topology.getName());
        evolutionThread.setDaemon(true); evolutionThread.start();
    }

    public void pause()  { paused.set(true);  }
    public void resume() { paused.set(false); }

    public void stop() {
        running.set(false); paused.set(false);
        generationSemaphore.release(1_000_000);
        if (evolutionThread != null) evolutionThread.interrupt();
        notifyObservers(o -> o.onStopped());
    }

    public void advanceGenerations(int n) { continuousMode=false; generationSemaphore.release(n); }

    public void setContinuousMode(boolean c) {
        continuousMode = c;
        if (c) generationSemaphore.release(1_000_000);
    }

    private void runEvolution() {
        Creature[] pop = ga.createInitialPopulation(0);

        while (running.get() && !Thread.currentThread().isInterrupted()) {
            while (paused.get() && running.get()) {
                try { Thread.sleep(50); } catch (InterruptedException e) { return; }
            }
            if (!running.get()) break;
            try { generationSemaphore.acquire(1); } catch (InterruptedException e) { return; }
            if (!running.get()) break;

            int gen = currentGeneration.get();
            final int initPopLen = pop.length;
            notifyObservers(o -> o.onGenerationEvalStart(gen, initPopLen));
            long t0 = System.currentTimeMillis();

            final Creature[] currentPop = pop;
            final int popLen = currentPop.length;
            for (int i = 0; i < popLen; i++) {
                if (!running.get()) return;
                final int idx = i;
                notifyObservers(o -> o.onCreatureEvalStart(idx, popLen));
                evaluate(currentPop[i]);
            }

            double diversity = DiversityMetric.compute(currentPop);
            if (onDiversity != null) onDiversity.accept(diversity);

            GenerationSnapshot snap = GenerationSnapshot.from(gen, currentPop, System.currentTimeMillis()-t0);
            if (snap.getBestFitness() > allTimeBestFitness) {
                allTimeBestFitness = snap.getBestFitness();
                currentBestGenome.set(snap.getBestGenome());
            }
            lastGenBestGenome.set(snap.getBestGenome());

            if (hallOfFame != null && snap.getBestGenome() != null)
                hallOfFame.offer(snap.getBestGenome(), topology,
                    snap.getBestFitness(), gen, speciesLabel+" Gén."+gen, speciesColor);

            notifyObservers(o -> o.onGenerationComplete(snap));
            currentGeneration.incrementAndGet();
            Creature[] next = ga.evolve(currentPop, currentGeneration.get());
            pop = next;
        }
    }

    private void evaluate(Creature creature) {
        double dt = physicsConfig.getTimeStep(), t = 0;
        for (int i = 0; i < physicsConfig.settleSteps(); i++) { physicsWorld.step(creature,t); t+=dt; }
        double x0 = creature.computeCenterX();
        for (int i = 0; i < physicsConfig.evalSteps(); i++) {
            physicsWorld.step(creature,t); t+=dt;
            if (!creature.isValid()) { creature.setFitness(0); return; }
        }
        creature.setFitness(Math.max(0, creature.computeCenterX()-x0
            + (creature.computeCenterY()>0.05?0.01:0)));
    }

    public void addObserver(EvolutionObserver o)    { observers.add(o);    }
    public void removeObserver(EvolutionObserver o) { observers.remove(o); }

    @FunctionalInterface private interface OA { void call(EvolutionObserver o); }
    private void notifyObservers(OA a) {
        for (EvolutionObserver o : observers) { try { a.call(o); } catch (Exception ignored) {} }
    }

    public Genome   getCurrentBestGenome()  { return currentBestGenome.get(); }
    public Genome   getLastGenBestGenome()  { return lastGenBestGenome.get(); }
    public double   getAllTimeBestFitness() { return allTimeBestFitness;       }
    public int      getCurrentGeneration() { return currentGeneration.get();  }
    public boolean  isRunning()            { return running.get();            }
    public boolean  isPaused()             { return paused.get();             }
    public boolean  isContinuousMode()     { return continuousMode;           }
    public Topology getTopology()          { return topology;                 }
    public PhysicsWorld    getPhysicsWorld()  { return physicsWorld;  }
    public PhysicsConfig   getPhysicsConfig() { return physicsConfig; }
    public EvolutionConfig getEvoConfig()     { return evoConfig;     }
    public CreatureFactory getFactory()       { return factory;       }
}
