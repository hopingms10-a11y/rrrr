# Auto Telly Bridge (Fabric 1.21.11)

An **experimental client-side prototype** for Minecraft 1.21.11 + Fabric. It has:
- `G` keybind to enable/disable the prototype
- Repeating four-phase sequence: run/jump forward, turn to look backward/down, move backward while attempting placement, then turn forward and repeat
- Configurable camera yaw/pitch and phase timing constants
- Periodic block-interaction attempts when the crosshair is over a block
- **No HUD, no toggle message, and no chat/action-bar notifications**

## Important limitations

This is a starter prototype, **not a verified, fully working Telly Bridge bot**. Telly bridging depends on precise movement, player/server physics, block-face targeting, timing, and server rules. The current implementation only attempts placement against the block under the crosshair and may not create a bridge reliably. Test in a private creative world first. Multiplayer servers may reject automated inputs or consider them disallowed.

The mod does not bypass server checks, anti-cheat, reach limits, or inventory requirements.

## Requirements

- Minecraft 1.21.11
- Fabric Loader 0.18.4 or compatible
- Fabric API 0.141.1+1.21.11
- Java 21
- Gradle (the project uses Fabric Loom)

## Build

```bash
gradle build
```

The mod JAR will be in `build/libs/`.

## Install

Copy the built JAR into your Minecraft `mods` folder together with Fabric API.

## Controls

- Press **G** to toggle the experimental automation.
- Press **G** again to stop it. The mod releases the backward key when disabled.

## Tuning

Edit the constants near the top of `AutoTellyBridgeClient.java`:
- `RUN_TICKS`
- `TURN_BACK_TICKS`
- `PLACE_TICKS`
- `TURN_FORWARD_TICKS`
- `LOOK_DOWN_PITCH`
- `TURN_STEP_DEGREES`
- `PLACE_EVERY_TICKS`

Changing these values does not guarantee successful bridging; tune only in a test world.

## GitHub

Create a new GitHub repository and upload the contents of this folder (not the ZIP inside another folder). Do not commit `.gradle/` or `build/`.
