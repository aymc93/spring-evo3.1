package com.springevo.observer;

import com.springevo.model.GenerationSnapshot;

public interface EvolutionObserver {

    void onGenerationComplete(GenerationSnapshot snapshot);

    default void onGenerationEvalStart(int generation, int populationSize) {}

    default void onCreatureEvalStart(int creatureIndex, int total) {}

    default void onStopped() {}

    default void onReset() {}
}
