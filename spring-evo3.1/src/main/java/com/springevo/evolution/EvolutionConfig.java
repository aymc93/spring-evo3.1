package com.springevo.evolution;

public final class EvolutionConfig {

    private final int    populationSize;
    private final double eliteRatio;
    private final double crossoverRatio;
    private final double mutationRatio;
    private final double randomRatio;
    private final double singlePointCrossoverProb;
    private final long   seed;

    private EvolutionConfig(Builder b) {
        this.populationSize           = b.populationSize;
        this.eliteRatio               = b.eliteRatio;
        this.crossoverRatio           = b.crossoverRatio;
        this.mutationRatio            = b.mutationRatio;
        this.randomRatio              = b.randomRatio;
        this.singlePointCrossoverProb = b.singlePointCrossoverProb;
        this.seed                     = b.seed;
    }

    public static EvolutionConfig defaults() { return new Builder().build(); }

    public int eliteCount()     { return Math.max(1, (int)(populationSize * eliteRatio));     }
    public int crossoverCount() { return (int)(populationSize * crossoverRatio); }
    public int mutationCount()  { return (int)(populationSize * mutationRatio);  }
    public int randomCount()    {
        return populationSize - eliteCount() - crossoverCount() - mutationCount();
    }

    public int    getPopulationSize()           { return populationSize;           }
    public double getEliteRatio()               { return eliteRatio;               }
    public double getCrossoverRatio()           { return crossoverRatio;           }
    public double getMutationRatio()            { return mutationRatio;            }
    public double getRandomRatio()              { return randomRatio;              }
    public double getSinglePointCrossoverProb() { return singlePointCrossoverProb; }
    public long   getSeed()                     { return seed;                     }

    public static class Builder {
        private int    populationSize           = 60;
        private double eliteRatio               = 0.10;  // 10% élites
        private double crossoverRatio           = 0.50;  // 50% croisements
        private double mutationRatio            = 0.30;  // 30% mutations
        private double randomRatio              = 0.10;  // 10% aléatoires
        private double singlePointCrossoverProb = 0.30;  // 30% single-point
        private long   seed                     = 12345L;

        public Builder populationSize(int v)           { populationSize = v;           return this; }
        public Builder eliteRatio(double v)            { eliteRatio = v;               return this; }
        public Builder crossoverRatio(double v)        { crossoverRatio = v;           return this; }
        public Builder mutationRatio(double v)         { mutationRatio = v;            return this; }
        public Builder seed(long v)                    { seed = v;                     return this; }
        public EvolutionConfig build()                 { return new EvolutionConfig(this); }
    }
}
