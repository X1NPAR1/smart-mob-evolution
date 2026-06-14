# Architecture

Smart Mob Evolution is a service-oriented Fabric mod with a strict thread-ownership model. This
document describes the data flow, threading and key components.

## High-level data flow

```
[Player action]
      │  (server thread, Fabric callbacks / mixin)
      ▼
ObserverService  ──submit──►  lock-free queue (ConcurrentLinkedQueue)
                                      │  (analytics thread)
                                      ▼
                              AsyncAnalyticsWorker ──► AnalyticsService
                                                          │ mutates profiles
                                                          ▼
                                                   EvolutionService
                                              (EI, pattern locks, decay)
                                                          │ publishes
                                                          ▼
                                                  GoalWeightProvider
                                                          ▲  (server thread, lock-free read)
                                                          │
                                                 SMEGoal subclasses (mob AI)
```

## Thread ownership

| Concern | Owner thread | Mechanism |
|---------|--------------|-----------|
| Event capture | Server | Fabric callbacks + two minimal mixins |
| Event queue | Both | `ConcurrentLinkedQueue` (lock-free) |
| Analysis & EI computation | Analytics | Single daemon thread, `MIN_PRIORITY+1` |
| Goal weights | Analytics writes / Server reads | `ConcurrentHashMap` with whole-map copy-on-write per player |
| Global state | Analytics writes / Server reads | `volatile` index + atomic counters |

**Invariant:** the server thread never waits on the analytics thread. If analytics is behind,
mobs use the last-known (stale but safe) weights.

## Components

- **`SMEServices`** — composition root and the only mutable static singleton. Wires services in
  dependency order and resolves difficulty hard caps from the running server.
- **`ObserverService`** — bounded lock-free queue; sheds oldest events under overflow.
- **`AnalyticsService` / `AsyncAnalyticsWorker`** — drain the queue in bounded batches, apply
  events to profiles, and flush evolution recomputation on a fixed cadence.
- **`EvolutionService`** — owns global + per-player data, computes the Evolution Index, enforces
  caps, runs results through `FairnessValidator`, and publishes goal weights.
- **`WeightedScorer` / `PatternDetector` / `EvolutionIndexCalculator`** — pure, Minecraft-free,
  unit-tested decision logic.
- **`GoalWeightProvider`** — read-heavy, single-writer weight store.
- **`ai.goals.*`** — six evolved `Goal` subclasses, each weight-gated and fail-safe.
- **`ai.coordination.*`** — `MobCoordinationService`, `CoordinationGroup` (weak-ref members),
  `RoleAssigner`; forms capped groups per target player and assigns complementary roles. Runs on
  the server thread on a staggered cadence.
- **`analytics.ThreatAssessor` + `ThreatScore`** — per-player threat scoring (pure core is unit
  tested) for fair pressure distribution; does not override vanilla target selection.
- **`observer.*`** — combat/sleep event observers (lazy-resolving registrars) plus sampled
  movement/inventory/base-structure/co-op observers ticked on self-gating cadences.
- **`performance.SpatialCache`** — chunk-resolution hostile-density index, refreshed staggered.
- **`network.*` + `debug.DebugOverlayService` + client `DebugOverlayHud`** — opt-in S2C overlay.
- **`persistence.*` + `data.codec.*` + `data.migration.*`** — versioned NBT persistence.
- **`performance.TickBudgetManager`** — emergency-throttle guard.

## Mixin strategy

Mixins are used surgically, only where no Fabric callback exists:

- **`MobEntityAccessor`** — read-only `@Accessor` for the protected `goalSelector`, so goals can
  be injected from `ServerEntityEvents.ENTITY_LOAD` (covering every mob subclass uniformly).
- **`ServerPlayerEntityMixin`** — `@Inject` at the head of `damage` to observe shield blocking,
  the one combat signal not cleanly exposed by a callback.

## Fairness Doctrine

Enforced in `FairnessValidator` before any weights are published:

1. Globally disabled adaptation categories are stripped.
2. Weights are clamped to `[0, 1]` — they can only *layer* behaviour, never weaken the player.
3. Each `GoalType` must declare a player-discoverable counter (asserted by tests).
4. Difficulty hard caps and per-day decay bound long-term adaptation; Peaceful disables it.
