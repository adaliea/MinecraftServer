# Local mods

Jars here are copied into `/data/mods` when the container starts, alongside the
Modrinth downloads.

## voxy-server-side-fabric-0.20.0-dacubeking.jar

Voxy Server Side 0.20.0 (MIT, https://github.com/VoX/lod-server-support) with two fixes:

1. **Tick crash.** In the official jar, `ChunkGenerationService.tick()` could crash the
   server tick with a `ConcurrentModificationException` (2026-11-07 crash report). The
   patched loop walks a snapshot of in-flight generations, so changes made during the walk
   can't crash it. It also logs the call stack of whatever made the change, once per run.
2. **Lag on join and dimension change.** When a player arrives, their whole loaded view is
   requested at once, and VSS serialized (and anti-xray-masked) up to 512 loaded columns in
   a single tick on the server thread. A spark profile on 2026-11-13 showed 2–3 s freezes
   for everyone each time someone went through a portal. The in-memory probe pass now
   stops after 5 ms per tick; the rest go through VSS's off-thread disk path or the next
   tick, the same fallthrough its count caps already use.

Built from tag `v0.20.0` plus commits `7e19292ba` and `c3475b2dc` (branch
`fix/generation-tick-cme` in `~/src/lod-server-support` on adalie-linux) with
`./gradlew :fabric:vssJar` on JDK 25. sha256
a0a94b83dc2f4e2b8d8555c3197cb8f0eae5f3a736cbf88b3f2b60fb7e803b41.

When upstream ships both fixes: delete this jar, put `voxy-server-side` back in
`MODRINTH_PROJECTS`, and drop the `REMOVE_OLD_MODS*` lines.

## smart-pickup-1.0.0+26.3.jar

Our own server-side mod (source in `server-mods/smart-pickup`). A per-player junk filter:
with it on, junk you don't already carry stays on the ground unless you sneak; everything
else is picked up as usual. Off for everyone until they run `/pickup on`. No client mod
needed, so it also works for vanilla clients.

- `/pickup` shows status and help; `/pickup on|off`; `/pickup hints on|off` (the action-bar
  "sneak to pick it up" note).
- `/pickup junk` lists your junk; `/pickup junk add|remove <item|hand>`; `/pickup junk reset`.
- The default junk list (item ids and `#tags`) and the default on/off are in
  `data/config/smart-pickup.json`, written on first start. Edit and restart to change them.
  Players' own additions and exceptions are saved with their player data.

Build with `JAVA_HOME=<jdk 25> ./gradlew build` (jar in `build/libs`); `./gradlew runGameTest`
runs the 9 GameTests on a headless 26.3 server. sha256
eaf442fd1aeb2db9803e9efdc6c45f37b7221ff68fda529ccf58abfcbfd3bfaa.
For 26.4: bump `minecraft_version`, `fabric_version` and the `minecraft` range in
`fabric.mod.json`, rebuild, rerun the tests, replace the jar.
