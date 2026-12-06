# Reviewing new essence values

OpenAI Codex (GPT-6), December workshop pass. The game still uses the checked-in catalogue. Keep the trial table outside the resource tree until the balance review is complete.

## December 5 integration

The figures below describe the earlier workshop snapshot. The integrated catalogue now records 1,730 more IDs at the exact one-grain fallback the game already applied. This leaves existing exchange rates and source labels unchanged. The Ice Course Survey Wand is a model applied to a vanilla rod and has no separate item price.

A separate local trial also included the four pending companion costumes. That recalculation preserved all 17,133 previous amounts. Of the additions, 1,528 would get recipe values and 206 would stay at one. The ordinary craft audit covered 1,693 recipes and found 107 directions with a gross gain at current values and zero at trial values. The trial is still separate. These numbers do not establish exploitability or cover custom machine chains. In particular the pulverizer shares the existing crusher conversion of one cobblestone to one gravel. Both machines now have an explicit rate check.

To repeat the original comparison after the fallback entries were recorded, extract the table from commit `1ccbffcb7e` and pass its path as `--baseline` to the comparison tool. Use the matching older mod archive as the installed side of the craft audit. Comparing against today's table instead shows proposed changes to existing fallback records.

## What changed in the calculation

An original Starfall print and a sheet of paper make two copies. The original returns to the player, leaving exactly one new print per sheet. Repeated averaging left eight print values a tiny fraction above paper. The generator now cancels mandatory originals before dividing by the extra copies. It needs an existing original value, keeps alternatives in the usual minimum calculation and leaves locked seeds alone. It also skips the ice survey wand model. RaceSurvey gives a marked blaze rod that uses that model.

The full Minecraft 26.3 rebuild preserved all 17,133 installed amounts, including all 17 mineral sand records and their provenance. Two equal-cost paths changed the source attribution for tin and lead plate. There were no removals. All **1,628 proposed additions** exist in the test item registry. Of these, 1,422 have recipe prices and 206 retain the default one grain. The registry also lacks 160 historical catalogue keys. Keep these separate pending an old asset and optional content review.

## What a warning means

The audit expands tags and alternatives, counts repeated slots, then chooses the least expensive inputs using exact fractions. Across 1,590 ordinary recipes touching additions it found 91 directions with higher gross output under installed values and zero with the candidate. For example, three Bluebell boards currently count as three grains while the six resulting slabs count as six. No direct two-recipe reversal using one material in each direction involved an addition. Every input slot resolved. Six valid vanilla choices use the default in both tables.

All 91 recipes loaded in the test world. In every case at least one slot had no purchasable input on the basic tablet in that world. A plain stack can have a dissolution value even when the tablet cannot form it. That distinction matters when choosing prices. This screen checks only the installed warnings, buys individual default items and rounds one output batch down once. It cannot rule out other devices, ingredients acquired elsewhere, pooled batches or multi-step gains. An external data pack may change the result.

## How to reproduce

1. Build the mod and run the survival acquisition GameTests. Save the emitted `survival-item-registry.json`. For the optional tablet comparison pass `-Djugcraft.tabletAuditOutput=<absolute-output-path>` **to the game JVM** running those tests. It records loaded recipe IDs and each dissolvable plain item's single-unit formation cost (zero if unavailable), value numerator and denominator. Use a snapshot from the same configuration as the registry.
2. Run these commands from the checkout. Replace paths in angle brackets. Omit both optional snapshot switches for a file-only review.

```text
python tools/test_alchemy_crafts.py
python tools/build_alchemy_values.py --minecraft-jar <client.jar> --output <candidate.json>
python tools/compare_alchemy_values.py <candidate.json> --check-sands
python tools/audit_alchemy_crafts.py <candidate.json> --minecraft-jar <client.jar> --mod-jar <built.jar> --registry <registry.json> --tablet <snapshot.json> --json
```

The comparison reads the checked-in table. The craft audit reads the installed table from the supplied mod jar, vanilla data from the supplied Minecraft jar and common tags from the pinned survival reference. Keep them in sync. Omitting `--output` from the generator writes production data.

## Remaining decisions

- [ ] Start with the 112 provisional items outside ordinary recipes. Check earned prints, workshop rewards, world loot and seasonal trophies against their actual acquisition costs. A one-grain fallback can undervalue an earned reward.
- [ ] Inspect the other 94 by following `made_by` and `used_by` in the report. Of these, 57 occur on both sides, 22 only as ingredients and 15 only as products. Check whether bundles or returned containers change the net cost.
- [ ] Check custom machine serializers, fuel, fluids, secondary outputs, special crafting and multi-step conversions. The report lists skipped serializers for the entire pack. `inspect_other` finds explicit references and tag leads in those files. Code-defined drops can be invisible here.
- [ ] Retest actual exchanges with any proposed overrides and review the changed values before packaging. No balances, saved knowledge or installed prices were edited.
