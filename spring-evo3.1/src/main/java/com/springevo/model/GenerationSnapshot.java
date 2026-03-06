package com.springevo.model;

import java.util.Arrays;

public final class GenerationSnapshot {

    private final int     generation;
    private final double  bestFitness;
    private final double  avgFitness;
    private final double  worstFitness;
    private final double  medianFitness;
    private final Genome  bestGenome;
    private final double[] allFitnesses;   // trié en ordre décroissant
    private final int     populationSize;
    private final long    evalTimeMs;      // temps d'évaluation de cette génération

    public GenerationSnapshot(int generation, double bestFitness, double avgFitness,
                              double worstFitness, double medianFitness,
                              Genome bestGenome, double[] allFitnesses,
                              int populationSize, long evalTimeMs) {
        this.generation    = generation;
        this.bestFitness   = bestFitness;
        this.avgFitness    = avgFitness;
        this.worstFitness  = worstFitness;
        this.medianFitness = medianFitness;
        this.bestGenome    = bestGenome;
        this.allFitnesses  = Arrays.copyOf(allFitnesses, allFitnesses.length);
        this.populationSize = populationSize;
        this.evalTimeMs    = evalTimeMs;
    }

    public static GenerationSnapshot from(int generation, Creature[] population, long evalTimeMs) {
        double[] fitnesses = Arrays.stream(population)
            .mapToDouble(Creature::getFitness)
            .sorted()
            .toArray();

        double[] desc = new double[fitnesses.length];
        for (int i = 0; i < fitnesses.length; i++)
            desc[i] = fitnesses[fitnesses.length - 1 - i];

        double best   = desc.length > 0 ? desc[0] : 0;
        double worst  = desc.length > 0 ? desc[desc.length-1] : 0;
        double avg    = Arrays.stream(desc).average().orElse(0);
        double median = desc.length > 0 ? desc[desc.length / 2] : 0;

        Genome bestGenome = Arrays.stream(population)
            .max((a, b) -> Double.compare(a.getFitness(), b.getFitness()))
            .map(c -> c.genome)
            .orElse(null);

        return new GenerationSnapshot(generation, best, avg, worst, median,
            bestGenome, desc, population.length, evalTimeMs);
    }

    public int      getGeneration()    { return generation;    }
    public double   getBestFitness()   { return bestFitness;   }
    public double   getAvgFitness()    { return avgFitness;    }
    public double   getWorstFitness()  { return worstFitness;  }
    public double   getMedianFitness() { return medianFitness; }
    public Genome   getBestGenome()    { return bestGenome;    }
    public double[] getAllFitnesses()  { return Arrays.copyOf(allFitnesses, allFitnesses.length); }
    public int      getPopulationSize(){ return populationSize;}
    public long     getEvalTimeMs()    { return evalTimeMs;    }

    public double positiveRatio() {
        long pos = Arrays.stream(allFitnesses).filter(f -> f > 0.01).count();
        return populationSize > 0 ? (double) pos / populationSize * 100 : 0;
    }

    @Override
    public String toString() {
        return String.format("Gen%d: best=%.2f avg=%.2f worst=%.2f [%dms]",
            generation, bestFitness, avgFitness, worstFitness, evalTimeMs);
    }
}
