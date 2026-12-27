# Diorama default client installation — October 18, 2026

Owner request: include Diorama automatically in Jugcraft's Modrinth packs.
Implemented with OpenAI Codex (GPT-6).

The shared dependency lock pins the author's Modrinth project `kwpTgbCk`, release
`kWas7LpC`, artifact `diorama-0.1.1+26.3.jar`. Its SHA-1, SHA-512 and size were
verified against the downloaded official file. Both the catalog and JAR declare
MIT. The JAR requires Minecraft 26.3, Java 25, Fabric Loader >=0.19.5 and Fabric
API, already covered by Jugcraft's pins. No third-party binary is committed or
nested in Jugcraft.

Every generated Complete pack uses `client: required`, `server: unsupported` for
Diorama. Standalone Jugcraft only suggests it and loads without it. The existing
lock-driven Gradle configuration also includes it in optional client development
runs; no optional class is imported by common gameplay code.

The existing client key-default hook assigns Diorama's new-waypoint action to comma
instead of B, preserving B for the encyclopedia and N for Traveler's Backpack. Controls Reset uses comma. M opens
the map, U lists waypoints; saved custom bindings are left intact. Players with
an earlier Diorama installation can reset its waypoint binding individually.

Previously exported packs and installed profiles remain unchanged until the
player imports or updates to the new pack. No game startup downloader is added.

## Validation

Completed local checks:

- All 19 official dependency downloads verified by size, SHA-1 and SHA-512;
  all nine packaging contract tests passed, covering installation and sides.
- Full Gradle build and all 1,960 required server game tests passed.
- `DioramaClientGameTests`, `EncyclopediaClientGameTests` and
  `GunControlsClientGameTests` passed with the full client stack. Physical M/N/U
  opened the expected map/waypoint screens, B opened the encyclopedia, and R
  reloaded the existing guns. The map screenshots were inspected in the flat
  disposable test world; this is not an exploration performance benchmark.
- Assembly and gun controls passed with optional integrations disabled; the
  Diorama check confirmed absence of its controls and skipped map interaction.
- Repository links and whitespace checks passed. The full Python suite reports
  74 passing tests and one existing alchemy catalogue coverage failure, first
  identifying `jugcraft:bookwyrm_charm`; it remains recorded in the TODO list.
- Generated `jugcraft-complete-diorama-oct18.mrpack` with 19 pinned downloads;
  checked ZIP integrity, exact embedded Jugcraft bytes and Diorama side flags.

Modrinth App import, owner playtesting, independent multiplayer and large-world
map performance remain unverified. The owner's profile was not operated. This
is a local build, not a GitHub push or public release. The newly supplied October
18 animal/mount/pet asset collection is preserved separately and is not gameplay
content in this package.

Sources: [author's Modrinth release](https://modrinth.com/mod/diorama-map/version/kWas7LpC),
[source repository](https://github.com/SunkenInTime/minecraft-orthogonal-map),
[CurseForge listing supplied by owner](https://www.curseforge.com/minecraft/mc-mods/diorama).

October 19 combined-pack correction: the backpack uses N, so the waypoint default
now uses comma. The client regression also compares active bindings, not only
reset defaults. Existing customized options are preserved; an upgraded profile
with the previous N waypoint binding can reset that action in Controls.

## Exploration coverage check

December 8, 2026 · Local fix by OpenAI Codex (GPT-6) · [Jugcraft TODO](../TODO.md)

The Complete client now asks Diorama for nearby saved tiles while joining. When the player opens the map, visible requests take priority. During zoom, the client draws available parts of the previous terrain at the new scale, with the matching discovery mask. A region can stay soft briefly. Places without resident imagery and coverage still show clouds.

### Same route, same missing tile

The test flies a square through negative coordinates and leaves its middle unexplored. The pictures hold one incoming tile back for twelve ticks so the transition is visible. Both columns use copies of the same save and map data. The green land is a flat test world.

| Transition | Original client | Local change |
| --- | --- | --- |
| Waiting for the overview | ![Clouds hide part of the known route](../images/diorama/overview-before.jpg) | ![The known ring remains visible around its unexplored middle](../images/diorama/overview-after.jpg) |
| Waiting for detail on the opposite side | ![A square of cloud cuts into the known path](../images/diorama/detail-before.jpg) | ![The previous path stays aligned](../images/diorama/detail-after.jpg) |

Two paired cold launches on that route gave the following first samples of a fully clear center. These measure the mask sent for upload, sampled once per test tick. They include input and frame scheduling. They are local observations on disposable saves. They do not measure time to the final sharp image or predict a particular player's frame rate.

| Trial | Original | Local change |
| --- | ---: | ---: |
| First route comparison | 321 ms | 109 ms |
| Route with held transitions | 905 ms | 194 ms |
| Blank center samples on 48 rapid reversals, first comparison | 3 | 0 |
| Blank center samples on 48 rapid reversals, held run | 2 | 0 |

The held transitions both kept full center coverage with the target tile absent. The interior gap, a remote cave slice, the same coordinates in the Nether and the same coordinates after opening a second world in the same process all remained hidden. Returning from the cave restored the surface. The standalone flight review passed without Diorama installed.

### Scope and maintenance

- [ResidentMap](../../src/client/java/io/github/jimbozoomer/jugcraft/client/map/ResidentMap.java) divides missing areas along actual tile boundaries. It crops parent imagery, reuses smaller tiles and samples the same projected rectangle in each source's 64 by 64 grid. Existing target tiles, including blank ones, stay authoritative. The normal fog smoothing still runs.
- [DioramaBridge](../../src/client/java/io/github/jimbozoomer/jugcraft/client/map/DioramaBridge.java) keeps coordinate keys per viewport and invalidates them on level identity, coverage revision or detail changes. Textures remain owned by the current map. Cave layers stay on Diorama's native path. Startup requests use the active layer and the existing asynchronous queue for at most 60 ticks. No disk reads were added on the render thread.
- The client mixins apply only to 0.1.1+26.3. On an upgrade, recheck the layer sentinel, projected tile sizes, mask packing and both injection points before enabling the new version. Standalone Jugcraft needs no map dependency.
- Lost, evicted or never-loaded tiles can still show clouds when no matching resident image exists.

### Two accounts on one installation

Diorama 0.1.1+26.3 normally shares its multiplayer map history between logins using the same game folder and server address. In a local account-switch check, a new player could see the previous player's eastern route. The uploaded discovery mask read 255 there and 0 on a distant western route known only to a separate installation.

**For separate maps**, close Minecraft and set `map.separate_accounts=true` in the instance's `config/jugcraft-client.properties`. Restart the client. Each login starts its own multiplayer history, including any waypoints stored under that world key. Everyone using that installation should leave the setting on. The default is `false` so existing installations keep their maps.

Changing the setting switches folders. It never moves, deletes or merges old discoveries. Set it back to `false` and relaunch to see the shared history. Singleplayer keeps its normal folder. Anyone who can read the game directory can still open local files. This setting controls what the game displays.

[DioramaWorldKeyMixin](../../src/client/java/io/github/jimbozoomer/jugcraft/mixin/client/DioramaWorldKeyMixin.java) appends the login UUID to the existing server or Realms key when enabled. Keep the exact-version check in the plugin. Recheck both storage and rendering before supporting another version.

#### Repeat the multiplayer comparison

Use disposable private desktop clients with the pinned map installed. Select `test.DioramaPairReview` as the only client fixture. Use the same lead, peer, marker directory and offline login setup as the [other pair tests](../TESTING.md#the-lost-shore-and-lunar-mail). The map test defaults to loopback port 25749. Choose another free one with `-Dmap.port` on the lead. Set the client property above in both test directories for the separate run.

1. Start MusicLead and EchoPeer in different game directories. Each travels 13 stops in a different direction while chunks stream for both. The probe directly opens the pinned map screen to avoid first-login overlays. It samples both previously visited and distant unseen coordinates across 48 zoom changes each.
2. Leave the lead connected. After the peer process closes, reopen **the same peer directory** as OtherWalker with `-Dmap.phase=switch` and the peer marker settings. For the default shared comparison only, also pass `-Dmap.shared=true` to expect the original eastern discovery.
3. After that process exits, reopen as EchoPeer with `-Dmap.phase=return`. Check that the original east route is visible and the west route stays hidden. Keep the same server address throughout. Use a fresh pair of directories and a fresh marker directory when repeating the comparison.

OpenAI Codex (GPT-6) implemented the setting and comparison in the December 9 local build. With separate maps enabled and the visible fog overlay on, the second login saw clouds on both routes. Both travelers retained their own terrain and kept the other route hidden across 48 zoom changes per view. Reopening as the original player restored the eastern route while the western route stayed hidden.

| Returning player | Second login on the same installation |
| --- | --- |
| ![The original eastern route appears again](../images/diorama/original-account.jpg) | ![Clouds at the same eastern coordinates](../images/diorama/second-account.jpg) |

A two-client route exercises concurrent chunk loading. A larger populated server and authenticated Realms still need separate checks.

### Repeat the larger test

Use the isolated client below. Run `JUGCRAFT_MAP_REVIEW=route` once, keep the marked save and its Diorama directory, then reopen in a fresh process with `JUGCRAFT_MAP_REVIEW=stress`. Set `JUGCRAFT_MAP_DIMENSION=true` for the Nether and second-save checks. Use separate copies of the original route for each run. The stress fixture temporarily reserves two missing requests in turn and releases each in a finally block. Only the test holds requests. It captures screenshots and checks negative seams, rapid reversals and unknown samples. On the packaged build the center cleared in 90 ms, all 48 reversals retained coverage, and the two held requests preserved the explored center. The other dimension and second world both stayed unknown at the check point. Timings vary with the save and machine. The plain Java `ResidentMapChecks` compares 32 random layouts at six detail levels with a per-cell reference, including negative coordinates and explicit blank tiles.

### Original reproduction

The pack pins Diorama 0.1.1+26.3. Its viewport builds the cloud mask from coverage on the tile chosen for the current zoom. It starts with zero coverage for a missing tile. The detailed tile can still be resident at that location. The separate fog option was off in the initial test. Missing map tiles can still leave clouds.

In a small disposable world the first zoom out had no active center tile at 38 ms, then full center coverage at 131 ms. Zooming farther out had no active center tile at 17 ms and full coverage at 524 ms. The detailed tile stayed fully explored in both transitions. Repeating a warmed zoom showed coverage on the first sample. After closing and relaunching, the first open over that same saved area showed no center tile at 83 ms and full coverage at 483 ms.

The repeatable test below completed both processes on a second save. Cold open had no center coverage at 79 ms and full coverage at 726 ms. The saved overview was absent at 34 ms and present at 128 ms while detail stayed fully explored. The earlier exploratory probe sampled successfully but exited too early during disconnect. The checked-in test waits for the title screen.

These are individual observations made during local builds. They bound a gap between samples. They do not time the final screen pixels, represent a busy multiplayer save or prove that exploration was erased.

### Repeat on a private test desktop

1. Follow [isolated client testing](../TESTING.md). Use the pinned map mod, default M binding and only the `DioramaClientGameTests` entrypoint. Keep this instance separate from personal worlds. Preserve the instance directory, map data and game save between launches.
2. Set the **test process** environment variable `JUGCRAFT_MAP_REVIEW=save`. The test creates fresh terrain, opens and closes the map, then moves through several zoom levels and repeats a warmed level. Keep the log before starting the next process.
3. In a fresh test process with the same instance, use `JUGCRAFT_MAP_REVIEW=resume`. It selects the single save marked by the first pass, opens the map as soon as the world is accessible, then zooms out and back. Remove the variable for normal control tests.
4. Compare lines containing `[map-coverage]`. Time starts at the input. The probe samples once per test tick for 60 ticks and prints changes. `active` reads the center at the selected level of detail. `detail` reads the same position at full resolution. `absent` means no resident tile, `blank` means a tile without a coverage grid, and a number is the cell coverage. The probe only peeks at resident data. The final screenshot of each step shows settled appearance. Record a frame sequence separately when measuring visible flashing.

The test reader also records the center of the actual mask buffer as `mask`, from 0 through 255. It reads private fields in the pinned test client. Recheck the 64 by 64 coverage grid and method signatures when updating Diorama.

### Release checks

- On opening, prioritize the visible saved footprint. Measure the delay until known terrain first appears separately from the delay until its fine detail arrives.
- During zoom, keep an aligned previously explored view until its replacement has both imagery and coverage. Clearing clouds over an empty texture would still leave a blank patch. Avoid blocking the render thread on disk reads.
- Test a large explored route with holes, rapid reversals, panning over tile seams and negative coordinates. Check that hidden land stays hidden and that no fallback crosses player, world, dimension or cave layer boundaries. Compare warm and cold runs on the same machine.
