# Contributing to Smart Mob Evolution

Thanks for your interest in improving the mod. This document covers the essentials.

## Development setup

- **Java 21** (Minecraft 1.21.1 requires it).
- Import the Gradle project into IntelliJ IDEA or run `./gradlew genSources` for decompiled
  Minecraft sources.
- `./gradlew runServer` launches a dev server; `./gradlew runClient` a dev client.

## Architecture rules

These are enforced by review (see [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)):

1. **The server thread never blocks on analytics.** All heavy work goes through the observer
   queue to the analytics thread.
2. **The analytics thread never touches a Minecraft object.** It works only with the mod's own
   data model.
3. **Vanilla goals are never removed.** Evolved goals are additive and weight-gated.
4. **Fail-safe by default.** Any unexpected condition in AI code falls back to vanilla behaviour.
5. **No magic numbers in business logic.** Thresholds come from config or named constants.
6. **Every adaptation has a documented counter** in the adaptation catalog.

## Tests

Run the suite with:

```bash
./gradlew test
```

Pure-logic classes (analytics, evolution, config) must keep their unit coverage. Add tests for
any new scoring, pattern or fairness logic.

## Commit & PR conventions

- Keep commits focused and described in the imperative mood.
- Update `CHANGELOG.md` under an `Unreleased` heading for user-facing changes.
- Ensure `./gradlew build` passes before opening a PR.
