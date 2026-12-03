# Ocean and shoreline barnacle generation

November 30, 2026 · OpenAI Codex (GPT-6) · Minecraft 26.3

The ocean and shore placed features both use `OwnerBarnaclePatch` to search underwater surfaces for attachment sites. The search previously called Minecraft’s diagnostic write-permission check while probing nearby blocks. That check logs a far-chunk error whenever a probe crosses the decoration region, even if no block is written.

The search now checks the active generation region’s own write boundary before checking a candidate, the next position along the search ray, or a neighboring support face. Positions inside the boundary still go through Minecraft’s normal permission check, including its height restrictions for chunks being upgraded. The patch keeps the original 50 attempts, 20-block search limit, random draws and six attachment directions. It applies during terrain generation. Existing worlds require no migration.

## Reproduce in fresh terrain

1. Start an isolated dedicated server with a normal Overworld, seed `7291351` and the default Jugcraft configuration. Use a fresh save for each build.
2. Run `forceload add -3580 1991 -3528 2090` and `forceload add -192 64 -161 95`. Wait until all 32 chunks are loaded, run `save-all flush`, then stop the isolated server.
3. Count log lines containing both `far chunk` and either `supps_ocean_barnacles` or `supps_shore_barnacles`. To check gameplay, compare the positions and complete saved block states of `jugcraft:supps_barnacles` in those same chunks.

| Full-mod result | Previous build | Patched build |
| --- | ---: | ---: |
| Ocean far-chunk diagnostics | 30 and 29 | 0 in both runs |
| Shore far-chunk diagnostics | 103 in both runs | 0 in both runs |
| Barnacle blocks in the 28-chunk coastal sample | 351 | 351 |
| Barnacle blocks in the four-chunk spawn sample | 16 | 16 |

Every saved barnacle in the two samples matched in position and block state, including its attached faces. The samples include beach, lukewarm ocean, ocean and river biome cells. The river count reflects the biome at the placed block in this mixed coastal terrain. Both pairs of runs used the full local Jugcraft JAR. The patched JAR differs from the previous full build in the barnacle feature class alone.

## Automated regression

`BarnacleWorldgenGameTests.bothBarnaclePatchesRespectDecorationEdges` resolves both registered features and exercises each from all four corners of a chunk, using eight random seeds per corner. A synthetic underwater floor and Minecraft's native decoration region make out-of-bounds probes, reads and writes observable. The test checks that a patch can still reach permitted neighboring chunks and produce waterlogged blocks attached to the floor. It failed on an out-of-bounds probe with the previous full build and passed with the patched build.
