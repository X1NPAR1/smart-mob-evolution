# Changelog

All notable changes to this project are documented here. The format is based on
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-06-14

### Added
- Dual-layer evolution engine (global "intelligence floor" + per-player adaptation, blended 40/60).
- Server-thread observer pipeline feeding a lock-free queue drained by a dedicated analytics thread.
- Behaviour fingerprinting: weapon usage, shield rate, crit rate, retreat frequency, kite distance.
- Pattern-lock detection with confidence growth and time-based expiry.
- Weighted goal scoring with stage gating and the Fairness Doctrine (`FairnessValidator`).
- Evolved `FlankTargetGoal` injected non-destructively via `ServerEntityEvents.ENTITY_LOAD`.
- Difficulty-aware hard caps (Peaceful disables the system entirely) and per-day EI decay.
- Versioned NBT persistence with V1→V2 schema migration.
- Tick-budget guard with automatic emergency throttle and recovery.
- `/sme` operator command tree (`status`, `perf`, `player`, `global reset`).
- Fail-safe config loader (`config/smart-mob-evolution.json`) that falls back to defaults.
- Unit test suite for the evolution index, pattern detector, scorer and fairness validator.

[1.0.0]: https://github.com/X1NPAR1/smart-mob-evolution/releases/tag/v1.0.0
