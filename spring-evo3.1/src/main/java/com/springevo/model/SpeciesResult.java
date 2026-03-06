package com.springevo.model;

public final class SpeciesResult {

    private final int      speciesIndex;
    private final Topology topology;
    private final int      generation;
    private final double   bestFitness;    // meilleur absolu de cette espèce
    private final double   genBestFitness; // meilleur de la génération courante
    private final double   avgFitness;
    private final Genome   bestGenome;
    private final long     evalTimeMs;
    private final int      rank;           // rang dans la compétition (1 = premier)

    public SpeciesResult(int speciesIndex, Topology topology,
                         int generation, double bestFitness, double genBestFitness,
                         double avgFitness, Genome bestGenome, long evalTimeMs, int rank) {
        this.speciesIndex   = speciesIndex;
        this.topology       = topology;
        this.generation     = generation;
        this.bestFitness    = bestFitness;
        this.genBestFitness = genBestFitness;
        this.avgFitness     = avgFitness;
        this.bestGenome     = bestGenome;
        this.evalTimeMs     = evalTimeMs;
        this.rank           = rank;
    }

    public int      getSpeciesIndex()   { return speciesIndex;   }
    public Topology getTopology()       { return topology;       }
    public int      getGeneration()     { return generation;     }
    public double   getBestFitness()    { return bestFitness;    }
    public double   getGenBestFitness() { return genBestFitness; }
    public double   getAvgFitness()     { return avgFitness;     }
    public Genome   getBestGenome()     { return bestGenome;     }
    public long     getEvalTimeMs()     { return evalTimeMs;     }
    public int      getRank()           { return rank;           }
    public String   getName()           { return topology.getName();  }
    public String   getColor()          { return topology.getColor(); }
}
