package com.springevo.physics;

import com.springevo.model.Topology;

import java.util.*;

public class TopologyGenerator {

    private static final double GROUND_Y_MAX    = 0.12;  // masse "au sol" si y < cette valeur
    private static final double BODY_MAX_W      = 0.62;  // largeur max du corps (m)
    private static final double BODY_MAX_H      = 0.48;  // hauteur max du corps (m)
    private static final double MIN_SPRING_LEN  = 0.05;  // longueur minimale d'un ressort
    private static final double EXTRA_EDGE_DIST = 0.40;  // distance max pour ajouter un ressort bonus
    private static final double MUSCLE_RATIO    = 0.65;  // fraction des ressorts qui sont des muscles

    private static final String[] PALETTE = {
        "#00ff88", "#00d4ff", "#ffb700", "#ff4488", "#bb88ff",
        "#ff6633", "#33ffcc", "#ffee44", "#88ccff", "#ff88aa"
    };

    private static final String[] ADJ = {
        "Agile","Lourd","Fluide","Rigide","Élastique","Rapide",
        "Tordu","Compact","Long","Symétrique","Chaotique","Ondulant"
    };
    private static final String[] NOUN = {
        "Marcheur","Rampant","Sauteur","Glisseur","Oscilleur",
        "Trilobite","Serpentin","Poulpe","Crabe","Mille-Pattes"
    };

    private final Random rng;

    public TopologyGenerator(long seed) { this.rng = new Random(seed); }
    public TopologyGenerator()          { this.rng = new Random();      }

    public Topology generate(int colorIndex) {
        Topology topo;
        int attempts = 0;
        do {
            topo = tryGenerate(colorIndex);
            attempts++;
        } while (topo == null && attempts < 50);

        return topo != null ? topo : generateFallback(colorIndex);
    }

    public List<Topology> generateBatch(int count) {
        List<Topology> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) list.add(generate(i % PALETTE.length));
        return list;
    }

    private Topology tryGenerate(int colorIndex) {
        int nMasses = 3 + rng.nextInt(6); // 3 à 8 masses

        double[] px = new double[nMasses];
        double[] py = new double[nMasses];

        int groundCount = 2 + rng.nextInt(Math.max(1, nMasses / 2));
        groundCount = Math.min(groundCount, nMasses);

        for (int i = 0; i < groundCount; i++) {
            px[i] = rng.nextDouble() * BODY_MAX_W;
            py[i] = 0.04 + rng.nextDouble() * (GROUND_Y_MAX - 0.04);
        }
        for (int i = groundCount; i < nMasses; i++) {
            px[i] = rng.nextDouble() * BODY_MAX_W;
            py[i] = GROUND_Y_MAX + 0.02 + rng.nextDouble() * (BODY_MAX_H - GROUND_Y_MAX);
        }

        double minX = Arrays.stream(px).min().orElse(0);
        for (int i = 0; i < nMasses; i++) px[i] -= minX;

        List<int[]> allEdges = new ArrayList<>();
        for (int a = 0; a < nMasses; a++)
            for (int b = a+1; b < nMasses; b++) {
                double d = dist(px[a], py[a], px[b], py[b]);
                if (d >= MIN_SPRING_LEN)
                    allEdges.add(new int[]{a, b, (int)(d * 1000)});
            }
        allEdges.sort(Comparator.comparingInt(e -> e[2]));

        int[] parent = new int[nMasses];
        for (int i = 0; i < nMasses; i++) parent[i] = i;

        List<int[]> spanningEdges = new ArrayList<>();
        for (int[] edge : allEdges) {
            if (find(parent, edge[0]) != find(parent, edge[1])) {
                union(parent, edge[0], edge[1]);
                spanningEdges.add(new int[]{edge[0], edge[1]});
            }
        }

        if (spanningEdges.size() < nMasses - 1) return null;

        Set<String> edgeSet = new HashSet<>();
        for (int[] e : spanningEdges) edgeSet.add(key(e[0], e[1]));

        List<int[]> bonusEdges = new ArrayList<>();
        for (int a = 0; a < nMasses; a++)
            for (int b = a+1; b < nMasses; b++) {
                if (edgeSet.contains(key(a, b))) continue;
                double d = dist(px[a], py[a], px[b], py[b]);
                if (d >= MIN_SPRING_LEN && d <= EXTRA_EDGE_DIST && rng.nextBoolean())
                    bonusEdges.add(new int[]{a, b, (int)(d * 1000)});
            }

        List<int[]> allSprings = new ArrayList<>(spanningEdges);
        allSprings.addAll(bonusEdges);
        int nSprings = allSprings.size();
        if (nSprings == 0) return null;

        int[] sA = new int[nSprings];
        int[] sB = new int[nSprings];
        double[] lengths = new double[nSprings];
        for (int i = 0; i < nSprings; i++) {
            sA[i] = allSprings.get(i)[0];
            sB[i] = allSprings.get(i)[1];
            lengths[i] = dist(px[sA[i]], py[sA[i]], px[sB[i]], py[sB[i]]);
        }

        boolean[] isMuscle = new boolean[nSprings];

        for (int i = 0; i < spanningEdges.size(); i++) isMuscle[i] = true;

        for (int i = spanningEdges.size(); i < nSprings; i++)
            isMuscle[i] = rng.nextDouble() < MUSCLE_RATIO;

        boolean anyMuscle = false;
        for (boolean m : isMuscle) if (m) { anyMuscle = true; break; }
        if (!anyMuscle) isMuscle[0] = true;

        String name  = ADJ[rng.nextInt(ADJ.length)] + " " + NOUN[rng.nextInt(NOUN.length)];
        String color = PALETTE[colorIndex % PALETTE.length];

        return new Topology(px, py, sA, sB, isMuscle, name, color);
    }

    private Topology generateFallback(int colorIndex) {
        double[] px = { 0,    0.25, 0,    0.25 };
        double[] py = { 0.06, 0.06, 0.30, 0.30 };
        int[]  sA   = { 0, 1, 2, 3, 0, 1 };
        int[]  sB   = { 1, 3, 3, 2, 3, 2 };
        boolean[] m = { true, true, true, true, true, false };
        return new Topology(px, py, sA, sB, m,
            ADJ[rng.nextInt(ADJ.length)] + " Carré",
            PALETTE[colorIndex % PALETTE.length]);
    }

    private int find(int[] p, int x) { return p[x] == x ? x : (p[x] = find(p, p[x])); }
    private void union(int[] p, int a, int b) { p[find(p, a)] = find(p, b); }

    private static double dist(double x1, double y1, double x2, double y2) {
        double dx = x1-x2, dy = y1-y2;
        return Math.sqrt(dx*dx + dy*dy);
    }
    private static String key(int a, int b) { return a + "," + b; }
}
