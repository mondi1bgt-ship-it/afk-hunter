# AFK Hunter — Fabric 1.21.4

Client-side mod with an in-game GUI. Built for Java 21, Minecraft 1.21.4, Fabric Loader and Fabric API.

## Features
- GUI opened with **Right Shift**
- Start/Stop hunting
- Target all `HostileEntity` mobs or toggle Zombie, Skeleton, Spider and Creeper
- Approach and attack the nearest visible target
- Optional auto-eating from hotbar (cooked meats, bread, baked potato, fish, apples)
- Optional pickup of nearby dropped items
- Configurable detection radius (4–32 blocks)
- Kill counter and status line

## Build
1. Install a JDK 21 (for example Temurin 21).
2. Install a Java 21-compatible Gradle distribution (Gradle 8.10.2 or newer).
3. Open this folder in IntelliJ IDEA, or run `gradle build` in this directory.
4. The mod JAR will be in `build/libs/afk-hunter-1.0.0.jar`.
5. Install Fabric Loader for Minecraft 1.21.4 and Fabric API `0.119.4+1.21.4`.
6. Copy the JAR into `.minecraft/mods`.

## Controls
- **Right Shift** — open/close GUI
- Use START/STOP in GUI to control the bot.
- The GUI does not pause the game.

## Important limitations
This is a client-side movement/combat assistant, not a pathfinding AI. It steers toward the nearest visible target and uses normal client attack/use inputs. It can get stuck on complex terrain, cannot guarantee safe Creeper combat, and only eats food placed in hotbar slots 1–9. It does not bypass server anti-cheat or server rules. Use only in single-player or on servers where automation is permitted.

The source is provided as a starter project; run a build in your environment to verify against your exact Fabric installation.
