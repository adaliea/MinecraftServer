# Local mods

Mods that aren't on Modrinth for 26.3. `build.py` ships them inside the pack as
`overrides/mods/`.

## euphonium-1.0.3+26.3-dacubeking.jar

Unofficial port of [Euphonium](https://github.com/sisby-folk/euphonium) (biome and cave
ambience, by svenhjol and Sisby folk) to Minecraft 26.3 Fabric. Upstream stopped at 1.21.1.

- Source: branch `port/26.3` (commit `eee3dac`) in `~/src/euphonium` on adalie-linux, based
  on upstream `1.21`. Changes: Yarn to Mojang names, Loom 1.17 / Gradle 9.5 / Java 25, and
  26.3 API renames (Identifier, convention tags v2, overworld clock time, a replacement for
  the removed `BlockPos.findClosestMatch`).
- Tested with a Fabric client gametest, alone and alongside the full pack: the surface,
  cave and End ambience all start playing.
- License: LGPL-3.0-or-later. The matching source is published next to the pack at
  https://pack.dacubeking.com/src/euphonium-1.0.3+26.3-dacubeking-src.zip
- sha256: `8a97d6ac19fc770571c27d33e080f7f1841232e560bcfd4d08f972a91d8c4a2f`

If an official 26.3 build appears on Modrinth, delete the jar and its `local_mods` entry
and add `{"slug": "euphonium"}` to `mods` instead.

## rollbacknet-0.1.0+26.3-fabric.jar

Rollback Networking, our own mod, also installed on the server (it runs on both sides).
Installed by default with the pack. Since pack 2026-12-13.2 it includes mob interpolation
with instant knockback and hit feedback, and since 2026-12-13.3 local mining particles
and sounds and a fall damage preview. Pack 2026-12-20 adds predicted Knockback and
Punch, armor resistance updates and immediate firework launch sounds. The matching
server build also fixes inventory clicks during hopper transfers and opening active crafters.
Pack 2026-12-20.2 adds adaptive prediction during low TPS and server stalls.
The matching server update fixes Happy Ghast steering while riding and supports
interpolated player movement with immediate hit feedback.
Pack 2026-12-20.3 sends hotbar changes before mining starts, reconciles
mining progress with server updates and retries cancelled
breaks while attack is held when paired with the updated server.
Pack 2026-12-20.4 keeps mining progress across consecutive breaks and
prevents axe durability updates from interrupting the next log.
The matching server preserves mining through compatible redstone changes
and checks whether a disappearing mob actually blocked a placement.
Pack 2026-12-20.5 adjusts input pacing when latency rises. The matching
server checks delayed block actions against both views and avoids replaying
movement when tools refresh their attack or mining attributes.
Pack 2026-12-21 smooths knockback for interpolated mobs and players as
movement arrives. This client update works with the existing server.
Pack 2026-12-26 adds immediate feedback for survival actions including
mining, pickups, eating, shields, projectiles, and animal interactions.
The server confirms inventory changes, damage, and movement.
Pack 2026-12-26.2 requires protocol 7. It preserves the order of clicks
and turns within a tick and improves recovery of delayed inputs.
Players on older protocols must update before reconnecting.
Pack 2026-12-27 stays on protocol 7. The matching server update fixes held
mining after lowering a shield, handles late item releases and keeps movement
buffering from extending the time allowed for block interactions.

- Source: `mc-rollback-networking`, commit `3d88c41`,
  built from `versions/26.3-fabric`. Network protocol 7. The server runs the same jar.
- Needs Minecraft 26.3, Fabric Loader 0.20.1 or newer, Java 25 and Fabric API.
- License: All Rights Reserved (not published elsewhere).
- sha256: `6345f2519452b910302064090473414a740c443c31b73a52f449e415ed2c06a5`

Keep the client and server on matching protocol versions.
