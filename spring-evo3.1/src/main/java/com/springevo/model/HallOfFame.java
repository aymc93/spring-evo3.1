package com.springevo.model;

import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class HallOfFame {

    public static final int MAX_ENTRIES = 8;

    public static final class Entry {
        public final Genome   genome;
        public final Topology topology;
        public final double   fitness;
        public final int      generation;
        public final String   label;      // ex: "Solo Gén.42" ou "Agile Crabe Gén.7"
        public final String   color;

        public Entry(Genome genome, Topology topology, double fitness,
                     int generation, String label, String color) {
            this.genome     = genome;
            this.topology   = topology;
            this.fitness    = fitness;
            this.generation = generation;
            this.label      = label;
            this.color      = color;
        }
    }

    private final List<Entry>   entries  = new ArrayList<>();
    private final ReentrantLock lock     = new ReentrantLock();
    private double              threshold = 0.0;

    public boolean offer(Genome genome, Topology topology, double fitness,
                         int generation, String label, String color) {
        if (fitness <= 0.001) return false;
        lock.lock();
        try {
            for (Entry e : entries) {
                if (e.generation == generation && e.topology == topology
                    && Math.abs(e.fitness - fitness) < 0.001) return false;
            }

            if (entries.size() < MAX_ENTRIES || fitness > threshold) {
                entries.add(new Entry(genome, topology, fitness, generation, label, color));
                entries.sort(Comparator.comparingDouble((Entry e) -> e.fitness).reversed());
                if (entries.size() > MAX_ENTRIES) entries.remove(entries.size() - 1);
                threshold = entries.isEmpty() ? 0 : entries.get(entries.size() - 1).fitness;
                return true;
            }
            return false;
        } finally {
            lock.unlock();
        }
    }

    public List<Entry> snapshot() {
        lock.lock();
        try { return Collections.unmodifiableList(new ArrayList<>(entries)); }
        finally { lock.unlock(); }
    }

    public void clear() {
        lock.lock(); try { entries.clear(); threshold = 0; } finally { lock.unlock(); }
    }

    public int size() {
        lock.lock(); try { return entries.size(); } finally { lock.unlock(); }
    }
}
