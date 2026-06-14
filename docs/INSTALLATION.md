# Installation

## Requirements

- **Minecraft** 1.21.1
- **Java** 21+
- **Fabric Loader** 0.16.5+
- **Fabric API** (matching 1.21.1)

## Server installation (recommended)

1. Set up a Fabric server: download the Fabric Loader server launcher from
   [fabricmc.net](https://fabricmc.net/use/server/) for Minecraft 1.21.1.
2. Place these jars in the server's `mods/` folder:
   - `fabric-api-*.jar`
   - `smart-mob-evolution-1.0.0.jar`
3. Start the server once to generate `config/smart-mob-evolution.json`.
4. (Optional) edit the config, then restart.

Players can connect with **completely vanilla clients** — no client mod required.

## Single-player / client installation

1. Install the Fabric Loader for 1.21.1 via the official installer.
2. Put `fabric-api` and `smart-mob-evolution` in `.minecraft/mods/`.
3. Launch the Fabric profile.

Installing on the client additionally enables the optional debug overlay.

## Verifying it works

Run `/sme status` (requires operator level 2). You should see the world Evolution Index and
stage. Behaviour changes are intentionally subtle — expect a fresh world to read as *Vanilla*
for the first in-game days.

## Uninstalling

Remove the jar. Worlds load cleanly afterwards; leftover evolution data tags are ignored.
