# Rose & Rye

A pair of high street shops and 100 individually craftable pieces. There are 40 florist pieces, 40 bakehouse pieces and 20 finishing pieces shared across the two floors. Search the creative inventory by the names below or browse recipes. Every piece has a `jugcraft:market_` ID.

## Set up a counter

* **Florist's Window Box** or **Porcelain Flower Trough** holds four stems. Aim along the length of the box. Mix and repeat flowers freely. Twenty original flowers and eight [Nightglass flowers](vesper-garden.md) have individual three-dimensional stems. Both planters take all 28.
* **Tiered Pastry Display** or **Baker's Tasting Tray** holds four real portions. Aim at one of the four corners. The back two portions sit higher on the tiered model. The 44 choices include vanilla bread and cookies, pies, rolls, tarts and cake slices. They use the finished tabletop dishes at counter scale.
* Use an empty hand to take an item back. A click on an empty part of the stand takes the nearest occupied slot. Comparators read 0, 3, 7, 11 or 15. Breaking the support releases the contents.
* The corner cabinet, seed pigeonholes, linen drawers and flour bin store items. The velvet stool and spindle chair are seats. Ring the little brass counter bell with an empty hand.
* The oven **front**, mixer, scales, till, static bouquets and similar props are decorations. Put working appliances beside them when fitting a real kitchen.

## Walk through both shops

In a disposable creative world, reserve 31 × 23 blocks with 19 blocks of height, starting at the northwest corner. Stand on the intended floor and use the command below. Template placement replaces blocks. The front faces south. Both shops have upstairs rooms and accessible balconies.

```
/place template jugcraft:town/rose_and_rye ~ ~-1 ~
```

The displays arrive stocked for inspection. No shopkeepers, economy changes or automatic city edits come with the template. The two workers in the review photographs are staged examples of ordinary town work animations.

## Town movement

The baker folds, presses twice, pauses and inspects a loaf. The florist sets a stem, spreads leaves and lifts a flower. Bankers count three times and check the total. Sellers offer goods and gesture to the side. Watch staff scan one side, pause and check the other. Sweepers and lamplighters take breaks. These cycles use the existing synchronized activity, each resident's offset and the walking blend. The server still controls jobs, rest and interruptions.

## Authoring and checks

OpenAI Codex (GPT-6), December 3 local work. The home generator reads `tools/home_market.py`. Run `python tools/market_stock.py` when expanding the shop stock and regenerate material data. Baking refers directly to the existing placed dish models and their painted dishware. There are no new food recipes or substitutes for the full servings. Run `python tools/rose_and_rye.py` to rebuild the template.

* `tools/test_rose_and_rye.py` checks stock/model parity, recipe catalog coverage by the template, the saved structure and walking clearance.
* `MarketGameTests` checks deposits, named stack returns, targeting and comparators in all four orientations, and drops on support loss.
* `MarketClientTests` places the stocked template in Minecraft, checks the saved items, photographs the counters and all twenty stems and samples seven work cycles, including rests and walk transitions. The poses are forced only in this photo world.
