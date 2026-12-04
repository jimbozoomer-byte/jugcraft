# Vesper Garden

Crouch and talk to Styx with an empty main hand for **Styx’s Field Lessons**. Ordinary conversation still handles his one gift per player. Leave eight inventory spaces for it. The same four lessons are in the Encyclopedia under Town Mentors and on a craftable field lectern. Reading never grants research or consumes a cutting.

## What to build

- Grow a spare of each Nightglass flower before crafting with it. Each species has a different pressed specimen, four-tile mosaic recipe and hanging glass lamp. The relief, colors and outline follow the living plant.
- Arrange real stems in either Rose & Rye planter. The eight additions bring its flower selection to 28. Displayed items are recoverable and stay as cuttings.
- Place a Garden Light Reader immediately beside a planted flower, facing away from the plant. Use it empty-handed. It reads that flower's current growth stage and the light value the plant actually checks. Ravenquill Lupine gets its own guidance.
- Use the Moon Phase Teaching Model for the same forecast as the public board. Make the actual observation at an Orrery Observatory with a clear view above. Styx keeps his existing personal hints.
- Sit on a bentwood chair or low stool and store supplies in the drawers and cabinet. The little tools, miniature gardens, sundial and fountain are decorations.

## Visiting the example

In a disposable world with a clear **39 × 21 × 41** space, run `/place template jugcraft:town/vesper_garden ~ ~ ~`. This can overwrite blocks. Enter from the south, walk past the fountain, and follow the tiled aisle. West is the potting room. East is the illustrator’s studio. The north doors open onto the observing court. All 83 new furnishings appear here.

The garden is optional. Existing towns and the original Nightglass Observatory keep their layouts. The template contains no duplicate Styx. Review pictures that include him use a staged visitor.

## Maintenance

`tools/home_vesper.py` defines the collection and the eight display stems shared with `tools/market_stock.py`. Regenerate the latter's Java lookup when the species list changes. The template comes from `tools/vesper_garden.py` and the writing from `tools/starter_guidance.py`. Check with `tools/test_vesper_garden.py`, VesperGameTests, StyxGameTests and VesperClientTests.
