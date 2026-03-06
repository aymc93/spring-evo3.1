package com.springevo.physics;

public class Wind {

    private final double strength;    // N/kg — force maximale par unité de masse
    private final double seed;

    public static final Wind NONE = new Wind(0, 0);

    public Wind(double strength, long seed) {
        this.strength = strength;
        this.seed     = seed * 0.001;
    }

    public double forceX(double time) {
        if (strength < 1e-6) return 0;
        double w = 0.60 * Math.sin(0.31 * time + seed)
                 + 0.30 * Math.sin(0.83 * time + seed * 2.3)
                 + 0.10 * Math.sin(2.10 * time + seed * 4.7);
        return strength * w;
    }

    public boolean isActive()      { return strength > 1e-6; }
    public double  getStrength()   { return strength; }

    public String label() {
        if (strength < 1e-6) return "Calme";
        if (strength < 1.5)  return "Brise";
        if (strength < 3.0)  return "Vent";
        return "Tempête";
    }
}
