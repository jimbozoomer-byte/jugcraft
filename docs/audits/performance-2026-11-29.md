# Jugcraft performance audit • November 29, 2026

OpenAI Codex (GPT-6) profiled the local Lantern Hill development build on Minecraft 26.3 and Java 25.0.4.1. The runnable mod contained 190,037 files, including 65,951 model resources under `assets/jugcraft/models`. The same Minecraft client, Fabric mods, resource settings and world fixture were used for compatibility checks.

## Startup

Java Flight Recorder attributed 2,633 baseline CPU samples to the household cuboid compiler, including samples inside Minecraft's shape-union code. Additional samples came from the architectural shape compiler and industrial cables. Much of the geometry came from color and material variants with identical sets of boxes.

- Furniture and architecture now share compiled geometry within a catalog registration. The key includes the complete ordered coordinate arrays. Compilation uses the original union and optimization operations. The temporary map is released when registration returns or throws.
- Industrial cables now pass their actual width to the existing Minecraft pipe shape builder. Dye and redstone states reuse the shape for their six directional connections. The 14 cable types have 9,216 registered states and 896 type-and-connection combinations.
- The baseline and candidate were compared using a JVM uptime marker emitted on the client thread when the Minecraft title screen was reached. The repeat runs use fresh JVMs, a warm OS filesystem cache, four JVM-visible processors, a 5 GiB maximum heap and the same 1280 × 720 client settings. The optional JEI integration was exercised separately.

| Unprofiled title-screen time | First run | Second run | Mean |
| --- | ---: | ---: | ---: |
| Original | 112.36 s | 108.90 s | 110.63 s |
| Patched | 82.79 s | 77.88 s | 80.34 s |

The patch saved **30.29 seconds on average (27.4%)** on this Windows machine with an RTX 5070. The four sequential launches ran in original, patched, patched, original order and all exited cleanly. Resource-manager reload to title was about 25 seconds in the first three launches. The gain was concentrated before resource reload, during mod initialization. The timings exclude opening the Modrinth launcher and joining a server.

| Separate flight recordings | Original | Patched |
| --- | ---: | ---: |
| CPU samples with authored shape compilation on the stack | 2,997 / 9,990 (30.0%) | 477 / 7,369 (6.5%) |
| CPU samples with the industrial wire shape methods on the stack | 251 | 3 |
| Largest Java heap use observed at a GC boundary | 4,436 MiB | 4,418 MiB |

The title-screen heap measurements were similar. They measure Java heap at GC boundaries and exclude GPU memory and the rest of the process. Reloading all graphics while a world and JEI are open has a different peak, addressed below.

## During play

| System | Change | Measurement |
| --- | --- | --- |
| Radiation | Publish material lookups once and read neighboring blocks directly from the current section when possible. Across section boundaries the lookup continues to use loaded chunks. | Two paired runs over four chunks and a 1,000-block pile. Median refresh fell from 2.197 to 0.622 ms and from 2.294 to 0.764 ms. |
| Botanical equipment | Dispatch periodic effects on the ticks when each effect can act. Damaged carried gear still receives its repair check every tick, in slot order. | Three conditional callbacks drop from 60 to 4 per occupied slot per second at 20 TPS. |
| Wildlife | Skip the held-item layer's second pose calculation when both hands are empty. The renderer still animates and draws the animal. | One redundant pose calculation removed per eligible visible submit across 214 renderer bindings. |
| JEI recipe registration | Read the shared recipe catalog once per relevant registration callback. Each callback uses the current resource manager. | Across 13 paired batches, decoding the 1,022,762-byte catalog took 21.48 vs 5.86 ms of thread CPU and allocated 35.72 vs 8.93 MiB per cycle, with identical section checksums. |

The radiation and JEI timings measure those operations. Actual FPS, server TPS and packet bandwidth on the hosted server depend on its workload.

## Regression coverage

- Recompiled the original and optimized cuboid paths against the shipped catalogs. All 45,794 entries and 4,207 distinct ordered bounding-box lists matched. The registration-failure case also released its cache.
- Exhaustively checked outline and collision volumes against the previous cable geometry formula for all 9,216 states, including all six directions, widths, dye values and active states. This test is registered in the regular GameTest suite.
- Compared all 1,706,553 registered block states and 17,228 item rates for radiation. The eight section summaries, including every directional shielding component, matched across a chunk and section boundary. Removing the pile cleared the summaries.
- Compared the old and new botanical callbacks on 100 consecutive player ticks, including gear repair, mana use, health, item collection, slime-bottle state, spectator transitions, ring swaps and deposits.
- Exercised empty, left, right and both hands on a real wildlife renderer. Empty hands bypassed the second pose, and each held item was submitted once. JEI rendered five recipe pages, exercised catalyst lookup and recipe searches, and read a changed catalog using Minecraft's resource manager. Initial, changed, malformed, missing and restored catalogs were tested.
- The final combined candidate passed 20 native server tests, including the exhaustive cable test and the test framework control. Coverage included real sled physics and crafting, both Lantern Hill routes, the goblin rope tow, resident interactions, and preservation of player edits through rollback.
- The combined client visited a disposable copy of the furnished western waterfront, installed and rolled back the course, rode both lanes, took the rope tow to the summit and reopened the saved world. The solo run exited cleanly. The recorded course times (12.85 and 18.15 seconds) and the tow's final coordinates matched the previous walkthrough.
- The archive comparison found 54 changed or added class entries. All 195,249 entries in the original archive are present. Every resource has the same length and CRC, and decompression and CRC validation passed for all 195,252 candidate entries.
- The two matched launch pairs logged the same error messages and counts as their respective controls. The offline fixture produced expected authentication and Windows performance-counter messages.

## Where to profile next

### In-world resource-pack reload

The combined candidate completed JEI registration and search, rendered five recipe pages, then reloaded the full graphics stack and observed the edited catalog entry with an 8 GiB test heap. The same candidate with a 5 GiB heap could open the game and run those interactions, but the full reload ran out of heap in Sodium/Minecraft model baking. Minecraft discarded the test resource pack, at which point the disposable process was stopped. The title-screen comparisons above all used 5 GiB.

The untouched original build reproduced the 5 GiB heap failure in the same JEI world and reload sequence. It also removed the selected pack. The two 5 GiB reload failures and the successful 8 GiB candidate run were observed on this machine. Determining a minimum heap for other hardware, mod sets and resource packs requires additional testing. The next memory investigation should capture live model geometry during the overlap between the old and new resource sets.

Earlier concurrent graphics tests also exited with Windows access violation `0xC0000005`. One preliminary control launch reached the title screen and had the same exit at shutdown. The four clean timing runs, solo furnished-city walkthrough and successful 8 GiB reload each ran with one test game client at a time. The traceback identifies the Java heap failure separately from the native access violations.

### Remaining candidates

| Area | Evidence and next measurement |
| --- | --- |
| Diagonal walls | Wall registration accounted for 895 baseline samples with `DiagonalWalls.register` as the first Jugcraft frame. Much of the work is Minecraft constructing state caches. Use parity tests for waterlogging, wall height, redstone and diagonal collisions before changing this path. |
| Client assets | The baseline client stitched a 16,384 × 8,192 block atlas and loaded 1,887 GeckoLib models plus 870 animations. Measure reload time, peak graphics memory and visible model use on a second GPU before changing asset loading. |
| Aircraft audio | `AircraftSounds.tick` searches the client renderable-entity list for powered aircraft each tick. Profile a busy city with and without aircraft. Load/unload tracking would require sound lifecycle checks across dimension changes. |
| Network | Academy climate updates run every 40 ticks per compatible player, including unchanged empty lists. An equipped botanical item finder resends up to 128 positions every five ticks. Measure actual bytes with players present. Any change must handle same-dimension respawn and the finder overlay's 20-tick expiry. |
| Towns and saves | Apartment lookup already uses a chunk index, resident care is gated to 1,200 ticks, and town construction limits work per tick. Western district saves protect installation and rollback checkpoints. Profile a busy settlement before changing those boundaries. |

## Repeating the checks

Use the same built mod and installed Fabric dependencies for the control and candidate. Use disposable copies of the same game directory and furnished world. Run launches sequentially with identical JVM arguments, options, shaders and resource packs. Alternate builds and record the first title-screen marker. For attribution, repeat with `-XX:StartFlightRecording=settings=profile,filename=startup.jfr,dumponexit=true` and inspect the recording with the JDK's `jfr view hot-methods` and sampled stacks. Record whole-client launch time separately from CPU time for individual operations.

The local verification directory is `build/performance-audit`. It contains the launch harness, JVM arguments, per-run logs, native GameTest XML, flight recordings and archive-entry comparison. The focused client, server and catalog parity evidence lives in `build/perf-audit-client`, `build/perf-server-audit` and `build/performance-audit-startup`.

The local test JAR is `build/performance-audit/optimized.jar`. Its SHA-256 is `3870c805c7039ed42e46b6e8c795a5e82b15c5315231551ea886248a6dfc1840`. It was built by compiling the edited Java sources against the complete runnable development JAR and replacing the affected class entries. The sparse working checkout had no Gradle wrapper or root build file. This audit used native targeted tests and disposable game directories.

## November 30 follow-up on the 5 GiB client

The previous full JAR exhausted its Java heap on the first in-world resource reload with Sodium. Full collections repeatedly retained about 5113 MiB of the 5120 MiB limit. During reload the two resource generations held about 11.55 million baked block quads. A large part of the live heap was geometry allocated before reload even started.

Trinkets constructed 391 living-entity render layers. Each layer baked all 83 wing skins, although they use six fixed shapes. The client now shares those six shapes and bakes each on first use. Each queued draw captures its wearer's pose, then applies it when that draw executes. Both skin sheets retain their original texture, order, light and attachment transform.

| At the initial ready measurement | Previous full JAR | Wing fix |
| --- | ---: | ---: |
| Live Java heap after a collection | 3.04 GiB | 1.92 GiB |
| Minecraft model-part vertices | 15,642,320 | 430,856 |
| Sodium model cuboids | 652,483 | 18,672 |
| Wing renderer objects | 32,453 | 83 |
| Baked block quads | 6,048,755 | 6,048,755 |

The measured candidate included JEI in addition to the baseline's mods. Live class histograms measured 2.72 GiB after the first in-world reload and 2.74 GiB after the second. A separate run without heap inspection briefly filled the 5 GiB heap and spent about 1.1 to 1.3 seconds in each of three full compactions. Reloading can still pause the client.

### Windows native crash during shader compilation

Two independent terminal crash dumps recorded the same Windows access violation on Minecraft's Worker-Main-1, once with stock rendering and once with Sodium. Both call stacks included the native shader compiler. A Java compiled-method entry probe tried to write 32 KiB below the stack pointer. In the stock capture, about 888 KiB of the thread's 1 MiB stack reservation still lay below that address. In the Sodium capture the JVM compilation log mapped the instruction to the entry of `java.lang.invoke.MethodType.hashCode`.

On Windows HotSpot 25, `-XX:+UnlockDiagnosticVMOptions -XX:+AlwaysPreTouchStacks` prepares the usable stack pages when each Java thread starts. The runtime logged about 998,000 bytes touched for a default 1 MiB stack. These pages consume native memory in addition to the Java heap. Windows HotSpot 25 development client launches now use the options automatically. Modrinth players can append the two options in their Jugcraft instance's **Settings > Java and memory > Java arguments**, save, and relaunch. The launcher controls JVM arguments for imported packs. [OpenJDK stack initialization](https://github.com/openjdk/jdk25u/blob/master/src/hotspot/share/runtime/javaThread.cpp) · [Modrinth pack format](https://support.modrinth.com/en/articles/8802351-modrinth-modpack-format-mrpack)

### Reproducing the full-client check

With the full mod, Sodium and JEI installed, Iris absent, and a 5120 MiB heap, run the Fabric client GameTest `FullClientReloadTests`. It creates a disposable world, selects a temporary language pack, reloads and checks its translated value. It then restores the original selection, reloads again and checks that the translation disappeared. It checks botanical geometry, all 83 wing texture pairs, six rig shapes and independent wearer poses. The test waits for visible chunks after reload and closes the world. Set the optional JUGCRAFT_RELOAD_CITY_SAVE environment variable to a furnished western waterfront test save to exercise a copied town instead of the flat world. The city fixture visits the roof at X 1156, Z 505, waits for at least 600 loaded chunks and for visible terrain to finish rendering, and records the effective options and chunk count. Minecraft streams a rounded area at this distance, so waiting for every corner of a 33 by 33 square would time out. A successful process must emit `FULL_CLIENT_RELOAD PASS heapMiB=5120 sodium=true iris=false jei=true` and exit zero.

Two fresh Sodium clients completed this test and exited cleanly using the stack options, one on Temurin 25.0.4.1 and the other on Modrinth's Zulu 25.0.4.1. Neither run used a debugger or forced heap inspections. Both used five-chunk render distance, six-chunk simulation distance and mip setting 2. Two additional stock OpenGL clients completed the previously failing workload, including reindeer and botanical pixie checks, three screenshots each, world teardown and exit zero. A fifth fresh client used the furnished western waterfront on Modrinth Zulu with render distance 16, simulation distance 12 and mip setting 4. It finished both reloads with 717 client chunks loaded, saved a screenshot showing the furnished town, and exited zero. All five ran on one GeForce RTX 5070 with driver 610.88.

The runnable production JAR was built from the complete pixie/reindeer JAR (195,502 entries). Only the wing renderer class and its two new nested classes differ. The 195,504-entry candidate has SHA-256 `f913aae20d04399530c8c78b43adf837d0b515251040fa45419e03efeb4383cd`. The native test profiles and heap evidence are under `build/reload-stability`.
