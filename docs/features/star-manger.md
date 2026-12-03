# Star Husbandry

Local work by OpenAI Codex (GPT-6), 3 December 2026. This is the second phase of [star-bred lines](star-bred-lines.md). Enable agriculture and the Arcane Concordance.

## First night

1. Understand Celestial Attunement. Examine three different farm products from wool, egg, leather, feather and rabbit hide. Study one at a Lampwright’s Bench or learn the research from notes.
2. Read an animal with the Astrawand. The new lines show the two inherited grades that make up each score. The wand only reads.
3. Craft a Star Manger. Put a gold nugget on either side of an amethyst shard, three birch planks across the middle and sticks under the two ends. Give it open Overworld sky and one eligible animal within two blocks. Separate a crowded pen first.
4. Use one plain offering on the trough. An empty hand takes it out. On that pattern’s night use a charged Astrolabe to raise the lower grade by one. Sneak and use to copy the higher grade instead. For example, a 2/4 pair can become 3/4 or 4/4. The highest grade is five.

| Sign | Offering | Trait |
|---|---|---|
| Full Moon | Golden carrot | Yield |
| New Moon | Beetroot | Fertility |
| Lantern Star | Glow berries | Vigour |
| Echo Comet | Amethyst shard | Hardiness and one already carried gift |
| Winter Crown | Sweet berries | Hardiness |
| Harvest Moon | Wheat | Yield |

An animal gets one change per sign per rising, shared across players and mangers. Normal use costs that sign’s attunement price. A blocked, ineligible or unchanged attempt leaves both costs intact. The birth sign and generation stay the same.

Witness births under three different signs within 16 blocks to master the research. **Off-night use then spends the more expensive recall** if you previously observed the offered sign. It shares the Astrolabe recall allowance. The manger still needs open sky. Ordinary births retain their original benefits without research.

## Maintenance

The seven static models use existing home materials and vanilla birch and amethyst. The offering is saved as a block state, with a matching conditional drop. Preserve its ordinal across the Java list, Python models and loot tables. No block entity ticks or continuously looks for animals. The animal carries a persistent claim ledger. The server checks proximity, line of sight, known ownership, sky, research, charge and both claim limits. Unowned livestock are shared, so secure communal pens accordingly.

See `tools/star_manger.py`, `tools/concordance_celestial.py`, StarMangerGameTests and StarMangerClientGameTests. The readings and rite follow the owner’s October plan. The six ingredients, two-block reach and refusal to choose among multiple animals are implementation choices.
