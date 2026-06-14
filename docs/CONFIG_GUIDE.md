# Configuration Guide

The config file is generated at `config/smart-mob-evolution.json` on first server start. It is
loaded fail-safe: a corrupt or partial file falls back to defaults rather than crashing.

## `evolution`

| Key | Default | Range | Effect |
|-----|---------|-------|--------|
| `globalEvolutionRate` | `1.0` | ≥ 0 | Multiplier for world-wide EI accumulation (`0` = frozen). |
| `playerEvolutionRate` | `1.0` | ≥ 0 | Multiplier for per-player EI accumulation. |
| `globalDecayRate` | `0.01` | ≥ 0 | Global EI lost per in-game day. |
| `playerDecayRate` | `0.05` | ≥ 0 | Player EI lost per in-game day. |
| `patternLockThreshold` | `5` | ≥ 1 | Observations needed to seed full-confidence patterns. |
| `patternLockDurationDays` | `7` | ≥ 1 | In-game days before an unreinforced pattern expires. |

## `balancing`

Difficulty hard caps (the EI can never exceed these):

| Key | Default |
|-----|---------|
| `maxGlobalEiEasy` / `maxPlayerEiEasy` | `20` / `30` |
| `maxGlobalEiNormal` / `maxPlayerEiNormal` | `70` / `80` |
| `maxGlobalEiHard` / `maxPlayerEiHard` | `100` / `100` |

Peaceful disables the system entirely.

Category toggles:

| Key | Default |
|-----|---------|
| `enableCombatAdaptation` | `true` |
| `enableStructuralAdaptation` | `true` |
| `enableSleepDisruption` | `false` |
| `enableCoopIsolationTactics` | `true` |
| `enableRangedCountering` | `true` |
| `enableFlanking` | `true` |

## `performance`

| Key | Default | Effect |
|-----|---------|--------|
| `tickBudgetHardCeilingMs` | `8.0` | SME overhead that trips emergency throttle. |
| `tickBudgetSoftTargetMs` | `2.0` | Target overhead; sustained breaches are logged. |
| `maxEventsPerTick` | `100` | Observer queue drain bound. |
| `maxCoordinationGroups` | `20` | Active coordination group cap. |
| `maxGroupSize` | `4` | Mobs per coordination group. |
| `asyncAnalyticsEnabled` | `true` | Disable only for debugging. |

## `debug`

| Key | Default | Effect |
|-----|---------|--------|
| `debugOverlayDefault` | `false` | Show the debug overlay by default. |
| `logLevel` | `"INFO"` | SME log verbosity. |
| `performanceLogging` | `false` | Periodic performance metric logging. |

## Recommended presets

- **Casual / family server:** `playerEvolutionRate = 0.5`, `enableSleepDisruption = false`.
- **Survival (default):** ship defaults.
- **Hardcore:** Hard difficulty, `playerEvolutionRate = 1.5`, all categories enabled.
