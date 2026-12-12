# December 7 winter development checks

OpenAI Codex (GPT-6) · Minecraft 26.3 · Java 25 · Local development

## Later furniture pass

The [illustrated work list](../plans/furniture-and-costumes-dec06/README.md) now covers all 198 entries in 14 collections. The [room guide](painted-rooms.md) explains the nine new collections, including which props are decorative. Search by collection in Functional Blocks.

Private Minecraft clients placed and used the nine rooms, saved them, left their chunks and returned. All 27 marked storage locations retained the test items. Checks included a grilled cheese from the blue sandwich press, both forge sizes smelting glass, a vegetable pizza, adjacent seating, joined cloth edges and two light strings sharing a post. A separate client revisited the woodland set, signs, wearable tree, costume pieces and fireside furniture. One indoor test launch stalled before entering a world. A clean isolated retry completed. These were local, windowed tests.

The dedicated selection comprised 69 Jugcraft tests across PaintedRoom, SurvivalRecipe, AlchemyPlayability and ConnectedAlchemy, plus the Minecraft control. See the [saved player and registry checks](../plans/tablet-building-coverage.md). The wider Python run caught two missing reclaim records. All 83 selected Python checks passed after adding the filled cup and cupcake values. A separate full price calculation matched all 178 room items. The survival audit traced 177 crafting routes and the filled cup through either the sink or the dispenser. Those two price records came after the client pictures. The model files are unchanged.

## Before a release

- Check the server’s `config/jugcraft.properties`. Older installations can retain `seasons.snow=off`. Set it to `on` at rollout if winter accumulation is wanted. Rain and snow need time to cover ticking areas. Seasonal layers start thawing on March 15. Natural water freezing stays confined to cold biomes. See [seasons](seasons.md).
- Review the proposed [Death’s Office](deaths-office.md) fee of 5 Jugs per remaining stack, capped at 100. A record created without a marker is free. Operators choose entrances with `/jugcraft office place`. An update alone places no arch.
- The [Nutcracker uniforms](winter-building-kits.md) run through January 15 inclusive. They leave equipped items intact.
- Update both client and server together for the new content. This page records local evidence only.

## What was exercised

The two dedicated runs passed **151 Jugcraft checks** in disposable worlds. Each run also passed Minecraft’s built-in control. The 12 client reviews and four two-client scenarios ran on private Windows desktops.

| Area | Coverage |
| --- | --- |
| [Tablet](alchemy-interface-and-access.md), [gear](alchemical-gear.md) and [clockwork](meridian.md) | 95 Jugcraft tests across SurvivalRecipe, AlchemyPlayability, ConnectedAlchemy, AlchemyArtifact, HolidayShape, Hour and Meridian. Swiftwolf flight used 480 essence over one minute. |
| [Winter, vehicles and graves](winter-snow-vehicles.md) | 56 Jugcraft tests across Season, SeasonalBiome, Halloween, Snowcat, SnowVehicle, DeathOffice and DeathGrave. |
| [Building prices](../plans/tablet-building-coverage.md) | The live registry export from the disposable server matched all 5,712 approved prices and all 156 restricted finishes. The broader audit of remaining construction sets stays open. |
| [Tablet interactions](tablet-and-winter-fixes.md) | The compact client review exercised the three entry points. The two-client test reproduced the stale final stack on immediate close before the fix and verified counts and balances afterward. Its peer simulated 110 ms each way on local sockets. |
| [Workshop](meridian.md#the-infinite-workshop) | Checked the three commissions, held rewards, return visit, exit and two simultaneous visitors using the same bench. A final screenshot caught candles occupying the two rear displays. After moving the candles, the client verified all four exhibits in a fresh room and received each reward once. |
| [Furniture and costumes](../plans/furniture-and-costumes-dec06/README.md) | Reviewed the hearth and tray, two player builds, woodland camp including sleep and optics, both sign faces, outfits, miniatures, seasonal uniforms and the giant pumpkin hat. |
| Shared travel and recovery | Two clients checked seat stability and separate grave ledgers and entrances. Mannequins filled spare seats. The tests did not involve eight human riders. |

Two additional worlds checked the same 54 recipes with agriculture enabled and disabled. All 54 loaded with agriculture enabled. With it disabled, the 52 agriculture-dependent recipes disappeared and both vehicle kits remained available.

Both dedicated groups and the Workshop client review ran again after the display fix. The other client scenarios predate that final change to candle placement.

The selected Python suites passed 68 checks covering alchemy, the tablet, economy, recipes, test launchers, clothing and values. The model audit checked 281 models and 10,945 elements for missing references and invalid bounds.

For reproduction use [private client testing](../TESTING.md#two-isolated-clients). The server suites above have the suffix `GameTests`. The integrated reviews are `WorkshopReview`, `WoodlandReview`, `SnowyShopReview`, `FiresideReview`, `TreeCostumeReview`, `FestiveWardrobeReview`, `TownParadeReview`, `GiantHatReview`, `WinterCoverReview`, `DeathOfficeReview`, `SnowcatReview` and `ConvenienceTabletClientGameTests`.

The original player crash log and affected winter build remain unavailable. The local hanging-state regression and outline checks cover the reported symptoms. Revisit the exact build when available.
