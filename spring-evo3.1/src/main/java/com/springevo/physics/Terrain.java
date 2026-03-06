package com.springevo.physics;

public class Terrain {

    public enum Preset {
        FLAT("Plat",       0.00, 42L),
        DUNES("Dunes",     0.30, 77L),
        HILLS("Collines",  0.60, 13L),
        MOUNTAIN("Montagne", 0.90, 99L),
        DESCENT("Descente",  0.40, 55L);

        public final String label;
        public final double difficulty;
        public final long   seed;
        Preset(String l, double d, long s) { label=l; difficulty=d; seed=s; }
    }

    private static final double X_START   = -2.0;
    private static final double X_END     = 60.0;
    private static final double STEP      = 0.02;
    private static final double FLAT_ZONE = 0.7;

    private final double[] heights;
    private final int      size;
    private final double   difficulty;
    private final long     seed;
    private final Preset   preset;

    public Terrain(double difficulty, long seed) {
        this(difficulty, seed, null);
    }
    public Terrain(double difficulty, long seed, Preset preset) {
        this.difficulty = Math.max(0, Math.min(1, difficulty));
        this.seed       = seed;
        this.preset     = preset;
        this.size       = (int)((X_END - X_START) / STEP) + 1;
        this.heights    = new double[size];
        generate();
    }

    public static Terrain flat()            { return new Terrain(0, 0, Preset.FLAT);     }
    public static Terrain fromPreset(Preset p) {
        return switch (p) {
            case DESCENT -> new DescentTerrain(p.seed);
            default      -> new Terrain(p.difficulty, p.seed, p);
        };
    }

    private void generate() {
        if (difficulty < 0.001) return;
        double s = seed * 0.001 + 1.0;
        double[][] layers = {
            { 0.12 * difficulty, 1.2,  s * 3.1 },
            { 0.06 * difficulty, 2.8,  s * 5.7 },
            { 0.03 * difficulty, 5.5,  s * 8.3 },
            { 0.015* difficulty, 11.0, s * 13.1 },
        };
        for (int i = 0; i < size; i++) {
            double x    = X_START + i * STEP;
            double mask = smoothstep(FLAT_ZONE, FLAT_ZONE + 1.5, x);
            double h    = 0;
            for (double[] l : layers) h += l[0] * Math.sin(l[1] * x + l[2]);
            heights[i] = Math.max(-0.06, h * mask);
        }
    }

    public double getHeight(double x) {
        if (difficulty < 0.001) return 0;
        int idx = worldToIndex(x);
        if (idx <= 0)           return heights[0];
        if (idx >= size - 1)    return heights[size - 1];
        double frac = (x - (X_START + idx * STEP)) / STEP;
        return heights[idx] * (1 - frac) + heights[idx + 1] * frac;
    }

    public double getSlope(double x) {
        if (difficulty < 0.001) return 0;
        double dx = 0.04;
        return (getHeight(x + dx) - getHeight(x - dx)) / (2 * dx);
    }

    public double[] getNormal(double x) {
        double s = getSlope(x);
        double len = Math.sqrt(s * s + 1);
        return new double[]{ -s / len, 1.0 / len };
    }

    public double[][] getProfile(double xLeft, double xRight) {
        int iL = Math.max(0, worldToIndex(xLeft)  - 1);
        int iR = Math.min(size - 1, worldToIndex(xRight) + 1);
        double[][] pts = new double[iR - iL + 1][2];
        for (int i = 0; i <= iR - iL; i++) {
            pts[i][0] = X_START + (iL + i) * STEP;
            pts[i][1] = heights[iL + i];
        }
        return pts;
    }

    public boolean isFlat()           { return difficulty < 0.001; }
    public double  getDifficulty()    { return difficulty;  }
    public Preset  getPreset()        { return preset;      }
    public String  getLabel() {
        return preset != null ? preset.label : String.format("%.0f%%", difficulty * 100);
    }

    private int worldToIndex(double x) { return (int)((x - X_START) / STEP); }
    protected static double smoothstep(double e0, double e1, double x) {
        double t = Math.max(0, Math.min(1, (x - e0) / (e1 - e0)));
        return t * t * (3 - 2 * t);
    }

    private static class DescentTerrain extends Terrain {
        DescentTerrain(long seed) { super(0.35, seed, Preset.DESCENT); }
        @Override public double getHeight(double x) {
            if (x < 0.7) return 0;
            double base = -Math.min(0.30, (x - 0.7) * 0.08);
            double bump = 0.03 * Math.sin(1.8 * x + seed() * 0.002) * smoothstep(1.5, 3.0, x);
            return base + bump;
        }
        @Override public boolean isFlat() { return false; }
        private long seed() { return 55L; }
    }
}
