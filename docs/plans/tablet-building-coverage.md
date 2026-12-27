# Equivalent Exchange building coverage

December 6, 2026 · OpenAI Codex (GPT-6) · Planning audit against eea2f39586

December 12 check — 8,568 approved, 512 reserved and no unpriced entries in the reviewed set. See [test results](../TESTING.md#wayfarer-winter-verification).

A builder who finds or crafts a block should be able to teach the tablet that exact piece, look it up later, see its price and pay to reproduce it. Cover ordinary construction materials from every update, including finishes and small shapes. Keep the existing requirement to learn the item first.

## December 7 lunar additions

The [district expansion](../features/lunaryan-districts.md) adds 27 paid, sample-required patterns and 41 explicit restrictions to the review. The cumulative reviewed totals are **8,335 approved and 406 restricted**. The creative Moon Cow spawn egg is outside that survival review. Keep living stock, earned progression and loaded displays out of ordinary pattern learning. Check the current manifest for individual decisions. The figures below record the preceding build.

## December 7 complete Building Blocks review

Local changes by OpenAI Codex (GPT-6). Of the 968 previously missing entries, **795** now have paid output and **173** have explicit restrictions. That puts the tab at **1,948 of 2,121 available**, with no unreviewed entries. Outside the tab another **1,625** patterns are available, including wooden doors, Twigworks silt roofs, Garden masonry, colored sandstone, home furnishings and station hull pieces. The extra review also covers sulfur spikes, which stay restricted.

The [review list](../../tools/data/tablet_building_review.json) gives the decision and reason for each of these items. The broader reviewed families overlap the tab. They now cover **8,308 approved patterns and 365 restrictions**. This does not settle every item in the game. The scan sees 13,991 potential placements, including live machinery, crops, technical states and progression items. Continue checking other construction kits separately.

- Learn a plain sample once. Search, favorites, the placed table, portable tablet and Philosopher’s Stone use existing player knowledge. Server output tags still determine what players can buy.
- Cinnabar starts at four essence. Sulfur finishes carry the cost of four industrial dust per block. Keep raw sulfur and its spikes restricted. The same rule protects reversible storage, copper bulbs, admission tickets and special ritual items. Ordinary Court finishes are available, while its four masks and gilt invitation stone remain earned.
- All 44 matching waxed finishes are available. Learn the exact finish. Waxing and scraping cannot increase the combined essence. Copper storage blocks and their reversible stages stay restricted.
- All 782 pieces in the home interiors catalogue have paid patterns. Learn empty furniture. Filled storage and customized stacks remain subject to the normal item data checks. Returned buckets and the honey bottle in the preserve recipe are credited once.
- The output list grew from 8,454 to 10,874 with no removals. These totals include older non-building patterns. The server registry matched the approved list. The offline calculation matched each reviewed price. Historical prices outside this review were left alone.
- A clawed log covers four planks or one charcoal. A rubber log cannot be offered at its normal 32 because the sawmill can return 49. Raising salvage would increase payouts from renewable tree farms. Keep that log restricted. A returned water bucket costs nothing in a finished bobbing tub. The inexpensive sunflower recipe also brings Sunrise ritual salvage down to 144.
- The [material values](../../tools/data/tablet_building_roots.json) include natural inputs and explicit conservative credits for renewable ingredients. All approved finishes have recorded prices. Thirty reserved technical, farm and ritual items retain provisional salvage only. The review protects existing unrelated prices and does not rebalance all historic machines or shops.
- Run `AlchemyPlayabilityGameTests` with `-Djugcraft.exerciseBuildingReview=<absolute path to tools/data/tablet_building_review.json>` to exercise all newly reviewed patterns. A real survival test player dissolves a full stack, learns the sample, finds it in search, checks the exact batch quote and buys it back with the exact balance. Without that property the test uses five examples. Run the registry audit below as well to check denied outputs.
- The tracked pending CSV has only a header while the queue is empty. The audit compares both permissions and prices against the full reviewed list, even for an item that disappears. Intentional restrictions are marked `reserved` with a reason.

### What the last 968 decisions mean

| Original queue | Entries | What a player can do |
| --- | ---: | --- |
| Ordinary finishes with reviewed prices | 795 | Dissolve a sample, search for that finish and pay for copies. |
| Restricted, recorded salvage | 143 | No withdrawal. The recorded value still applies where dissolution is permitted. |
| Restricted, provisional salvage | 30 | No withdrawal. Revisit the salvage value if a new use makes it economically important. |

The extra 1,625 approvals outside that queue include 26 Meridian finishes at eight essence apiece, twelve stripped forest pieces and eighteen finished network stone shapes. Stripping bark preserves value. Reversible magical slabs and crystal stores stay restricted, along with the previously excluded Certus bricks, pillar and glass. Individual bathhouse pieces can be learned without unlocking the bundled room kits.

[Space exploration](../features/spaceflight.md) follows the same rule. Hull fittings, ivory, court masonry and mural tiles are building supplies. Spacecraft, fuel, life support, crystals, discoveries and dairy products stay on their acquisition paths. A music box and eight ivory yield nine tiles. Their exact price is 80/9 each, so buying nine costs 80. Buying a seal cannot unlock an archive by itself.

### Packaged checks on December 7

The output tag grew from 8,454 distinct IDs to 10,874. Every old permission survived. The 2,420 additions each passed learning, search, a batch quote and a paid withdrawal on the local dedicated test server. The registry matched all 8,308 approved and 365 reserved decisions. A separate rebuild agreed on every reviewed price. The broader scan matched both catalogues against all 10,785 formable placements, including exact fractional recovery. Its scope differs from the output tag, which can include items outside the placement scan.

The comparison against the previous local package checked changes across 19,080 recipe routes. It covers the recipe graph the tool understands. Server shops, arbitrary mod interactions and future datapack overrides still need separate review. Avoid replacing unrelated values with the entire regenerated catalogue.

An older disposable world kept its construction marker, favorite, learned waxed copper door and 18,432 Essence. After upgrading, the character could buy 64 doors for the exact balance. Orbit and the Moon both generated in that same save.

A second copy of the same save passed the purchase through the client screen. Searching for the door found the saved pattern. Shift-clicking it transferred the stack directly into inventory. Hover the short receipt above the inventory to read the full cost when the name is long.

| Before withdrawal | After Shift-click |
| --- | --- |
| ![Search found the saved waxed copper door with 18,432 Essence](../images/tablet-upgrade/saved.png) | ![64 waxed copper doors in inventory and zero Essence left](../images/tablet-upgrade/paid.png) |

For the next release, keep the previous mod jar and a fresh registry export. Run these commands from the repository root, with paths to the test artifacts in the variables shown.

```powershell
python tools/build_alchemy_values.py --minecraft-jar $minecraft --output $rebuilt
python tools/tablet_building_sets.py --minecraft-jar $minecraft --previous-mod $previousMod --tablet $snapshot
python tools/audit_tablet_buildings.py --minecraft-jar $minecraft --tablet $snapshot --candidate $rebuilt --check-prices --out $report --fail-new tools/data/tablet_building_pending.csv
```

To repeat the upgrade test, use [private client testing](../TESTING.md) and select only `TabletUpgradeReview`. Include its test class in both test harnesses. First use the pre-flight local build with `-Djugcraft.tabletUpgradeReview=save`. Keep a copy of the marked disposable world. Start the new mod in a fresh process with the same offline profile and saves directory and `-Djugcraft.tabletUpgradeReview=resume`. The test spends the saved balance. Start from a fresh copy for every retry.

### Remaining work outside the tab

There are 2,850 scan rows outside the available and explicitly reserved groups. This includes 11 absent or ineligible entries such as air and potted plant states. Ten are shop exclusives. The larger pool also includes working machinery, crops and reward items. Review each family before extending permissions.

- Check the remaining lighting families separately. Distinguish ordinary lamp posts from event lanterns and functional light sources that store progress.
- Trace the remaining Archwood and living wood conversions in both directions, including stripping, infused variants and magical crafting inputs. Check the lead door and other functional partitions against their protection costs.
- Keep prize rosettes, survey samples and filled storage out of automatic approvals. Check whether any displayed decoration can be safely reproduced empty.

## December 7 furniture and saved players

The [nine new rooms](../features/painted-rooms.md) add 176 reviewed patterns. The filled cup and edible cupcake follow their own food rules. At that earlier checkpoint the game matched **5,888 approved prices and 156 restrictions**. These are the totals for the reviewed sets. The Building Blocks tab is a different, overlapping list.

A disposable survival player on build 20261206.1 learned and starred Millworks paving while it was still hidden from output. After logout, a second local server running the new jar loaded that player file under the same UUID. The favorite, portable tablet and 282 essence survived. The player bought 64 paving through the held tablet, then 64 through the placed table. Each charged 141. The inventory ended with 128 paving and the wallet with zero. No production player files were used.

The repeatable `AlchemyPlayabilityGameTests` also start a new builder, dissolve a plain Cider cupboard, favorite it, log out and log in, then check search, underpayment and exact payment. The condenser and Gem of Eternal Density each make a plain cupboard at the tablet price. The tests reject a filled sample and a restricted quartz finish.

## Checking new building items

For a full comparison, run `SurvivalRecipeGameTests` in an isolated test server with both `-Djugcraft.tabletAuditOutput=tablet.json` and `-Djugcraft.tabletAuditBuildings=true`. The second flag rebuilds creative tabs in that test process. It adds actual block item mappings and the Building Blocks tab to the export. The report includes nonstandard placement items displayed in that tab. A blank placed-block field means there is no direct BlockItem mapping. Custom placement logic may still place something.

```powershell
python tools/audit_tablet_buildings.py --minecraft-jar $jar --tablet "$out/tablet.json" --out "$out/coverage.csv" --fail-new tools/data/tablet_building_pending.csv
```

The report checks the loaded one-item charge and exact fraction against recorded values. It fails on a newly unresolved tab entry or a changed unresolved status. For deliberate changes, inspect the report, then run again with `--pending-out "$out/pending.csv"` in place of `--fail-new`. Review the diff and update the [tracked list](../../tools/data/tablet_building_pending.csv), removing resolved rows so they cannot regress silently. Keep the separate reviewed-family check below for items outside that tab.

## December 7 initial implementation

The shared output list gained 5,185 patterns and now has 8,278 distinct entries. Existing knowledge and favorites keep their IDs. A player who learned a previously hidden piece can select it immediately. Everyone else still needs a sample.

The first pass reviewed 5,868 building pieces. The loaded game matched all 5,712 approved prices and kept all 156 restricted finishes unavailable. This covers all 284 Builders Yard pieces, the door, window, stair, fence and bridge collections, masonry, paths, factory finishes, furniture, lighting, winter, railway and other sets listed in [the checker](../../tools/tablet_building_sets.py). The 156 exceptions stonecut directly back into restricted material blocks. Keep that restriction visible in the report. Earned samples, fair prizes, filled containers and guild restrictions retain their normal rules.

The 5,185 additions count distinct output entries. The existing tag has repeated lines and optional entries. Individual player results depend on what they have learned and which items are loaded. The two tracked transport kits and the costume pieces have separate ingredient-based reclaim values. Their recipes do not grant building permissions. Iona’s four earned patterns remain at the Clockmaker’s Press.

Carry fractions through every batch. For example, the concrete recipe returns a bucket, so concrete costs 141/32 and Millworks paving costs 141/64. Round only when quoting a purchase or reclaim. Citadel ashlar costs 17/2. The complete price generator agrees with the reviewed values. Use the scoped tool when applying this pass to avoid unrelated changes in the rest of the economy.

Run SurvivalRecipeGameTests with `-Djugcraft.tabletAuditOutput=tablet.json` in a disposable server directory. Then run the following from the checkout, pointing the paths to the actual client jar and export.

```powershell
python tools/tablet_building_sets.py --minecraft-jar $jar --tablet "$out/tablet.json" --report "$out/building-review.csv"
python scripts/tests/test_tablet_building_sets.py
```

The first command checks without writing game data. Its report gives each family, exact price, source and exclusion reason. Use `--write` only to apply reviewed changes. Continue through the broader candidate inventory below, including cross-family trades. The December 6 counts below are the baseline.

## December 6 baseline

Learning a pattern, pricing it and allowing its withdrawal are separate steps. A player may already know a pattern that the output list hides. Keep that knowledge when enabling it. Check the portable tablet and the placed table against the same saved player.

| Family | What needs attention |
| --- | --- |
| Citadel (80), Millworks (120), Pattern Shop (40), Sunline Works (44) | All 284 lack output permission and have provisional one-essence prices. A fresh recipe calculation finds candidate values for all 284. Trace the materials before accepting them. |
| Doorworks (300), Windowworks (346), Stairworks (240), Fenceworks (198), Bridgeworks (157) | All 1,241 entries have recorded prices but lack output permission. Review their conversions and enable the building pieces. |
| Chiselworks and Stoneworks | Review the 894 and 466 unlisted variants respectively. Include nested item paths when scanning. Check the cost of turning each finish back into its base. |
| Vanilla colored concrete | All 16 stairs and 16 slabs already have prices and lack output permission. Check other vanilla shapes, including newer stone families. |
| Railway, Starfall, Tideworks and Winter Fair | All 228 entries use provisional prices and are unlisted. A fresh calculation still leaves 17 placeholders. Separate construction pieces from active machinery and special rewards. |
| Remaining releases | Check winter and Halloween sets, gingerbread, chocolate, ice, snow, colored glass, wood variants, masonry, factory panels, trim, roofs, paths and decorative pieces. Match placement items to actual blocks, including kits whose item ID differs from the placed block. |

These are starting groups, not the full scope. Check vanilla and mod registries against the creative building lists and survival recipes. A matching blockstate and item file is useful evidence, but misses some multipart kits and also finds technical blocks.

## Price checks

- Citadel Ashlar illustrates batch pricing. Stone bricks (1), calcite (32) and stone (1) yield four blocks, or **8½ essence each**. Two slabs per block imply **4¼ each**. A stonecut stair costs one block, so use **8½** even though the crafting table consumes more stone per stair. Keep fractional values through the calculation and verify actual transaction rounding.
- Jugcraft concrete illustrates a hidden placeholder. The builder skips recipes with returned buckets. The water bucket and empty bucket have equal value. Four cement at 77/16 each and four gravel at 4 each yield eight concrete, a candidate **141/32 each** before checking other routes. Resolve this root before pricing Millworks paving and tie casts. A recipe-derived label alone cannot establish that its ingredients have real prices.
- Compare shaping, dyeing, weathering, stripping, recycling, machine outputs, returned containers, byproducts and shop trades. Check whole batches and single items for repeatable gains. Preserve justified one-essence prices and distinguish them from the generic fallback.
- Keep a reason beside any proposed exception. Review existing valuable-material restrictions and guild exclusives individually. Protect filled containers and modified stacks. Only reproduce the empty default building item.
- Decide whether new permissions should also apply to condensers, density gems and other shared consumers. Today they use the same output tag. The full candidate rebuild changes 1,526 existing records and adds four, so isolate intended changes before applying prices.

## Reproduce the review

From the checkout, use the matching Minecraft 26.3 client JAR and an output directory outside game resources. The first command writes proposed values separately. The second produces a sortable item list. Omit the candidate argument for the current data alone.

```powershell
python tools/build_alchemy_values.py --minecraft-jar $jar --output "$out/candidate-values.json"
python tools/audit_tablet_buildings.py --minecraft-jar $jar --candidate "$out/candidate-values.json" --out "$out/building-coverage.csv"
```

The December scan covered 13,554 candidates across both namespaces. The CSV distinguishes listed items, unlisted items and guild exclusions. It reports exact current and proposed amounts, sources and placeholders. It does not grant patterns or simulate a player's stack eligibility, server data packs or enabled feature flags.

## Completion checks

1. Account for each building item as available or explicitly reviewed. Compare every family against its full list of variants. Add a regression check for future releases.
2. Use a fresh character to learn, search and withdraw one and a batch. Confirm the displayed quote equals the actual charge. Repeat with a previously learned, formerly hidden pattern on an existing save.
3. Check insufficient funds, full inventory, reload, old favorites and protected item contents. Exercise both tablets and any automation affected by the chosen policy.
4. Run the pricing, recipe-loop and shop checks. Update the [tablet guide](../features/convenience-transmutation.md) and [decorative coverage notes](../features/tablet-decorations.md) when the changes ship.
