package com.springevo.physics;

import com.springevo.model.*;
import java.util.Arrays;

public class CreatureFactory {

    public static final int    NUM_MASSES     = 6;
    public static final int    NUM_SPRINGS    = 11;
    public static final double SEG_W          = 0.25;
    public static final double SEG_H          = 0.28;
    public static final double GROUND_OFFSET  = 0.06;

    private final PhysicsConfig config;

    private final Topology defaultTopology;

    public CreatureFactory(PhysicsConfig config) {
        this.config           = config;
        this.defaultTopology  = buildDefaultTopology();
    }

    public Creature create(Genome genome, int generation, double offsetX) {
        return createWithTopology(genome, generation, defaultTopology, offsetX);
    }

    public Creature create(Genome genome, int generation) {
        return create(genome, generation, 0.0);
    }


    public Creature createWithTopology(Genome genome, int generation,
                                       Topology topology, double offsetX) {
        if (genome.size() != topology.geneCount())
            throw new IllegalArgumentException(
                "Genome size " + genome.size() + " ≠ topology gene count " + topology.geneCount()
                + " pour " + topology.getName());

        Mass[]   masses  = buildMasses(topology, offsetX);
        Spring[] springs = buildSprings(topology, masses, genome);
        return new Creature(masses, springs, genome, generation);
    }

    public Creature createWithTopology(Genome genome, int generation, Topology topology) {
        return createWithTopology(genome, generation, topology, 0.0);
    }

    private Mass[] buildMasses(Topology topo, double offsetX) {
        double ground = config.getGroundY() + GROUND_OFFSET;
        double m      = config.getPointMass();

        Mass[] masses = new Mass[topo.massCount()];
        for (int i = 0; i < topo.massCount(); i++) {
            masses[i] = new Mass(offsetX + topo.posX(i), ground + topo.posY(i), m);
        }
        return masses;
    }

    private Spring[] buildSprings(Topology topo, Mass[] masses, Genome genome) {
        double k = config.getSpringStiffness();
        double c = config.getSpringDamping();

        Spring[] springs = new Spring[topo.springCount()];
        int geneIdx = 0;

        for (int i = 0; i < topo.springCount(); i++) {
            int ia = topo.springA(i);
            int ib = topo.springB(i);
            double restLen = dist(masses[ia], masses[ib]);

            MuscleGene gene = null;
            if (topo.isMuscle(i)) {
                gene = genome.getGene(geneIdx++);
            }
            double stiffness = topo.isMuscle(i) ? k : k * 2.2;
            springs[i] = new Spring(ia, ib, restLen, stiffness, c, gene);
        }
        return springs;
    }

    private Topology buildDefaultTopology() {
        double W = SEG_W, H = SEG_H;
        double[] px = { 0,   W,   W*2, 0,   W,   W*2 };
        double[] py = { H,   H,   H,   0,   0,   0   };

        int[] sA = { 0,1, 1,2, 3,4, 4,5, 0,3, 1,4, 2,5, 0,4, 1,5, 1,3, 2,4 };
        int[] sB = { 1,2, 2,3, 4,5, 5,0, 3,4, 4,5, 5,0, 4,5, 5,0, 3,4, 4,5 };

        int[] sa2 = {0,1,3,4,0,1,2,0,1,1,2};
        int[] sb2 = {1,2,4,5,3,4,5,4,5,3,4};
        boolean[] muscle = new boolean[11];
        Arrays.fill(muscle, true);

        return new Topology(px, py, sa2, sb2, muscle, "Grille 2×3", "#00ff88");
    }

    private static double dist(Mass a, Mass b) {
        double dx = a.x - b.x, dy = a.y - b.y;
        return Math.sqrt(dx*dx + dy*dy);
    }

    public static int numGenes() { return NUM_SPRINGS; }
    public Topology getDefaultTopology() { return defaultTopology; }
}
