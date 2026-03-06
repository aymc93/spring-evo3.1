package com.springevo.model;

public class Creature {

    public final Mass[]   masses;
    public final Spring[] springs;
    public final Genome   genome;

    private double initialCenterX;
    private double fitness = 0.0;

    public final int generationId;

    public Creature(Mass[] masses, Spring[] springs, Genome genome, int generationId) {
        this.masses        = masses;
        this.springs       = springs;
        this.genome        = genome;
        this.generationId  = generationId;
        this.initialCenterX = computeCenterX();
    }

    public double computeCenterX() {
        double totalMass = 0, sumX = 0;
        for (Mass m : masses) {
            sumX      += m.x * m.mass;
            totalMass += m.mass;
        }
        return totalMass > 0 ? sumX / totalMass : 0;
    }

    public double computeCenterY() {
        double totalMass = 0, sumY = 0;
        for (Mass m : masses) {
            sumY      += m.y * m.mass;
            totalMass += m.mass;
        }
        return totalMass > 0 ? sumY / totalMass : 0;
    }

    public Vec2 centerOfMass() {
        return new Vec2(computeCenterX(), computeCenterY());
    }

    public void computeFitness() {
        fitness = computeCenterX() - initialCenterX;
    }

    public double getFitness() { return fitness; }
    public void   setFitness(double f) { fitness = f; }

    public boolean isValid() {
        for (Mass m : masses) {
            if (Double.isNaN(m.x) || Double.isNaN(m.y)
             || Double.isInfinite(m.x) || Double.isInfinite(m.y)) return false;
            if (Math.abs(m.vx) > 1000 || Math.abs(m.vy) > 1000) return false;
        }
        return true;
    }

    public long groundContactCount() {
        long count = 0;
        for (Mass m : masses) if (m.onGround) count++;
        return count;
    }

    public double maxHeight() {
        double maxY = Double.NEGATIVE_INFINITY;
        for (Mass m : masses) if (m.y > maxY) maxY = m.y;
        return maxY;
    }

    public double width() {
        double minX = Double.MAX_VALUE, maxX = Double.MIN_VALUE;
        for (Mass m : masses) { minX = Math.min(minX, m.x); maxX = Math.max(maxX, m.x); }
        return maxX - minX;
    }

    @Override
    public String toString() {
        return String.format("Creature{gen=%d, masses=%d, springs=%d, fitness=%.3f m}",
            generationId, masses.length, springs.length, fitness);
    }
}
