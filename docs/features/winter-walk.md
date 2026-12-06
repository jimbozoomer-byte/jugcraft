# Winter Walk

December 3 local modeling work by OpenAI Codex (GPT-6). These **524 new craftable pieces** follow the [earlier 175](dec03-building-guide.md). Each block counts once, including pieces with several orientations, lighting states or inventory contents.

## Take a walk

The optional Winter Walk data pack puts the six furnished buildings around a square, with sixteen covered displays between them. Nothing runs on load. You can use every recipe in the mod without installing the exhibition.

1. Use the matching local Jugcraft build in a **spare creative Superflat world** with commands enabled. The exhibition replaces blocks. Keep it away from anything you want to save.
2. Add `Winter-Walk.zip` intact to the world's `datapacks` directory. Reopen the world or run `/reload`. Check `/datapack list enabled` if the template does not appear.
3. Stand on the ground near the middle of a clear plot. Allow 60 blocks east and west, 54 north and south, and 28 blocks of height including the ground. Load the surrounding chunks.
4. Run the command below once. The starting position is just north of the fountain. The offline field guide measures all offsets from this point.

```
/place template winter_walk:exhibition ~-60 ~-1 ~-54
```

The exhibition contains no residents. Some workers in the individual room photographs were staged to show normal interactions. The shop boards show prices anywhere. Buy from the actual town merchants. The College stalls display objects from the rooms. Visit a fresh College for the discoveries and their intended surroundings.

| Walk from west to east | Pieces | Try it |
| --- | ---: | --- |
| North, [Meridian Observatory](public-observatory.md) | 50 | Attach redstone to a sky clock. |
| North, [Vesper Garden](vesper-garden.md) | 83 | Read the four field lessons and check a growing plant. |
| North, [Current House](current-house.md) | 48 | Turn the crank, check the meter and light the lamp. |
| North stalls, [Frostward practicals](frostward-practicals.md) | 80 | Compare the eight schools' demonstration instruments. |
| South stalls, [Midden](frostward-secrets.md) | 37 | Look for the survey map and glasswork. The linked guide includes puzzle solutions. |
| South stalls, [stud farm](stud-farm.md) | 42 | Compare the textiles. Bring a mount near the ledger. |
| South, [House of the Night Letter](night-letters.md) | 60 | Open the eight-night forecast. A free adult villager can take the astrologer job at the desk. |
| South, [Rose & Rye](rose-and-rye.md) | 100 | Rearrange the flowers and baked goods. |
| South, [Copper Kettle](copper-kettle.md) | 24 | Read the two menus and ring the bell. |

## Other changes to review

* [Young wildlife](young-wildlife.md) includes new local artwork for missing variants and more animation coverage. Check the small birds, resting animals and shell poses.
* [Mounts and coats](stud-farm.md) explains the ledger, grooming and family traits.
* [Aircraft](visual-cleanup-nov1.md) covers the pilot view change. Compare both directions of turn, look around and check the passenger view during owner review.

## Rebuild the exhibition

Run `python tools/export_winter_walk.py PATH_TO_OUTPUT.zip` from the checkout. Use a new destination. The archive contains pack metadata and one structure for Minecraft 26.3. It assembles the same six sources as the individual templates, turning the southern buildings through 180 degrees with their stored stock intact. The market stalls take their contents from the College and stable catalogs. Run `python tools/test_winter_walk.py` to check coverage, paths, rotation, contents and archive structure.

Removing the pack prevents future placement through its command. Blocks already placed stay in the world and still require Jugcraft.

### Rebuild the optional offline field guide

Use `python tools/winter_walk_guide.py OUTPUT.html SCREENSHOT_FOLDER [MORE_FOLDERS ...]` with Pillow installed. Supply the Minecraft captures from the building, wildlife, flight and exhibition reviews. Give each block photograph the name `piece_BLOCK_ID.png` without the namespace. The room filenames are listed in the generator's `rooms` table. A numeric screenshot prefix such as `0004_` is fine. Later folders take priority, so a corrected shot can replace an earlier one. Missing pictures stop the export. Keep the large captures and output outside the checkout.

The guide embeds its photos for offline use. Each card gets its ingredients and yield from the actual recipe, and its map from the structure. The building list combines ingredients across selections and rounds quantities up to complete crafts. Save the list as text before closing the page.
