# Electrolysis energy floor

Implemented in the local checkout. The December 25 [JUGANISM power check](juganism.md#hydrogen-across-machine-families) covers the interaction between both generations of separators and gas burners.

Owner: jimbozoomer-byte
Target milestone and tier: steel era, the starter gas factory
Primary specialty and supported player role: none (a balance guard)

## Player experience

Both JUGANISM gas burners return **200 JE per mB of hydrogen**. Splitting water and burning all the hydrogen can recover the cost of the split. It cannot power the rest of the line. The older Fuel Cell, [Gas Burning Generator](industrial-gas-burning-generator.md), [Large Gas Burning Generator](industrial-large-gas-burning-generator.md) and Combined Cycle Power Plant return 128 JE per mB.

## Balance and automation

| Machine | Water per batch | Hydrogen | Cheapest batch | JE per mB of hydrogen |
| --- | ---: | ---: | ---: | ---: |
| JUGANISM Electrolytic Separator, either size | 2 mB | 2 mB | 400 JE | 200 |
| [Entry Electrolytic Separator](industrial-electrolytic-separator.md), four efficiency cards | 1,000 mB | 500 mB | 100,000 JE | 200 |
| [Bulk Electrolytic Separator](industrial-bulk-electrolytic-separator.md), no cards | 1,000 mB | 500 mB | 164,000 JE | 328 |

JUGANISM Speed Upgrades raise throughput and Energy Upgrades increase storage. Each split retains its price. With brine the machine spends 400 JE for 1 mB each of sodium and chlorine. With heavy water it spends 800 JE for 2 mB of deuterium and 1 mB of oxygen.

The older entry machine makes 250 mB of hydrogen per 1,000 mB of brine. Four efficiency cards bring that batch down to 50,000 JE. On each paid tick, `MachineForm.laneCost` charges at least the hydrogen burn value divided by the required tick count, rounded up. The recipe screen uses the same calculation.

## Connections

- `tools/check_mod_data.py` uses the actual inlet fluid, batch size and split cost from the JUGANISM recipes. `cheapest_electrolysis` includes the cost of producing upstream fluids when that route is available in the audit. A missing feed route contributes no candidate. Recipes that consume solid feed fall outside this electricity-only check.
- The [starter gas factory](industrial-starter-gas-and-acid-factory.md) calls for a separate **256 JE/mB minimum** on expanded and bulk industrial forms. `check_electrolysis_floor` accounts for efficiency cards and the 90% expanded or 80% bulk draw, rounded up per tick. The JUGANISM Large Electrolytic Separator uses the JUGANISM split price.

## Multiplayer and persistence

The server stores the duration that an industrial separator's paid ticks represent. Changing speed converts the paid fraction to the new duration, rounding down. Older saves keep their existing progress on first load.

## Dependencies and assets

None.

## Verification

The December 25 server run passed both `ElectrolyticSeparatorGameTests` regressions. One measures 100,000 JE for the water batch with four efficiency cards. The other adds four speed cards halfway through a brine batch and checks the paid fraction and final bill.

Run `python -m unittest scripts.tests.test_bulk_factory_integration -v` to check each industrial separator independently, the combined minimum and the bulk limit. A controlled upstream supply tests the JUGANISM water, brine and heavy-water branches separately.

The [original CI run](https://github.com/mmme123-spec/jugcraftfork/actions/runs/38498552563) at `447f9797` covered the earlier industrial floor. OpenAI Codex (GPT-6) updated the local audit and tests for the JUGANISM integration.
