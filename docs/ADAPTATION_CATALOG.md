# Adaptation Catalog

Every adaptation, its trigger, what players observe, and — per the Fairness Doctrine — how to
counter it. Counters are asserted in code by `FairnessValidator.counterStrategyFor`.

| Adaptation | Trigger | Min stage | What you observe | Counter | Fairness |
|------------|---------|-----------|------------------|---------|----------|
| **Flanking** (`FLANK`) | Low retreat frequency + close kite distance | 1 (Aware) | Mobs circle to your sides instead of charging head-on. | Keep your back to a wall or fight in a corridor. | High — trivially countered by positioning |
| **Evolving melee** (`EVOLVING_MELEE`) | Active combat at any stage | 1 (Aware) | Slightly better attack spacing/timing. | Mix up attack timing; use shield/dodge windows. | High — no stat change, pure movement |
| **Coordinated attack** (`COORDINATED_ATTACK`) | Sword + shield play detected | 2 (Adaptive) | Mobs split roles — one baits your shield, another strikes. | Switch to an axe/offhand or fight mobs one at a time. | Medium — group tactic, single-mob fights unaffected |
| **Wall targeting** (`WALL_TARGETING`) | A base perimeter is detected | 2 (Adaptive) | Mobs pressure perimeter gaps rather than wandering off. | Light and reinforce gaps; add a second wall line. | High — only uses vanilla mob capability |
| **Sleep disruption** (`SLEEP_DISRUPTION`) | Regular bed use detected (off by default) | 2 (Adaptive) | Spawn/noise pressure rises near your usual sleep time. | Vary your schedule or clear spawns before resting. | High — never prevents sleeping; off by default |
| **Seek cover** (`SEEK_COVER`) | Bow/crossbow-heavy play | 3 (Tactical) | Mobs break line of sight using cover. | Close the distance or flush them out. | High — pure positioning against ranged play |

## Fairness guarantees

- No adaptation increases mob health, damage, speed or range.
- Every weight is clamped to `[0, 1]`; adaptations only *add* behaviour.
- All adaptations are bounded by difficulty hard caps and decay over time.
- A brand-new player on an evolved world starts at personal EI 0 and faces only the slow global
  floor.

## Stage thresholds

| Stage | EI range | Name |
|-------|----------|------|
| 0 | 0–10 | Vanilla |
| 1 | 10–30 | Aware |
| 2 | 30–55 | Adaptive |
| 3 | 55–80 | Tactical |
| 4 | 80–100 | Evolved |
