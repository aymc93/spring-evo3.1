package com.springevo.model;

import java.util.Random;


public final class MuscleGene {

    public static final double MIN_AMPLITUDE  = 0.00;
    public static final double MAX_AMPLITUDE  = 0.40;  // 40% de la longueur au repos
    public static final double MIN_FREQUENCY  = 0.30;  // Hz
    public static final double MAX_FREQUENCY  = 4.00;  // Hz
    // La phase est dans [0, 2π]

    public static final double MUTATION_RATE           = 0.20;  // 20% de chance par gène
    public static final double MUTATION_AMPLITUDE_STD  = 0.05;
    public static final double MUTATION_FREQUENCY_STD  = 0.30;
    public static final double MUTATION_PHASE_STD      = 0.40;  // radians


    private final double amplitude;
    private final double frequency;
    private final double phase;

    public MuscleGene(double amplitude, double frequency, double phase) {
        this.amplitude = clamp(amplitude, MIN_AMPLITUDE, MAX_AMPLITUDE);
        this.frequency = clamp(frequency, MIN_FREQUENCY, MAX_FREQUENCY);
        this.phase     = ((phase % (2 * Math.PI)) + 2 * Math.PI) % (2 * Math.PI); // mod [0,2π]
    }

    public static MuscleGene random(Random rng) {
        return new MuscleGene(
            MIN_AMPLITUDE + rng.nextDouble() * (MAX_AMPLITUDE - MIN_AMPLITUDE),
            MIN_FREQUENCY + rng.nextDouble() * (MAX_FREQUENCY - MIN_FREQUENCY),
            rng.nextDouble() * 2 * Math.PI
        );
    }

    public static MuscleGene passive(double frequency) {
        return new MuscleGene(0.0, frequency, 0.0);
    }

    public double targetLength(double restLength, double time) {
        return restLength * (1.0 + amplitude * Math.sin(2 * Math.PI * frequency * time + phase));
    }

    public double activation(double time) {
        return amplitude > 0
            ? Math.sin(2 * Math.PI * frequency * time + phase)
            : 0.0;
    }

    public MuscleGene mutate(Random rng) {
        double a = amplitude;
        double f = frequency;
        double p = phase;
        if (rng.nextDouble() < MUTATION_RATE) a += rng.nextGaussian() * MUTATION_AMPLITUDE_STD;
        if (rng.nextDouble() < MUTATION_RATE) f += rng.nextGaussian() * MUTATION_FREQUENCY_STD;
        if (rng.nextDouble() < MUTATION_RATE) p += rng.nextGaussian() * MUTATION_PHASE_STD;
        return new MuscleGene(a, f, p);
    }

    public double getAmplitude() { return amplitude; }
    public double getFrequency() { return frequency; }
    public double getPhase()     { return phase;     }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    @Override
    public String toString() {
        return String.format("Gene{amp=%.2f, freq=%.2f Hz, phase=%.2f rad}",
            amplitude, frequency, phase);
    }
}
