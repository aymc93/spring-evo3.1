package com.springevo.model;


public class Spring {

    public final int indexA;
    public final int indexB;
    public final double restLength;
    public final double stiffness;
    public final double damping;
    public final MuscleGene gene;

    public double strain = 0.0;
    public double currentLength;
    public double activation = 0.0;

    public Spring(int indexA, int indexB,
                  double restLength, double stiffness, double damping,
                  MuscleGene gene) {
        this.indexA      = indexA;
        this.indexB      = indexB;
        this.restLength  = restLength;
        this.stiffness   = stiffness;
        this.damping     = damping;
        this.gene        = gene;
        this.currentLength = restLength;
    }

    public void applyForces(Mass[] masses, double time) {
        Mass ma = masses[indexA];
        Mass mb = masses[indexB];

        double dx = mb.x - ma.x;
        double dy = mb.y - ma.y;
        double len = Math.sqrt(dx*dx + dy*dy);

        if (len < 1e-8) return; // évite la division par zéro

        currentLength = len;

        double targetLen = (gene != null)
            ? gene.targetLength(restLength, time)
            : restLength;

        strain     = (len - targetLen) / restLength;
        activation = (gene != null) ? gene.activation(time) : 0.0;

        double springF = stiffness * (len - targetLen);

        double dvx  = mb.vx - ma.vx;
        double dvy  = mb.vy - ma.vy;
        double vRel = (dvx * dx + dvy * dy) / len;
        double dampF = damping * vRel;
        double totalF = springF + dampF;
        double ux = dx / len;
        double uy = dy / len;

        ma.applyForce( totalF * ux,  totalF * uy);
        mb.applyForce(-totalF * ux, -totalF * uy);
    }

    public Spring withGene(MuscleGene newGene) {
        return new Spring(indexA, indexB, restLength, stiffness, damping, newGene);
    }

    public boolean isMuscle() { return gene != null; }

    @Override
    public String toString() {
        return String.format("Spring[%d↔%d, rest=%.2f, k=%.0f, %s]",
            indexA, indexB, restLength, stiffness,
            gene != null ? gene.toString() : "passive");
    }
}
