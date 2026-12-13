# dacubeking SMP client modpack

Vanilla-plus Fabric pack for `play.dacubeking.com`: Sodium/Lithium-family performance
mods, Iris with shader packs, Voxy + Voxy Server Side (distant terrain streamed from
the server) and Simple Voice Chat (matching the server), plus QoL (Mod Menu, Zoomify, Freecam, BetterF3, spark, AppleSkin, Jade, Xaero's maps, ...). The server
is pre-added to the multiplayer list.

Edit `pack.json`, then build:

```sh
python3 modpack/build.py   # -> modpack/dist/*.mrpack
```

Import the `.mrpack` in the Modrinth App or Prism Launcher. Xaero's maps and all shader
packs except Complementary Reimagined are optional and can be deselected on import.

Resource packs enabled by default through yosbr: Simple Voice Chat's `black_icons`,
Vanilla Tweaks (`local/VanillaTweaks_r429177_MC26.3.x.zip`, a custom vanillatweaks.net
bundle; its `Selected Packs.txt` lists what's in it), xali's Enchanted Books and Continuity's
`continuity:default`. xali's Enchanted Books' pack.mcmeta predates 26.3,
so it has to be listed under `incompatibleResourcePacks` too, or the game drops it from
`resourcePacks` at startup.

New installs default to render distance 8 (Voxy draws beyond it) via
yosbr, which never overwrites existing settings. Keep `simple-voice-chat` pinned to the same version as the server's `docker-compose.yml`.

Sodium is pinned to 0.9.2 because Nvidium 0.4.4-beta7 requires exactly that build, and
Voxy 0.2.20 accepts it (Sodium 0.9.2–0.9.3, Iris < 1.12). Sodium Extra (0.9.5) and Reese's
Sodium Options (2.2.5) require an exact Sodium build, so they're pinned to the releases
built for 0.9.2. Bump Sodium, Nvidium, Voxy, Iris and both addons together, then launch
the pack once to check before uploading. Nvidium disables itself on GPUs without mesh
shaders (non-NVIDIA, or older than GTX 16xx) and while an Iris shader is active.

## Litematica

Litematica ships with every hotkey unbound and its tool item (the stick), easy place and
pick block turned off, so it does nothing until a player sets it up. The defaults live in
`defaults/config/litematica.json` and go out through yosbr, which only writes them when the
player has no `config/litematica.json` yet. To use it: Mod Menu, Litematica, Hotkeys, then
bind `openGuiMainMenu` (M is taken by Xaero's world map).

## GLA (macOS)

GLA gives Apple Silicon Macs modern OpenGL, so Voxy and advanced Iris shader packs work
there. It's installed for everyone because it checks the OS first: on Windows, Linux and Intel Macs it prints "gla is only supported on macos" and
does nothing else. Pinned to 1.2.0 (`3y0lo8dU`).
