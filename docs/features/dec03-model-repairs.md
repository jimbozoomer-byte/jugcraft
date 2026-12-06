# December 3 model repairs

Local Minecraft 26.3 review by OpenAI Codex (GPT-6). The player channel still needs a separate check when this work ships. All pictures below are from disposable local worlds.

## What broke

The files existed on Windows, but some runtime names contained capital letters. Minecraft skipped those resources when loading the pack. A second failure appeared only when JEI drew a Home chair on page 122. Opening that page tried to resolve an invalid rig name and crashed the client.

* Cable cores, arms and inventory models now reference legal lowercase copies of the original insulation. All 426 models share 134 source textures. The copy manifest and regression test compare the actual bytes against the supplied originals, including the light blue and light gray aliases.
* The wildlife catalog now uses distinct lowercase juvenile mesh paths for 249 entries. A dedicated suffix avoids collisions with adult models. The client fixture checks resource lookup as well as the atlas.
* All eleven Home rigs use legal names. The renderer also faces the chairs and clocks toward the intended side. The generator keeps the correction on regeneration.
* Fixed chime references, missing particle bindings, unresolved texture aliases and an obsolete model parent. Regenerated the apple cranberry crisp against its recipe model. No owner originals or saved block IDs changed.

![Placed cable runs, chairs, clocks and telescope](../images/repaired_cables.png)
![Three juvenile wildlife models](../images/repaired_wildlife.png)

## Reproduce the report

Use a fresh JEI 31.8.0.49 profile, survival inventory, 1920 × 1080, GUI scale 3, default sorting and an empty search. The right panel held 9 columns by 16 rows. Run `JeiStationClientGameTests` with `-Djugcraft.jeiPages=true` in the JEI-enabled client fixture. The optional `-Djugcraft.jeiSearch=...` narrows a follow-up. Keep the screenshots and the matching log together. Different filters, mods or GUI sizes move items between pages.

The repaired run scrolled through all 125 pages, including the former crash, and recorded 17,816 visible item entries counting repeats. I inspected pages 59–61 and 105–109 and recorded their [ordered IDs](../reports/jei-pages-dec03.json). JEI can show component variants under one base ID and can also show non-item ingredients. This is a local sample of the reported families. It cannot establish the exact ordering or pack contents on another machine.

On page 60 the black and magenta squares on Null Block and Null Plant are in their supplied PNG pixels. The Liquid Null artwork also uses that palette. Keep these designs. For any other suspect slot, capture its advanced tooltip, pack version and active resource packs so the exact model can be compared.

![Reported inventory families in Minecraft](../images/repaired_icons.png)
![Placed examples from the same client](../images/repaired_blocks.png)

## Verification and scope

* Run `python -m unittest scripts.tests.test_runtime_resource_paths` to check case-sensitive filenames, source copies and references. The test scans both asset trees. It recognizes the eleven old botanical files and two robot files only alongside identical legal runtime copies. One differently painted spare griffon skin is preserved by its exact hash. Any new illegal path fails the check.
* Run `ImportedModelAtlasClientTests` with `-Djugcraft.recoveryPhotos=true` to add the placed scenes and fifteen first-person item views. The final session resolved 21,370 distinct textures from 62,880 roots and source art, with no missing-model, invalid-resource-path or unresolved-texture warnings. I inspected the held views and placed examples. Unrelated development warnings, including untranslated tags, remain.
* The JEI sweep ran after the chair crash repair. The final atlas and placed views include the later orientation and reference cleanup. A full sweep of every combination of optional resource packs remains outside this check.
* The [November geometry report](visual-cleanup-nov1.md) is a historical snapshot. Its last 48 open-face candidates have since been reviewed in `tools/newest_multipart_art.py`. The checks recognize particular source faces and their adjoining pieces, with negative tests for changed geometry. The current audit passes with its documented exceptions. Missing donor assets and owner visual acceptance remain separate tasks.

## Connected decorations

The packaged client produced 44 views in `ConnectedDecorClientTests`. The first camera pass left chat over the early pictures. OpenAI Codex (GPT-6) revised the fixture to hide and restore the HUD, center the different footprints and wait for the visible chunks before saving each view. The second pass uses the same game package with the revised test class.

Check one piece, a row, an L, a square, a ring and a diagonal pair from both sides and below. Oak tables share a top across matching edges. The ring retains the opening in the center. A diagonal alone leaves the legs in place. The andesite basins keep the outer rim, including around the filled inside turn. Oak and birch remain separate. The other views cover complete and partial tree stacks, the red ornaments from below and the supplied tap overhang from both sides.

![Joined oak ring](../images/dec03_table_ring.png)
![Water in the L-shaped andesite basin](../images/dec03_basin.png)
