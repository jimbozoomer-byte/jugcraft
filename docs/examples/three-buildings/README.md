# Three buildings for a creative test world

These are optional Minecraft 26.3 structure templates for a world running the matching Jugcraft build on both sides. Copy this entire folder under the test world's `datapacks` directory. The file `pack.mcmeta` goes immediately inside the pack folder. Reload the world and check `/datapack list enabled`. Nothing generates automatically.

**Back up first.** Each command writes into the world. Use a clear, empty site with all chunks loaded and enough headroom. The template ignores air, so trees and existing walls can block doors and fill rooms. Use separate sites for each example. Operators can place a build without any global generation changes.

Stand two blocks west and two blocks north of the desired lowest corner. Stand with your feet at the Y coordinate where the lowest layer should appear. Width runs east and depth runs south. The entrances face south. The commands use the tested orientation.

| Building | Width × depth × height | Occupied cells | Command |
| --- | --- | ---: | --- |
| Three Banners | 23 × 21 × 22 | 2,606 | `/place template jugcraft_examples:gate ~2 ~ ~2` |
| Hart Hall | 15 × 18 × 17 | 1,571 | `/place template jugcraft_examples:hall ~2 ~ ~2` |
| North Mill | 27 × 25 × 21 | 2,605 | `/place template jugcraft_examples:factory ~2 ~ ~2` |

* The gatehouse starts one layer below the road. Cross the moat and use the centre lane to lift the three gates together. Aim at the remaining overhead rail to lower them.
* In the hall, face the throne from the entrance. Climb the ladder on the left near the entrance to reach the weaving loft.
* The mill has two stacks, a raised gallery and a loading shutter. Use one lane to open the bank. Bring your own supplies for the meters. The examples contain no mobs or stocked inventories.

For manual builds, place a portcullis once per lane at floor level. Place a shutter at the top of each clear lane under its lintel after the floor is complete. Other sections appear automatically. Keep overhead space clear and add the moat water last.

## Provenance and checks

OpenAI Codex (GPT-6) built these examples from the original Jugcraft scenes in `YardClientTests`. They have finished backs, freestanding footprints, the hall loft and mill access stairs. Repeating the cutaway screenshot test does not overwrite these files. Edit a copy in a scratch world. When exporting, keep the lowest northwest origin, omit air and entities, and empty all storage first. Recheck the dimensions, inventories, both moving entrances and the loft ladder.

The local client round trip saved each template, loaded it from disk, placed a second copy and opened both entrances. A separate server test loaded the zipped pack and used all three commands. After settlement all 6,782 occupied cells matched the expected blocks and states, allowing grass and dirt to interchange. The pack can be removed after placement while Jugcraft stays installed. Removing a pack leaves placed blocks in the world.

[Building guide](../../features/builders-yard.md)
