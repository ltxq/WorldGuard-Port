# WorldGuard-Port (Fabric 1.20.1)

WorldGuard for **Minecraft 1.20.1 servers on Fabric**: protect areas with regions and flags, the same way WorldGuard works on Bukkit.
It runs on the server only; players do not need to install it.

It is a downport of the 1.21.1 *WorldGuard (Ported)* mod.

---

## Credits

This work builds entirely on other people's projects:

| Part | Owner | Link |
|---|---|---|
| **WorldGuard** (the `worldguard-core` engine) | EngineHub (sk89q and team) | https://github.com/EngineHub/WorldGuard |
| **WorldEdit** (required alongside) | EngineHub | https://github.com/EngineHub/WorldEdit |
| **WorldGuard (Ported)** for Fabric/NeoForge 1.21.1, the **code base of this repository** | **Le_Espii (Espii)** | https://www.curseforge.com/minecraft/mc-mods/worldguard-ported · https://github.com/le-espii/wordguard-ported · https://www.patreon.com/cw/Le_Espii |

Most of the code here (Minecraft glue, mixins, commands, language system) is Espii's *WorldGuard (Ported)*, base commit `b3ac217` ("Initial commit") of `le-espii/wordguard-ported`, version `1.21.1-1.5.0`.
This repository downports it to 1.20.1, fixes bugs and adds Thai. If you like the mod, please support the original porter through the links above.

---

## Versions

| | Original (Espii) | This repository |
|---|---|---|
| Mod version | `1.21.1-1.5.0` | **`1.20.1-1.6.0`** |
| Minecraft | 1.21.1 | **1.20.1** |
| Loader | Fabric + NeoForge | **Fabric only** (Loader ≥ 0.15.11, tested with 0.20.1) |
| Fabric API | 0.102.0+1.21.1 | **0.92.2+1.20.1** |
| WorldEdit | 7.3.8 | **7.2.15** (`worldedit-mod-7.2.15.jar`) |
| worldguard-core | 7.0.12 | **7.0.9** (the release that matches WorldEdit 7.2.x) |
| Java | 21 | **17** |

## Install

Put these 3 files in the server's `mods/` folder:

1. This mod, **pick one file** from the Releases page: `WorldGuard-Port-ENG.jar` (English messages) or `WorldGuard-Port-TH.jar` (Thai messages)
2. `worldedit-mod-7.2.15.jar`
3. Fabric API for 1.20.1

The main world is called `world` in commands, for example `/rg flag -w world __global__ pvp deny`.

Each dimension has its own regions, config and permissions: `world`, `world_nether`, `world_the_end`, and `world_<mod>@<dimension>` for mod dimensions (since 1.6.2; before that every dimension shared the regions of the main world).

---

## Changes from the 1.21.1 port

### Downport to 1.20.1
- One Fabric project; NeoForge removed (the original was split into `common` / `fabric` / `neoforge`)
- Dependencies as in the table above, Java 17, mixin `compatibilityLevel` set to `JAVA_17`
- Removed 1.21-only parts: new copper blocks (bulb/door/grate/trapdoor), the Crafter, the `wind-charge-burst` flag, the config keys `block-windcharge-explosions` and `disable-soil-moisture-change`
- The `frosted-ice-form` flag uses 1.20.1's `FrostWalkerEnchantment` instead of `ReplaceDisk` (`FrostWalkerMixin`)
- Adjusted the `Commands.performCommand` mixin, which returns `int` in 1.20.1
- Other API changes: `MobEffectInstance.getEffect()`, `Team` instead of `PlayerTeam`, `Vector3.at(...)`

### Bug fixes (1.5.0)
- **Server crash on startup** (`NoClassDefFoundError: org/flywaydb/...`): the mod jar did not bundle Flyway, which `worldguard-core` needs. It is bundled now.
- **Server hang after `/stop`**: the `WorldGuard Region I/O` thread was never stopped (added `ModRegionContainer.shutdown()`, as on Bukkit), and WorldEdit 7.2.15's `FutureProgressListener` timers were never stopped (now stopped after the server has shut down, dedicated server only).
- **Protection used stale data**: the region query cache was never cleared, so adding/removing members, changing flags or reloading regions had no effect on places already checked, and memory kept growing. It is now cleared every 2 ticks, as on Bukkit.
- **Crash depending on mod load order** ("Currently invalid"): WorldGuard started before WorldEdit was ready. Event phases now make WorldGuard always start after and stop before WorldEdit.
- **Noisy logs**: ordinary user mistakes (such as "region not found") are no longer logged as ERROR with a stack trace.

### Languages (1.6.0)
- The build produces 2 files: `WorldGuard-Port-ENG.jar` shows English to every player and `WorldGuard-Port-TH.jar` shows Thai to every player, regardless of the game language each player has set.
- Only English and Thai remain (the original's Spanish and Portuguese files were removed).
- The TH build translates the most common `worldguard-core` messages (results of `/rg` such as define, addmember and region info). Messages not yet in `lang/core_th_th.json` stay in English, and core messages printed to the console stay in English.

### Flags (1.6.0)
- Flag checks follow WorldGuard 7.0.9 on Bukkit: opening chests, using doors/buttons, sleeping in beds, riding, hitting animals, breaking paintings/item frames and so on are **denied to non-members by default** and allowed to members. Set a flag to `allow` to open it to everyone, or `deny` to forbid it for everyone.
- `block-break allow` / `block-place allow` now really let non-members break/place.
- Pistons outside a region can no longer push or pull blocks into or out of someone else's region.
- Flags that used to do nothing now work: `exp-drops`, `firework-damage`, `enderdragon-block-damage`, `lava-fire`, `coral-fade`, `frosted-ice-melt`, `use-dripleaf`, `enderpearl`, `chorus-fruit-teleport`, `potion-splash`, `send-chat`, `receive-chat`.
- Better tab completion for flag values (`weather-lock` uses `thunder_storm`, `time-lock` uses tick numbers, works with `-w <world>` and `-g <group>`).
- Which flag is checked where, and with which rule: [docs/flags.md](docs/flags.md) (in Thai).
- Options of `config.yml` and the build permissions: [docs/config.md](docs/config.md) (in Thai).

### Bug fixes (1.6.0)
- **Explosion and vehicle flags had no effect in the released jar**: the mod recognised creepers, TNT, withers, fireballs, minecarts and boats by their class names, which are different in a released Fabric jar. `creeper-explosion`, `tnt`, `vehicle-place` and the `block-*-block-damage` options therefore never applied. They now use type checks.
- **Player-lit TNT could destroy other people's regions**: a player-caused explosion now needs build permission where it breaks blocks.
- **Damage checks never ran for most entities**: animals, players, paintings, item frames, armor stands, minecarts and boats skipped the protection check (including PvP) because their `hurt` method did not go through the hooked one.
- **Every right-click on a block counted as an interaction**: only interactive blocks (doors, buttons, signs, berry bushes, redstone wire and so on) and items that change the block (bone meal, hoes, axes, shovels and so on) are checked now. Crouching with an item skips the block's own action, as in vanilla.
- **Sticky pistons** were checked in the wrong direction when pulling; the piston head cell is now checked too.
- `potion-splash` now requires membership, like Bukkit, instead of being allowed for everyone by default.
- `receive-chat` respects the flag's `-g` group.
- Chorus fruit checks the starting point once and no longer dismounts a player who may not teleport.
- Less work per tick: big dripleaf is checked only when it would tilt, and mob-vs-mob damage no longer queries regions.
- The build output folder holds only the two language jars.

### Debugging flags
- `/wg flagdebug on|off` (permission `worldguard.flagdebug`), or on from startup with `-Dworldguard.flagDebug=true`
- Every decision is logged like `[FlagDebug] Steve USE_CONTAINER @ world 1,64,-2 regions=[home] build=DENY flag=none -> DENY (build-deny)`
- During development, `-Dworldguard.lang=th_th` picks the language for `runServer`, and `-Dworldguard.logUntranslated=true` logs core messages that have no translation yet

### For developers
- `-Dworldguard.mixinAudit=true` forces every mixin to load at server start (on in `runServer`)
- Carpet is in `modLocalRuntime` for testing with fake players only; it is not part of the mod jar

---

## Tested

- On a real Fabric 1.20.1 server (Loader 0.20.1, Java 17) with the 171 mods of a live server: start, `rg` commands, stop, and the process exits by itself
- With fake players (Carpet) in a cuboid region:
  - Outside the region: can break
  - Inside the region as a non-member: cannot break
  - Member: can break
  - After removing the member: cannot break
  - `block-break allow` / `deny`: works as set
  - OP: bypasses protection (turn off with `/rg bypass`)

Not tested: Thai messages on a real client, placing blocks, flags other than `block-break` / `pvp`.

**1.6.1:** the released Thai jar was run on a plain Fabric 1.20.1 server and every protection was checked in game: break, place, chests, doors, buckets, armor stands, animals, item frames, pvp, item-drop, explosions (including from outside a region and `__global__` flags), pistons, hoppers, trampling, adding/removing members, and saving flags on `/stop`. See `docs/release-notes/v1.20.1-1.6.1.md` for the full list.

## Notes

- OPs always bypass protection (as with WorldGuard on Bukkit, set by `op-permissions: true` in `config/worldguard/config.yml`). Use `/rg bypass` to test as a normal player.
- Differences from Bukkit: `item-drop deny` keeps the item in the inventory, getting off a mount is only checked for a player sneaking off a tamed mount, and hoppers are checked against region borders (Bukkit has no hopper check).
- With `block-break deny` on a region, **members cannot break either**. To keep only non-members out, add members and leave this flag unset.
- At startup you will see the warning `Failed to initialize SQLite profile cache`. It does not affect protection (player names are kept in memory only).

## Build

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
.\gradlew.bat build
```

The output is `build/libs/WorldGuard-Port-ENG.jar` and `build/libs/WorldGuard-Port-TH.jar` (`.\gradlew.bat test` runs the unit tests).

To release, write the notes in `docs/release-notes/<tag>.md`, then push the tag; GitHub Actions builds, attaches both files and uses those notes:

```powershell
git tag v1.20.1-1.6.0
git push origin v1.20.1-1.6.0
```

## License

- This repository is published under **GPL-3.0** (see [LICENSE](LICENSE)), matching the license on the WorldGuard (Ported) CurseForge page.
- `worldguard-core` belongs to EngineHub under LGPL-3.0, and WorldEdit belongs to EngineHub.
- The ported code is copyright Le_Espii (Espii); the changes made in this repository are in the commit history.
