package com.springevo.evolution;

import com.springevo.model.*;
import com.springevo.physics.CreatureFactory;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Random;

public class GeneticAlgorithm {

    private final EvolutionConfig  config;
    private final CreatureFactory  factory;
    private final Topology         topology;
    private final Random           rng;

    public GeneticAlgorithm(EvolutionConfig config, CreatureFactory factory, Topology topology) {
        this.config   = config;
        this.factory  = factory;
        this.topology = topology;
        this.rng      = new Random(config.getSeed());
    }


    public Creature[] evolve(Creature[] current, int generation) {
        Creature[] sorted = Arrays.copyOf(current, current.length);
        Arrays.sort(sorted, Comparator.comparingDouble(Creature::getFitness).reversed());

        int popSize    = config.getPopulationSize();
        int eliteN     = config.eliteCount();
        int crossoverN = config.crossoverCount();
        int mutationN  = config.mutationCount();
        int randomN    = Math.max(0, popSize - eliteN - crossoverN - mutationN);

        Creature[] next = new Creature[popSize];
        int idx = 0;

        // élites
        for (int i = 0; i < eliteN && idx < popSize; i++, idx++)
            next[idx] = factory.createWithTopology(sorted[i].genome, generation, topology);

        // croisement
        for (int i = 0; i < crossoverN && idx < popSize; i++, idx++) {
            Genome pA = tournamentSelect(sorted).genome;
            Genome pB = tournamentSelect(sorted).genome;
            Genome child = rng.nextDouble() < config.getSinglePointCrossoverProb()
                ? pA.crossoverSinglePoint(pB, rng) : pA.crossover(pB, rng);
            next[idx] = factory.createWithTopology(child.mutate(rng), generation, topology);
        }

        // mutation
        for (int i = 0; i < mutationN && idx < popSize; i++, idx++) {
            Genome mutant = tournamentSelect(sorted).genome.mutate(rng);
            next[idx] = factory.createWithTopology(mutant, generation, topology);
        }

        // aléatoires
        for (int i = 0; i < randomN && idx < popSize; i++, idx++) {
            Genome fresh = Genome.random(topology.geneCount(), rng);
            next[idx] = factory.createWithTopology(fresh, generation, topology);
        }

        return next;
    }

    public Creature[] createInitialPopulation(int generation) {
        int n = config.getPopulationSize();
        Creature[] pop = new Creature[n];
        for (int i = 0; i < n; i++) {
            Genome g = Genome.random(topology.geneCount(), rng);
            pop[i]   = factory.createWithTopology(g, generation, topology);
        }
        return pop;
    }

    private Creature tournamentSelect(Creature[] sorted) {
        int n = sorted.length;
        Creature best = null;
        for (int i = 0; i < 3; i++) {
            Creature c = sorted[rng.nextInt(n)];
            if (best == null || c.getFitness() > best.getFitness()) best = c;
        }
        return best;
    }
}
