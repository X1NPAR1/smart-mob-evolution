# Smart Mob Evolution

> *"The world is learning how you play."*

A server-side **Fabric 1.21.1** mod where vanilla hostile mobs gradually adapt to how each
player fights, builds and moves — **without any stat inflation**. No extra health, no extra
damage, no speed buffs. The only thing that changes is *behaviour*: positioning, timing,
coordination and target selection. If the mod is working, players should never think
*"the mobs got buffed"* — they should think *"they're learning."*

![Version](https://img.shields.io/badge/Version-2.3.5-blueviolet)
![Java](https://img.shields.io/badge/Java-21-orange)
![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-brightgreen)
![Loader](https://img.shields.io/badge/Fabric-Loader%200.16.5-blue)
![License](https://img.shields.io/badge/License-MIT-lightgrey)

## What is this mod?

Smart Mob Evolution observes player behaviour on the server, distils it into a per-player and
world-wide **Evolution Index (EI)**, and uses that index to weight a set of additional,
fairness-gated AI goals layered on top of vanilla mob behaviour. Every adaptation has a
documented, player-discoverable counter (see [docs/ADAPTATION_CATALOG.md](docs/ADAPTATION_CATALOG.md)),
and the system never reduces a player's maximum achievable success rate below vanilla.

The mod is **100% server-authoritative**. It works on servers with completely vanilla clients;
no client installation is required. An optional client component only provides a debug overlay.

## Key features

- **Behavioural-only adaptation** — flanking, cover-seeking, coordinated role-based group
  attacks, base-siege awareness, sleep-timing pressure and melee strafing, never raw stat buffs.
- **Mob coordination** — nearby mobs targeting the same player form capped groups and split
  into striker / distractor / flanker / reserve roles.
- **Dual-layer evolution** — a slow world-wide "intelligence floor" plus fast, targeted
  per-player adaptation, blended 40 / 60.
- **Fair pressure distribution** — a threat assessor and co-op tracker keep mobs from piling on
  isolated or already-pressured players.
- **Fairness Doctrine** — hard caps per difficulty, decay over time, and a guaranteed counter
  for every adaptation.
- **Performance-first** — all heavy analysis runs on a dedicated off-tick thread; sampled
  observers and a spatial cache self-gate their cadence; a tick-budget guard trips an emergency
  throttle before SME work can ever cost the server its TPS.
- **Robust persistence** — evolution state survives entity death, chunk unloads and restarts,
  with versioned NBT and automatic schema migration.
- **Optional debug overlay** — operators can toggle an on-screen readout of EI, stage, active
  adaptations and tick cost, streamed via a tiny server→client packet.

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) **0.16.5+** and Java **21** on your server.
2. Drop [Fabric API](https://modrinth.com/mod/fabric-api) and `smart-mob-evolution-2.3.5.jar`
   into the server's `mods/` folder.
3. Start the server. A config file is generated at `config/smart-mob-evolution.json`.

See [docs/INSTALLATION.md](docs/INSTALLATION.md) for the full guide.

## Configuration

All tunables live in `config/smart-mob-evolution.json` — evolution rates, difficulty hard caps,
per-category toggles and performance budgets. See [docs/CONFIG_GUIDE.md](docs/CONFIG_GUIDE.md).

## Server vs client

This is a **server-side mod**. Players may join with vanilla clients. Installing the mod on the
client only unlocks the optional debug overlay (`/sme` operator command).

## Performance

SME targets **< 2 ms** average overhead per server tick and is hard-capped at **8 ms** by an
emergency-throttle guard. All analysis runs off the main thread; the server tick never waits on it.

## Commands

| Command | Description |
|---------|-------------|
| `/sme status` | World Evolution Index and stage |
| `/sme perf` | Tick cost, throttle, dropped events, GC pressure, section timings |
| `/sme dump` | Write a full JSON state snapshot to `sme-dumps/` |
| `/sme overlay` | Toggle the debug overlay for yourself (needs client component) |
| `/sme player <name>` | A player's evolution profile (incl. group/isolation) |
| `/sme player <name> reset` | Reset one player's data |
| `/sme global reset` | Reset world evolution state |

## For developers (API)

Other mods can read evolution state and react to stage changes via a stable facade:

```java
import com.smartmobevolution.api.EvolutionAPI;
import com.smartmobevolution.api.EvolutionEvents;

float ei = EvolutionAPI.getPlayerEvolutionIndex(player.getUuid());
var snapshot = EvolutionAPI.getSnapshot(player.getUuid()); // null when no world loaded

EvolutionEvents.STAGE_CHANGED.register((id, from, to) -> {
    // Fired on the analytics thread — marshal to the server thread before touching the world.
    server.execute(() -> { /* ... */ });
});
```

## Building from source

```bash
./gradlew build
```

The artefact is produced under `build/libs/`.

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Configuration guide](docs/CONFIG_GUIDE.md)
- [Adaptation catalog](docs/ADAPTATION_CATALOG.md)
- [Installation](docs/INSTALLATION.md)

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

[MIT](LICENSE)
