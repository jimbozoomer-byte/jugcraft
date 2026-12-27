# Jugcraft TODO

## December 12 — Player feedback after Wayfarer

### Overworld combat and armor recovery

- [x] Keep [player weapons PvE only](features/juganism.md#player-combat). Check other players outside claims with vanilla PvP enabled. Include deflected projectiles after logout, End Crystal knockback, pets and harmful status effects. Preserve healing and fights against hostile creatures.

- [x] Investigate reports that a single Bluff can kill a player in two hits. Reproduce in full diamond armor, log damage from direct hits, fissures and stone spikes, and check whether attacks overlap. Tune and retest the encounter.
- [x] Build the [Overworld spawn inventory and contact tests](features/overworld-combat.md) and reproduce the Bluff issue on a survival player with full diamond armor.
- [x] Reduce wild Weald Walker retaliation against players and check all four variants on Hard. Keep their original damage against monsters and preserve player-owned guardians.
- [x] Reduce the Shadow and Immortal bursts, the Umvuthana Raptor counter and the rate of repeated Wilden contact hits against players. Check [Hard difficulty with full diamond](features/overworld-combat.md) and attacks against other mobs.
- [x] Prevent the [Plunderer cannon and Wilden Guardian](features/overworld-combat.md) from dealing rapid bursts through full diamond. Check the Ice Spider's emergence, grapple, freeze and release separately. Keep vanilla mob behavior unchanged.
- [x] Check the [wounded Immortal in a storm](features/overworld-combat.md#outdoor-lightning-and-solo-hunting-encounters), Glacial Hunter and wolf separately, submerged Skelewag and provoked Tusklin.
- [x] Repeat the full-diamond contact survey for all 249 natural Jugcraft entries and [test ten more solo situations](features/overworld-combat.md#crews-spellcasters-and-ongoing-effects), including ranged spells, poison, slowing bites and attacks before reinforcements arrive.
- [x] Cover all 34 hostile-contact types in the natural Jugcraft spawn roster with timed tests. Include [cave chases and charged strikes](features/overworld-combat.md#cave-chases-and-charged-strikes) alongside the earlier attacks.
- [x] Include the cavern regions and time all 46 natural Jugcraft hostile contacts. Check the [Magehunter and merged Ferrouslime](features/overworld-combat.md#latest-result) against players and iron golems. Keep vanilla and boss combat unchanged.
- [x] Time all 284 non-boss Jugcraft mobs on the natural Overworld roster. Include touch damage, provoked animals and peaceful controls. Keep vanilla behavior and boss encounters unchanged.
- [x] [Audit solo Overworld encounters](features/overworld-combat.md#latest-result) on Hard in full diamond. Include mounted pirates, special attacks and ongoing effects. Keep vanilla and bosses unchanged.
- [ ] Check unusual event and structure loadouts, moving ships and attacks that summon reinforcements in a shared world.
- [x] Automatically re-equip the armor worn at death when a player clicks their gravestone or buys that inventory back from [Death’s Office](features/deaths-office.md). Test both paths with empty slots, replacement armor already equipped and a full inventory. Preserve equipped replacements and account for every recovered piece exactly once.

### Water and ice racing

- [x] Reproduce water stopping at land-claim boundaries. Check flow in both directions between claimed and unclaimed land and between neighboring claims, with the same and different owners. Restore legitimate flow while preserving protection against flooding other players’ builds.
- [x] Investigate jolly_duck’s report of a boat ejecting its rider after about 29 blocks of ascent in a water elevator. Vary height and ascent speed to isolate the cause. Let a rider stay seated for the full climb and exit onto the candy cane section of the [ice boat track](features/ice-racing.md). Verify on a server with a climb well above 29 blocks.

### JUGANISM technology rework

- [x] Catalog the ten supplied folders and [compare the three starter circuit routes](plans/juganism.md). Record the December 13 decisions on appearances, power, retirement and expansion scope.
- [x] Implement the [JUGANISM workshop](features/juganism.md) with osmium, heat, metallurgic infusion, four tiers of circuits, steel, enrichment, crushing and smelting. Update First builds, the Field Guide and JEI entries.
- [x] Port the supplied artwork for these machines, the first 16 processing factories, four cable and cube tiers, bio, gas and both solar generators. Test the machine screens and active models in Minecraft.
- [x] Connect the workshop to the existing JE network. Check adjacent power, cables, Energy Cubes, tablets, full outputs, two viewers and saved work.
- [x] Retire the Coal Generator, Electric Furnace, Crusher, Bio Generator and Gas-Burning Generator crafting routes. Update the Steam Generator and large bio and gas generator inputs.
- [x] Add the Purification Chamber, Osmium Compressor, Chemical Injection Chamber and their 12 factories. Test three- and four-ingot routes alongside existing ore processing.
- [x] Add Speed and Energy Upgrades, the Electrolytic Separator, wind power, four tiers each of Bins, Fluid Tanks and Chemical Tanks, and item, liquid and gas lines. Test pull settings, redstone pauses and stored contents.
- [x] Add the 15-page JUGANISM chapter to the Engineer's Handbook. Verify the recipes and matching machines with JEI installed. Compare 108 idle and busy smelting lanes in the [local test record](features/juganism.md#verification).
- [x] Reopen a copy of a stocked December 13 workshop in a fresh December 14 client. Verify the nine paid jobs, remaining power and redstone balance across the upgrade.
- [x] Add search to both handbooks. [Test the first circuit](features/juganism.md#december-21-workshop-checks) from the listed raw materials using the packaged recipe grids. Check a private miner library across two game processes.
- [x] Test [the first circuit and the automatic glass line](features/juganism.md#december-25-local-workshop-checks) in an isolated survival world. Check the osmium hint at the edge of older terrain, time the stocked start with real smelting, and take two sand from a chest through a powered line into a bin.
- [x] Expand the workshop controls with Energy Cube charging trays, tank bucket mode, separate Sawmill and Planting Station outputs and sorter batch limits. Test transfers after a chunk reload.
- [x] Add [Run on pulse](features/juganism.md#configure-machine-sides) to processors. Verify one operation per loaded lane, held signals, reloads, overclocking, jams, automatic output and Configuration Cards.
- [x] Name all 16 private QIO frequencies, show occupied space, and switch directly from a placed or portable dashboard. Keep ingredients on the grid and check player isolation.
- [x] Add [crafting on both QIO dashboards](features/juganism.md#craft-in-qio) with three grids, optional refill and recipe transfer from JEI. Test exact matches, returned containers, limited inventory space and channel changes.
- [x] Pin [First builds supplies](features/juganism.md#your-first-basic-circuit) while gathering. Check mixed planks, live counts, manual routes and the completed list on the compact client.
- [x] Build dry Survey Stake plans with the [Blueprint Builder](features/juganism.md#blueprint-builder). Use the Blueprint Table in the recipe, preserve tablet charge, and check optional storage, drone reservations, permissions and recovery after a pause.
- [x] [Plan JUGANISM batches](features/factory-lines.md#plan-a-juganism-batch) with the Energized Smelter, separate solid and pipe routes, accurate bonus odds and reusable dies. Replace the retired furnace in the Sun furnace drawing.
- [x] Teach 38 recipes in 19 stages. Check [recipe discovery](features/juganism.md#recipe-discovery), familiar part names in both books, JEI and QIO, and custom station jobs that have no vanilla grid.
- [x] Lock bins through empty stock, filter by item tag in the Logistical Sorter and reserve ingredient slots on the Formulaic Assemblicator. Verify the controls in the game.
- [x] Measure [cable and QIO performance](features/juganism.md#cable-and-qio-performance) with full, idle, blocked and transferring systems. Check stock and power totals.
- [x] Connect Structural Glass, Reactor Glass and Laser Focus Matrix textures. Test reactor control and monitor settings at the Logic Adapters.
- [x] Pin supply counts for [Four more circuits](features/juganism.md#four-more-circuits) and [Stock the glass line](features/juganism.md#your-first-automated-line) from both books. Connect the first circuit directly to the next shopping list.
- [x] Give the Meka-Tool independent blasting and farming widths. Verify both settings at the Modification Station and after reopening.
- [x] Route QIO exports through Logistical Transporters and alternate between destinations. [Reopen a running line](features/juganism.md#restarting-a-working-line) to check pulse payments, cargo, labels, bin locks, tag filters and reserved supplies.
- [x] Make charged and empty equipment appear separately in JEI and keep the same recipe lookup. Test the other 84 creative variants from tools, facades and brewing.
- [x] Show the six cables behind the glass line in both books and explain the [local power balance](features/juganism.md#meter-and-factory-checks) in the processor and factory screens.
- [x] Verify [production after interruptions](features/juganism.md#interrupted-production-lines) with an osmium line through QIO and an iron slurry line with a water shutoff. Check exact yields and remaining JE.
- [x] Recheck guest permissions on [open workshop menus](features/juganism.md#shared-machines-and-upgrades) and correct the guide for catalyst beds, fuel recovery and large generator upgrades.
- [x] Close the [hydrogen power loop](features/juganism.md#hydrogen-across-machine-families) between upgraded separators and JUGANISM gas burners. Check the bill for water and a speed change halfway through brine.
- [ ] Playtest the opening with new and experienced players. Check travel to fresh terrain from established towns, time to the first circuit and whether players can build a working line using the handbook and JEI.
- [x] Add the [Combiner and Precision Sawmill](plans/juganism.md#next-processing-machines), all eight factories, 82 combining recipes and 124 sawing recipes. Test secondary outputs, automation and power per lane.
- [x] Add the Chemical Infuser, reversible Rotary Condensentrator and Chargepad. Connect the Infuser to four-ingot processing and test power loss and blocked outlets.
- [x] Add the Electric Pump, the six-metal five-ingot line, the 22 Chemical Oxidizer recipes and infusion by tube. Verify raw storage blocks, Silk Touch ore, alternate copper and dirt feeds and the four legacy Bulk Oxidizer jobs.
- [x] Add Personal Chests and Barrels, Dynamic Tanks, glass and valves. Test ownership, retained contents, resizing and blocked ports.
- [x] Build the Thermal Evaporation Plant and run water through brine and lithium to Lithium Dust. Test full and undersized rebuilds and both JEI configurations.
- [x] Use Lithium Dust for Induction Cells and Providers. Share transfer limits between ports, keep stored JE through upgrades and expose capacity in game.
- [x] Heat the plant with furnace fuel or adjustable JE. Use all four tiers of Thermodynamic Conductor. Test shutoff, loss of a connection and a tower without solar panels.
- [x] Add the Pressurized Reaction Chamber, substrate, ethene, HDPE and gasification. Verify both outputs before committing a batch and run the Gas Burner on ethylene and hydrogen.
- [x] Verify both reactor pellet jobs in the Pressurized Reaction Chamber with real inputs, blocked outputs, exact JE and waste, and saved progress.
- [x] Cover the Crusher, Enrichment Chamber and Injection Chamber recipes for building materials, gems, dyes and ancient debris. Check the three gases side by side in a factory.
- [x] Add the Pigment Extractor, Pigment Mixer and Painting Machine. Preserve banner patterns and check all 370 color recipes.
- [x] Teach the Formulaic Assemblicator to repeat a recorded crafting grid. Handle full outputs, returned containers and redstone stops.
- [x] Add the Logistical Sorter and special transporters. Check sample filters, colored routes, overflow, redstone, claim boundaries and round robin.
- [x] Filter heavy water, separate deuterium and cover 13 reversible liquid and gas pairs. Test both rotary directions and the exact JE boundary.
- [x] Add the Gauge Dropper, Configuration Card, Dictionary and Network Reader. Check transfers with partial tanks and menu access with two players.
- [x] Connect a Thermoelectric Boiler and an Industrial Turbine. Check heat input, valves, blades, coils, vents, condenser returns, JE transfer and safe disassembly.
- [x] Add the Nutritional Liquifier and Canteen, Fluidic Plenisher, Industrial Alarm, colored rails, bin packing and emptying, and card clearing. Check returned bowls, claim permissions, signal changes and partial stacks.
- [x] Reinforce Elytra with HDPE, retain previous wear and enchantments and check the grounded state and repairs.
- [x] Add private QIO frequencies with twelve-bay drive arrays, searchable dashboards, filtered imports and exports and a redstone stock monitor. Verify the same stock after reopening the world with one mounted drive and one in a player inventory.
- [x] Build powered Teleporters and a Portable Teleporter. Check two frame orientations, blocked exits, JE payment, arrival protection and an Overworld to Nether trip.
- [x] Add Quantum Entangloporters with private storage, per-resource output directions and a five-row control screen. Check a Nether to Overworld transfer and old connection handles.
- [x] Bring the scuba set, Free Runners and hydrogen Jetpacks into the workshop with CORE gear models. Check gas transfers, JE landing costs, armored upgrades, hover and landing.
- [x] Add the Seismic Vibrator and Reader with paid, permission-checked depth and ore views in the same chunk.
- [x] Add all 13 [Robit finishes](features/juganism.md#paint-robit), track animation, the Allay delivery unlock and paint previews. Retain the finish when saving and packing.
- [x] Deploy a Robit at a Chargepad. Test owner access, cargo, pickup, follow, Craft, Repair, the separate smelting slots, returning home and packing.
- [x] Add the Digital Miner with a placement preview, charge and output checks, radius, depth, ore samples and Silk Touch. Verify save and reload, a changed target and a blocked delivery.
- [x] Add uranium to the ore lines. Add the Centrifuge, Solar Neutron Activator and both pellet routes. Check shade, darkness and power.
- [x] Connect [fission power](features/juganism.md#fission-power-and-drive-upgrades) to the turbine. Test redstone, full outlets, safe removal and barrel contents.
- [x] Add the portable QIO dashboard and the Hyper-Dense and Time-Dilating Drive recipes. Require empty ingredient drives.
- [x] Complete the [SPS and Supermassive Drive route](features/juganism.md#from-polonium-to-antimatter). Check coil direction, direct and remote JE supply, interrupted payments and empty drives.
- [x] Add the 21 Antiprotonic Nucleosynthesizer conversions. Verify inputs, protected custom items, full outputs and saved progress.
- [x] Pack and unpack ordinary blocks and single containers with a Cardboard Box. Protect claims, closed loot, locks and nested storage.
- [x] Add the [Atomic Disassembler and Meka-Tool](features/juganism.md#atomic-disassembler-and-meka-tool), four MekaSuit pieces and a powered Modification Station. Check all twelve initial units, paid work, capacity, server inventory synchronization and worn meshes.
- [x] Build [fusion power](features/juganism.md#fusion-power) with both fuel routes, laser ignition, control panel, steam recovery and power output. Bring in both GENERATORS suit units.
- [x] Read the infusion and redstone power amounts from CORE. Add [a first circuit without a generator](features/juganism.md#a-first-circuit-without-a-generator) with explicit redstone clicks on the JE meter.
- [x] Check 51 shared material routes with real recipe lookups. Link the matching native recipes in the [source comparison](plans/juganism.md#outstanding-source-review).
- [x] Verify the salt and crop differences and restore the brine, fuel, sulfur and five remaining reversible Rotary conversions. Exercise reactor sodium cooling with a boiler, a tube and blocked returns.
- [x] Add six Meka-Tool units for attacking, farming, shearing, blasting, vein mining and teleporting. Keep claim checks and test paid actions.
- [x] Fit powered flight, automatic meals and the five movement units. Test the original folded and extended meshes in a private window.
- [x] Finish the [CORE and GENERATORS recipe review](plans/juganism.md#core-and-generators-recipe-review). Run the workshop tests on a clean build and repeat with the optional features off.
- [x] Add the lead suit, radiation instruments, purification, suit colors and Guardian beam protection. Test mixed armor, module removal and dose readouts.
- [x] Connect the Laser Amplifier and Tractor Beam. Add Chemical, Muffling, Anchor and Stone Generator upgrades, a bounded Dimensional Stabilizer, Electric Bow and Flamethrower.
- [x] Add the Security Desk for shared personal storage and the Oredictionificator for preferred material forms. Test revocation, land permissions, filtered transfers and named items.
- [x] Add the supplied ENGINEERING Alloy and Circuit Forges and their eight factories after the first Infuser. Check batch costs, blocked outputs, paid work, retained contents, JE and automation. Keep Create-style engineering separate.
- [x] Build the Petrogenic Synthesizer and eight-line Synthesis Plant. Match the supplied stone recipes, costs and ports. Check outages, output backpressure, teardown and the two production modules.
- [x] Add the Industrial Fluid Pump (`quantum_fluid_pump`) with the Source Stabilizer and the Quantum Digital Pump. Check source rules, claims, unloaded chunks, precise fluid accounting and tank limits.
- [x] Add the four Quantum Energy Receivers and Quantum Chargepad. Verify the supplied transfer rates, target selection, item priority and private frequency handling.
- [x] Add the Network Controller and handheld Tablet with two-way conversion. Check device counts, transaction rollback, private readings and monitoring without chunk loads.
- [x] Connect the Radioactive Quantum Entangloporter. Test loaded endpoints, paid transfers, protected inventory and the break lock.
- [x] Add the [Quantum Digital Miner and Digital Miner Companion](features/juganism.md#quantum-digital-miner-and-companion). Keep large surveys bounded and preserve owner checks for remote control and relocation.
- [x] Add the [Precision Logistical Distributor](plans/juganism.md#precision-logistical-distributor). Test shared destinations, weighted splits, redstone and packed settings.
- [x] Craft the Engineering Guide from a book and an Infused Alloy. Open the available chapters with native recipes.
- [x] Manage factory upgrades with the [Precision Upgrade Controller](features/juganism.md#precision-upgrade-controller). Verify vault counts, claims, packed settings and the private range preview.
- [x] Preview, supply, build, check and dismantle nine structures with the [Precision Multiblock Constructor](features/juganism.md#precision-multiblock-constructor). Check actual assembly, claims, blocked sites, retained JE and material recovery.
- [x] Craft the [Quantum Portable Teleporter](features/juganism.md#quantum-portable-teleporter) and test gates, checked coordinates, random landings, expiry, claim changes and cross-world payment.
- [x] Review [all 108 ENGINEERING inputs](plans/juganism.md#engineering-expansion-order). Keep the 20 recipes that require missing expansion materials out of crafting and JEI.
- [x] Add the [Quantum Ore Refinery](features/juganism.md#quantum-ore-refinery), its Constructor plan, JEI recipes, hand preview and miner preset. Test costs, output overflow and resuming a paid batch.
- [x] Profile [Time Overclockers](features/juganism.md#time-overclockers) alongside factory and laser acceleration. Verify six faces, zone scans, crop limits, exact JE and no double boosts.
- [ ] Revisit Radiant and Exoversal only with their expansion materials. Check first-cube and first-circuit routes before enabling the eight builds and twelve jobs.
- [x] Add [Quantum Miner controls](features/juganism.md#quantum-digital-miner-and-companion) for named lists, typed searches and per-rule backfill. Verify warning displays and the Anchor's bounded distant survey in Minecraft.
- [x] Build the [QIO Autocrafter](features/juganism.md#qio-autocrafter) from CRAFTER. Link private storage, show shortages, chain crafting and cutting, keep returned containers and test interruption, capacity and cancellation.
- [x] Connect MM [planting and recycling](features/juganism.md#growing-crops-indoors) to the workshop. Include the gas supply chain, both factory lines, harvest returns, scrap chances and the Scrap Box.
- [x] Integrate [TOOLS equipment](features/juganism.md#workshop-equipment) with existing gear. Verify paxel wear, shield decoration, repairs, smithing and the four new armor sets in Minecraft.
- [x] Add [JEI operation pages](features/juganism.md#looking-up-machine-operation-in-jei) for generator fuels, the Electric Pump, turbine steam, waste decay and fusion.
- [x] Connect the 33 MM [silver routes](features/juganism.md#from-ore-to-ingots) to existing ore, dust, ingots, furnaces and storage recipes. Check both ore variants and the refinery.
- [x] Add six MM [large processors](features/juganism.md#large-processors) and the Advanced Electrolysis Core. Check placement, external ports, daylight, charged batches, saved progress and controlled teardown.
- [x] Verify [paid work after a restart and mixed production](features/juganism.md#december-22-workshop-checks) for the QIO Autocrafter, nine-lane factories and large synthesis batches.
- [x] Finish the three [large MM generators](features/juganism.md#large-generators) and check output at full and partial load.
- [x] Add [CNC and Pressing factories](features/juganism.md#cnc-machining-and-pressing) with local jobs through Ultimate. Keep the existing Basic Circuit route and leave Create-style engineering alone.
- [x] Upgrade a Large Heat Generator with four Advanced Solar Generators and four Reflectors. Verify [Solar Heat](features/juganism.md#solar-heat-generator) tracking, coolant, wear, placement and energy retention.
- [x] Add 36 MM [chemical and food factories](features/juganism.md#chemical-and-food-factories). Cover shared tanks, in-place upgrades, hopper returns, mixed products, independent progress and JEI stations.
- [x] Add the [Wireless Transmission Station](features/juganism.md#wireless-transmission-station) with five Connector modes, per-resource rate limits, protected inputs and portable contents.
- [x] [Reopen the workshop](features/juganism.md#reopening-the-workshop) in a separate client. Check the Configuration Card, factory settings, radio, charged bow, Robit paint and unfinished QIO orders.
- [x] Continue from the first circuit to [four automatically fed circuits](features/juganism.md#four-more-circuits) with a single cable. Use the handbook recipes, check the shopping list, follow the side diagram and collect the batch in survival.
- [x] Organize the [workshop guide](features/juganism.md#finding-a-recipe-in-either-guide) into 36 topics in six groups. Link both books to the same pages and check navigation, search and recipe grids on a small screen.
- [x] Link recipe ingredients and the [wiring diagram](features/juganism.md#four-more-circuits) to their crafting pages in both guides. Restore search and scroll position when returning through nested recipes.
- [x] Add a [Configurator screen](features/juganism.md#configure-machine-sides) to all 83 workshop blocks. Check input and output roles, separate JE and fuel ports, redstone, automatic delivery, rotation, Configuration Cards and Tier Installers.
- [x] Connect 89 [network, kitchen and greenhouse jobs](features/juganism.md#network-processors) to existing parts. Verify optional recipe conditions, die reuse and JEI lookups.
- [x] Bring in all 16 WEAPONS recipes. Test the [Meka weapons and Magnetizer](features/juganism.md#meka-weapons-and-magnetizer), module fitting, beam heat, arrow draw, the 25% Arrow Velocity boost, charging limits and private power access.
- [x] Add the [Wireless Charging Station](features/juganism.md#wireless-charging-station) and check private controls, docking, separate equipment groups, stored JE and the three-block drop.
- [x] Add [Mid and Max Chemical Tanks](features/juganism.md#larger-chemical-tanks) in four tiers each. Test shared ports, upgrades, placement clearance, mixed gases and a full 32,768,000 mB drop.
- [x] Connect Scrap Boxes to [UU-Matter and replication](features/juganism.md#uu-matter-and-replication). Test the collector, crystal inputs, sample retention, gas prices, blocked outputs and factory lane payments.
- [x] Remove the crafting recipes for the [five obsolete specialist machines](plans/juganism.md#retiring-machine-recipes). Keep their blocks, drops and processing jobs.
- [x] Keep all 13 Circuit Assembler jobs on the compact tables and all 16 Chemical Infuser jobs on the Bulk Chemical Infuser. Remove obsolete crafts while keeping placed machines, stored items and drops.
- [x] Fix startup with Concordance disabled. Match all 305 Nouveau recipe advancements to their recipe conditions and verify a machines-only launch.

### Finding and starting content

- [x] Add [picture guides](features/guide-atlas.md#learn-from-a-picture) to the in-game trees. Link activities from the compass, show uses for held items, and let players try builds, machine jobs and practice moves.
- [ ] Resolve the Milkglass cheesecloth recipe conflict. One string over three white wool produced eight white sheets during the guide test. Check both outputs before restoring a crafting diagram. The ranch guide points to the three cloths at the Milkglass dairy porch.

- [x] Give all Jugcraft content searchable [JEI](features/jei-integration.md) categories. Use JUGANISM for the technology base and group its expansions under it. Try JugMagic and JugBuild alongside specific terms. A search for “aeronautic” should find the full set of aircraft parts even when their names omit that word. Keep existing registry IDs stable.
- [x] Use the same categories in the Field Guide and searchable web documentation. Link jimbozoomerworld update entries to short getting-started guides with prerequisites, where to go and what to do first. Start with “How do I meet the Mother of Bells?” and verify a player can follow the directions from the update page into the game.

## December 12 — Venus and station performance

- [x] Fix stacked milk delivery with Lithium. Verify the [orbital dairy](features/lunar-orchards.md#build-a-small-orbital-dairy) with two clients through construction, breeding, unload, reopen and collection.

- [x] Connect the [Orchid Flotillas](features/venus.md) to the flight chart. Add nursery work, apothecary trades, balloon sheep and passenger flights between markets.
- [x] Skip empty garden sections during pollinator searches, deduplicate port checks and reduce station air scan allocations. See [verification](TESTING.md#wayfarer-winter-verification).

## December 11 — Drift Harbor, Bellmarket and the first workshop

- [x] Add an Asteroid Belt destination. Fly to [Drift Harbor](features/asteroid-belt.md), walk the wreck and ice haulways, tend hanging roots and stone grazers, and pilot a lander out to copy the ice tender's original ship pattern.
- [x] Give the Belt a flyable glasshouse berth, ice-fed mineral mushroom beds, digging burrowbees, a portable brood cell and a cooked griddle for the harbor trade.
- [x] Offer free passenger passage from the two public counters at Drift Harbor to each traveler’s last safe Overworld departure. Test canceling, boarding, returning with personal inventory and leaving the ship behind.
- [x] Build the [Closed Gate freight-yard kitchen](features/lunaryan-districts.md#cook-at-the-closed-gate-freight-yard). Cook native saffron and moon curd for lunar porters. Check the entrance, stove and serving at player height.
- [x] Give Bellmarket a [working shellfish landing](features/lunar-fieldwork.md). Grow and eat mussels, cook chowder, load a willow skiff and sell a catch from the hold while seated at the keeper's dock.
- [x] Build the first workshop from an empty survival inventory. Fuel the generator, alloy the first four brass, and run the hillside press on copper cable to stamp iron, bronze and tin plates. Use the first four brass to craft a wire drawer and draw three copper wires on the same network. Resolve the starter tool recipe conflicts. Give the three machines' dimensions and show where a blocked placement fails.
- [x] Replace the old factory checklist with the Heat Generator and Metallurgic Infuser route. Check [flight supplies, launch, return and oxygen](features/spaceflight.md) using the current JUGANISM recipes and a pressurized cabin in orbit.
- [ ] Reopen a suitable closed busy multiplayer save when available. The local two-player upgrade rehearsal is recorded in [testing](TESTING.md).
- [x] Inspect the existing gun collection at inventory scale and map the [six photo groups](plans/dec08-item-art/catalog-review.md) to the project's models, textures, animation rigs, sounds and recipes.

## December 10 — Work in the ports and on the Moon

For new areas, start with what people do there. Give visitors routes to explore, salvage to bring home, animals to tend and useful jobs for neighbors. Reserve puzzles for specific stories. Leave existing quests in place.

- [x] Give fresh [Martian ports](features/river-ports.md) distinct pyramids, public interiors and local rewards. Harvest rose salt at Water Stair, salvage ferry silk and repair the market shade at Twin Sails, or hear a performance under Wind Harp. Each works before the older river archive opens.
- [x] Add a [working dairy porch](features/lunar-fieldwork.md) to fresh Milkglass streets. Hang curds for Cloud Cheese and serve it on Honey Pear Toast. Mark the stairs and lift at Closed Gate.
- [x] Visit three lunar survey stops. Copy prints from each camera and raise glass moths on native leaves. Read the field book again while sneaking for farther sites.
- [x] Review the Moon and Mars farm art at player height. Show light and heavy cargo on both sailback coats and make individual date squares easier to see. See the [comparison](plans/farm-art-review.md).
- [x] Give Martian Ochre a second use. Sneak to find each new port type, even from an older town. Bring Rose Salt to Milkglass for a wheel to share or sell at Bellmarket.
- [x] Add a [first workshop list](features/spaceflight.md#build-the-workshop) and check the full machine and launch recipes with coal power. See [play checks and limits](TESTING.md#ports-ranches-and-the-first-workshop).
- [ ] Continue the regional art review in the other settlements. Check the street from its entrance and from a working counter. Give residents different spaces to gather, eat and trade.

## December 9 — The Singing Cut

- [x] Cross the [glass road](features/singing-cut.md), hear the orchard, grow Wind Dates, share date squares, breed and pack sailbacks, raise wild mirror beetles and send parcels by saucer.
- [x] Divert the flooded archive, face the Keeper and recover the reply together. Bring home a pump, survey clothes, capstones, two working exhibits and a freight cart.
- [x] Survey Cydonia from orbit. Follow a held chart. Let natural dust storms uncover Station Zero. Keep the clear-weather route available.
- [x] Add a [walkable lunar descent](features/lunaryan-districts.md#climb-down-without-the-lifts) to fresh courts and towns. Preserve older terrain.
- [x] Add a live first-flight packing list. Exercise the workshop, both worlds and the trip home with supplied materials. Check the crossing with two clients and reopen older test saves. See [coverage and limits](TESTING.md#the-singing-cut).
- [x] Expand the [pyramid interiors](plans/space-exploration.md#mars) with separate streets, salvage and local work.

## December 9 — The lost shore and lunar mail

- [x] Give the three [Martian markets](features/mars.md#ride-the-market-tide) distinct western streets, raised crossings, regional weaving and a moving chart trader. Finish partially generated older towns with their original plans. [Check copied saves](TESTING.md#the-lost-shore-and-lunar-mail) on both worlds.
- [x] Connect the two archives. Pair recordings, project the coast, follow the survey to [Station Zero](features/station-zero.md), compare the three films and ride the tram together. Trade for a working tide clock and a rising harbor miniature.
- [x] Raise [mirror beetles](features/mars.md#raise-mirror-beetles), harvest Glass Figs, breed another brood and serve Sunwheel Tart. Include the farms and expedition in the illustrated guide.
- [x] Grow [wild lunar orchards](features/lunar-orchards.md#find-a-wild-orchard) beyond the towns. Use resin to seal willow boards. Build the Bellmarket boat shed and let players send parcels along their own canals.
## December 8 — Holiday building blocks

- [x] Add [solid red and white Candy Cane Blocks](features/winter-building-kits.md#giant-candy-canes) for giant builds. Cut either finish at the stonecutter. Both keep the end swirl and cost 64 essence.

## December 8 — First Mars expedition and shared farms

- [x] [Fly to Mars](features/mars.md) with a second traveler, restore the canal market, visit all three regional landmarks, read the Cydonia eye and open the lost shore under a pyramid. Give each visitor their own mural and musical souvenir.
- [x] Give Mars its own building materials, growers, crops, canal chickens, irrigation and recipes. Add settlement controls to World Designer. Allow the tablet to learn 28 ordinary local materials and furnishings.
- [x] Exchange copyable recipes between Milkglass and the canal towns. Serve Crescent Figs and Sunward Gratin. Run the orbital herd and dairy with two clients across unload and restart.

## December 8 — Requested gun additions

- [x] Compare all 111 existing Jugcraft guns in Minecraft and identify the art, poses, audio and integration each new design can share. See the [catalog review](plans/dec08-item-art/catalog-review.md).
- [x] Implement all ten looks in the six [owner photo groups](plans/dec08-item-art/catalog-review.md#playable-finishes). The crafting recipes retain the original item’s ammo, attachments and name. Each finish has been checked in first person, third person, inventory and dropped-item views.

## December 8 — Native worlds, farming and model quality

[Planetary farm and building plans](plans/planetary-agriculture.md) · [Art standard for all future work](ART_DIRECTION.md#standard-for-every-new-model-and-building)

- [x] **Rebuild the generated Moon palette.** [Orchards, materials, screenshots and checks](features/lunar-orchards.md). Three native wood families, nursery cuttings, local ground cover, masonry, pots and working joinery are in the local build. All nine new court, archive and district samples use only local materials plus air and water. Existing chunks keep their builds.
- [x] **Give the three lunar districts different buildings and routes.** Bellmarket has canals and an island stage, Milkglass has orchards, a dairy and a cellar, and the Closed Gate has cliff checkpoints. Keep the wider settlement review below open. The December 9 copied-world check covers all three district boundaries.
- [x] **Start regional farming in Milkglass.** Silverbees collect clover pollen, ripen pears and return comb. Players can move colonies, make honey pear tarts and trade with herders. The illustrated flight guide covers the full loop.
- [ ] **Give every planet and moon its own farming traditions.** Design genuinely alien farms, regional relatives of familiar animals like Moon cattle, entirely new livestock, distinctive bees or other pollinators, native crops and local meals. Let players raise, harvest, trade and bring species home to suitable habitats. [Plans by destination](plans/planetary-agriculture.md#agriculture-by-destination).
- [ ] **Differentiate civilizations sharing a world.** Give each people their own growers, farm techniques, architecture, cuisine, trade and useful rewards. Include Pleiadians, Reptilians, Greys and rival communities. [Civilization plans](plans/planetary-agriculture.md#traditions-that-travel-with-a-civilization).
- [ ] **Review existing sets against the furniture standard.** Continue from the [Moon and Mars comparison](plans/farm-art-review.md). Fresh Martian towns now have distinct skylines. Flag weak surfaces, repeated buildings and unfinished details for individual refits. Apply the same standard to every future model, decoration, creature, plant, food, drink, machine and structure. Use intricate geometry where shape matters and dedicated pixel art on visible surfaces. Compare real in-game views up close and from normal playing distance.

## December 7 — Map discovery and fog of war

[Local comparison, screenshots and reproduction](features/diorama-pack.md#exploration-coverage-check) for the Complete pack's optional Diorama 0.1.1+26.3 map.

- [x] **Clear known terrain faster on open.** Request nearby saved coverage at login. The two larger-route comparisons reached a clear center in 109 and 194 ms.
- [x] **Keep explored areas visible through zoom changes.** Reuse aligned imagery and coverage while waiting for detail or overview tiles. Both runs kept known terrain visible across 48 rapid changes. Unknown land, cave, dimension and world checks passed locally.
- [x] Reproduce shared multiplayer discoveries when switching accounts on one installation. Add an [optional separate map per login](features/diorama-pack.md#two-accounts-on-one-installation) and keep existing histories intact. Two private clients explored separate routes. Switching accounts hid the first route and switching back restored it.
- [ ] Compare on a busy multiplayer save with independent player histories. Check Realms and retest before changing the optional map version.

## December 7 — Winter rollout

[December 7 local checks and rollout notes](features/winter-dec07-verification.md)

## December 7 — Clockwork cathedral

- [x] [The Infinite Workshop](features/meridian.md#the-infinite-workshop) is in local development. Meet Iona through the Thirteenth Hour’s south dial, build three little worlds, earn a clock and use the four patterns at home.

## December 7 — Player bug reports

[Local fixes and verification](features/tablet-and-winter-fixes.md) · Pending release.

- [x] **Hanging decoration crash.** Guarded the reported invalid hanging state in [OwnerAmendmentRenderer](../src/client/java/io/github/jimbozoomer/jugcraft/client/OwnerAmendmentRenderer.java). Verified regular and soul lanterns recover when valid data arrives. The original player log was unavailable.
- [x] **Present Wall Deco.** The thin upright outline follows the clicked wall. Checked placement, targeting, removal and walking space on all four faces.
- [x] **Buildable Christmas tree targeting.** Reuse exact pick boxes and outline edges. Checked the geometry across the tree variants and measured frame times while aiming at and beside a decorated tree.

## December 7 — Transmutation interface and visual refresh

Apply these changes to the shared [tablet screen](../src/client/java/io/github/jimbozoomer/jugcraft/client/AlchemyPatternScreen.java). Check the Transmutation Tablet, placed Transmutation Table and Philosopher's Stone. Preserve learned patterns, ordinary clicks and current server-side eligibility and essence accounting. See [alchemy interfaces](features/alchemy-interface-and-access.md) and [building block coverage](plans/tablet-building-coverage.md).

- [x] **Fix typing E in search.** Players report that typing `e` closes the screen. While the search box has focus, let it consume text and editing keys before inventory or action shortcuts. Test `e`, `E`, a rebound inventory key, paste and Escape. Keep normal shortcuts working outside search.
- [x] **Shift + left-click a withdrawal ring item to put up to one full stack directly into inventory.** For example, give 64 grass blocks when affordable and space permits. Respect the item's stack limit, merge into compatible partial stacks first and cap the quantity by free space and available essence. Charge only for items delivered. If none fit, explain why. Leave the cursor stack alone.
- [x] **Remove dissolve confirmations by default.** In the Tablet, Table and Philosopher's Stone, one click on Dissolve should immediately convert the eligible contents of the input slot, even with Quick Dissolve off. Remove the second click, confirmation prompt and pending confirmation state. Show the payout before the click and the result afterward. Keep eligibility checks and protect stored contents. Verify each action processes the stack exactly once.
- [x] **Add a rebindable Dissolve shortcut.** Shift-clicking inventory items into the dissolve slot already works. Keep that behavior in normal mode. One key press should dissolve the staged stack immediately, just like one click on the button. Show the binding beside the action. Prevent held-key repeats and typing in search from consuming items.
- [x] **Offer Quick Dissolve.** While enabled, Shift + left-click on an eligible inventory stack converts it directly into essence and learns its pattern where applicable. Allow ten different stacks in succession without a dialog, button press or extra key per stack. Keep withdrawal ring clicks separate. Leave rejected items and any existing staged input untouched. Show the item, quantity and essence credited.
- [x] **Make the destructive mode unmistakable.** Quick mode starts off each time the screen opens. Explain the irreversible action beside the toggle, show a persistent labeled indicator and make it easy to turn off. Keep server protections for ineligible items and stored contents. Never dissolve an item just because the toggle changed.
- [x] **Redesign the shared screen.** Keep the recognizable withdrawal ring. Give search more room, group inputs and actions together, separate dissolving from withdrawing visually and make the essence balance prominent. Show the hovered item's name, unit price, affordable stack quantity and click shortcuts. Preview the dissolve payout. Explain disabled actions, use readable contrast and spacing, and distinguish active modes with text and icons as well as color.
- [x] **Check every entry point.** Opened the Tablet, Table and Stone in Minecraft and checked staging, one-click dissolution and reset on close. Compared the original and new screens, including two GUI scales. Server tests cover capacity, payment, repeated clicks and stale requests.
- [x] **Two-player tablet transfers.** Fixed stale inventory slots when closing mid-transfer. Two clients passed burst withdrawals, dissolves, filter changes, immediate close and balance checks after reopening, including 220 ms of added round-trip delay.
- [ ] Revisit the affected winter build after chunk reload and reconnect if the reporting player can supply the world details or crash log.

## December 7 — Rocketry, alien worlds and space stations

[Space exploration plan](plans/space-exploration.md) · Build an Ad Astra-inspired space program in Jugcraft. Players should be able to launch together, pilot a ship, settle in orbit and bring home discoveries from distinct alien civilizations.

Local first expedition, December 7 · OpenAI Codex (GPT-6). See [Wayfarer and the Moon](features/spaceflight.md) for recipes, limits, checks and remaining work. The broader goals below stay open for the missing ships, settlements and destinations.

- [x] Fly solo or with a passenger between the Overworld, orbit and the Moon. Carry cargo, confirm the route together, mark a berth and call for rescue if stranded.
- [x] Build a sealed station. Supply JE and water, cycle paired doors, inspect pressure and leaks, and refill EVA cylinders. Add hull finishes, portholes, grating, working gauges and changeable bay signs.
- [x] Find Lunaryan listening courts in new Moon terrain, echo their songs and visit three underground archive variants. Record music boxes and rebuild the murals.
- [x] Grow curd caps, age cheese and serve individual portions. Add vanilla recipe discoveries.
- [x] [Explore the first three underground districts](features/lunaryan-districts.md). Follow charts and colored lifts. Choose district spacing or courts alone in World Designer for new worlds. Browse 42 illustrated topics through `/flightguide contents`.
- [x] Give all six [Lunaryan roles](features/lunaryan-districts.md#meet-the-lunaryans) moon-gray faces, large reflective eyes and individual ranch outfits. Match the singing effigy to the Keeper.
- [x] Trade with Lunaryans, restore Bellmarket’s split bell, hatch a musical companion and power the public air room. Bring home awnings, playable doors and rose windows.
- [x] Raise a Milkglass herd, culture milk and press and age four cheeses. Enter tastings, serve fondue and fill daily orders for a working clock, chair and orrery.
- [x] Pass the Closed Gate inspections, expand an EVA pack and walk the Keeper’s five signs. Include an untimed option with the same rewards.
- [x] Add [Milkglass cattle rounds](features/lunaryan-districts.md#milk-rounds). A working hand visits the pens and dairy, reports the herd, calls a ready cow to the rail and gives the next milk time.
- [x] Open [the Inverted Choir](features/lunaryan-districts.md#the-inverted-choir) beyond new Closed Gates. Verify two visitors, separate salvage and opt-in combat, and walk across an old save boundary after restart.
- [x] Add [the Bellwater shorehand](features/lunaryan-districts.md#ask-at-the-bellwater-jetty) and a private estimate of how many orders each crew can fill. Continue varying district streets and other resident routines.
- [x] Raise [Grip Hares](features/asteroid-belt.md#bring-grip-hares-home) at the Glasshouse, brush them for Grip Down and lower Gripfelt Ladders from above a drop. Carry a named kit home through a save and login.
- [ ] [Crewed spaceflight](plans/space-exploration.md#flight). Build launch facilities, reusable ships, suits and an orbital chart. Support piloted approaches, cargo, shared trips, planetary transfers and reliable return or rescue. Keep Rocket Post deliveries working.
- [x] Warn crews when cabin reserves run low, share air between the two bellows and hold the cabin door on a chamber breach. Verify [emergency release](features/spaceflight.md#doors-and-instruments), repair and a return through Bellmarket.
- [x] Give stranded passengers a [five-second ride home](features/spaceflight.md) from their last exit in orbit, on the Moon, Mars or Venus. Honor individual launch sites, cancel on movement and keep the ship with its cargo. Add public boarding at Venus landing lights.
- [x] Follow a Launch Plating address from a held Berth Card on foot or at the helm. Show distance and height, keep a surveyed Mars chart first and recheck the pad before flight.
- [x] Run spare oxygen from a JUGANISM Electrolytic Separator into Station Life Support. Keep the powered water supply as a backup and show both on the cabin panel.
- [ ] [Player-built space stations](plans/space-exploration.md#stations). Require sealed rooms, cycling airlocks and continuous powered oxygen production for sustained habitation. Include reserves, pressure gauges, leak warnings, repair, docking and crew access. Use the same life support in planetary bases.
- [ ] [The Moon and the Lunaryans](plans/space-exploration.md#moon). Hide underground cities beneath fields of ringing obelisks. Give friendly cities markets, merchants and daily life. Turn rival quarantine cities and inverted temples into dungeons with distinct stories, bosses and treasure.
- [x] [Connect lunar aging racks](features/lunar-orchards.md#run-a-cheese-cellar). Milkglass has three working bays. A sealed orbital test line finished two wheels across unload and restart.
- [x] [Build and stock an orbital dairy](features/lunar-orchards.md#build-a-small-orbital-dairy) with two automated survival clients. Start from one anchor, cycle the airlock, raise cattle and collect both wheels after unloading and restarting.
- [ ] [Play the whole dairy trip in survival](plans/space-exploration.md#cheese-farms). Gather the materials, haul them into orbit, build and stock the farm by hand and check access to the upper hoppers without test positioning.
- [x] Meet the Pleiadian pilot, medic and gardener on [Seven Sails](features/pleiadians.md). Help a calf, restore the ship and tend a garden at Bellmarket.
- [ ] [Pleiadians](plans/space-exploration.md#pleiadians). Expand relief visits into trade, station calls and a journey to the Pleiades.
- [ ] [Reptilians](plans/space-exploration.md#reptilians). Build a hostile empire with disguised infiltrators in authored encounters, prison barges, subterranean citadels, a ruler to challenge and valuable salvage.
- [ ] [Greys](plans/space-exploration.md#greys). Add mysterious neutral observers, silent saucers, optional examinations, strange exchanges and a hidden archive. Let players slowly learn how to communicate.
- [x] [The Ship That Came Home Twice](features/lunar-convoy.md). Meet a Grey observer, compare the duplicate shuttles, release Kit and Roan by barter or combat, and choose who keeps the recording. Each player gets their own choice.
- [ ] [First contact across worlds](plans/space-exploration.md#first-contact). Extend discoveries to station visits and other worlds. Leave the existing Lunaryan and Martian stories intact.
- [x] [Expand Mars](features/singing-cut.md) with glass tunnels, rival accounts of the lost ocean and a second route to the lunar reply through the flooded archive.
- [x] [Asteroid Belt](features/asteroid-belt.md). Fly between the harbor and the stranded tender, salvage wrecks, mine ice caves and keep a herd of stone grazers.
- [ ] [Venus](plans/space-exploration.md#venus). Explore floating orchid markets and the Glass Queen's buried conservatory.
- [ ] [Jupiter](plans/space-exploration.md#jupiter). Visit cloud ports, thunder whales and the citadel in the Great Red Spot.
- [ ] [Saturn](plans/space-exploration.md#saturn). Travel the rings between bell makers, singing ice and a silent abbey.
- [ ] [Uranus](plans/space-exploration.md#uranus). Explore sideways glass cities and a shifting gravity palace.
- [ ] [Neptune](plans/space-exploration.md#neptune). Descend to glowing ocean settlements, false beacons and a sunken lighthouse.
- [ ] [Further voyages](plans/space-exploration.md#further-voyages). Expand to Mercury, outlying moons, Pluto and original worlds.
- [ ] [Exploration rewards](plans/space-exploration.md#reasons-to-return). Give each destination friendly and hostile factions, alien wildlife, repeatable trade, unique building sets, decorations, collectibles and valuable upgrades. Keep discoveries rewarding on a shared server.

## December 6 — Furniture, food and holiday costumes

Model and implement all 22 pictured references. The [illustrated checklist](plans/furniture-and-costumes-dec06/README.md) keeps the original images with 198 tasks across 14 sets. The local build covers 198 tasks in 14 sets. See [painted rooms and in-game pictures](features/painted-rooms.md), [fireside, signs and costumes](features/christmas-fireside.md) and [woodland camp](features/woodland-camp.md). Check off each set after its pieces work in game.

- [x] Reviewed the other finished sets against the references and repainted the [woodland camp](features/woodland-camp.md#december-7-art-revision), [shop signs, costumes and miniatures](features/christmas-fireside.md#december-7-signs-and-costume-revision). Checked the revised art in a private client.
- [x] [Christmas fireside](plans/furniture-and-costumes-dec06/README.md#christmas-fireside) (image 1). Reworked the shapes and painted surfaces on December 7. Iona received a separate [porcelain and brass art pass](features/meridian.md#the-infinite-workshop).
- [x] [Christmas tree costume](plans/furniture-and-costumes-dec06/README.md#christmas-tree-costume) (image 2)
- [x] [Woodland explorer camp](plans/furniture-and-costumes-dec06/README.md#woodland-explorer-camp) (image 3)
- [x] [Vampire castle parlor](plans/furniture-and-costumes-dec06/README.md#vampire-castle-parlor) (images 4–5)
- [x] [Village smithy](plans/furniture-and-costumes-dec06/README.md#village-smithy) (images 6–7)
- [x] [Walnut library](plans/furniture-and-costumes-dec06/README.md#walnut-library) (images 8–10)
- [x] [Plaid living room](plans/furniture-and-costumes-dec06/README.md#plaid-living-room) (images 11–12)
- [x] [Cream and walnut kitchen](plans/furniture-and-costumes-dec06/README.md#cream-and-walnut-kitchen) (image 13)
- [x] [Chicken yard and hay barn](plans/furniture-and-costumes-dec06/README.md#chicken-yard-and-hay-barn) (images 14–15)
- [x] [Valentine garden party](plans/furniture-and-costumes-dec06/README.md#valentine-garden-party) (image 16)
- [x] [Valentine dessert table](plans/furniture-and-costumes-dec06/README.md#valentine-dessert-table) (image 17)
- [x] [Snowy shop signs](plans/furniture-and-costumes-dec06/README.md#snowy-shop-signs) (image 18)
- [x] [Gingham patio and outdoor kitchen](plans/furniture-and-costumes-dec06/README.md#gingham-patio-and-outdoor-kitchen) (image 19)
- [x] [Festive outfits and miniatures](plans/furniture-and-costumes-dec06/README.md#festive-outfits-and-miniatures) (images 20–22)

## December 6 — Looping reload animation

- [x] Fixed the repeated reload in the held slot. A native survival client exercised all 121 registered guns and observed the clip finish, the correct ammo count and a return to idle with the original item still selected. [Native regression check](../src/gametest/java/io/github/jimbozoomer/jugcraft/test/GunReloadReview.java)

## December 6 — Equivalent Exchange building blocks

- [ ] Go back through **all vanilla and Jugcraft building sets**. Players should be able to learn each building block from a sample, find it in both tablets and spend essence to make it. Include older sets, seasonal blocks and every matching shape, finish and color. Preserve previously learned patterns.
- [ ] Assign real essence prices. Check batch yields, cheaper alternate recipes, stonecutting, reversible conversions and shop trades. Keep exact fractions for slabs and other partial blocks. Check both what dissolving pays and what forming costs. Record exceptions individually where an item also stores valuables or gates progression.
- [x] Add 100 patterns to the reviewed building sets, correct 36 existing prices and test both tablets. Review the 605 unpriced JUGANISM items for [salvage only](features/convenience-transmutation.md#december-25-workshop-and-building-review). Keep flowering leaves and galena finishes learnable, adjust the six-flower return and galena family, and retire the General Store string buyback while keeping the Crusher recipe.
- [ ] Revisit the powered sawmill wood return later. Two logs can become nine charcoal. The December 25 review leaves yields and furniture prices unchanged.
- [x] Price and unlock all 284 Builders Yard pieces and review established collections. The [December 7 coverage audit](plans/tablet-building-coverage.md) added 5,185 permissions, checked 5,712 approved prices against Minecraft and recorded 156 restricted finishes. Continue the wider audit above.
- [x] Test new and returning builders. A December 6 player kept a hidden favorite and bought it through both tablet interfaces after upgrading. A new player learned a cupboard, logged out and back in and paid for it. The condenser and conversion gem charged the same price. Tests cover filled samples, restricted finishes and insufficient funds.
- [x] Add 176 furniture patterns and a repeatable [registry check](plans/tablet-building-coverage.md#checking-new-building-items). At that checkpoint the game matched 5,888 reviewed prices and 156 restrictions.
- [x] Reviewed all 968 missing Building Blocks entries. Added 795 there and 1,625 outside the tab, including matching waxed finishes and ordinary Krampus masonry. All 782 home interior catalogue pieces now have paid patterns. The [audit](plans/tablet-building-coverage.md) records the exceptions and verifies real survival purchases. Continue checking other placement kits and special conversions outside the tab.

The December 7 package passed paid withdrawals for all 2,420 additions. An earlier save kept its favorite and learned pattern and bought a full stack through the tablet. See [the before and after screenshots](plans/tablet-building-coverage.md#packaged-checks-on-december-7) and the remaining off-tab checks.

## December 6 — Swiftwolf flight cost

- [x] **Swiftwolf’s Rending Gale** now costs 8 essence per second in local builds. The dedicated test measures 480 over one minute. Other flight sources retain their rate and the wind ward is unchanged. The item guide and its generator use the new price. OpenAI Codex (GPT-6), December 7.

## December 6 — Spawn uniforms and winter snow

- [x] **Nutcracker Soldiers throughout spawn, through January 15 inclusive.** Dress the spawn city NPCs and guards in Nutcracker Soldier uniforms, including the [Giant Nutcracker Soldier look](features/winter-building-kits.md#giant-nutcracker-soldier) for Iron Golems. Cover existing residents and new arrivals. Preserve their identities, jobs and equipment. Restore their usual appearance on January 16 without removing player-applied outfits.
- [x] **[Persistent Overworld snow](features/seasons.md) until spring, around March 15.** Make snowfall lay actual snow layers on suitable exposed ground across the Overworld, including normally warm biomes and previously explored areas. Keep the snow from melting throughout winter, including in sunlight and near lights. Players can still shovel it away. Around March 15, let seasonal snow thaw gradually while naturally snowy biomes keep their normal snow.
- [x] **Only freeze water in frozen biomes.** Keep snow accumulation separate from water freezing. Rivers, lakes, oceans and player water should stay liquid outside frozen biomes even under heavy snowfall. Preserve existing ice and deliberate player effects. Check both sides of a frozen biome boundary during snowfall, after a reload and at the spring transition.
- [x] **Longer, more frequent winter storms** run November 25 through March 10. [Timing and operator controls](features/seasons.md#winter-storms). The ordinary schedule resumes for new rolls March 11. Ground cover still thaws March 15. Water freezing keeps the existing biome rules.

December 7 local checks passed across the biome boundary, beside glowstone, after saving and reopening, and on March 15. **Release setting** — on December 7 the hosted server still had `seasons.mode=auto`, `seasons.snow=off` and `seasons.snow_depth=2`. Existing explicit settings survive upgrades. Enable `seasons.snow=on` during rollout for ground cover. The read-only check left the live configuration unchanged.

## December 6 — Giant Santa hat

- [x] The [Giant Santa Hat](features/winter-building-kits.md#giant-santa-hat) centers on a full-grown pumpkin in one placement. The 3×3×2 model has a reversible fold, fleece brim, knitted snowflakes and a pom-pom. Local tests covered both folds, all facings, blocked space, carving preservation, support removal and single drops.

## December 6 — Death’s Office

[Implemented December 7. Portal commands, fees and recovery](features/deaths-office.md).

- [x] Build a dedicated dimension reached through a portal the server owner can place and link manually. Give it a towering Grim Reaper NPC and a safe return portal. Follow the [OSRS office and Reaper references](plans/deaths-office/README.md).
- [x] Let each player pay the Reaper to recover **any of their outstanding death inventories**, including older graves across dimensions. Preview the remaining items and fee before confirmation. Keep ordinary graveside recovery available.
- [x] On successful purchase, retire that exact grave and remove its tombstone, including deferred cleanup for unloaded chunks. Both recovery routes must share one record so items can only be claimed once. Leave every other grave untouched.

## December 6 — Multi-passenger snowcats

- [x] Model the [orange crew snowcat](plans/passenger-snowcats-dec06/README.md#orange-crew-snowcat) with its sloped windshield, broad tracks, roof beacon and open rear deck.
- [x] Model the [yellow expedition snowcoach](plans/passenger-snowcats-dec06/README.md#yellow-expedition-snowcoach) with its long windowed cabin, roof rack and front plow. Give it the larger passenger capacity.

The [four-seat crew cab and eight-seat coach](features/winter-snow-vehicles.md#passenger-snowcats) are in the local build. See the [original photos](plans/passenger-snowcats-dec06/README.md).

## December 5 — Daylight play review

The [play route and local checks](plans/daylight-play-review.md) cover 84 new building pieces, two steel machines, guide navigation, magic layouts and fishing. The [creative examples and survival lists](examples/BUILDING_LISTS.md) now cover five buildings and 284 crafting recipes.

- [x] Add four [First builds](features/first-builds.md) for cable, circuits, casting and pressing. Connect stock lists to harvest notes.
- [x] Add the 40-piece Pattern Shop, reusable tool display and optional example. Export whole-batch shopping lists and layer plans.
- [x] Preserve chapter reading history, add keyboard navigation and keep a linked fish selected while the log loads.
- [ ] Review both new buildings at player scale and try a fresh survival run through casting and pressing. Check narration and controller comfort separately.

## December 5 — Fishing waters

- [x] [Angler’s log](features/field-journal.md#anglers-log) checks the float biome, searches 38 rod catches, compares personal records and links to item sources. The guide also indexes sealed boxes and open-water treasure.

## December 5 — Ritual layouts

- [x] [Magic recipes](features/field-journal.md#magic-recipes) reads 752 standard station entries from the server, follows ingredients, counts pack supplies and copies missing items. Plate, gateway and forge drawings compare placed blocks and offer temporary outlines.

## December 5 — Daylight factories

- [x] [Sunline Works](features/sunline.md) adds 44 aluminum building pieces, connected windows and skylights, opening transoms, bay selectors and redstone lane signals. The dispatch hall and Pattern Shop examples both reload in new chunks.
- [x] Factory supply plans separate electricity, shaft work, optional powered bellows and heating fuel. Gather rows open item notes.

## December 5 — Finding materials

- [x] [Find items](features/field-journal.md#find-items) connects shopping rows, grid alternatives and quest finds to ore depths, public treasure notes, seasonal rewards, learned recipes and factory jobs.

## December 5 — Personal quests and bulk steel

- [x] [Personal quests and route tracing](features/field-journal.md#following-a-quest) cover 91 objectives across 20 paths. Pinned collections suggest missing items.
- [x] [Collectible book stamps and optional titles](features/field-journal.md#stamps-and-titles) reward complete paths, including earlier completions.
- [x] [Bulk Coke Oven and Bulk Steel Foundry](features/bulk-furnaces.md) add optional higher throughput, working models and a connected guide project. The optional casting floor follows it.
- [x] [Batch Metal Press](features/bulk-furnaces.md#press-batches) runs from a shaft, retains three interchangeable dies and handles sixteen plate metals, rod stock and structural beams. The probe, handbook and Field Guide cover setup.
- [x] [Foundry Casting Basin](features/bulk-furnaces.md#cast-parts) adds reusable gear, shaft and beam moulds, fired lining, manual or shaft bellows and a Field Guide project. Page through every workshop job, including the previously hidden bench recipes.

## December 5 — Factories, castles and the deeper Meridian

[Workshop and Reverie play review](plans/workshop-play-review.md) covers the packaged server, wide and compact clients, paired duet and remaining player checks.

- [x] [Factory lines](features/factory-lines.md) unifies recipe lookup, supply planning, item routing and connection maps. The mill and press share 60 additional jobs. Four full-size machines show their working parts.
- [x] [Four guided factory builds](features/factory-lines.md#follow-a-working-example) include a parts list, rotatable placement outlines and startup checks. The probe compares sockets, charts stores and measures delivered power, fluid and shaft work. Fourteen utility housings, clearer heat controls and optional automatic outlets connect the steam stages.
- [x] [Pump house and machine sockets](features/factory-utilities.md) adds pump controls, bank readings, battery reserve memory and a recipe-aware port map with world markers. [Nine factory measurements](plans/factory-measurements.md) cover different viewer counts, chunk edges and protected receivers.
- [x] [Four drive drawings and conversion meters](features/factory-utilities.md#measure-a-conversion) cover nine machines. The probe flags a motor feeding itself through a dynamo.
- [x] [Stock Relay and four more drawings](features/factory-utilities.md#shift-change) keep bells quiet through small deliveries, show full stores, warn of low charge and refill a tank automatically.
- [x] [Pipe maintenance](features/factory-utilities.md#walk-a-fluid-line) checks installed outlets and lets builders follow the route to a blocked joint.
- [x] [Online strain clock](features/pharmacology-strain.md#reading-the-clock-in-play) separates the current wait to reach Stable from the next-use preview. The handbook gives a worked example.
- [x] [Rotation tracing](features/factory-utilities.md#follow-rotation) follows gearboxes and inclined belts. Inspect a flywheel from either side of its store.
- [x] [Cargo and power tracing](features/factory-utilities.md#follow-cargo-and-power) checks filter samples, storage room, reserve and the lowest cable rating found. Pin a route to follow it on foot.
- [x] [Guided projects](features/field-journal.md#guided-projects) adds 19 workshop and 10 magic projects to the searchable guide with 116 reading links, live job lookup and existing goal pins.
- [x] [Construction orders](features/factory-lines.md#start-from-a-field-guide-build-list) take missing materials from the book. Allocate stores, reorder steps and reuse earlier guaranteed surplus. The [industrial review](plans/factory-integration.md) tracks remaining ideas.
- [x] [Millworks](features/builders-yard.md#the-mill) adds 120 factory and base pieces, including working shutters, meters and shift signals.
- [x] [Pattern Shop](features/builders-yard.md#pattern-shop) adds 40 foundry building pieces, a six-place tool display, a working stock cupboard and a sample casting floor.
- [x] [Citadel](features/builders-yard.md#the-three-banners) adds 80 medieval pieces. The gatehouse and great hall exercise joined standards, tables, windows and the portcullis.
- [x] [Three optional building templates](examples/three-buildings/README.md) include complete exteriors, a climbable loft and working entrances. All three passed local import and placement checks.
- [x] Fixed the Classic Machines gas holder and fracking rig model load errors. The art audit now rejects cuboids without faces.
- [x] [The Thirteenth Hour](features/meridian.md#the-thirteenth-hour) opens below the existing market. Three towering peaceful keepers, personal puzzles, a mirrored skyline and 15 placeable instruments and inlays.
- [x] [Reverie Workshop](features/reverie-workshop.md) adds six playable studies and 72 placeables. The second half adds 27 paper plays, a tide collection and six duets for two people or a solo echo. Check the sound mix with players before release.

- [x] Repeated the [factory measurements](plans/factory-measurements.md#december-5-repeat-with-sparse-tank-rows) with sparse tank updates. Two connected clients received independent updates. Checked an unloaded neighbour and silence after the last close.
- [ ] Use the [paired play route](plans/workshop-play-review.md#try-it-in-play) for speaker and visual review. Compare each music box at two distances and check the clockwork view with the preferred shader pack.

## December 4 — Field guide, farms, tide power and travel

- [x] [Joined monitors](features/jimtafacts-computers.md#december-4-monitor-and-computer-review) have a continuous dark backing and centred text with matching touch coordinates.
- [x] [Industrial workshop review](features/industrial-workshop-review.md) covers 55 existing entries and adds two dedicated fluid checks.
- [x] [Habitat poses](features/young-wildlife.md#habitat-poses) bring eleven archived clips to nine adult wildlife models.

- [x] [Rail Bender](features/railway-stations.md#broad-curves) lays a 5×5 or 9×9 quarter turn from ordinary rails.

- [x] [First builds](features/first-builds.md) walks through a working generator line and an independent first steel heat. Tested both starting baskets and the trade shortcuts locally. Survival timing remains open.

- [x] [Build list](features/field-journal.md#planning-a-build) in the Field Guide. Look up ingredients or results, choose which parts to make and pin an inventory-aware shopping list.

- [x] [Falling Stars](features/falling-stars.md) adds eight forecast showers, a personal specimen album, a musical completion reward and 77 placeable pieces.

- [x] [Railway stations](features/railway-stations.md) with boarding, timetables, redstone holds, wagon transfers and 47 placeable pieces.

- [x] [Harbor Tideworks](features/harbor-tideworks.md) adds the working tidal generator, eight-day almanac, comparator gauge, high-water bell and 41 matching harbor pieces.

- [x] [Search, saved pages and tracked goals](features/field-journal.md) in the inventory book. The local build links live topics, both route maps, the Handbook and the Hollow atlas. It follows 91 existing advancements across 20 optional paths.
- [x] [Winter County Fair](features/winter-county-fair.md) with judging, local standings, reusable personal awards, 16 more animal kinds, family eggs and four brushable materials. The 60 modeled pieces include four matching textile sets.

## December 4 — Winter requests and player reports

- [x] [Meet the market](features/market-neighbors.md) adds 39 individual residents to the directory, directions, delivery news, relationships and 17 placeable study pieces. Existing towns keep their residents. Try `/neighbors`.

See the [December workshop](features/december-workshop.md) and [first spell](features/jug-nouveau.md) instructions. These entries track local development.


- [x] Check ice and snow bricks, stairs, slabs and walls for effective tools, including diagonal connections. Straight ice walls had a local fix. Verify the whole families.
- [x] Fix all Crafted couch arms on joins, splits and corners. Audit kitchen fronts in every direction, including sinks, cabinets and the Confection Oven.
- [x] Make the Pantry Shelf an understandable six-position display for ordinary items. Keep existing preserves and saved contents.
- [x] Have Toy Soldiers and Gingerbread Men intercept Hunter Wolves while protecting tame animals and respecting their posts.
- [x] Reduce roaming Overworld surface pressure and make wild werewolves much rarer. Keep deliberate encounters available.
- [x] Make creative inventory browsing and searches useful across the full catalog.
- [x] Teach Jug Nouveau in game, including a worked first spell and help inside the Spell Composer.
- [x] Model 15 light blue and pastel Girl Christmas decorations plus 15 coordinated building blocks.
- [x] Expand the chocolate masonry collection with brickwork and related confectionery materials.
- [x] Build ice racing boats with distinct, visible speed classes so track hosts can set a fair race pace.
- [x] Build an optional [Krampus dimension](features/krampus-hollow.md) with a twisted Christmas landscape, hostile elves, places to explore, worthwhile rewards and a reliable route home.

- [x] Add thirteen collectible Hollow decorations, a furnished toy shop and a chocolatier set with matching counters, chairs and lights.
- [x] Add [custom course tools](features/ice-racing.md) for player-built tracks, including editable 3D boundaries, overpasses, ordered timing gates and permanent per-course, per-class standings. Include all 115 placeable pieces in the offline guide.
- [x] Add the [Blackpine Pop-Up Atlas](features/krampus-hollow.md#blackpine-pop-up-atlas). Type `/krampus book` or place the craftable book. Turn through eight modeled scenes, search 120 finds, follow recipes, aim a Wayfinder and see personal progress on all 21 milestones.
- [x] Expand [Krampus Hollow](features/krampus-hollow.md) with Sugarplum Theatre, Clockwork Fort, Hollow Waxworks, Crooked Depot, Blackpine Hall and camps. Give four roaming elf gangs uniforms, rally abilities and collectible standards.
- [x] Scatter four Lost Carols sites through new Hollow terrain. Add sixteen collectibles, four tunes and a craftable concert globe that buffs nearby listeners.
- [x] Build four invited keepers, phased ordinary and crowned Krampus fights, valuable strongboxes, reusable group gifts, a wearable crown, the rideable Aurora Hart and 60 more placeables. Add trail navigation, personal advancements and an illustrated offline collection guide.
- [ ] Review the new sets, race handling and Hollow encounter balance with players before a future matched release. Check solo and group clear times, loot value and patrol spacing.

## December 3 — Further modeling

- [x] Assemble the optional [Winter Walk](features/winter-walk.md) exhibition with all 524 new craftable pieces. Existing builds stay in place.
- [ ] Owner review of the exhibition, village services, flight camera and animal movement before a matched release.

- [x] Open the [Copper Kettle](features/copper-kettle.md) bakery and supper counters with 24 craftable inn pieces, live price boards and an optional furnished inn.

- [x] Add [Vesper Garden](features/vesper-garden.md), 83 craftable pieces, four field lessons with Styx and eight more real florist stems.

- [x] Build [Current House](features/current-house.md), 48 craftable furnishings, two guide boards, a comparator meter and a working charge-to-light demonstration.

- [x] Build [Rose & Rye](features/rose-and-rye.md) with 100 craftable shop pieces, rearrangeable flowers and pastry displays. Both shops are available together as an optional stocked template.

- [x] Add the [public observatory](features/public-observatory.md), 50 craftable pieces, six working redstone clocks and a free forecast board. The dome is an optional template.

- [x] Add the [House of the Night Letter](features/night-letters.md), a working astrologer profession, eight-night illustrated calendar, nine readings, 60 craftable furnishings and an optional two-floor example shop.

- [x] Give all eight schools [working practical classes and 80 craftable pieces](features/frostward-practicals.md). New College placements include the benches. Older worlds can craft them.

- [x] Add the [stud farm](features/stud-farm.md), visible Angora and pig coats and [46 young wildlife paintings](features/young-wildlife.md#little-birds-and-coloured-coats).
- [x] Finish the [Midden forge and hidden refuge](features/frostward-secrets.md#fire-and-the-hidden-passage) with 37 furnishings. Fresh Colleges now contain all twelve discoveries.

## December 3 — College, Clockwork Elves and wildlife

- [x] Build the [175-piece collection and its playable rooms](features/dec03-building-guide.md), six faculty, three market traders, Star Husbandry and the wildlife changes. The guide links the individual feature records.
- [ ] Review the rooms, rewards, audio and multiplayer behavior with the owner. Plan a separate matched client and server release. Keep existing builds intact.

## December 3 — Local build review

- [x] Build the mod and check the combined furniture, food, Santa and Nutcracker changes in a disposable world. All 26 selected server tests passed together with the packaged mod. The [room guide](features/home-interiors.md), [food guide](features/placed-food-remodels.md), [Santa flight](features/santa-flights.md), [Nutcracker uniform](features/winter-building-kits.md#giant-nutcracker-soldier), [updater](features/direct-player-updater.md) and [model repairs](features/dec03-model-repairs.md) have actual Minecraft pictures.
- [ ] During owner play review, listen to the synthesized Santa greeting and bells on speakers. Local tests checked the sound events with silent output. Try the update flow in a disposable player profile before promotion. The local UI checks used simulated downloads. Preserve the separate live release and restart steps.

## December 3 — Spawn square Christmas tree

- [ ] **Return the live square tree to the seasonal calendar on the next server release.** Before January 6, load the square at `1400 115 504` and run `/jugcraft town fir preview`, then `/jugcraft town fir apply` from the console. Do this even if the manually installed tree needs zero block changes. Apply records the display, preserves gifts and clears only its saved decoration overrides. Confirm the follow-up preview is clean and save the world. See the [square repair guide](features/winter-market.md#repairing-the-spawn-christmas-tree).

## December 2 — Tabletop food and drinks

- [x] **Hot chocolate and coffee mugs.** The Cooking Pot Hot Cocoa has a modeled blue glass handle and two marshmallows. Coffee, dark coffee, iced coffee, beer and the empty mug can all be set on a tabletop and picked up. [Models, recipe and controls](features/placed-food-remodels.md#tabletop-drinks)
- [x] **Model four seasonal café drinks.** Mulled Cider has a blue glass handle and an apple slice, Pumpkin Spice Latte comes in a round flask, Mint Tea has a tall corked bottle, and the Mug of Egg Nog comes in a square white cup. [Recipes and tabletop controls](features/placed-food-remodels.md#seasonal-café-drinks)
- [x] **Model six pantry drinks.** Creamy Corn Drink and Melon Juice have garnished glasses. Milk, Orange Juice, Lemonade and Cavern Hot Chocolate each have a distinct bottle based on the inventory artwork. [In-game photo, recipes and effects](features/placed-food-remodels.md#pantry-drinks)
- [x] **Model six bakery and café servings.** Honey and sweet berry cookies reuse the assorted plate's cookies. Apple Cider Donut, Dumplings, Corn Dog and Barbecue Stick have individual plated models. [Models and recipes](features/placed-food-remodels.md#bakery-and-café-servings)
- [x] **Model 11 corn dishes and fair snacks.** Classic Corn Dog, both popcorn flavors, both popsicles, boiled and roasted corn, creamed corn, cornbread, tortilla and tortilla chip. [Models and recipes](features/placed-food-remodels.md#corn-dishes-and-fair-snacks)
- [x] **Finish the 35 remaining menu models.** Sandwiches, wraps, plated meals, bowls, rice, rolls, pet food and a stemmed glow berry custard. [Photos and list](features/placed-food-remodels.md#kitchen-menu)
- [x] **Check the 52-serving batch together.** Compared the cookies, popcorn and corn dogs in Minecraft. Checked outlines, all four directions, undersides and Survival pickup. [Verification](features/placed-food-remodels.md#december-3-batch-checks)
- [x] **Serve 38 vanilla foods and six individual cookies.** Include a single mana cookie and match the assorted plate. [Photos and checks](features/placed-food-remodels.md#orchard-butcher-and-biscuit-saucers)
- [x] **Finish the separate [placed-food catalog](../tools/food_servings_catalog.json).** All 414 entries have modeled servings. The last 350 cover the bakery, garden, deli, fish, pails, meat and bowls. [Photos and checks](features/placed-food-remodels.md#complete-tabletop-catalog) and [instructions for adding food](FOOD_MODELS.md).

## December 2 — Home interiors furniture and decorative blocks

[Open the illustrated modeling checklist and all nine reference images](plans/home-interiors-dec02/README.md). The [Home interiors guide](features/home-interiors.md) has recipes, controls and Minecraft photos. Each room links to individual checkboxes and the original screenshots. Compare shared pieces using the overlapping views.

- [x] [Fireside and gramophone](plans/home-interiors-dec02/README.md#fireside-and-gramophone) — image 1.
- [x] [Christmas tree and entryway](plans/home-interiors-dec02/README.md#christmas-tree-and-entryway) — image 2.
- [x] [Kitchen shelves and chandelier](plans/home-interiors-dec02/README.md#kitchen-shelves-and-chandelier) — image 3.
- [x] [Entry hall and display wall](plans/home-interiors-dec02/README.md#entry-hall-and-display-wall) — image 4.
- [x] [Refrigerator and stained-glass kitchen](plans/home-interiors-dec02/README.md#refrigerator-and-stained-glass-kitchen) — image 5.
- [x] [Living room and dining table](plans/home-interiors-dec02/README.md#living-room-and-dining-table) — image 6.
- [x] [TV corner and tree base](plans/home-interiors-dec02/README.md#tv-corner-and-tree-base) — image 7.
- [x] [Attic bedroom and study](plans/home-interiors-dec02/README.md#attic-bedroom-and-study) — image 8.
- [x] [Computer nook under the stairs](plans/home-interiors-dec02/README.md#computer-nook-under-the-stairs) — image 9.

## December 2 — Player-reported bugs

- [x] **Ice brick wall mining.** An iron pickaxe now breaks straight and diagonal ice brick walls at the same speed. The dedicated-server Survival test `anIceBrickWallMinesEquallyFastWhenItTurnsDiagonal` verifies that the same wall breaks faster than by hand before and after a diagonal neighbour connects.

## December 1 — Christmas update backlog

- [x] **The Grinch visits from December 1 through January 15, inclusive.** Give Herobrine a Grinch appearance and a seasonal set of builds, such as a crooked ribbon tree, a chimney full of stolen presents and sleigh tracks ending at a hidden gift stash. Use Herobrine’s existing encounter timing, stalking, targeting, placement protections and undo history. Check the November 30 / December 1 and January 15 / 16 transitions on the server calendar. [Herobrine encounters](features/herobrine-scheduling.md#annual-grinch-visit)
- [x] **Build the 15-piece Christmas cottage set first.** Use blush and cranberry reds, ivory lace and warm brass, with details that read from across the street. The numbered building column below is the proposed set. Check joins on a two-story shopfront with a roof corner, a window and a porch. [Shopfront and building notes](features/winter-building-kits.md#christmas-cottage-building-set)
- [x] **Leave milk and cookies out for Santa.** Craft a glass of milk and a plate of three cookies. Place them separately or together on one table block. [Crafting and in-game photos](features/winter-building-kits.md#milk-and-cookies-for-santa)
- [x] **Mix cookies on plates and fill bowls with Christmas candy.** Serve three vanilla cookies or arrange eight varieties by hand. Make peppermint pinwheels and put candy canes and mixed sweets in existing bowls. [Serving and crafting](features/winter-building-kits.md#cookie-assortments-and-christmas-candy-bowls)
- [x] **Make the 20 coquette Christmas decorations.** All 20 decorations in the table are craftable. Hang ornaments on branches, dress a tree with lace, or furnish a mantel and tea table. [Illustrated catalog, recipes and in-game photos](features/winter-building-kits.md#coquette-christmas-decorations)
- [x] **Add two full-size pink Christmas trees and 20 matching coquette decorations.** The three-block room tree upgrades into a six-block grand fir. Both have switchable lights. [Minecraft photos, placement and all 22 recipes](features/winter-building-kits.md#pink-christmas-trees-and-decorations).
- [x] **Craftable Gingerbread Man and Toy Soldier guards.** Place a figurine to set its 15-block patrol and defense radius. Both have 80 hearts and heal three hearts per second in combat. Both defeated successive nights of zombies, resumed patrol and kept their original posts after a dedicated-server restart. [Crafting grids and guard photos](features/winter-building-kits.md#christmas-patrol-guards)
- [x] **Give every player a chance to see Santa fly past.** [Flight, settings and Minecraft photos](features/santa-flights.md). Use the [Headless Horseman sighting pattern](features/horseman-sightings.md) with separate Santa visit tracking. Start the sleigh within view of the player, sweep across their skyline and disappear into the distance after **15–20 seconds**. Let nearby players witness the same sleigh. Approach with directional sleigh bells, play one audible **“Ho ho ho!”** at the closest pass, then fade the bells as he flies away. Test solo and with two players on the same street.
- [x] **Giant Nutcracker Soldier Iron Golem.** [How to dress a golem, recipe and photos](features/winter-building-kits.md#giant-nutcracker-soldier). Give a mobile Iron Golem the height and bearing of a giant painted nutcracker, with a tall shako, square jaw, lacquered red coat and brass shoulders. Keep its village defense, heavy walk and arm-swing attack recognizable. Jugcraft already has a gatehouse nutcracker decoration and a wearable costume. This one should walk out to defend the village.
- [x] **Redesign the in-game update notice.** Show the target version and the next action clearly. Keep this instruction prominent on the initial notice and beside **Apply & quit** while the player can still read it: **“After Minecraft closes, wait about 30 seconds before pressing Play in Modrinth.”** Repeat it as the game closes. Check both the automatic title-screen offer and the manually opened Updates screen at compact GUI scale. [Existing updater flow](features/direct-player-updater.md)

The two columns are independent collections. Names are proposed designs.

| # | Christmas cottage building blocks (15) | Coquette Christmas decorations (20) |
| ---: | --- | --- |
| 1 | Blush beadboard wall | Oversized velvet tree bow |
| 2 | Winter rose wallpaper | Swag of pearls and tiny bows |
| 3 | Ivory wainscot with a brass chair rail | Ballet-slipper stocking |
| 4 | Ribbon plaster frieze | Pink bottlebrush mantel tree |
| 5 | Rose-and-cream checkerboard tile | Lace-edged tree skirt |
| 6 | Mother-of-pearl mosaic floor | Cluster of rosebud baubles |
| 7 | Bow-inlay parquet | Sugar-plum fairy tree topper |
| 8 | Cranberry scalloped roof shingles | Velvet ribbon wreath |
| 9 | Matching shingle roof stairs | Porcelain swan with a holly collar |
| 10 | Matching shingle roof slab | Glass-slipper snow globe |
| 11 | Ivory lace fascia for roof edges | Ribbon-spool music box |
| 12 | Fluted cream porch column | Pair of brass bow candlesticks |
| 13 | Bow-pattern wrought-iron balcony rail | Rose teacup candle |
| 14 | Rose-glass casement window | Heart-locket tree ornament |
| 15 | Carved ribbon-panel cottage door | Stack of satin hatbox gifts |
| 16 | | Ribbon-tied mistletoe sprig |
| 17 | | Cranberry velvet table runner |
| 18 | | Brass angel chimes |
| 19 | | Tiered peppermint bonbon tray |
| 20 | | Bow-backed fireside cushion |

## December 1 — Player-reported repairs and surface difficulty

- [x] Correct the Glacial Hunter and Frostbitten model pivots, restore candy-family mining tool assignments, and give chiseled candy cane full-block selection and collision.
- [x] Return displayed Jug Nouveau workshop items on empty-hand use and keep the Destruction Catalyst intact through essence depletion.
- [x] Reduce hostile mob damage across the Overworld surface and keep the area around world spawn quieter for everyone. [Balance, controls and local verification](features/surface-encounters-and-december-repairs.md).

## November 30 — Winter building kits

- [x] Furnish a two-stall reindeer livery with antler gates, engraved nameplates, feed bins, harness hooks and a woven driver's rug.
- [x] Add a reusable snow-brick mould, fort walls, rounded corners, battlements and a player-sized crawl tunnel with an entry hatch.
- [x] Add gingerbread storefront panels, piped icing, boiled-sweet windows, chocolate roofing and a peppermint door handle. [Placement and in-game views](features/winter-building-kits.md)

## November 29 — Lantern Hill sledding

- [x] Build the sledwright’s workshop and three craftable rides. Test the red runner’s tight turns, the two-seat toboggan’s momentum and the standing kicksled’s individual strokes.
- [x] Fit the lantern course to the western terraces. Ride both branches, ring the park-side finish bell and check the six-slot timing board after reopening the world.
- [x] Build the goblin rope tow. Pull all three sleds uphill, test early release and the emergency stop, and return the driver to the summit. [Location, riding controls and in-game views](features/lantern-hill.md)

## November 22 — after the guest lineup

The performance release spread the original 32 guests through town. Continue with the owner's fox goddess, then the following city and winter work in order. Check off an implementation after exercising its player-facing path. Track release separately.

- [x] Add Sumire, an original 28-year-old nine-tailed fox shrine keeper. Review the fitted wrap, long violet hair, amber eyes, ears and tail fan in Minecraft. Keep the ordinary guest placement and crowd controls.
- [x] Match the Witchlight street post to the large five-block peppermint standard. Carry that height and arm reach forward to new street posts. Provide non-holiday Victorian designs with the same silhouette.
- [x] Fix runaway daylight mushroom spread, let water wash up the introduced mushrooms, and add a one-click tool for a 10×10 patch that leaves other blocks intact.
- [x] The 31-block post-Thanksgiving city-square fir and the separate 3×3×5 public gift tree are already implemented. See the November 18 entry.
- [x] Add the white shaggy riding mount from reference 1 with curved dark horns, gold tufts, woven red saddle and multicolored tassels. The local Minecraft client bonded, saddled, rode and dismounted the [Highland Yak](features/highland-yak.md).
- [x] Fit the three western apartment courts with staffed public lobbies, utilities and paired entrance doors. Set weekly rents to 200 / 350 / 600 Jugs and limit each player to one lease. [Western walkthrough and screenshots](features/city-apartment-lobbies.md#november-27-western-waterfront-walkthrough)
- [x] Walk the main-circle South Square Inn renovation in a copied city. Verified Sigrid's public desk, all three apartment previews at 500 / 750 / 1,200 Jugs per week, lift visits to floors 4–6 and penthouse renewal after reopening the world. [Walkthrough and screenshots](features/city-apartment-lobbies.md#south-square-inn-walkthrough)
- [x] Terrace the western descent from reference 2, finish the six public shop exteriors, and convert the grove in reference 3 into a public park with a performing mime. [Local walkthrough, coordinates and installation](features/western-city-and-undercity.md#western-garden-walk-and-mime-bandstand)
- [x] Refine the Customs House clock surround and verify both outer-wall boardwalks all the way to sand and back in a copied harbour. [Clock, landings and installation](features/western-city-and-undercity.md#customs-house-case-and-coastal-landing-lights)
- [x] Keep seasonal foliage colorful and healthy, including maples.
- [x] Implement the approved [Companion Journal](features/pet-inventory-nov2.md#companion-journal--november-22) with a dense portrait roster, model stage, four illustrated orders, name and species search, Pets and Mounts tabs, deployment filters and three saved favorite slots. The in-game fixture exercises searching, filtering, pinning and reopening the journal.
- [x] Fix flicker on the tops of villagers' heads and green hands on affected skins. [Minecraft skin and headwear review](features/town-npcs-and-wayfinding.md#november-22-resident-skin-repair)
- [x] Furnish a fancy western tailor. Edda stocks ten patterned sweaters, four wool hats, four coats, black and brown snow boots, black and white snow pants, and fur clothing. [Winter Needlework catalog](features/winter-needlework.md)
- [x] Stock the tailor and the main-square Ribbon Stall with the candy-cane scarf and wearable nutcracker and snowman costumes. Thea also sells Santa's outfit at the stall. [Purchase and equipment checks](features/winter-needlework.md#art-and-validation)
- [x] Start snowy Overworld weather everywhere on December 1.
- [x] Build the olive dieselpunk snowbike with front and rear treads and the red-and-black snowmobile with twin front skis and a rear track. Both are craftable and drivable. [Crafting and controls](features/winter-snow-vehicles.md)
- [x] Add a floor chooser with apartment occupancy and tenant locks. Connect Town Square to Deepstead with a 3×3 passenger lift. [Survival round trip and station views](features/city-apartment-lobbies.md#town-square-to-deepstead)

## November 22 — Christmas decorations and frosted windows

Use the owner's original designs in the seven screenshots below as the visual references. [November 28 craftable collection and Minecraft review](features/winter-market.md#november-28-street-and-counter-collection)

- [x] Make the Christmas toy train display. The green-and-gold locomotive pulls its coaches, coal and tree wagons around the pale rails on a 3×2 mat. The snow-roofed candy house is a separate shelf decoration. [Original design](images/christmas-decor-2026-11-22/01-toy-train.png) · [In Minecraft](images/winter-collection-nov22.jpg)
- [x] Make the decorated evergreen with a large gold star, bright lights and red, gold, blue, purple and white ornaments among the branches. The bench-side fir fills five blocks of height with ribbon-wrapped gifts at its base. [Decorated tree and gifts](images/christmas-decor-2026-11-22/02-decorated-christmas-tree.png) · [Street-scale review](images/yuletide-market/parcel-fir-scale.png)
- [x] Make the wooden bench with a seated gingerbread figure, white icing trim and red bow tie. Match the surrounding top-hatted snowman with its red scarf, striped candy canes, light-strung evergreen border and lantern-topped posts. [Gingerbread bench and street decorations](images/christmas-decor-2026-11-22/03-gingerbread-bench.png)
- [x] Make the Christmas street lamp with a warm square lantern, a red bow beneath its black frame and a spiral of evergreen and coloured bulbs around the post. [Garland-wrapped street lamp](images/christmas-decor-2026-11-22/04-garland-street-lamp.png)
- [x] Make the red Christmas mailbox with gold edging and a dark inset face on its narrow red-and-white candy-cane post. [Mailbox close-up](images/christmas-decor-2026-11-22/05-candy-cane-postbox.png)
- [x] Make the hanging evergreen garland in shallow swags with red berries and warm white lights. Match the way adjoining swags dress a long wooden counter. [Evergreen garland](images/christmas-decor-2026-11-22/06-evergreen-garland.png)
- [x] Make the tabletop decorations, including the small tiered tree with coloured ornaments and a yellow topper, the tall white candle in its copper-coloured holder, and the gingerbread cookies. Match the green wreaths with red bows on the wooden panels, the red table runner and the ribboned parcels. [Tabletop tree, candle and wreaths](images/christmas-decor-2026-11-22/07-tabletop-christmas-decor.png)
- [x] Add frosted clear glass, oak windows and Abbey glass with matching connecting panes. Corner crystals and rime along the edges leave the view through the glass visible. [Recipes and materials](features/winter-market.md#november-22-winter-windows)

## November 19 — town guest models first

- [x] Finish the individual models for all 32 available named town guests. Use the approved first eight and Himeno as the visual reference. Preserve the imported body geometry, original clothed Reze and painted midriffs for cropped outfits. [Characters and review record](audits/jze-guest-appearances.md)

## November 18 — West Gate Harbour winter market

- [x] Give the original city square its own 31-block Christmas fir after Thanksgiving, with public gifts and a seasonal changeover that preserves builds and outstanding parcels.

- [x] Author a local quay market, the 3×3×5 public gift tree, both peppermint lamps, snowdrifts, piles and solid eave icicles. See the [first collection and seven Christmas batches](features/winter-market.md).
- [x] Build the Icelandic changing-room and poolside furniture packages. Park the other Iceland ideas below while the furniture gets its first player review.
- [x] Preview the market at the candidate north mole site on the copied harbour. The approach meets the existing quay, all three stalls open from the aisle, and the harbour fir keeps parcels across reopening. [Site, operator survey and Minecraft view](features/winter-market.md#north-mole-market-site)
- [x] Survey the live harbour save before changing the waterfront. The proposed north mole overlaps the existing market. Keep the working quay, counters and gift fir in place. [November 28 saved-world survey](features/winter-market.md#november-28-live-harbour-survey).
- [x] Give the quay three staffed, craftable counters and a private parcel service for online and returning players.
- [x] Added the cranberry bead chain, harbour window star, hearth candle pyramid, two-block gatehouse nutcracker and snow-capped bollard. [Crafting and Minecraft gallery](features/winter-market.md#snowbound-harbour-crafts)

## November 17 — goblin settlements, elves, Christmas and Iceland

- [x] Placed and toggled all 21 Holidayworks bulb styles in Minecraft. Corrected nine template strands and retained the occupied live market. [Bulb review](features/winter-market.md#snowbound-harbour-crafts) · [Live site survey](features/winter-market.md#november-28-live-harbour-survey)
- [x] Built inhabited goblin freight yards with a riveter, salvage trader and pilot. The balloon variant adds a floating station, two lift stops and a freight delivery. [Jobs, locations and Minecraft views](features/frontier-neighbors.md#goblin-freight)
- [x] Build Scrapwater’s missing-cargo counter and its eight placeable props beneath the west quay stair. [Counter and Minecraft views](features/frontier-neighbors.md#missing-cargo-counter)
- [x] Repair the missing-cargo counter’s timber supports and dress the freight run from the fish auction to the pilots’ hall. All six sets are craftable, with 36 designs and seven builder variants. [Freight route and builder sets](features/frontier-neighbors.md#freight-route-and-builder-sets)
- [x] Built and compared the woodland bridgewright lodge and coastal star observatory. Both have a resident and a repeatable errand. Both remain available for local play review before choosing which elves to introduce to the world. [Comparison and placement commands](features/frontier-neighbors.md#elven-settlement-studies)
- [x] **Icelandic hot-spring furniture packages.** Furnish a changing room and spring-fed outdoor pool with the two craftable kits. The slatted bench, cloak rail, dipper pail and gated overflow work in game. The owner selected furniture for this collection. [Contents and playtest](features/winter-market.md).

| Iceland idea | What players could do |
| --- | --- |
| Geothermal rye pots | Bury a lidded pot of dough in warm ground by a spring, mark the spot, then dig up a dark loaf to slice and share. A baker at the Christmas market could demonstrate it. [Laugarvatn Fontana bakery](https://fontana.is/rye-bread-tour) |
| Turf-roof building set | Lay flowering or snow-dusted turf over gables, edge it with stone and join several small houses along one passage. A timber drying shack could hold nets and racks of fish. [Keldur turf farm](https://thjodminjasafn.is/en/soguleg-husasofn/keldur) · [Vatnsfjörður drying shack](https://www.thjodminjasafn.is/en/soguleg-husasofn/hjallur-i-vatnsfirdi) |
| Bathhouse furniture | Fit a spring-fed outdoor pool with a slatted changing bench, a peg rail for cloaks, a carved dipper and a stone overflow spout that visibly runs when connected to water. |
| Knitted horse tack and apartment textiles | Weave a two-color geometric border once and carry the same pattern onto a saddle blanket, a bed runner or a wall hanging. |
| Black-sand headlands | Place occasional basalt-column sea arches and a small, tide-worn boathouse along cold coasts. Leave a navigable gap under the arch for players to sail through. |
| Puffin colonies | Watch puffins nest in cliff-top burrows, dive from ledges and return with fish. A field-journal sketch could reward observing a dive and a landing. |
| Icelandic horse post | Ride the existing breed between trail huts, stamp a route card at each stop and earn a patterned blanket for finishing the route. |

## November 16 — city expansion first, then the selected Jug sinks

Owner priority is to build the district first, then fit the businesses individually. The local waterfront layout adds a working rental market, Deepstead under the original town and West Gate Harbour. The original waterfront was installed on November 19. The later coastal raid routes and service counters passed their local walkthroughs on November 28. [Implementation, commands and evidence](features/western-city-and-undercity.md).

- [x] **Second walled quarter (November 17).** The revised local design encloses the western courts in a separate curtain with two gatehouses and fourteen round towers. A five-block-wide crossing links the facing gates across open ground. The north wall clears the existing wheat field and buried masonry. Use this ring for the terraced migration. [Design and validation](features/western-city-and-undercity.md).
- [x] Build the local architectural prototype: 48 furnished rooms across three five-storey buildings, six service shells, market pitches, a rotunda/gallery and two underground stair routes. Geometry and normal-walking checks pass. The flat prototype's complete rendered installation/rollback/reopen lifecycle passed; the furnished architectural views have also been reviewed locally.
- [x] Obtain read-only current western-region copies and identify the large elevation drop/water basin. Keep world copies outside Git. The flat prototype is unsuitable for the live site; retain the installer's refusal until a terraced/waterfront plan and owner-build preservation review are complete.
- [x] Validate the flat prototype's local installer: persistent before-images, full revalidation, later-edit refusal, pause/resume/rollback, save/reopen and public doors. The rendered lifecycle passed and restored every authored cell; this does not make the flat layout suitable for the live basin.
- [x] Build the separate terraced architectural review: three courts at Y66/84/102, a stair avenue, 48 rooms, two lower undercity entrances and known-build exclusion pockets. All walking/exclusion checks pass; it is a test-only alternative pending visual/site acceptance and a water-safe installation plan. Moved both underground wings north and adjusted the stair entry/supports around existing mine blocks; the latest copied-world audit finds no affected stairs, doors, torches or containers. A disposable copied-terrain review preserves container payloads. The reference aquifer check exposed 41 openings; the candidate now closes them with a full underground shell, and the final copied-terrain run remains dry after scheduled fluid updates. All 18 geometry/reader checks and four focused server checks pass. Fresh ownership/tunnel/fluid review and the terraced migration remain required. Excluding known blocks alone is insufficient.

- [x] **Expand the existing server city westward from its west gate.** The live increment finished all 1,662,582 surveyed cells on November 19 and retained its before-image. The saved-state check confirmed the old town and the underwater chest. Later public-works revisions have their own installation status. [Western district](features/western-city-and-undercity.md).
- [x] **Taller apartments:** build six-, seven- and eight-storey houses with 72 rentable interiors and shared roof terraces in the new quarter. Existing occupied buildings require an individual retrofit survey.
- [x] **Deepstead:** extend the underground district beneath the original town. Link three circular tiers, nine workshops, the central watchtower and the lower waterworks to the bridge between the two city gates.
- [x] **West Gate Harbour:** connect the western gate to the water with a quay, three piers, harbour light, customs clock, waterfront shops, market and two moored display ships.
- [x] Validate routes and render the combined apartments, mine and waterfront on a local copy of the saved terrain. The install opened 72 units, preserved the shipwreck chest and other containers, and kept the mine dry. Rollback restored all 1,662,582 surveyed states after normal fluid and gravity ticks.
- [x] Add a modest upper storey to four original-city properties, with compact craftable counterweight lifts and individually surveyed retrofits.
- [x] Staff the original streets, western courts and docks with human guards. Add three apartment managers, dwarven residents, two guild shops and a three-tier watch in Deepstead.
- [x] Build Stonewright’s Hall and the Copper Kettle in Deepstead, each with a resident dwarf and ten shop-exclusive products. Add an in-place upgrade for previously installed waterfronts. [Stock and operator commands](features/western-city-and-undercity.md).
- [x] The November 19 installation completed the original site preparation. The November 28 read-only harbour survey found occupied market stalls. On the furnished copy, infantry reached Customs from both beaches, walkers held each landing and walkers on both paved quays reached the forecourt. [Coastal raid routes](features/western-city-and-undercity.md#western-raid-approaches) · [Live harbour occupancy](features/winter-market.md#november-28-live-harbour-survey). Survey current conditions again before future live construction.

After the city shell is ready, implement these selected features individually in this proposed order:

1. [x] Apartment rentals (idea 3): weekly Jug leases, tenant-owned furniture and an operator tool for custom interiors. Include lease and belongings recovery checks in local acceptance.
2. [x] Ragna sells two furnished room sets, a bay-window kit and a covered-arcade kit. [Furniture showroom](features/western-city-and-undercity.md#western-trade-counters)
3. [x] Player market-stall leases (4), then auction-house fees (5).
4. [x] Postal service (6), then equipment refurbishment (10).
5. [x] Horse tack boutique (14), then stable services (15).
6. [x] Pet cosmetics (16), then tailor/wardrobe shop (17).
7. [x] Mara makes framed player portraits, armoured statues and gilded patron commissions. [Portrait studio](features/western-city-and-undercity.md#western-trade-counters)
8. [x] Community town improvement projects (12), using explicitly reserved upgrade sites.
9. [x] Designed workshop rentals and commissioned manufacturing. The proposal covers ingredient custody, processing costs, queue ownership, cancellation, recovery and delivery. Payment and manufacturing remain at the design stage. [Workshop design](features/western-city-and-undercity.md#workshop-rentals-and-manufacturing-commissions-proposed-design)

The owner accepts the tree-farm-to-shop apple/cocoa routes as ordinary farming income. Do not remove broad building/sapling support solely to eliminate those routes. Money sinks, rather than punitive restrictions on normal farming, are the selected direction. Other numerical essence findings remain separately documented; do not silently describe their audit as passing. No charges for basic pet recall/recovery or protected-death belongings are approved here.

- [x] **Existing-world climate migration.** Live release 20261118.2 uses the saved origin X1296/Z400 for new Overworld terrain. The maintenance record confirms runtime boundary checks and retention of generated chunks.

- [x] **November 16 combined release.** The integrated batch reached main through squash PR #614 (7cc0e31b47). Both server and client received 20261118.1. The owner approved the intentional conversion routes and the merge override. PR #612 was held separately.

## November 15 — spawn-relative Overworld climate bands (local implementation and migration validated)

- [x] **North/south climate bands anchored to spawn.** Local tests covered independent profiles, generated terrain and reopening saves. Live checks on release 20261118.2 confirmed the bands around X1296/Z400. [Original acceptance](features/spawn-relative-climate.md).

| Location relative to spawn/city | Requested biome mix |
| --- | --- |
| About 2,500 blocks north and farther north | Arctic/frigid biomes only. |
| Central area, between the northern threshold and about 2,000 blocks south | Retain the normal central biome mix. |
| About 2,000–4,000 blocks south | Hot belt: deserts, tropical biomes and jungles. |
| About 4,000–5,500 blocks south | Temperate belt again: taiga, forests and grasslands. |
| About 5,500 blocks south and farther south | Arctic/frigid biomes only again. |

Implementation planning: resolve and persist the exact spawn/city climate origin (north is decreasing Z, south increasing Z), choose compatible vanilla/custom biome pools and transition widths, and account for appropriate oceans/rivers and seasonal behavior. Reuse the [World Designer](WORLD_DESIGNER.md) model/serialized generation framework where applicable. Plan how this applies to newly generated terrain and existing explored regions while preserving the spawn city, player builds and claims; do not silently regenerate existing chunks.

Dispatch status: all four workers resumed and delivered. Codex integrated the combined 18-patch series locally, verified its hashes, corrected the pinned-game API and registry lifecycle, and added an actual-export regression fixture. Combined Minecraft validation passed locally before the 20261118.2 live climate migration. Codex also fixed inherited history-dependent biome ties only for opted-in climate sources.

- [x] New World Designer climate opt-in: editor controls/overview/export, frozen authored origin, compatible surface pools, caves/paint preservation, codec lifecycle, consistent base lookup and combined runtime checks. See the feature ledger for exact evidence and limits.
- [x] Prepare and validate existing server-world climate migration: inspected the actual saved spawn/city anchor and tested the narrow saved-generator edit with preserved biome samples and two reopenings. [Evidence and rollback limits](features/existing-world-climate.md). Release 20261118.2 subsequently installed the migration for newly generated terrain.
- [x] Added Ominous Woods and Origin Valley to seasonal grass and foliage. Server tests verified both colour memberships and that frozen oceans keep their existing seasonal tag settings. [Seasons](features/seasons.md)
- [x] Fixed the ocean and shoreline barnacle generation boundary. Two fresh-world comparisons on seed `7291351` eliminated the far-chunk diagnostics and reproduced all 367 sampled barnacle positions and attachment states. [Fix and reproduction steps](features/barnacle-generation-bounds.md).

## November 14 — Thanksgiving batch 2: feast side dishes (local, Claude Code)

- [x] **Six Thanksgiving side dishes implemented and locally reviewed.** Glazed Carrots, Roasted Root Vegetables, Scalloped Potatoes, Apple Cranberry Crisp, Stuffed Mushrooms and Skillet Corn Cakes have recipes, sculpted placed models and food/drop behavior. Combined server cases, protected-town pickup, `c:foods` membership and the actual client gallery pass. Codex inspected every dish; owner play review is still separate. [Record](features/thanksgiving-dishes.md).

## November 14 — next Thanksgiving expansion (local, validated)

- [x] Complete selected combined validation of the integrated four-worker weapon, pirate ship, food/decor and horse/Pegasus/crossbreed package. Final run passes all 440 server cases; all 31 selected client classes pass, including the corrected tooltip/HUD and clear two-client horse views. Resource/economy audits and personal Minecraft image review pass. Owner play review and publication remain separate. [Evidence and limits](features/thanksgiving-expansion-nov14.md).
- [x] Safe seasonal harvest craft installation implemented locally: four lawn scenes, dry-run reporting, exact saved ownership, whole-footprint/buffer checks, repeat/reload/owner-override tests. All ten server cases and actual town client gallery pass. Owner additions, church slot machines, doors, stalls and walking lanes are preserved; no live world changed.
- [x] Review and locally integrate ready PRs #600/#609/#611 against verified unchanged main/heads. Resolve overlaps, preserve local fixes, reconcile selected economy consumers, repair still fuel-container extraction and validate together. Remote PRs remain unchanged; #596 and #593 still report conflicts and 27 others are drafts. Publication/merge is a later step.

## November 14 — Thanksgiving crafts and horse review (local)

- [x] Four-worker Thanksgiving package: all four initial bundles and follow-ups integrated locally (27 new props, three refinements, two reuse decisions), with personal generated-preview review, 62 combined Python checks, initial combined compilation and full data/model audit passing. Canonical seating, cross-part claim/explosion protection, public corn toss and fluid-resistant arches are implemented; all 27 essence values reproduce from the game JAR, and 19 inexpensive props are tablet outputs. All 118 selected combined server tests and six client suites pass; the final close-up/HUD-isolation rerun and personal Minecraft image review are complete. Local only, ready for owner play review. [Scope and acceptance](features/thanksgiving-craft-package-nov14.md).
- [x] Finish horse/Pegasus observer review and corrected-seat rerun. Five ground breeds have spawning, fitted tack, bounded traits, saved crossbreeding and cargo; Pegasus has survival spawning, breeding, flight and a light pack. Final server tests, single-client rider/flight checks and two-client replication pass. Codex inspected all five unobscured breed views and grounded/airborne Pegasus; the two-pixel seat mismatch is fixed. [Gameplay and remaining proposals](features/horse-breeds.md).
- [x] Complete selected local integration validation of the A–D/E–H deliveries and aircraft aim follow-up. The local merge preserved existing fixes; compilation, eleven focused Python checks and art validation pass. The three raid failures from the first 52/55 run are repaired: the focused raid/homestead rerun passed all 30 tests, including the full city scenario. All 118 selected combined server tests now pass, including this cohort. All six selected client suites pass; representative rendered review is complete. Two-client observer/load checks remain separate follow-ups. [Integration and limitations](features/nov14-local-integration.md). Cloud delivery is not local validation or deployment.

## November 13 deliveries — integrated and reviewed November 14

- [x] Claude E: unified encyclopedia tech/magic route maps, per-step guidance and live recipe links. Server routes and rendered navigation/minimum-GUI checks pass; equipment stays usable without research gates.
- [x] Claude F: close the demonstrated essence-to-Jug General Store loop by refusing formable supplies. Combined economy regressions pass; convenience-only outputs are preserved.
- [x] Verified the 19 sawmill log recipes documented in the November economy audit against the approved shared budget. Each consumes 32 essence worth of logs and returns at most 49 essence in planks and sawdust. The full packaged catalogue passed the existing conversion regressions. [Balance decision and verification](features/convenience-transmutation.md#november-30-verification-of-the-wood-recipe-budget).
- [x] Claude G plus Codex repairs: guard line-of-sight repositioning, intentional raid approaches, bounded recovery and holding without random wandering. Selected raid and full-city scenarios pass; owner builds/claims remain protected.
- [x] Claude H: opt-in reproducible benchmark tooling and mock-player isolation fixes. Isolation/runtime cleanup checks pass.
- [x] Run and record [local server tick, memory and client frame baselines](features/server-load-benchmark.md#results) with two trials per workload. Keep hosted multiplayer capacity separate. The [horse and Pegasus observer review](features/horse-breeds.md) was completed earlier.
- [x] Prior A–D polish integrated: storage-cell tint, color-applicator faces, connected home geometry, aircraft transforms/HUD, and guest wardrobes/held-item alignment. Selected server/client tests and rendered review pass. Existing recorded weapon/model limitations remain in the feature ledger.
- [x] Codex: reviewed all delivered patches, preserved the dirty checkout, fixed local integration defects, and completed the 118-test selected server cohort, six client suites, resource/Python checks and personal image review. No publication or deployment.

The original A–D ZIP is retained under `build/nov13-review` (SHA-256 `7e7c416c778893e1830d7658e1265c6dae080e2c4f0684a1960b41336779e679`; all 21 checksum-listed files verified). Later E–H, aircraft and holiday deliveries are recorded in [the November 14 integration ledger](features/nov14-local-integration.md) and [holiday acceptance](features/thanksgiving-craft-package-nov14.md). These current results supersede the earlier cloud-only/pending-local checkpoints. The whole repository suite, a two-client observer and load validation are not claimed by these selected local checks.

## November 12 — parallel repair and companion followup

- [x] Local aircraft flight-help layout: all controls fit at 854x480 and 640x480, including rebound keys; the rendered HUD tests and uncluttered captures pass on November 14.

- [x] Claude A: audited the 164 reported item/model IDs against supplied originals and added regression coverage; the reported runtime mappings were already repaired on main.
- [x] Claude B: repaired missing faces in six backpack handles and three rope models while retaining intentional openings; focused checks and art audit pass.
- [x] Claude C: shared aircraft attitude helper and banking regressions integrated; rendered steering, F5 and sound-resource checks passed. Existing bank direction was correct; no extra sign flip applied.
- [x] Claude D: integrated companion API compatibility, full-affection meals, event-driven outing milestones and ceremony persistence/permission fixes, with adult-only eligibility.
- [x] Codex: preserved dirty work, integrated all deliveries, corrected race-timeout rewards and Activities layout, and completed combined local validation: 3,795 required server tests, four selected rendered client classes, 23 Python checks, compilation and art/repository checks.
- [x] Review the [connected tables, fountains, Christmas bulbs and bathtub taps](features/dec03-model-repairs.md#connected-decorations) in the packaged client. The [November integration](features/nov14-local-integration.md) covers the storage-cell tint and color applicator repairs. December held views include the applicator and two cells.
- [x] Review storage-drive geometry. On 3 December, `StorageDriveReview` rendered empty and populated drives, all five item and fluid tiers, and the single-cell chest facing all six ways. Both unpowered bays and powered indicators line up in the native client, including the oblique close-up. The original meshes are unchanged.
- [ ] Missing donor art and owner visual acceptance remain open.

All four November 12 Claude workers and the November 11 expansion are delivered and integrated locally. See [local integration evidence and limitations](features/nov12-local-integration.md). No release or live restart.

## November 11 — guest personalities, outings and ceremonies

- [x] Implement the owner-approved [four-worker companion expansion](plans/jze-guest-expansion-nov11.md): appearance/wardrobe; personalities/errands/banter/rivalries; outings/home visits; milestones/weddings/opt-in notices. Preserve existing guest mechanics and owner builds. Local/review only; all four deliveries are integrated. Combined local runtime validation passed; see the November 12 integration record for exact coverage and remaining visual limits.

## November 9 — JZE unique town guests and relationships

Owner-approved Jughead request. Full scope, roster, clarification holds and work split: [feature plan](features/jze-town-relationships.md). Keep implementation local/review-only.

- [x] One persistent NPC per approved character across the server; no per-player copies or duplicate respawns after unload/restart.
- [x] Gift/fetch quests raise saved player-to-NPC affection to a cap before marriage. Server validates quests, items, distance and repeat submissions.
- [x] Exactly one spouse per player and one player per NPC; atomic acceptance prevents competing proposals from both succeeding.
- [x] Divorce releases both partners; **both have a seven-real-day remarriage cooldown**, persisted across restarts.
- [x] Reuse town/custom NPCs and shared UI; show affection, current request, availability, proposal confirmation and cooldown clearly. Preserve owner-placed city objects and existing NPCs.
- [ ] Add the approved JZE roster with distinctive Minecraft-style appearances; Brittany Venti and Agnes Tachyon are confirmed. Rooni needs an identifying reference; Remielle, the unnamed guest and Jakeey's K-pop choices remain pending, not guessed.
- [x] Validate duplicate prevention, competing proposals, inventory consumption, unload/reload, divorce/cooldown and rendered UI together before release.


- [ ] **Appearance acceptance and pending identities:** 32 authored character-inspired skins and model accessories plus protected lawn preview/placement commands are implemented locally. Review their likenesses and identify the four held entries. No live-city placement. [Art record](audits/jze-guest-appearances.md).
- [x] **Resolve roster scope discrepancy locally:** all 32 identified guests support friendship; romance remains restricted to the reviewed eligible adults. Fourteen held characters cannot marry. Unidentified entries remain unavailable.
- [x] **November 11 local foundation verified:** 26/26 guest server tests and real client UI/confirmation checks pass. Full sweep was 3,744/3,745 before correcting one test-only assertion. [Evidence and limitations](features/jze-town-relationships.md#final-local-validation--november-11). Not released.

## November 8 — reported hydroponics water input failure

- [x] **Local hydroponics fix:** clarified that the bay takes Nutrient Solution (fertilizer + water in the Chemical Reactor), not plain water. Gauge, bucket refusal messages, item tooltip and handbook now agree. Claude's patch integrated locally; all six full-multiblock fluid tests and rendered empty/filled gauge checks passed November 9. Not released.

## November 9 — local imbuement repair

- [x] Chamber hand insertion accepts lapis for Source Gems. All 17 Nouveau expansion server tests passed on the local integrated build; see [evidence](features/nov7-priorities.md). Not released.

## November 7 — owner-selected priorities

See [ordered work and delegation](features/nov7-priorities.md). First fix trading tooltips, lapis imbuement and powered night vision. Then #3 equipment, #4 mineral processing, #5 tablet building outputs, #6 city raids, #7 walker cockpits, #8 harvest city transition, #11 garden pacts, and finally roaming pirate ships. Keep this batch local until reviewed and tested.

- [x] **November 9 local batch verified:** equipment, mineral routes, reviewed tablet decorations, city combat/cockpit, garden pacts, harvest feast and roaming pirate ships. Combined 3,718 server tests passed; final pirate correction passed all 35 focused cases and rendered ship checks. [Exact evidence and limits](features/nov7-priorities.md#current-completion--november-9-local-batch).
- [ ] **Before release:** owner visual/balance review and populated city/ocean playtest; prepare a separate release and request restart confirmation. Current work is local only.


## Pharmacy follow-up — November 4

- [ ] Add companion automation to pharmacy machines after reusable Precision Process Modules can be supplied and retained safely in upgrade slots. These eight forms currently remain outside helper assistance; preserve the existing 40 supported industrial processors.


The chemistry/pharmacy manufacturing foundation, existing drug roster, shared strain rules, visual profiles and item-art batches are implemented locally. The owner accepted the current result for now and requested commit/push/PR preparation on November 4. Remaining work stays open here; the [delivery plan](features/pharmacology-remaining-batches.md) and [latest art/HUD record](features/pharmacology-item-art-6.md) distinguish completed work from future scope. Prepared with OpenAI Codex (GPT-6 family).

- [ ] **Review pharmacy textures in ordinary play.** Revisit all finished drugs, ingredients, stocks, formulas, effect symbols and whole machine models for recognizability, held scale, stack overlays, lighting, color-vision readability and consistency with the existing coffee/crop art. The current 146 item sprites and 39 effect icons are the accepted baseline, not the end of the art review.
- [x] [Four peripheral visions](features/pharmacology-reverie-visuals.md#december-peripheral-visions) including the large clock faces and moving pendulums. Built-in graphics and comfort checks passed locally.
- [ ] **Improve drug screen effects.** Review blur, drunk/double vision, sway, contrast, trails/afterimages and each drug's visual identity with native screenshots/clips. Improve the Clockwork imagery and depth; recheck overlapping drugs, overstrain, Reduced Motion, intensity controls, Visual Off and supported graphics/shader configurations. Preserve useful gameplay cues and readable HUD/menus.
- [x] Build the [Meridian Clockwork Elf realm](features/meridian.md), its three animated merchants, entry dial, portable watch, clock tower and furnishings. Local implementation on 3 December.
- [x] Implement saved visits and bounded returns. The game moves the same player. Native checks cover entry refusal, trading, clearing the vision, a blocked anchor, expiry, damage, falling, manual exit and ticket recovery on rejoin.
- [x] Add merchant offers, a Dream Bearing craft branch, and a press that uses all three Dream Study imprints. The [stock and costs](features/meridian.md#stock) leave ordinary progression intact.
- [x] Reopen a saved visit in a fresh Minecraft process and verify the exact return, ticket cleanup and all four purchased bearings. See the [restart fixture](features/meridian.md#process-restart-fixture).
- [ ] Verify two simultaneous human shoppers on a dedicated host. Review endgame prices and decide whether to extend the optional manufacturing branch beyond the watch, press, instruments and tiles.
- [ ] **Review full progression and balance.** Play through acquisition, cultivation, machine/tool gates and complete manufacturing chains; tune ingredient/packaging costs, long benefits, XR/patch tradeoffs, premium alcohol grades, family replacement/tolerance, combination strain and high-strain penalties. Retain the positive-first design and no injury/combat-debuff upkeep.
- [ ] **Close pharmacy integration and validation gaps.** The English strain guide and forecast now explain online decay. Check remaining localizations, complete full generated-data/recipe/economy and CI checks, test optional integrations absent and external shader packs, and run a representative performance check plus a human two-client dedicated-server session. Cover private cues, simultaneous machine/trade use, conservation, save migration, reconnect/death and the future dimension's return paths. Earlier automated/native checks remain evidence of their stated scope, not these missing checks.
## November 15 — current server world climate

- [x] Implement opt-in persistent climate wrapper and preserve procedural valley state.
- [x] Prepare narrow metadata migration around the existing town origin, preserving existing chunks.
- [x] Focused candidate validation passed: 5 server checks, 7,928,159 pure assertions, existing-save migration client test and 23 Python checks.
- [ ] Finish reviewed release; obtain restart approval, warn players for 30 seconds, activate on the current world and verify future generation. [Record](features/existing-world-climate.md).

## November 3 — raider crews, companion stable, placed-food remodels, Thanksgiving decor (local, Claude Code)

Owner request, 3 November 2026. Local working branches only: nothing is committed, pushed, released or deployed. Codex reviews, integrates and tests. [Ledger](features/holiday-batch-nov3.md).

- [x] **A — Raider crews implemented and tested locally:** visible walker drivers/blimp pilots, raid-party ownership, save/reload, bailout, driver-loss shutdown, guarded standoff and bounded stuck recovery. All 52 combined server tests pass, including crews and gate approaches. Rendered crew test passes. A full populated live-city raid has not been playtested. [Raiders](features/raiders.md#crews-november-2026).
- [x] **B — Companion stable screen implemented and tested locally:** wood/leather styling, portraits, health/bond, status/KO countdown, behavior controls and keyboard navigation. Real client checks pass for recall/deploy, Stay, keyboard selection, recovery lock and 640×480 layout; screenshots reviewed. Not an exhaustive GUI-scale or two-human multiplayer test. [Record](features/pet-inventory-nov2.md#companion-stable-screen-3-november-2026).
- [x] **C — All eight placed-food remodels integrated locally:** sculpted dishware and ingredients, source generators, textures and collision/opaque-face tests. Rendered client test passes; clean 1280×720 in-game visuals reviewed. The shared [food modelling guide](FOOD_MODELS.md) records the style for future dishes. [Record](features/placed-food-remodels.md).
- [x] **D–G — Thanksgiving decorations integrated locally:** 19 new craftable blocks plus the Autumn Leaf Table Runner; existing equivalents reused. Placement, drops, garland connections, candle interactions and runner swaps pass combined server checks. Gravy boat refined. Twenty new essence entries generated without changing existing values. Rendered client test passes. [Record](features/thanksgiving-decor.md).
- [x] **Thanksgiving group B — woodland harvest crafts.** Eight decorations passed the [combined Minecraft review](features/thanksgiving-craft-package-nov14.md). [Museum comparison](features/thanksgiving-woodland-crafts.md#source-notes) distinguishes supported forms from the game designs. The Peabody index was available as catalog text only.
- [ ] **Before release:** owner visual playtest, optional full-city raid soak test, and separate approval for any live restart. No town decoration migration or owner-placement changes were made. Existing 48 imported-model geometry audit findings remain a separate priority; this batch adds no findings. Whole-repository generator limitations remain recorded in the ledger; do not label the full repository audit green.

## Thanksgiving festival — November 1

- [x] **Phase 9 — Optional chess/checkers wagers completed locally.** Free by default; 1/5/10/25/50 Jugs each, mutual consent, Exchange escrow, winner/draw settlement, refunds and saved receipts. Nine board/wager server tests, two Exchange regressions and rendered/input client validation passed. No deployment. [Evidence](features/thanksgiving-festival-nov1.md).

- [x] **Phase 6 centerpiece/migration — verified locally November 9, not released.** Larger 5x3x5 cornucopia with lanterns; versioned November 4–30 scene; whole-multiblock owner protection. All 15 city and 3 prop-related tests plus rendered day/night review pass. Legacy layouts and owner placements preserved. [Evidence](features/nov7-priorities.md).
- [x] **Phase 6 feast sites verified locally November 9:** finite public servings, no refill after consumption/reload, protected owner food/furniture, clear entrances and stall lanes. Combined server and rendered interaction checks pass. No live town migration yet. [Evidence](features/nov7-priorities.md).
- [x] Fixed `harvest_costume` equipment metadata locally: valid transparent vanilla layer preserves the custom costume renderer. Native codec and rendered festival client test pass (November 9); four resource tests pass. Not released.
- [x] **Phases 7–8 — Checkers and chess completed locally.** Shared free-play interfaces, saved two-player matches, live carved pieces and server-checked moves. 31 rules assertions, four server tests, two resource tests and rendered/input client validation passed. Optional wagers are now completed in phase 9; no publication or deployment. [Evidence](features/thanksgiving-festival-nov1.md#phases-78-final-validation--november-2).

- [x] **Phases 3–5 — Dishes, giant turkey and November costumes completed locally.** Four dishes with recipes/serving models, a 24-portion 3×3×2 turkey, year-round player Pilgrim outfits and reversible November citizen/raider overlays. Six resource checks, seven server tests and the final rendered client review passed. Owner artistic/playtest feedback and publication remain separate. [Feature record](features/thanksgiving-festival-nov1.md).

- [x] **Phase 1 — Local food/table/truce verification.** Three resource tests, five server tests and two rendered client classes passed. Fixed repeated carpet application consuming another carpet; reviewed all 27 revised meals and connected/split linen tables. Local only; owner visual acceptance and remaining festival phases are separate. [Evidence](features/thanksgiving-festival-nov1.md#phase-1-completed-locally--november-1-2026).

- [x] **Phase 2 — Remaining food placement.** 397 additional edible items have solid serving models, component-preserving placement/pickup and safe drops; 471 current edible items are covered including existing food blocks. New servings render on Feast Tables. Two resource tests, three server tests and the full-catalog client gallery passed. Local only. [Evidence](features/thanksgiving-festival-nov1.md).

- [x] Implement the [Thanksgiving festival request](features/thanksgiving-festival-nov1.md) locally. The nine phase records above cover the original feature list. The [December serving checks](features/placed-food-remodels.md#complete-tabletop-catalog) supersede the historical food counts. Owner review and deployment are tracked separately.
- [ ] Choose November joke-event ideas from the same feature record; these are proposals, not implemented content.

## PRIORITY FIXES — October 31 release follow-up

- [x] **P0 — Pebble world-generation crash:** use native waterlogging properties across shared household decorations; 34 focused server tests passed, including dry/underwater generation, bucket handling and saved states. [Hotfix evidence](features/twigworks-waterlogging-hotfix.md). Server/client rollout is tracked separately; this checkbox records the code repair and tests.

Owner authorized publishing this update on October 31 with unfinished work kept visible here. This supersedes the earlier local-only publication hold; each live server restart still needs separate confirmation and a 30-second player warning.

- [x] **P1 — Cross-collection economy and catalog closure (local November 1).** Fixed all eight original Python audit failures: explicit essence values and conversion conservation, Encyclopedia links, JEI catalog/serializer coverage, scaffold/portcullis recipe collision, and the runtime acquisition registry/routes. Added owner-approved balanced progression recipes and restored supplied chest loot. All 296 Python checks pass across the full sweep and six environment retries; the final 10 targeted progression checks and all 14 focused server tests pass. No broad tablet-output expansion, commit or deployment. The 78 previously deferred acquisition entries and model backlog remain separate. [Evidence and regeneration instructions](features/newest-owner-collection-oct29.md).

- [x] **Original-model geometry review.** The [708 historical candidates](reports/newest-original-art-oct31.json) were narrowed to 48 assembly seams after the overlap repairs. Source-specific checks now cover those openings. [Current audit and limits](features/dec03-model-repairs.md).
- [ ] **P1 — Recover missing original files and finish their integration.** Two monastery dead-end templates; Home saddle and mangrove-zaisu geometry; two trophy skins; four cherry-waffle door variants; content for the empty Fast Paintings folder. Do not count unavailable originals as completed or silently replace their art.
- [ ] **P1 — Owner/player visual and survival acceptance.** Check the new furniture, creatures/animations, botanical and arcane machinery, backpacks, equipment slots and crafting routes in ordinary play. Automated checks are recorded in [validation evidence](reports/newest-local-validation-oct31.json); they do not replace this acceptance.
- [ ] **P1 — Confirm the expanded suite on hosted CI.** Both game test tasks now use 6 GiB. The [complete local sweep](features/server-load-benchmark.md#full-suite-memory) passed at that budget. Verify runner memory and the hosted job before closing.

## Owned equipment access — October 29

- [x] Remove lingering research gates from owned equipment; 119 server tests, 153 item/slot pairs and 11 client equip/remove paths passed locally. Not published. See [equipment access](features/equipment-access-oct29.md).

## NEWEST ADDITION — October 29 local integration

- October 31 validation checkpoint: the available-content implementation pass is complete, including the later household, botanical, encounter, transport and presentation follow-ups recorded in [the collection ledger](features/newest-owner-collection-oct29.md). This supersedes the earlier 80% estimate and stale family-level “uncompiled” notes. **Combined gameplay validation is complete across the full sweep and repaired follow-up; original-art review and owner acceptance remain. This is not a release-ready claim.**

- [x] Preserve and hash-verify all 98,589 supplied files across 38 folders; retain original artwork, geometry, animations and notices.
- [x] Implement the available active families and source-audited native adaptations, including late Lumisene, structure-sign and botanical machinery behavior. Exact bounds and intentionally inactive source entries are recorded in the ledger.
- [x] Fix native registration and worldgen loading failures found in the first combined runs.
- [x] Restore the three consumable window-frame ingredients and their original art/crafting routes; adapt loot number providers, entity predicates, legacy recipe tags and backpack dye recipes to the pinned Minecraft schemas.
- [x] Preserve generating-flower cooldown/diet state in drops without copying workshop inventories. Add regression coverage alongside the six-tier backpack cargo-preserving dye check.
- [x] Pass the combined 18 focused server gameplay tests (October 31, 19:08 local); common/client/test Java compiles. This is representative regression evidence, not every feature manually played.
- [x] Pass real equip/unequip packets for all 14 populated accessory slot groups without research (October 31, disposable client).
- [x] Pass the combined collection/accessory rendered checks after repairing hat/ statue hierarchy, missing optional candle/sink materials, CTM particles and 35 blank furniture inventory presentations (October 31, 19:51). Checked 837,276 block states and representative entity/block/item renders. No personal playtest or profile changes.
- [x] Complete the 3,263-test server sweep (3,258 passed, five old expectations failed), repair those five expectations and pass the 58-test combined follow-up without optional integrations, including all 19 NEWEST regressions. Evidence and exact limits are in the collection ledger.
- [x] Pass native model-reference, data/recipe, diagonal-connection and alchemy reachability audits.
- [x] Assemble the local candidate and verify its stable archive CRC, checked implementation classes and 49,612 source-matching NEWEST/Ars Additions resources. No publication or personal launcher changes.
- [ ] Finish owner visual acceptance of the [November repairs](features/visual-cleanup-nov1.md) and [December local checks](features/dec03-model-repairs.md) on the shipped pack. Preserve original artwork where a donor is still missing.
- [ ] Recover the five missing Undying Charm animation frames: supplied and runtime PNGs are 16x16, but source metadata requests six frames. Preserve the supplied image; do not claim the absent animation is complete. [November 1 evidence](features/visual-cleanup-nov1.md).
- [ ] Obtain missing originals when available: two monastery dead-end templates, Home saddle/mangrove-zaisu geometry, two trophy skins, four cherry-waffle doors and content for the empty Fast Paintings folder. These are not counted as supplied completed content.
- [ ] Owner/player visual/playability acceptance remains a priority fix above. Owner authorized publication on October 31 with these limitations; restart confirmation is still required before live deployment.

## Crafting recipe conflicts — October 29 local

- [x] Audit standard crafting layouts, tag intersections and mirrored/shapeless recipes against vanilla and the bundled dependencies; inventory all recipe types. Found 38 crafting-conflict pairs in this snapshot.
- [x] Add a small server-validated output picker below conflicting crafting results in the table, inventory and ME/Jug Nouveau storage grids. Preserve normal ingredient consumption and remainders.
- [x] Preserve chosen recipes in newly encoded ME crafting patterns; fix the magical terminal's incorrect catalog-slot click boundary.
- [x] Complete local validation: six server tests (including all 76 outputs from 38 conflict pairs), crafting-table/inventory client flows, rendered review and repository checks passed. Keep this batch local. See [crafting output choice](features/crafting-output-choice-oct29.md).

## Unified Encyclopedia and NPC mentors — October 29 local

- [x] Add technology, magic and transmutation starter lessons, live server recipe grids and current-inventory checklists, with separate technology/magic directories in the shared Encyclopedia.
- [x] Make every delivered guide reachable from the contents and remove the old 11-page truncation of newer reference pages.
- [x] Give existing General Store, Florist and Curios residents free Ask mentor lessons; mayor opens the mentor directory. Preserve shop transactions, NPC identities and the city blueprint.
- [x] Complete combined local server/client validation and rendered review: 28 server tests, three client test classes and a focused recipe-grid render check passed. Keep this batch local until owner approval. See [implementation and evidence](features/encyclopedia-mentors-oct29.md).
- [x] [Route tracing, personal quests and cosmetic rewards](features/field-journal.md) are available locally.
- [x] Extend [Find items](features/field-journal.md#find-items) to 245 local notes plus Blackpine Atlas links. Includes 48 harvest entries and more starting materials.
- [ ] Continue specialist station and regional sourcing coverage.

## Outstanding player-reported visual bugs — October 29

Local fixes and validation are tracked in [the October 29 follow-up](features/resource-bank-raid-fixes-oct29.md). Deployment/owner confirmation remains separate from these local checks. The local texture repair now passes runtime atlas and baked-block checks (11,818 textures; 360,887 Jimtafacts block states), and both bank directions passed on all seven aircraft. Keep the deployed-pack reports open until this patch ships and the owner confirms the result.

- [ ] **Confirm the shipped pack with the owner.** [December local repairs and screenshots](features/dec03-model-repairs.md) passed. Keep the original report below for comparison after release. Owner reports widespread purple-and-black missing-resource rendering, including Certus Quartz; Inscriber Engineering and Calculation Presses; paintballs; quantum entanglement content; 1k ME Item Storage Cell and other storage cells; Charged Staff; Color Applicator; Matter Cannon; Printed Silicon (reported as "print silicon"); Annihilation Core and other cores; crafting cards; Portal Frame; Blaze instruction manuals and related content. Treat these as reported display names/families until exact registry IDs are confirmed, not an exhaustive list. Inspect the supplied original models/textures and repair runtime item definitions, model/texture references and packaging as needed rather than substituting generic artwork.
- [x] **Audit the affected JEI pages locally.** [All 125 pages opened, including the repaired Home crash](features/dec03-model-repairs.md). [Ordered item IDs for the eight requested pages](reports/jei-pages-dec03.json). Original request follows. owner sees many missing textures on pages **105–109** and **59–61** at **1920×1080**. Record GUI scale, JEI layout/filter and exact item IDs because page positions can vary. Check the surrounding content families too, including inventory/held rendering and placed blocks where applicable; file-reference checks alone do not establish a visual fix.
- [x] Follow the aircraft heading in the pilot seat. In the original test the biplane turned 42 degrees while the pilot kept the same world heading. Both turns now keep the correct wing down in the cockpit and rear view. Checked seven aircraft in Minecraft, including free look and front F5. See [flight checks](features/visual-cleanup-nov1.md#pilot-heading).
- [ ] Owner flight check on the next matched build. Compare a sustained turn and a quick reversal in the original reported view.

## Simplified mineral sand processing — October 31 implementation

The owner requested fewer steps and **no new machines**. The [replacement processing plan](features/mineral-sand-processing-simple.md) uses only existing general-purpose processors and supersedes the October 29 proposal. All four lines and their immediate consumers are implemented locally; the feature record distinguishes automated verification from owner playtesting.

- [x] Titanium: Mineral Conditioner -> Chemical Reactor -> Arc Furnace, feeding existing titanium items; optional direct White Dye recipe in the reactor.
- [x] Zircon: Chemical Reactor -> Industrial Oven -> Precision Finisher, producing existing zirconia cutting inserts without the separate precursor/charge/shaping chain.
- [x] Rare earths: Mineral Conditioner -> Chemical Reactor, with independent 50% chances for neodymium, cerium and yttrium oxides, allowing all three together. Shared reactor output slots preserve old saves and commit rolls once; connect to magnets, optical polishing and an existing Efficiency Upgrade recipe.
- [x] Garnet: Pulverizer -> useful grit; craft reusable tools for the existing Workshop Bench and Precision Finisher.
- [x] Validate short routes, complete input costs, conservative alchemy values, existing machine layouts, saved work, recipe guidance and automated client synchronization. No new machine, extraction system or mandatory waste line.
- [ ] Owner survival-cost/balance acceptance and two-human multiplayer playtest; keep this separate from automated server/client checks.
## Astronomy and astrology: making the sky useful — October 28

The owner's brainstorm after Concordance Chunk E. Today the sky gives the Concordance's six patterns, the Orrery
Observatory's Astral Resonance and the Astrolabe's short attunements
([arcane-concordance-celestial.md](features/arcane-concordance-celestial.md)). These ideas give it more uses. The owner
chose star-bred lines first and it is designed; the others are not scoped yet.

- [x] Star-bred livestock, read-only Astrawand and [Star Husbandry and the Star Manger](features/star-manger.md). Six visible offerings, paired readings, witnessed mastery and shared recall.
- [x] Model [Angora and woolly pig coats](features/star-bred-lines.md) with clipping, timed regrowth, saddle clearance and dispenser support.
- [x] Extend Star Husbandry to [six mount types and 42 stable pieces](features/stud-farm.md), with a readable ledger, storage and Silk Down.
- [ ] **Star-bred lines, later phases.** Continue the remaining technology, species and crop work. The plan is
  [star-bred-lines-2026-10-28.md](plans/star-bred-lines-2026-10-28.md). Farm animals carry a line: four numbers anyone
  can read (Yield, Vigour, Fertility, Hardiness) and hidden gifts found by breeding. A baby born under a pattern takes
  its sign, which raises one number past its parents'. The owner's answers (28 October 2026):
  - genetics are a mix of readable numbers and hidden genes;
  - animals first, vanilla kinds as well as Jugcraft's;
  - forcing a trait has a cost and no other drawback;
  - a CRISPR-style gene lab is the technological route, and using both routes is better than either;
  - **the Astrawand reads only.** It is a slender conductor's baton in the look of the Wind Waker from The Legend of
    Zelda: a pale shaft, a gold grip and pommel, and a little star at its tip. It is a fan homage with its own name,
    and its art and model are drawn new for Jugcraft, not copied (LICENSE_POLICY.md, fan homages). The Astrolabe keeps
    its present work: gathering resonance and attuning.

  The [county fair](features/winter-county-fair.md) expands the playable roster to 30 kinds and adds shows and craft materials. Crop integration remains open.

  Phases: star-born animals and the Astrawand; the star rite; the gene lab; more kinds; star-bred crops (reconciled
  with the industrial crops' genes and the Concordance garden's grafts).
- [x] **Omens and horoscopes.** [Night Letters](features/night-letters.md) give optional personal bonuses. Encounter and price ideas below remain proposals. Each night's sky shifts the world a little, and the
  forecast says how. Examples:
  - a Full Moon makes the Alpha Werewolf hunt harder and his loot richer;
  - a New Moon thickens Vesperine's souls;
  - a comet night is lucky for expeditions.

  A town astrologer sells daily horoscopes, and villager moods or prices may shift with the sky. Omens stay bonuses,
  never gates: core progression must not wait for the right night.
- [ ] **Sky-tuned engineering (astronomy, tech-focused; needs refining).** Astronomy as the technology branch's tool,
  not magic. Starting ideas:
  - [x] [Tidal generators](features/harbor-tideworks.md) surge at full and new moon. Inland basins work year round and coastal sites produce 50% more.
  - [x] [Pattern clocks and a public observatory dome](features/public-observatory.md) are available locally. Town siting remains open.
  - rocket launch windows to Mars at planetary alignments, so astronomy plans space travel.

  Proposed [space travel timing](plans/space-exploration.md#flight) gives forecast alignments a fuel discount while keeping ordinary departures available.
- [ ] **Star-signs: constellations on gear and spells (needs more thought).** Learned constellations inscribed on gear
  or spells, waxing and waning with their pattern: a blade sharper under the Full Moon, a Lance stronger while the
  Winter Crown is up, a star forge that works only at alignments. Needs thinking through before any design.
- [x] [Forecast meteor falls, star iron and sky glass](features/falling-stars.md). A placed basin brings the event to a chosen spot without craters.
- [x] [Rebuild against the actual vanilla jar](features/mineral-sand-processing-simple.md#december-check-against-minecraft-263). All 17 current sand records and sources matched.
- [x] Run the sand game tests against the Gradle build. The packaged server sweep and the mineral sand client checks passed.
- [x] [Check new prices against recipes, registered items and the basic tablet](plans/alchemy-craft-review.md). Fixed the offline copy calculation and excluded a model-only ID. Installed amounts are unchanged.
- [ ] Review the 206 provisional entries, earned rewards, machine returns and multi-step conversions before publishing prices.

## Local cosmetic costume — October 26

- [x] Implemented locally: **Tony Tony Chompa costume**, using the existing bat costume as the
  fit/model baseline. Preserve the bat costume's **open face cutout**, showing the
  player's actual face. Adapt the costume silhouette, hat and antlers to the
  requested character; keep it cosmetic and compatible with the existing outfit
  slots and animations. The existing full-body baseline is `jugcraft:bat_wings`
  in `assets/jugcraft/costumes.json`, generated by `tools/decor14_data.py` and
  rendered by `CostumeLayer`; do not substitute the separate Bat Sweater.
  Keep the face opening transparent rather than painting a replacement face.
- [ ] Check the hat/antlers and costume fit while walking, sneaking and riding, on
  both normal and slim player skins, during the eventual combined visual test.
  Owner asked to queue this alongside the ongoing B–H work, not replace that work.

## Jimtafacts B–H — October 25 local follow-up

- [x] Complete and jointly validate the owner's selected native B–H batch. Added locally:
  counterflow exchanger, planner/library/field tools, surveyed robot routes, pump
  scan/tube, seven-stage water gel, industrial materials/thermal fluids, foam
  backpack fluid filling, containment box, Keeper/spider fixes, restored original
  statues, realm sky, Planar Sight/portals and guides. This continuation adds
  passive and active pipe blockers/facades, 34 lens/filter variants, original-art
  power adaptors with paid extraction boosts, connected endpoint arms, retained
  cutting blades and nine material-cutting recipes with interface requirements, charged Obscurator,
  in-place MFE/MFSU upgrade kits, journaled spatial container contents and a clickable
  computer program shelf. Added next: solid/hollow factory facades, original-art
  dynamite/sticky dynamite with ownership-bound remote charges, and original
  animated plasma launcher with bounded thermal processing. October 26 adds the
  original 17-state paintbrush, saved pipe-color boundaries (including cached
  transport), hopper/idle-dispenser/dropper spatial cargo, rubber trampoline with
  original sound, and shared cast/frame portal transit for permitted creatures
  and owner-thrown items. October 26 continuation adds the Chompa costume,
  original Keeper/Ice Spider statues, dispenser dynamite, relay-phased/transparent
  facades, realm border aura, opted-in read-only pocket guests, mounted portal
  groups, original factory gear progression, pipe-waterproofing conversion,
  water-only hydrating cells and journaled vanilla processors/closed shulkers.
  Added next: original-atlas Industrial TNT, six powders, eleven conserved small
  piles and the UU-Matter fluid-cell sprite. Deferred TNT ownership/claim/cargo
  regression is authored. Single-fill fragile fluid shards and consumed-container
  bottler handling are also local, with deferred conservation/rollback scenarios.
  Seven original-art workshop decorations/connecting frames, four shared-processor
  housings and the powered Cropmatron are now implemented locally too. Original
  sorter/buffer housings and a filtered advanced miner with retained samples,
  Include/Exclude UI and real tool costs are also local. The original resin sheet
  is implemented with support, slowing and a latex-bottle recipe. Original iron
  furnace/basic miner housings and six reactor material/fraction sprites now have
  native processing, conserved subdivision and radiation, and reactor slot rules.
  Refinery comparison is recorded; shared native chemistry remains authoritative.
  Common/client sources compile; combined server/resource checks and the relevant
  client groups passed after API, recipe/loot and runtime fixes.
  October 26 continuation implements the audited industrial families, bounded
  128-cubed transfers with supported container/lathe cargo and resident UUID
  recovery, and an isolated pinned Cobalt runtime with original ROM programs,
  terminal input and native peripheral adapters. Combined validation completed:
  full 2,559-test server pass, six client groups, then 15 spatial regressions and
  the resized terminal client rerun passed. Local JAR and evidence are ready.
  Explicit native limits (entity whitelist, 64 inventories, flat bounded computer
  storage, no HTTP/host mounts/external Java upgrades) remain documented. See the
  [exact implementation ledger](features/jimtafacts-b-h-local.md). Keep local;
  do not treat source compilation or retained assets as completed playtesting.

## Jimtafacts collection — October 23 local integration

**Historical October 23 release direction (not the new B–H test authorization):**
test and repair the existing combined candidate, then
prepare the coordinated release. Further implementation is tracked in
[Jimtafacts remaining work](features/jimtafacts-remaining.md). Earlier requests to
defer tests are superseded by the owner's October 23 release request. No test or
deployment is considered passed until its evidence is recorded.

October 25 checkpoint: 389 combined server regressions now pass, including the
Jimtafacts systems and affected older features; compilation, asset/data and
updater checks have passed. Full release CI and rendered-client checks remain
pending. Earlier "not run" text below describes the implementation checkpoints;
the [validation record](features/jimtafacts-integration.md) is the current evidence.

- [x] Preserve and SHA-256 verify all 17,598 supplied files; index named content, namespaces, legacy class generations and source-format issues.
- [x] Implement and validate the first 28 accessory/food item behaviors: native slots, cooldowns, acquisition, party protection and grave interactions. Source-parity and worn-model work remains below.
- [x] Validate the locally implemented 49 accessory/items, mimic/campsites, original wearable models and animations in the combined automated batch. Source defaults intentionally disable durability.
- [ ] Validate the locally implemented 113 named spells, source armor/models/animations, encounter behavior and 236 supplied templates across nine structures. The supplied irons_lib dependency now restores original player statue models and 23 poses locally; preserve native spell-level adaptations; see [structures](features/jimtafacts-structures.md) and [encounters](features/jimtafacts-encounters.md). Implementation is not yet a test pass.
- [ ] Finish network parity beyond the implemented P2P/cards, quantum storage, 32 cable attachment types, facade/anchor system, joined plane geometry, guide/card wallet, meteorites, bounded 2³/16³ spatial exchange and asynchronous dependencies. Physical ingredient escrow, per-face job-tree cancellation, original creative cell, item/fluid I/O fill/empty, fluid partitioning and bounded paid spatial anchors are local. Remaining: 128³/entity migration and the documented source/API differences. Validate all together at the end; see [exact network status](features/jimtafacts-network.md).
- [ ] Finish IndustrialCraft mapping beyond 22 shared processor housings, rechargeable/fueled gear, 29 crop varieties/genetics, recycling and metal-former production; retain consolidated power/agriculture/nuclear systems and finish distinct process gaps.
- [x] Run the [combined industrial review](features/industrial-workshop-review.md) for the lathe, boats, luminator, fluid regulator and distributor, solar distiller, steam condenser, four transformers, magnetizer, safe, barter and charging stations, six engine and dynamo models, glass tank, pump and chute. Added routing and interrupted daylight tests.
- [x] Review the second workshop set in the same build. The [display fixture](features/industrial-workshop-review.md) covers the charging, programming and advanced crafting tables, forge hammer, cutters, toolbox, brewing barrel, fourteen cable families, six terraformer plans, biogas jetpack and foam pack. The accompanying server suites exercise representative transactions and conservation.
- [ ] Check long loaded production chains, all six terrain transformations in representative biomes and two-player machine access in play.
- [x] Implement the 39 native transport variants, including obsidian collection, stripes placement/breaking, resource-specific lapis/daizuli/emzuli routes and filtered wooden item/fluid extraction. Original textures, directional collars, cargo/sample separation and bounded scans are local. This is native instantaneous transport, not the source travelling-item simulation or arbitrary item-use API.
- [x] Run the 60 required server checks covering the selected computer, transport, robot, paint, workshop table, upgrade and wire fixtures together. See the [December check scope](features/dec03-building-guide.md#workshop-checks). Broader coverage below remains open.
- [ ] Validate the 39 transport variants (including four independent Emzuli banks), three gate modifiers/parameter editor and five expansions together with lasers, integration tables, 20 robot programs and recovered animated quarry rails/drill. The focused December run covers routing and conservation. Validate the wider combination separately.
- [ ] Validate the locally implemented construction/paint/scaffold system, seven machine upgrades and fourteen heat/kinetic devices with original wind/water rotors, coolant, two-stage superheated/ordinary steam, 5×5×5 reactor vessel/ports and laser tables. Native boiler headroom interlock replaces source pressure explosions; existing JE/KE systems remain authoritative.
- [x] [Workshop computer review](features/jimtafacts-computers.md#december-4-monitor-and-computer-review). Inspect all 23 entries, the terminal and joined monitor art. Cover paginated printing, linked pockets, saved programs, integer control flow, local wired delivery, speaker limits and ordinary-user command rejection. Fix the see-through monitor margins and align touches with the centred canvas.
- [ ] Finish computer play checks for audio, two-player permissions, loaded cross-dimensional advanced modems and a successful authorized operator session. Full Lua/CraftOS compatibility remains unimplemented; native workshop instructions are explicitly labelled. See [computer scope](features/jimtafacts-computers.md).
- [ ] Finish combined survival, economy, visuals, multiplayer, save/restart and performance checks; prepare the local owner playtest before release.

[Scope, supplied files, implemented behavior and pending parity](features/jimtafacts-integration.md). Preserved content is not automatically playable content.

## Planes, furniture and graves — October 22 candidate

- [x] Integrate seven supplied aircraft with equipment/cargo, fuel, repair, ownership, weapons and retained models/animations. Correct grounded model/seat/weapon offsets.
- [x] Integrate 267 ready-made furniture blocks, 18 related items, 28 paintings and 317 recipes using supplied art and native seating, beds, storage and cooking.
- [x] Implement the bounded artisan editor, paid crafting/recycling and local design library; retain supplied workstation art.
- [x] Implement persistent owner-recoverable death graves with personal/global keep-inventory, totem and boss-lair exclusions.
- [x] Complete combined regression and rendered checks plus an isolated existing-world save/restart rehearsal; fix all sheet/sleeping-bag collisions and generator/atlas omissions.
- [ ] Complete final CI and prepare/publish the matching client/server update; do not promote before hosted startup.
- [ ] Owner confirms restart; warn players for 30 seconds, back up, deploy, verify, then promote the client channel.
- [x] Show each Artisan design in its inventory slot, including its panel colors and actual materials. Check the fallback for unreadable designs.
- [ ] Hosted two-account acceptance and owner flight/editor feedback. Review rotated or oversized parts and more materials for the editor.

[Scope, native-port limits and test evidence](features/owner-graves-aircraft-furniture.md).

## Town maintenance and updater rollout — October 22

- [x] Allow public doors, trapdoors, controls, seating and inventory-free workstations in Spawn City while protecting shared containers, stored resources, building and breaking. Preserve personal bank Ender Chest access.
- [x] Stop sleeping townsfolk from travelling; prevent city flak from using near-vertical fallback shots at unreachable ground targets; animate guard-walker movement and render seated guard pilots.
- [x] Include the merged Windows updater lock-handoff fix from PR #456.
- [x] Publish/deploy town/updater `0.1.0-alpha.20261022.3` from main `f904df3fd`: hosted startup verified and matching client channel promoted.
- [ ] Owner checks the real launcher update/relaunch and hosted town visuals. On October 22 the owner explicitly authorized rollout without the blocked launcher click-through; this is an outstanding acceptance check, not a test pass.

See [town release scope and evidence](features/town-updater-release-oct22.md).

## City defense and performance — October 22

- [ ] **Fix raid targeting and pathfinding (owner report, October 29):** raiders currently attack an arbitrary corner of the city wall where guards struggle to see or engage them. Choose reachable, intentional attack approaches; account for walls, gates and guard line of sight; add stuck-target recovery and guard repositioning so raids become visible fights rather than corner pileups. Validate ground units, mechas and aircraft against the existing city layout and player-placed obstacles. Preserve city-focused raids, protected builds and the guards' existing invulnerability. Partly addressed 3 November (Claude Code, not yet run): the walker engages unreachable guards from a standoff, blimps climb over obstacles, and marchers sidestep or skip a stuck waypoint ([raiders.md](features/raiders.md#crews-november-2026)). Guard repositioning and validation against the city remain.
- [x] Implement city-only raider targeting, combat-invulnerable guard crews/walkers, six tower flak stations, 250-block mounted-weapon targeting and the usable bank Ender Chest. [Implementation](features/city-defense-and-performance.md).
- [x] Pin compatible Lithium, FerriteCore, Krypton and ImmediatelyFast releases in the shared pack/server dependency lock.
- [x] Add read-only Candy Cavity chunk survey and [safe refresh procedure](CANDY_CAVERN_REFRESH.md).
- [x] Run combined server sweeps, repair the discovered issues, pass focused regressions with optional mods present/absent, and review both town client runs. Exact coverage/limits are in the feature record.
- [ ] Owner visual playtest, hosted multiplayer acceptance and existing-world upgrade rehearsal before the coordinated client/server update.
- [ ] Review exact old-cave coordinates, claims/builds and a consistent backup; test any approved refresh on a copy first.
- [ ] Design opt-in/progression triggers for player-directed raids later; do not restore equipment-blind random attacks.
- [ ] Benchmark server tick time, memory and client frame times under representative player load. Started: `ServerLoadGameTests` measures what a tick of an 80-machine factory and a 24-mob crowd costs the server ([server-load-benchmark.md](features/server-load-benchmark.md)). Memory, client frame times and real players are still to do.


## Local transmutation economy follow-up — October 21

- [x] Implement and automatically test convenience-only tablet, condenser and density-gem outputs; preserve saved valuables and balances, and import the supplied Exchange interface. See [feature record](features/convenience-transmutation.md).
- [ ] Owner-playtest the imported interface and convenience economy; keep out of the public update channel until the combined release is ready.
- [ ] Before public economy release, audit recipe conversions, collector fuel upgrades and NPC buy/sell prices. Tablets, condensers and density gems now share convenience-only output restrictions; ordinary supplies still feed crafting and trade chains.


## Next coordinated release batch — October 21

Owner requests larger update batches: prepare and test locally, then deploy the
server and promote its matching client update only when the owner says ready.
Do not promote each small addition separately. [Release sequence](SERVER_RELEASES.md#coordinated-release-batches).

- [x] Include Resourcify for in-game resource-pack/shader browsing and default Diorama's minimap off for fresh installs. Preserve existing player settings. [Implementation](features/pack-browser-and-map-defaults.md).
- [x] Repair Candy Cavity terrain, supplied landmark/template placement and soda rivers; complete generation tests and local visual review. New chunks only, with no automatic rewriting of existing caves. [Implementation](features/candy-cavity-generation.md).
- [x] Add crouch/axe tree felling, persistent personal keep-inventory commands, four reusable free starter chunks, explicit party land sharing and native claim damage/boundary protections. Combined automated tests pass; dedicated player acceptance and indirect-interaction abuse audit remain below. [Implementation and remaining policy decisions](features/viewer-server-tools.md).
- [x] Pass the local two-simulated-player weapon/automation regressions and extended native boundary guards in the 2,254-test combined server run. [Scope](features/server-defense-and-clock.md).
- [x] Pass local tests for the 2x daylight / 2/3 night clock, villager anti-mob targeting (Pillager exception), and claim-aware automated defenses with friendly-fire protection and redstone emergency stop. [Implementation and setup](features/server-defense-and-clock.md).
- [ ] Complete a real two-account hosted claim/defense acceptance check before release.
- [ ] Finish the selected batch, combined validation and owner playtest; record one exact release version/source commit.
- [ ] Prepare matching client pack, managed-mod update manifest and changed-files server bundle; keep the public channel unchanged during preparation.
- [ ] When the owner says ready: back up the world, deploy the server's changed files, verify startup/join, then promote the matching client manifest and share release notes.

## Player updater — October 21

- [x] Replace the EXE/hook player flow with a single `.mrpack` import and in-game update consent. Locate the active instance automatically and preserve settings, saves and extra mods. [Implementation and validation](features/direct-player-updater.md).
- [x] Stage/verify changed managed mods; use a bundled Java helper after Minecraft exits, with journal recovery and a relaunch guard.
- [ ] Complete the real-player Modrinth import, download, Apply & quit and relaunch acceptance cycle before promoting this updater to the public channel. Remove the old per-instance EXE hook on early test installations.
- [ ] Validate macOS/Linux launcher and filesystem behavior; only Windows is locally tested.
- [ ] Keep the public pack listing disabled; promote GitHub updates only after the corresponding server deployment is verified.

## Living spawn city — October 21 local work

- [x] Add explicit, resumable existing-town blueprint upgrades; preserve edited blocks, inventories and NPC identities. [Scope and operator commands](features/living-town-upgrades.md).
- [x] Church of Notch, Priest of Notch, altar-facing pews, white glowing shop signs, retired map kiosk, twelve guards and late-night civilian beds.
- [x] Replace idle airborne hovering with flight/landing/rest behavior.
- [x] Pass local validation: all 2,233 required server GameTests, 11 town architecture checks and repository checks.
- [ ] Owner visual playtest and hosted multiplayer check before deploying this city revision.
- [x] **MUST: audit seasonal content against every newer biome collection** (landscape, ecology/grove, caves and custom dimensions). Check season eligibility, foliage/grass tint, temperature/snow/rain, crop growth, wildlife spawns, Halloween/December encounters and town decorations. Add explicit biome tags/rules and regressions where missing; preserve earned seasonal items and existing builds. Determine which systems need adaptation before deciding on a larger seasonal rewrite. Done on `claude/seasonal-audit`, awaiting review: [seasonal biome audit](features/seasonal-biome-audit.md). 54 landscape biomes gain seasons (47 with winter snow). Wisps, werewolves, squirrels and turkeys reach the landscape swamps, woods and open country. Every Jugcraft biome must now carry a seasons decision. No larger rewrite is needed.
- [ ] Owner check of the seasonal audit's landscape choices (magic/one-season biomes, Pumpkin Patch, Scarlet Mountains) and a look at a landscape wood in autumn and winter.
- [ ] Decide whether the landscape biomes get the vanilla/common biome-kind tags (`#minecraft:is_forest`, `#c:is_swamp` and the like). Wildlife, wild crops (the Halloween harvest patches and wolfsbane among them) and other mods' content skip them today. Adding the tags changes spawns and new-chunk generation there.
- [ ] Add a separately versioned migration for future Styx observatory-district redesigns and any town footprint expansion; core-town upgrades must not regenerate those areas.

## Overnight integration — October 21

- [x] Combine starter workshop and Frostward College M0 with main; reconcile older tech drafts with canonical packages. [Exact scope](features/remaining-release-oct21.md).
- [x] Add optional alloy cladding and drone propeller recipes using existing Aluminum-Magnesium Alloy Plates.
- [x] Prepare JUGCRAFT player/server packaging, integrity manifest, Windows import helper and checked-main draft release workflow. [Install/update procedure](SERVER_RELEASES.md).
- [ ] Confirm final combined CI/merge results in the integration PR before promoting artifacts.
- [ ] Add food-grade phosphoric-acid/cola production separately from industrial acid; extend MMH/methylamine propellant chemistry on shared machinery. These residual draft ideas are not implemented.
- [ ] Review eight-group fertilizer/legume tuning against existing nitrogen/phosphate tags; retain current behavior until tested.
- [x] [Furnish both college residences](features/frostward-residences.md), repair three stair treads, protect both landings in each tower and add 24 craftable pieces, a reading loft and a glazed herbarium. New placements only.
- [x] [Furnish the teaching hall, archive, map gallery, study and private rooms](features/frostward-residences.md) with 20 more craftable pieces. The two sets total 44. New placements receive the layout.
- [x] [Add a working bakehouse and a tiled bathhouse](features/frostward-residences.md) below the residences, with 24 craftable furnishings, lit stairs, signs and a shallow pool. All three collections total 68.
- [x] Add six roaming teachers, modeled teaching pieces and optional personal [field lessons](features/frostward-field-lessons.md). Follow with the [eight practical classes](features/frostward-practicals.md). Further curriculum work stays open.
- [x] [Open the restricted stacks and wake the Relic Hand](features/frostward-secrets.md) with personal journal discoveries and 16 craftable pieces (S02 and S07).
- [x] Add the apprentice sewing nook, lost glassworker and playable Echo Vault with 18 pieces, plus a carved knuckle for the Hand. See [Frostward secrets](features/frostward-secrets.md) for S03, S04 and S08.
- [x] Guard public drop-offs on the outer terrace, teaching stairs and upper galleries. See [railings and remaining limits](features/frostward-residences.md#terraces-and-stair-rails).
- [x] Add the [night garden, sky plates, bridge marks and Augur](features/frostward-secrets.md#sky-and-wind) with 30 craftable pieces, personal journal entries, a private aurora and a new Hall lecture. Covers S05, S10, S11 and S12 on new placements.
- [x] Exercise the authored bridge, both sides of the court, Hall lecture route and all four tower stair flights in both directions with a standing Survival player. Add diagonal joins to both College rail styles.
- [x] Finish S06 and S09 and exercise both in a fresh College. See [Fire and the hidden passage](features/frostward-secrets.md#fire-and-the-hidden-passage).
- [ ] Walk the remaining rooms by hand. Check the bridge-to-terrain transition when terrain-aware placement is implemented. Continue the larger curriculum plan.
- [ ] Owner: configure Modrinth Server Project/address, stage files, exercise two-account joins/restart and native updating, choose deployment window and promote the tested release.
- [ ] Custom JUGCRAFT main menu and main server Play button: wait until owner is awake, as requested.

**19 October publication authorization:** the owner approved publishing the current local content and merging ready PRs. Earlier local-only checkpoints are historical; remaining behavioral parity and independent multiplayer work stay open.

## Adam-ondi-Ahman and Cydonian adventure — October 20 integration

- [x] Combine the altar valley, both Altar Keystone crafting routes, Cydonian Sanctum, Sentinel encounter, participant loot and return gates from #370, #372 and #382. Preserve all existing lairs and equipment.
- [x] Reconcile the shared registrations, generators, mist-gate effects, boss audits and acquisition routes against current main. Add a saved-placement codec regression for the valley's chosen site and new-chunk evidence.
- Merge gate: combined Build/Foundation workflows and inspection of the rendered valley, dungeon and boss gallery. The integration PR records final results and whether this group has reached main.
- [ ] Human survival balancing, multiple seeds and a two-account dedicated-server playtest. Automated client tests do not replace these checks.
- Feature records: [valley](features/adam-ondi-ahman.md), [Sanctum](features/cydonian-sanctum.md), [Sentinel](features/cydonian-sentinel.md).

## Supplied creature models, animations and systems — October 19, local

- [x] Preserve all six newly supplied collections with source hashes; recover 278 source model classes without geometry-parser failures and bind 167 species to original geometry/UVs and unchanged supplied skins.
- [x] Restore native multipart bodies with shared parent health, original locomotion/keyframe declarations, held items and selected source render layers. Add the ferrouslime gel/head-count/merge implementation and 12-species Rotten family with native encounter adapters.
- [x] Restore [juvenile proportions on 56 shared wildlife meshes](features/young-wildlife.md), check age changes and review twelve live family pairs.
- [x] Restore [ten species-specific jukebox dances](features/young-wildlife.md) with smooth transitions and real record playback coverage.
- [x] Connect [eleven habitat clips on nine adult wildlife models](features/young-wildlife.md#habitat-poses), including the mole mound, ostrich, basking, wing and swimming poses. Keep further recovery work open.
- [x] Connect [45 more wildlife poses](features/young-wildlife.md#rest-treats-and-shell-reactions), including night rest, bear treats, shell reactions and paired client views.
- [ ] Complete the remaining specialized source-animation helpers, state machines, accessory renderers and encounter systems. The [recovery catalog](../art/owner-library/catalog/creature-recovery-2026-10-19/README.md) distinguishes implemented adapters from outstanding parity; [model coverage](../art/owner-library/catalog/creature-recovery-2026-10-19/model-coverage.csv) lists exact known gaps. Do not mark this as a complete port of every source behavior.
- [x] Finish the local validation pass and package a preview: 2,004/2,005 broad server tests passed, then the corrected skylight fixture passed in the seven-test focused build; ten Python checks, offline data audit, final 269-image client gallery and 48 in-game audio lookups pass. Exact evidence and checksum are in the [validation record](../art/owner-library/catalog/creature-recovery-2026-10-19/VALIDATION.md) and [artifact report](../art/owner-library/catalog/creature-recovery-2026-10-19/local-validation.json). The full server suite was not repeated after the fixture correction.
- [ ] Owner-controlled playtest and visual acceptance before pushing. Keep the build local and preserve all existing owner saves.
- [ ] Locate the original camel, coconut-crab, penguin and squirrel geometry for the four `jimbologics` species; these supplied folders do not contain those models.

## Original wildlife model recovery — October 19, local

- [x] Recover the newly supplied Naturalist model data: 73 native layers, 441 animation clips, 47 existing wildlife species. Preserve source files/hashes and original texture pixels. Replace palette-patch wildlife rendering with authored geometry/UVs, baby layers and separate dye overlays.
- [x] Verify all runtime base/overlay atlas pairings, preserved snail shell/eye geometry, part hierarchy and bounded declarative extraction with focused offline tests.
- [x] Complete the new rendered wildlife gallery: all 47 renderer bindings pass, with 49 captured views reviewed for original anatomy and skin placement.
- [ ] Owner-playtest and accept the recovered animal appearance before publishing. Automated screenshot completion does not establish owner acceptance.
- [x] Fill 46 young bird, bear and capybara texture gaps with [new nursery artwork](features/young-wildlife.md#little-birds-and-coloured-coats). Keep the source inventory honest. The original missing paintings are still welcome.
- [x] Recover newly supplied model data for the other collections; see the October 19 recovery section above. Specialized behavioral animation and remaining original-model gaps are tracked there.
- Source and limitations: [wildlife recovery catalog](../art/owner-library/catalog/naturalist-models-2026-10-19/README.md).

## Vehicle assembly bays — local, awaiting playtest

- [x] Implement 6x6x6 Mecha and 6x6x3 Tank workbenches, existing-vehicle construction/refit, shared power, exact input previews and durable chassis options. See [vehicle assembly bays](features/vehicle-assembly-bays.md).
- [x] Add grounded animated gantries, attached robot arms, control cabinets and visible power sockets.
- [x] Pass all 1,999 server tests, the rendered client/menu gallery, full offline data/model checks and the updated 5,759-item acquisition audit. See the feature record for evidence.
- [ ] Owner visual/gameplay playtest and two-human-client interaction checks before release. Keep this milestone local until the owner approves pushing.
- [ ] Consider live-vehicle docking, cosmetic palettes and chassis-specific weapon modules after this local milestone.

## Survival recipes and acquisition chains — 19 October 2026

- [x] Audit all 5,757 registered items, with recipe prerequisites, stations, tags, fluids and documented harvesting/loot routes. Keep boss rewards and other intentional loot noncraftable. See the [chain report](features/survival-acquisition-audit-oct19.md) and [sortable inventory](audits/survival-recipes.csv).
- [x] Add 43 confirmed recipes covering kitchen/storage/garden utilities, insect habitats, food processing, End carpentry/boat fittings, cave equipment and building materials. Reuse existing stations and add recipe-book unlocks.
- [x] Restore six ordinary-animal material drops; fix the Capsid music-disc tag and all 12 insect habitat capture outputs. Preserve existing creature ownership protections.
- [x] Validate all 43 recipe grids/outputs in the game, the Capsid and actual item registry (3 tests); run all 20 menagerie regressions and 5 Python graph tests; assemble the local JAR and check repository structure/documentation.
- [x] Resolve the remaining active acquisition-review queue through native-interaction evidence and real source repairs: 81 more explicit recipes (124 total), 44 additional source pools, breeding eggs, variant starfish capture, Firebird feathers, occupied ant colonies and a Candy Cavity soda source. Keep boss/loot acquisition intact.
- [x] Connect 77 runtime structure containers to real loot tables, including custom barrels and outdated keep/camp table paths; preserve filled inventories and original supplied files. Make unopened cabinet loot persist and roll only once.
- [x] Audit base resources and process prerequisites, with zero invalid ingredients or unresolved active chains in the current graph. Publish the [source/consumer catalog](audits/survival-base-sources.csv); exclude unused chest tables from evidence.
- [ ] Design survival acquisition for the 72 armor pieces and six matching weapons explicitly deferred earlier. These 78 entries remain labeled as deferred, not counted as obtainable.
- [x] Finish the combined acquisition validation: all 1,990 server tests pass, including all 124 recipes, 44 source pools, 77 container links, collectible soda, breeding eggs, all starfish captures/releases and Firebird production. Five graph regressions, offline data/model checks and repository documentation checks also pass. Evidence is in the feature report.
- [ ] Owner survival/balance playtest of the completed chains, including quantities, station progression and encounter availability. Current graph reachability is qualitative.
- **Local only:** no push, merge or owner-profile installation in this pass.

## October 18 owner collections — native gameplay implemented locally

- [x] Finish the remaining native household, ecology/fauna, mutant, creature, landscape/cave, equipment and resource-loop implementations before combined testing. The full roster now contains 265 species.
- [x] Run the full server suite (1,980 passing tests), then focused menagerie regressions (19 passing tests) after final metadata/plant corrections. Combined rendered client/armor/UI galleries pass; exact final evidence is in [the validation record](../art/owner-library/catalog/edited-2026-10-18-part2/local-validation-oct19.json).
- [x] Repair worldgen ordering, runtime registrations/loot formats, sided generator APIs, unloaded-chunk equipment access, petal behavior, connected/powered block states, bucket/particle atlases, wearable/audio metadata, pie models and overlapping UI captions.
- [x] Refine 206 reconstructed species and all 498 wildlife adult/baby mappings; repair hollow furniture, legacy item models and retained geometry diagnostics. The latest block/item audit checks 11,666 models with zero diagnostics. Supplied pixels and 59 supplied creature rigs remain intact.
- [ ] Owner visual acceptance of the reconstructed models and all skin variants. Automated checks and sampled galleries do not replace this review.
- [ ] Owner-controlled survival/balance playtest, including biomes/structures on representative new terrain and the machinery/resource loops.
- [x] Run two independent client JVMs against a disposable loopback server: ownership rejection, capture synchronization and reconnect persistence pass. Record synthetic 0/64/192 live-AI population timings; 192 animals averaged 2.57 ms/tick with 3.04 ms p95 on this PC.
- [ ] Longer multiplayer/restart soak and representative hosting-capacity validation before release. The short local animal benchmark does not establish a player limit.
- Latest follow-up evidence: [local polish validation](../art/owner-library/catalog/edited-2026-10-18-part2/local-polish-validation-oct19.json).
- **Local only:** no push, merge, deployment or automated control of an owner Modrinth profile. Use the existing pinned dependencies with the local JAR. See [the implementation record](features/owner-menagerie-oct18.md#october-19-combined-native-implementation) for native adaptations and remaining scope.

## Owner-edited collection, part two — 18 October 2026

- [x] Preserve and SHA-256 verify all 26,765 files from the nine newly supplied collections. Record direct-use authorization, legacy namespace provenance, model coverage and existing-name overlaps in the [part-two catalog](../art/owner-library/catalog/edited-2026-10-18-part2/README.md).
- [ ] Owner-playtest the locally implemented nine cnb creatures, variants, equipment and interactions. Combined server testing passed 1,980 cases, followed by focused regressions and client/armor galleries. Full variant/balance acceptance remains.
- [x] Implement native furniture through shared inventories, seating, utilities and machine interfaces, including construction, appliances, fans, switches, remotes and mats. Owner visual/balance acceptance remains separate.
- [x] Implement jimbologics and jug_fauna ecology, wildlife, materials, wood families, boats, sap/fruit loops and six supplied ruins.
- [x] Implement native landscape/cave generation, structures, progression and hazards with stable saved IDs; deterministic biome reachability and a normal-world client load are included in final validation.
- [ ] Owner-playtest the locally implemented 20 legendary creatures and 16 complete companions inside jims mobs. Combined server tests and the client gallery pass; full variant/balance acceptance remains. The additional 90-species roster, equipment and resource loops now have native implementations; the reconstructed anatomy/skin mapping pass is complete locally, with owner visual acceptance still pending.
- [x] Implement seven native mutant encounters/minions, Chemical X, equipment, combat and survival acquisition.
- [x] Reconcile native registrations/resources and validate behavior through server tests and rendered galleries. Full variant/balance and art acceptance remains above.

## Owner-edited animals, mounts, inventory pets and structures — 18 October 2026

- [x] Preserve and checksum-verify all 3,502 supplied files, including the added 501 animal data records. Record the owner's declaration, legacy metadata, animation pairs and missing references in the [collection audit](../art/owner-library/catalog/edited-2026-10-18/README.md).
- [x] Owner authorized new native Jugcraft gameplay and reconstructed animal geometry/buildings using the supplied resources on 18 October. No further source-project approval is needed; originals remain preserved.
- [x] Implement the 70 inventory-pet abilities, food/costs, storage interfaces, recipes, persistence and shared protections through native Jugcraft systems.
- [x] Implement the animal roster, variants, ecology, farming/hunting products, capture/transport and breeding locally, with supplied or reconstructed models.
- [x] Refine reconstructed wildlife anatomy and all 498 adult/baby UV mappings; verify bounded UVs and rendered adult/baby views.
- [ ] Obtain owner acceptance of the reconstructed wildlife and every skin variant; unavailable original geometry is not claimed as recovered.
- [x] Implement all fourteen supplied mount model/animation pairs with taming, riding, movement, ownership, saves and acquisition.
- [x] Implement supplied ghost/pumpkin/decorative/gear assets, all six supplied pocket-dungeon templates and thirteen reconstructed structure concepts. Missing original templates are not claimed as recovered.
- [x] Validate native gameplay, extend the encyclopedia and preserve provenance/notices. Art acceptance and owner playtesting remain above. See [the feature record](features/owner-menagerie-oct18.md).

- [x] Resolve Nouveau client-loader warnings about unused `#all` aliases, obsolete entity parents and legacy spawn eggs. Preserve Gecko item renderers, restore the ordinary notebook icon and verify all 425 Nouveau sprite bindings. The corrected client load has no missing-model/texture errors for this group.

## Diorama default map — 18 October 2026

- [x] Add the verified Fabric 26.3 release to the shared pack lock: automatic client installation, excluded from dedicated servers, optional for standalone Jugcraft.
- [x] Reserve B for the encyclopedia, N for the backpack and comma for Diorama's new waypoint. Preserve saved custom controls.
- [x] Full build and 1,960 server tests passed; map, encyclopedia and gun client tests passed, plus optional-absent assembly/gun startup. Generated the updated local pack. See [Diorama integration](features/diorama-pack.md).
- [ ] Owner-controlled Modrinth import/playtest and representative exploration performance check.

## Existing validation follow-up — 18 October 2026

- [ ] Reconcile the new Jug Nouveau item registrations with the universal alchemy-value catalogue: the Python coverage check currently first reports `jugcraft:bookwyrm_charm`. Do not assign arbitrary values just to satisfy coverage; validate recipes and conversion conservation.

## Gun controls and crash repair — 18 October 2026

- [x] Repair invalid Nouveau unbound keys, including saved profiles, and reserve R for gun reload. Move shader reload to F8, JEI recipes to Y and encyclopedia/journal refresh to F6.
- [x] Remove gun inventory/hotbar ammunition bars while retaining the held-gun counter.
- [x] Targeted gun client validation passed with and without optional integrations; Encyclopedia F6 refresh regression passed. Prepared the local repaired pack and replacement JAR; owner playtest remains.
- Evidence and migration details: [Gun controls repair](features/gun-controls-oct18.md).

## Jug Nouveau owner-library port — 18 October 2026

**Owner scope update:** implement the entire core `ars_jimbaux` collection before
testing. This complete implementation pass is finished locally; combined
validation began afterward. The full build, all 1,960 required server game tests
and all three relevant client suites passed. The client suites also passed with
optional integrations disabled. See the full implementation and validation
record for scope, evidence and remaining human playtesting.
Keep this work local. A copied asset or registered item without its intended
behavior does not complete its checklist entry.

- [x] Inventory all 3,607 core `ars_jimbaux` source files and preserve their original paths/hashes. These resources are already in the owner library; no gameplay source code was supplied.
- [x] Cross-check both compiled owner archives: all 4,847 resource entries accounted for, including 28 elemental shared-path variants now preserved separately. Keep original loader metadata/notices; no old archive code executed or bundled.
- [x] Local Book Wyrm/Storage Lectern implementation: supplied six colors, geometry and animations, craftable charm/wand/lectern, linked real chest inventories, ownership/party access and saved bindings.
- [x] First storage integration validated: all 1,937 server tests, rendered six-color models/lectern/menu, page synchronization, GUI scales, data/recipe checks and unchanged-owner-art checks passed.
- [ ] Owner-controlled Book Wyrm storage playtest before publishing; independent multiplayer/restart field testing and larger-network performance remain to do.
- [x] Author the full storage/familiar integration locally: aggregate catalog, real crafting, named groups, remote terminals and redstone-controlled imports.
- [x] Local Starbuncle delivery: supplied model, idle/run animations and all 16 dye colors, charm, Dominion Wand setup, real saved cargo, owner/party controls and recovery; reuse shared workers/navigation/authority.
- [x] Starbuncle validation: all 1,945 server tests, actual client walking/two delivery trips, sixteen-color gallery, Book Wyrm storage regression and data/art audits passed locally.
- [ ] Owner-controlled combined Jug Nouveau playtest and independent survival/multiplayer feedback before publication.
- [x] Author extended Starbuncles: wild token acquisition, gathering, filters/routes, preferred paths, stacked cargo, beds, accessories/special appearances and familiar effects; restore apparatus charm recipe.
- [x] Implement locally: port remaining helper jobs: Drygmy, Whirlisprig, Wixie and Amethyst Golem, reusing worker/logistics systems where suitable.
- [x] Implement locally: port enchanting, imbuement, alteration, glyph and potion workshops with real recipes, input/output previews and usable interfaces.
- [x] Implement locally: port source transport and spell devices through existing magical power/compiler/authority systems.
- [x] Implement locally: port archwood, magical crops/fruit, sourcestone and decorative building families with complete survival routes and compatible generation.
- [x] Implement locally: port missing gear/familiar behavior and creature/encounter families, including Weald creatures, Wilden and Alakarkinos.
- [x] Author full glyph/ritual adapters and resource-family mapping; copied resources are distinguished from native behavior.
- [x] Author all fifty preset tomes and their Scribe’s Table acquisition; connect archaeological weights, scrying tags, bat summons, dispels, potted plants and invisible redstone pulses. Resolve starter Source Gem progression and add acquisition guidance.
- [x] Complete the combined post-implementation validation: full generation/build, 1,960 server tests, three client suites with and without optional integrations, final data/art audit and pack verification. Fixed combined-run failures and prepared the local Modrinth playtest; owner playtesting remains separate.
- [ ] Audit the elemental/companion resource namespaces after the core port and record overlap with existing Jugcraft content.
- Scope, limits, source manifest and evidence: [Jug Nouveau integration](features/jug-nouveau.md).

## Alchemical equipment — 16 October 2026

- [x] Local interface/access revision: engraved alchemy panels, consistent controls and selected states; remove equipment-use research gates, including traded charms and old owned factories. Gem controls work directly after equipping. See [interface/access record](features/alchemy-interface-and-access.md).
- [x] Interface/access validation: 1,929 server checks, rendered fresh-player menus and packet interactions, and data/art/repository audits passed locally.
- [x] Owner accepted the Alchemy Refined presentation and authorized publishing all alchemy additions and UI fixes on 18 October 2026. Earlier per-pack publication checkpoints are superseded by this combined approval; detailed survival balance and independent multiplayer remain follow-up work.

- [x] Local first slice: Philosopher's Stone interface, paid Repair Talisman and Black Hole Band, using supplied owner icons and the existing Prima Materia ledger.
- [x] Automated validation: 1,771 server tests, full data/art audit, rendered interface and live equipment checks.
- [x] Replace the transmutation book with a stone tablet and rename its currency to essence across Assay, gear and guides, preserving existing balances.
- [x] Local Dark Matter workshop: three fuel tiers, three covalence dusts, Dark Matter, pickaxe/hammer/axe modes, essence costs and anvil repair, using ten supplied icons unchanged.
- [x] Dark Matter validation: 1,787 server tests, full data/art checks, rendered mode switching/mining and held-model inspection passed locally.
- [x] Local stars/amulets: six Klein Stars, storage tablet, charge-preserving smithing upgrades and Evertide/Volcanite utility amulets using eight supplied icons unchanged.
- [x] Stars/amulets: 1,801 server tests, rendered transfers/amulet use, full data audit and original-art checks passed locally.
- [x] Local implementation of remaining Dark Matter equipment, Red Matter tools, three armor sets and material/fuel blocks with supplied art. Combined automated validation passed; owner accepted the combined presentation on 18 October. See [complete alchemy](features/complete-alchemy.md).
- [x] Local collectors/condensers: three daylight collectors, two material condensers, retained targets, essence/star transfers, hopper faces, pause controls and charge-preserving upgrades using supplied assets.
- [x] Collector/condenser validation: 1,820 server tests, rendered menus/models, live hoppers, daylight/roof behavior, full data/art audit and showroom ownership binding passed locally.
- [x] Local implementation of all remaining alchemy content: 82 entries across equipment, relays/furnaces/pedestals/wards/Nova charges, bags/chest/tablets/books/XP storage, mobility/combat/farming/support rings and mining/building artifacts. Existing 26 entries remain integrated.
- [x] Complete the requested combined validation phase after all 82 entries are integrated: 1,886 server tests, 67 Python tests, full data/art audits and the rendered client check passed. Final layout changes were rebuilt and client-tested. See [complete alchemy](features/complete-alchemy.md).
- [x] Local connected alchemy: learned patterns/favorites/search, Stone terrain/crafting, filtered converters and storage artifacts, expanded pedestals, collector fuel tiers, carried-star power, Gem controls, learned Eye building, remaining UI/state art and animated chest lids. See [connected alchemy](features/connected-alchemy.md).
- [x] Connected Alchemy automated validation: all 1,909 server tests, 67 Python tests, full data/art audit and real rendered interface checks passed locally.
- [x] Local alchemy playability pass: universal default-item values, one-screen dissolve/learn/withdraw, exact-value bulk withdrawal, wallet/star HUD, Gem direct controls/state, Density limits/reserve/status, storage sort/consolidation, factory offline operation, pedestal diagnostics/range and building/mining previews. See [playability record](features/alchemy-playability.md).
- [x] Replace retained-sample learning and the 25% formation surcharge in the active tablet workflow; preserve saved balances and existing learned identities.
- [x] Alchemy playability validation: all 1,923 server tests, 75 Python tests, full data/art checks, Stone and complete-showroom rendered checks passed. Final interface corrections were rebuilt and client-tested.
- [ ] Owner survival/economy feedback: tune provisional custom-item root values; confirm industrial recipe/byproduct economics and the first Star/collector/automation milestones.
- Scope and evidence: [alchemical gear](features/alchemical-gear.md).

## Spellcraft and encyclopedia UI — 16 October 2026

- [x] Local implementation: replace spell text entry with an animated, keyboard-accessible constellation editor over the existing compiler.
- [x] Local implementation: illustrated two-page encyclopedia, simple contents, topic directories and focused detail/recipe pages.
- [x] Rendered interaction/scale checks, full server regression and optional-library absence checks passed locally.
- [ ] Owner visual review and manual playtest before pushing this redesign.
- [ ] After UI acceptance, expand the bestiary beyond encountered-lair dossiers and consider optional search/favorites.
- Evidence and scope: [constellation and field-guide record](features/constellation-and-field-guide.md).

## Spawn-city refinement — 16 October 2026

- [x] Local architectural pass: repair church roof/rear enclosure, refine facade
  and interior, fix house flue collisions, coordinate timber palettes, furnish
  upper floors, and refine the bank and town hall. See the
  [city refinement record](features/town-architecture-refinement.md).
- [ ] Owner visual walkthrough of the new city before publication; existing
  generated towns are not automatically rebuilt.
- [x] Local town NPC/wayfinding slice: Nordic-inspired 18-skin town roster,
  13 readable shop/civic/directory signs, a framed north-up town plan and free
  portable copies from guards (crouch + use), and conversation pauses.
  See [town NPCs and wayfinding](features/town-npcs-and-wayfinding.md).
- [ ] Owner review of NPC appearances, sign readability and map navigation.
- [x] [Market routines](features/market-neighbors.md) include daytime work, evening tavern gatherings and night rest, with
  posted shop hours and an always-available essential-trade fallback.
- [x] Give seven town jobs [work animations with distinct actions and rests](features/rose-and-rye.md#town-movement), including kneading, tending flowers and watching the gates.
- [x] Give the baker and innkeeper working food menus and update signs in new towns. See [Copper Kettle](features/copper-kettle.md).
- [x] Expand local dialogue about work, directions and recent events.
- [x] NPC quality: small civic commissions using Jugs and the existing contribution
  systems; rewards should introduce farming, technology and magic without gating them.
- [x] NPC quality: give repeated residents individual hairstyle/accessory variants
  and relationships; preserve names, persistent identities and the approved Styx likeness.
- [x] [Styx](features/vesper-garden.md) and [Current House](features/current-house.md) provide branch mentors with short, practical lessons using existing
  research and encyclopedia routes. Let Styx demonstrate botany/astronomy and a
  public workshop demonstrate electrical power charging a Ley Pylon; avoid a
  second mandatory quest gate or a duplicate magic progression system.
- [x] [Current House](features/current-house.md) provides one public workshop demonstrating connected technology
  and magic using existing machines, benches and encyclopedia guidance.
- [x] Design the [Merchant Yard](features/merchant-yard.md) with four printable shops, a central pavilion, 24 craftable furnishings, plot alignment and searchable local offers. Each owner uses a separate existing land claim. Jugs sales stay in the Exchange.
- [ ] Choose an actual site with the players before laying out any shared street. Check trades between two different landowners alongside the [public commissions and resident routines](features/market-neighbors.md).

## Selected technology completion queue — 14 October 2026

**16 October owner instruction:** finish and reconcile packages 1–7 with main and overlapping drafts, run local validation and prepare a separate owner-controlled playtest. Do not push or merge this work to main before owner review. Current evidence and draft decisions are recorded in [the local integration record](features/tech-seven-local-integration.md).

| Package | Implementation status | Remaining work |
|---|---|---|
| 1. Advanced ceramics and precision components | Integrated locally; automated checks passed | Owner playtest / release checklist; see [feature record](features/advanced-ceramics-and-precision.md) |
| 2. Stainless steel and structural alloys | Integrated locally; automated checks passed | Owner playtest / release checklist; see [feature record](features/stainless-steel-and-structural-alloys.md) |
| 3. Batteries and power management | Integrated locally; automated checks passed | Owner playtest / release checklist; see [feature record](features/batteries-and-power-management.md) |
| 4. Advanced electronics and automation | Integrated locally; automated checks passed | Owner playtest / release checklist; see [feature record](features/advanced-electronics-and-automation.md) |
| 5. Phosphate processing and fertilizers | Integrated locally; automated checks passed | Owner playtest / release checklist; see [feature record](features/phosphate-processing-and-fertilizers.md) |
| 6. Synthetic fuels and recovery | Integrated locally; automated checks passed | Owner playtest / release checklist; see [feature record](features/synthetic-fuels-and-recovery.md) |
| 7. Cryogenics and rocket fuels | Integrated locally; automated checks passed | Owner playtest / release checklist; see [feature record](features/cryogenics-and-rocket-fuels.md) |

- [x] Package 1: reuse Pulverizer, Conditioner, Metal Press and Industrial Oven; add
  one shared Precision Finisher for ceramics, shafts and lenses, with working-head
  animation, real connection points, recipe previews and persistent locks through
  the existing machinery systems.
- [x] Add reachable porcelain/alumina/zirconia routes, reusable finishing heads,
  finished components and immediate motor/upgrade/cable/optics/polymer-tool consumers.
  Preserve old recipes, machine IDs, inventories and port layouts.
- [x] Add the Ceramics and Precision Handbook/Encyclopedia chapter and component art.
- [x] Package 2: regional chromite, concentrate and ferrochromium feed stainless
  steel; existing aluminum and magnesium feed structural alloy. Reuse the Mineral
  Conditioner, Arc Furnace, Alloy Smelter, Metal Press and Precision Finisher.
- [x] Add stainless fittings, ceramic-lined vessels, finished valves, lightweight
  frames and panels with alternate chemical equipment, pipe/tank, rocket casing,
  Zeppelin and Howitzer recipes. Preserve all original construction routes.
- [x] Add alloy material/storage forms, component art and the Stainless and
  Structural Alloys Handbook/Encyclopedia chapter. See the combined integration record for current validation.
- [x] Package 3: lead-acid buffering; spodumene/LiPF6/formulated-electrolyte/LFP cells;
  mineral vanadyl-sulfate electrolyte; bounded paired flow tank modules and a separate
  cell-stack rate upgrade. Reuse existing processors and preserve old battery recipes.
- [x] Add local battery modes, charge priority, output limits and minimum-charge
  reserves, shared transactional tick budgets, module status and battery guide pages.
  Local implementation only; compatibility and playability remain unverified.
- [x] Package 4: high-purity silicon, shared crystal pulling/slicing/polishing,
  sulfuric/peroxide cleaning, Novolac-DNQ resist, TMAH development and HF etching.
  One new Wet-processing Bench; reuse Conditioner, Bulk/compact Reactors,
  Electrolytic Separator, Arc Furnace, Precision Finisher, Lithography and Assembler.
- [x] Add reusable pattern tooling, advanced chips and useful speed/efficiency/card
  assemblies. Existing circuits, recipes, machine slots and ports stay compatible;
  Lithography appends one retained pattern slot. Compatibility is still unverified.
- [x] Add server-authoritative local recipe priorities and stock targets to formed
  machines, eight saved rules, card gating, reset and in-flight output accounting.
  Add icons, connected bench geometry/animation and Handbook/Encyclopedia pages.
- [ ] Package 4 follow-up after 1–7: old lithography saves, tool/slot isolation,
  blocked reagent/waste handling, multi-lane targets, priority/lock interaction,
  card removal/reload, two-player controls and UI/visual playtest. Remote warehouse
  controls and silane/deposition remain later; spent-wafer water recovery is locally implemented in 6.
- [x] Package 5: phosphate grinding, dissolution, slurry filtration and industrial
  phosphoric acid; reuse Pulverizer, Dissolution Chamber, Filter Press, Conditioner,
  Bulk/compact Reactors and Industrial Oven. No new machines.
- [x] Add crop-group nitrogen and triple-superphosphate fertilizers, mixed-farm blend,
  compost/digestate carriers, typed sprinkler loads and existing hydroponic nutrient
  and battery precursor consumers. Preserve ordinary fertilizer and compost routes.
- [x] Add paid gypsum-residue preparation, plaster/plasterboard with slabs/stairs,
  native icons and Handbook/Encyclopedia integration. Implementation only, unverified.
- [ ] Package 5 follow-up after 1–7: tag membership and farm balance, tall-crop
  deduplication, protection boundaries, typed/legacy sprinkler saves, hopper and
  companion insertion, unload/drop duplication, blocked outputs and gypsum recovery.
- [x] Package 6: separate primary cobaltite ore, survey discovery, shared mineral
  preparation and reusable cobalt/ceramic catalyst; clean CO/H2 synthesis and
  optional gas balancing in the existing Chemical Infuser. No new machines.
- [x] Refine Synthetic Crude through the existing tower into standard fuel fractions;
  retain existing finishing, vehicle/generator fuel IDs and upstream cleaning routes.
- [x] Treat wafer mixture, recover process water and stabilize its concentrate using
  Conditioner/Distillation Station; explicit clay/lye/calcite inputs and construction
  consumer. Add native resources, owner cobalt art and Handbook/Encyclopedia pages.
- [ ] Package 6 follow-up after 1–7: cobalt terrain/startup, tool retention, output
  backpressure and Infuser water drain, refinery balances, waste recovery specificity,
  complete upgraded energy/material economy, saves and owner-led visual playtest.
- [x] Package 7: reuse the Cryogenic Liquefier with retained methane and advanced
  hydrogen cooling modules; keep the original untooled LOX recipe. Reuse the
  Distillation Station for powered, volume-matched gas recovery. No new processors.
- [x] Add shared 32/64-bucket insulated tank variants with centered connectors and
  retained fluid drops; preserve existing tanks and avoid boil-off maintenance.
- [x] Add hydrazine/N2O4 through the Bulk Reactor, residue recovery through the
  Conditioner, sealed propellant ingredients through the compact Reactor, and four
  loaded motor assemblies through the Rocket Workshop. Extend existing survey,
  weather, delivery and line payload recipes while preserving ordinary motors.
- [x] Add native item art, silver/olive tank models and Cryogenics and Rocket Fuels
  Handbook/Encyclopedia guidance. All seven packages remain local; automated results are in the integration record.
- [ ] Package 7 follow-up when authorized: old liquefier saves, tool insertion/removal
  and hopper isolation, tier gating, energy/volume round trips, blocked outputs,
  mixed-capacity tank groups, break/place/save preservation, motor substitutions,
  incorrect propellant pairs, recipe-view/tool previews and owner-led visual review.
- [x] Owner-authorized local compilation, full data/icon audits, shared recipe ledgers,
  battery/automation/cooling regressions, and server tests with optional mods present
  and absent. Focused client rendering and a separate 19-station showroom.
- [ ] Manual survival progression, full factory economy, representative performance
  and broader release cases in the feature checklists. Automated coverage does not
  mark every manual scenario in those checklists complete.
- [ ] Owner-led local review followed by two-player manual verification before release.
- [x] Reconcile current main and overlapping draft proposals locally. Main
  `2804ba015` is included; canonical chains and the separate deferred power-plant,
  ruthenium and boron/solar drafts are listed in the integration record. No draft
  was remotely merged, rewritten or closed as part of this local playtest work.

## Howitzer-Walker (owner request, 13 October 2026)

- [x] **Howitzer-Walker implemented and owner playtested.** Main includes its model/animation integration, crafting, fuel/ammunition, movement, aiming, shelling, jump/stomp and server-authoritative controls. PR #356 adds continuous mouse aiming and hides the pilot model while driving. See [Howitzer-Walker](features/howitzer-walker.md). Two-player manual verification remains open.

## MUST: consolidated machine recipe interface

Owner requirement, 13 October 2026, for the Concentrator, Gas Scrubber, Filter Press and Industrial Oven, then other multi-recipe machinery. See [consolidation and compatibility](features/machine-consolidation-playtest.md). Implemented in the [recipe interface](features/machine-recipe-interface-playtest.md) and included in the owner-authorized [factory integration](features/owner-machine-integration.md). Automatic mode remains available; choosing a row only previews it until Lock recipe is clicked.

- [x] **MUST provide a searchable recipe/product picker** so players can choose what to make before inserting materials; show supported recipes and any unmet upgrade requirements.
- [x] **MUST preview exact inputs, retained catalysts/tools, outputs, byproducts, time and power**, including which tank/hatch receives each output.
- [x] **MUST implement a persistent, server-authoritative recipe lock for automation.** A locked machine may only start the selected recipe; it must not silently switch when other inputs arrive. Save/reload and multiplayer must preserve this selection.
- [x] **MUST explain why work cannot start**: missing ingredients, incompatible leftovers, missing upgrade, full/wrong output, power or pause. Never delete tank contents or consumed batch inputs when changing selection.
- [x] **MUST preserve running batches when selection changes** and apply a new selection only to subsequent work; validate permissions, recipe eligibility and all client requests on the server.
- [ ] **MUST complete a two-player manual server playtest** of selection, lock, automation and reload before release. Automated server tests cover selection, persistence, input/output blocking and shared viewer state; the native client test covers controls and readable layouts. Automatic remains an explicit selectable mode.

Local consolidation checkpoint: four recommended machines share the former nine specialists' processes. Old block IDs and construction recipes remain supported. Included in the owner-authorized factory integration; combined human multiplayer verification remains open.

Local October 13 checkpoint: [fluorochemistry and PTFE](features/fluorochemistry-playtest.md) uses main's regional fluorite deposits and adds concentrated acid, HF, named fluorocarbon intermediates, PTFE powder/shaping/sintering, useful seals/fittings/liners and a larger two-lane reactor. It extends the [ordinary polymer factory](features/polymer-factory-playtest.md). Included in the owner-authorized factory integration.


December 4 local follow-up. The [field index](features/field-journal.md) adds cross-book search, personal bookmarks and a tracked goal. Goals follow individual vanilla advancement triggers with no extra payout or item cost. The Handbook remains readable. The original owner review below stays open, including editorial coverage, accessibility and multiplayer acceptance.

Local implementation, 12 October: [coastal magnesium, staged titanium and Polymer Molding Press playtest](features/coastal-metals-and-polymer-playtest.md). Eight new stations, six reusable molds and current product consumers; validation/package details are tracked in that record. Local-only, not merged to main. Broader alloys, polymer grades and bulk plants remain follow-ups.

**12 October local implementation:** [Expanded fermentation and first aluminum refinery](features/biorefinery-and-aluminum-playtest.md) adds seven stations, connected ethanol/stillage processing and staged bauxite/lye recovery to existing aluminum products. Local playtest branch; not published to main. Larger variants, demanding fuel dehydration, alloys and new specialized aluminum products remain future work.

This list tracks concrete owner-requested follow-ups. An unchecked task is planned work, not implemented gameplay. See the [roadmap](ROADMAP.md) for the wider delivery direction and [existing-content map](WHAT_EXISTS.md) for current source. Feature details and dependencies belong in their linked briefs.

See the [organized implementation and next-work index](INTEGRATION_STATUS.md) for the current integration and priorities.

## Ars Goetia summoning and pacts

- [ ] Implement a shared summoning and pact system for all 72 Ars Goetia spirits, including Stolas.
- [ ] Begin with Stolas connected to Styx, botany, astronomy and minerals; expand through shared definitions and server-authoritative costs, permissions and persistence.

This is future gameplay, as recorded in the [roadmap](ROADMAP.md#owner-requested-todo-ars-goetia-summoning-and-pacts).

## Jugcraft Encyclopedia

- [x] Local illustrated [quest pages and route tracing](features/field-journal.md#following-a-quest). Workshop, Magic and Hollow share the existing personal advancement record. Two local clients retained different finds and pins across reconnect. A fresh independent server loaded the saved world and restored the pin, partial credit and next missing item. Ordinary advancement rewards stay intact. Party sharing and any new reward policy remain open.
- [x] Follow ingredient amounts, tools, stations, alternative production and later uses in both example maps. Return through map history and open learned recipes from the selected step. Broader specialty coverage remains below.

December 4 local follow-up. The [field index](features/field-journal.md) adds cross-book search, personal bookmarks and a tracked goal. Goals follow individual vanilla advancement triggers with no extra payout or item cost. The Handbook remains readable. The original owner review below stays open, including editorial coverage, accessibility and multiplayer acceptance.

Local implementation, 12 October: [acid factory and first Encyclopedia](features/acid-factory-and-encyclopedia.md) adds inventory/K access, searchable canonical guides, suggested route diagrams and personal advancement-backed goals. Await local review; the broader polish/editorial checklist below is not all complete.

Owner-requested 6 October 2026. Independent feature brief: [Jugcraft Encyclopedia](features/jugcraft-encyclopedia.md). All ten supplied screenshots are included in the [reference gallery](#reference-gallery) below and archived in the [reference folder](images/jugcraft-encyclopedia/README.md).

- [ ] **Build the full Jugcraft Encyclopedia UI**, covering technology, magic, detailed pathways and integrated quests.
- [x] Add an inventory entry button and a configurable keybind. Both open the same Encyclopedia without crafting, carrying or using an Encyclopedia item. (Concordance Chunk A's first slice; its client test passed in CI run 38435014953; not yet merged; [record](features/arcane-concordance-first-route.md).)
- [x] Both main routes open from Contents with milestone, chapter and map views.
- [ ] Add chapter/specialty navigation and in-depth pages for each pathway within both routes, including useful products, entry requirements, process steps and optional branches.
- [x] The [project reader](features/field-journal.md#guided-projects) and existing maps explain the essential technology path and the substantial pre-electric workshop's sideways possibilities. Show steel and electricity as parallel capabilities under the owner's planning direction.
- [ ] Cover technology specialties such as ceramics/construction, mechanical power, metals, electricity, logistics, industrial agriculture, mineral separation, chemical refining, recovery/pollution and later precision/expedition systems as those features become available.
- [ ] Give magic its own overview and detailed school/ritual/spell/apparatus/reagent pathways, with useful crafting, cultivation, exploration and combat applications.
- [ ] Design route graphs with readable connections, grouped nodes and prominent milestones. Distinguish actual required materials/capabilities from recommendations, trade alternatives and suggested quest order.
- [ ] Provide detailed machine/material/spell/ritual entries and recipe/process links using canonical game data; clearly label planned versus implemented content.
- [x] Include quests linked to their pathway explanations, with objectives and visible progress/completion. Keep the guide useful without requiring every player to complete every branch.
- [x] The [Field Guide](features/field-journal.md) tracks each player’s advancement objectives, respects hidden discoveries, consumes no items on claim and awards collectible stamps and cosmetic titles.
- [x] Implement authoritative quest completion and any approved rewards with stable identifiers, persistence and duplicate-claim prevention. The server records earned stamps by path.
- [x] Add in-book keyboard help, focus indicators, search and stamp shortcuts and a chapter history that restores the reading position in both directions.
- [ ] Finish keyboard and narration checks throughout the book. The [Field Guide](features/field-journal.md) now includes search, bookmarks, pinned goals and a build list.
- [ ] Decide compatibility for the existing Engineer's Handbook while preserving saved registrations. The new Encyclopedia itself is not an item.
- [ ] Build an original Jugcraft visual presentation informed by the ten references, without importing their depicted artwork or requiring an external quest mod by assumption.
- [ ] Verify both entry points, route/content accuracy, GUI behavior, bounded performance, and relevant two-client/restart/reconnect/quest persistence behavior.

The [initial proposal](features/jugcraft-encyclopedia.md#first-slice-entry-points-and-route-home) has since grown into the local [Field Guide](features/field-journal.md). Checked entries describe implementation in this checkout. Whole-book review and release acceptance remain separate.

## Progression and balance

- [ ] Tune the minimum fresh-world route to first electricity toward **2–4 active hours when following known recipes**, excluding optional building detours. This is an approximate playtest target, not a timed gate or a measured result.
- [x] Extend the [tested electricity and parallel steel starts](features/first-builds.md) through ceramic insulation, circuits, casting and shaft pressing. Six working baskets now have stock, fuel, jobs and installed equipment views.
- [ ] Time the six paths in multiplayer survival and extend them to later ceramics and electrical parts.
- [ ] Place substantial construction, agricultural, mineral and recovery choices beside the essential route; do not require completing every specialty before moving to another capability.
- [ ] Validate the route in representative solo and trade scenarios, then adjust material quantities, processing time and power costs from actual playtest evidence.

Related owner planning records: [industrial agriculture, PR #208](https://github.com/jimbozoomer-byte/jugcraft/pull/208), [mineral sands/refining, PR #209](https://github.com/jimbozoomer-byte/jugcraft/pull/209), and [waste/recycling/pollution, PR #210](https://github.com/jimbozoomer-byte/jugcraft/pull/210). These are planning work, not claims that those proposed systems are implemented.

- Regional mineral-sand world generation and finite reserves are implemented and visually accepted by the owner in [PR #354](https://github.com/jimbozoomer-byte/jugcraft/pull/354), public branch `speedygroyper:codex/regional-mineral-sands`; not yet merged. See the [deposit implementation record](features/regional-mineral-sands.md). Dedicated extraction and chemical separation/refining remain separate work.

## Art flagged for redo (contributor review, 19 October 2026)

The contributor reviewed the textures Claude made for their fork and flagged these for better versions. Some are still only on unmerged fork branches. Show redrawn art to the contributor before applying it, and follow [ITEM_ICONS.md](ITEM_ICONS.md) and [NATURAL_TEXTURES.md](NATURAL_TEXTURES.md).

- [x] [Redraw the flagged assets available in this checkout](features/material-art-dec03.md). Nine gases, ten liquids with still and flowing frames, ten corresponding buckets, aged maple, cola, control rod assembly and glucose syrup. Preserve PVAc glue.
- [ ] Revisit the remaining art when the corresponding content is present. Methanol, methylamine, sodium hypochlorite and vinyl acetate lack the flagged fluid sprites here. The first three also lack their bucket icons. Magnalium block and the battery's `el_battery_case`, `el_lead` and `el_terminal_red` are absent under those names.
- [ ] Titanium tools: axe, hoe, paxel, pickaxe, shovel, sword.
- PVAc glue keeps its redrawn icon (`claude/pvac-glue`, e1092c00b); it is not flagged.

## Industrial machine models textures and dimensions

Owner-requested 10 October 2026. Independent art specification: [industrial machine models, textures and dimensions](features/industrial-machine-models-and-textures.md). It covers 79 unbuilt machine/module forms and later candidates, with 23 additional larger variants. All sizes are **width × depth × height**, each axis 2–6 blocks; several installations are 6×6×6.

- [x] Describe silhouettes, modeled mechanisms, textures/palettes, interfaces and bounded motion for the unbuilt industrial forms across the connected plans. Distinguish existing foundations, future forms and optional later candidates.
- [ ] Turn the briefs into detailed models and textures in focused implementation work, preserving the familiar family appearance in larger variants and the specified 2–6-block envelopes.
- [ ] Reuse or recolour suitable owner-library art with exact source/transform provenance and preserved animation metadata. Finish backs, undersides, interior surfaces and UVs.
- [ ] Define actual multiblock occupancy, entry parts, placement/formation and moving-group bounds alongside independently reachable construction recipes. Keep shared processing roles rather than compulsory duplicate machines for every product.
- [x] Build the shared form foundation, package 1 of the [factory implementation plan (PR #302)](https://github.com/jimbozoomer-byte/jugcraft/pull/302): validated 2–6-block envelopes with structure/clearance/access positions, placement that names obstructions, port-only transfers, protected tool sockets, eight-state status, durable batch escrow with reserved outputs, entry/expanded/bulk lanes and legacy tank-layout migration. See [industrial machine foundation](features/industrial-machine-foundation.md); tested on test-mod forms only.
- [x] Package 2, first slice: the Electrolytic Separator, the first real form, with its sliced model from the art brief, the selected 20-plate construction, capability recipes for water and brine at the selected baseline, and lye kept with brine stopping when full. See [Electrolytic Separator](features/industrial-electrolytic-separator.md).
- [x] Package 2, second slice: the Gas Burning Generator, the shared hydrogen/methane generator and the first generator form, burning hydrogen at the selected 128 JE/t from the plan's steel bill, with its turning coupling and fan. Generator forms join the foundation: fuels listed on the form and power-out ports. See [Gas Burning Generator](features/industrial-gas-burning-generator.md).
- [x] Package 2, third slice: the Chemical Infuser, the shared gas-reaction form, with its sliced model and turning fan from the art brief, the plan's starter bill, its water drain and hydrogen chloride from hydrogen and chlorine at the plan's 9,600 JE a batch. See [Chemical Infuser](features/industrial-chemical-infuser.md).
- [x] Package 2, methane power: carbon dioxide from coal in the Oxidizer, CO2 methanation over the Nickel Catalyst Bed in the Infuser with its water drain, and methane as the Gas Burning Generator's second fuel at 256 JE/t. See [methane power](features/industrial-methane-power.md).
- [x] Factory payoffs: the Combined Cycle Power Plant (2,048 JE/t on methane or raw syngas, the big power spike), the Fermenter's, contact acid's and hydrochloric leaching's advantages over the simple routes, clearer Infuser tank names, and advancements for the three big milestones ([factory payoffs](features/industrial-factory-payoffs.md)).
- [ ] Package 2, the rest of the starter gas and acid factory:
  - hydrogen chloride absorption into aqueous acid, and its consumers (the [Bulk Chemical Reactor](features/industrial-bulk-chemical-reactor.md) now makes hydrochloric acid and leaches ores with it; the Chemical Reactor also dissolves calcite in it for [carbon dioxide](features/calcite-co2.md) and zinc for [hydrogen](features/zinc-hydrogen.md); later consumers remain);
  - contact conversion and absorption, for the sulfuric acid chain (implemented in [contact sulfuric acid](features/industrial-contact-sulfuric-acid.md), with the vanadium contact bed; the retained carrier-acid charge remains);
  - the Coal Gasifier with Gas Cleanup and Separation (implemented in [coal gasification](features/industrial-coal-gasification.md); its mixed residue and road/filler use are in [gasification residue](features/industrial-gasification-residue.md); numeric pollution remains);
  - portable handling.

  Local owner-playtest branch, 12 October: [starter chemistry slice](features/starter-chemistry-playtest.md) implements the four entry forms, gas recipes, permanent catalyst beds, recovered-water control, methane generation and a mixed-residue construction route. Existing portable gas cylinders handle the new gases. Await the owner's local visual/gameplay review before merging. The [acid factory follow-up](features/acid-factory-and-encyclopedia.md) now implements wet absorption in the Chemical Reactor and its retained acid carrier locally. Broader pollution integration and larger variants remain open; owner acceptance is still pending.

  Enforce the electrolysis energy floor before any expanded or bulk Separator. The data check now holds every expanded or bulk form to it ([electrolysis floor](features/industrial-electrolysis-floor.md)).
- [ ] Inspect every completed form from all sides in-game, including idle/running states, module arrangements and lighting; verify bounds, placement and persistence. The current brief provides descriptions only.

## Industrial factory implementation planning

Owner-requested autonomous planning pass, 10 October 2026. [Delivery blueprint](features/industrial-factory-implementation-plan.md), [construction and operation](features/industrial-machine-construction-and-operation.md), and [production lines and layouts](features/industrial-production-lines-and-factory-layouts.md). New numeric defaults and layout choices are proposals; earlier owner selections remain authoritative.

- [x] Prepare a substantial connected plan with nine delivery packages, entry/expanded/bulk operating profiles, shared machine construction patterns, protected tooling/atomic work, 36 production routes and eight sample factories with 71 machine placements.
- [ ] Review the proposed package order, profile savings/buffer sizes, large-plant construction investment and one-pair reference flow-bank arrangement with the owner.
- [ ] Implement the shared form/port/tool/work foundation and legacy mappings before expanding incompatible machine layouts. Preserve the six-process-tank limit unless a separate reviewed schema change is needed.
- [ ] Complete explicit mineral/solution/fuel/precursor ledgers and independently reachable construction receipts, then deliver the starter gas/acid slice with rollback/restart/upgrade checks.
- [ ] Continue the selected useful metals/fertilizers/polymers, agricultural manufacture, large fuels, precision chips, grid storage and cryogenic consumer packages through focused tested changes. Integrate recovery, pollution measurement and Encyclopedia guidance alongside relevant packages.
- [ ] Build and measure the proposed small/medium/stress factory fixtures; validate art, transfers, persistent work/storage and all supported module combinations. Layout and arithmetic checks are documentation checks, not gameplay evidence.

## Industrial chemistry, gas fuels and advanced materials

Owner-requested 7 October 2026. Independent briefs: [industrial chemistry and fuels](features/industrial-chemistry-and-fuels-plan.md) and the [complete chemical, machine and consumer catalog](features/industrial-chemical-catalog-and-routes.md). These follow-ups are planning work, not implemented recipes or tested balance.

- [ ] Map a reachable **steel-built electrical chemistry entry**, preserving the earlier workshop/first-electricity route and prioritizing gas processing, aluminum and titanium.
- [x] Record all ten owner-selected A choices in the [eighth starter-factory batch](features/industrial-starter-gas-and-acid-factory.md#recorded-starter-factory-choices-eighth-batch): forms, Separator/nickel costs, automatic heat, full first acid chain, water/lye overflow, one residue and provisional processing/generation rates. This completes planning choices, not gameplay implementation.
- [x] Record all eight A selections in the [ninth catalyst/coal batch](features/industrial-starter-gas-and-acid-factory.md#recorded-acid-catalyst-and-coal-processing-choices-ninth-batch): independent mineral catalyst supply, recirculating initial acid, shared contact conversion, sulfur/carbon feeds, optional oxygen assistance, combined cleanup and useful stabilized residue. Planning only.
- [ ] Specify the selected starter catalyst/mineral preparation and absorber carrier accounting, coal carbon/heat/yields, residue binder/processing, and remaining construction/unit/energy limits before gameplay implementation.
- [x] Record all ten A selections in the [tenth metals-processing batch](features/industrial-chemistry-and-fuels-plan.md#magnesium-aluminum-and-titanium-processing-decisions-tenth-batch), including seawater pumping from **beach or ocean biomes**, concentration, staged dry chloride feed, titanium salt recovery/cleanup, aluminum carbon/lye handling, shared purification, whole-ingot alloys and stabilized bauxite filler. Planning only.
- [ ] Specify exact beach/ocean source IDs/tags and intake validation; magnesium hydroxide/HCl preparation, drying and electrolysis receipts; titanium salt conditioning/recovery and cleanup; lye makeup; carbon/CO2 quantities; alloy ratios; and bauxite binder/yields. Audit independent startup, material conservation and complete energy costs before implementation.
- [x] Record all eight A selections in the [eleventh polymer/electronics batch](features/industrial-chemistry-and-fuels-plan.md#polymer-and-advanced-electronics-decisions-eleventh-batch): later renewable ethylene, compatible ordinary PE/PVC products, clean same-grade offcut recycling, distinct high-purity silicon, shared precision cutting, reusable pattern plates, function-related module parts and one initial spent mixture. Planning only.
- [ ] Specify renewable ethylene feed/byproduct/energy receipts, product compatibility tags, conserved product/offcut allocation and recycling losses; high-purity silicon preparation, cutting and pattern-tooling entry; module bills/caps; and spent-mixture composition/output handling and future recovery. Preserve independent startup and current consumer routes.
- [x] Record all ten A selections in the [twelfth storage/fuel/cryogenic batch](features/industrial-chemistry-and-fuels-plan.md#grid-storage-synthetic-fuels-and-cryogenics-decisions-twelfth-batch): steel-era lead-acid, staged lithium electrolyte, mineral vanadium, attached paired flow modules, local priorities/reserves, reusable cobalt tooling, synthetic-crude refining, methane before hydrogen cooling, shared insulated tanks and hydrazine first. Planning only.
- [x] Implement cryogenic tiers/conversions, shared insulated tanks and hydrazine/oxidizer/motor recipes locally in [package 7](features/cryogenics-and-rocket-fuels.md). Cobalt supply/tooling and synthetic-crude refining are local in [package 6](features/synthetic-fuels-and-recovery.md); battery preparation/control is in [package 3](features/batteries-and-power-management.md). Full energy/material and compatibility validation remains deferred; this is not a tested-complete claim.
- [x] Record **A, A, B, A, A, A, A, A** in the [thirteenth resource/reagent/residue batch](features/industrial-chemistry-and-fuels-plan.md#resource-reagent-and-residue-decisions-thirteenth-batch): galena, spodumene first, **separate primary cobalt ore (3 B)**, chromite concentrate, vanadium-bearing iron concentrates, electrochemical peroxide, novolac/DNQ and prepared gypsum-rich residue ingredients. Planning only.
- [ ] Specify source identities where still unnamed, regional IDs/tags/discovery, galena/lithium/chromite refining, independent cobalt preparation, earlier non-sulfuric vanadium contact-bed preparation and later electrolyte refining. Preserve current feed/stock IDs and consumer entry; ordinary iron/nickel is not an unaccounted coproduct source.
  - Spodumene deposits implemented and visually accepted by the owner: [PR #351](https://github.com/jimbozoomer-byte/jugcraft/pull/351), branch `speedygroyper:codex/spodumene-deposits`; [scope, tests and combined mineral preview](features/spodumene-deposits.md). Expanded lithium refining remains separate.
  - Vanadium-bearing iron deposits and the mined-feed-to-concentrate route are implemented and the inspection world was visually accepted by the owner on 14 October 2026. [PR #378](https://github.com/jimbozoomer-byte/jugcraft/pull/378), branch `speedygroyper:codex/vanadium-iron-deposits`, awaits review and merge; [scope and validation](features/vanadium-iron-deposits.md). Later electrolyte refining remains separate.
- [ ] Specify powered oxygen/water peroxide capability/reagents and novolac/DNQ precursor/formulation/developer compatibility; add paid fictional gypsum-rich residue purification/preparation and finished plaster/board ingredients with conserved material/energy receipts. No real manufacturing/cleanup procedure is selected.
- [x] Consolidate the selected routes into a [connected production map and proposed implementation work packages](features/industrial-chemistry-and-fuels-plan.md#delivery-and-remaining-decisions). Work-package grouping is an assistant proposal; gameplay implementation and exact recipe/statistics specification remain unchecked.
- [ ] Deliver the selected **first starter gas/acid factory milestone**: water/brine electrolysis, CO/H2 preparation, synthesis, HCl/sulfuric supply, portable tanks/shared pipes and usable H2/methane generation. Use the [first-factory map](features/industrial-chemistry-and-fuels-plan.md#first-delivery-milestone-starter-gas-and-acid-factory); specify reachable construction/first acid catalyst and complete budgets before gameplay. Magnesium/aluminum/titanium and alloy expansion follows.
- [ ] Build the selected shared hydrogen/methane gas-burning generator role and separate lower-output **Bio-Generator for cleaned biogas and bioethanol**; methane improves electricity per tank and upgraded gas-generator output. Audit complete processing/generation energy to prevent closed positive-power loops. The [Bio Generator](features/industrial-bio-generator.md) now burns bioethanol at 96 JE/t; cleaned biogas waits for the Digester. It also burns the [Anaerobic Digester](features/industrial-anaerobic-digester.md)'s biogas at 64 JE/t ([biogas power](features/industrial-biogas-power.md)). The 5×6×5 [Large Bio Generator](features/industrial-large-bio-generator.md) burns both a quarter better and four times as fast. The 5×6×5 [Large Gas Burning Generator](features/industrial-large-gas-burning-generator.md) burns hydrogen and methane four times as fast.
- [ ] Define distinct CO2 + 4 H2 and CO + 3 H2 methanation recipes, the reusable first catalyst bed from existing nickel/ceramic supplies, optional later ruthenium improvement, readable heat requirements and recovered water. The CO2 recipe, the Nickel Catalyst Bed and the water drain are implemented ([methane power](features/industrial-methane-power.md)), and the CO + 3 H2 recipe ([coal gasification](features/industrial-coal-gasification.md)); the optional ruthenium bed is built ([ruthenium bed](features/industrial-ruthenium-bed.md)); heat requirements remain.
- [ ] Keep gas-pipe pressurization automatic, with no player-managed compressor machines/modules, pressure tiers/settings or per-pipe pressure simulation.
- [ ] Add the earlier steel-era coal gasifier's CO/hydrogen mixture, cleanup and separation into useful gases, with substantial numeric pollution; keep CO separate from digester CO2. The Gasifier, the cleanup rack and CO methanation are implemented ([coal gasification](features/industrial-coal-gasification.md)); numeric pollution waits for a pollution system.
- [ ] Design the substantial first bulk Anaerobic Digester, with larger versions later, using the selected 60/40 methane/CO2 game mixture, usable digestate, direct cleaned-biogas Bio-Generator use and optional hydrogen upgrading into separated methane. The [Anaerobic Digester](features/industrial-anaerobic-digester.md) and the Infuser's biogas upgrading are implemented; Bio-Generator biogas burning, cleanup and larger versions remain.
- [ ] Develop the earlier milling/mashing -> fermentation -> distillation Bio-Generator fuel route, adding dehydration for later demanding fuel/blending uses and brewery CO2 collection/cleanup; preserve existing bioethanol IDs and consumers. The [Industrial Fermenter](features/industrial-fermenter.md) now ferments crops into bioethanol and collects the CO2, venting what is not collected; the 5×5×6 [Bulk Fermenter](features/industrial-bulk-fermenter.md) runs four batches at once; milling/mashing, distillation and dehydration remain.
- [ ] Add optional CO2 capture/release to industrial carbonate cement processing and optional Coke Oven gas/condensate recovery. Full CO2 capture storage defaults to continued production/excess venting, with optional stop-instead; account for material, energy and recovered/released amounts once. The stop-instead setting is built: every form with a vented tank now has an "Excess: vent / hold" switch on its screen ([vent or hold](features/industrial-vent-or-hold.md)). Coal can now be coked in the Chemical Reactor with its gas recovered as methane ([coke gas recovery](features/coke-gas-recovery.md)); the condensate remains. Cement can also be burnt in the Chemical Reactor with its CO2 captured ([cement CO2 capture](features/cement-co2-capture.md)).
- [ ] Add the earlier steel-era coal gasifier's CO/hydrogen mixture, cleanup and separation into useful gases, with substantial numeric pollution; keep CO separate from digester CO2.
- [ ] Design the substantial first bulk Anaerobic Digester, with larger versions later, using the selected 60/40 methane/CO2 game mixture, usable digestate, direct cleaned-biogas Bio-Generator use and optional hydrogen upgrading into separated methane.
  - Local implementation: [digester factory playtest](features/anaerobic-digester-playtest.md) includes the 6×6×6 digester, biogas cleaner, digestate separator, Bio-Generator, usable fertilizer residue and optional Infuser methane upgrading. The owner tested the local factory previews and authorized integration. The expanded fermentation/biofuel routes are also included; larger variants remain open.
- [ ] Develop the earlier milling/mashing -> fermentation -> distillation Bio-Generator fuel route, adding dehydration for later demanding fuel/blending uses and brewery CO2 collection/cleanup; preserve existing bioethanol IDs and consumers.
- [ ] Add optional CO2 capture/release to industrial carbonate cement processing and optional Coke Oven gas/condensate recovery. Full CO2 capture storage defaults to continued production/excess venting, with optional stop-instead; account for material, energy and recovered/released amounts once.
- [ ] Use earlier copper conductors in entry aluminum-processing equipment, with aluminum improvements later; verify construction and reagent producers without self-output gates. The entry line (Electrolytic Separator, bauxite digester, aluminate press, alumina calciner, reduction cell and arc furnace) already uses copper; `check_aluminum_bootstrap` now verifies it and its lye and coke stay reachable with aluminum withheld ([aluminum bootstrap check](features/aluminum-bootstrap-check.md)). Aluminum improvements remain.
- [ ] Verify filled gas tanks retain exact content through break, pickup and placement and reconnect through shared pipes; cover joined-tank partitioning, simultaneous transfers and multiplayer pickup. Server game tests (`GasTankHandlingGameTests`) now cover a gas tank's exact contents through break and place, breaking one tank of a joined group, a placed tank rejoining its group and its pipe line, two pushes into a nearly full tank in one tick, and tanks of two fluids side by side; and two mock players reaching one dropped tank in the same tick (exactly one gets it, with its exact contents); a real two-client playtest remains.
- [ ] Detail H2/chlorine -> HCl and selected refinery-derived ethylene -> ethylene dichloride -> vinyl chloride -> PVC, with appropriate HCl recovery/reuse; retain existing PVC, butadiene rubber and natural-rubber routes. The ethylene dichloride route with HCl reuse is implemented ([PVC with HCl recovery](features/industrial-pvc-hcl-recovery.md)); the existing routes are kept.
- [ ] Expand process-specific reagents, useful rigid/flexible/protective/heat-resistant polymers and advanced ceramic linings/insulators/cutting/precision parts. Limit purity grades to meaningful consumers; prioritize refining/electronics over broad new everyday finishes. Silicone rubber: [methyl chloride → silicone → gaskets](features/silicone.md).
- [x] Develop titanium mineral treatment -> crude titanium chloride -> purification -> magnesium reduction -> titanium sponge -> melting using compatible shared equipment. Supply first magnesium through **seawater pumped from beach or ocean biomes -> concentration -> magnesium hydroxide/HCl chloride preparation -> dry MgCl2 item -> internally heated molten-salt electrolysis**. Reuse shared distillation, integrate paid sponge cleanup and recycle separated MgCl2 from the first titanium installation. Define source validation and account for chlorine, water/residues and shared alloy demand, with independent earlier construction and no magnesium from freshwater/pure sodium-chloride brine. Preserve existing routes until replacements work.
- [x] Add aluminum's affordable bulk electrical/lightweight structural/panel/vehicle roles ([Sunline Works](features/sunline.md) adds panel and truss uses). Review of later process equipment is tracked separately below.
- [ ] Continue titanium uses in advanced processing, precision equipment and vehicles. Review gear balance against steel. Aluminum plates now stand in for steel in a bulk aluminum-sheathed cable, the zeppelin's frame and the heliostat ([aluminum roles](features/aluminum-roles.md)). Titanium plates now make rocket casings at twice steel's yield ([titanium rocket casings](features/titanium-rocket-casing.md)). Titanium tools, the paxel and 3D knight armor are implemented ([titanium gear](features/titanium-gear.md)); final integration evidence is recorded on the integration PR.

- [x] Build the selected shared **Polymer Molding Press with reusable molds** for housings, fittings, insulation, gaskets, flexible hoses and vehicle panels; use earlier supplies for the first station/tooling.
- [ ] Implement ceramic powders -> blanks -> firing -> shared grinding/polishing where needed: clay foundation, porcelain-style insulators and alumina, then specialist zirconia; shared finishing also serves metals/optics and clay-based first steel casting remains reachable.
- [ ] Develop selected **chromium/nickel stainless steel** for advanced chemical vessels/fittings/components and **aluminum-magnesium structural alloy** for frames/panels/vehicles on compatible shared alloy/forming equipment. Regional chromium-bearing ore deposits feed named chromite concentrate and shared refining; define regions, exact grades/ratios and independent producer receipts. Titanium alloys follow later.
- [ ] Begin refining with compact functional stations and optional larger bulk plants. Larger chemical machines gain **higher throughput and lower energy per unit**; upgraded small machines remain useful for smaller production lines. Balance complete process chains and retain the separately selected substantial first Anaerobic Digester.
- [x] Locally implement general storage: lead-acid, expanded LiPF6 lithium cells and modular vanadium flow storage; preserve all earlier routes. See [package 3](features/batteries-and-power-management.md). **Unbuilt, untested and unmerged.** Portable packs and specialty high-output banks stay later.
- [ ] After packages 1–7, validate all battery recipes, old saves, shared tick budgets, reserve/priority controls and module detach/unload/pickup accounting. Review lossless transfer compatibility and old/new recipe balance before release.
- [ ] Map the requested Electrolytic Separator, Chemical Infuser, Chemical Oxidizer, Chemical Dissolution Chamber and Rotary Condensator roles onto existing shared systems; preserve current IDs and automatic gas-pipe pressure. Develop **both installed upgrade chips/modules and larger advanced physical versions**, with explicit compatible capabilities and independently reachable first controls. The 4×6×6 [Bulk Chemical Infuser](features/industrial-bulk-chemical-infuser.md), the 4×4×6 [Bulk Chemical Oxidizer](features/industrial-bulk-chemical-oxidizer.md) and the 4×4×6 [Bulk Electrolytic Separator](features/industrial-bulk-electrolytic-separator.md) are the Infuser's, Oxidizer's and Separator's larger physical versions.
- [ ] Make sulfuric acid a central industrial supply with reachable sulfur oxidation/conversion/absorption and useful fertilizer/battery/mineral/petroleum consumers. Implement selected **ordinary, concentrated and electronic-grade supplies**, distinguishing concentration from purity and accounting for water/impurities/losses. Avoid first-acid catalyst dependency cycles.
- [x] Locally map electronic-grade sulfuric purification to the existing Mineral Conditioner: paid water/acid conversion with accounted spent mixture, no new pure-water currency or self-output construction gate. See [package 4](features/advanced-electronics-and-automation.md). **Unbuilt and untested.** Additional electronic-grade reagents remain later.
- [ ] Design **substantial underground fluorite deposits in snow biomes with occasional surface outcrops**, with eligible biome IDs/tags, abundance/depth, discovery and existing-world behavior explicitly reviewed. Add independently reachable fluorite CaF2 -> heated concentrated-sulfuric processing -> HF plus accounted calcium sulfate; define gas/aqueous recovery and compatible starter hardware before HF/PTFE exists.
  - Deposit/worldgen slice implemented and locally tested, including the owner's follow-up stone-outcrop improvement: [PR #343](https://github.com/jimbozoomer-byte/jugcraft/pull/343), branch `speedygroyper:codex/fluorite-deposits`; [scope, validation and inspection-world coordinates](features/fluorite-deposits.md). HF/PTFE processing remains separate.
- [x] Local implementation: **snow-biome fluorite deposits and upper exposed veins**, explicit biome tags, depth/abundance defaults, Ore Survey support and new-chunks-only placement. Independent concentrated-acid/dissolution machines supply HF gas and accounted calcium sulfate; optional powered preparation makes gypsum construction binder. See [fluorochemistry](features/fluorochemistry-playtest.md). Owner terrain/balance playtest and publication remain; aqueous/electronic-grade HF belongs to the later wafer chain.
- [ ] Add phosphate-rock wet/hydrometallurgical dissolution, slurry filtration and phosphoric-acid recovery, with triple-superphosphate fertilizer and advanced technology consumers. Add the selected optional paid gypsum-rich residue preparation into plaster/board ingredients, with explicit inputs/losses/energy/yields rather than raw-residue placement.
- [ ] Extend nitric/ammonia chemistry for ammonium-nitrate fertilizer and compatible finished game ammunition/rocketry products; review owner-requested aged pine/maple finishes separately. Ammonium nitrate is built: a three-dose fertilizer and the filling of grenades and HE rockets ([ammonium nitrate](features/industrial-ammonium-nitrate.md)). Aged pine/maple planks, stairs and slabs are implemented ([aged wood](features/aged-wood.md)).
- [x] Locally implement **named nitrogen/phosphate fertilizers, crop-group tags and mixed-farm blends**, with ammonium-nitrate/triple-superphosphate, compost and digestate inputs. Hand use and typed sprinkler loads retain optional farm specialization; ordinary compost/fertilizer remain available. See [package 5](features/phosphate-processing-and-fertilizers.md).
- [ ] After 1–7, verify fertilizer crop groups, costs, benefits and agriculture feedback loops in survival and automated farms; implementation is not balance approval.
- [ ] Connect HCl-assisted corn-starch hydrolysis to finished glucose syrup; acetic acid/vinegar to acetate monomers and PVAc adhesives/appropriate fibre applications; citrus/citric acid to preservation, sour candy and drinks; food-grade phosphoric acid to cola. The vinyl acetate/PVAc glue route is implemented ([PVAc wood glue](features/pvac-glue.md)). Glucose syrup and citric acid sour candy are implemented ([sour candy and corn syrup](features/sour-candy.md)).
- [ ] Plan acetylsalicylic-acid medicine with independently reachable precursors and defined game effects; keep pharmacy optional to industrial progression. Aspirin is built from willow or birch bark and cider vinegar in the Chemical Reactor ([aspirin](features/aspirin.md)).
- [ ] Implement the selected first advanced-chip core: **sulfuric/peroxide cleaner, TMAH developer and selective HF oxide etching**, with **novolac resin + DNQ photoactive additive -> one initial photoresist**, and a dedicated powered oxygen/water peroxide recipe on compatible shared electrochemical equipment. Connect separate shared wet-processing and lithography stations to wafer finishing/assembly; add silane/deposition later. Specify exact upstream precursors, formulation/developer compatibility, ancillary reagents/capabilities and earlier controls without self-output chip gates.
- [ ] Assemble **one general advanced chip into distinct speed, efficiency and automation upgrades** using shared circuit/assembly systems. Speed raises throughput/power draw; efficiency reduces energy per batch; first automation adds recipe priorities/stock targets, with remote/coordinated controls later. Define costs, compatibility, caps/curves and bounded stock accounting; preserve existing chip/circuit IDs and consumers during transition.
- [x] Local playtest: ethylene from refinery/bioethanol, staged PVC, HDPE/LDPE pellets, the **Polymer Extruder**, reusable dies, compatible molding and clean same-grade recovery. See [polymer factory](features/polymer-factory-playtest.md); included in the owner-authorized factory integration.
- [x] Local implementation: chloroform -> chlorodifluoromethane -> TFE -> PTFE powder -> shaped blanks -> sintered **seals, fittings and liners**, used together to build the larger Lined Fluorochemical Reactor. Shared press, kettle, paste extrusion and clean offcut recovery are connected. No retrofit or replacement-upkeep requirement; first equipment remains reachable. See [fluorochemistry](features/fluorochemistry-playtest.md); included in the owner-authorized factory integration.
- [ ] Prepare independently supplied primary cobalt ore -> compatible cobalt stock -> reusable cobalt/ceramic Fischer-Tropsch tooling. Connect coal/biomass/gas -> cleaned/conditioned CO/H2 syngas -> catalytic synthesis -> one synthetic-crude mixture -> shared refining/upgrading into gasoline and other fuels; audit complete material/energy allocations.
- [ ] Connect existing RP-1/LOX and requested methane/LOX, LH2/LOX and hydrazine/MMH/N2O4 families to compatible game rocket/station roles. Use selected **ordinary Rotary Condensator and upgraded Cryogenic Liquefier roles** with existing oxygen cooling -> methane -> more advanced hydrogen capability and insulated shared-tank variants. Hydrazine precedes MMH; define engine/oxidizer compatibility and preserve old routes and account for powered conversion without gas/liquid duplication.
- [ ] Extend existing vanadium electrolyte/Flow Battery for VOSO4-based formulated electrolyte and major grid storage, with paired functional sides, **modular tank capacity additions and cell-stack charge/discharge output upgrades**. Add the selected specifically vanadium-bearing iron-concentrate supply alongside refinery residue, attached paired modules around a bounded controller/cell stack and optional local priorities/minimum-charge reserve. Define sizes, limits, costs, control semantics, losses and atomic shared storage accounting; no routine cycle aging, no free energy from electrolyte.
- [ ] Add boric-acid/boron connections for suitable nuclear control and advanced solar manufacturing, plus later sulfamic/sulfamate terminal plating with reviewed nickel/zinc compatibility. Boric acid and the reactor's control rod assembly are built ([boric acid](features/boric-acid.md)); boron in the Advanced Solar Panel is built ([boron in solar cells](features/boron-solar.md)); plating remains.
- [ ] Deliver industrial fertilizers, refining and polymers before the new optional chemical drinks, preservatives, adhesives and medicine; preserve independently useful earlier agriculture, food and adhesive routes.
- [ ] Document actual machine roles, recipes, consumer links and optional paths in the Encyclopedia; audit reachability, gas/element units, energy loops, pollution, bounded factory work and persistence before gameplay delivery.

## Costumed villains — 26 October 2026

- [x] Unmasking: a beaten villain reveals a named crook, drops its mask as a trophy and awards Mystery Solved ([costumed-villains-unmasking.md](features/costumed-villains-unmasking.md)). Implemented; CI pending, not yet played in a client.
- [ ] Still ideas, if the owner wants them: traps, and village mysteries with clues before the chase.
## Herobrine — 27 October 2026

- [x] Part 1, encounters: the entity, distant and close encounters, attentive witnesses, the `HerobrineDirector` seam and operator commands ([herobrine.md](features/herobrine.md)). Implemented on `claude/herobrine-haunting`; native game tests and automated rendered and two-client tests pass; CI and a human playtest pending.
- [x] The schedule (OpenAI Codex/Astra, owner-approved split): event mode through 3 November inclusive, quiet mode from 4 November 00:00 America/New_York, active-time pacing and persistence. Implemented and installed at server start (`HerobrineScheduleDirector`); 393 scheduler assertions pass ([herobrine-scheduling.md](features/herobrine-scheduling.md)).
- [x] Encounter variants: ridge, clearing and cave-mouth watcher, restrained follower, second-look reposition, eyes at the end of a tunnel, and a shared group sighting. Implemented; native game tests pass; the cave mouth in a rendered client and a human playtest pending.
- [x] Part 2, world clues with terrain safeguards and reversible placement records: leafless groves, 2×2 tunnels, sand and mossy pyramids, torch shrines and cryptic signs (`HerobrineMarks`, `HerobrineMarkPlans`). Implemented; native game tests pass; CI and a human playtest pending.
- [x] Linked investigations: a sighting across water, then a grove, then a torch tunnel whose sign points to a shoreline pyramid (raised if none is near). Implemented; native game tests pass; CI and a human playtest pending.
- [x] Part 3, massive shoreline brick pyramids: checked sites, incremental building with revalidation, an authored interior and a modest journal (`HerobrinePyramids`). Implemented; native game tests pass; CI and a human playtest pending.
- [x] Jugcraft connections: guards glancing at him (never targeting), Styx's lines, and the Cursed Mirror reflection seam (`HerobrineEncounters.reflection`). Implemented; native game tests pass; CI and a human playtest pending.
- [x] Wire the original Cursed Mirror to the quiet reflection encounter. Require a clear look into the front at night.

## Trains — 26 October 2026

- [x] The train framework: a diesel locomotive, a passenger coach, a cargo wagon and the Coupler, on any rails ([trains.md](features/trains.md)). Implemented; CI pending, not yet played in a client.
- [ ] The armoured train on the framework: an armoured locomotive and a turret car reusing the Landship's cannon ([raiders.md](features/raiders.md), idea 4).
- [x] [Signals, stations, timetables and goods loading](features/railway-stations.md) for Jugcraft trains.
- [x] [Rail Bender](features/railway-stations.md#broad-curves) for two radii, reversible placement previews, partial repairs and smooth train movement.

## Reference gallery

All ten original owner-attached UI screenshots are preserved unchanged. They are documentation/design references, not Jugcraft runtime textures. Descriptions and individual file links are in the [independent feature brief](features/jugcraft-encyclopedia.md#visual-references-and-provenance); provenance and integrity metadata are in [the manifest](images/jugcraft-encyclopedia/reference-manifest.json).

<details>
<summary>Show all ten Encyclopedia UI references</summary>

| Reference 01: chapter sidebar / quest board | Reference 02: completed magic route |
| --- | --- |
| ![Chapter sidebar and grouped quest-board icons](images/jugcraft-encyclopedia/01-chapter-sidebar-bounty-board.png) | ![Branching magic route with completion checks](images/jugcraft-encyclopedia/02-completed-magic-route-graph.png) |

| Reference 03: resource/process dependencies | Reference 04: tier and specialty navigation |
| --- | --- |
| ![Resource and process dependencies with multiple branches](images/jugcraft-encyclopedia/03-branching-resource-process-graph.png) | ![Tier and specialty chapter navigation beside progress nodes](images/jugcraft-encyclopedia/04-tier-and-specialty-navigation.png) |

| Reference 05: main and side pathways | Reference 06: thematic route columns |
| --- | --- |
| ![Main route and workshop or magic specialty chapters](images/jugcraft-encyclopedia/05-main-and-side-pathways.png) | ![Themed route columns with prominent milestones](images/jugcraft-encyclopedia/06-thematic-route-columns.png) |

| Reference 07: focused major-milestone route | Reference 08: technology, magic and encyclopedia |
| --- | --- |
| ![Focused advanced route with grouped prerequisites](images/jugcraft-encyclopedia/07-focused-endgame-route.png) | ![Technology, magic, daily-life and encyclopedia navigation](images/jugcraft-encyclopedia/08-tech-magic-encyclopedia-sections.png) |

| Reference 09: illustrated chapter overview | Reference 10: grouped logistics/resource routes |
| --- | --- |
| ![Illustrated chapter overview with guidance markers](images/jugcraft-encyclopedia/09-illustrated-chapter-overview.png) | ![Hierarchical chapters with grouped logistics and resource nodes](images/jugcraft-encyclopedia/10-grouped-logistics-resource-paths.png) |

</details>

Reference rights and exceptions to the repository's default MIT grant are recorded in the [reference README](images/jugcraft-encyclopedia/README.md) and manifest. The screenshots inform navigation, grouping, route explanations and quest states; final Jugcraft visuals remain to design.

- Jimtafacts G local follow-up (Oct 26): iron furnace spatial cargo handoff and
  preconstructed incoming inventory batch are implemented, with deferred test.
  Still finish incremental 128³ reservations/recovery and live identity migration;
  this does not mark G complete. Run combined checks only after collection scope.

- Jimtafacts civil controls (Oct 26 local): owner/party and live claim checks now
  cover both survey tools and menus; dimension changes clear stale survey state.
  Deferred regression scenarios added, not run. Original world-saved volume boxes
  and miner pipe extension/retraction remain unfinished, not marker aliases.

- Jimtafacts volume boxes (Oct 26): native saved/owned corner editing, bounded
  previews, survival recipe, original cube art and civil-workshop application now
  implemented locally. Finish source connector locks, drag-following laser preview
  and addon execution; deferred validation still waits for the combined run.

- Jimtafacts filler plans (Oct 26 local): nine native shapes/modes, inversion,
  clickable paused-machine controls, safe paid clearing and original-art reusable
  planner are implemented. Volume records persist/apply plans. Full legacy shape
  parameter combinations, connector locks and drag editing still remain.

- Jimtafacts physical miner (Oct 26 local): original pipe/tip assets now drive a
  connected, finite, paid drill column with persistent deployment and retraction
  into real output slots. Source ore-scanner branching is still outstanding.
  Volume consumer bindings now lock edits/deletion until released; deferred tests
  cover binding authority and deployment/retrieval conservation. No tests run yet.

- Jimtafacts continuous local continuation: scheduled heartbeat removed at owner
  request. Connector drag previews/confirm/cancel, persistent factory-guide topic
  notes, conserved iron tokens and all sixteen removable pipe signal conductors
  are now implemented locally. Native channel routing and original wire skins
  included; deferred tests registered. Large spatial transfers, actual Lua/CraftOS
  runtime and remaining industrial source equipment still need completion before
  the combined validation run. Nothing published or deployed.


### October 26 local continuation — scanner-guided physical mining

Industrial miners now accept a charged scanner in the last supply slot. Basic
scanners survey a 5×5 layer; advanced scanners survey 9×9. Each depth spends
100 scanner JE and selects one reachable tagged ore. A real, finite pipe branch
advances one block per paid work step, collects actual drops with the installed
tool, then retracts into real output slots before the main column descends.
Path/fuse-free work state survives reload; permissions and loaded chunks are
checked for every move. Original pipe textures now form connected straight and
corner rods. No remote ore extraction or chunk loading. Deferred regression
covers cost, lateral tip, reload and conserved drops/pipes. The collection is
still unfinished; no build, tests, commits, pushes or deployment.


### October 26 local continuation — isolated Lua runtime integration

Added an actual Cobalt 0.9.9 Lua runtime path, pinned and SHA-256 checked as an
embedded library. Scripts execute in separate bounded-heap Java workers, never
on the Minecraft server thread. Four workers maximum, instruction slices, pipe
response deadlines and process termination bound failures; no Lua host filesystem,
HTTP, JVM/package loader or debug API. Native hardware requests return through
the server's existing ownership, claims and power checks. Turtle movement hands
the live worker to its destination rather than replaying the script. Reload
requires explicit restart to avoid replaying world actions. Lua template button,
print/sleep, native command bridge, limited saved-file access, turtle movement,
mining/placement, selection/count/detection and energy/time requests are wired.
This is uncompiled and untested. Full CraftOS ROM/event/peripheral compatibility
remains unfinished; the worker process path also still needs packaged-JAR and
Windows validation at the final combined test stage. Not a completion claim.

Jimtafacts local continuation: placed original-art survey beacons, paired chest
spatial cargo, conserved oil globs, and isolated Lua file/redstone/timer/event APIs
are implemented but UNVALIDATED. Full CraftOS/peripheral/ROM compatibility and
128-cubed incremental spatial exchange/entity migration remain open. See the B-H
feature ledger; do not treat source registration coverage as completed gameplay.


### October 26 current validation status (supersedes historical continuation notes)

B–H native implementation has entered combined validation, including bounded
128³ spatial cargo/resident exchange and isolated Lua with the supplied ROM,
terminal, virtual files and native peripheral adapters. Common/client compilation
passed; corrected game-test compilation is being exercised with the server suite.
Standalone Windows worker checks passed ROM vector/JSON, coroutine host calls,
original shell listing and interactive exit. The oversized allocation sentinel
was reached and the isolated 64 MB worker terminated without returning a result.
Recipe conflict and recipe-viewer regressions pass after repairs. Actual-registry
survival audit, combined server/client checks and packaged runtime checks remain.
Do not publish or alter the personal profile/server. Explicit native compatibility
limits and exact results belong in features/jimtafacts-b-h-local.md.

### Permanent world-building expansion — owner approved 27 October

- [x] Codex underground/underwater half: nine cave layouts, four submerged glowstone patterns, depth-aware discovery cadence, permanent 3D spacing and excavation protections. Combined compilation, 70 native tests, 393 scheduler assertions and both rendered galleries passed; feature branches only ([herobrine-depths.md](features/herobrine-depths.md)).
- [x] Claude sky/surface half: six floating-island castle/manor/monastery variants with interiors and three surface ruins; shared queue and named commands integrated. Full state/sign/undo checks and rendered gallery passed together with the underground half ([herobrine-sky.md](features/herobrine-sky.md)). Human playtesting and live deployment remain separate.
- [x] Preserve all world structures indefinitely: no proximity/seasonal cleanup or resetting player modifications; only Herobrine disappears. Explicit operator undo remains a maintenance tool, preserving player edits and adopted containers. Persistence/approach/undo native regressions passed.

## Living city local batch — 28 October 2026

- [x] Integrate NPC work/evening/late-bed routines, animations, dialogue and shop hours from attached Claude locally; preserve identities. Idle gestures yield to active combat.
- [x] Review additive decoration revision 4 against byte-identical frozen revision 3: 63 additions into authored air, no church-plot changes, protected owner fixtures and seasonal edits. Existing worlds require explicit conservative migration.
- [x] Validate local commission board, partial deliveries, capped Jugs claims, party contribution tracking, public interactions and seasonal edit preservation together: full combined native baseline plus scoped large-board and rendered regressions.
- [x] Replace the miniature commission prop with a 3×3 noticeboard on the south edge of the square, clear of market stalls, with nine-cell placement protection and all-panel interaction.
- [ ] Owner visual playtest before any living-city server/client deployment. See [local feature record](features/living-city-local.md).

- [x] Lower local city buying/commission payouts against the owner’s 1 gold = 1 Jug peg; preserve balances. Diamond peg remains undecided (25 or 50); no conversion added.
- [x] Keep aspen foliage visible in its winter state; preserve saved states and gold autumn leaves.
- [x] Reproduce and fix the shared GeckoLib/Iris emissive-pipeline error locally; rendered BSL, Bliss and optional-Iris-absent tests passed. See [rendering investigation](features/rendering-lines-oct28.md).
- [ ] Confirm the original black-line artifact is gone in the owner’s affected scene with that fix. The isolated baseline reproduced the log error, not the exact visible streaks; no deployment yet.
## Cursed Mirror — 27 October 2026

- [x] The Cursed Mirror: a gilt standing mirror that gives seven days of vanilla Bad Luck when a player breaks it, with a night-time face flicker on the client ([cursed-mirror.md](features/cursed-mirror.md)). Implemented; CI pending, not yet seen in a client.
- [x] Add eight [small wall mirrors and matching lights](features/cursed-mirror.md). Keep the new glass harmless. The optional alternate face remains an idea.


NEWEST ADDITION local continuation: mana sparks, original-model controls/brewing,
incense, enchanting ritual, horns/drums, automatic crafting crates and life/weather
sensors now have local implementations. See the October 29 feature ledger for
exact scope and limits. Entire collection still incomplete; do not publish or
claim runtime validation. Remaining advanced botanical equipment, Corporea,
lenses/rods, encounters and other recorded source families must be completed
before the owner-requested combined test run.

NEWEST ADDITION continuation now also includes local rod, Corporea and botanical
accessory implementations (see newest-owner-collection-oct29.md for exact scope).
Complete remaining supplied gameplay and original visuals before combined tests;
none of this continuation has been compiled or launched. Preserve local-only work.
- NEWEST ADDITION local continuation: Spectator/Monocle, 33 cosmetic attachments,
  six Avatar rod behaviors and four Luminizers now implemented but unvalidated.
  Full collection remains open; see the feature ledger for precise gaps. Do not
  publish or run partial tests before the full implementation pass is finished.

- NEWEST ADDITION local continuation: Red String endpoints, platforms, Tiny Potato,
  Cacophonium, moving mana bursts/lenses, Tiny Planet, Mana Blaster and portable
  storage/utility tools are implemented locally, unvalidated. Current botanical
  generated count is 510 blocks / 266 nonblock items, not a completion claim.
  Continue the explicitly listed remaining source behaviors and collection
  families in newest-owner-collection-oct29.md before combined tests/publication.

- NEWEST ADDITION: local Astrolabe/Sextant, Ivy/grave integration, vine tools,
  chakrams, both crafting halos, Pinkinator, original bag screens, consumables,
  Ender Air and horse conversions are implemented but unvalidated. Continue the
  remaining full collection; see the newest-owner feature ledger. No publication.

- NEWEST ADDITION local continuation: Gaia/relics, conservative Laputa lifting,
  mana cart/pump/Fluxfield, prism, pools and botanical oddities are now wired but
  uncompiled/untested. Finish the specifically recorded source gaps and other
  collection families before the combined validation pass. See
  [current implementation/limitations](features/newest-owner-collection-oct29.md).
- NEWEST ADDITION: local arcane Clibano furnace/residues, skulls, boats, capacity
  buckets, animated jar items and quantum injector are implemented but untested.
  Continue the remaining source creatures/devices and recorded bucket parity
  gaps in the feature ledger; run combined checks only after implementation.

- NEWEST ADDITION October 31 local continuation: arcane souls/arrows/lift/black
  holes/bucket remainders, owner Foliaath/Grottol/Lantern, multiblock gong and early
  creature equipment now have native behavior, uncompiled and untested. Complete
  the explicit visual, ownership, source-compatibility and encounter gaps recorded
  in `features/newest-owner-collection-oct29.md`, including all broader collection
  work. Keep local and defer combined validation until the implementation pass ends.

- NEWEST ADDITION local continuation now includes Naga, Wroughtnaut and Frostmaw encounters, original rigs, chamber/spawn templates, axe/helm/crystal/disc rewards and cold mechanics. Uncompiled/unvalidated; source-parity gaps and remaining collection scope recorded in newest-owner-collection-oct29.md. Keep local; combined tests remain deferred.

- NEWEST ADDITION local continuation: Bluff/fissures/stone spikes and Elokosa lunar packs, original rigs/gaits, paw effects and persistent Eclipse are implemented locally but uncompiled/untested. Finish source-parity gaps and the remaining collection families recorded in newest-owner-collection-oct29.md before the combined validation pass.

- NEWEST ADDITION local continuation: Suntribe/groves, solar abilities, Sculptor
  trial/geomancy rewards and original monastery layouts/interiors are wired but
  uncompiled/unvalidated. Finish the exact remaining encounter, structure, visual,
  botanical, arcane and compatibility gaps in the newest-owner feature ledger;
  then run the combined validation. Keep local; no release or server operations.

- NEWEST ADDITION October 31: local key locks, bubbles, gunpowder fuses,
  pulley/sliding machinery, hidden-item bricks, quiver/slingshot/bombs, cave maps,
  antique lettering, hat stand and piñata now have gameplay implementations and
  supplied visuals. Still uncompiled/untested, with explicit source-parity gaps
  in `features/newest-owner-collection-oct29.md`. Finish remaining registrations,
  behavior/visual gaps and earlier collection work before combined validation;
  do not publish or alter the owner's launcher/server.

- NEWEST ADDITION local implementation now includes dispenser minecart, original
  plunderer/cannon boats and galleon encounters, dragon banner/blast trim/disc.
  See the October 31 galleon entry in the collection ledger. These additions are
  uncompiled/untested; remaining collection/source-parity work and combined
  validation are still required. Keep all work local.

- NEWEST ADDITION continuation: local worn/dyed quivers, dispenser blowers,
  carried-chest rendering, boat rocking/raft fixes, original hat-stand animation,
  moving piñatas/rewards, antique household text and expanded slingshots are
  implemented but unvalidated. See the October 31 equipment/attachments entry.
  Remaining collection work and the final combined checks are still open.

- NEWEST ADDITION local continuation: component-preserving drink vessels/faucets,
  cauldron transfers, Gaia distortion, six-face cannons/preview/riders/payloads,
  procedural/round globes, piston-carried sliding ownership, head vision/jaw bounds
  and antique maps are implemented but uncompiled/unvalidated. See the latest
  vessel/globe/cannon entry in the collection ledger. Complete the remaining
  source/interaction/presentation closure before the combined test pass.

- NEWEST ADDITION October 31 closure: available active families now enter combined
  local validation after implementation. Compile common/client code; repair API,
  resource, recipe, persistence, claims and rendering failures; run relevant
  server/client checks, then prepare evidence for the owner's own playtest.
  See the latest collection-ledger entry for exact native adaptations and missing
  original input exceptions. Nothing is approved for release or live restart.

- NEWEST ADDITION combined validation correction: the separate Lumisene fluid
  registrar was a genuine missed system and now has a local native implementation
  plus conservation/claim tests. Common/client/test compilation passes. The full
  model-reference audit passes; actual startup found and prompted repair of seven
  Gothic window boolean schemas. Continue runtime/visual checks and failure fixes.
  No release, owner profile change or server action is authorized by this checkpoint.

## Persistent companion inventory (owner request, November 2)
- [x] Locally implement and validate pet roster, knockout/recall/resummon, ownership adapters, modes, levels and abilities (84 server tests and disposable client walkthrough). See [local record](features/pet-inventory-nov2.md). November joke events are on hold. Keep this work local.

- [x] Close only the stored pet’s own inventory or orders menu on recall and knockout.
- [ ] Pet inventory owner multiplayer and visual playtest before publication.

## Server utilities and custom NPCs (November 2, local)
- [x] Public warp/spawn and nearby mutually confirmed held-item trading; OP warp management, god mode and read-only inventory inspection.
- [x] Persistent operator cuboids, surveyor selection/visualization and shared town/automation/fluid/Herobrine protection hooks.
- [x] Finish Claude NPC/guard/skin integration and focused combined tests. See [server utilities record](features/server-utilities-nov2.md). No deployment or restart authorized by this task.
- [ ] Owner playtest: real player-name skin lookup, classic/slim appearances, NPC command workflow and region-tool usability before publication.
