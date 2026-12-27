# JUGANISM is the Jugcraft technology base

Owner decisions · December 13, 2026 · Recorded by OpenAI Codex (GPT-6)

A player who knows JUGANISM should recognize the machines, know what to build first and be able to follow the familiar recipes through Ultimate. The supplied CORE and GENERATORS files define the base. Every other technology family builds on it. The [first playable workshop](../features/juganism.md) is in the local checkout. The rest of the supplied tree is still in progress.

## Decisions for the rework

- **Follow the supplied progression directly.** Preserve machine names and roles, recipes, quantities, tiers, upgrades and unlock order. Resolve old identifiers against the supplied files. Document any differences needed for the Fabric port. A player must be able to complete the base with all expansions disabled.
- **Replace the old appearance.** Use the supplied JUGANISM models, textures, active states, icons and machine interfaces as the default. Preserve the supplied artwork and credits. Adapt paths, rendering and controls for Jugcraft. Check front and side views, ports, active indicators and item forms in ordinary Minecraft lighting. Apply the [art standard](../ART_DIRECTION.md#standard-for-every-new-model-and-building) to new expansion work.
- **Share one electrical system.** Use the existing [Jugcraft Energy interface](../../src/main/java/io/github/jimbozoomer/jugcraft/energy/EnergyStorage.java) for generators, cables, batteries, machines and expansions. Keep one stored balance and one unit on screens, tooltips and JEI pages. Map imported values consistently at the boundary. The infuser's redstone and carbon are process inputs, separate from electricity.
- **Retire machines by removing their crafting recipes.** Leave placed blocks, stored machines, inventories, energy and jobs alone. Keep their IDs and drops. No factory conversion or save migration is planned.
- **Defer Create-style engineering.** Leave existing kinetic content alone. Add no Create dependency, progression branch, parts or power conversion to this rework.

## Why the first circuit feels expensive

Before this pass, Jugcraft gave three different answers. [First builds](../features/first-builds.md) taught a four-board batch by hand. The [technology route](../../src/main/resources/jugcraft/progression_routes.json) highlighted a powered Circuit Assembler, Wire Drawer and Alloy Smelter. The shipped [shapeless recipe](../../src/main/resources/data/jugcraft/recipe/basic_circuit.json) also accepts silicon, copper and tin, with [quartz blasting](../../src/main/resources/data/jugcraft/recipe/silicon_from_blasting_quartz.json) available when the relevant features are enabled. Use the Heat Generator and Metallurgic Infuser in both guide views and JEI. Use the two current paths below to measure the change in effort. Preserve unrelated workshop crafts that still need their tools until those jobs have a new home.

### Four basic circuits from a fresh start

| Path | Starting material types | Distinct recipes | Recipe runs |
| --- | ---: | ---: | ---: |
| Original First builds workshop | 10 | 25 | 80 |
| Quartz and blast furnace shortcut | 5 | 9 | 29 |
| JUGANISM Heat Generator and Metallurgic Infuser | 6 | 7 | 24 |

These are recipe calculations. They assume mining tools and a crafting table, include equipment construction and count each smelt separately. Heating fuel, electricity, travel and mining time are excluded. Charcoal for silicon counts as an ingredient. The current workshop fires 40 individual bricks and produces four boards per final operation. The player estimate of “30 materials” captures the perceived complexity of these routes.

- The workshop basket matches [FirstBuilds](../../src/main/java/io/github/jimbozoomer/jugcraft/guide/FirstBuilds.java) and [StockRecipes](../../src/main/java/io/github/jimbozoomer/jugcraft/guide/StockRecipes.java). The shortcut uses 11 cobblestone, 5 raw iron and 4 each of quartz, raw tin and raw copper. Smelt the ores and smooth stone before upgrading the furnace.
- The JUGANISM basket uses 24 cobblestone, 2 planks, 7 raw iron, 2 raw copper, 6 raw osmium and 10 redstone dust. Smelt all metals before consuming the three furnaces. The prototype uses two coal for 15 smelts and three coal to run four infusions. The generator and infuser retain 8,000 JE between them. Check that disabled expansions and legacy recipes cannot block or skip the new route.

## First workshop playtest

1. **Find osmium.** Allow ordinary furnace smelting. Follow the supplied ore distribution in new terrain. Test access from established towns without rewriting existing chunks. A mining trade remains an option for old worlds if mining access proves impractical.
2. **Place the machines together.** Craft the Heat Generator with 3 iron, 2 copper, 1 osmium, 2 planks and 1 furnace. Craft the Metallurgic Infuser with 4 iron, 2 redstone, 1 osmium and 2 furnaces. Use Jugcraft's [direct power transfer](../features/machines-and-power.md) and show an active connection. Requiring a steel cable here would undermine the starter route.
3. **Make a circuit.** One osmium ingot and 20 redstone infusion units yield one existing `jugcraft:basic_circuit`. Two dust provide the 20 units. Display the dust equivalent at the slot. Energy and infusion material need separate indicators.
4. **Use the same machine for steel.** Build another furnace if the first three went into the starter machines. Infuse iron twice with 10 carbon units each, then smelt the resulting steel dust. Keep the existing steel ingot. Two steel and a redstone dust give eight basic cables. A casing uses four steel, four cheap glass blocks and one osmium.
5. **Choose the first upgrade.** A casing, two basic circuits, two iron and four redstone make an Enrichment Chamber. Three raw osmium yield four dust for smelting. One enriched redstone supplies 80 units, enough for four circuits. Teach this payoff before showing the industrial chemistry branch.

## Growing the factory

| Circuit | Craft around the previous tier | Alternative infusion of the previous tier |
| --- | --- | --- |
| Advanced | 2 infused alloys | 60 redstone units |
| Elite | 2 reinforced alloys | 120 diamond units |
| Ultimate | 2 atomic alloys | 240 refined obsidian units |

Follow the supplied recipes, including copper as the base for infused alloy. Keep the existing basic and advanced circuit IDs. The [four-output assembler job](../../src/main/resources/data/jugcraft/recipe/circuit_assembly/advanced_circuit.json) makes circuits and stays available on existing machines. Keep both upgrade methods in the table. The supplied Basic, Advanced, Elite and Ultimate factory recipes upgrade the prior machine. Test upgrade transfers with full slots, stored energy and work in progress.

### Combining and sawing

The December 14 review counted recipe types throughout CORE under `data/mekanism/recipe`. Both machines and their eight factories now use the supplied crafting grids. The catalog contains all 82 combining and 124 sawing jobs.

- **Combiner.** Start with the Elite circuits, reinforced alloys, stone crafting materials and steel casing in `combiner.json`. The 53 jobs in `combining/` and the 29 ore jobs in `processing/` all consume two item inputs. Reserve the second stack for each busy lane. Test simultaneous completion, a blocked output and removal of the second ingredient. Keep the quantities specific to the metal. For example, the ordinary iron ore recipe takes eight raw iron and one cobblestone, while copper takes twenty raw copper and one cobblestone. Check the returns through mining, crushing and enrichment.
- **Precision Sawmill.** Start with Basic circuits, infused alloys, iron and a steel casing in `precision_sawmill.json`. Of 124 base jobs in `sawing/`, 40 produce a single output, 46 always produce a second output and 38 roll a chance. Preserve the result across an output blockage and reload. Keep the 316 optional recipes under `compat/` separate until their providers are available.
- **Keep distinct recipes for the two sawmills.** Eleven input IDs match the existing Jugcraft sawmill exactly. For the ten shared log and stem tags, CORE gives a 25% sawdust chance and the existing sawmill gives 50%. For planks, CORE gives six sticks and a 25% sawdust chance. The old machine gives three sticks. Check these in gameplay and in JEI before changing any old crafting route.

## Retiring machine recipes

Remove the normal and alternate crafting recipes that produce an obsolete machine. Keep recipes that run inside it. Existing owners can keep using, breaking and placing their machines. Point new players to the replacement in the handbook.

The [four shared machines](../features/machine-consolidation-playtest.md) already cover these jobs. Their five specialist predecessors can no longer be crafted in the local build.

| Retired crafting output | Build this instead |
| --- | --- |
| Acid Concentrator | Concentrator |
| Biogas Cleaner | Gas Scrubber |
| Digestate Separator | Filter Press |
| Chloride Drying Oven and PTFE Sintering Oven | Industrial Oven |

Remove each old crafting recipe as its replacement becomes available. The local Steam Generator now uses the Heat Generator. Large bio and gas generators accept their new or saved predecessors. The retired expanded Bio Generator recipe is also gone. One-for-one appearance swaps still require an existing machine. Check for recipes that consume the old machine as an ingredient and give those crafts a working route first.

| Earlier machine | JUGANISM replacement and status |
| --- | --- |
| Coal Generator | Heat Generator. Old craft retired. |
| Electric Furnace | Energized Smelter. Old craft retired. |
| Crusher | JUGANISM Crusher. Old craft retired. |
| Bio Generator and Gas-Burning Generator | Corresponding GENERATORS machines. Old craft retired. |
| Circuit Assembler | Metallurgic Infuser for first circuits. Assembly and Integration Tables share the full 13-job catalog. Old craft and reverse conversions retired. |
| Chemical Infuser | JUGANISM Chemical Infuser for the three CORE jobs. Either version builds the Bulk Chemical Infuser, which keeps all 16 original jobs. Both old crafts retired. |
| Chemical Oxidizer | Use the JUGANISM Oxidizer for one-item conversions. Either version builds the Bulk Chemical Oxidizer, which retains the four original oxygen-fed jobs. Both old crafts retired. |

## Where the ten folders fit

| Supplied folder | Recipe files | Role in the rework |
| --- | ---: | --- |
| CORE | 2,215 | Start with osmium, infusion and enrichment. Add the remaining processing lines, factory tiers, storage and transport in stages. |
| GENERATORS | 35 | Heat, Bio, Gas-Burning, Solar, Advanced Solar and Wind are in the workshop. The Industrial Turbine can use steam from the CORE boiler and both reactors. Fission, fusion, their fuel processing and the two suit generators complete the supplied recipe list. |
| USERINTERFACE | 0 | [JEI operation pages](../features/juganism.md#looking-up-machine-operation-in-jei) show fuel rates, pump results, turbine steam, waste and fusion fuel choices. |
| ENGINEERING | 108 | The Alloy and Circuit Forges use the Infuser and Basic Circuits. The first 22 inputs cover both forges, eight factories and their processing chains. The next 18 inputs cover the Petrogenic machines, modules and 13 rocks. Two more inputs cover the pipe-fed Industrial Fluid Pump and area-draining Quantum Digital Pump. Nine more cover the receivers, pad, controller, tablet and both conversions. One more adds the Radioactive Quantum Entangloporter. The Quantum Digital Miner and its Companion bring the total to 54. The guide, distributor, controller, constructor and portable teleporter add five inputs. The refinery adds 22 and the clocks add seven. The other 20 require optional expansions. |
| MM | 503 | [Planting and recycling](../features/juganism.md#growing-crops-indoors) use the existing factory lanes and upgrade slots. The collector feeds the [UU-Matter and replication](../features/juganism.md#uu-matter-and-replication) route. The five sample tags and four fluid costs come from the MM data maps. [Mid and Max tanks](../features/juganism.md#larger-chemical-tanks) use the supplied shapes and 14 upgrade recipes. The [Wireless Charging Station](../features/juganism.md#wireless-charging-station) charges the owner and a docked item. The [transmitter and Connector](../features/juganism.md#wireless-transmission-station) use MM rates for five resources. Nine more [chemical and food lines](../features/juganism.md#chemical-and-food-factories) add 36 factories through Ultimate. Silver adds 21 processing jobs and checks 12 existing heat and storage routes. The six [large processors](../features/juganism.md#large-processors) use a shared 3 × 3 footprint. The [four large generators](../features/juganism.md#large-generators) and [machining lines](../features/juganism.md#cnc-machining-and-pressing) connect to cooling, steel, HDPE and circuits. |
| CRAFTER | 1 | [QIO Autocrafter](../features/juganism.md#qio-autocrafter) uses the supplied crafting grid, block art and active light. Link a private dashboard, preview a chain and queue up to 24 jobs. |
| SCHEMACANNON | 1 | Build from a Jugcraft Survey Stake. Use the Blueprint Table in the supplied pattern and keep the Energy Tablet charge. |
| ADDITIONS | 1,114 | [Construction and field gear](../features/juganism.md#hdpe-construction-and-field-gear) covers the 542 shaped and 50 shapeless recipes, 18 enrichment jobs, 288 painting jobs and 216 pigment recovery jobs. Nine radio channels carry in-game text. Voice is deferred. |
| TOOLS | 87 | [Workshop equipment](../features/juganism.md#workshop-equipment) adds four full sets and six shields. Keep bronze and steel knight armor and all existing item IDs. The importer checks every supplied recipe. |
| WEAPONS | 16 | [Meka weapons and Magnetizer](../features/juganism.md#meka-weapons-and-magnetizer) includes four parts, three weapons, the wireless charger and eight Modification Station units. |

## Compatibility and validation

- The 2,250 CORE and GENERATORS recipe files contain no Create ingredient. Keep two fluid compatibility tags and six conditional MM integrations outside the active tree. The [Blueprint Builder](../features/juganism.md#blueprint-builder) takes a Jugcraft Blueprint Table in place of the supplied `create:schematicannon`. Its input comes from a Survey Stake. Create-style engineering is unchanged.
- Reconcile Forge and NeoForge tags, result formats and conditions individually with the current Fabric recipes. Enable only integrations that have a supported provider. Validate yields across the [existing ore routes](../features/ore-processing.md) and test reversible conversions for resource duplication.
- Verify a fresh player can follow both guide entry points to the same first circuit. Test an upgraded save with stocked machines and existing circuits. Check full outputs, interrupted power, switching infusion material, restart, hopper input and two players sharing a machine. Run a base generator through a cable and battery into an expansion machine, then reverse the producer and consumer roles. Account for stored energy on transfer, cancellation and reload. Compare loaded tick time with the current workshop.
- See the [implementation and test record](../features/juganism.md#verification) for local progress. The December 14 pass verified JEI on a client and compared 108 smelting lanes per setup. Player pacing, live deployment and a complete expansion compatibility pass are still open.

### MM coverage and remaining work

The importer reads 228 of the 503 supplied MM recipes, including all standalone jobs. The remaining 275 are optional compatibility recipes. Keep the six Create-related recipes outside this rework.

The large processors use the supplied body, active panel and window sheets. The Pigment Mixer spins its shaft while running. The Large Antiprotonic Nucleosynthesizer displays a rotating core during synthesis. The large separator keeps the existing cost per split to preserve hydrogen energy balance.

### MM generator and machining dependencies

Implemented locally December 24, 2026 by OpenAI Codex (GPT-6). The three supplied large generator grids use GENERATORS and store their charge in Jugcraft JE. The import checks the parts against the supplied files. The heat and gas machines use the supplied storage sizes and fill curves with the same fuel value per mB as the smaller Jugcraft machines. Wind follows the supplied 2,250,000 to 3,750,000 range. The 7 × 7 base supports a single controller. The clearance check uses loaded chunks only.

MM provides the Solar Heat Generator, water rules and reflector slots without a crafting grid. The owner chose a late-game upgrade of the Large Heat Generator using Advanced Solar Generators and Reflectors. This local recipe preserves JE, rejects full tanks and worn panels, and preinstalls the four new Reflectors. Salt and silver must be available. The thermal model uses the supplied 10,000 heat capacity, 15 K gain per reflector at full intensity, 1,400 K conversion point, 242,820 K rating and 50,000 K wear threshold. Jugcraft uses a 300 K ambient baseline and the local sodium boiler loop.

The Rolling Mill, Lathe, Stamper and Presser now have all 20 machine and factory grids. Of their 65 compatibility tasks, 16 have a matching local ingredient and product, including seven network parts. Other jobs use existing Jugcraft yields for wires, beams, shaft blanks, plates, HDPE, circuits and processors. The direct MM Reflector recipe takes three silver ingots, three plain glass panes and three HDPE sheets. No separate integration is needed to play. See [machine instructions](../features/juganism.md#cnc-machining-and-pressing).

## Source record

The owner supplied the ten JUGANISM folders as edited technology references with earlier identifiers retained during testing. The local archive preserves 17,055 files with SHA-256 verification. All 4,080 recipe IDs were distinct. Of these, 1,000 have explicit top-level conditions. The older owner catalog contains byte matches for 225 files. All JSON and animation metadata parsed. No supplied programs ran.

The original intake was December 12, 2026. The local review folder `jugcraft-juganism-dec12` holds the source archive, file and recipe indexes, and an offline workshop comparison. Its icons come from CORE under `assets/mekanism/textures/item` and `assets/mekanism/textures/block/enrichment_chamber/front.png`. Key evidence is in CORE under `data/mekanism/recipe` in `control_circuit/`, `chemical_conversion/`, `processing/`, `factory/` and `metallurgic_infuser.json`, plus GENERATORS under `data/mekanismgenerators/recipe/generator/heat.json`. The comparison covers the opening route. The [import ledger](../../tools/data/juganism-import.json) lists the specific CORE and GENERATORS inputs for the December 14 build. The working tree now covers all nine processing families through Ultimate, a separate Electrolytic Separator, the five-ingot lines, thermal evaporation, heat distribution, induction storage, HDPE, pigments, automated crafting, sorting, field tools, [steam power](../features/juganism.md#build-a-small-steam-line), food storage, fluid placement, alarms and reinforced wings. The reactor-specific reactions and the first ENGINEERING factories are now available. The [backlog](../TODO.md#juganism-technology-rework) tracks the remaining work.

### ENGINEERING expansion order

The December 21 comparison covers all 108 ENGINEERING files. The importer checks 88 directly. These include both Supraquantum recipes. Jugcraft includes GENERATORS, so the laser recipe applies. The comparison also verifies the inactive structural glass alternative. Run `python tools/juganism.py "<owner JUGANISM directory>" --review` to check the source again. A different gate or unrecognized grid type goes to review.

| Optional expansion | Files | Prerequisites |
| --- | ---: | --- |
| Mekanism Extras | 12 | Four Radiant builds and eight jobs. The Absolute, Supreme, Cosmic and Infinite cubes and the Radiance, Thermonuclear, Shining and Spectrum chemicals are missing. Check the first Absolute circuit before exposing the first machine. |
| Evolved Mekanism | 8 | Four Exoversal builds and four jobs. Supply Overclocked, Quantum, Dense and Multiversal cubes and circuits, plus that expansion's uranium, better gold and plaslitherite. The second job also takes antimatter. |

Neither expansion is in the supplied folder. The source guide explicitly makes each line conditional. Keep Ultimate playable without either add-on. The native checker rejects accidental recipe outputs for those eight machines. Preserve Create-style engineering independently.

#### Time Overclockers

Implemented locally December 21 by OpenAI Codex (GPT-6). The [guide](../features/juganism.md#time-overclockers) lists supported targets. Only opted-in production code and nine specific plants receive work. This deliberately narrows the original general ticking behavior. No extra entity ticks, furnace callbacks, random block callbacks or chunk tickets. Use the refinery controller as the identity of the entire structure.

The global defaults are `juganism.overclock_budget=20000`, `juganism.overclock_speed=1024`, `juganism.zone_speed=16` and `juganism.zone_targets=256`. Zero budget disables work. Speed caps round down to a supported step. Across all levels the scan limit is 8,192 cells and the target check limit is 2,048 per tick. Each digital machine examines up to 512 cells and rotates through up to 64 targets per turn. Moving it keeps the filters but clears the private link and stops it.

The isolated tests compare a nine-lane Infuser to normal operation through energy exhaustion. They also cover real Forge laser time, fluid residues, food containers, fuel, redstone, two clocks, ownership and the crop ceiling. A production-only sample of 20,000 extra ticks across 20 nine-lane smelters took 3.616, 1.160 and 0.491 ms in three separate runs. These measurements exclude scanning, networking and the rest of the server tick. The private survival client confirmed 6,200 JE/t for two x32 faces and 3,000 JE/t for two x16 zone matches.

#### Quantum Miner control and survey

Implemented locally December 21 by OpenAI Codex (GPT-6). See the [Miner and Companion](../features/juganism.md#quantum-digital-miner-and-companion) for the search, library, filter priority and backfill controls. The client indexes up to 768 items per tick while Search is open. The server checks each selected ID and selector again. The casing update sends only the current public fault code. The private survival test edited the radius, searched, restored a named list, preserved the output link and cleared a low-power warning.

Only an active, powered, anchored Quantum Miner can request distant terrain. Keep previews and relocation free of tickets. Request at most one new remote chunk per ten server ticks. Use a loading-only ticket with a 45-tick expiry and check readiness without joining a chunk future. Stop renewing after 200 ticks waiting for terrain. Check owner presence, bounds and land before loading, then check the actual target before mining and before committing the final payment. The tests cover negative and clipped chunk edges, saved column order, shared ticket limits, protected inputs and rejection of stale edits.

#### Quantum Ore Refinery

Implemented locally December 21 by OpenAI Codex (GPT-6). The [player guide](../features/juganism.md#quantum-ore-refinery) covers the Constructor and hand builds, each port and the cost of a job. All 22 parts use ENGINEERING input grids. The four processing tables for each of 28 inputs come from the existing ore line. For gems without a complete chain the higher yields scale from the enrichment output, using the metal line's chemical cost, doubled for diamond and emerald. The first tier looks up actual furnace recipes. JEI shows the default recipes.

A private client built the line, switched the level during a batch and delivered products through a barrel when the selected QIO network was offline. All 174 required tests in the combined workshop run passed. The server checks include energy rounding at all 45 speed and tier combinations, partial deliveries, transaction rollback, a broken frame, the miner preset and changing owner during a saved job. Only the controller schedules work. It keeps the same positions and links across successful checks and never forces chunks.

#### Quantum Portable Teleporter

Implemented locally December 21 by OpenAI Codex (GPT-6). See [travel and server settings](../features/juganism.md#quantum-portable-teleporter). The upgrade keeps stored JE, frequency and custom name. Private channels use the existing loaded gate index. Coordinates and random destinations use two short server-wide ticket slots. The server rechecks the held remote, confirmed destination, permissions, headroom, charge and cooldown before travel.

The combined workshop run passed 163 required tests. An isolated survival client used all three modes, waited out a fourth check and then jumped through a Nether gate after checking again. The four paid trips took 770 million JE in total.

#### Precision Multiblock Constructor

Implemented locally December 21 by OpenAI Codex (GPT-6). The [Constructor](../features/juganism.md#precision-multiblock-constructor) uses the supplied two-block model and recipe. The server computes the same plan as the hologram. Native assembly rules govern the eight available structures. Start with a clear work area and a complete supply, or run Check on a partial structure first. Port positions follow the plan, with individual mode controls. Add the refinery plan when its blocks and validation are available.

All 152 required server tests passed in the combined workshop run. Nine Constructor tests cover layout rotations, actual assembly and recovery, occupied sites, supplies, power, packed settings, rotation, repair and refusal to take apart a filled tank. A private client built and dismantled a 5 x 7 x 5 boiler. Large previews sample missing blocks to bound rendering cost. The server checks every position.

#### Precision Upgrade Controller

Implemented locally December 21 by OpenAI Codex (GPT-6). The [controller walkthrough](../features/juganism.md#precision-upgrade-controller) covers vault inputs, target counts, returns and power. The controller uses the supplied recipe, active and inactive models, native JE and existing machine slots. Its two vault pages cover ten upgrade types. The owner's access is checked at both ends on each move. Packed controllers drop as a single item.

The server suite passed 144 required tests. New cases cover a mid-job claim change, exact vertical radius, transaction rollback, overflow, competing controllers, redstone, a fast battery-powered scan, per-type settings, packing and stop. A private client scanned six machines, installed eleven Speed Upgrades, reclaimed one and displayed the local range.

#### Precision Logistical Distributor

Implemented locally December 21 by OpenAI Codex (GPT-6) alongside the craftable Engineering Guide. The guide opens the available machine chapters directly. The top row uses Reinforced Alloy, Elite Circuit and Reinforced Alloy. Put Steel Casing between two Elite Logistical Transporters. Put a Logistical Sorter between two Reinforced Alloys on the bottom row.

Direct and piped routes now accept one parent transaction for **Wait for all**. Only a complete delivery advances the fairness counter. Existing sorters keep independent transactions. The native menu uses a diagram of six faces. The placed block displays the supplied port overlays.

The local server run passed 137 required tests including the guide recipe. The machines-only run passed 136 before the guide recipe test was added. A private client opened the guide and both distributor modes.

| Check | Expected behavior |
| --- | --- |
| Fresh placement | Nine slots. Input at the back, three horizontal outputs, top and bottom closed. Accept pushes only. Hoppers cannot extract. No JE cost. |
| Weighted routing | Send 64 identical items as 32, 24 and 8. Repeat as single items. Balanced mode retains the saved weights. Changing a face, mode or count resets the turn. |
| Blocked route | With the last outlet full, waiting mode leaves all 64 items in place. Retry with two paths sharing one nearly full chest. With waiting off, redistribute refused items and keep any remainder. |
| Combined input and output | Remember the incoming face for each lot, including identical items from different sides. Never return a lot to its own combined port. Check this after rotating, packing and placing again. |
| Timing | Alternate item variants each cycle. Limit one cycle to nine stacks of one variant. Check 40 ticks normally and four with eight Speed Upgrades. A redstone stop accepts inputs, a pulse allows one cycle and disabling the device stops both directions. |
| Configuration | Use the supplied port overlays. Preview 1 to 99,999 items without moving stock. Retain at least one share per active output. Reopen after packing to verify counts, ports, inventory, upgrades and the wait switch. |

### CORE and GENERATORS recipe review

On December 24 the import review covered all 4,080 recipe files. Of the 2,215 CORE files, 1,592 match imported inputs, 51 use existing material routes, three retain local behavior and 569 refer to biome packs outside the workshop. All 35 GENERATORS files match. USERINTERFACE supplies art for JEI and has no recipe folder.

Across the nine folders with recipes, 3,162 files match the input ledger. The remaining entries cover the 54 shared or deliberately different CORE files, 844 optional integrations and 20 recipes for the two missing ENGINEERING expansions. Count each tomato source in the review even though the two matching planting recipes share one in-game entry.

The [network processor line](../features/juganism.md#network-processors) reuses the installed storage network parts. CORE supplies 56 network recipes and 12 kitchen cuts. MM adds seven processor recipes, four unique farm crops and ten Concordance crops. Check silicon, agriculture and Concordance separately. With those features disabled, the base workshop must still load and the basic circuit must still be obtainable.

Run `python tools/juganism.py "<JUGANISM folder>" --review` for a read-only CSV comparison against the import ledger. Filter by **Review for equivalent** to look for recipes already covered by Jugcraft or still to implement. A separate **Shared material route** label points to 51 existing Jugcraft recipes. The comparison checks the ordinary materials, counts and cooking times. Local experience rewards and tag coverage can differ. The shared routes stay outside the import ledger. The importer now reads the values of 23 material conversions and both redstone energy conversions directly. All 35 GENERATORS recipes now match, including the two MekaSuit generator units, fusion shell and fuels. **Matches input** verifies the source bytes. Test the machine in game to confirm its behavior.

The **Retained Jugcraft behavior** rows cover three source files with deliberate differences. The report checks both the incoming recipe and its local counterpart. A changed ingredient or yield goes back into review. The workshop tests exercise these routes with and without optional metals and salt.

- A salt block packs and unpacks nine salt. CORE would pack four and enrich the block back to four. Keeping a single ratio avoids duplicating salt by unpacking a four-item block. The Crystallizer now makes one salt from 15 mB of brine vapor.
- CORE's `crushing/biofuel/crops.json` turns a poisonous potato into two Bio Fuel. The workshop Crusher keeps the existing Grin Powder recipe. Other Bio Fuel crops remain available.

Keep [retired crafting routes](#retiring-machine-recipes) closed and preserve old block entities. Keep expansions and Create-style engineering separate.
