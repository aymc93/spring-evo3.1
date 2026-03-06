package com.springevo.evolution;

import com.springevo.model.Creature;
import com.springevo.model.Genome;
import com.springevo.model.MuscleGene;

/**
 * Calcule la diversité génétique d'une population.
 *
 * Méthode : écart-type moyen normalisé sur tous les gènes de tous les individus.
 * Valeur 1.0 = population maximalement diverse (population initiale aléatoire).
 * Valeur 0.0 = tous les individus ont le même génome (convergence totale).
 *
 * Formule :
 *   Pour chaque paramètre gène (amplitude, fréquence, phase) :
 *     σ = écart-type sur la population
 *   diversity = moyenne des (σ / σ_max) normalisés
 *
 * σ_max = plage max de chaque paramètre / 4 (heuristique raisonnable)
 */
public final class DiversityMetric {

    private static final double AMP_RANGE   = 0.4;   // [0, 0.4]
    private static final double FREQ_RANGE  = 3.7;   // [0.3, 4.0]
    private static final double PHASE_RANGE = 6.28;  // [0, 2π]

    private DiversityMetric() {}

    public static double compute(Creature[] population) {
        if (population == null || population.length < 2) return 0;

        int n = population.length;
        Genome ref = population[0].genome;
        int genes = ref.size();
        if (genes == 0) return 0;

        double totalDiversity = 0;
        int paramCount = 0;

        for (int g = 0; g < genes; g++) {
            // Amplitude
            double[] amps   = new double[n];
            double[] freqs  = new double[n];
            double[] phases = new double[n];
            for (int i = 0; i < n; i++) {
                MuscleGene gene = population[i].genome.getGene(g);
                amps  [i] = gene.getAmplitude();
                freqs [i] = gene.getFrequency();
                phases[i] = gene.getPhase();
            }
            totalDiversity += stddev(amps)   / (AMP_RANGE   / 4.0);
            totalDiversity += stddev(freqs)  / (FREQ_RANGE  / 4.0);
            totalDiversity += stddev(phases) / (PHASE_RANGE / 4.0);
            paramCount += 3;
        }

        return Math.min(1.0, totalDiversity / paramCount);
    }

    private static double stddev(double[] values) {
        double mean = 0;
        for (double v : values) mean += v;
        mean /= values.length;
        double var = 0;
        for (double v : values) var += (v - mean) * (v - mean);
        return Math.sqrt(var / values.length);
    }
}
