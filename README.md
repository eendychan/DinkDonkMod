# Proximity Ding

A server-side Fabric mod for Minecraft 26.3.

## What it does

- Checks player pairs in the same world.
- When a pair first comes within 5 blocks, both players hear a short note-block chime.
- The sound is sent privately to each of those two players. Other players do not receive the sound packet.
- No repeated sound while the pair stays close. Walking apart and approaching again triggers it again.
- No client-side mod is required.

## Build

Requires Java 25 and Gradle 9.8.0 or newer compatible with the configured Loom version.

```bash
gradle build --no-daemon
```

The JAR will be in `build/libs/`. Put it in the server's `mods` folder. Fabric API is required on the server.

The GitHub Actions workflow builds the JAR when pushed to GitHub or manually started from the Actions tab.
