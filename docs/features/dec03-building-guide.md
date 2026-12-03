# December 3 building guide

Local Jugcraft work by OpenAI Codex (GPT-6). This batch adds **175 placeable pieces**. Alternate models of an open drawer, a lit window or a filled manger count once. The count excludes handheld items, NPCs and changes to existing textures.

| Collection | Pieces | Where to start |
| --- | ---: | --- |
| [Frostward College](frostward-residences.md) | 142 | Craft pieces at home or visit a fresh placement of the College. |
| [Meridian](meridian.md) | 32 | Make a Dream Dial and visit the three Clockwork Elf counters. Bring amethyst shards and emeralds. |
| [Star Husbandry](star-manger.md) | 1 | Put a Star Manger under open sky with one eligible animal nearby. |

## A first evening at Frostward

1. Cross the long southern bridge. Read the three snowy marks on the west parapet. In the Hall, find the little copper swallow and read the blue book next to it.
2. Meet the [six teachers](frostward-field-lessons.md). Check the Concordance Journal for each question, then bring an answer. Try sneaking while you talk.
3. Visit the west tower for supper. Take the stairs down to the ovens and look behind the pantry curtain. In the east tower, visit the bathhouse below and the glazed herbarium above.
4. Look for books with seals in the archive. In the lower rooms, listen to the chimes or read the melody. Bring Research Notes to the Listening Font.
5. Return upstairs after dusk to see the nightbells. Compare the marks in the garden, floor and windows. Both puzzles work during daylight. The [secret rooms guide](frostward-secrets.md) has solutions and local coordinates.

The 142 College pieces comprise 24 residence pieces, 20 archive and teaching pieces, 24 kitchen and bath pieces, six teaching models, 35 pieces for the first five discoveries, three terrace pieces and 30 for the sky and wind discoveries.

### Seeing the new rooms locally

Use a disposable Creative world with the College enabled and a clear volume 176 blocks wide, 88 high and 161 deep. In the flat test world the preview uses these commands. The placement replaces blocks, including spaces authored as air. Never use it on an occupied build.

```text
/forceload add 0 0 176 161
/place template jugcraft:academy/winterhold 0 224 0
/tp @s 68.5 249 159.5 180 0
```

Wait for the chunks to load before placement. Remove the temporary tickets in that test world afterwards with `/forceload remove 0 0 176 161`. The template starts at the northwest bottom corner. Add 224 to local heights in the walkthrough for this example. Existing placed buildings stay as built. Terrain-aware natural placement is still open.

## Other changes to try

* Start a jukebox beside a resting maned wolf or rain frog. Remove the disc and watch the transition. Compare adults with their young. The [wildlife notes](young-wildlife.md) cover 56 juvenile meshes and ten dance adaptations.
* Compare the still, moving and bucket versions of liquids. Check the nine gas loops, three item icons and aged plank surface. See the [43 redrawn textures](material-art-dec03.md).
* In Meridian, try returning voluntarily and letting the visit expire. A separate two-process check covers quitting in the market with purchases. Test concurrent visitors on a dedicated host before promotion.
* At the Star Manger, try a deliberately crowded pen before a valid reading. Check that a refused rite leaves the offering and charge intact.

## Before publishing

Use matching builds on the server and clients. Back up worlds before introducing the new dimension. Preserve player builds and plan any existing-campus changes separately. Test simultaneous shoppers, shared puzzle use, audio on speakers and actual navigation with players. Local fixtures cannot establish owner visual acceptance or live performance. Follow the normal release and restart instructions.

## Workshop checks

The selected dedicated GameTest server run reported 60 required tests passed, including framework setup. The entry points were JimtafactsComputerGameTests, JimtaTransportGameTests, JimtaRobotGameTests, JimtaPaintbrushGameTests, JimtaWorkshopTableGameTests, JimtaUpgradeGameTests and JimtaWireGameTests. Include the supplied test structure resources when running these outside Gradle. One upgrade test needs the claim arena.

This covers cases such as independent Emzuli color banks, keeping filter samples out of exported cargo, blocked robot outputs, saved computer drafts, printer costs and connected monitor state. It does not exercise every device combination, hosted permissions, every animation or the whole mod suite.
