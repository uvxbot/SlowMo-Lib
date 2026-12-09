# SlowMo Lib (Minecraft 26.2)

A Minecraft Fabric library to control time: slow down or speed up the world, and give each player
their own tickrate.

Maintained by [uvxbot](https://github.com/uvxbot). Ported to **Minecraft 26.2** from the 1.19 version of
SlowMo Lib (this repository is a modified version of it, under the same AGPL-3.0 license).

Requires Fabric Loader 0.20.1+, Fabric API 0.161.1+26.2 and Java 25. Install it on both the server and the clients.

## Commands

Permission level 2 by default (`config/slowmo.json`). `/tps`, `/ticks` and `/tickrate` are aliases of `/slowmo`.

| Command | Effect |
| --- | --- |
| `/slowmo <tps> server` | World runs at `<tps>`; players keep their own rate |
| `/slowmo <tps> player <players>` | Only those players run at `<tps>` |
| `/slowmo <tps> all` | World and every player run at `<tps>` |
| `/slowmo reset` | Everything back to 20 TPS |

`<tps>` goes from 0.1 to 1000. The world speed is saved in the gamerule `slowmo:world_tick_speed`.
Vanilla's `/tick rate` changes the same world speed and is saved too.

## Using the API

```groovy
dependencies {
    implementation "io.github.uvxbot:slowmo-lib:1.1.0+26.2"
}
```

```java
import io.themegax.slowmo.api.TickrateApi;

float normal = TickrateApi.getDefaultTickrate();                 // 20
float world = TickrateApi.getServerTickrate(server);
TickrateApi.setServerTickrate(world * 0.5f, server);            // half-speed world
TickrateApi.setPlayerTickrate(normal, player);                   // this player stays at full speed
float playerRate = TickrateApi.getPlayerTickrate(player);
```

## What changed from 1.19

- Mojang names everywhere (26.x is no longer obfuscated): `Player`, `ServerPlayer`, `MinecraftServer`.
- The world speed uses Minecraft's built-in tick rate manager (the one behind `/tick`), which handles the
  server loop and client sync. SlowMo lowers its minimum from 1 to 0.1 TPS.
- The gamerule is now `slowmo:world_tick_speed` (was `worldTickspeed`).
- The client runs two clocks: the local player (input, GUI, sounds, the player and what it rides) on the
  player's rate, everything else in the world on the world's rate, each rendered with its own partial tick.
  When the rates match, or the server does not have SlowMo, the client behaves like vanilla.
- Riding: a vehicle carrying a player now ticks at that player's rate (it was listed as a TODO in 1.19).
- Config moved from CompleteConfig/Cloth to a plain `config/slowmo.json` with the same options; there is no
  in-game config screen.
- The desaturation effect is a vanilla post effect now (Satin is not available for 26.x). It fades in
  20 steps.

## Building

```
./gradlew build                 # jar in build/libs
./gradlew runClientGameTest     # opens the game, runs the automated tick-rate checks
```
