# First builds

In the Field Guide, open the technology route and choose **First builds**. The same book is available from the Build list recipe browser. Power and Steel are independent starts. Choose either one.

**Full kit** shows a reproducible starting basket for the stock pack. **Still need** subtracts the pack and offhand, including finished parts from trades. On a machine page use **Count one in use** after placing that machine. Click again to undo. This includes one connecting cable or the reusable bench hammer where applicable. Marks last for this connection. The guide cannot inspect a chest, an installed machine or its inputs. Clear the mark if you pick a machine back up.

Bring mining tools, a work site and a crafting table. The list counts the ordinary furnaces consumed by the builds. Finish the ordinary smelting before turning those furnaces into machines. Coal assumes eight ordinary smelts per uninterrupted burn. Bring extra for pauses or split loads. Alternate recipes, fuel types and server packs may change these totals.

## First electricity

Bring 17 raw copper, six raw tin, eight raw zinc, one redstone dust, 16 cobblestone, eight coal and one raw iron. Five bronze mixes give 20 blend. Fire only 18. Two casings take eight bronze between them. The generator needs six more, the electric furnace four. One batch of cable supplies the three recipe slots and one connecting piece. After 49 ordinary smelts there is one coal for the generator. Lay the three blocks in a straight row as illustrated. Test with the raw iron.

## First steel

Bring 44 clay balls, 17 raw iron, 21 cobblestone, 18 planks and ten coal. Make eleven brick blocks, a bench, a hammer, two plates, a coke oven, a blast furnace, a hopper and the foundry. The 67 ordinary smelts include firing the stone twice. Keep the last coal for coke. Allow a two by two base under each large machine, with three clear blocks of height for the oven and five for the foundry. Start Work at the bench for each plate as needed. Feed iron and coke to the foundry. If you buy both plates and the coke, the list drops the bench, hammer and oven.

## Evidence and limits

`FirstBuilds` reads the recipe-derived technology steps and adds the vanilla tail. `FirstBuildsGameTests` spends each basket against loaded crafting and furnace recipes, works the bench with a simulated player, runs the oven and foundry and checks that the one cable powers a real smelt. It also checks the trade shortcuts. The furnace budget counts recipes and pooled fuel. The test accelerates bench work and supplies starting materials. Gathering, placement clearance in a real build, trading between people and the two-to-four-hour target still need survival play. No balance costs changed.

`FirstBuildsClientTests` visits both entry points, diagrams, credit controls and the traded kit. If the recipe path changes, update the diagrams, guide text and tests together.

Local development, 4 December 2026. Implementation, writing and tests by OpenAI Codex (GPT-6). Illustrations use registered item models.
