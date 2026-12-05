# First builds

In the Field Guide, open the technology route and choose **First builds**. The same book is available from the Build list recipe browser. Choose Power, Steel, Cable, Circuits, Casting or Press. Each starts from raw supplies.

**Full kit** shows a reproducible starting basket for the stock pack. **Still need** subtracts the pack and offhand, including finished parts from trades. On a machine page use **Count one in use** after placing that machine. Click again to undo. This includes one connecting cable or the reusable bench hammer where applicable. Marks last for this connection. The guide cannot inspect a chest, an installed machine or its inputs. Clear the mark if you pick a machine back up.

**Stock** opens a gathering note when you select a supply. **Jobs** counts recipe runs, including intermediate batches. This is a tally. Follow the illustrated pages for the order of work. Heating fuel is already in Stock. **Placed** lets you credit equipment even when it has no page of its own. An installed part used in an upgrade must still come out of its old position. Count each item once.

Bring mining tools, a work site and a crafting table. The list counts the ordinary furnaces consumed by the builds. Finish the ordinary smelting before turning those furnaces into machines. Coal assumes eight ordinary smelts per uninterrupted burn. Bring extra for pauses or split loads. Alternate recipes, fuel types and server packs may change these totals.

## First electricity

Bring 17 raw copper, six raw tin, eight raw zinc, one redstone dust, 16 cobblestone, eight coal and one raw iron. Five bronze mixes give 20 blend. Fire only 18. Two casings take eight bronze between them. The generator needs six more, the electric furnace four. One batch of cable supplies the three recipe slots and one connecting piece. After 49 ordinary smelts there is one coal for the generator. Lay the three blocks in a straight row as illustrated. Test with the raw iron.

## First steel

Bring 44 clay balls, 17 raw iron, 21 cobblestone, 18 planks and ten coal. Make eleven brick blocks, a bench, a hammer, two plates, a coke oven, a blast furnace, a hopper and the foundry. The 67 ordinary smelts include firing the stone twice. Keep the last coal for coke. Allow a two by two base under each large machine, with three clear blocks of height for the oven and five for the foundry. Start Work at the bench for each plate as needed. Feed iron and coke to the foundry. If you buy both plates and the coke, the list drops the bench, hammer and oven.

## Four more starting baskets

The amounts below include coal for continuous burns. Keep the extra charcoal for the silicon recipe. Each route aims to produce a **new batch**. An owned output does not cancel that last job. Trading for intermediate parts saves their entire upstream cost, including the stations you no longer need.

| Goal | Starting basket | At the station |
| --- | --- | --- |
| Eight insulated cables | 17 clay balls, 10 cobblestone, 10 planks, two raw iron, two raw copper, one raw tin, four coal | Make wire cutters, draw wire twice, then fire the insulators. Save one coal for the kiln. |
| Four basic circuits | 56 clay balls, 18 cobblestone, 14 planks, two leather, four raw iron, two raw copper, one each of raw tin, raw lead, quartz and charcoal, nine coal | Fire both linings and a crucible. Point the bellows into the small crucible furnace. Pump for silicon. Keep fuel for solder and the bench work. |
| One cast gear | 103 clay balls, 59 cobblestone, 30 planks, two leather, 66 raw iron, two sand and 57 coal | Make 33 steel in all. Leave four fired bricks loose for the lining and mould. Touch the back of the basin to the bottom course of the bulk foundry. Keep four steel to pour. |
| Four pressed steel plates | 64 clay balls, 33 cobblestone, 22 planks, 53 raw iron, one redstone dust, one sand and 50 coal | Make 34 steel in all. Hammer the construction plates first. Fit the fired die and drive the press with a crank for the last batch. |

## Evidence and limits

`FirstBuilds` reads the recipe-derived technology steps and adds the vanilla tail. `FirstBuildsGameTests` spends each basket against loaded crafting and furnace recipes, works the bench with a simulated player, runs the oven and foundry and checks that the one cable powers a real smelt. The four new routes also use the packaged recipes through `StockRecipes`. The tests spend each full basket to its final output with accelerated time and a simulated shaft supply. The press tests exercise an actual crank. The guide uses the shipped recipes and standard wood examples. It cannot predict datapack overrides. The tests also check trade shortcuts. The furnace budget counts recipes and pooled fuel. The test accelerates bench work and supplies starting materials. Gathering, placement clearance in a real build, trading between people and the two-to-four-hour target still need survival play. No balance costs changed.

`FirstBuildsClientTests` visits the entry points, diagrams, credit controls and the traded kit. If the recipe path changes, update the diagrams, guide text and tests together.

Local development, 5 December 2026. Implementation, writing and tests by OpenAI Codex (GPT-6). Illustrations use registered item models.
