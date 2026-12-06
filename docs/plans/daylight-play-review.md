# Daylight factories, field notes and fishing

Local Jugcraft work by OpenAI Codex (GPT-6), December 5, 2026. Use matching builds on both sides. This page records development checks and a short play route. It does not authorize a release or a live world change.

## Try the new buildings

Use the [optional creative examples](../examples/daylight-factories/README.md) in an empty test world. Both commands replace the entire rectangular volume, including air. For survival, the [building lists](../examples/BUILDING_LISTS.md) give quantities and recipes without placing anything.

1. Start at **Sunline Dispatch** in daylight. Follow the clock tower to the waiting room. Try the chairs and files. Look up through the joined skylights, open a transom and check the sight line across the loading bays. Change a bay number in both directions and read it with a comparator. Power a lane signal. It needs its own redstone input.
2. Return after dark. Check the height of the lights, frame spacing and how well the two wings read from the road. [Sunline Works](../features/sunline.md) includes 44 new pieces.
3. Enter the **Pattern Shop** from the north. Follow the roller tables and crane rails. Move a tool on the six-slot shelf and watch the comparator output change. The shelf stores tools. The suspended ladle and hoist are decorative. The shop adds 40 pieces.
4. Try a [gear pour and a press batch](../features/bulk-furnaces.md). The basin needs its back against the bottom course of the bulk steel foundry, fuel, steel, a fired lining, a mould and air. Pump by hand or supply 8 KE per tick to the bellows. Turn the other crank to drive the press at 16 KE per tick. Check the flywheel, ram and output. Look for a clear next step when the output is full.
5. For a fresh start, open [First builds](../features/first-builds.md). Power and Steel are joined by Cable, Circuits, Casting and Press. Compare the starting basket with the smaller list after trading for a part or marking a machine as placed. Factory supply plans separate electricity, shaft demand, manual work and heating fuel.

## Try the guide

* Press **B** by default, then **Contents** if needed. Open [Find items](../features/field-journal.md#find-items). Search for raw tin, tomato seeds and a Hollow location. Compare the height and harvest hints. Follow an ingredient from a build list and return to the same plan. Try Ctrl+F, F6 and the shortcut help.
* Open [Magic recipes](../features/field-journal.md#magic-recipes). The stock data offers 752 entries across Nouveau, garden magic and the forge. Aim at the centre of a plate foundation before opening its layout. Replace one expected tile with stone. Check, trace in the world, repair it and confirm the mark disappears. After changing a server recipe, refresh the book.
* Open [Angler’s log](../features/field-journal.md#anglers-log). Compare the local list before and after casting across a biome edge. The float takes priority. Land a fish, check its entry, follow Sources and come back. Records start with rod catches on this build. Old inventory never awards an earlier catch. The 38 stock species can still have conditions beyond biome.

## Repeat the checks

Run the source checks from the checkout root. Keep Minecraft reviews on the [private test desktop](../TESTING.md). Never point them at a personal instance.

* Run `python tools/field_sources.py --check`, `python tools/batch_press.py --check`, `python tools/bulk_furnaces.py --check`, `python tools/test_building_examples.py` and the standard mod data audit.
* Build `jar gametestClasses gameTestMetadataTest`. Run the full dedicated GameTest manifest with the matching packaged mod. Keep test classes outside the mod JAR.
* At 1920 × 1080 use SunlineReview, PatternShopReview, AnglerReview and MagicRecipeReview. The two building fixtures save structures in their disposable worlds and place copies in fresh chunks.
* At 960 × 720 repeat AnglerReview and MagicRecipeReview. Add ItemSourcesReview, FirstBuildsClientTests, FactoryClientTests, BatchPressReview, CastingReview and GuideKeyboardReview. Check the return link from a fish’s item page while the log is loading.
* For an independent placement check, enable both example packs on a disposable server. Place all five structures at clear sites, compare their footprints after settlement, save and reopen. Confirm the shop’s fitted tools. A staged catch is useful for checking records. It cannot establish natural bite frequency or balance.

### Repeat the multiplayer check by hand

Use two fresh player profiles on the same disposable server. Have one land a fish while the other keeps the book open. Refresh both books, search for that species and compare the two entries. Disconnect both players, close the test server normally, restart it on the same save and check again. Confirm the first player kept the record and the other still has none. Check the fitted gear mould and plate die at the shop again.

For a conspicuous recipe change, make a temporary pack in that test world. Copy `pack.mcmeta` from the daylight examples. Save the following as `data/jugcraft/jugtania_recipe/ledger_test.json` inside the temporary pack.

```json
{"type":"terra_plate","ingredients":[{"item":"minecraft:stone"}],"mana":321,"result":{"item":"minecraft:diamond"}}
```

Enable the pack and reload. Both players should find `ledger test` under Magic recipes. Change the cost to 654, run `/reload` and press **Refresh** in both open books. Both should show the new amount without reconnecting. Keep this cheap diamond recipe out of ordinary saves and releases. Remove the temporary pack from the test world and reload before reusing the world.

## What still needs a player

Review scale, pacing, keyboard comfort and readability in an ordinary survival session. Try noisy machinery, low light and competing loads. Compare the guide with any nonstandard server recipe packs before promising complete coverage. The previous [workshop and Reverie review](workshop-play-review.md) still tracks sound and encounter feedback.

## Local evidence on December 5

The offline build, test metadata check and data audit passed. The audit checked 17,517 material IDs. The archive check compared 89 common classes, 78 client classes and 792 changed resources with their build inputs. It also checked the client mixin entries and excluded the test fixtures. The local review JAR has SHA-256 `f029baa8103b8b1c1e8206df07537f0183da7e2cc9034f6eb192e6872bab5a11`.

The wide and compact client groups above passed against that archive on private desktops. The first compact run exposed a fish selection reset between the item link and the server’s first reply. The packaged client retains the requested species. Offline profiles logged authentication, Realms, Windows counter and graphics option warnings. A search for the 102 changed blockstate and item names in six client logs and the final dedicated log found no warnings or errors naming those pieces.

The optional local browser guide uses 430 item images captured from the game and 33 play views. Its five plans come from the same files as the optional ZIPs. The repository exporter and six Python tests cover the underlying data. The separate offline viewer passed 1,388 comparisons against an independent materials calculation, including partial stock. Chromium also checked project save and restore, invalid input, navigation, layer totals and eight widths from 320 to 1,280 pixels, alongside a 1,440-pixel desktop view. Edge completed the page assertions but its automation driver errored while closing. The matching Chromium driver closed normally. A fresh export and rebuild from the separate authoring archive reproduced the HTML, both data packs, the CSV and the plan JSON byte for byte.

### Two players and the optional packs

Two private clients joined one disposable loopback server. The test installed the two ZIPs after world creation because the Fabric new-world helper clears any previous world first. The first attempt, with the packs staged before world creation, had no templates. After the correction, both clients found a temporary plate recipe at 321 mana. A server reload and a book refresh on each client showed 654 mana. The temporary recipe exists only in that test.

A rod retrieval with an accelerated bite registered a carp. A separately staged 44.25 lb Atlantic Cod then appeared as a personal best for its owner. The visitor saw no recorded rod catch for that species. Neither check measures ordinary fishing rates.

The placement comparison covered 48,524 specified cells across all five plans, including cleared space where the template specifies air. The shop started with both fitted tools and produced a steel gear and eight plates during observation. Its working parts changed state. One covered grass block in Three Banners became dirt. All other block IDs matched.

A fresh game process opened a copy of the saved world directly, without creating a new world. The owner’s record was still visible. Both tools remained fitted, and the machines had reached two gears and twelve plates. The repeat comparison found nine grass cells had become dirt in Three Banners, with no other block ID differences.

### Dedicated tests

The first full run exposed a test fixture looking up a pipe before registration. After deferring that lookup, the three routing cases passed. The next run exposed a remote claim test counting its drop before the area was ready. It now waits for both sides of the boundary to tick entities, releases the forced chunks and still requires exactly one drop. Both fixes affect only tests.

The final dedicated run with the packaged mod passed all **4,550 required tests** in 7.594 minutes of test time. The server then shut down normally. This was a disposable test server. No live world was changed.
