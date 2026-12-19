# Item Name Changer

A client-side Fabric mod that lets you rename and re-style items without an anvil or XP - through a GUI editor or the `/customname` command.

## Features

- Rename items and edit multiple lore lines with a color picker and formatting tools
- Works on any server - it is purely client-side, no permissions needed
- Saves names/lore per world or server, and they survive death, relog and server transfer
- Restores saved names and lore on demand

## Supported versions

Minecraft 1.21 - 26.4.1 (Fabric). One jar per version range - check the releases page for the right one.

## Requirements

- Fabric Loader and Fabric API
- Java 21 for 1.21.x, Java 25 for 26.x

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for your Minecraft version.
2. Put Fabric API and the matching Item Name Changer jar in your `mods` folder.
3. Launch the game - open the editor with the keybind (default `G`) or use `/customname`.

## Building

From the repository root:

```bash
./gradlew build
```

Every supported Minecraft version is built from the same source tree (Stonecutter); jars land in `versions/<version>/build/libs`.
