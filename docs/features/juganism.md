# JUGANISM workshop

Local development · December 25, 2026 · OpenAI Codex (GPT-6)

In **Factory lines**, search for the old Electric Furnace to find the Energized Smelter. The [batch planner](factory-lines.md#plan-a-juganism-batch) shows the materials, time and power for workshop jobs, including alternate ways to supply infusions.

## Your first basic circuit

For a shopping list you can take mining, choose **Pin supplies** on the **Packing list** page of First builds. On a small screen this reads **Pin list**. It switches to **Still need** and shows the first three missing supplies while you play. The extra number counts other missing types. If you have already set down a machine, mark it under **Placed**. Plank types can be mixed. The pin follows your inventory even if you browse another route.

Return to the same packing list and choose **Unpin** to hide it. The Build list, First builds and both workshop books share one supply pin. Switching keeps the editable Build list intact. Disconnecting clears the pin.

Open **Field Guide → Build list → First builds → Power**. Bring a crafting table, a stone pickaxe or better for osmium, an iron pickaxe or better for redstone, **24 cobblestone, 2 planks, 7 raw iron, 2 raw copper, 3 raw osmium, 4 redstone dust and 3 coal**. For a batch of four, see the [other starting baskets](first-builds.md).

1. Look for pale blue flecks in stone or deepslate. Try **Y 12 in new Overworld terrain**. The middle band runs from Y −32 to 56. Small deposits extend from the world floor through Y 64. There is also a high mountain band above Y 72. Already generated chunks keep their terrain. Open **Look for osmium → Check for osmium** to sample up to nine loaded, accessible chunks. The guide samples around the lower band, so a miss does not rule out ore. Try again about 50 blocks farther into new terrain. Powered ore scanners can now look for osmium too.
2. Make three furnaces. Smelt all twelve raw metals before using the furnaces in the next step. Two coal cover twelve ordinary smelts if you keep the furnace running. Bring extra fuel if you split the loads.
3. Craft a **Heat Generator** and a **Metallurgic Infuser** using the grids below. Each table row is one row in the crafting grid. Put the blocks side by side with a shared face. This first pair needs no wire.
4. Burn the last coal in the generator. Put two redstone dust into **Feed** and the last osmium ingot into **Input**. Take one **Basic Circuit** from **Output**. At 20 ticks per second this takes ten seconds.
5. One coal makes 16,000 JE. The infuser spends 10,000 JE and 20 redstone units. Power and infusion material have separate meters. The pair has 6,000 JE left after the burn and job finish.

**Stuck on power?** Hover over the vertical energy bar. The first number is the JE in this machine. The next line totals the work left in the current running and unpowered lanes at the installed upgrade levels. It excludes future input stacks, incoming power and blocked outputs. A shortfall tells you how much more JE those jobs need. If the buffer has room, the meter shows how many redstone dust to use. Pick up the dust and click the meter once per dust. Each click adds 10,000 JE. Check Feed and Output separately, especially when lanes share the same material. A neighboring processor keeps its own charge. Use a generator or an Energy Cube to supply the line.

| Heat Generator | Metallurgic Infuser |
| --- | --- |
| Iron · Iron · Iron | Iron · Furnace · Iron |
| Planks · Osmium · Planks | Redstone · Osmium · Redstone |
| Copper · Furnace · Copper | Iron · Furnace · Iron |

## Steel, enrichment and automation

Save another furnace for steel. Feed carbon to the infuser and put in one iron ingot. Take the enriched iron out and run it through again. Each pass uses 10 carbon. Two coal or one charcoal supply both passes. The generator needs separate fuel. Smelt the steel dust into an ordinary Jugcraft steel ingot.

- **Basic Universal Cable** comes in batches of eight. Put redstone dust between two steel ingots in a row. Connect the generator to machines through cable or keep sharing a face.
- **Steel Casing** uses four steel corners, four glass edges and one osmium center. For an **Enrichment Chamber**, put that casing in the center, iron on each side, basic circuits above and below and redstone dust in the corners.
- **Enrichment** turns three raw osmium into four dust to smelt. It also turns one redstone dust into enough enriched feed for four basic circuits. Other ore routes cover iron, copper, gold, tin, lead and uranium when enabled.
- **Crusher** turns one obsidian into four dust. Crush a diamond to get diamond dust. The **Energized Smelter** accepts normal furnace jobs. The compact Crusher shares compatible one-output jobs with the existing Crusher.
- **Hoppers** put work into the top and remove finished items from below. Feed an infuser from the side. A full output or missing power pauses the job. Removing the input cancels its progress.

### Four more circuits

In **First builds → Power → Make a circuit**, select **Four more circuits**. You can also search for the page in either workshop book. The list counts the first circuit and the additional supplies below. Green rows are ready. Choose **Pin list** to see what is missing while you gather. **Unpin** once you have everything, since the counts follow the contents of your pack and offhand as you spend materials.

This is a small automated line you can build after [your first circuit](#your-first-basic-circuit). Keep both machines, their stored power and the first circuit. The shopping list assumes you already smelted the ingots and glass.

| Bring | Where it goes |
| --- | --- |
| 11 iron ingots | Seven for steel, two for the chamber and two for the Configurator |
| 7 osmium ingots | One for a second circuit, one for the casing, one for the Configurator and four for the final batch |
| 8 redstone dust | Two for the second circuit, four for the chamber, one for cables and one for enrichment |
| 4 glass and 8 cobblestone | The Steel Casing and a furnace |
| 29 coal | Fourteen for the generator, fourteen for the Infuser and one for the furnace |

1. Feed the Heat Generator 14 coal. Make the second circuit with two redstone dust and one osmium ingot. Take the circuit out.
2. Put 14 coal into **Feed**. Run seven iron ingots through the Infuser twice. Smelt the seven Steel Dust together with one coal in the new furnace.
3. Make the casing, eight Basic Universal Cables, the Enrichment Chamber and a Configurator. Place the cable and chamber next to the original pair as shown below. Look down from above. You can rotate the whole square.

| Left | Right |
| --- | --- |
| Heat Generator | Metallurgic Infuser |
| One Basic Universal Cable | Enrichment Chamber |

4. Use the **Configurator** on the chamber. On the face touching the Infuser, set Items to **Output**. Set bottom Items to **Off** and turn on **Auto-eject**. Leave the Infuser's horizontal side on **Extra**.
5. Put one redstone dust into the chamber and four osmium ingots into the Infuser. The chamber turns the dust into Enriched Redstone, then sends it straight into the Infuser. After about 50 seconds, shift-click **Output** to take four circuits. Keep the other seven cables for the next machine.

Find the diagram in either guide by searching for `wire the square`. If the right side stays idle, check the compass labels on the chamber. The output must face the Infuser. If the redstone stays in the chamber, check the Infuser's **Extra** side and make sure Feed is free.

### A first circuit without a generator

Build just the Metallurgic Infuser. Pick up three redstone dust. Click the vertical JE meter once for 10,000 JE. Put the other two dust in **Feed** and one osmium ingot in **Input**. One basic circuit uses the whole charge.

The same shortcut works on processing factories. A redstone block supplies 90,000 JE in one click. If the entire amount will not fit, the item stays on the cursor. Renamed items and items with custom data are protected. Use a generator for steady production.

### Control circuits

Start with the preceding circuit. Either place one alloy on each side in the crafting grid or process the circuit directly with the listed feed. Existing basic and advanced circuits work in this chain.

| Next circuit | Craft with two of these | Make each alloy in the infuser | Direct infusion instead |
| --- | --- | --- | --- |
| Advanced | Infused alloy | Copper ingot + 10 redstone | 60 redstone |
| Elite | Reinforced alloy | Infused alloy + 20 diamond | 120 diamond |
| Ultimate | Atomic alloy | Reinforced alloy + 40 refined obsidian | 240 refined obsidian |

The numbers are infusion units. Redstone dust, coal, diamond dust and refined obsidian dust each supply 10 of their material. A coal or redstone block supplies 90. Charcoal gives 20. Each enriched feed gives 80. For refined obsidian dust, infuse obsidian dust with 10 diamond units. Each material keeps its own unspent balance when you switch jobs.

## Factories and stored power

Infusing, enriching, crushing, smelting, purifying, injecting, compressing, combining and sawing each have four factory tiers. Craft around the preceding machine or use a matching **Tier Installer** on a placed machine. An installer retains inventory, paid ticks, feed, sorting mode and JE. **Auto** distributes whole batches to empty lanes. Turn it off to assign lanes yourself. Hover an arrow to check progress or see what is missing. At base speed, multiply the draw below by the number of busy lanes. Every installed lane contributes to the buffer.

| Machine | JE/t per active lane | JE stored per lane |
| --- | ---: | ---: |
| Metallurgic Infuser, Enrichment Chamber, Crusher, Smelter, Precision Sawmill | 50 | 20,000 |
| Combiner | 50 | 40,000 |
| Osmium Compressor | 100 | 80,000 |
| Purification Chamber | 200 | 80,000 |
| Chemical Injection Chamber | 400 | 160,000 |

| Tier | Lanes | Smelter draw at full load | Universal Cable limit | Energy Cube | Cube transfer limit |
| --- | ---: | ---: | ---: | ---: | ---: |
| Basic | 3 | 150 JE/t | 8,000 JE/t | 4 million JE | 4,000 JE/t |
| Advanced | 5 | 250 JE/t | 128,000 JE/t | 16 million JE | 16,000 JE/t |
| Elite | 7 | 350 JE/t | 1,024,000 JE/t | 64 million JE | 64,000 JE/t |
| Ultimate | 9 | 450 JE/t | 8,192,000 JE/t | 256 million JE | 256,000 JE/t |

Place an **Energy Cube** between a source and a load. Green faces receive JE. The gold face sends JE. Sneak and use an empty hand on the face you want as output. Use an empty hand normally to open the panel. Select any of six output faces there. The two readings show power received and delivered in the last complete tick, even when the balance stays steady. A comparator reports the fill level. Mining the cube retains charge. Crafting a higher cube includes the previous cube's JE and the charge from its two tablets.

Shift-click a tool into **Charge item**. Place a battery into **Drain item** to fill the cube. Both items return on close. Each player has separate slots. Cables and slots share one input allowance and one independent output allowance per tick across all faces and users. Direct transfers with a held tablet are separate.

An **Energy Tablet** carries up to one million JE. Use it on a generator to charge, then on a processor to deposit. On a cube, use it normally to withdraw or sneak to deposit. Existing JE networks can supply these machines and accept power from them.

A **Chargepad** charges the item in your selected hand first, then other equipment and inventory items. Stand on the plate to top up. Use an empty hand to see its balance. The buffer holds 2,048,000 JE and the pad shares a 1,024,000 JE/t transfer limit across players. Only players who can use the block in that claim draw power.

## Faster jobs or more lanes?

Use the **Speed** and **Energy** slots on the right. Install up to eight of each. Check the power draw per lane before filling every lane of a factory. The example below uses a 200-tick Smelter job.

| Speed | Energy | Time at 20 TPS | JE/t per busy lane | JE per job | Storage per lane |
| ---: | ---: | ---: | ---: | ---: | ---: |
| 0 | 0 | 10 seconds | 50 | 10,000 | 20,000 |
| 0 | 8 | 10 seconds | 5 | 1,000 | 200,000 |
| 8 | 0 | 1 second | 5,000 | 100,000 | 20,000 |
| 8 | 8 | 1 second | 500 | 10,000 | 200,000 |

At full upgrades a busy Ultimate Factory draws 4,500 JE/t. Its nine lanes work independently. A blocked output pauses its lane. Removing upgrades preserves stored JE and paid work. Hoppers leave the upgrade slots alone.

## Your first automated line

Open **Stock the glass line** in either workshop book. The list counts the four finished circuits. Keep the furnace, Configurator and seven cables from the previous step. Use **Pin list** and gather six iron ingots, one osmium ingot, six glass, six redstone dust, five cobblestone, eight planks, fourteen coal and two sand. You can mix plank types.

Use eleven coal in the generator. Enrich two more coal in the chamber to feed the Infuser. Pass six iron ingots through twice, then use the last coal to smelt the dust. Craft a Steel Casing and chest. Two circuits go into the Energized Smelter, one into eight Basic Logistical Transporters and one into the Bin.

Open the **Engineer's Handbook → JUGANISM** for crafting grids. Start with a chest, an Energized Smelter, a Bin and two Logistical Transporters. Build upward from the Bin. Place a transporter, the smelter, the other transporter and finally the chest. Leave one gap between the Infuser and the Bin. For this layout, stand behind the machines with the generator to your right. Follow the diagram in **Power the glass line**. Place a cable on the back of the generator, two more straight up and three to the left. The sixth touches the back of the Smelter. Leave the original square connected. Keep one spare cable. Use a **Configurator** on the upper arm of each transporter. The first should pull from the chest and the second from the smelter. Put sand in the chest and check the Bin for glass.

- Set one pulling arm on a line segment. Select it again or sneak with the Configurator to clear it. A redstone signal pauses that inlet. Ordinary segments do no scheduled pulling.
- Use **Mechanical Pipes** for liquids and **Pressurized Tubes** for gases. A compatible arm appears when the tank is empty too. The Bio-Generator accepts pipes for bioethanol and tubes for biogas. The normal network, connection, rate and claim rules apply.
- Deposit one stack by using it on a **Bin**. Use an empty hand to take a stack. A Bin keeps one exact stackable item including its name and other components.
- Put liquids into **Fluid Tanks** and gases into **Chemical Tanks**. Each stands alone. Read the amount with an empty hand. Use a bucket for liquids, or connect a line. Comparators report fullness.
- Carry a **Fluid Tank** and sneak-use open air to toggle bucket mode. Use a water or lava source to collect a full bucket. Sneak-use a solid face to pour into empty space. Switch bucket mode off to place the tank again.
- Use a **Configurator** on a filled Bin to lock it to the exact item, including any custom name. The front keeps its icon and shows a gold **Locked** label above the zero after the last item leaves. The empty Bin sends no comparator signal. Other goods pass by. Use the tool again to release the lock. The lock travels with the Bin through mining, packing, unpacking and tier upgrades.
- Sneak with an empty hand to switch automatic output below a Bin or tank. Mining and crafting each higher tier preserve the contents. The matching Tier Installer works on a placed container.

| Tier | Bin items | Fluid Tank mB | Chemical Tank mB | Transporter items / 10 ticks | Pipe mB / 5 ticks | Tube mB / 5 ticks |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Basic | 4,096 | 32,000 | 64,000 | 1 | 250 | 750 |
| Advanced | 8,192 | 64,000 | 256,000 | 16 | 1,000 | 2,000 |
| Elite | 32,768 | 128,000 | 1,024,000 | 32 | 8,000 | 64,000 |
| Ultimate | 262,144 | 256,000 | 8,192,000 | 64 | 32,000 | 256,000 |

### Configure machine sides

Use a **Configurator** directly on a workshop machine. The screen lists each face and its compass direction. Stand looking at the front to tell left from right. The 16 item processing machines, their 64 factories, and the Heat, Bio and Gas-Burning Generators share this screen. Specialized multiblocks retain their own ports.

| Control | What to do |
| --- | --- |
| Items | Click to cycle. **Input** fills the main slots. **Extra** feeds secondary ingredients such as Infuser redstone. A Presser can also accept **Second** and **Third** separately. **Output** exposes finished items. **Off** closes that face to item automation. |
| Power | Switch each JE connection separately. A generator sends power. Other machines receive it. |
| Tube or Fuel | Open or close the gas or fuel intake independently of items. Connect pipes and cables to the base of a Planting Station. Hoppers can feed seeds through the roof. |
| Rotate | Turn clockwise with all settings relative to the machine. Check the compass labels before reconnecting a line. |
| Auto-eject | Put a chest below an Energized Smelter. Turn this on, supply power and smelt sand. Glass arrives in the chest. Output faces take turns every ten ticks. Each attempt offers up to 64 items and respects transporter speed, filters and claims. Refused items stay inside. |
| Run | **Run always** ignores redstone. **Run on high** requires a signal and **Run on low** requires no signal. A pause stops work and automatic delivery, including overclocked work. Progress stays paid. |
| Run on pulse | On a processor, leave the input low, load the machine and tap a button. A rising signal starts one operation in each occupied lane. A held signal never repeats. Auto-eject still clears finished items between pulses. |
| Defaults | Restore top input, side feeds where applicable and bottom output. Reopen power and intake ports, turn off Auto-eject and run continuously. Contents, facing and sorting stay as they were. |

On a **Precision Sawmill** or **Planting Station**, send the main product to one chest with **Main out** and the second slot to another with **Byproduct**. **Output** still takes both. A Planting Station set to eject upwards sends items through its roof, so put the receiving chest above the top block.

Sneak-use a **Configuration Card** to copy settings. Use it on the same kind of machine at any tier. It copies the relative sides, redstone and Auto-eject. A factory also shares sorting with another factory. Contents, JE and progress stay in place. Older cards that hold just the sorting setting still work. A Tier Installer keeps the current configuration.

For a single glass block per button press, put a stack of sand in an Energized Smelter. Connect power, put a chest below it, enable **Auto-eject** and click the run control until it says **Run on pulse**. Press the button once. Even an overclocked Smelter should send just one glass to the chest.

A factory with auto-sort enabled spreads inputs before it counts occupied lanes. A lane that is already busy cannot queue a second job. Missing power, missing secondary feed or a full output holds the order. Emptying the primary input cancels the order. A Configuration Card copies the chosen mode without copying pending work. A saved machine keeps unfinished orders. After a reload it must see a low signal before it accepts a new pulse.

### Finding a recipe in either guide

Open the **Engineer's Handbook** and press **Ctrl+F**. Search for `first power` and then `first circuit` to see the two crafting grids. Search for `osmium_ingot` to find recipes that use an item, or `quantum miner` to find the machine and its instructions. With the search field active, **Up** and **Down** move through matches. **Enter** returns focus to the page. **Escape** clears the search before closing the book.

Try **Basic Control Circuit**, **Crafting Pattern**, **QIO Crafting Terminal** or **Item Pipe**. The guides, Build list, JEI and QIO recognize familiar names for the same parts. In the guides, a recipe that makes the item takes priority over recipes that use it. QIO can only show items already in storage.

The vanilla recipe book learns 38 workshop recipes as you pick up materials. For example, collect an Osmium Ingot for the Heat Generator and Metallurgic Infuser, a Basic Circuit for the Basic Bin and Logistical Transporter, and a Steel Casing for the Enrichment Chamber, Smelter, Crusher and Blueprint Builder. You can still craft a known pattern before seeing the hint. Use JEI or the guides for jobs that require a machine.

Once you have an **Infused Alloy**, combine it with a **Book** anywhere in a crafting grid for the **JUGANISM Engineering Guide**. Both guides use the same recipes.

Choose **Topics** in the Engineering Guide or on the Progression, Getting Started and JUGANISM pages of the Handbook. The directory groups 36 workshop topics under **Start here**, **Automation**, **Materials**, **Power**, **Field gear** and **Advanced**. Try **Start here > First steps** for a circuit or **Automation > Machine sides** to feed one machine from another. Choose **Back** to return without changing pages. When you enter a workshop chapter from the Handbook, closing the Engineering Guide takes you back to the original book.

Click an ingredient with a teal corner to open its recipe. The same shortcut works on the three machines and the cable in the wiring diagram. Try searching for `wire the square`, then choose **Chamber** and the **Steel Casing** in the center of its recipe. Use **Back** or **Escape** twice to return to the diagram. The guide remembers your search and your place on the page.

### Blueprint Builder

Print a plan at the [Blueprint Table](blueprint-system.md) before you use the table to craft a Builder. The recipe appears when you pick up a Steel Casing. Put the table between two Reinforced Alloys, a Steel Casing between two Advanced Circuits and an Energy Tablet between two Steel Ingots. The machine keeps the tablet's charge.

1. Place the printed plan to set your Survey Stake. Stand between the stake and the spot for the Builder. Place the machine facing the stake, on the same level and one to eight blocks away.
2. Load the two rows with plain blocks. Supply both halves of a double slab. Use a cable or put a charged Energy Tablet in the JE slot. The machine holds 10.24 million JE.
3. Choose **Build** and stay within 64 blocks. Choose **Speed 1**, **2** or **3** for a batch every 20, 10 or 3 ticks. Each new block costs 5,000 JE before upgrades. Blocks that match the stake cost nothing. In a large finished section it checks at most 64 cells per pass.
4. **Pause** leaves the build intact. Read the material or coordinates in the display, fix the problem, then choose **Retry** or **Resume**. The new pass starts at the bottom. After reloading the world, start the machine again.

**Upgrades.** Place up to eight Speed Upgrades in SPD for one extra block per upgrade per batch. Fit up to eight Energy Upgrades in ECO to save 250 JE each per placement. A fully upgraded machine tries nine blocks per batch for 3,000 JE each. If the power runs out halfway through, it stops before the next unpaid block.

**Slots only** is the default. Pause and click it to allow nearby single chests and barrels. To use a personal drive array, use your Portable QIO Dashboard on the idle machine. The number on the button is your linked frequency. The Builder checks its own slots first, then the selected extra source. It leaves named items alone. Mining the machine drops the stock separately and keeps the stored charge on the machine.

Use a dry plan of up to 8,192 cells within 48 blocks per axis. The owner must have permission at the machine, stake and destination. The machine stops at claim boundaries, occupied cells and drone reservations. Fit containers, machines and unsupported blocks yourself. Use the existing drone system for industrial blueprints.

### Precision Multiblock Constructor

Stand the two-block machine on solid ground with room **behind** it. The floor of the structure starts level with the base. **Plan** selects a Dynamic Tank, Induction Matrix, Evaporation Plant, Steam Boiler, Industrial Turbine, Fission Reactor, SPS, Fusion Reactor or Quantum Ore Refinery. Set the dimensions and gap. Choose the number of ports and their modes. The plan places the ports. Glass, installed cells and providers, a logic adapter or condensers depend on the structure.

1. Use **Preview** and close the menu. Blue marks missing blocks, gold marks the last block, and red marks obstructions. The preview lasts one minute. Large plans show a sample of missing blocks.
2. Use **Check** to count existing blocks for free. Clear any obstacles. Hover over the status for coordinates. Each supply row shows stored parts and how many the site still needs. Shift-click plain parts from your inventory or feed the left or right side of the base. Take spare parts back by clicking a row.
3. Connect power at the base or put a charged battery in **Charge**. The buffer holds 4 million JE. **Build** spends 5,000 JE per new block before upgrades. Speed increases the number of positions checked per tick from 4 to 64. Eight Energy Upgrades bring the cost down to 500 JE per block. The Constructor waits for power, missing supplies, loaded chunks and a clear space.
4. **Stop** keeps completed work. Check again after moving the machine or changing the site. A completed structure gives comparator level 15. To repair a damaged build, check it and supply the missing parts.
5. Empty the structure before choosing **Dismantle** and confirming. The Constructor checks the whole build and returns the parts, including rotor blades, to its supply. It stops if a piece changes or holds resources. Recovering blocks gives no JE refund.

### Time Overclockers

Place a **Basic Time Overclocker** against a working machine. Feed it JE through a cable or put a battery under its gauge. A green face is running. Hover to check a grey one. Click a face to switch it off, then click again to enable it. **Always**, **High** and **Low** choose when redstone allows work.

| Adjacent clock | Top speed | Extra JE per busy face each tick at top speed |
| --- | ---: | ---: |
| Basic | x16 | 1,500 |
| Advanced | x32 | 3,100 |
| Elite | x64 | 6,300 |
| Ultimate | x256 | 25,500 |
| Supraquantum | x1024 | 102,300 |

Each extra step costs the clock 100 JE. The machine still needs its own power and supplies. A Basic clock between a working Enrichment Chamber and an Energized Smelter can spend 3,000 JE per tick. The Supraquantum starts at **x16**. Try **Faster** in stages. Upgrading keeps the clock's charge and returns its battery.

- Use it on workshop machines and factories, Forges, fuel generators, gas and slurry processors, Electrolytic Separators, Nutritional Liquifiers and assembled Quantum Ore Refineries. Touch a refinery casing, controller or port. Glass does nothing. Two clocks cannot boost the same machine twice in one tick.
- Belts, pipes, cables, lava heat, sunlight, laser warmup and chunk loading stay at normal speed. Empty or stalled machines cost nothing. The clock skips unrelated blocks, furnaces and other mods.
- Wheat, potatoes, carrots, beetroot, cocoa, sweet berries and nether wart can ripen instantly next to a Supraquantum. Smaller clocks give them extra growth chances. Cactus and cane need room above. Crops and berries still need light. Turning off random ticks stops these boosts.

**Quantum Digital Time Overclocker.** Leave a 3 by 3 footprint two blocks high. Connect JE at a side port or below, or choose your own Quantum frequency in **Config**. Start with a small radius. Set Min Y and Max Y to the world heights you want. Add a block ID such as `jugcraft:energized_smelter`, a tag such as `#minecraft:crops` or a mod such as `@jugcraft`. Whitelist includes matches. Blacklist excludes matches, so an empty blacklist includes everything supported. Choose **Monitor** then **Start**. Stop before editing. **Rescan** refreshes the target list.

The zone starts at radius 16 and reaches 18. It keeps up to 64 filters, scans loaded land where you have permission and prioritizes nearby targets. Include the refinery controller in the zone. Cane and cactus can reach three high within the selected heights. Other crops get growth chances. The monitor groups targets by block. If demand exceeds the server limit, the meter shows the share of work each group received.

### Quantum Ore Refinery

**Start at tier 2.** A single Iron Ore makes two ingots for 10,000 JE with no chemicals. Give the output port an adjacent barrel or pipe. Feed ore through an item input. Supply power through the back with a cable. There are nine input slots. Use the refinery filter on a Quantum Digital Miner to collect suitable ore blocks.

**Build.** Select the refinery in the Precision Multiblock Constructor for a fixed 10 wide, 4 high and 3 deep build. For hand placement, hold the controller, aim at the floor and use it in the air to change layers. Gold marks the controller. Aim at the placed controller to pin the guide. You need the controller, 16 pillars, 19 casings, 18 girders, 8 conveyors, 8 glass panels, 7 processing modules, two of each tank, 5 inputs, 1 energy port and 1 output. Fill the eight remaining spaces along the third floor with Accelerators or additional casings.

**Ports.** Use the Configurator to read the mode. Sneak and use it to switch a rear input between items, gases and fluids. End inputs take items only. Feed oxygen, hydrogen chloride and sulfuric acid vapor through gas inputs and water through a fluid input. The default plan sets those modes for you. Keep the whole structure loaded. Open any part to inspect the tanks or troubleshoot a missing piece.

| Tier | Output per Iron Ore | Additional inputs per ore | Base time per stack | With 8 Accelerators |
| --- | ---: | --- | ---: | ---: |
| 1 | 1 ingot | Requires a furnace recipe | 1 tick | 1 tick |
| 2 | 2 ingots | None | 50 ticks | 1 tick |
| 3 | 3 ingots | 200 mB oxygen | 100 ticks | 2 ticks |
| 4 | 4 ingots | 800 mB oxygen and 200 mB hydrogen chloride | 150 ticks | 3 ticks |
| 5 | 5 ingots | 1,000 mB each of oxygen and hydrogen chloride, 200 mB acid and 5,000 mB water | 200 ticks | 4 ticks |

A job processes up to 64 inputs. A partial stack costs 10,000 JE per item too. Raw materials have different ratios. For example, tier 5 makes ten ingots from three raw iron or thirty from one raw iron block. Check JEI for each recipe. Changing the speed or level leaves an existing job intact. Fallback lets the next job use lower tiers down to 2 when supplies run short.

**Delivery.** Install one Quantum Module above the output port or in its place. Pick a private QIO or Quantum Entangloporter frequency in the controller. A physical port takes overflow. Allow up to ten ticks between deliveries. If the destination fills, the machine keeps the undelivered items and waits. Breaking the controller packs the ore, tanks, energy and job. Set a new private link after moving it.

### Precision Upgrade Controller

Place the **Precision Upgrade Controller** near your factory. Feed it JE from a cable or drop a charged Energy Tablet into Power. The buffer holds 200,000 JE. Click **Range** to mark the 17-block cube for a minute. Only you see the outline. Click **Scan** to inspect loaded machines within eight blocks on each axis. An ordinary scan reads one chunk per tick at 400 JE per tick. Each Speed Upgrade in the right slot adds a chunk or a move per tick and increases the active power draw. There is no idle draw.

1. Shift-click plain upgrades into the vault, or pipe them in from any face. Each of the ten types has room for 1,024. Click with a stack to deposit it, or right-click to deposit one. Shift-click a vault entry to withdraw one stack. Shift-double-click for all that fits.
2. Select **Speed**. Toggle a row from grey to teal to manage that machine type. Choose how many upgrades **each machine** should have. Three Smelters set to two need six. **Max all** only changes the selected upgrade for managed types.
3. Check the red rows and the count beside **Apply**. A lower target takes upgrades back. Zero collects all of that upgrade from the managed machines. The machines keep their normal energy storage rules. Surplus already stored in a Forge can still be spent.
4. Click **Apply**. The closest machine goes first. Each gets one turn before any gets a second. Completed moves survive **Stop**. Refill a shortage or empty a full vault and try again. If a machine was replaced, edited or locked, scan again.

The controller only operates for its owner and respects claims. It leaves customized upgrades in place. The packed block keeps the vault, battery, upgrades, JE and per-type settings. Its next location needs a fresh scan.

### Sorting and distribution

The **Precision Logistical Distributor** takes up to nine stacks. Feed its red back from a hopper or transporter. Put barrels against its blue sides. No power is needed. Click a face on the diagram to choose input, output, both or closed. A purple port never receives its own items back. Pull items out by hand.

Try **Weighted** with 32, 24 and 8 on three outlets. Enter 64 in Preview to check a batch without moving it. A run of single items shares the same proportions over time. **Balanced** splits evenly and remembers your custom weights. **Wait for all** holds the batch if any share cannot fit, even when two pipes lead to the same last slot. Turn waiting off to try other outlets. A cycle sends one kind of item, normally every two seconds. Eight Speed Upgrades bring that down to four ticks. A redstone stop still accepts deliveries. A pulse allows one cycle.

### Sorting and overflow

Place the **Logistical Sorter** on a barrel so its large plate touches the barrel and the narrow end faces the line. A neighboring inventory also works. Shift-click a sample in your inventory to copy its item type into one of nine filters. The sample stays in your hand or inventory. Right-click a filter to erase it. The filters match item types, including named variants. The actual item keeps its name and components in transit.

Every half second the sorter tries the filters in reading order. Select a filled filter and set its minimum and maximum. Hold Shift to change a limit by eight. Use **Same mod** to accept anything in the sample's namespace. Click again for **Item tag**. With an oak log selected, use the arrows to choose `#minecraft:logs` and send every kind of log down one line. A gold underline marks a tag. A blue underline marks a namespace. The Configuration Card saves the selected tag ID. If the tag disappears or the sample is removed from it, the sorter pauses all routing, including Auto-eject. Change or clear the highlighted filter.

Put exact matches before broad ones. Different log types count separately toward a minimum batch. The first matching filter owns the stack. If the route or destination cannot take the minimum, the goods wait at the source. **Single item** temporarily ignores these limits. **Round robin** alternates ordinary destinations. A colored button tells filter lenses which route to accept. Turn on **Auto-eject** to move unlisted goods using the fallback color. A listed item waits for its own route. Redstone stops the sorter.

- Run an ordinary line to a machine. Put a **Restrictive Transporter** on a branch to a spare barrel. The branch takes a single leftover item per push when ordinary destinations fill.
- Sneak-use the Configurator on each **Diversion Transporter** arm to cycle between always open, open when powered and open when unpowered. Set two arms to opposite modes and flip a lever to switch the output. These gates work both ways.

### Field tools

- Carry a Gauge Dropper on the cursor in a pump, Separator, rotary, chemical or pigment screen. Left-click a gauge to take up to 16,000 mB. Right-click a compatible input to put the contents back. Partial fills leave the remainder in the dropper. In the world, sneak-use a fluid port to draw when empty or pour when loaded.
- Sneak-use the Configuration Card to copy sorter filters, colors and switches, diversion gates, a resistive heater rate or [machine sides](#configure-machine-sides). Use it on a matching target to apply. The card holds settings only.
- Charge the Network Reader on an Energy Cube. Check a powered face for its JE buffer or a line for up to 256 connected, loaded sections and the range of transfer rates. Sneak to inspect a cube. A successful reading costs 400 JE. A cable reading counts sources and receivers, shows available space and identifies the slowest section. Closed faces, unloaded chunks and claim boundaries restrict the survey. Probe private stores and multiblock ports directly.
- Use a Dictionary on a block or use it in the air with the sample in your other hand. Read the ID and up to 16 tags in private chat.

### Recording a crafting recipe

Make a **Crafting Formula** from one paper and a Basic Circuit. Insert it in a **Formulaic Assemblicator** and arrange eight cobblestone around an empty center. Click **Record**. The card turns green and remembers the furnace recipe. Use ordinary items without custom components. The card stores the exact item types and recipe ID. When a recipe changes, check or re-record the pattern.

**Stock control.** Turn **Stock on** when a supplier might fill both rows with one ingredient. An iron pickaxe reserves three slots for iron and two for sticks in each complete group. That leaves three groups and three closed slots. Hoppers, pipes and shift-click respect the faint samples. A dash marks an unused space. Remove any orange-marked stacks by hand. The machine remembers the setting. It waits for a recorded card before accepting more automated stock. Switch Stock off to allow mixed supplies again.

Connect power and choose **Once** or **Auto**. Each ordinary job costs 100 JE/t for 40 ticks. The machine uses the real grid first, then draws from the two supply rows. Faded items show the recorded pattern. Shift-click to restock, pipe supplies in from the top or sides, and collect the results and containers below. A cake needs space for three empty buckets as well as the cake. Redstone pauses work. Removing or erasing the card cancels progress. **Erase** lets you reuse a card.

## Workshop equipment

Put an **axe, pickaxe and shovel** of the same material across the top of a crafting table. Put a stick in each remaining center square. Steel uses iron ingots for the handles of both the individual tools and the paxel. At a smithing table, upgrade a diamond paxel with a Netherite Upgrade template and ingot.

A paxel mines stone, cuts wood and digs. Right-click a log to strip it or grass to make a path. Wear on the three tools counts toward the finished tool. Jugcraft's original eight tiers retain their durability. Each of the four new sets includes a sword, pickaxe, axe, shovel, hoe, four armor pieces, a paxel and a shield.

| Material | Pickaxe uses | Paxel uses | What to expect |
| --- | ---: | ---: | --- |
| Lapis lazuli | 128 | 256 | Easy to enchant. Mines stone-tier drops. |
| Osmium | 1,024 | 2,048 | Long-lasting iron-tier tools and heavy armor. |
| Refined glowstone | 384 | 768 | Fast diamond-tier mining. The armor keeps you warm in powder snow. |
| Refined obsidian | 4,096 | 8,192 | Netherite-tier mining. Dropped gear resists fire. |

To plate a shield, put it at the top center. Fill the other two top squares, the middle row and the bottom center with the same material. Bronze and steel also work. A decorated shield keeps its banner, name, wear and enchantments when plated. Combine an undecorated plated shield with a banner at the crafting table to give it colors.

The TOOLS importer reads all 87 supplied recipes. It checks the 13 matching Jugcraft grids and uses the existing bronze and steel knight armor, including their restyles. It replaces the shared handheld sprites and 13 changed recipes in place. `JuganismToolsGameTests` exercises crafting, wear, smithing, salvage, material traits, decoration and block interactions. `JuganismToolsReview` shows the four sets and the plain and decorated shields.

## CNC machining and pressing

These machines give a workshop new ways to process materials. You can still make Basic Circuits with the Metallurgic Infuser. Each machine uses **50 JE/t per lane** for ten seconds before upgrades. Supply the main material from above and collect products underneath. Use Tier Installers in order to go from one to three, five, seven and nine lanes.

| Machine | Try this first | Other work |
| --- | --- | --- |
| CNC Rolling Mill | One copper ingot gives two Copper Wire. | Aluminum gives two wires. Silver gives three. |
| CNC Lathe | One steel ingot makes two Rebar. | Turn a Steel Plate into a shaft blank, four HDPE Pellets into a rod or two rods into a stick. Use two empty, uncharged Robits to craft the lathe. |
| CNC Stamper | Insert a Plate Die at the side and feed ingots from above. | A Rod Die makes a steel shaft blank. A Beam Die turns seven steel ingots into six Steel I-Beams. One reusable die serves every lane. |
| Presser | Use three Silver Ingots, three HDPE Sheets and three plain glass panes for a Reflector. | Replace silver and HDPE with three Silver Wire and one Invar Ingot. Supply two Basic Circuits from above to get two Advanced Circuits. |

Pressing factories share both side slots. Each lane needs a complete order before it starts. For nine Reflectors stock 27 of each ingredient. For a Processor, supply four Microchips from above, one Advanced Circuit and a gold ingot from the sides. Two Optical Fibre or an Alumina Plate can replace the gold where those recipes are available.

You can also run clean Silver Dust through the Enrichment Chamber and use three Enriched Silver in place of the three ingots. This optional Jugcraft recipe gives the MM material a use without changing the original Presser bill.

### Network processors

Keep the Metallurgic Infuser for the workshop's first Basic Circuit. These optional jobs make parts for the storage network.

1. Crush one sand or red sand into one Silicon. Alternatively, crush a Certus Quartz Crystal and enrich its dust for two Silicon.
2. Put the Inscriber Silicon Press in the **CNC Stamper** side slot. Feed Silicon from above and collect Printed Silicon. The press stays in the side slot.
3. Swap in the Inscriber Calculation Press and stamp a Certus Quartz Crystal. Use the Logic Press with a gold ingot or the Engineering Press with a diamond for the other two circuits.
4. Put one printed circuit in the **Presser** main slot. Feed one redstone dust and one Printed Silicon into the side slots in that order. The output is the matching Calculation, Logic or Engineering Processor.

Look up a quartz or sky stone finish in JEI to find its Crusher and Enrichment Chamber recipes. With silicon disabled you can still make the decorative finishes.

### Commemorative dolls

Put **64 solid UU-Matter** into the main slot of the Osmium Compressor or one lane of a Compressing Factory. Leave its osmium feed empty. Pipe in **200 mB of UU-Matter gas** for the TedXenon Doll or **200 mB of Antimatter** from the SPS for the LostMyself Doll. With both gases available, an idle lane chooses UU-Matter first. Each lane finishes the recipe it started. The dolls use the supplied MM models and face you when you place them.

## Large generators

Each plant stores **256,600,000 JE**. Empty the fluid tanks used as parts before crafting. Drain excess charge if the combined charge would overflow. A signal under the floor center pauses generation. Dock a rechargeable item to charge it first, then send the remaining power to cables. Breaking the housing returns a single generator with its energy and fluids. Loose inventory drops separately.

| Plant | Space and connections | Output |
| --- | --- | --- |
| Large Heat Generator | Clear 3 × 3 × 3. The rear middle supplies JE. Connect lava above or below it. Side hoppers accept furnace fuel and buckets. | Holds 240,000 mB. Lava pays 100 JE/mB, up to 100,000 JE/t when full. Every face touching lava adds 350 JE/t. The Nether adds 750 JE/t. |
| Large Gas-Burning Generator (JUGANISM) | Clear 3 × 3 × 3. Feed the lower two sockets in the middle of each side or back. Attach power at the roof center. | Holds 180,000 mB. Hydrogen pays 200 JE/mB, methane 448 and ethylene 28,200. Keeping the tank full raises the burn rate. |
| Large Wind Generator | Aim at the center of a 7 × 7 foundation. Allow 51 blocks of headroom and 35 blocks across the rotor. Leave two chunks between tower chunks. Use the green rim sockets. | Open sky and an atmosphere are required. Higher sites give 2,250,000 to 3,750,000 JE/t. The display identifies a blocked rotor, nearby tower or unloaded clearance area. |

The older gas plant keeps its block ID. The new MM version uses `jugcraft:juganism_large_gas_burning_generator`. Fuel energy left over when the buffer fills is kept for later, including when you move the plant.

### Solar Heat Generator

1. Craft four fresh Reflectors in a Presser. Put them in the corners around a drained Large Heat Generator. Fill the four remaining spaces with Advanced Solar Generators. All four Reflectors arrive installed.
2. Center the collector in a clear **7 × 7 × 7** space under open sky. Point the console east or west so the trough can track the sun. North and south installations collect at most 12% intensity.
3. Stand behind it. Pipe water to either lower corner. Send sodium gas from brine electrolysis to the upper right and take superheated sodium from the upper left. Use the green sockets for power.
4. Connect the hot outlet to a Thermoelectric Boiler and pipe the cooled sodium back. Each reservoir holds 24,000,000 mB. Each generating tick consumes 100 mB of water. Only converted sodium moves to the hot tank.
5. Check the heat display. Generation starts above 1,400 K. Stored heat can still run the machine after dark. Above 50,000 K each installed Reflector wears, even when conversion stalls. Keep the coolant moving. Power the block underneath the center to pause heating and let the trough cool.

The four live panels follow their inventory slots. Removing one cuts heat collection by a quarter. The sky check samples 25 points once per second. Only a changed panel mask needs a model update. The moving trough and wind rotor use the supplied MM dimensions, pivots, displays and textures.

## Large processors

Choose a large machine when the compact one can no longer keep up. Start with a clear **3 × 3 floor** in a single claim. Aim at its centre. The Large Electrolytic Separator needs two blocks of height. The other five need three. The placement outline marks obstructed cells.

Stand in front of the screens to identify left and right. A pipe or cable can touch any block on the correct face, including a corner. Click any panel to open the same controls. Breaking one part removes the housing and drops one machine in survival. Drain the tanks and use the stored JE first.

| Machine | Supply | Collect | Capacity in mB |
| --- | --- | --- | --- |
| Large Electrolytic Separator | Water, heavy water or brine from the front, back, floor or roof | Left and right gases. Set Keep, Excess or Vent separately | 24 million in each tank |
| Large Chemical Infuser | First gas on the left, second on the right | Combined gas from any other face | 5 million per inlet, 10 million out |
| Large Pigment Mixer | One color on each side, in either order | Mixed pigment from any other face | 10 million per inlet, 20 million out |
| Large Rotary Condensentrator | Liquid on the right or gas on the left | Press **Reverse** to swap direction. Both tanks keep their contents | 10 million on each side |
| Large Solar Neutron Activator | Lithium vapor or nuclear waste from the left or below | Tritium or polonium from the right or front | 10 million per tank |
| Large Antiprotonic Nucleosynthesizer | Plain items from above, antimatter on the left | Finished items below | 10,000 antimatter |

**Powering the line.** The first four machines each store 4,096,000 JE before upgrades. They start at four operations per tick. With 1, 2 or 8 Speed Upgrades the limits are 8, 32 and 8,192 respectively. Empty tanks, limited power or a full outlet reduce the paid batch. A water or brine split costs 400 JE, heavy water costs 800 JE, infusing and mixing cost 100 JE, and the rotary costs 50 JE in either direction. Each uncovered panel on the solar roof contributes one operation per tick in daylight before speed upgrades. It needs no cable.

**Example batch.** Load 64 coal and 256 mB of antimatter before powering the Large Antiprotonic Nucleosynthesizer. With no upgrades it spends 6,400,000 JE per tick for 1,000 ticks to produce 64 diamonds. Its base buffer holds 51,200,000,000 JE. Each batch starts with up to 64 conversions, limited by materials, output space and the first tick's power. Additional items wait for the next batch. Restore missing inputs or power to resume the current batch. Removing the entire input or changing recipes discards partial progress.

## Chemical and food factories

Use a **Basic Tier Installer** directly on the machine, then Advanced, Elite and Ultimate in order. Each upgrade adds two lanes, for 3, 5, 7 and 9 simultaneous jobs. Stored JE, upgrades, tank contents and work in progress carry over. To craft a new factory, look up its tier in JEI. Each tier appears alongside the base machine on the processing page.

**Split on** shares whole batches across empty lanes. Turn it off to assign stacks yourself. Hover a progress arrow to check a stalled lane. Each tank holds 10,000 mB per lane. The green bar shows stored JE. The number below it shows what the running lanes actually draw.

| Start with | How to run the upgraded machine |
| --- | --- |
| Chemical Dissolution Chamber | Feed items from above and acid gas from the left. Pipe dirty slurry out on the right. Drain iron before switching to gold. |
| Chemical Washer | Feed dirty slurry on the left and water at the back. Each mB of clean slurry takes 5 mB of water. |
| Chemical Crystallizer | Supply clean slurry on the left. Collect crystals from below. One 200 mB dose pays for one crystal, even if nine slots are empty. |
| Chemical Oxidizer or Pigment Extractor | Send items in from above. The gas or pigment outlet on the right holds one product at a time. |
| Painting Machine | Supply pigment from the left. Retrieve each lane's dyed items from below. Names and banner patterns carry over. |
| Pressurized Reaction Chamber | Connect gas on the left and liquid at the back. Allow space both for items underneath and for any gas on the right. |
| Nutritional Liquifier | Return bowls and bottles underneath. Use the Fill slot for a Canteen or pipe paste from the back. Power the block with redstone to pause. |
| Isotopic Centrifuge | Leave both blocks of height free. Use either half for the installer and the lower half for pipes. Each lane separates one batch per tick before Speed Upgrades. |

A blocked lane can wait while others work. For example, if two of three HDPE batches have liquid ethene available, only two draw JE. Give the third lane another 50 mB to start it.

## Growing crops indoors

The **Planting Station** needs two clear blocks of height. Right-click the glass or base to open it. A hopper above the roof can feed seeds. Attach power and a Pressurized Tube to the base. Collect both outputs from below.

1. Put food in a **Nutritional Liquifier**. Send 400 mB of paste to a **Rotary Condensentrator** set to vaporize.
2. Feed the **Chemical Dissolution Chamber** four Bio Fuel and the 400 mB of paste vapor. Two batches produce 200 mB of **Nutrient Solution (Gas)**. The liquid used by existing farms stays separate.
3. Insert a wheat seed and supply 10,000 JE. In ten seconds the station produces five wheat and has an 80% chance to return a seed. Leave room in the second output.

The station accepts 48 base crops including flowers, fungi, saplings and kelp. Agriculture adds cabbage, lettuce, tomatoes and rice. Concordance adds ten including Cascading Archwood Saplings for six logs, Magebloom Seeds for three blooms and Sourceberry Bushes. With both enabled there are 62 distinct jobs. A Basic Tier Installer adds two lanes. An Ultimate Planting Factory runs nine at once for 450 JE/t before upgrades. The lanes share the nutrient tank and each reserves its own supply.

With Agriculture enabled the Precision Sawmill has 12 kitchen recipes. Try a raw chicken for two Chicken Cuts and one bone meal. Both products must fit. Use JEI to look up the raw and cooked fish, pork and mutton cuts.

## Recovering materials

The **Workshop Recycler** uses 50 JE/t for ten seconds per item. Dirt, grass blocks and stone each give a 17% chance of Workshop Scrap. Substrate gives a 43% chance. A full output pauses the machine before it spends anything. Compress a full stack of 64 Workshop Scrap with one osmium ingot for a **Scrap Box**. Save 64 boxes for an Empty Crystal.

The **Precision Sawmill** cuts an oak log into six planks, with a one in four chance of sawdust. A bookshelf always yields six planks and three books. Give both products somewhere to go. Pull from below. In a factory, the last row holds secondary products. JEI lists 124 CORE jobs separately from the older sawmill.

The **Combiner** uses the top input and the side **Extra** slot. For iron ore, put eight raw iron in Input and cobblestone in Extra. For deepslate iron ore, use cobbled deepslate. Copper takes twenty raw copper. Try blue dye in Input and red dye in Extra for four purple dye. In a factory, all lanes draw from the same Extra stack.

## Larger chemical tanks

Make a **Mid Chemical Tank** with two ordinary Chemical Tanks of the same tier and seven Dynamic Tanks. Put the ordinary tanks in the center and bottom middle. Fill every other space with a Dynamic Tank. Use the same pattern with two Mid tanks to make a **Max Chemical Tank**.

| Tier | Mid, two blocks tall | Max, three blocks tall |
| --- | ---: | ---: |
| Basic | 160,000 mB | 256,000 mB |
| Advanced | 640,000 mB | 1,024,000 mB |
| Elite | 2,560,000 mB | 4,096,000 mB |
| Ultimate | 20,480,000 mB | 32,768,000 mB |

Crafting combines the contents of both tanks. The gases must match and their total must fit. For example, drain 64,000 mB from two full Basic Mid tanks before combining them. A Tier Installer upgrades a placed vessel in its current size. The crafting table also accepts the previous tier with osmium ingots on the edges and matching alloys in the corners.

Use any section to check the contents, attach a Pressurized Tube or toggle automatic output from the base. Read a comparator at the base. Mining a section packs one tank with its contents.

## UU-Matter and replication

This is a late-game use for [fusion fuel](#fusion-power) and [antimatter](#from-polonium-to-antimatter). It needs both lithium and uranium. The first circuits, tools and processing machines work without this line.

1. Power an **Ambient Gas Collector** with air directly above it. Pull Unstable Dimensional Gas from below with a Pressurized Tube. At 100 JE/t, a collector makes 1 mB every 19 ticks. One collector needs 2 hours 38 minutes 20 seconds at 20 ticks per second to fill its 10,000 mB tank. Parallel collectors can share a line.
2. Load 64 Scrap Boxes into the **Pressurized Reaction Chamber**. Supply 10,000 mB each of unstable gas and liquid D-T fuel. Allow 75 seconds and leave space for 1,000 mB of nuclear waste. Drain the waste and collect the Empty Crystal.
3. Move 64 Empty Crystals to the **Antiprotonic Nucleosynthesizer**. Feed 2 mB of antimatter and 100,000 JE/t for 250 seconds to make one UU-Matter. Use a Chemical Oxidizer to convert it into 500 mB of UU-Matter gas.

Each **Replicator** keeps its sample. The base cost per copy is 102,400 JE/t for 200 ticks, or 20,480,000 JE. Clear the output before changing materials. A blocked outlet pauses the job. Swapping to a different material starts a new job.

| Machine | Sample kept | UU cost in mB | Output |
| --- | --- | ---: | --- |
| Replicator | Plain stone, ore or planks | 1 | One matching item |
| Replicator | Plain log | 4 | One matching log |
| Replicator | Plain ingot | 5 | One matching ingot |
| Fluid Replicator | 1,000 mB of water or lava | 1 | 500 mB |
| Chemical Replicator | 1 mB of fissile fuel | 1 | 100 mB |
| Chemical Replicator | 1 mB of antimatter | 249 | 1 mB |

The **item** machine accepts solid UU-Matter directly or UU gas. Only ordinary stackable samples in the supplied tags qualify. Named and customized items are excluded. Each factory lane keeps its own sample and reserves its own payment from the shared supply. Check JEI for matching samples in the active item tags.

For **liquid and gas** copies, stand facing the front. Feed UU gas on the left, supply the sample at the back and take copies from the right. Use Mechanical Pipes for water or lava and Pressurized Tubes for gases. A Gauge Dropper lets you remove the sample.

## Looking up machine operation in JEI

Check uses on a fuel or open recipes on the machine. The Bio Generator and Gas-Burning Generator show the rate and total energy per fuel. The Electric Pump shows water, lava and the filtered route to heavy water. Turbine steam, radioactive waste and fusion fuel pages show the relevant inputs, conditions and output. Optional chemistry follows the active feature switches.

## Electronics after your first circuit

Use the Metallurgic Infuser for the first Basic Circuit. The **Assembly Table** is optional. Put a crafting table between two infused alloys above a steel casing flanked by two Basic Circuits. Connect JE and add up to three ingredients. The Integration Table and existing Circuit Assemblers share all 13 recipes, including chips, processors and lithium cells. Add a Basic Circuit to an Assembly Table for the Integration Table housing. Converting it back gives an Assembly Table.

### Make circuits in bulk

Keep the Infuser that made your first circuits. Build a second one to craft an **Alloy Forge** or **Circuit Forge**. Choose the desired tier first. Both start at the highest tier. The panel lists the supplies for one job. A dust adds 10 units and an enriched item adds 80.

| Start with | Select | Cost for one | Base time |
| --- | --- | --- | --- |
| Iron ingot | Infused Alloy | 10 redstone | 5 seconds |
| Iron ingot | Reinforced Alloy | 10 redstone and 20 diamond | 10 seconds |
| Iron ingot | Atomic Alloy | 10 redstone, 20 diamond and 40 refined obsidian | 15 seconds |
| Osmium ingot | Basic Circuit | 20 redstone | 10 seconds |
| Osmium ingot | Advanced Circuit | Basic cost plus two Infused Alloys | 10 seconds |
| Osmium ingot | Elite Circuit | Advanced cost plus two Reinforced Alloys | 10 seconds |
| Osmium ingot | Ultimate Circuit | Elite cost plus two Atomic Alloys | 10 seconds |

The Alloy Forge also accepts partially finished alloys and skips paid steps. An iron or osmium block yields nine pieces at nine times the material cost in twice the time. A full output stops new work. Changing the target leaves paid jobs intact. Mining a forge or crafting the next factory keeps stored materials, work and JE.

Face the front. Feed iron from the left and dust from above on the Alloy Forge. On the Circuit Forge feed osmium from above and supplies from the left. Collect from the right of either machine or underneath the Circuit Forge. Batteries go behind. Use a Configurator to change a face. Cables and infusion gas can enter from any side.

Upgrade to Basic, Advanced, Elite or Ultimate for 3, 5, 7 or 9 lines. **Split** spreads input across free lines. Each working line needs 100 JE/t before upgrades. For extra speed, aim a Laser at the back. Four minutes of uninterrupted light gives a 50% boost. Two Lasers feeding an Amplifier can reach 100%. Losing the beam resets the boost.

### Make stone from water and lava

Craft a **Petrogenic Synthesizer** from an empty Electric Pump, a Steel Casing, two Basic Fluid Tanks, three Advanced Circuits and two Infused Alloys. Stand at the front and put a chest against it. Connect a water pipe on one side, lava on the other and a power cable on any face. Select a rock on either page. Hover to read the cost. **Low** runs without redstone and **High** requires it. JEI lists all 13 recipes under **Rock Synthesis**.

The two tanks each hold 16 buckets. A thin supply slows production. A full output stops it without consuming power or liquid. One Cobblestone takes 250 mB of each and 1,000 JE over ten ticks. With eight Speed Upgrades it takes one tick, 2,500 mB of each and 10,000 JE before Energy Upgrades. A change of product discards unfinished work on that line.

Use four empty Synthesizers, two Ultimate Fluid Tanks, two Ultimate Circuits and an Atomic Alloy for the **Petrogenic Synthesis Plant**. Place it at the bottom center of a clear 3 × 3 × 3 space inside one claim. Face the front door. All five connections sit at ground level.

| Socket | Connection |
| --- | --- |
| Back of the left tower | Water |
| Back of the right tower | Lava |
| Between the towers at the back | Power |
| Outside face of each front corner | Finished blocks |

Pick a line and select a rock. Shift-click the rock to set all eight. The **x** clears one line. Open **Buffer** to take finished blocks from the 36 stacks. Chests on the two outputs take turns. A blocked chest passes the delivery to the other. Mining a tower returns a single packed machine with its tanks, settings, unfinished work, upgrades, products and JE.

Each line makes four Cobblestone per second at 160 JE/t. Even at full speed the Plant still needs just 250 mB of each fluid per Cobblestone. Each tower holds 2,000 buckets. Feed it by pipe, bucket or module. Sneak and use a module on the Plant or insert it in its bay. Remove the modules on that side before feeding buckets.

Each bay holds four modules. Each module generates up to 1,000 mB per tick, including while no lines are selected. The Hydro Condenser uses 5 JE/mB. The Magma Synthesizer uses 1,000 JE/mB. Energy Upgrades only discount the stone production. Switch the redstone control to stop both the lines and the modules. An Anchor uses the same ticket limits as the Digital Miner, covering only the Plant's own chunks while working.

### Pump water or drain a lake

**Industrial Fluid Pump.** Put your Electric Pump in the middle of the recipe. It carries over JE, liquid and upgrades. Use an empty Ultimate Fluid Tank. Place at the bottom center of a clear 3 × 3 × 3 space. Looking at the front, run Mechanical Pipes out of the bottom left rear corner. Put a tank against the opposite corner. Feed JE into either corner or the middle of the back. The port button cycles all six intake and output arrangements.

Put a pipe **inside** a source of water or lava. A bucket can fill or empty the pipe. For other bucketable liquids, finish the pipe beside the source. The pump checks the same loaded, claim-safe pipe network as normal transfers. A loop back to the outlet stops intake. Its 2,000-bucket tank holds one liquid. Empty it before switching fluids. A redstone signal at a socket stops intake. Export can empty a stopped pump.

| Supply | Base flow per tick | Source |
| --- | ---: | --- |
| Water | 16,000 mB | Renewable if enabled in this world |
| Water with a Filter Upgrade | 120 mB of heavy water | Requires the tin feature |
| Lava or other liquids | 12,000 mB | One bucket per source, within 32 blocks |

Full flow costs 32,000 JE/t before upgrades. A slower pipe reduces both flow and cost. The base energy reserve is 16 million JE. Speed and Energy Upgrades use the workshop curves. A finite well takes at most 16 sources per tick. A Basic pipe needs four ticks of throughput per source.

Sneak and use a **Source Stabilizer** on the Industrial Pump or put one in the Source bay. This preserves the supply. The multiplier is one for water, two for heavy water, four for lava and five for other liquids. Kept lava and other liquids always cost at least 50 JE/mB. Muffling quiets the intake. The Anchor covers only the machine's chunks while working and follows the same owner limits as the Miner.

**Quantum Digital Pump.** Craft with the Industrial Pump in the middle, holding at most 1,000 buckets. Empty both spare Electric Pumps first. The battery and incompatible modules return to the grid. The Digital Pump has no intake line. Feed power from below the center or either side of the bottom row. The blue rear outlet is one block up.

1. Open **Zone** while stopped. Choose the radius (1–32, initially 10) and the inclusive Y range. Shift changes values by eight.
2. Click one of four filter squares with a full bucket to sample it. Click with an empty cursor to cycle between the fluid, mod and available tags. Shift-click clears the square. **Exclude** protects matching sources. An empty list allows every liquid.
3. Press **Start**. The pump scans up to 512 positions per tick, taking nearby sources first. It skips waterlogged builds, unloaded chunks and protected blocks. Water may still flow through the area. Selected sources cannot reform inside a running zone. Stop to restore renewal.
4. The standard rate is twelve buckets per tick. The lava energy cost is twelve times the water cost. A dry zone is rechecked after 30 seconds. Up to eight liquids share 1,000 buckets of space. On **Stock**, click the fluid to send first. **Export** pushes it into a tank or pipe. A Gauge Dropper can also draw from the selected tank.
5. Cycle **Rear port** to choose a private Entangloporter output. **Local JE** selects a separate power feed. The native workshop uses sixteen numbered channels instead of named public links. Breaking the pump clears both links and saves the settings, stock, upgrades and charge. A newly placed Digital Pump always starts stopped.

## Wireless power at the workbench

Supply a Quantum Entangloporter with JE and pick a private channel from 1 to 16. Place a **Quantum Energy Receiver** directly on an energy input and use the arrows to match that number. The six target slots show adjacent blocks. Click a direction to move the plate to another side. Energy Cubes have one output face, so pick an input instead. A plate accepts no cable.

| Receiver | Maximum JE/t | Upgrade |
| --- | ---: | --- |
| Basic | 4,000 | Advanced |
| Advanced | 16,000 | Elite |
| Elite | 64,000 | Ultimate |
| Ultimate | 256,000 | Final tier |

The plate delivers JE from its ingredients first. Full machines cannot drain a channel. A signal can gate delivery. Redstone settings and held JE survive pickup. The frequency stays private and must be selected again.

The **Quantum Chargepad** has a separate billion-JE local reserve. Cable it from behind or below. Switch to quantum mode and select a channel to leave the local reserve untouched. The owner sets the mode and signal rule. Visitors can stand on the edge to charge up to 256 million JE per player per tick across touching pads. Armor charges from head to feet, followed by offhand, selected hand, other hotbar slots, loose inventory and active Trinkets. Closed containers stay closed. Robits can use either kind of pad.

### Wireless Charging Station

Leave three blocks of height. Supply the base with a cable or put a charged item in **Feed**. Right-click any section. **Dock** charges a single item first. Select **Armor**, **Inventory** (including both hands) or **Trinkets** to charge your own equipment while away. All three start off. The owner's gear can be in another dimension, but the station must stay loaded.

The station holds 40 million JE. The dock and equipment together receive up to 100,000 JE per tick. Redstone pauses both transfers. Mining the mast returns the station with its power and switch settings. The two dock items drop separately. Empty some charge from the Ultimate Energy Cube if the cube and Robit together exceed the station's capacity.

### Wireless Transmission Station

Leave three clear blocks of height in one claim. Supply the base. Put a charged item into **Feed** or send JE by cable. Use **Load** or a hopper for cargo. Connect separate liquid and gas pipes to the base. Use a Thermodynamic Conductor to supply heat.

1. Use the **Connector** in air to cycle through Power, Items, Liquid, Chemical and Heat. Its icon changes with the mode.
2. Click any part of your transmitter, then click the input face on a machine in the same dimension. Link more machines with the same tool. Click the same input again to disconnect it. Sneak-use in air to forget the station while leaving its links intact.
3. Open the tower, select the resource and enter the amount to share across its receivers per tick. Press **Set** or Enter. **Max** uses the supplied limit. **Off** pauses this line. A new tower starts with every rate at zero.
4. The arrows show the linked faces. **Unlink** removes the displayed destination even if it is unavailable. A redstone signal pauses all five outputs.

| Line | Maximum per tick | Local storage |
| --- | ---: | ---: |
| Power | 10,000,000 JE | 400,000,000 JE |
| Items | 64 | One stack |
| Liquid | 10,000 mB | 10,000 mB |
| Chemical | 40,000 mB | 10,000 mB |
| Heat | 16,777,216 HU | 16,777,216 HU |

Each line can remember 16 faces. Receivers share the limit and take turns. A station checks at most four receivers on each active line per tick. Both endpoints must stay loaded and allow unattended transfers. A different block at a saved address receives nothing. Heat flows to a cooler boiler valve, evaporation valve or receiving Entangloporter. Keep radioactive gases on the dedicated waste route.

Breaking any section drops one tower with its JE, heat, both tanks and rate settings. Cargo and the battery drop separately. Link the new location again. Private links stay out of the item.

### Find a drain

Open the **Quantum Network Controller** or hold the **Quantum Network Tablet**. Craft either one alone to convert it into the other. The two screens remember the viewer's last frequency and tab during the session.

1. Blue marks indicate channels with a buffer or loaded connections. Pick one and allow two seconds for a sample.
2. Compare the input, buffer and output for JE, items, liquids or chemicals. Hover a reading for exact counts. Heat shows the current temperature only.
3. Read the device counts and shares. Each receiver tier, Chargepads, Digital Pumps and Entangloporters appear separately. The meter records only committed transactions while watched. Viewing does not load distant chunks.

### Move nuclear by-products

The **Radioactive Quantum Entangloporter** requires the uranium feature. Use a pair on one of 64 private gas links. The public option shares that number with everyone and clears the current selection. Each end accepts power from any face. Green faces on a sender accept nuclear waste, spent nuclear waste, polonium or plutonium. Blue faces on a receiver export gas. Use the six face buttons to close unused ports.

Each receiver accepts at most 10 mB/t across all senders. A transfer costs 100 JE/mB at each end. Fit up to eight Energy Upgrades to lower that end to 10 JE/mB and increase its buffer from one to ten million JE. Remove one with an empty hand while sneaking. An upgrade stays fitted if the smaller reserve would lose power. Redstone suspends gas transfer.

An endpoint keeps up to 64,000 mB of one gas. To break it, unlink it, switch to **Receive** and drain it into a compatible tank. The ordinary Entangloporter still lets players withdraw legacy radioactive gas. New radioactive gas must travel through dedicated ports.

## From ore to ingots

**Silver** uses the ore, raw silver, blocks, dust and ingots you already have. Start with three raw silver in an Enrichment Chamber to get four dust. A full chemical line yields ten crystals from the same three pieces. The Ore Refinery follows the same batch sizes, including 30 ingots for a raw silver block at tier five.

The same routes apply to iron, gold, copper, osmium, tin, silver, lead and uranium when their features are enabled. An ore block here is the block collected with Silk Touch. Raw metal is the item normally dropped by mining.

| Start with | Purification Chamber | Chemical Injection Chamber |
| --- | --- | --- |
| One ore block | 3 clumps for 200 mB of oxygen | 4 shards for 200 mB of hydrogen chloride |
| Raw metal | 1 raw makes 2 clumps for 200 mB of oxygen | 3 raw make 8 shards for 200 mB of hydrogen chloride |
| A block of nine raw metal | 18 clumps for 400 mB of oxygen | 24 shards for 400 mB of hydrogen chloride |

1. For a simple start, put an ore block into a **Purification Chamber** with 20 flint. Each flint supplies 10 mB of oxygen.
2. For four ingots instead, run the ore through a **Chemical Injection Chamber** first. Supply hydrogen chloride from a Chemical Infuser or add salt at 2 mB each. For 200 mB, insert a stack of 64 salt and then 36 more. The chamber keeps the partial balance.
3. Each shard needs its own purification job and 200 mB of oxygen to make one clump. An ore block on the four-ingot route needs 800 mB of oxygen in total.
4. Pass each clump through the **JUGANISM Crusher** for dirty dust, the **Enrichment Chamber** for clean dust and the **Energized Smelter** for an ingot. Work in parallel by upgrading those machines into factories.

### Supplying gas

Face the front of the **Electrolytic Separator (JUGANISM)**. Use a bucket or Mechanical Pipe at the front, back, top or bottom. Use a separate Pressurized Tube on each side. Set the arm touching the separator to pull.

| Inlet | Left outlet | Right outlet |
| --- | --- | --- |
| 2 mB water | 2 mB hydrogen | 1 mB oxygen |
| 10 mB brine with salt enabled | 1 mB sodium | 1 mB chlorine |

Send spare oxygen from the right outlet through a Pressurized Tube to [Station Life Support](spaceflight.md#doors-and-instruments). Keep its power connected. The vent takes oxygen first, then switches to water when the gas runs out. The separator needs room for both products.

The inlet holds 24,000 mB and each outlet holds 2,400 mB. **Keep** stops work if that product will not fit. **Excess** discards gas above 90% capacity. **Vent** discards everything on that side. Empty incompatible gas before changing liquids. A split always costs 400 JE, including with upgrades. Each Speed Upgrade doubles the maximum splits per tick. Energy Upgrades increase storage. Use a Chemical Tank for spare gas or feed the hydrogen to a Gas Burner.

### Heavy water and deuterium

With tin enabled, drain the Electric Pump and fit a Filter Upgrade. Over a water source the pump collects 10 mB of heavy water per cycle. A Separator spends 800 JE to convert 2 mB into 2 mB deuterium and 1 mB oxygen. The Rotary Condensentrator moves deuterium between gas and liquid one for one. There are 13 reversible pairs in JEI.

### Supplying an Injection Chamber

Set up a water Separator for hydrogen and a brine Separator for chlorine. Face the new **Chemical Infuser** and connect the hydrogen on your left and the chlorine on your right. Pull the product from the top, bottom, front or back with a Pressurized Tube. Each batch costs 200 JE.

| Left gas (mB) | Right gas (mB) | Product (mB) |
| --- | --- | --- |
| 1 hydrogen | 1 chlorine | 1 hydrogen chloride for injection |
| 1 oxygen | 2 sulfur dioxide | 2 sulfur trioxide |
| 1 sulfur trioxide | 1 water vapor | 1 sulfuric acid vapor |

Use the **Rotary Condensentrator** to turn water, brine, liquid lithium or sulfuric acid into vapor. Gas always connects on the left with a Pressurized Tube and liquid on the right with a Mechanical Pipe. Select **Reverse** to condense vapor. Change the pull settings on your pipes to match the new direction. Both tanks retain their contents. Conversion costs 50 JE per mB both ways.

Both machines have 10,000 mB per tank. Speed Upgrades double maximum batches per tick. Energy Upgrades increase storage. To run any of the 16 original Infuser jobs, including catalyst recipes, upgrade a new or saved Infuser to a **Bulk Chemical Infuser**.

### Five ingots from a Silk Touch ore

Start with one ore block. You need three new machines in front of the existing four-ingot line. Face the machines and move gas and slurry from left to right with **Pressurized Tubes**. Set the connection at each outlet to pull.

1. Feed ore to the **Chemical Dissolution Chamber** from above. Supply 200 mB of sulfuric acid vapor on the left. Collect 1,000 mB of dirty slurry on the right.
2. Connect the **Chemical Washer** to a water pipe at the top or back. For every mB of dirty slurry it uses 5 mB of water and 200 JE. Collect the same volume of clean slurry on the right.
3. Send clean slurry to the **Chemical Crystallizer**. Every 200 mB produces one crystal. Pull the five crystals out below.
4. Each crystal uses 200 mB of hydrogen chloride in the Injection Chamber to make one shard. Purify each shard, crush the clump, enrich the dirty dust and smelt the clean dust. Budget 1,000 mB each of hydrogen chloride and oxygen for the five shards.

Three raw metals in the Dissolution Chamber produce 2,000 mB of dirty slurry for 200 mB of acid gas. A raw storage block produces 6,000 mB for 400 mB of acid gas. That makes ten or thirty crystals respectively. Drain both tanks when changing metals. A blocked outlet waits without consuming a second batch.

### Choosing an infusion

The **Chemical Oxidizer** accepts a solid from above and sends gas out on the right. Sulfur dust supplies sulfur dioxide for acid production. Two Bio Fuel supply 10 units of Bio Infusion. Send those to a Metallurgic Infuser with a clay ball to make a slime ball. The 22 oxidation recipes appear in JEI when their materials are enabled. Upgrade either the new or original Oxidizer into the **Bulk Chemical Oxidizer** to run the older oxygen-fed recipes.

For manual batches, choose the solid feed before starting. One copper ingot plus redstone gives Infused Alloy. Three copper ingots plus tin dust give four bronze ingots. Dirt plus a mushroom gives mycelium, while dirt plus two Bio Fuel gives podzol. Once a lane starts, it keeps that recipe even if you change the feed or reload the world.

### Water, brine and lithium

Put the **Electric Pump** directly above a water source. Supply 100 JE/t for 19 ticks per bucket. Connect a Mechanical Pipe on top. Water sources stay in place. A lava source is consumed, subject to build permissions. A redstone signal pauses pumping.

Build a **Thermal Evaporation Plant** to get brine from water. Start with a solid 4 by 4 floor of Thermal Evaporation Blocks. Build two or more wall layers, up to 18 total layers including the base. Leave the 2 by 2 center empty from the floor to the sky. Use solid casing on the vertical edges. Put one outward-facing controller and at least one valve in the flat walls. Fill the other spaces with casing or Structural Glass.

- Open the controller to see any missing pieces, the temperature and the output rate. Above 300 K the tower consumes ten parts water to make one part brine. Each layer adds 256 buckets of feed capacity. The output holds ten buckets.
- In a cool biome replace up to four top corners with Advanced Solar Generators. Keep their panels clear. The local temperature model uses 300 K for plains. Sunlight warms the plant and rain halves the gain. A taller plant concentrates more fluid per tick at the same temperature.
- Feed a second plant with brine or drain the first one and change feeds. Apply redstone to pause and allow the leftover feed to drain. The controller carries both liquids when mined.
- Ten buckets of water make one bucket of brine, then 100 mB of liquid lithium. Vaporize it in the Rotary Condensentrator and send the gas to a Chemical Crystallizer for one Lithium Dust.

**Salt and small chemical batches.** A Rotary Condensentrator can turn liquid brine into brine vapor. Pipe that to a Chemical Crystallizer for one salt per 15 mB. A salt block stores nine salt. The Rotary machine also converts steam, superheated sodium, hydrofluoric acid, uranium oxide and uranium hexafluoride in both directions at 50 JE per mB. Condensed Steam and water are separate fluids.

For a small top-up, pick up plain Sulfur Dust and click the **Acid** gauge on the Chemical Dissolution Chamber. Right-click deposits one dust, left-click deposits as many whole doses as fit. Each adds 2 mB. For continuous processing, connect tubing.

### Heating after sunset

Place a **Fuelwood Heater** or **Resistive Heater** against an Evaporation Valve or connect them with Thermodynamic Conductors. Supply some liquid first. The idle heater waits for a working plant. The display shows kelvin, the rate of heat arriving at the plant and the remaining fuel or electrical draw. Redstone pauses the heater.

A Fuelwood Heater consumes one furnace fuel tick for 400 heat units and retains empty containers below. A Resistive Heater starts at 100 JE/t and converts 60% to heat. Change its draw in steps from 1 to 10,000 JE/t, up to 100,000. Its buffer holds 400 ticks of the selected draw. Reducing the limit leaves any surplus available to spend. Insert a charged Energy Tablet or connect a cable.

The local simulation checks delivery every five ticks. Each heater stores 100 heat units per kelvin. Each tower uses 100 per layer. The four conductor tiers use the supplied insulation coefficients of 10, 400, 8,000 and 100,000. Shorter runs and better insulation preserve more heat. Segments have no ticking block entity. A heater caches paths and rechecks chunk availability, permissions and valve state on delivery. A loop reaching two valves of the same tower delivers to that tower once per pass.

### Build a small steam line

Start with a **3 × 3 × 5 boiler** and a **5 × 5 × 6 turbine**. Heights include the floor and roof. The following table lists layers from the floor up. Keep every outer edge and corner solid casing. In the flat faces use matching casing, ports or Structural Glass.

| Layer | Thermoelectric Boiler | Industrial Turbine |
| --- | --- | --- |
| 1 | Solid Boiler Casing floor | Solid Turbine Casing floor |
| 2 | One Superheating Element in the center. Add a Boiler Valve for water. | Center a Turbine Rotor. Use two Turbine Blades on it. Add a Turbine Valve in the wall. |
| 3 | One Pressure Disperser above the element | Fit a second rotor and two more blades directly above the first. |
| 4 | Air in the center. Set a second valve to steam output with the Configurator. | Center a Rotational Complex. Fill all eight surrounding spaces with Pressure Dispersers. Add a second valve to the wall. |
| 5 | Close the roof. | Place an Electromagnetic Coil on the complex. Add a Turbine Vent in the wall. With tin enabled, add a Saturating Condenser beside the coil. |
| 6 | | Close the roof. |

Feed the boiler water through Mechanical Pipe. Bring heat from a Fuelwood or Resistive Heater to a Boiler Valve, directly or through conductors. Sneak-use the Configurator to set a separate Boiler Valve to steam output. A Pressurized Tube carries **steam** to either Turbine Valve. Connect the second valve to an Energy Cube with Universal Cable. Return condensed water from the vent to the boiler with Mechanical Pipe. Open a valve to inspect the assembly. Hover over a gauge for the exact volume or over the middle of the display for rates and capacity.

Boiling starts above 373.15 K. Each mB consumes 50 heat units and produces 1 mB of steam. Rotary water vapor is a separate material. Turbine throughput increases as the steam tank fills. Each vent handles up to 32,000 mB/t. Each coil serves four blades, up to 28 blades in total. At 28 effective blades the yield is 10 JE per mB. The smaller example carries fractional JE between ticks. A full battery pauses consumption. A condenser recovers up to 64,000 mB/t. Steam escapes when there is no condenser or no space for water.

For larger builds, keep the boiler at most 18 blocks per side. Use a single connected group of elements under a complete disperser layer. Turbines need odd width and depth from 5 to 17, with height from 5 to 18. Widen the shell for tall shafts and keep the coils connected above the complex. Sneak with an empty hand to remove a blade. Dismantling a frame closes all ports. One valve retains the tanks and JE. Refit that valve before starting a new line.

### Induction Matrix

Build a hollow box with **Induction Casing** on every edge and corner. Each side can be 3 to 18 blocks. Start with 4 by 3 by 3 so two interior blocks fit. Place a Cell and a Provider inside. Seal the walls with casing or Structural Glass and put two **Induction Ports** on flat faces. Use a Configurator to switch one port from green input to red output. Use an empty hand on a port to read total JE, capacity, rate or a build problem.

| Tier | Cell capacity in JE | Provider rate in JE/t |
| --- | ---: | ---: |
| Basic | 8,000,000,000 | 256,000 |
| Advanced | 64,000,000,000 | 2,048,000 |
| Elite | 512,000,000,000 | 16,384,000 |
| Ultimate | 4,000,000,000,000 | 131,072,000 |

Mix tiers freely. All providers contribute to one shared input limit and an equal, independent output limit. Additional ports give more connection points. Each cell retains its part of the charge when mined. Upgrading a cell combines the charge of the cells, tablets and cube in the grid. Use empty tablets and cubes when building casing or providers.

### Storage you can move

Put a Bin in a crafting grid with matching supplies. Each occupied ingredient slot contributes one item. Anything that will not fit stays in the grid. Craft just the Bin to withdraw a stack. The remainder stays in the original Bin. Craft just an encoded Configuration Card or Crafting Formula to clear its settings.

Use a **Personal Chest** or **Personal Barrel** in hand or place it in your base. The first user owns its 54 slots. The chest needs clearance above the lid. The barrel fits under a low ceiling. Mining either returns one packed item. Automation cannot move items through it. Empty it before crafting an Oxidizer.

For fluid storage, build a hollow **Dynamic Tank**. Each outside dimension can be 3 to 18 blocks. Use casing along the edges and casing, Structural Glass or Dynamic Valves on flat faces. Leave a gap between separate tanks. Keep the shell under one claim owner. Inspect a valve to check capacity or diagnose the structure.

The smallest cube holds 9,450 buckets of liquid or 432,000 buckets of gas. All valves expose the same store. Only the filled valve carries contents when mined. Reinstall it in the rebuilt tank. If you downsize, drain the excess before adding more. Empty valves stack.

### Wireless storage with QIO

Put an empty Personal Chest or Personal Barrel into the Drive Array recipe. Install a QIO Drive by shift-clicking it in the array screen. Set a dashboard to the same private frequency, F1 through F16. A friend's F1 is separate from yours. A frequency can span dimensions while its arrays are loaded. Moving out of range of your last loaded array takes it offline.

Each array has twelve bays. The back of the rack shows green for an empty drive, yellow for one in use and red when full. A basic drive holds 16,000 items and 128 distinct item types. Custom names and other item components distinguish types. Eject the drive to take its inventory with you. A filled drive is tied to its owner and save. Empty it before passing it on. Breaking the array drops the drives.

- Shift-click an inventory stack to store it. The dashboard accepts loose items and excludes nested inventory storage.
- Page through the results and hover over a stack to see the precise amount.
- Click a result to put a stack on the cursor. Right-click takes one. Shift-click sends as much as fits to your inventory.
- Mount an Importer or Exporter on a container. The side touching the container transfers up to 64 items every half second. Shift-click a sample to set the filter. Right-click to clear it. An importer accepts any eligible item without a filter. An exporter needs a sample. Start transfers after changing the sample or frequency. Redstone power pauses the bus.
- Attach an Exporter to a Logistical Transporter to supply several destinations from one filter. Choose **Round robin** for alternating deliveries. The pipe tier limits each shipment. Only items accepted at an accessible destination leave storage.
- Use the Redstone Adapter to signal when stock reaches or falls below a threshold. Copy a sample to count only one item. A disconnected adapter stays off.

**Choose a frequency.** Click the **F** number at the top to see all sixteen private frequencies. A percentage shows how full the loaded drives were when you opened the list. Two dashes mean no drives are online. Select a row to switch directly. Enter a name of up to 16 characters for the current frequency and press **Save**. Clear it and save to remove the label. Each player has their own names. Switching pauses Importers and Exporters, so check the filter before restarting. The three crafting grids keep their ingredients. Check the selected channel before using **To QIO** or **Refill**.

**Find stored items.** Search by name, item ID, tag (`#minecraft:logs`) or group (`@JugFactory`, `@JUGANISM` or `@minecraft iron`). Click the sort label to cycle through name, quantity, ID and mod. The arrow reverses the whole list, including other pages. The focus button lets you start typing as soon as either dashboard opens for the rest of this session.

**Take QIO with you.** Use a Portable QIO Dashboard in either hand. It remembers its frequency and needs no charge. Each person sees their own network. The array still has to be loaded.

**Expanding storage.** Empty the four ingredient drives first. The upgrade recipe refuses any that still hold items. A Hyper-Dense Drive holds 128,000 items of 256 types. A Time-Dilating Drive holds 1,048,000 items of 1,024 types. Follow the two pellet recipes below.

### Craft in QIO

The placed and portable dashboards each have three crafting grids. Put ingredients in grid **1**, switch to **2** for another component, then come back. Each grid remembers where you put the ingredients until you close the dashboard. Closing returns leftover ingredients from all three.

- **With JEI** open a crafting table recipe and press **+** to fill the selected grid. Shift-click **+** for a batch. The server checks the actual recipe against the current grid, your inventory and storage on the selected frequency. A missing ingredient leaves everything where it was.
- **Refill** replaces spent ingredients with exact matches from storage. Returned buckets stay in the grid. Refill starts off and turns off again if you retune the dashboard.
- **Shift-click the result** to craft up to a stack. It stops if you run out of space for a whole craft.
- **Take back** returns the current grid to your inventory. **To QIO** sends it to storage. Both leave any overflow visible in that grid. Shift-click one ingredient to take just that stack back.

### QIO Autocrafter

Place four **Ultimate Induction Providers** in the corners of the grid, a **Robit** in the center and four **Supermassive QIO Drives** on the edges. Use fresh parts. A drive with stock or a customized Robit stays safe.

1. Put two oak logs on a loaded Drive Array. Choose its frequency with your Portable QIO Dashboard. Right-click the Autocrafter with that dashboard, then open the machine with an empty hand.
2. Supply a cable or charged energy item. Search for **Wooden Pickaxe** and select it. The estimate includes assembling the intermediate planks and sticks. Press **Craft**. With just the logs on that frequency, you receive a pickaxe, three planks and two sticks.
3. Select **Diamond Pickaxe** next. Open **Missing** and hover the diamonds to see which item needs them. Pin a shopping list while checking other recipes. The queue waits for materials, space or power. Redstone pauses the machine.
4. A quantity means new items, from 1 to 4,096. Shift-click a recipe to set a stack. The machine makes whole batches and puts spare output and empty containers back into QIO. Select an order to cancel it, then use **Clear done** to free queue slots. Finish or cancel active work before linking another frequency.

Each machine holds 24 orders. The base buffer stores 10 million JE. Up to eight Energy Upgrades bring it to 100 million JE and reduce the cost from 400 to 40 JE/t. Setup takes 20 powered ticks. Each crafting or cutting operation costs another three ticks plus one per three occupied slots, rounded up.

Stock stays available to other dashboards until the machine completes its order. If another player action spends the ingredients, it checks the changed stock again. Cancelling keeps the materials and spends only the power already used. Breaking the machine keeps its charge and upgrades. It drops the private frequency and orders. Neither the machine nor a request keeps chunks loaded.

The catalog covers deterministic crafting and stonecutting with plain stacks. Supply processed parts yourself. Large or cyclic requests can reach the bounded search limit. Try ordering a smaller batch or crafting a missing intermediate first. Previews use current stock and do not reserve it.

### Travel between workshops

Stand nine Teleporter Frames around a Teleporter in an upright rectangle three blocks wide and four tall. The Teleporter goes in the middle of the bottom row. Leave the two spaces above it empty. Build a second gate in a loaded area, match the private frequencies and connect power. Check the coordinates and price before stepping in. A green portal appears when the gate is ready. Sneak to work inside the frame.

The nearest clear gate on your frequency in this dimension has priority. Each trip costs 1,000 JE plus 10 JE per block. Crossing dimensions adds 10,000 JE and accounts for dimension scale. The departure gate pays, so power both ends for a round trip. A charged Portable Teleporter lets you travel to a gate without a departure frame. Its two Energy Tablets contribute their charge during crafting.

### Quantum Portable Teleporter

Remove capacity modules from the ordinary Portable Teleporter before upgrading it. Keep the remote in your hand while you choose a destination. The upgrade holds 1 billion JE and accepts up to 5 million JE per charging transfer. The amber portion of the battery shows the fare. Green shows the charge left after a jump.

| Mode | Fare | How to travel |
| --- | ---: | --- |
| Gate | 10 million JE | Select one of your sixteen frequencies. A gold mark means a gate is loaded. Check finds the nearest clear gate, preferring the current world. |
| Coordinates | 500 million JE | Pick a dimension. Enter the position of your feet or use Surface for the highest safe ground. Here copies your current position. |
| Random | 250 million JE | Search up to eight places in this dimension, 1,000 to 8,000 blocks away. Wait eight seconds between searches. |

**Check** and **Search** are free. Read the actual arrival coordinates and choose **Jump** within ten seconds. A checked landing can be up to four blocks to the side and 32 blocks above or below the requested position. **Last** checks the previous frequency or coordinates again. Reusing coordinates from a random trip costs the coordinates fare. A failed jump spends nothing. Creative travel is free.

The server checks at most two terrain destinations at a time, releasing temporary tickets after cancellation, travel, timeout or expiry. The setting `juganism.quantum_travel` accepts `all`, `gates` or `off`. The comma-separated dimension list `juganism.quantum_coordinates` permits coordinate and random travel in the Overworld, Nether and End by default. Both ends must be listed. Private gates can reach other worlds. `juganism.quantum_blocked` excludes pocket rooms and the Planarium from all three modes by default. Bring a sealed suit and two minutes of air for a vacuum destination.

### Quantum Entangloporter

Choose a private frequency on two Entangloporters. Leave the source on **Receive**, then select an output direction on the other block for each resource you want to send. For example, feed items and power into a block in the Nether. On its partner, choose **Down** for items with a barrel below it and **East** for energy with a cube on that side. **Off** closes that resource at that endpoint. A frequency on a Teleporter or QIO Dashboard is independent of an Entangloporter with the same number.

Each frequency holds one item stack, 256 million JE, 256,000 mB of liquid and 8,192,000 mB of chemicals. Heat shares the frequency too. A full buffer pauses intake for that resource. Disconnecting a block leaves its contents on the frequency. Reconnect on the original owner's channel to recover them. Transfers work between loaded areas without keeping chunks open.

### Surveying a mine

Place a **Seismic Vibrator** with a clear block above it. Feed the base 50 JE per tick. Use the base to check the signal in that chunk. Stand over the column you want to inspect in the same chunk and use a charged **Seismic Reader**. Each 250 JE scan pays for one snapshot. Page through the layers or choose Ores to narrow it down. Walking to a different column takes another scan. The reader holds 12,000 JE.

### Robit

Use a **Robit** on a powered Chargepad. The pad becomes its home. Open the robot to use its 27 cargo slots, crafting table and anvil. Only its owner can change its settings. Follow and Pickup can run separately. Robit respects pickup delays, ownership and claim access. Each successful pickup costs 10 JE. **Home** needs a loaded, accessible pad with room to park. Robit will try to return there when it runs out of charge.

Use the **Smelt** input on the left of the arrow for ordinary furnace materials. Each item takes ten seconds and 10,000 JE. The output goes on the right. No power or a full output pauses the job. A different input resets progress. Shift-clicking from your inventory still puts items into cargo. Robit never spends items it picked up automatically.

To carry it, empty the cargo and both smelting slots and sneak-use it with an empty hand. The packed robot keeps its name, finish and remaining JE. To use it in a Digital Miner recipe, sneak-use it on an Energy Cube with room for that charge first.

#### Paint Robit

Open your robot and choose **Paint**. Point at a finish to preview it. Click to equip it and select **Back** to return to the cargo. Only the owner can repaint a robot. Paint changes neither its power nor its cargo. There are 13 finishes including the original shell.

To unlock the winged Allay Costume, let an Allay deliver an item to you. The owner needs the vanilla delivery advancement to equip the costume or deploy a packed robot wearing it. Choose a different finish before lending a robot to someone who has yet to earn that advancement.

### Digital Miner

1. Stand in front of the middle of a clear three-by-three space, two blocks tall. Place one miner at the bottom center. Each part reaches the same inventory.
2. Supply JE through a cable or insert a charged tablet. Pick a radius from 1 to 32 and an inclusive range of Y levels. The default radius of 10 covers 21 by 21 columns below the machine.
3. To select one ore, pick up its block in your inventory and click **Set filter**. You keep the sample. Click with an empty cursor to clear the filter. Silk Touch recovers the block for 12 times the normal cost.
4. Choose **Start**. A standard ore takes 80 ticks at 1,000 JE per tick. The miner leaves rock in its place. **Pause** keeps paid work. Resetting or changing the settings discards it. Empty the output slots to resume a blocked delivery.

The miner scans at most 96 positions per tick, skips unloaded columns and stops after one pass. Hover over Skipped for the two counts. Load any missed area before starting another pass. Both the initial selection and final delivery check the owner's permissions. If someone replaces the ore while the miner is working, the new block stays in place and the old drop is discarded.

### Quantum Digital Miner and Companion

Start with the [Digital Miner](#digital-miner). Stop it, empty **both hands** and sneak-use any part of the shell to carry it. This preserves the owner, JE, upgrades, output, battery and settings. Only its owner can place it. Normal breaking still releases the contents separately. Packing starts a fresh search on placement.

Use the packed miner in the center of the **Quantum Digital Miner** recipe. Place a QIO Importer, Teleportation Core and QIO Exporter in the top row, a Quantum Entangloporter at each side of the miner, then an empty Ultimate Induction Cell between two Ultimate Circuits in the bottom row. The quantum recipe requires lead and lithium. Drain any secondary power components before crafting.

1. Reserve a 3 by 3 footprint two blocks high. Supply JE under the center, through either lower side socket, or via the battery slot. The base buffer holds 200,000 JE.
2. A new machine starts with no filters. Click **Ores / item** with an empty cursor to select all ores. Holding a block here replaces the list with that block. Use **Configure → Filters** for multiple rules. Select a hotbar sample and choose exact, namespace or one of its tags. Add up to six rules. **Exclude** reverses the selection. An empty list never digs.
3. In **Survey**, choose a square radius from 0 to 128 and set both Y limits. The defaults are radius 10, Y 0 to 60. **Scan** counts matches in accessible, loaded terrain without touching the machine or its output. Estimates exclude time spent scanning, waiting for chunks, refilling and exporting. They are approximate because final permission, tool and loot checks happen during mining.
4. Choose **Push** while the miner is stopped and reset. Choose **Start** to dig. Pause preserves progress. Reset discards the paid fraction of the current block. **Pull** replaces your draft with the machine settings. If they changed since your last pull, push a second time within five seconds to overwrite.
5. To backfill holes, select a plain solid block on the hotbar and click **Fill**. Select it again to leave air. Feed blocks above the top center. A Stone Generator Upgrade supplies stone or cobblestone at no cost. Take output from the upper rear. In **Links** choose local or private Quantum power. The independent import and export controls also offer QIO. Enable the appropriate directions. One stack can travel each way per half second. Rejected output stays inside.

**Search without a sample.** Try `diamond ore`, `#minecraft:iron_ores` or `@minecraft` in **Search**. Press Enter for the first match or **+** beside another. The results use local block names, item IDs, item tags and mod names. **Refinery** adds a single rule for all 28 refinery inputs. Turn on Silk Touch to deliver ores. In **Survey**, type a radius or Y value and press Enter to submit each field.

**Fill by rule.** For example, put diamond ore before **Ores**. Select andesite and click **F** on the diamond rule. Set the default **Fill** to cobblestone. Now diamond holes get andesite and other ores get cobblestone. Click a rule name to move it to the front. Pick an empty hotbar slot for air. Repeat the same **F** choice to inherit the default. Exclude uses only the default. Remove old supplies before switching the block for a slot. A missing supply highlights the corresponding slot in orange. The miner keeps the target in place and waits without spending more JE.

**Library** holds twelve private named filter lists across your Quantum Miners. **Save list** remembers rules, Include or Exclude, and all backfill choices. **Use** replaces those fields in the draft, preserving the radius, depths, Silk Touch and links. Confirm replacement or deletion within five seconds. No saved list carries items or gives access to another player's machine.

The base rate is two blocks per second at 4,000 JE/t. Eight Speed Upgrades allow one block per tick. Energy Upgrades lower the rate of JE consumption and raise capacity. Silk Touch multiplies the cost by 12. Wider and taller zones also raise it. The machine waits if its buffer cannot cover a single tick. Pause and reset before changing upgrades and drain excess JE before removing Energy Upgrades.

**Digital Miner Companion** works with either model. Sneak-use a placed miner to link it, then use the Companion in air to open its screen. Sneak-use a block to add it to the draft. A standard miner accepts one ore rule. Save and Load keep one spare draft on each device. A linked device alone grants no permissions. Only the owner can reach a loaded machine, including across dimensions. The Companion never loads a chunk.

After a Quantum zone finishes, charge the Companion at an Energy Cube. Each jump costs **80 million JE**. A full charge pays for three. Choose **Relocate** and confirm the destination within five seconds. **Next zone** checks nearby unvisited centers, with a 256-entry travel history. **In front of me** targets four blocks ahead at foot level in the same dimension. The miner fills air gaps in a 5 by 5 floor, keeps its inventory and starts a fresh search. Make room first. Fluids, block entities, occupied spaces and protected land stop a move without charging.

For server performance, both Quantum searches check at most 512 positions per tick apiece. The preview checks at most 16 matching targets per tick. The **Scan** preview waits at missing chunks. While actually mining, an Anchor can hold the home chunk and request one missing chunk at a time while the owner is in the dimension. Each owner gets one such search within the four-ticket allowance. The server shares 32 workshop tickets. At most two distant searches can run by default. Set `juganism.survey_tickets` from 0 to 4. Zero disables distant requests. New anchored digs finish each chunk in turn. Older digs keep their saved order. Pause releases the tickets.

The front panel shows an amber warning and the cause when the miner needs help. Check access, redstone, filters, output space, power and backfill first. For an unavailable area, visit the missing chunk or check the Anchor limits. Quantum filters target solid blocks with normal item drops and skip inventories, machine shells and fluids. The handheld uses the supplied animated layers in hand and a dedicated 16-pixel status gauge in the inventory.

### Fission power and drive upgrades

Start with the **Fission Reactor Casing** handbook page. The smallest frame is three by three blocks and four blocks tall. Keep the edges solid casing. Flat surfaces also accept Structural Glass, Reactor Ports or a Logic Adapter. In the middle, put one Fission Fuel Assembly directly on the floor and cap it with the JUGANISM Control Rod Assembly. Close the roof. Keep the frame in loaded chunks under the same land owner.

1. Add four ports. Sneak-use each to cycle its role or use the Port button in the panel. The selected gauge has a green mark.
2. Feed **Fuel** and **Water** separately. The Isotopic Centrifuge makes the fuel. Give it two blocks of height and JE. Look up Fissile Fuel in the recipe viewer for the full chain.
3. Pipe **Steam** to an Industrial Turbine valve. Vents can send recovered water back. Send **Waste** to a barrel or to the processing line below. Output ports eject through the outside face.
4. Open any port. Press **Start**. The minus and plus buttons set a limit in mB of fuel per tick. Each assembly allows one more batch per tick, up to 64. Each game batch spends 1 mB of fuel and 1,000 mB of water and delivers 1,000 mB of steam and 1 mB of waste.

Missing supplies, a full output or a powered Logic Adapter in its default mode pauses production. Use the adapter empty-handed to see its mode and live signal. Choose a control or monitor directly, or sneak-use the adapter to cycle through them. A missing reading shows two dashes. A low signal shows zero. **Activation** requires a signal and a manual start. **Disabled** ignores power. **Insufficient fuel** and **Critical waste** are monitors. They emit strength 15 on the outside face only. Critical waste begins at 90% full. There is no meltdown or environmental damage in this implementation. Frames can grow to 18 blocks per side. Start every assembly column at the floor and cap it once. Leave the remaining interior empty. Stop before dismantling. One port keeps the contents in its drop. Move that one into the next frame and start it by hand. A second filled port prevents assembly.

**Pellets for QIO.** Each of the two columns accepts Nuclear Waste. The Centrifuge uses JE. The Solar Neutron Activator works outdoors by day without a power cable. Feed 1,000 mB of either Plutonium or Polonium to the Pressurized Reaction Chamber with one Fluorite Dust and 1,000 mB of water. Each batch takes 100 ticks at 5 JE/t before upgrades. Leave room for one matching pellet and 1,000 mB of Spent Nuclear Waste. A Radioactive Waste Barrel stores up to 512,000 mB of one kind. It keeps raw waste and clears Spent Nuclear Waste at 1 mB per minute of loaded play.

**Sodium loop.** Stop the reactor. Drain both coolant tanks completely, then use **Coolant** at a port to switch from water to sodium. Feed gaseous sodium from an Electrolytic Separator. Each 1 mB of fuel converts 10,000 mB of sodium to hot sodium and produces 1 mB of waste. Run a Pressurized Tube from the hot outlet to a Boiler Valve. Use the Configurator twice on a fresh valve for hot input and three times on a separate one for sodium return. Run the return tube to the reactor. Keep the boiler's water and steam lines separate. A full return tank pauses heat transfer until there is room.

**Fuel recovery.** Put a Plutonium Pellet in a Chemical Injection Chamber with 200 mB of hydrogen chloride. It yields four Reprocessed Fissile Fragments. Run them through a Chemical Oxidizer for 2,000 mB of Fissile Fuel apiece.

### From Polonium to antimatter

The **Supercritical Phase Shifter** (SPS) is seven blocks across. Use this pattern on **all six faces**, including the floor and roof. The dots stay open outside. Use SPS Casing for `#` and Structural Glass, more casing or an SPS Port for `G`. The faces share edges. Gather 60 rim casings and 126 panels, including the ports.

```text
..###..
.#GGG#.
#GGGGG#
#GGGGG#
#GGGGG#
.#GGG#.
..###..
```

- Put three ports in the panels. Before closing up, attach a **Supercharged Coil** to the inside face of one port. Point it into the chamber. Leave the rest of the interior clear.
- Feed the coil port JE from outside. A cable works. For a visible link, aim a powered **Laser** straight at the port across air within 16 blocks. Each link moves up to 10,000 JE per tick. Redstone pauses it.
- Feed Polonium gas from the Solar Neutron Activator into a second port. Sneak-use the third port to switch it to **Output**. Connect a Pressurized Tube. Open a port to check the chamber and see progress.
- Every 1,000 mB of Polonium and 1 billion JE make **1 mB of antimatter**. Work pauses without losing the paid fraction. The chamber holds up to 2,000 mB in and 1,000 mB out.

**More storage.** Crystallize 1,000 mB of antimatter for a pellet. Surround it with four empty Time-Dilating Drives on the sides and four Polonium Pellets in the corners. The Supermassive Drive holds 16 billion items across 8,192 types. A Chemical Oxidizer can turn an unused pellet back into gas.

**Small batches.** Pipe antimatter to the left of the **Antiprotonic Nucleosynthesizer**. Load a plain item on top and collect the result underneath. For example, one coal and 4 mB make a diamond after 1,000 powered ticks at 100,000 JE per tick before upgrades. Leave space for the result. The machine refuses modified items, including packed containers and named equipment.

### Fusion power

Separate Heavy Water for Deuterium. Feed gaseous Lithium into a Solar Neutron Activator in daylight for Tritium. One mB of each makes two mB of D-T Fuel in a Chemical Infuser. Skip premixing if you have two gas lines. Both gases can also make a round trip through a Rotary Condensentrator for liquid storage.

Build within one land claim. Repeat this pattern on **all six faces** of a 5 × 5 × 5 cube, keeping the central 3 × 3 × 3 clear.

```text
..F..
.F+F.
F+++F
.F+F.
..F..
```

- **F** marks a Fusion Reactor Frame. The diamond tips are shared, so bring 36 frames. The dots fall outside the reactor.
- **+** marks any panel. Put the Fusion Reactor Controller in the center of the roof and a Laser Focus Matrix facing clear space. Fit two Fusion Reactor Ports. Use Reactor Glass or more frames for the remaining 26 spaces.
- Shift-use a port with an empty hand to switch it to output. Connect the outside face to a cable or a steam line. Use the other port for fuel and optional water. For redstone control replace one glass panel with a Fusion Reactor Logic Adapter. A signal pauses fuel use by default. With an empty hand, open the adapter to choose Activation, Disabled, Insufficient fuel or Ready for ignition. Sneak-use still cycles through the choices. The two monitors emit strength 15 outward. Ignition readiness checks the starter, laser charge, fuel and output space.

Infuse four Gold Dust with 10 units of carbon to make one Hohlraum. Use it on a port or the controller. Aim a powered Laser directly at the matrix through open air within 16 blocks. At 10,000 JE/t the first million JE takes five seconds. Open the controller and press **Start**. The starter stays primed after the first successful burn.

Begin at 2 mB/t for 1 million JE/t. Use **+** or **-** to adjust by pairs up to 98 mB/t. Each mB adds 500,000 JE and can turn up to 500 mB of water into steam. The reactor spends premixed fuel first and can draw the remaining pairs from separate tanks. When the billion-JE buffer has no room for another pair, fuel stays put. A full steam tank leaves the water in place and direct power continues.

This port uses a one-time ignition charge and fixed yields. It has no heat ramp, meltdown or radiation mechanic. Breaking the controller packs its contents. Rebuild the shell and start it again to resume.

### Moving blocks with a Cardboard Box

Craft four sawdust in a square. Shift-use the box on a closed single chest, barrel or ordinary solid building block. Mine the wrapped block, place the parcel and shift-use it with an empty hand. The box comes back. A normal click tells you what is inside.

You need permission at both locations. Empty out shulker boxes, bundles and other nested storage first. Locked containers, double chests, containers in use, unopened loot and machinery stay in place.

### Equipment for field work

Split water in the Electrolytic Separator. Reserve oxygen for a **Scuba Tank** and hydrogen for a **Jetpack**. Use each item on the corresponding tank. For a portable refill, hold the equipment in your off hand and use a matching Gas Cylinder. A full pack holds 24,000 mB. The scuba set needs both pieces and supplies 20 minutes of continuous underwater breathing. The Jetpack pays 1 mB for each tick of thrust.

Hold the Jetpack and shift-use in air to switch between **Normal**, **Hover**, **Vector** and **Off**. Equip it on your chest and hold jump to rise. Hover maintains altitude until you sneak to descend or run out of fuel. Vector follows your aim.

**Free Runners** step up a full block even when empty. Charge older pairs at an Energy Cube before relying on them for a landing. Each heart of fall damage prevented costs 100 JE. Newly crafted pairs retain both tablets' charge. Any surplus above the 64,000 JE recharge limit lasts until spent.

Upgrade the boots or pack with diamond dust, bronze and a steel block. The armored versions keep the previous name, enchantments, charge or fuel, flight mode and proportion of durability used. A partially worn item rounds up to the next damage point. The existing scuba and runner item IDs stay valid.

### Atomic Disassembler and Meka-Tool

The **Atomic Disassembler** holds 1 million JE. Shift-use it in air to select Normal (200 JE), Slow (80 JE), Fast (1,280 JE) or Off. Instant breaks cost half. Charge it before mining.

The **Meka-Tool** upgrade takes an Atomic Disassembler, a Configurator, an empty Basic Induction Cell, two Ultimate Control Circuits, two HDPE Sheets and two Polonium Pellets. It keeps the Disassembler's charge. The starting speed is 4. Each Excavation Escalation Unit doubles it up to 128. The price is ten times speed, or a hundred times speed with Silk Touch.

To keep your modules installed and work on a smaller area, place the tool in an idle **Modification Station**. Empty your cursor. Click **Blast** or **Farm** to cycle from the fitted maximum through **Off** and the smaller squares. These controls are independent, cost no JE and stay on the tool. Removing units reduces the available range. Unconfigured tools use their full installed range.

| Meka-Tool unit | How to use it |
| --- | --- |
| Vein Mining | Follow connected ore of the same kind. Each of four levels allows eight blocks including the first. Sneak to mine one. |
| Blasting | Mine a flat area of matching terrain from 3 × 3 to 9 × 9. Sneak for a single block. Each block needs charge and building permission. |
| Farming | Till a patch from 3 × 3 to 9 × 9, sneak to make paths or strip a log. Each change costs 10 JE. |
| Shearing | Use on a woolly sheep for 10 JE. |
| Attack Amplification | Five levels add 4, 8, 16, 24 or 32 damage at 500 JE per point of bonus damage. |
| Teleportation | Sneak and use while aiming at a clear landing up to 100 blocks away. The cost is 100 JE times the squared distance. A seven-block trip costs 4,900 JE. |

### MekaSuit and Modification Station

Build each piece from fresh netherite armor, an empty Basic Induction Cell, an Ultimate Control Circuit, HDPE and Polonium Pellets. Each piece and the tool hold 16 million JE before upgrades. Use a Chargepad to recharge them.

A full charged suit absorbs ordinary hits for 100,000 JE per point. The helmet and boots each cover 15%, the chest 40% and the pants 30%. Each piece can pay only its share. Falls use boot charge at 50 JE per point. Damage that bypasses armor still gets through.

Make two Module Bases from four tin ingots, four bronze nuggets and an HDPE Sheet. Use each base to craft a unit. Power the **Modification Station**, then shift-click the equipment and unit into their slots. Each **+** fits one. Each **-** recovers one. Allow ten ticks and 4,000 JE. Insert a unit to open its page or use the page arrows to browse. To remove a different unit, clear the unit slot first. Hover over a disabled button to see why.

| Equipment | Units |
| --- | --- |
| Any piece or tool | Energy doubles capacity up to eight times. Spend excess charge before reducing capacity. |
| Meka-Tool | Up to five Excavation units. Choose one Silk Touch or up to three Fortune units. |
| Helmet | Night vision costs 500 JE per tick. Breathing restores four air for 1,000 JE underwater. Each of up to eight Solar Recharging Units adds 500 JE per tick in open daylight or 100 in rain. |
| Bodyarmor | Charge Distribution shares up to 50,000 JE with other equipment every five ticks. |
| Boots | Each of up to four Hydraulic Propulsion units adds half a block of step height and 25% jump strength. Pay 1,000 JE per unit on takeoff. Sneak for normal movement. |
| Pants | Up to four Locomotive Boosting units add 5%, 10%, 25% or 50% of base speed while sprinting. Moving costs 50, 100, 250 or 500 JE/t respectively. Up to four Magnetic Attraction units pull nearby items into reach. Sneak to pause. Each of up to eight Geothermal Generator Units reduces fire damage by 10% and adds 2,000 JE/t while burning or 10,000 JE/t in lava. These rates do not stack with each other. |

**Working in water and on ice.** Fit a Gyroscopic Stabilization Unit in the pants to remove the airborne mining penalty. Underwater, Aqua Affinity still helps. Each of the first three Hydrostatic Repulsor Units removes a third of the water resistance. A fourth boosts active swimming for 500 JE per tick. Each Motorized Servo Unit adds 15 percentage points to sneaking speed, up to five units.

Fit up to three Soul Surfer Units in the boots to gain Soul Speed and better footing. Use one or two Frost Walker Units for a temporary path over open, still water where you have building rights. Magnetic Attraction also fits the boots. If both boots and pants have magnets, the stronger charged set pulls, with boots winning ties.

**Hands-free meals.** Craft a Nutritional Injection Unit with an empty Canteen. Fit it in the helmet and fill the helmet in the right slot of a Nutritional Liquifier. It holds 128,000 mB of paste. Each hunger point takes one 50 mB serving and 20,000 JE. Removing the unit pauses meals and keeps the paste in the helmet.

**Flight.** Install a Jetpack Unit or a Gravitational Modulating Unit in Bodyarmor. The lift systems share a control, so remove one before installing the other. An Elytra Unit can accompany either.

| Unit | Controls and fuel |
| --- | --- |
| Jetpack | Use the armor on a hydrogen tank. Shift-use in air to select Normal, Hover, Vector or Off. Each of four levels increases thrust. Hold jump to ascend. Hover holds altitude and sneak descends. Each tick of thrust takes 1 mB. |
| Gravitational Modulating | Double-tap jump to start or stop flight. Each tick of flight uses 1,000 JE. Standing ready costs nothing. |
| Elytra | Start with an unused HDPE Reinforced Elytra. Jump in a fall with at least 32,000 JE to open the wings. Each full second costs 32,000 JE. Sneaking and fueled Hover mode fold the wings. |

### Meka weapons and Magnetizer

The three weapons use an empty Basic Induction Cell and two Plutonium Pellets. Use unmodified parts in the recipes. Charge a finished weapon on a Chargepad or carry a Magnetizer. Each weapon takes up to 350,000 JE per transfer and holds 16 million JE before Energy Units. Use the Modification Station to change units, including Color Modulation.

| Equipment | How to use it |
| --- | --- |
| Meka-Bow | Hold use and release after 20 ticks for a full shot. Arrows in the offhand take priority. The bow keeps tipped and spectral effects. |
| Meka-Tana | An empty blade has eight base damage. Charged strikes use the attack cooldown. Sweeping catches nearby visible hostile mobs on a grounded hit, with 12 ticks between sweeps. With Teleport installed, sneak-use a clear ledge within 100 blocks. Pay 500 JE times distance squared. |
| Meka-Gun | Hold use in the main hand. A pulse reaches up to 20 blocks every five ticks. Walls stop it. Each pulse adds five heat up to 100. After a second at rest the gun sheds five heat each second, including in storage. Each Laser Dissipation Unit on the target's suit deflects 25%. |
| Wireless Charger (Magnetizer) | Put JE into a Quantum Entangloporter. Use the charger to pick that private frequency, then switch on. Sneak-use toggles it. Only the frequency number travels with the item. It draws from the current carrier's own network. It can accept Color Modulation. |

The Magnetizer charges hands, armor, inventory and active accessories at up to 2,500,000 JE per tick across all carried copies. The network pays only the amount accepted by the gear. A full inventory is checked again after five ticks. The screen shows energy on the selected frequency and the last transfer. Looking up a frequency never loads a chunk or creates a network.

A powered attack starts at 625,000 JE and 32 damage. Fit up to four Advanced Attack Amplification Units for 16 extra damage each against mobs. Two, three and four units multiply the total energy bill by two, three and four respectively. Weapons cannot hurt other players, even when the world enables PvP. Looting supports five levels for a flat 125,000 extra JE per attack. Sweeping adds 125,000 JE per strike.

Energy Arrows cost an extra 625,000 JE, use no ammunition and vanish after five seconds. Auto Fire shoots on full draw. Each Draw Speed Unit saves five ticks down to five ticks. Gravity Dampener keeps fully drawn shots level. Each of these last three upgrades adds 125,000 JE per unit. Arrow Velocity trades no extra energy for a 25% faster shot with the same intended damage. The supplied files include its icon and recipe without an active effect. The importer also repairs a short row in the supplied fiberglass limb grid, keeping the diagonal of string and glass.

### Refined ingots

In an **Osmium Compressor**, put osmium on the left. An ingot pays for one job and a block pays for nine. Supply glowstone dust or refined obsidian dust as input. You can store the refined ingots in blocks of nine or split an ingot into nine nuggets. Crushing returns the dust and consumes the refined ingot.

### Player combat

Player weapons are PvE only in every dimension. The rule applies inside and outside claims and even when the world enables PvP. It covers direct attacks, the attacker behind projectiles and explosions, harmful effects with a player source, and attacks by tamed animals. An incoming Meka beam stops at another player without hitting them. Player-fired arrows pass through. A mace strike on a mob and a player breaking an End Crystal both leave nearby players in place. Deflecting a projectile transfers responsibility to the deflector, even if they disconnect before impact. Lightning called by another player cannot strike you directly. If a thrower disconnects before a lingering potion lands, its cloud still blocks harmful effects on other players. Helpful effects such as Regeneration still work.

This protects against attacks attributed to a player. Normal mob combat, falls and other world hazards still apply. Placing a hazard in the world can leave no attacker for the game to identify.

## Making plastic and power

1. Crush crops into Bio Fuel. Split water in a Separator and keep both gases.
2. Face the **Pressurized Reaction Chamber**. Supply two Bio Fuel from above, 100 mB of hydrogen on your left and 10 mB of water from the back. Collect one Substrate underneath and 100 mB of Ethylene gas on your right. Both outputs need room.
3. For power, feed the gas to a **Gas Burner**. For plastic, condense it in a **Rotary Condensentrator**. The gas enters on your left. Collect Liquid Ethene on your right.
4. Feed one Substrate, 50 mB of Liquid Ethene and 10 mB of oxygen into a Reaction Chamber. The unmodified machine needs 1,005 JE/t for 60 ticks per HDPE Pellet. Enrich three pellets to make a sheet. Four pellets in a square make a rod. Two rods stacked make a stick.

If you need more Substrate, react one with 200 mB of water and 100 mB of Ethylene gas for eight. Collect the hydrogen before switching to another gas. To recover hydrogen from spare wood, run eight Sawdust with 25 mB each of oxygen and water. JEI lists all twelve jobs, including the coal recipes when sulfur is enabled.

### Reinforce your Elytra

Enrich fifteen HDPE Pellets in batches of three to make five Sheets. In a crafting table, put two Atomic Alloys in the upper corners and your Elytra in the middle. Put a Sheet in every other slot except the bottom center. The new pair has 648 durability. Upgrading preserves the name, enchantments, anvil history and fraction of wear. Repair it with HDPE Sheets at an anvil. Grounded wings stay grounded until repaired.

### Workshop utilities

- The **Nutritional Liquifier** takes food from above. It uses 200 JE/t for 100 ticks and makes 50 mB of paste per hunger point. Bread gives 250 mB. Collect bottles and bowls below. Special food effects stay behind. Fill a **Canteen** in the machine or pump paste out the back. One Canteen holds 64 buckets. Drinking spends only the paste needed to refill hunger.
- For a pond, enclose its sides and install a **Fluidic Plenisher** above the intended surface. Deliver water or lava from above or behind. The machine spends one bucket and 2,000 JE per source. It checks downward and outward, pauses on redstone and checks permission again before placing a source. Use **Rescan** when the enclosure changes or nearby chunks load. An open water inlet on another claim grants no building access.
- Put an **Industrial Alarm** on a floor, wall or ceiling. A redstone signal lights the amber lens and sounds the alarm every 30 ticks. Cut power to silence it. The alarm needs no JE.

## HDPE construction and field gear

Look up **HDPE** in JEI for the 18-color palette. The earlier oil-based plastic blocks keep their IDs and recipes. The two lines use different materials.

| To make | Start here |
| --- | --- |
| Solid or clear blocks | Use four HDPE Sheets around dye for four blocks. Use all eight spaces for eight clear blocks. Both finishes have stairs, slabs and a recipe to join two slabs. |
| Fences and gates | Make three fences from four blocks and two HDPE Rods. Swap the ingredients to make one gate. Posts connect diagonally. |
| Light | Craft three matching blocks with glowstone dust for glowing blocks that also cut into stairs and slabs. Glow Panels fit all six faces and drop when the support goes away. |
| Reinforced blocks | Wrap four blocks around Osmium Dust for blast-resistant construction. |
| Travel lanes | Enrich ordinary HDPE blocks into Slick HDPE or surround a slimeball with four blocks. Put three slick blocks between two rows of sand for three road sections. |

A road adds speed in the direction you are already moving. It multiplies horizontal speed by 1.6 up to 0.8 blocks per tick, about 16 blocks per second. It leaves faster travel, jumps, crouching and stationary players alone.

Use the Painting Machine to change any of the 15 forms to one of the other 17 colors. This is how to get **Aqua** and **Dark Red**. The Pigment Extractor can reclaim pigment from the 216 supplied inputs. The Transmutation Tablet learns each building finish from its own sample. Color changes preserve the value of a shape.

**Lift Balloons** take string, leather and dye. Repaint one with 256 mB of pigment. Use to let go or sneak-use to tie a balloon to a supported surface or gently lift an animal. Leave room above it. Tying respects building permissions and pet ownership. Removing the support releases the balloon. A hit pops it. Loose balloons expire after 90 seconds of flight or on hitting a ceiling.

**Walkie-Talkies** start switched off. Use one to select a channel from 1 through 9 and press Enter or Send to transmit. You can also hold it and use `/radio say Meet at the solar tower`. Sneak-use toggles power. The dial stays with the item. A powered receiver works anywhere in the main inventory or off hand, across dimensions. Carrying two radios on the same channel delivers each message once. Each channel is open to everyone tuned in. Messages follow server filtering and chat visibility. Each transmission checks carried radios once, with no inventory polling between messages. Voice remains deferred.

**Obsidian TNT** is a separate, waterloggable block. In open ground it uses the supplied 100-tick fuse and power 12 with Minecraft's own primed entity. The game rule for TNT, protected towns, spatial reservations and claims restrict ignition. Hand use, a burning projectile, a redstone signal, dispensers and blast chains all check protection. A piston cannot move the charge.

## Dyes and finishes

1. Put a cornflower into a **Pigment Extractor** for 768 mB of blue pigment. One red dye supplies 256 mB of red. Extract one color at a time and use separate tanks.
2. Pipe the two colors into opposite sides of the **Pigment Mixer**. Each mB of red combines with one mB of blue for two mB of purple. Pull from above or below.
3. Supply the **Painting Machine** with purple pigment on the left. Feed a banner from above. Its patterns and name survive the change of base color. The output must match those details before the machine stacks banners.
4. For ordinary dye, make three Dye Base from two Sawdust and a clay ball. Each one takes 256 mB. Check JEI for the other materials and quantities.

## Other power sources

| Generator | Input | Behavior |
| --- | --- | --- |
| Heat | Furnace fuel, nearby lava, Nether heat | 200 JE/t from fuel, plus 30 per adjacent lava face and 100 in the Nether |
| Bio | Crush crops into Bio Fuel or supply bioethanol, biogas or clean biogas | A pellet supplies 350 JE/t for 200 ticks. A block supplies nine pellets' worth. |
| Gas Burner | Hydrogen, ethylene or methane | Per mB, hydrogen gives 200 JE, ethylene gives 28,200 JE and methane gives 448 JE. A fuller tank burns hydrogen and ethylene faster. Methane stays at 256 JE/t. |
| Solar | Open daylight | 50 JE/t in clear daylight |
| Advanced Solar | Four Solar Generators, two infused alloys and three iron | Leave a clear 3×3 canopy two blocks above the base. Each of six exposed wing panels supplies 50 JE/t. |
| Wind | Five clear vertical blocks and sky above the rotor | 60 to 480 JE/t based on hub height, including at night. Requires atmosphere and skylight. |

Solar output halves in rain. Connect cables to the foot of the array. Check its output with an empty hand. Both fluid-fueled generators take pipes or filled tanks. Each holds 16,000 mB. Leave room in **Return** for the tank and any excess fuel.

## Finishing a workshop

- **Chemical Upgrade**. Match each Speed Upgrade with a Chemical Upgrade in a Purification Chamber, Injection Chamber or Osmium Compressor. The pair restores standard use per job. A partially finished batch remembers time spent at earlier rates. Factories share these upgrades.
- **Muffling Upgrade**. Use up to four on a Teleporter, Industrial Alarm, Heat Generator, Bio Generator, Gas Burner or one of the nine core processors and their factories. Each removes a quarter of the volume. Sneak-use with an empty hand to recover one. Tier Installers keep the setting. Clients play at most three workshop loops within ten blocks and choose one machine of each kind.
- **Security Desk**. Invite up to 12 nearby players, then switch on sharing for your placed Personal Chests and Barrels. Your list works from any desk. You can pause it or revoke a name while the guest is offline. Land claims still apply. Carried storage stays private.
- **Oredictionificator**. Put in a sample, choose the form to keep and save the filter. For example, choose iron ore to standardize deepslate iron ore one for one. The four filters keep ores, raw materials, ingots, nuggets, dusts and storage blocks distinct. Input from the top or sides, collect below and apply redstone to pause. Named or modified stacks stay intact.
- **Stone Generator Upgrade**. Choose Stone or Cobblestone on a Digital Miner to fill excavated spaces. Natural leaves the site as it was mined.
- **Anchor Upgrade and Dimensional Stabilizer**. The miner can keep its own chunk active. The Stabilizer uses 5,000 JE per tick per selected chunk. Stop it to choose the center and up to three neighbors in its five-by-five map. Both share limits of four tickets per owner and 32 per server. Tickets expire when the owner leaves the dimension.
- **Laser Amplifier**. Aim Lasers into its sides or back. The front emits a pulse when the stored charge reaches the selected threshold. Change that threshold with a Configurator. A **Laser Tractor Beam** instead spends 250 JE per collected stack. Give it clear space in front and storage behind. Claimed or reserved drops remain protected.

### Equipment and protection

- Draw the **Electric Bow** with arrows in your inventory. A regular shot takes 120 JE. Sneak and use it to change to flaming shots at 1,200 JE.
- Fill the **Flamethrower** from a Hydrogen tank. It holds 24,000 mB and spends one per tick. Sneak and use it in the air to change mode. Combat targets creatures. Heat can process loose furnace inputs, sand, clay and cobblestone. Inferno lights campfires and candles.
- Each **Lead Hazmat** piece, original Hazmat piece or MekaSuit piece with **Radiation Shielding** protects one slot. Four protected slots cut ordinary exposure by 90%. Use a Geiger Counter for the local reading and a Dosimeter for accumulated dose. The Bodyarmor units work hands-free.
- **Laser Dissipation** protects against Guardian beams by a quarter per equipped unit. It leaves contact damage from thorns unchanged. **Inhalation Purification** spends 40,000 JE per harmful effect to shorten its remaining duration. A piece with **Color Modulation** accepts a dye by right-clicking the piece with dye on the cursor. Removing the unit restores its original finish.

## Compatibility and source

The [rollout plan](../plans/juganism.md) lists retired recipes and where to run their jobs. Existing machinery, inventories and old circuit IDs stay in place. Players can still choose unpowered routes. Create-style engineering is unchanged.

The [importer](../../tools/juganism.py) reads JSON and textures from the owner's JUGANISM CORE, GENERATORS, USERINTERFACE, ENGINEERING, CRAFTER, MM, TOOLS, ADDITIONS and WEAPONS folders as data. The [ledger](../../tools/data/juganism-import.json) records input and output hashes. The December 24 build reads 6,567 source files across nine folders and produces 7,597 native resources, including 934 processing jobs. The [recipe comparison](../plans/juganism.md#core-and-generators-recipe-review) explains shared recipes and optional integrations. The source models include credits to CyanideX. Keep the source credits and notices. The Solar Cell item uses the supplied solar panel geometry and generator atlas. Factory lights use the supplied active layers. The moving wind rotor uses the supplied generator atlas and model dimensions. The tanks use CORE valve and glass textures with native fluid rendering. The menus use native controls and the supplied graphics.

The port uses Jugcraft JE throughout. Throughput and burn timings are local balance choices. The Gas Burner uses the supplied hydrogen and ethylene fuel values. Methane and liquid biofuels keep their earlier yields. The 51 crop crushing conversions omit poisonous potato so its existing Grin Powder recipe stays unambiguous. An existing Circuit Assembler can be converted to a compact housing. No player block conversion runs.

## Verification

### December 25 local workshop checks

OpenAI Codex (GPT-6) used an isolated client and server. These are scripted checks. The human playtest is still open.

#### Starting from an established town

`JuganismFrontierReview` used seed 10311012 and made a nine-by-nine-chunk square around spawn stand in for old terrain by removing 4,799 osmium ore blocks in the test save. The nearest unmodified ground to the east began 72 blocks away. The Field Guide found no ore in the nine chunks at the start or 50 blocks east. At 100 blocks east it found ore. A survival player mined three naturally generated blocks with a stone pickaxe at Y 12, 12 and 13. This checks the guide and the drops. The test teleports to each sample, so the distances depend on the seed and the square chosen here. There is no measured travel or digging time.

#### First power and automation

`JuganismStarterReview` with `-Djugcraft.timedStarter=true` started with the listed supplies, a stone pickaxe and a crafting table. Smelting twelve ingots in a single furnace took 2,400 ticks. The two machines were in place by tick 2,437. At tick 2,638 the player collected the first Basic Circuit with 6,000 JE left. The measured interval was 132 seconds. Mining the ingredients and reading the instructions are outside the timer.

The next steps used the same machines, the spare power and the first circuit. The player made four more circuits, then built an automatic glass line. Two sand went into the chest. Two glass arrived in the bin. Six transporters, one cable, 40 carbon and 46,000 JE were left. The longer route uses shorter furnace waits in the default test. Only the timed opening should be used for a timing comparison.

For a human test, have a new player and an experienced builder start in an established town. Record the distance to fresh ground and elapsed time to find three raw osmium. Time gathering, smelting and machine setup separately. Ask each player to make glass using the two books and JEI. Note the first point where either player needs help and what they expected the control to do.

#### Meter and factory checks

The server uses the same fractional work step for normal ticks, accelerated ticks and the meter. The open menu sends the remaining work in machine ticks and the number of jobs through three fields otherwise used by generators. No extra world scan or per-lane packet is needed. The client multiplies by the installed JE rate. One Speed Upgrade makes a 200-tick smelt take 149 ticks at 89 JE each. After one tick, the balance and remaining cost are both 13,172 JE. A rounded progress bar alone would report an extra 89 JE.

The client test `JuganismPowerReview` starts an Infuser using redstone on the power bar and checks a three-lane factory with 4,500 JE. The factory needs another 25,500 JE for the three jobs. Its meter counts down from three dust to zero as the player clicks. The three outputs each receive one glass and 4,500 JE remains. The server tests in `JuganismPulseGameTests` check each paid tick at every speed, a blocked first lane, removing a speed upgrade partway through and the exact finishing tick.

#### Interrupted production lines

- **Osmium.** `JuganismChainGameTests` sends three stacks of raw osmium from QIO to an Enrichment Chamber and pulls the dust into an Energized Smelter. After nine powered ticks at maximum speed, the chamber stopped at 90/200. With the importer paused later, the line held 128 dust and 64 ingots, with 48 raw still to process. The 2,080,000 JE balance stayed unchanged from tick 1,900 to 2,100. After the importer resumed, 236 ingots made it back to QIO. The chamber still held 200,000 JE while 20 dust waited in the unpowered Smelter. Adding 200,000 JE to the cube brought the total to 256 ingots by tick 6,600. The 64 enrichment batches and 256 smelts used exactly 3,200,000 JE. The chamber retained its 200,000 JE.
- **Iron.** `ironSlurryLineResumesAfterWaterOutage` runs one iron ore followed by three deepslate iron ores. With water cut off, the Bin held ten ingots at ticks 950 and 1,000 and the washer still needed two doses. Removing the redstone shutoff let the line finish with 20 ingots at tick 1,500. The test accounts for 5,720,000 JE, one droplet of acid, three droplets of water and seven droplets each of oxygen and hydrogen chloride.

#### Shared machines and upgrades

Three tests first reproduced a guest retaining access after the owner withdrew trust with both menus open. `JuganismAccessGameTests` checks a factory, Electrolytic Separator and Modification Station in a claimed area. After revocation the guest cannot pick up or shift-click stock or switch auto-sort. The owner keeps access. Restoring trust lets the guest reopen the machine and take the original stock exactly once. The shared validity check also covers the other fluid processing menus.

`AnaerobicGameTests` crafts a Bio Generator (JUGANISM) and verifies the large upgrade from both the new and legacy generators. The chemistry guide now directs new builds to the Gas Scrubber and Filter Press and names the Bulk Chemical Infuser for catalyst recipes. The compact Chemical Infuser has no catalyst socket. Both large generator tanks hold eight buckets.

#### Cable and QIO performance

OpenAI Codex (GPT-6) ran `JuganismNetworkLoadGameTests` and `JuganismQioLoadGameTests` in isolated game test worlds before and after the changes. To repeat the timing run, add `-Djugcraft.juganismBench=true` to the test server JVM. Look for `JUGANISM_MESH` and `JUGANISM_QIO` in the log. The normal suite uses shorter correctness checks.

Each row gives the median cost per pass over the whole setup. Each test warms up for 40 ticks and collects 80 samples with eight repetitions per sample. The network connects 16 sources to 16 cubes over 256 cables. QIO uses 12 devices, four arrays, 48 drives and 768,000 stored items.

| Work per pass | Before (µs) | After (µs) | Bytes allocated before | Bytes allocated after |
| --- | ---: | ---: | ---: | ---: |
| Charging cubes | 259.85 | 176.06 | 109,728 | 86,032 |
| Full cubes | 184.16 | 115.56 | 62,336 | 52,480 |
| QIO dashboards | 32.83 | 3.73 | 55,680 | 7,296 |
| Paused exporters | 41.63 | 3.61 | 55,680 | 7,296 |
| Requested item absent | 113.99 | 41.80 | 70,778 | 58,682 |
| Destination blocked | 121.34 | 70.00 | 71,424 | 66,938 |
| Full storage on import | 118.71 | 37.50 | 117,600 | 58,656 |
| Active exports to adjacent containers | 126.85 | 80.21 | 76,368 | 71,520 |
| Active imports | 131.75 | 84.10 | 114,717 | 72,960 |

These timings cover only the selected updates. They predate the optional exporter connection to transporters. World simulation, multiple players and client rendering need separate measurements. Check charge totals and item conservation alongside the timing lines.

#### Recipe discovery

`JuganismRecipeBookGameTests` checks the pickup stages. `StationRecipeBookGameTests` verifies that the five types of custom station jobs stay available to their stations and out of the vanilla crafting book. After the change, the test server produced zero of the 749 empty-ingredient warnings previously observed. Inventory milestones for the banana and two chemical recipes still completed. `JuganismPartsReview` exercises both books and `JeiStationClientGameTests` checks the JEI integration.

In the private JEI client, 97 previously grouped creative variants appeared separately across Combat, Tools & Utilities, Redstone Blocks and Food & Drinks. The gear tests check that empty, partly charged and full items lead to the same recipe. The paintbrush, blueprint, facade and brewing checks also ignore per-player details such as paint remaining and custom blueprint IDs.

JEI 31.8 can apply three-quarter wear to its own ingredient samples when it makes grindstone previews. The client test allows that exact preview wear on a copy and still compares the charge, other components, ingredient identity and recipe focus. It never changes the live samples.

#### Restarting a working line

Use the [two-client restart procedure](#reopening-the-workshop) with `-Djugcraft.review.workshopControls=true` in **both** processes for a new test world. Keep this extra flag off when reopening a December 24 test world without these fixtures. Both paths passed locally.

- The Infuser saved five paid ticks of work. With the signal held high, the reopened machine finished one circuit, kept a second input and waited for a fresh pulse with 10,007 JE remaining.
- QIO sent 64 named ingots to one barrel before closing. After reopening, the next 37 went to the other barrel. All 19 plain ingots stayed on the drive. The private label and portable tuning survived.
- The locked empty bin still required the named item. A Configuration Card restored the sorter's log tag. The Assemblicator kept its stock reservations. A Meka-Tool retained 4,321 JE with blasting off and farming at 3 × 3.

#### Hydrogen across machine families

One bucket of water in the older Electrolytic Separator yields 500 mB of hydrogen. Four efficiency cards used to lower the price to 84,000 JE. Burning that gas in either JUGANISM gas burner returned 100,000 JE. The server now charges at least the burn value of the actual hydrogen output. The recipe screen uses the same calculation.

| Feed | Hydrogen | No cards | Four efficiency cards | JUGANISM burn value |
| --- | ---: | ---: | ---: | ---: |
| Water, 1,000 mB | 500 mB | 204,800 JE | 100,000 JE | 100,000 JE |
| Brine, 1,000 mB | 250 mB | 102,400 JE | 50,000 JE | 50,000 JE |

The starter JUGANISM separator still spends 400 JE for 2 mB. The bulk machine keeps its existing draw. On a speed change the older separator converts paid ticks to the same fraction of the new duration, rounding down. A saved lane remembers the duration those ticks represent. Older saves use their existing progress when first loaded.

The December 25 run passed all 1,462 required server tests across 194 selected classes. `ElectrolyticSeparatorGameTests` paid 100,000 JE for 500 mB of hydrogen from water with four efficiency cards. The second test added four speed cards halfway through a brine job, checked progress after the change and verified that the final bill covered the hydrogen. All 25 targeted Python tests passed, including the separate checks for bulk discounts and replacement guides.

#### Other checks

The server tests cover ore placement in prepared stone and deepslate, real crafting and furnace lookups, starter budgets, infusion balances, upgrades, power interruptions, hopper transfers, mixed networks, two simulated players, tank returns, charge retention, sunlight and array teardown. Client checks use fresh isolated worlds. See [testing instructions](../TESTING.md).

- Run `python tools/juganism.py --check` from a clean checkout to verify hashes, file ownership and machine catalog entries. Run `python tools/juganism.py "<JUGANISM directory>" --check` against the supplied folders to compare the imported data byte for byte. The normal build uses checked-in resources.
- Run `python tools/check_mod_data.py` for the repository checks. For gameplay use `JuganismGameTests`, `FirstBuildsGameTests`, `StarterGuidanceGameTests` and `ProgressionRoutesGameTests` with the power and compatibility tests.
- Inspect the working machines, factory screens, energy readouts and array in `JuganismReview`. Check both guide routes and the shopping lists with `FirstBuildsClientTests`.

### December 13 local results

- The regular 13-class server suite passed all 100 tests. This included transfer in both directions between earlier machines and JUGANISM equipment.
- A second run passed 29 tests with only the machines and Concordance feature switches on. It included all 24 workshop test methods and four starter baskets. A separate attempt with Concordance off failed during registration of 305 missing Nouveau recipe references. The December 14 pass fixed those references.
- Two isolated client suites completed with 15 workshop views and 18 guide views. The factory check toggled sorting and checked both ends of the connection. The shared-inventory test used two simulated players.
- The development package matched the 557 imported resource hashes. All four appearance restores for retired machines require a corresponding existing machine. The induction housing also uses copper wire.

### December 14 local results

- All 184 required tests passed across 24 server test classes. A second server with just the machines feature enabled passed 51 tests. These suites overlap. The reduced configuration now starts with Concordance off because all 305 Nouveau recipe advancements share their recipes’ conditions.
- The automated ore test ran independent lines for iron, gold, copper, osmium, tin and lead. Each line delivered four matching ingots to its own Bin. Each line used five Advanced factories fitted with eight Speed and eight Energy Upgrades apiece. Their combined cost per ore block was 170,000 JE. The line started with 200 mB of hydrogen chloride and 800 mB of oxygen in separate tanks. It finished with no extra gas, items or partial jobs. Making the gases has its own cost.
- The upgrade check saved a December 13 Ultimate Infusing Factory with five paid ticks in each of nine lanes. A fresh process opened a copy of that world with the December 14 build. Supplying only the remaining 87,750 JE finished nine Basic Circuits, with the original 7 JE remainder and 60 spare redstone units intact.
- The catalog marks 12 jobs for tin and 12 for lead. A separate JEI check switched off both metals and verified that their shard recipes disappeared. The Injection Chamber showed 12 recipes. With the two metals enabled it showed 18. Both clients passed the ingredient and factory checks.
- With JEI 31.8.0.49 installed, `JeiStationClientGameTests` checked recipe lookup, factory entries and layouts. `JuganismReview` checked live balances, controls, tank fill levels and the new handbook chapter. The compact client produced 42 screenshots across both suites, including older JEI categories.
- `tools/check_mod_data.py` passed with 18,377 material IDs before the final JEI feature filter. After that edit, the regenerated recipe catalog matched the checked-in data and the two JEI configurations passed. The development JAR matched the 1,119 recorded resource hashes. Tests used locally compiled classes and resources over the previous development build. The test worlds used supplied ingredients. Gathering time, live load and player feedback remain open.

### December 14 extended workshop checks

OpenAI Codex (GPT-6) ran the local upgrade on compiled classes and regenerated resources over the previous development build. The combined server suite passed 375 required tests. A packaging check also verifies that Find Content includes the actual JugFactory guidance after the guide loads. It included factory lanes, upgrades, multi-block storage, ore yields, power and fluid routing, thermal generation, crafting, the guide and save compatibility checks. The tests used supplied materials in temporary worlds.

The first machines-only run exposed two issues. Recipe coverage assumed all optional materials were enabled. The count now follows the feature conditions, with 419 base recipes and 27 optional recipes across crushing, enrichment and injection. The heater also required salt even when supplying a boiler. The salt check now belongs to the evaporation plant. All 109 tests passed on a machines-only server using a Fuelwood Heater and a turbine without a condenser.

The windowed JEI and workshop client ran in a private desktop, producing 173 screenshots. That pass covered the 80 handbook pages available then, the reinforced wings on a player, the running boiler and turbine, and the JE display. The earlier 42-image pass below the original machine checks covered the smaller starter catalog.

#### Storage, travel and field equipment

The QIO, teleporter, quantum and gear suites passed alongside the existing powered equipment and petrochemical checks (117 required tests). Private client checks covered the dashboard, all twelve drive bays, automatic transfers, an Overworld to Nether trip, a portable return, cross-dimensional item transfer, the worn equipment and a fueled hover and landing.

The extended field tests passed 29 checks together. The miner tests interrupt power, reload partial progress, change an ore on the last tick and fill the output both before and during a job. The final debit waits until the output fits. Survey, robot and miner client reviews use the private desktop launcher with their respective `JuganismSeismicReview`, `JuganismRobitReview` and `JuganismMinerReview` classes.

For storage persistence, add both `-Djugcraft.review.qioRestart=true` and `-Djugcraft.review.quantumRestart=true` to both restart phases below. The two-process check recovered 12,345,678,901 items across mounted and carried drives, the exporter sample, the gate and all five quantum buffers while the nine paid factory lanes resumed.

#### December 14 power, equipment and shared materials

The final combined server run passed all 522 required tests. The machines-only run passed 166 with optional content disabled. An earlier combined run placed two different reservoir types in the same test chunk. The three oil fixtures now use separate arenas. Oil production is unchanged. These counts cover overlapping configurations of a local development build.

- `JuganismGameTests.sharedMaterialRoutes` checks 51 shared recipes by crafting and cooking the actual items, including both ore depths. Jugcraft keeps its own smelting XP and common material tags.
- `JuganismPowerReview` made a Basic Circuit from an osmium ingot and three redstone dust without an external power source. The menu receives the duration of the active infusion so the arrow stays on its track.
- `JuganismMekaGameTests` checks real movement, blocked inputs, takeoff, sneaking and depleted charge. `JuganismMekaReview` installs and recovers Energy, then installs Sprint and Hydraulics through the menu. The last two fits reduced the displayed station reserve from 32,000 to 24,000 JE.
- The JUGANISM chapter now has 137 pages. The final private `JuganismReview` client passed, checked each icon in the item registry and captured all 137 pages in Minecraft. Its 66 additional screenshots include the running nine-lane factory, chemical machines, storage, generators, boiler and turbine. The separate JEI run also passed.
- The repository data and art checks passed with 18,556 material IDs, 44,006 block and item models and 3,808 quad parts. All 2,901 resource hashes matched in the local test JAR. All 51 existing material recipes were present and the five retired specialist crafts were absent.

#### Repeating the upgrade check

Use `JuganismRestartReview` in the private client launcher with a new disposable game directory and `-Djugcraft.review.juganismRestart=save`. For an upgrade test, run this first phase with the earlier workshop build. After the client exits, copy the single marked save into a fresh test instance and run the current workshop with `-Djugcraft.review.juganismRestart=resume`. The test checks for its marker, a different process and the expected state before resuming the jobs. Keep test instances separate from player worlds.

#### Smelting cost on the test machine

Run `JuganismLoadGameTests` alone with `-Djugcraft.juganismBench=true`. The test rotates the order of the three groups. It warms up for 40 samples and times 80 more with 16 repeated updates per sample. Times below are microseconds per update of the entire 108-lane group. P95 is the 95th percentile.

| Group | Idle median | Idle P95 | Running median | Running P95 | Glass produced |
| --- | ---: | ---: | ---: | ---: | ---: |
| 108 old Electric Furnaces | 13.18 | 24.02 | 43.28 | 106.86 | 2,160 |
| 108 Energized Smelters | 1.66 | 2.79 | 22.52 | 39.89 | 1,080 |
| 12 Ultimate Smelting Factories | 0.34 | 0.53 | 7.21 | 12.33 | 1,080 |

The older furnaces finish a job in 100 ticks. Both JUGANISM groups take 200 ticks. Compare the last two rows for equal output. This test measures block entity updates in a local world. It excludes refilling, network transfers, players, rendering and world loading. Live performance will depend on the rest of the factory.

### December 19 local checks

- The first combined run passed 532 server checks and 176 checks with only machines enabled. These runs covered the new conversions, Meka-Tool and cooling loop. The later salt and potato regression tests passed in both configurations.
- The movement run passed 44 checks, including land protection and recovery of normal movement after removing equipment. The Liquifier and equipment run passed 126 checks. It covered partial servings, full hunger, recharge and removal of a unit from a filled helmet.
- The first flight run passed 69 server checks, including ring flight, and 23 with only machines enabled. The private client equipped both lift systems and opened and folded the wings. A one-second glide took 32,000 JE.
- A new local test JAR built from source passed 568 required server tests. The isolated machines-only world passed all 197 required checks. This build used JDK 25, the cached Minecraft and Fabric dependencies, the checkout's resources and freshly compiled Java, Kotlin and GameTest classes.
- The private client showed the new laser line, mineral filters, guest list, armor, Stabilizer map, powered tools and factory controls. It normalized 23 deepslate iron ore into exactly 23 iron ore. The art audit flagged overlapping inner faces on the two laser receivers. Both passed the focused model checks after separating the panels in the importer.

#### December 19 ENGINEERING expansion

The first ten machines use 22 supplied recipe files. The importer expands the four alloy and eight circuit recipes into 17 complete bills shared by the machines and JEI. With this batch the ledger reached 2,777 source files and 3,199 native resources. JE and native inventories replace the earlier mod APIs. Crafting a factory preserves one matching forge. The starter Infuser recipe stays available.

The initial forge run passed 127 required tests, plus 16 in the machines-only configuration. The private client showed a working Atomic Alloy job, an ingredient shortage, a Circuit Factory and nine concurrent Ultimate Circuit jobs at 900 JE/t. The JEI client check covered both forging categories.

With the stone machines the expanded server run passed 19 checks including the forge tests. The machines-only run passed 130. `JuganismPetrogenicGameTests` tests all four orientations, fluid rollback, blocked outputs, both delivery corners, all 13 recipes, partial JE and removal of a tower. `JuganismPetrogenicReview` changes the second active line to Smooth Basalt and checks the reserve and finished stacks. The private JEI client verified both crafting stations and all 13 recipes.

The pump checks passed in both configurations. A private client rejected the first oversized Digital Pump mesh. The importer now checks the coordinates before packaging. A new run verified all variants and measured 8,000 mB/t at 16,000 JE/t on the Industrial Fluid Pump.

The receiver, Chargepad and controller runs passed 30 server tests together with the pump and original Entangloporter tests. The client verified 340,000 JE/t across all four receiver tiers, switching a pad between local and quantum, and reopening a chemical reading on the Tablet. Another 20 tests covered the isolated radioactive route with the reactor and network suites. The private client verified both ends at 10 mB/t.

#### December 19 final local verification

A fresh source build passed all 623 required GameTests with the expansions enabled and all 252 required tests in the machines-only configuration. The two suites overlap. The miner tests cover scan estimates, changed drafts, equipment and cargo retention, QIO output, redstone, permissions and blocked moves. Private Minecraft clients captured seven miner views and 33 JEI views. The final data and art audit passed across 18,626 material IDs and the importer verified 3,510 generated resources.

These checks used isolated test worlds. They do not measure live server tick times under sustained multiplayer load. In this December 19 build, the miner surveyed loaded chunks in batches. The companion saved one preset and shared one replacement choice across its rules.

#### December 21 workshop checks

A local build from the checkout's Java, Kotlin and resources passed **688 required server tests** with expansions enabled and **317** in the machines-only configuration. These counts overlap. The test package reused processed loader metadata and embedded libraries from the previous local fixture. The art and data audit passed across 44,100 block and item models and 18,659 material IDs. The importer checked 3,963 native files and 725 processing jobs. A separate private client opened 34 JEI views, including the 132 refinery recipes.

- **First circuit.** Run `JuganismStarterReview` on the private desktop. It reads the two machine grids from the packaged Engineering Guide. With the [starting materials](#your-first-basic-circuit), a survival player crafts three furnaces. The test advances one ordinary furnace directly through seven iron, two copper and three osmium, changing the input without delay. It then reuses the furnace, crafts both machines, places them together and shift-clicks the inputs through the Infuser menu. One circuit and 6,000 JE remain. Mining, travel and the time a new player takes to learn the controls still need a player trial.
- **Guide controls.** The same client uses Ctrl+F in both books, searches by words and item ID, checks the next and previous narrated results and clears an empty result set with Escape. The first circuit recipe fits at 960 × 720.
- **Saved world.** For this build, add `-Djugcraft.review.minerRestart=true` alongside the QIO and Quantum switches in both phases of `JuganismRestartReview`. The second process reopened a copy of the marked fixture. Two owners kept different lists named Quarry. Deletion, rule order, explicit air, custom backfill and exclusion settings survived. Applying a saved list preserved the receiving machine's area and links. The nine paid Infuser jobs, QIO counts, all five Quantum buffers and gate settings also passed.
- **Load checks.** A sample on the rebuilt server took 612 microseconds to process 20,000 extra smelting ticks over twenty nine-lane factories. This measures the production step alone. See the [server limits](../plans/juganism.md#time-overclockers) for how scans and work are bounded. A busy multiplayer world still needs a sustained test.

## December 22 workshop checks

OpenAI Codex (GPT-6) built the Java and Kotlin sources, client and GameTests from the checkout. The isolated test package used current resources with processed loader metadata and bundled libraries from an earlier local fixture. This is a local development build. The live server and player installs are unchanged.

- **Server tests.** All 763 required tests passed with expansions enabled. All 392 passed with only machines enabled. The suites overlap. The machines-only run first exposed a bad transmitter test expectation. The revised test checks that the plutonium grid is absent when uranium is disabled and that an enabled grid transfers the Robit's charge. The Connector remains craftable in both configurations.
- **Data.** The importer matched 4,356 owner source files, 5,152 native resources and 793 processing jobs. The project data and art audit passed across 18,786 material IDs and 44,234 block and item models.
- **Client.** Ten workshop reviews captured 48 views at 960 × 720. A separate JEI client opened 45 views. The review includes the working order queue, shortages, farm outputs, tiered tanks, both wireless stations, equipment and the six large processor menus.
- **Save and reopen.** Add `-Djugcraft.review.workshopRestart=true` to both phases of `JuganismRestartReview` alongside the December 21 switches. A second Minecraft process reopened a copy of the marked test save. The Autocrafter spent the remaining 29 of 37 ticks and returned one pickaxe, three planks and two sticks. Nine crystallizer lanes each finished one crystal. A synthesis batch at 999 of 1,000 paid ticks converted the eight original coal and left 56 added after loading. All three retained the expected JE balances.
- **Ordinary production.** `JuganismProcessGameTests.mixedWorkshopCompletesWithoutSharingStock` runs 12 washers, 12 crystallizers and 12 liquifiers with nine lanes each. All 36 machines received 1,000 direct production ticks. Across the final 800 passes, the full configuration took a median of 0.0925 ms per pass and 0.2212 ms at the 95th percentile. In machines-only mode the same figures were 0.0604 ms and 0.1057 ms. Machine balances and output totals are assertions. Timings are observations.

### Accelerated production

The paired GameTests compare saved machine state after individual processing steps and batched work. Washing groups equal operations. Other fully supplied lanes can skip directly to the tick before the earliest completion, then recheck inputs, output room and power.

One local timing test restored the same nine-lane machine contents before each sample. It measured 1,023 extra ticks after one ordinary tick with eight Energy Upgrades and no Speed Upgrades. Each row uses the median of 81 samples after 30 warm-ups per build. The ending energy balance matched in both runs.

| Machine | Before, ms | After, ms | Allocated bytes before | Allocated bytes after |
| --- | ---: | ---: | ---: | ---: |
| Washing | 1.2933 | 0.0056 | 220,968 | 240 |
| Crystallizing | 1.2264 | 0.1192 | 638,280 | 26,280 |
| Liquifying | 1.0887 | 0.0655 | 221,112 | 4,944 |

These measurements isolate machine production in a test world. A busy server also spends time on chunks, networks, players and mobs. Sustained multiplayer performance still needs a separate test.

## December 24 workshop checks

OpenAI Codex (GPT-6) compiled the main, client, Kotlin and GameTest sources locally. The test package uses resources from this checkout, with processed loader metadata and bundled libraries from the earlier local fixture. All tests below ran on isolated local instances. The live server and player installs are unchanged.

- **Server tests.** All 1,146 required tests across 149 classes passed with expansions enabled, including the broader weapons and magic checks. All 456 passed with only machines enabled. These suites overlap. The machines-only run checks that disabled materials hide the corresponding upgrade recipes while a player can still install and retrieve an existing Arrow Velocity Unit.
- **Combat.** With vanilla PvP enabled, the new tests caught a player-triggered End Crystal launching a bystander and a deflected arrow reverting to its first shooter after the second player left. Both cases pass after checking the crystal's damage source and remembering ownership changes on deflection. The tests include nearby creatures and healing effects so ordinary combat and cooperation stay available.
- **Import and values.** The importer checked 6,567 source files, 7,597 native files and 934 processing jobs. Every imported resource in the final test jar matched the ledger hash. The data and art audit passed for 19,120 material IDs and 44,387 block and item models. The tablet review retained 11,134 previous permissions and added 270 HDPE finishes. It checked 20,202 recipe routes with no missing prices.
- **Client.** The private 960 × 720 window captured 94 views of generators, factories, HDPE, balloons, radios, machine controls, books, Robits and weapons. The separate JEI client opened 53 recipe and operation views.
- **First builds.** `JuganismStarterReview` uses the two material lists above, crafting grids and survival inventory clicks. The test supplies the raw materials and advances some furnace and preparation steps directly. The final four circuits use ordinary ticks. It checks the remaining seven cables and collects the output with a shift-click.
- **Guides.** `JuganismTopicsReview` checks both books, all 36 topic labels and search results at 960 × 720. It follows the wiring diagram into the chamber grid and then into the Steel Casing recipe. Back and Escape restore the original search.

### Reopening the workshop

Run `JuganismRestartReview` in two separate isolated clients. Set `-Djugcraft.review.juganismRestart=save` in the first. Copy only its marked test world into the second and switch to `-Djugcraft.review.juganismRestart=resume`. In both processes, enable these switches alongside the usual private test launcher options.

```text
-Djugcraft.review.qioRestart=true
-Djugcraft.review.minerRestart=true
-Djugcraft.review.quantumRestart=true
-Djugcraft.review.workshopRestart=true
-Djugcraft.review.fieldRestart=true
```

The factory retained five paid ticks in each of nine lanes. Its saved Configuration Card applied the same side roles, power and tube settings, automatic output and redstone mode to another factory. The barrel held a powered radio tuned to channel 9, a Meka Bow with one Arrow Velocity Unit and 1,234,567 JE, and a Robit with its chosen finish. The checks also covered private networks, miner lists and the partially paid jobs in the December 22 review.

The first reopen completed its QIO order but logged an attempt to schedule a tick before the chunk was ready. The Autocrafter now queues a wake-up on the server for an unfinished order and checks that its chunk is still loaded before scheduling work. A fresh copy of the original save finished the wooden pickaxe order with the expected stock and energy balances. The scheduling error did not recur.
