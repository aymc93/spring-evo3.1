# Spring-Evo 🧬

> Évolution de créatures 2D par systèmes masse-ressort (Spring-Mass System)

---

## Architecture

```
com/springevo/
├── Main.java                              ← Point d'entrée
│
├── model/                                 ← Données pures (aucune dépendance UI)
│   ├── Vec2.java                          ← Record vecteur 2D immuable
│   ├── Mass.java                          ← Point masse (position, vitesse, force)
│   ├── Spring.java                        ← Ressort-muscle entre deux masses
│   ├── MuscleGene.java                    ← Gène : amplitude, fréquence, phase
│   ├── Genome.java                        ← Tableau de MuscleGenes + crossover/mutation
│   ├── Creature.java                      ← Masses + Ressorts + Génome
│   └── GenerationSnapshot.java            ← Snapshot immuable d'une génération
│
├── physics/
│   ├── PhysicsConfig.java                 ← Paramètres physiques (Builder)
│   ├── PhysicsWorld.java                  ← Moteur physique (1 step = 8 phases)
│   └── CreatureFactory.java               ← Topologie 2×3 + instanciation
│
├── evolution/
│   ├── EvolutionConfig.java               ← Paramètres GA (Builder)
│   └── GeneticAlgorithm.java              ← Sélection + Croisement + Mutation
│
├── simulation/
│   └── EvolutionEngine.java               ← Thread de fond + orchestration générations
│
├── observer/
│   └── EvolutionObserver.java             ← Interface Observer (GoF)
│
└── ui/
    ├── MainApp.java                        ← Application JavaFX
    ├── components/
    │   ├── WorldCanvas.java               ← Canvas animé (60fps, physique 120Hz)
    │   ├── FitnessChartPanel.java         ← Graphiques fitness + histogramme
    │   └── ControlPanel.java              ← Boutons + KPI + Inspecteur génome
    └── util/
        └── UIConstants.java               ← Design system (dark bioluminescent)
```

---

## Prérequis

```bash
java --version   # Java 21+
mvn --version    # Maven 3.8+
```

## Lancer

```bash
cd spring-evo
mvn javafx:run          # Lance directement
mvn package             # Fat-JAR → java -jar target/spring-evo-1.0.0.jar
```

---

## La physique

### Topologie (fixe — 6 masses, 11 ressorts-muscles)

```
[0]──[1]──[2]   ← rangée haute
 |╲  |╲  |╲
 | ╲ | ╲ | ╲     Chaque trait = 1 muscle
 |  ╲|  ╲|  ╲
[3]──[4]──[5]   ← rangée basse (pattes)
```

### Cycle physique par tick (120 Hz)

1. Reset des forces accumulées
2. Gravité : `F_y = m × g`
3. Forces ressorts/muscles :
   `F = k × (len - targetLen) + c × v_rel`
4. Intégration semi-implicite d'Euler
5. Amortissement de l'air
6. Collision sol + friction

### Formule muscle

```
targetLen(t) = restLen × (1 + A × sin(2π × f × t + φ))
```

| Paramètre | Plage | Rôle |
|---|---|---|
| A (amplitude) | [0, 0.4] | Amplitude d'oscillation |
| f (fréquence) | [0.3, 4] Hz | Vitesse de battement |
| φ (phase) | [0, 2π] | Décalage temporel (coordination) |

---

## L'algorithme génétique

### Stratégie de reproduction (60 créatures)

| Catégorie | % | Opération |
|---|---|---|
| Élites | 10% | Copie intacte des meilleurs |
| Croisement | 50% | Uniforme ou single-point + mutation légère |
| Mutation | 30% | Sélection par tournoi + mutation gaussienne |
| Aléatoires | 10% | Génomes complètement nouveaux (diversité) |

### Sélection : Tournoi de taille 3
→ Choisit 3 individus au hasard, retourne le meilleur.

### Fitness
```
fitness = x_final - x_initial    (distance parcourue en mètres)
```
Évaluée après 1s de stabilisation + 8s d'évaluation.

---

## Étendre le projet

### Modifier la topologie
→ `CreatureFactory.java` : changer les paires de masses et `NUM_SPRINGS`

### Modifier la physique
→ `PhysicsConfig.java` : raideur, friction, amortissement, timestep

### Modifier la sélection
→ `GeneticAlgorithm.java` : taille du tournoi, ratios élite/croisement

### Ajouter un nouveau type de mutation
→ `Genome.java` + `MuscleGene.java` : nouvelle méthode `mutateXxx()`
