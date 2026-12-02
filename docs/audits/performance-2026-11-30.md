# Jugcraft performance follow-up, November 30, 2026

This pass starts from the [November 29 optimized build](performance-2026-11-29.md). It targets repeated block geometry construction, unchanged academy and finder messages, and the cost of discovering aircraft for engine audio in populated client worlds.

## Block geometry

The 21 candle holders have 4,032 registered states and 43 distinct ordered sets of cuboids. Registration now evaluates selectors once per rule and reuses the shape compiled for each matching set, including across holder colors. The current definitions require 588 box unions instead of 52,080. For carpeted stairs the native stair outline still determines the result. The common outlines reuse their carpet geometry, and an unfamiliar native outline takes the original calculation path. Carpeted slabs reuse their fixed outline.

A native server test enumerated all 26,048 states across the 21 candle holders, carpeted stairs and carpeted slabs. It hashed each state name and the ordered double-precision bounds of every selection and collision box. The SHA-256 matched on the November 29 control and this pass, `2c662933565f7b98bc624d792b30401bd1908177e927f92af6fdf949998bdeda`.

| Geometry measurement | Prior optimized build | Follow-up |
| --- | ---: | ---: |
| Distinct selection-shape objects returned during the state sweep | 26,048 | 68 |
| Median thread allocation for one warmed selection sweep | 87,781,376 bytes | 0 bytes |

The allocation measurement used a preallocated result array, two warm-up sweeps and seven measured sweeps in Minecraft. It measures allocations during shape queries. It does not estimate total heap use during play.

## Networking

| Scenario | Previous traffic | Follow-up traffic |
| --- | --- | --- |
| One stationary player inside one academy for 1,800 climate checks | 1,800 packets, 100,800 encoded bytes | One packet, 56 encoded bytes |
| One unchanged 16-position Overworld item-finder result | 149 payload bytes every five ticks | An initial 149-byte payload, then a zero-payload repeat every five ticks |
| An empty finder result that stays empty, with repeat support | A full empty result at each check | An initial clear, then silence |

Academy comparisons use the ordered site list for each player and dimension. Nearby players share the ward validation work for that dimension during the pulse. The native test used two embedded play connections and exercised the 256-block boundary, changes to stations, an empty result, a rapid dimension round trip and a same-dimension respawn. The 1,800-check figure is a simulated interval. Its encoded-byte count includes the custom channel ID and excludes transport framing and compression. Finder byte counts are payload bodies only. A repeat still uses a network frame and channel ID.

The finder still performs its five-tick scan and access checks, and visible marks still expire after 20 ticks without a refresh. The server sends a full snapshot on changes, including reorderings. Clients without the negotiated repeat channel continue to receive the existing full packet. An isolated sender/codec test passed 2,273 assertions, including 258 comparisons with the previous codec across both dimensions and every list length from 0 to 128. A separate check of the compiled respawn callback confirmed that the first result after player replacement is a full snapshot.

The final client also received both packet types from an integrated server. It passed checks for independent scry and diviner overlays, expiry, a clear, a dimension transition and disconnect cleanup.

## Aircraft audio

Client entity load and unload events maintain the IDs of tracked aircraft. Entering a different client level seeds that index from the world's tracked entities once. Ordinary sound ticks resolve those aircraft IDs directly. Existing engine thresholds, rider routing and sound files are retained.

In a Minecraft client with 517 tracked entities, including four idle aircraft, median discovery time went from 1,886 to 53 nanoseconds per tick. The fixture warmed both implementations, then ran 15 alternating pairs of 4,000 calls each in the same world. It also exercised engine start and stop, sound position, replacing an entity with another using the same ID, a dimension change, and disconnecting and rejoining.

## Build and verification

The local candidate is `build/performance-followup/optimized.jar`, SHA-256 `9d61840186a51cc821d6acef67b1b2109efa832bfc9d152a784b5a7b69cb8416`. Nine Java sources were compiled against the previous runnable build. The prior source for all 17 original class files matched the previous build's normalized disassembly. The candidate retains all 195,252 original archive paths. The 18 differing class entries include one new finder repeat packet class. All resources have the same recorded size and CRC, and the complete candidate archive passed a decompression and CRC check.

The working checkout is sparse and has no root Gradle build. The verification fixtures, logs and native test reports are under `build/performance-followup`, `build/perf-academy-followup`, `build/perf-finder-nov30` and `build/perf-aircraft-discovery`. All game tests used disposable profiles.

The final dedicated-server run passed all 22 required native GameTests. In addition to academy networking and geometry parity, this covered the existing industrial cable outlines, sled behavior, race routes, the goblin tow, western building frontages, rollback and the park mime.

In a separate 5 GiB client walkthrough of the furnished western terraces, the red runner completed the hairpin in 12.85 seconds, the toboggan completed the tunnel in 18.15 seconds, and the goblin tow carried the seated kicksled from Y=67 to Y=91. Both recorded race times and the tow endpoint matched the November 29 walkthrough. The final client exited normally.

An initial combined graphics run exited with Windows status `0xC0000005` after resource loading and before any scenario pass marker. The previous audit had observed the same status on the control. The subsequent 5 GiB client run on the final artifact completed the aircraft and finder scenarios and exited normally. The faulting module in the first run is unknown.

There is no new whole-game launch, FPS or live-server TPS figure for this pass. A separate target for future profiling is peak memory during a full resource reload with JEI active. The previous audit reproduced a 5 GiB reload failure on the control and candidate and completed that scenario with an 8 GiB heap.

A SHA-256 comparison of the packaged GeckoLib JSON files found 406 additional copies of identical model definitions among 1,887 model paths and 381 additional copies of identical animation definitions among 870 animation paths. The extra files account for 12,488,325 uncompressed source bytes. The next experiment is to measure repeated decoding and retained heap during reload, then test whether immutable parsed data can be shared. Each resource ID needs to remain independently overridable by resource packs, and each animated instance needs its own mutable state. The file count alone gives no estimate of a memory or launch-time saving.

