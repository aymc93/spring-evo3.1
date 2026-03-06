package com.springevo.model;

import java.util.Arrays;
import java.util.Random;

public final class Genome {

    private final MuscleGene[] genes;

    public Genome(MuscleGene[] genes) {
        this.genes = Arrays.copyOf(genes, genes.length);
    }

    public static Genome random(int muscleCount, Random rng) {
        MuscleGene[] genes = new MuscleGene[muscleCount];
        for (int i = 0; i < muscleCount; i++) {
            genes[i] = MuscleGene.random(rng);
        }
        return new Genome(genes);
    }


    public Genome crossover(Genome other, Random rng) {
        if (genes.length != other.genes.length)
            throw new IllegalArgumentException("Genome size mismatch in crossover");
        MuscleGene[] child = new MuscleGene[genes.length];
        for (int i = 0; i < genes.length; i++) {
            child[i] = rng.nextBoolean() ? genes[i] : other.genes[i];
        }
        return new Genome(child);
    }

    /**
     * croisement par point unique : les N premiers gènes viennent de A,
     * les suivants de B.
     */
    public Genome crossoverSinglePoint(Genome other, Random rng) {
        int point = 1 + rng.nextInt(genes.length - 1);
        MuscleGene[] child = new MuscleGene[genes.length];
        for (int i = 0; i < genes.length; i++) {
            child[i] = i < point ? genes[i] : other.genes[i];
        }
        return new Genome(child);
    }

    public Genome mutate(Random rng) {
        MuscleGene[] mutated = new MuscleGene[genes.length];
        for (int i = 0; i < genes.length; i++) {
            mutated[i] = genes[i].mutate(rng);
        }
        return new Genome(mutated);
    }

    public Genome mutateStrong(Random rng, double resetRate) {
        MuscleGene[] mutated = new MuscleGene[genes.length];
        for (int i = 0; i < genes.length; i++) {
            mutated[i] = rng.nextDouble() < resetRate
                ? MuscleGene.random(rng)
                : genes[i].mutate(rng);
        }
        return new Genome(mutated);
    }

    public MuscleGene getGene(int index)  { return genes[index]; }
    public int        size()              { return genes.length;  }
    public MuscleGene[] getGenes()        { return Arrays.copyOf(genes, genes.length); }

    @Override
    public String toString() {
        return "Genome{" + genes.length + " muscles, avg_amp=" +
            String.format("%.2f", Arrays.stream(genes)
                .mapToDouble(MuscleGene::getAmplitude).average().orElse(0)) + "}";
    }
}
