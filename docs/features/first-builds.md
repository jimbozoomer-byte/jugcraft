# First builds

In the Field Guide, choose **Build list → First builds**. The technology route also links to First builds. Choose Power, Steel, Cable, Circuits, Casting or Press. Each starts from raw supplies.

**Full kit** shows a reproducible starting basket for the stock pack. **Still need** subtracts the pack and offhand, including finished parts from trades. On a machine page use **Count one in use** after placing that machine. Click again to undo. This includes one connecting cable or the reusable bench hammer where applicable. Marks last for this connection. The guide cannot inspect a chest, an installed machine or its inputs. Clear the mark if you pick a machine back up.

**Stock** opens a gathering note when you select a supply. **Jobs** counts recipe runs, including intermediate batches. This is a tally. Follow the illustrated pages for the order of work. Heating fuel is already in Stock. **Placed** lets you credit equipment even when it has no page of its own. An installed part used in an upgrade must still come out of its old position. Count each item once.

Bring mining tools, a work site and a crafting table. The list counts the ordinary furnaces consumed by the builds. Finish the ordinary smelting before turning those furnaces into machines. Coal assumes eight ordinary smelts per uninterrupted burn. Bring extra for pauses or split loads. Alternate recipes, fuel types and server packs may change these totals.

## First electricity and circuits

**Power** takes you from raw supplies to one basic circuit. Choose **Circuits** for four. These are complete starting baskets, including the [JUGANISM workshop](juganism.md) and fuel. A first steel or cable run includes a fourth furnace so you can smelt the steel dust after building both machines.

| Goal | Cobblestone | Planks | Raw iron | Raw copper | Raw osmium | Redstone dust | Coal |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Power, one basic circuit | 24 | 2 | 7 | 2 | 3 | 4 | 3 |
| Four basic circuits | 24 | 2 | 7 | 2 | 6 | 10 | 5 |
| One steel ingot | 32 | 2 | 8 | 2 | 2 | 2 | 7 |
| Eight Basic Universal Cables | 32 | 2 | 9 | 2 | 2 | 3 | 10 |

Smelt the raw iron, copper and osmium before crafting the Heat Generator and Metallurgic Infuser. Place them side by side. For one circuit, burn one coal in the generator and put two redstone dust in **Feed** and the remaining osmium ingot in **Input**. For four, burn three coal and use eight dust and four ingots.

## First steel

Feed the infuser coal, then run an iron ingot through it twice. The first pass produces enriched iron. Put that back into **Input** for steel dust. Each pass takes one coal as carbon. The generator needs separate fuel. Smelt the dust in the spare furnace. For eight cables, repeat for a second steel ingot and put redstone dust between the ingots in a row.

### Unpowered foundry route

Choose **Unpowered** on Steel, Cable or Circuits to use the older workshop. The foundry, insulated cable and hand-built circuit baskets below apply to that option. Casting and Press still use the workshop directly.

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

The guide reads the shipped progression steps and uses standard wood examples. Server overrides can change the totals. `FirstBuildsGameTests` spends each basket on loaded crafting and smelting recipes, powers real infuser jobs and checks trade shortcuts. The foundry and bench tests accelerate work and use simulated players. Press tests drive a crank. Tests supply the starting materials. Gathering time, clearance in a real build and trades between people still need a survival playtest.

`FirstBuildsClientTests` visits the entry points, diagrams, credit controls and the traded kit. If the recipe path changes, update the diagrams, guide text and tests together.

Local development, 5 December 2026. JUGANISM routes updated 13 December 2026. Implementation, writing and tests by OpenAI Codex (GPT-6). Illustrations use registered item models.
