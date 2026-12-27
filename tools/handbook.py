"""The Engineer's Handbook: in-game guide content, generated from the same tables as the mod.

generate_material_data.py writes it to assets/jugcraft/handbook/en_us.json; the client screen
(client/HandbookScreen.java) reads it. Numbers and recipes come from tools/machines.py and
tools/materials.py, so the book stays in step with the game. Only the prose is written here.

Format: {"chapters": [{"title", "icon", "pages": [{"title", "icon", "text": [paragraphs],
"craft": {"grid": [9 item ids or null], "result", "count"}, "recipes": [{"in": [[id, count]], "out": [id, count]}],
"steps": [{"item", "label"}]}]}]}. Steps are drawn as a numbered chain (the Progression chapter).
"""
from materials import COMPONENTS, METALS, MINERALS, ingot_id, ore_ids
from machines import (ELECTRONICS_BLOCKS, FARMING_BLOCKS, CRAFTING, MACHINES, STATS, CABLES, PIPES, FLUID_BLOCKS, ITEM_PIPES, LOGISTICS_BLOCKS, STORAGE_BLOCKS, KINETIC_BLOCKS, TOOLS, POWERED_TOOLS, TOOL_BLOCKS, UPGRADE_MODULES, SLOPE_BLOCKS,
                      UPGRADES, BYPRODUCTS, ORE_PROCESSING_MULTIPLIER, ORE_WASHING_MULTIPLIER, ORE_LEACHING_MULTIPLIER,
                      machine_recipes)

MOD = "jugcraft"

# Recipe list in machine_recipes() for each machine block.
RECIPE_LISTS = {"crusher": "crusher", "arc_furnace_controller": "arc_furnace", "alloy_smelter": "alloy_smelter",
                "metal_press": "metal_press", "wire_drawer": "wire_drawer", "circuit_assembler": "circuit_assembler",
                "pulverizer": "pulverizer", "ore_washer": "ore_washer", "sieve": "sieve", "sawmill": "sawmill",
                "coke_oven": "coke_oven", "steel_foundry": "steel_foundry", "tree_farm": "tree_farm",
                "hydroponic_bay": "hydroponic_bay", "rocket_workshop": "rocket_workshop"}

# What each block is for, in a sentence or two. Numbers are added from the tables below.
ABOUT = {
    "coal_generator": "Burns coal, charcoal, coal blocks or coke to make power. Coke lasts twice as long as coal, and "
                      "charcoal three quarters as long. It stops burning when full, so fuel is never wasted.",
    "battery_box": "Stores power. It charges from every side and gives power out of its front only.",
    "electric_furnace": "Smelts anything a vanilla furnace can, twice as fast.",
    "crusher": "Crushes one ore into two raw ores, minerals into extra minerals, cobblestone into gravel and gravel into sand.",
    "arc_furnace_controller": "The heart of the Arc Furnace: build a solid 3x3x3 cube of Arc Furnace Casing with this block in the "
                              "middle of one face, facing out. It melts what an ordinary furnace cannot, and it pulls "
                              "silicon boules: 4 silicon and a phosphate (the dopant) give a boule every 20 seconds. "
                              "Pipe argon into the controller and it works twice as fast, for 1 mB a tick.",
    "solar_panel": "Makes power from daylight under open sky: 8 JE/t in sun, half in rain, nothing at night.",
    "steam_generator": "Burns coal or bitumen to boil water and make power. A water source "
                       "block directly below refills it for free.",
    "alloy_smelter": "A 2x2 furnace that melts two ingredients together into alloys. Power goes in only through its copper "
                     "socket, on the outer side of its lower right block.",
    "metal_press": "Presses one ingot into one plate. Four plates craft a gear.",
    "wire_drawer": "Draws one ingot into three wires.",
    "circuit_assembler": "Assembles circuits from up to three ingredients, in any slots. "
                         "Basic: one silicon, one copper ingot and one tin ingot make one circuit. "
                         "Use three copper wire instead of copper, or solder instead of tin, for two; both make four. "
                         "Advanced: two basic circuits, one silver ingot and one invar ingot make one. "
                         "Three silver wire instead of silver, or an invar plate instead of invar, make two; both make four.",
    "geothermal_generator": "Two blocks wide. Burns lava from its tank (buckets, pumps or pipes): one bucket lasts 1,000 ticks.",
    "wind_turbine": "Nine blocks tall with a seven-block rotor. The higher it stands and the worse the weather, the more it "
                    "makes, up to 72 JE/t (twice that in a thunderstorm). The rotor needs a clear 7x7 square in front of "
                    "the top.",
    "pulverizer": "Grinds ore into two dusts, with a chance of a second metal. Also grinds washed ore, raw metal and ingots.",
    "ore_washer": "Washes one ore into three washed ores, using 500 mB of water each time. Grind them in the pulverizer.",
    "sieve": "Sifts gravel into flint and soul sand into soul soil, with a small chance of nuggets or quartz.",
    "sawmill": "Cuts logs into six planks (four by hand) with sawdust, and planks into three sticks.",
    "coke_oven": "Reserve two by two blocks and three high. Coal bakes into coke for steel. The optional Bulk Coke Oven doubles output per minute on a four by four base, six high.",
    "steel_foundry": "Two by two and five tall, needs no power. Refines one iron ingot with one coke into one steel "
                     "ingot. Pipe oxygen into it (from the air separation unit) and it blows the charge: twice as "
                     "fast, for 2 mB of oxygen a tick. The Bulk Steel Foundry doubles throughput and oxygen flow. Allow five across, six deep and six high. See Bulk furnaces under Projects.",
    "copper_cable": "Carries power between generators, batteries and machines. It connects by itself to anything that stores "
                    "or uses power on the touching face.",
    "silver_cable": "A faster cable: 1,024 JE/t, four times copper. Cable tiers join into one network, which carries "
                    "as much as its slowest cable.",
    "aluminum_cable": "Steel-armored power line: 4,096 JE/t, for big batteries and the arc furnace.",
    "high_pressure_extractor": "A steel extractor: 32 items every 4 ticks, four times the brass one.",
    "capacitor_bank": "A 2x2 bank of Leyden jars: 4,000,000 JE. It charges from any side and gives power out of the "
                      "sockets on its front, 4,096 JE/t.",
    "sprinkler": "Pipe water in (or use a water bucket) and it sprays the crops within 4 blocks, at its height and one "
                 "below: every 5 seconds it uses 50 mB and gives each growing crop an extra growth tick. Load up to 16 "
                 "fertilizer (by hand or hopper) and every 30 seconds it spreads one over the 5x5 crops around it.",
    "cryogenic_liquefier": "A cold box of chrome heat exchangers under frost. Pipe oxygen (from the air separation unit) "
                           "into its tank: every 4 seconds a bucket of oxygen condenses into 250 mB of liquid oxygen, "
                           "the oxidizer for liquid rocket motors. 96 JE/t. Install a Methane Cooling Module for liquid "
                           "methane, or an advanced Hydrogen Cooling Module for either methane or hydrogen. Tools are "
                           "retained. See Cryogenics and Rocket Fuels for timings, storage and loaded motor assemblies.",
    "ammonia_chiller": "Ammonia boiling in its coils draws the heat out of water. Pipe ammonia into its first tank and "
                       "water into its second: every 5 seconds a bucket of water freezes into a block of ice. Put four "
                       "ice in its slot and it presses them into packed ice, and four packed ice into blue ice, against "
                       "nine of each by crafting. Each batch loses 5 mB of ammonia. It works anywhere, even in the "
                       "Nether.",
    "electroplating_bath": "Plates a tool, weapon or piece of armor and repairs it fully, without experience, so "
                           "enchanted gear keeps going. Put the item in the first slot and an ingot in the second, with "
                           "sulfuric acid piped in: 10 seconds and 100 mB a plating. Nickel makes it half as durable "
                           "again; silver gives a weapon Smite III; gold makes armor count as gold for piglins. Plate "
                           "again with the same metal to repair; a different metal is refused.",
    "hydroponic_bay": "Grows a seed or cutting in nutrient solution under grow lights: no soil, sunlight or farmland, "
                      "so it works underground, in the Nether or the End. A harvest every 30 seconds uses 100 mB of "
                      "solution and gives the seed back. It takes only Nutrient Solution, never plain water: dissolve a "
                      "fertilizer in a bucket of water in the chemical reactor (1,000 mB, ten harvests), then pump it "
                      "through pipes into any block of the bay, or pour in a Nutrient Solution Bucket. Water sent to it "
                      "is refused and stays in the pump or bucket.",
    "crop_harvester": "Two blocks tall. Harvests the ripe crops in the 9x9 field in front of it, starting the block in "
                      "front: one crop a second at 24 JE/t. It keeps the drops and plants one of the seeds again, and "
                      "waits when its three result slots are full. Crops on farmland sit at its own height.",
    "gas_holder": "A 3x3x3 sphere on legs: 1,024 buckets of one gas, and nothing but gases (liquids go in the steel "
                  "tank). Pumps and pipes fill and empty it from any face; right-click with an empty hand to read it. "
                  "Comparators read how full it is.",
    "steel_tank": "A 2x2 riveted tank: 128 buckets of one fluid. Buckets, pumps and pipes fill and empty it; right-click "
                  "with an empty hand to read it.",
    "item_crate": "Holds 32 stacks of one item. Right-click with an item to put it in, with an empty hand to take a "
                  "stack out (sneak to just look). Works with pipes, hoppers and comparators.",
    "bronze_fluid_pipe": "Carries fluid that a pump pushes into it to every tank and fluid machine it touches.",
    "fluid_tank": "Holds 16 buckets of one fluid. Fill or empty it with buckets; right-click with an empty hand to read it.",
    "electric_pump": "Pulls water or lava from the block below it and pushes it out of its top and sides.",
    "fluid_valve": "A steel pipe segment with a valve. Open, it carries fluid like a steel pipe; a redstone signal "
                   "closes it, and the pipes on either side become separate lines. Its lamp is green while open and "
                   "amber while closed.",
    "fluid_filter": "A steel pipe segment with a strainer. Fluid passes along it, but the tanks and machines it touches "
                    "only get its chosen fluid (nothing until one is chosen). Use a filled bucket on it, or right-click "
                    "it beside a tank holding the fluid (the way to choose a gas); sneak and right-click to clear it.",
    "steel_fluid_pipe": "Like the bronze pipe, but carries 1,000 mB a tick for refinery flows. A pipe line carries as much "
                        "as its slowest pipe, so one bronze pipe holds a steel line back to 250 mB.",
    "heavy_pump": "A steel-tier pump: 1,000 mB a tick from below (water, lava or a tank) out of its top and sides, at "
                  "40 JE a tick, with a 16-bucket buffer.",
    "brass_item_pipe": "Joins inventories into a network. Items go to matching sorters first, then take turns between the "
                       "other inventories.",
    "pneumatic_extractor": "Pulls 16 items every 8 ticks from what it faces and pushes them out of its other sides. A "
                           "redstone signal pauses it.",
    "item_sorter": "Takes only the items in its 9-slot filter, and puts them into the inventory it faces.",
    "mining_drill": "Runs on JE instead of wearing out: 60 JE a block, 250,000 JE when full. Mines everything a "
                    "pickaxe or shovel does, faster than netherite. Sneak and use it to switch mode: one block, a 3x3 "
                    "square, or a whole ore vein. Empty, it mines like a bare hand.",
    "chainsaw": "A JE-powered axe that also cuts leaves: 40 JE a block. Cutting a log fells the whole tree above it; "
                "sneak to cut one log. Shift-use cycles tree, single-log and leaf-clearing modes. Leaf clearing costs 10 JE/block.",
    "rocket_pack": "Wear it and hold jump in the air to fly, 20 JE a tick (200,000 JE when full). Landing is safe while "
                   "it fires. Shift-use the held pack to choose gentle, cruise or full thrust (all 20 JE/t). On a dedicated server, set allow-flight=true or long hovers get you kicked.",
    "charging_station": "Right-click either half to open two equipment bays. Each lists its installed modules. "
                        "Use + to install from your cursor or inventory and - to recover one. The bays fairly share "
                        "512 JE/t from cables; one item alone receives the full rate. The buffer holds 100,000 JE.",
    **{module: f"{about}. Open the charging station menu, place the equipment in either bay, then use + to fit "
                 "a module from your inventory or - to recover one. Discharge before reducing capacity." for module, (_, _, about) in UPGRADE_MODULES.items()},
    "conveyor": "Carries items the way you faced when placing it, 2.5 blocks a second, while rotation drives it. A shaft, "
                "gearbox or motor on any side drives every conveyor joined to it, for 1 KE per conveyor per tick. Pipes, "
                "hoppers and machines load it, and so do items dropped on it; at the end items go into the conveyor or "
                "inventory ahead, or onto the ground. It carries you too; sneak to stand still.",
    "conveyor_slope": "Carries items one block up, onto the top of the block in front, or down from a conveyor one "
                      "block higher behind it. Use it with an empty hand to switch between up and down. It joins and "
                      "runs with the conveyors around it.",
    "conveyor_splitter": "A conveyor that sends items left, straight on and right in turn, skipping any way that is "
                         "blocked.",
    "brass_wrench": "Right-click turns a machine. Sneak and right-click to pick a Jugcraft block up, with everything inside.",
    "speed_upgrade": "In a machine's upgrade slot: each card makes it faster but uses more energy per item. Four cards: 3x as "
                     "fast for twice the energy.",
    "automation_upgrade": "Enables saved recipe priorities and output stock targets in supported machines. Open Recipes to configure up to eight rules. Removing the card suspends the rules without deleting them.",
    "efficiency_upgrade": "In a machine's upgrade slot: each card cuts energy use by a fifth. Four cards: 41% of the energy.",
    "prospector": "Right-click to survey the 3x3 chunks around you, from the bottom of the world to a little above you. "
                  "It shows which ores resonate, how strongly (1 to 5 bars) and roughly how deep, never exactly where.",
    "pumpjack": "One block wide, three tall and three long; place it with the wellhead where you want the well. If "
                "the chunk under the wellhead holds pumpable oil (the prospector's Oil reading), it pumps 2 mB of crude "
                "oil a tick into its 16-bucket tank and pushes it into pipes and tanks touching it. A reservoir runs dry "
                "for good after 50 to 250 buckets; shale oil needs a fracking rig instead.",
    "distillation_tower": "Two by two and seven blocks tall. Heats crude oil and splits each bucket into 100 mB of "
                          "refinery gas, 250 mB of naphtha, 400 mB of diesel and 250 mB of heavy fuel oil, a bucket every "
                          "5 seconds. Each fraction comes out at its own height: heavy fuel oil at the base, diesel two "
                          "blocks up, naphtha four up, and refinery gas at the top. Give each its own pipe or tank. Pipe heavy fuel oil "
                          "in instead and it boils it under vacuum: each bucket gives 400 mB of lubricant (one block "
                          "up) and two asphalt binder (in its slot), every 6 seconds.",
    "catalytic_cracker": "Two by two and four blocks tall. Cracks heavy fuel oil into lighter fuels with steam and a "
                         "catalyst: 1,000 mB of heavy fuel oil, 250 mB of water and a cracking catalyst give 500 mB of "
                         "diesel (out at the base), 300 mB of naphtha (two blocks up) and 200 mB of refinery gas (at the "
                         "top), every 8 seconds. Pipe naphtha in instead and it reforms it over the same catalyst: "
                         "each bucket and a catalyst give 900 mB of gasoline (one block up) and 100 mB of refinery gas "
                         "(at the top), every 6 seconds.",
    "fracking_rig": "Three by three and five blocks tall. Place it with its front left block over shale oil (the "
                    "prospector's Shale oil reading). Each powered tick it pumps 4 mB of fracking fluid down the well "
                    "and brings up 6 mB of crude oil (out at the base), 2 mB of refinery gas (out at the top) and 3 mB "
                    "of flowback water (out one block up), until the shale is spent.",
    "flowback_treatment_unit": "Three wide, one tall and two deep: settling basins and a filter press. It separates "
                               "what settles. Flowback water from a fracking rig: each bucket gives 750 mB of clean "
                               "water and a salt (a quarter is lost each time round). Oil sand (mined with silk touch) "
                               "and 250 mB of water give 500 mB of crude oil and a block of sand; a bitumen and 100 mB "
                               "of water give 150 mB. A block of mud gives four clay balls and 250 mB of water.",
    "diesel_generator": "Three wide, two tall and two deep. Burns diesel or heavy fuel oil piped into its 8-bucket tank: "
                        "256 JE/t, a bucket of diesel every 1,000 ticks (256,000 JE) or heavy fuel oil twice as fast "
                        "(128,000 JE a bucket). It refuses crude oil and other fluids.",
    "electrolytic_cell": "Three wide, three tall and two deep. Splits brine with electricity: a bucket gives 250 mB of "
                         "chlorine (out of the top row), 250 mB of hydrogen (the middle row) and 500 mB of lye (the "
                         "bottom row), every 20 seconds at 256 JE/t. Make brine in the chemical reactor from two salt "
                         "and a bucket of water. It also splits plain water, slowly: a bucket gives 500 mB of hydrogen "
                         "(middle row) and 250 mB of oxygen (top row) every 40 seconds, an early fuel for the fuel cell.",
    "chemical_reactor": "Two by two by two, lined with lead against the acid: the general chemistry vessel, with two "
                        "item slots, liquid and gas feeds, a retained acid charge and a product tank. Two sulfur dust and a bucket of water make a bucket of "
                        "sulfuric acid. It also mixes: two salt and a bucket of water make brine; two sand, a dried "
                        "kelp and a bucket of water make fracking fluid. An ore in 250 mB of sulfuric acid gives four washed "
                        "ores, the best ore route. Eight crops (wheat, sugar cane, potatoes, carrots, beetroot, "
                        "berries, melon or apples) in a bucket of water ferment into 250 mB of bioethanol. Its other "
                        "reactions are on its recipe pages. Absorption: 500 mB water + 500 mB hydrogen chloride gas makes 1000 mB hydrochloric acid; 250 mB water + 250 mB sulfur trioxide makes 500 mB sulfuric acid. Both take 5 seconds at 96 JE/t. For sulfuric absorption, first use a sulfuric-acid bucket on the TOP: the dedicated 1000 mB charge is retained, including in the dropped reactor. Normal liquid/gas feeds and products connect at the sides. Other process liquids are not preserved when broken: drain them first. HCl leaches one raw copper into two washed copper in 8 seconds. These are game recipes, not real chemical procedures.",
    "air_separation_unit": "Two by two and six tall: a cold box and its distillation column. It needs no input: it "
                           "liquefies air and splits it, 8 mB of nitrogen a tick out of the top row, 2 mB of oxygen "
                           "out of the bottom row and a little argon (1 mB every 2 ticks) out of the middle, at 64 "
                           "JE/t. Pipe the gases to the synthesis converter, the steel foundry, the arc furnace or "
                           "a gas holder; it stops while any tank is full.",
    "synthesis_converter": "Three wide, four tall and two deep: a high-pressure catalytic converter. Haber-Bosch: 300 mB "
                           "of hydrogen and 100 mB of nitrogen make 200 mB of ammonia. Ostwald: 100 mB of ammonia, 200 "
                           "mB of oxygen and 100 mB of water make 200 mB of nitric acid. Each takes 2 seconds at 128 "
                           "JE/t.",
    "rocket_workshop": "Like the Assembly Table, takes up to three ingredients in any input slots. Makes solid "
                       "propellant from ammonium perchlorate, aluminum and rubber; casings, nozzles and guidance "
                       "units; motors; and the rockets themselves.",
    "logic_controller": "Runs your factory by rules. Join sensors and relays to it with data cable, then right-click "
                        "it: each of its eight rules reads \"IF channel below or above N% THEN channel ON or OFF\". "
                        "Every second it averages each channel's sensors and works through the rules in order, a later "
                        "rule overriding an earlier one; a channel no rule switches this time keeps its state, so two "
                        "rules (off above 90%, on below 50%) leave a dead band. The strip along the bottom shows every "
                        "channel's reading.",
    "network_terminal": "A beige retro computer. Cable it into a power network and right-click it: it shows the "
                        "network's cables, the rate its slowest cable sets, how many devices it reaches and the "
                        "energy they hold. It uses no power.",
    "lithography_station": "Three wide, two tall and two deep: a cleanroom and an operator's desk with a monitor bank. "
                           "A silicon wafer, two copper wire and 100 mB of sulfuric acid make four microchips, every "
                           "10 seconds at 192 JE/t. Substitute 50 mB of nitric acid for eight microchips in the same time. "
                           "Pipe the acid into its tank.",
    "lithium_battery_bank": "Three wide, two tall, one deep: six lithium battery modules holding 32,000,000 JE, eight "
                            "capacitor banks. It charges from any side and gives power out of the sockets on its "
                            "front, 16,384 JE/t.",
    "flow_battery": "Three wide, three tall, two deep: a vanadium redox flow battery. It holds 1,000 JE for every mB "
                    "of vanadium electrolyte in its tank, so 64,000,000 JE with all 64 buckets in. Fill it by pipe or "
                    "bucket; the electrolyte stays in it (also when broken). It charges from any side and gives power "
                    "out of its front, 8,192 JE/t. Make the electrolyte in the chemical reactor from two asphalt "
                    "binder and a bucket of sulfuric acid.",
    "advanced_solar_panel": "A white pedestal carrying a 3x3 array of solar cells on the layer above it: 64 JE/t in full "
                            "sun (eight solar panels), half in rain, none at night. The cells need open sky. Cables meet "
                            "the pedestal's foot.",
    "advanced_engine": "Two blocks long, four cylinders. Burns gasoline (448 KE a mB) or diesel (320) piped into its "
                       "8-bucket tank and turns a shaft out of the back of its right-hand block at up to 1,024 KE/t, "
                       "burning only for what the line takes. Through a magnet dynamo it is the best use of either fuel. "
                       "Put a turbocharger in its slot and pipe water into its second tank: up to 1,536 KE/t, 10% more "
                       "from each mB of fuel, using 2 mB of water a tick.",
    "fuel_cell": "One block. Combines hydrogen with the air: 128 JE/t, burning a millibucket of hydrogen a tick (128,000 "
                 "JE a bucket). Pipe hydrogen from the electrolytic cell into it. Its screen lights while it runs.",
    "diesel_engine": "Two wide, two tall and three long. Burns diesel (256 KE a mB) or heavy fuel oil (128) piped into "
                     "its 8-bucket tank and turns a shaft out of the back of its upper right back block: up to "
                     "512 KE/t, twice the large steam engine. It burns only for the rotation the line takes.",
    "polymerization_reactor": "Two by two and three blocks tall. Polymerizes refinery gas or naphtha into plastic: a "
                              "bucket of either gives four plastic pellets, every 5 seconds. The metal press flattens each pellet "
                              "into a plastic sheet.",
    "hydrotreater": "Two by two and three tall, its catalyst built in. Pipe diesel into its first tank and hydrogen "
                    "into its second: 1,000 mB of diesel and 100 mB of hydrogen become 1,000 mB of premium diesel (base) "
                    "and 100 mB of hydrogen sulfide (top), every 6 seconds. Or blend 900 mB of gasoline with 100 mB "
                    "of bioethanol into a bucket of premium gasoline. 128 JE/t.",
    "heat_recovery_unit": "One block, two tall. Put it against a running diesel generator or gas turbine: it boils "
                          "water in their exhaust and makes 30% of their power again (77 or 154 JE/t). It needs water "
                          "(1 mB per 64 JE, piped in or from a water source right below it) and lubricant (1 mB every "
                          "2 seconds). Two units on one generator share its heat.",
    "gas_turbine": "Four wide, two tall and two deep. Burns gasoline or refinery gas from its 16-bucket tank: 512 JE/t, "
                   "384,000 JE a bucket of gasoline or 192,000 JE a bucket of gas. Its second tank takes lubricant "
                   "from the distillation tower: 1 mB every second of running, and it stops when it runs dry.",
    "deposit_drill": "Three blocks square and two tall. Build it on a surface deposit (coal, iron, copper or tin, on "
                     "stony hills): every 15 seconds it takes one coal or raw ore from each kind of deposit under it "
                     "or one block round it, down to 3 blocks deep, using 16 JE/t. It pushes what it mines out of every side "
                     "into a chest, item pipe, conveyor or machine beside it. Each deposit block holds 1,000 and then "
                     "turns to its host rock; right-click one to see how much is left. Picks only break deposits, for nothing. "
                     "The same four resources also form underground seams, lenses and veins. A basic rig built down "
                     "at the seam works normally. Craft a Deep-Drilling Assembly from four steel plates, three steel gears, "
                     "a basic circuit and a steel pickaxe, then use it on the rig to add a taller mast. It bores a 9x9 "
                     "column up to 128 blocks below the base, one layer per powered second at 32 JE/t, and works each "
                     "depth until exhausted. Extraction remains one item per family every 15 seconds; speed and "
                     "efficiency cards apply. Power loss and full outputs preserve progress. Right-click the mast "
                     "for depth or open the rig for live progress. Stone and deepslate deposits share the same rate. "
                     "The Prospector shows separate bulk-deposit readings. High mountain rigs may need a lower platform.",
    "ore_drill": "Two blocks tall. Mines the ore blocks in a 9x9 column below it, one layer at a time down to the bottom "
                 "of the world, one ore every 2 seconds. Each hole is refilled with stone or deepslate. The ores come "
                 "out whole, ready for ore processing.",
    "cobblestone_generator": "Makes one cobblestone a second while water and lava touch it, on any sides. Neither "
                             "is used up. Speed upgrades make it faster.",
    "tree_farm": "Grows a sapling into six logs in 20 seconds and gives the sapling back, sometimes with an apple, "
                 "cocoa beans or other extras. Feed the sapling back in with eject and a pipe for endless wood.",
    "water_wheel": "Two blocks tall. The wheel on its right side turns in flowing water: 8 JE/t for each of its two "
                   "blocks with flowing water beside it, 12 if the water is falling. Still water does not turn it.",
    "iron_shaft": "Carries rotation (KE, kinetic energy) along its length, placed like a log. Machines at the end of a "
                  "shaft line run straight off it: 1 KE counts as 1 JE, with no cables.",
    "brass_gearbox": "Passes rotation out of all six sides, to branch a shaft line or turn a corner. Power is shared "
                     "evenly between everything on the line.",
    "hand_crank": "Place it against a shaft, gearbox or machine and right-click: each crank turns it for 5 seconds "
                  "(up to 20) at 16 KE/t. Cranking makes you a little hungry.",
    "steam_engine": "Burns coal, charcoal, coke or bitumen and boils water to turn its flywheel: 64 KE/t out of its "
                    "back. Right-click with fuel or a water bucket, or feed it with hoppers, pipes and pumps; a water "
                    "source below refills it. It burns only while something takes the power.",
    "large_steam_engine": "Two by two by two. Four times the small steam engine: 256 KE/t out of a shaft at the back of "
                          "its upper right block, using 40 mB of water per tick and fuel four times as fast. It has a "
                          "screen like the steam generator's, and a water source under it refills it.",
    "belt_pulley": "A shaft with a grooved wheel. Use a Drive Belt on two pulleys with the same axis (level with each "
                   "other along it, up to 16 blocks apart) and the second turns with the first: power jumps gaps and "
                   "walls.",
    "belt": "Links two belt pulleys: use it on one, then on the other. Breaking a pulley drops the belt.",
    "electric_motor": "Turns JE from cables back into rotation at 75%, up to 96 KE/t out of its shaft, which points "
                      "the way you looked when placing it. Motor and dynamo together always lose power.",
    "magnet_dynamo": "A dynamo wound round rare-earth magnets: 512 KE/t into JE at 95%, against the copper "
                     "dynamo's 128 at 75%. It pushes the JE into cables on every side.",
    "solar_tracker": "A solar panel on a motorised mount that follows the sun from east to west: 20 JE/t all day in "
                     "full sun (two and a half solar panels), half in rain, none at night. Cables take power from "
                     "any side.",
    "heliostat": "A mirror on a post that follows the sun to keep its light on a solar receiver above it. It does "
                 "nothing on its own.",
    "solar_receiver": "Put it on a tower over a field of heliostats: it counts those under open sky within 8 blocks "
                      "across and 16 below, and makes 12 JE/t for each (up to 48, 576 JE/t) in daylight, boiling a "
                      "mB of water for every 32 JE. Pipe water into it; cables take power from any side. Right-click "
                      "it to read its field.",
    "flywheel": "Stores rotation: a steel wheel that holds up to 2,000,000 KE. Shafts into any face but its front spin it "
                "up, 2,048 KE/t at most; its front shaft drives what it faces from the store at up to 2,048 KE/t. "
                "Friction takes a ten-thousandth of what it holds each tick, so it runs down when left alone. "
                "Right-click it to read how much it holds.",
    "magnet_motor": "An electric motor with rare-earth magnets: takes 1,024 JE/t and turns it into up to 384 KE/t at "
                    "95%. Paired with a magnet dynamo it still loses a tenth every round.",
    "dynamo": "Turns rotation reaching any face into JE at 75% and pushes it into cables on every side: the bridge "
              "from a shaft line to the electric network.",
    "auto_crafter": "Crafts the crafting recipe laid out in its 3x3 grid. Set the pattern by hand; each grid slot "
                    "keeps its last item as the pattern, so it crafts while every filled slot holds two or more. Pipes "
                    "and hoppers top up slots that already hold that item. Empty buckets and bottles go to the slot "
                    "above the output.",
    "engineers_handbook": "This book. Craft it from a book and a copper ingot.",
}

TAG_ITEMS = {"#c:silicon": "jugcraft:silicon", "#minecraft:planks": "minecraft:oak_planks", "#minecraft:logs": "minecraft:oak_log",
             "#minecraft:bamboo_blocks": "minecraft:bamboo_block", "#c:coal_coke": "jugcraft:coke", "#minecraft:coals": "minecraft:coal"}


def item_for(ref):
    """An item that stands for a recipe reference (tags show one of their items)."""
    if isinstance(ref, list):
        return item_for(ref[0])
    if not ref.startswith("#"):
        return ref
    if ref in TAG_ITEMS:
        return TAG_ITEMS[ref]
    ns, path = ref[1:].split(":")
    if ns == "minecraft" and (path.endswith("_logs") or path.endswith("_stems")):
        return f"minecraft:{path[:-1]}"
    form, _, metal = path.partition("/")
    if form == "ingots":
        return ingot_id(metal)
    if form == "ores":
        return ore_ids(metal)[0]
    if form == "raw_materials":
        return f"minecraft:raw_{metal}" if metal in ("copper", "iron", "gold") else f"{MOD}:raw_{metal}"
    if form in ("plates", "gears", "wires", "dusts"):
        return f"{MOD}:{metal}_{form[:-1]}"
    if form == "nuggets":
        return f"minecraft:{metal}_nugget" if metal in ("copper", "iron", "gold") else f"{MOD}:{metal}_nugget"
    raise KeyError(ref)


def craft(result):
    pattern, key, count = CRAFTING[result]
    rows = [row.ljust(3) for row in pattern] + ["   "] * (3 - len(pattern))
    grid = [item_for(key[ch]) if ch != " " else None for row in rows for ch in row]
    return {"grid": grid, "result": f"{MOD}:{result}", "count": count}


def recipe_rows(machine, limit=4):
    rows = []
    for recipe in machine_recipes()[RECIPE_LISTS[machine]]:
        inputs = recipe.get("inputs") or [[recipe["input"], recipe.get("input_count", 1)]]
        if any(ref.split(":")[-1].startswith("deepslate_") for ref, _ in inputs):
            continue  # Same as the stone ore's row.
        row = {"in": [[item_for(ref), count] for ref, count in inputs], "out": [recipe["output"], recipe["count"]]}
        if recipe.get("byproducts"):
            row["extra"] = [[item, chance] for item, _, chance, _ in recipe["byproducts"]]
        if row not in rows:
            rows.append(row)
        if len(rows) == limit:
            break
    return rows


def power_line(block):
    stats = STATS.get(block)
    if not stats or not stats.get("capacity"):
        return "Needs no power."
    if "use_per_tick" in stats:
        return f"Uses {stats['use_per_tick']} JE/t while working. Holds {stats['capacity']:,} JE."
    if "generation_per_tick" in stats:
        return f"Makes up to {stats['generation_per_tick']} JE/t. Holds {stats['capacity']:,} JE."
    if "recovery_percent" in stats:
        return f"Makes {stats['recovery_percent']}% of a touching generator's output. Holds {stats['capacity']:,} JE."
    return f"Holds {stats['capacity']:,} JE; {stats['io_per_tick']} JE/t in and out."


def compact_grid(path):
    """Read the same recipe and concrete tag examples the route planner shows."""
    from encyclopedia_progression import load, recipe_file, representative
    data = load(recipe_file("jugcraft:" + path if path in ("blueprint_table", "free_runners", "scuba_mask", "scuba_tank")
                            else "jugcraft:juganism/" + path))
    # Fabric adds vanilla chests to this tag at runtime. The local tag alone
    # would suggest that the Replicator requires a Concordance Archwood Chest.
    def example(ref):
        return "minecraft:chest" if ref == "#c:chests" else representative(ref)

    if data["type"] == "minecraft:crafting_shapeless":
        grid = [example(ref) for ref in data["ingredients"]]
    else:
        grid = [example(data["key"][key]) if key != " " else None
                for row in data["pattern"] for key in row.ljust(3)]
    return {"grid": grid + [None] * (9 - len(grid)), "result": data["result"]["id"],
            "count": data["result"].get("count", 1)}


def process_column(*rows):
    """Clickable ingredients and machine links, in processing order."""
    return [{"item": f"{MOD}:{item}", "label": label, "hint": hint} for item, label, hint in rows]


def workshop_parts():
    """Shared by the Engineering Guide topics and the Handbook's JUGANISM chapter."""
    pages = [
        {"title": "Infused Alloy", "icon": f"{MOD}:infused_alloy", "products": [f"{MOD}:infused_alloy"],
         "text": ["Put one redstone dust in Feed and one copper ingot in Input. Each Infused Alloy uses 10 redstone units.",
                  "For two Advanced Circuits, make four alloys and two Basic Circuits. One Enriched Redstone covers all 80 units."],
         "column": process_column(("enrichment_chamber", "Enrich", "One redstone dust"),
                                  ("metallurgic_infuser", "Infuse", "4 copper, then 2 osmium"),
                                  ("advanced_circuit", "Craft", "2 Advanced Circuits"))},
        {"title": "Advanced Circuit", "icon": f"{MOD}:advanced_circuit",
         "text": ["Place a Basic Circuit between two Infused Alloys. A Purification Chamber needs two of these circuits plus four more alloys.",
                  "Short on copper? Put a Basic Circuit in the Infuser and supply 60 redstone units instead."],
         "craft": compact_grid("control_circuit/advanced")},
        {"title": "Reinforced Alloy", "icon": f"{MOD}:reinforced_alloy",
         "products": [f"{MOD}:reinforced_alloy", f"{MOD}:enriched_diamond"],
         "text": ["One Reinforced Alloy costs 20 diamond units. Enrich a single diamond for 80 units, enough to upgrade four Infused Alloys."],
         "column": process_column(("enrichment_chamber", "Enrich", "One whole diamond"),
                                  ("infused_alloy", "Input", "4 Infused Alloys"),
                                  ("metallurgic_infuser", "Feed", "1 Enriched Diamond"))},
        {"title": "Elite Circuit", "icon": f"{MOD}:elite_circuit",
         "text": ["Use two Reinforced Alloys per Advanced Circuit. Enrich one diamond to upgrade enough alloys for two Elite Circuits."],
         "craft": compact_grid("control_circuit/elite")},
        {"title": "Refined Obsidian Dust", "icon": f"{MOD}:refined_obsidian_dust",
         "products": [f"{MOD}:refined_obsidian_dust"],
         "text": ["One obsidian makes four dust. Infuse each with 10 diamond units. One Diamond Dust pays for one job, or use one Enriched Diamond for eight."],
         "column": process_column(("juganism_crusher", "Crush", "1 obsidian into 4 dust"),
                                  ("metallurgic_infuser", "Infuse", "Dust in Input, diamond units in Feed"),
                                  ("atomic_alloy", "Alloy", "Enrich the refined dust next"))},
        {"title": "Atomic Alloy", "icon": f"{MOD}:atomic_alloy",
         "products": [f"{MOD}:atomic_alloy", f"{MOD}:enriched_refined_obsidian"],
         "text": ["Each Atomic Alloy takes 40 refined obsidian units. Enrich one Refined Obsidian Dust for 80 units, then use it as Feed."],
         "column": process_column(("refined_obsidian_dust", "Start", "1 Refined Obsidian Dust"),
                                  ("enrichment_chamber", "Enrich", "Make the 80-unit feed"),
                                  ("reinforced_alloy", "Input", "2 Reinforced Alloys"),
                                  ("metallurgic_infuser", "Infuse", "Take 2 Atomic Alloys"))},
        {"title": "Ultimate Circuit", "icon": f"{MOD}:ultimate_circuit",
         "text": ["Set two Atomic Alloys around an Elite Circuit. One Enriched Refined Obsidian supplies the entire final alloy step."],
         "craft": compact_grid("control_circuit/ultimate")},
        {"title": "Dust for upgrades", "icon": f"{MOD}:osmium_dust",
         "products": [f"{MOD}:{metal}_dust" for metal in ("osmium", "gold", "iron", "tin")],
         "text": ["Use Osmium Dust for Speed, Gold Dust for Energy and Iron Dust for Chemical Upgrades. Keep the dust unsmelted.",
                  "Pick either machine below. Both also work for Tin Dust."],
         "column": process_column(("enrichment_chamber", "Enrich", "3 raw metal into 4 dust"),
                                  ("juganism_crusher", "Or crush", "1 ingot into 1 dust"))},
        {"title": "Tin and lead", "icon": f"{MOD}:tin_ingot",
         "products": [f"{MOD}:{metal}_{shape}" for metal in ("tin", "lead") for shape in ("ingot", "block")],
         "text": ["Mine tin from Y -32 to 96 and lead from Y -48 to 64 with a stone pickaxe or better. Smelt the raw metal for ingots.",
                  "A full grid of nine matching ingots makes one storage block."],
         "column": process_column(("tin_dust", "Tin", "Keep dust for bronze"),
                                  ("bronze_ingot", "Bronze", "Infuse copper with tin"))},
        {"title": "Steel and osmium blocks", "icon": f"{MOD}:steel_block",
         "products": [f"{MOD}:steel_block", f"{MOD}:osmium_block"],
         "text": ["Fill a crafting grid with nine matching ingots. For one Steel Block, run nine iron ingots through the Infuser twice. Smelt the resulting Steel Dust."],
         "column": process_column(("steel_ingot", "Steel", "Make nine ingots"),
                                  ("osmium_ingot", "Osmium", "Smelt nine raw osmium"))},
        {"title": "Fluorite", "icon": f"{MOD}:fluorite",
         "products": [f"{MOD}:fluorite", f"{MOD}:fluorite_dust"],
         "text": ["Look between Y -32 and 48 under permanently snowy inland biomes. Take an iron pickaxe or better. Mineral faces on stone outcrops can mark a pocket below.",
                  "Save crystals for your Chemical Crystallizer. Crush the rest for reactor pellets."],
         "column": process_column(("enrichment_chamber", "Enrich", "1 intact ore into 6 crystals"),
                                  ("juganism_crusher", "Crush", "1 crystal into 1 dust"))},
        {"title": "HDPE Sheet", "icon": f"{MOD}:hdpe_sheet", "products": [f"{MOD}:hdpe_sheet"],
         "text": ["One sheet takes three HDPE Pellets. For three pellets, set aside three Substrate, 150 mB of Liquid Ethene and 30 mB of oxygen."],
         "column": process_column(("substrate", "Start", "Get Substrate and Ethylene"),
                                  ("hdpe_pellets", "React", "Make three pellets"),
                                  ("enrichment_chamber", "Enrich", "Run all three together"))},
        {"title": "Dye Base", "icon": f"{MOD}:dye_base",
         "text": ["Mix two Sawdust and one clay ball in any order. Add one Dye Base and 256 mB of pigment to a Painting Machine to make a dye."],
         "craft": compact_grid("dye_base")},
        {"title": "Slick HDPE", "icon": f"{MOD}:gray_slick_hdpe_block",
         "text": ["Use four matching HDPE blocks and a slimeball. To save slime, run each HDPE block through an Enrichment Chamber."],
         "craft": compact_grid("additions/plastic/slick/gray")},
        {"title": "Antimatter Pellet", "icon": f"{MOD}:antimatter_pellet",
         "products": [f"{MOD}:antimatter_pellet"],
         "text": ["Send Polonium gas to a powered SPS. Pull 1,000 mB of antimatter from the output port into a Chemical Crystallizer. One batch gives one pellet."],
         "column": process_column(("solar_neutron_activator", "Gas", "Make Polonium"),
                                  ("sps_port", "SPS", "Set an output port"),
                                  ("chemical_crystallizer", "Finish", "Collect the pellet"))},
        {"title": "Liquid Hydrogen", "icon": f"{MOD}:liquid_hydrogen_bucket",
         "products": [f"{MOD}:liquid_hydrogen_bucket"],
         "text": ["For Frost Walker, condense 2,000 mB of hydrogen into liquid and fill two buckets."],
         "column": process_column(("juganism_electrolytic_separator", "Split", "Separate water"),
                                  ("rotary_condensentrator", "Cool", "Condense gas from the left"),
                                  ("basic_mechanical_pipe", "Pipe", "Take liquid from the right"),
                                  ("basic_fluid_tank", "Collect", "Use empty buckets on the tank"))},
        {"title": "Superheating Element", "icon": f"{MOD}:superheating_element",
         "text": ["Place this inside the boiler below a Pressure Disperser. Reserve four copper ingots for every element."],
         "craft": compact_grid("superheating_element")},
        {"title": "Ore Refinery Casing", "icon": f"{MOD}:ore_refinery_casing",
         "text": ["Arrange four Steel Casings around one Atomic Alloy. Keep a batch aside for the ports."],
         "craft": compact_grid("ore_refinery_casing")},
        {"title": "Faster lines", "icon": f"{MOD}:ultimate_logistical_transporter",
         "products": [f"{MOD}:{tier}_{kind}" for tier in ("advanced", "elite", "ultimate")
                      for kind in ("logistical_transporter", "mechanical_pipe", "pressurized_tube", "universal_cable")],
         "text": ["Surround one alloy with eight matching transporters, pipes, tubes or cables. Take eight upgraded pieces. A mixed cable line runs at the lowest tier."],
         "column": process_column(("infused_alloy", "Advanced", "8 Basic + 1 Infused"),
                                  ("reinforced_alloy", "Elite", "8 Advanced + 1 Reinforced"),
                                  ("atomic_alloy", "Ultimate", "8 Elite + 1 Atomic"))},
        {"title": "Larger tanks", "icon": f"{MOD}:ultimate_chemical_tank",
         "products": [f"{MOD}:{tier}_{kind}" for tier in ("advanced", "elite", "ultimate")
                      for kind in ("fluid_tank", "chemical_tank", "mid_chemical_tank", "max_chemical_tank")],
         "text": ["Place the Basic tank you need. Keep its size and type as you upgrade it. Start with a Max Chemical Tank for an Ultimate Max Chemical Tank.",
                  "Apply these installers to the tank in order. Each one increases capacity and preserves the contents."],
         "column": process_column(("advanced_tier_installer", "Advanced", "Use on Basic"),
                                  ("elite_tier_installer", "Elite", "Use on Advanced"),
                                  ("ultimate_tier_installer", "Ultimate", "Use on Elite"))},
        {"title": "Pressing Factories", "icon": f"{MOD}:elite_pressing_factory",
         "products": [f"{MOD}:{tier}_pressing_factory" for tier in ("basic", "advanced", "elite")],
         "text": ["Use a Basic Tier Installer on a placed Presser for three lanes. Work through the installers below for seven. Keep the Elite Factory for the nine-lane recipe."],
         "column": process_column(("presser", "Place", "One Presser"),
                                  ("basic_tier_installer", "Basic", "3 lanes"),
                                  ("advanced_tier_installer", "Advanced", "5 lanes"),
                                  ("elite_tier_installer", "Elite", "7 lanes"))},
        {"title": "Fiberglass Bow Limb", "icon": f"{MOD}:bow_limb",
         "text": ["Repeat this grid three times. All three limbs go in the bottom row of the Meka-Bow."],
         "craft": compact_grid("weapons/bow_limb")},
        {"title": "Bow Riser", "icon": f"{MOD}:bow_riser",
         "text": ["Use Refined Obsidian Ingots from the Osmium Compressor. Fit the riser between the two Plutonium Pellets."],
         "craft": compact_grid("weapons/bow_riser")},
        {"title": "Katana Blade", "icon": f"{MOD}:katana_blade",
         "text": ["The blade uses two Atomic Alloys. Save another pair for the Ultimate Circuit in the Meka-Tana."],
         "craft": compact_grid("weapons/katana_blade")},
        {"title": "Fiber Optic Glass", "icon": f"{MOD}:fiber_optic_glass",
         "text": ["Make two for a Meka-Gun. Budget twelve HDPE Sheets, four glass panes and two Refined Glowstone Ingots."],
         "craft": compact_grid("weapons/fiber_optic_glass")},
    ]
    for metal, machine, requirement in (("Polonium", "solar_neutron_activator", "Clear sky by day"),
                                        ("Plutonium", "isotopic_centrifuge", "Supply JE")):
        pellet = f"{MOD}:{metal.lower()}_pellet"
        pages.append({"title": f"{metal} Pellet", "icon": pellet, "products": [pellet], "text": [
            f"Process 10,000 mB of Nuclear Waste into 1,000 mB of {metal}. React it with one Fluorite Dust and 1,000 mB of water.",
            "One batch yields a pellet and 1,000 mB of Spent Nuclear Waste. Connect a barrel before starting."],
            "column": process_column((machine, "Gas", requirement),
                                     ("fluorite_dust", "Dust", "Crush one fluorite"),
                                     ("pressurized_reaction_chamber", "React", "Collect one pellet"),
                                     ("radioactive_waste_barrel", "Store", "Take spent waste"))})
    for tier, previous, capacity, lanes in (("Advanced", "Basic", 16, 5), ("Elite", "Advanced", 64, 7),
                                             ("Ultimate", "Elite", 256, 9)):
        def tier_page(title, path, *text):
            grid = compact_grid(f"{path}/{tier.lower()}")
            pages.append({"title": f"{tier} {title}", "icon": grid["result"], "craft": grid, "text": list(text)})

        tier_page("Energy Cube", "energy_cube",
            f"Stores {capacity} million JE and transfers up to {capacity * 1_000:,} JE/t. Crafting keeps the charge in the previous cube and both tablets.",
            "Use an empty hand to open the panel. Sneak-use the face that should send power out.")
        tier_page("Tier Installer", "tier_installer",
            f"Use on a placed {previous} Factory for {lanes} lanes. The machine keeps its inventory and progress.",
            f"Also works on a {previous} Energy Cube, Bin or Tank.")
        tier_page("Induction Cell", "induction/cell",
            f"Combine four {previous} Cells with a {tier} Energy Cube. Put Energy Tablets in the corners to carry the combined charge into the new Cell.")
        tier_page("Induction Provider", "induction/provider",
            f"Put four {previous} Providers around an empty {tier} Energy Cube. Use four {tier} Circuits for the corners. Drain the cube before crafting.")
    return pages


def milestone_pages():
    """The advancement quest line (tools/advancements.py), in order, a few steps to a page."""
    from advancements import TREE
    steps = [(title, description, items if isinstance(items, str) else items[0])
             for _, (_, items, title, description, _) in TREE.items()]
    pages = []
    for start in range(0, len(steps), 5):
        chunk = steps[start:start + 5]
        pages.append({"title": "Milestones" if start == 0 else f"Milestones ({start // 5 + 1})",
                      "icon": f"{MOD}:{chunk[0][2]}",
                      "text": (["Your advancements (key L) track these steps."] if start == 0 else [])
                      + [f"{title}: {description}." for title, description, _ in chunk]})
    return pages


def block_page(block, display):
    page = {"title": display, "icon": f"{MOD}:{block}", "text": [ABOUT[block]]}
    replacements = {
        "coal_generator": "Build a Heat Generator. See Your First Power in Getting Started.",
        "electric_furnace": "Build an Energized Smelter. See Getting Started.",
        "crusher": "See JUGANISM Crusher in Getting Started for ore, or Pulverizer in Processing for dusts.",
        "circuit_assembler": "Start with Your First Circuit in Getting Started. For batch recipes see Assembly Table in JUGANISM.",
    }
    if block in replacements:
        page["text"].insert(0, "Retired. Existing machines still work. " + replacements[block])
    if block in MACHINES:
        page["text"].append(power_line(block))
    if block in CRAFTING:
        page["craft"] = craft(block)
    if block in RECIPE_LISTS:
        page["recipes"] = recipe_rows(block)
    return page


def machine_page(block):
    return block_page(block, MACHINES[block]["display"])


def form_page(form):
    """Keep operating instructions for retired machines without advertising a crafting grid."""
    import industrial_forms
    import machine_consolidation, juganism
    info = industrial_forms.FORMS[form]
    page = {"title": info["display"], "icon": f"{MOD}:{form}", "text": list(industrial_forms.HANDBOOK[form])}
    if form not in machine_consolidation.LEGACY and form not in juganism.REPLACED_FORMS:
        pattern, key = info["recipe"]
        grid = [item_for(key[ch]) if ch != " " else None for row in pattern for ch in row.ljust(3)]
        page["craft"] = {"grid": grid, "result": page["icon"], "count": 1}
    return page


def arms_pages():
    """Batch 42: the arms, three pages: swords, maces and hammers, polearms. Batch 45 (Arms II): two more."""
    import arms
    import gear

    def grid(kind):
        key = {"#": item_for(gear.GEAR_TIERS["steel"]["ingot"]), **{ch: item_for(ref) for ch, ref in arms.KEYS.items()}}
        return [key.get(ch) for row in arms.info(kind)["pattern"] for ch in row.ljust(3)]

    def craft(kind):
        return {"grid": grid(kind), "result": f"{MOD}:steel_{kind}", "count": 1}
    k = arms.KINDS
    return [
        {"title": "Arms: Swords", "icon": f"{MOD}:steel_longsword", "text": [
            "Bronze and steel make arms beyond the sword, each with its own way of fighting. All sweep like swords.",
            f"Longsword: a longer reach ({k['longsword']['reach'][1]} blocks). Hold use to parry: it blocks "
            f"{round(k['longsword']['parry'] * 100)}% of a blow from in front, as a shield does all of it.",
            f"Greatsword: two-handed, slow and heavy, with a {k['greatsword']['reach'][1]}-block reach; a hit stops a "
            f"shield blocking for {k['greatsword']['disable']:g} seconds.",
            f"Rapier: quick thrusts, two a second; its parry blocks {round(k['rapier']['parry'] * 100)}%."],
         "craft": craft("longsword")},
        {"title": "Arms: Maces and Hammers", "icon": f"{MOD}:steel_war_hammer", "text": [
            f"Flanged mace: a hit stops a shield blocking for {k['flanged_mace']['disable']:g} seconds.",
            f"War hammer: the heaviest blow of all, knocking foes back; a hit stops a shield blocking for "
            f"{k['war_hammer']['disable']:g} seconds, as an axe's does.",
            "Both take Sharpness, Smite, Bane of Arthropods, Knockback, Looting and Fire Aspect."],
         "craft": craft("war_hammer")},
        {"title": "Arms: Polearms", "icon": f"{MOD}:steel_halberd", "text": [
            f"Glaive: a blade on a pole that sweeps at {k['glaive']['reach'][1]} blocks.",
            f"Halberd: thrusts through every foe in line out to {k['halberd']['reach'][1]} blocks (not closer than "
            f"{k['halberd']['reach'][0]:g}); a hit stops a shield blocking for {k['halberd']['disable']:g} seconds.",
            "Spear: jab, or hold use to charge, as vanilla's spears do; faster on a horse or at a run.",
            f"Lance: a horseman's charge that hits harder and unhorses riders at lower speeds, reaching "
            f"{arms.LANCE_REACH[1]} blocks."],
         "craft": craft("halberd")},
        # Arms II (batch 45).
        {"title": "Arms: Blades of Skill", "icon": f"{MOD}:steel_dagger", "text": [
            f"Dagger: quick stabs at a {k['dagger']['reach'][1]}-block reach; a blow from behind deals "
            f"{round(arms.BACKSTAB * 100)}% more.",
            f"Sabre: quick sweeping cuts, and {arms.SADDLE:g} more damage from the saddle.",
            f"Estoc: thrusts through mail, {arms.ARMOR_PIERCE:g} more damage for each point of the foe's armor (at most "
            f"{arms.ARMOR_PIERCE_MAX:g}).",
            f"Quarterstaff: two-handed, knocks foes back; hold use to parry {round(k['quarterstaff']['parry'] * 100)}% of a "
            "blow from in front."],
         "craft": craft("dagger")},
        {"title": "Arms: Heavy and Long", "icon": f"{MOD}:steel_battle_axe", "text": [
            f"Battle axe: two-handed; chops wood like an axe and stops a shield blocking for "
            f"{k['battle_axe']['disable']:g} seconds.",
            f"Flail: a hit dazes the foe, slowing it for {arms.DAZE[0] // 20} seconds.",
            f"Scythe: wide sweeps at {k['scythe']['reach'][1]:g} blocks. Use it on a ripe crop to reap every ripe crop "
            "around it, 3 by 3, and replant them.",
            f"Pike: the longest reach, {k['pike']['reach'][1]:g} blocks, but nothing nearer than {k['pike']['reach'][0]:g}; "
            f"{round(arms.RIDERS * 100)}% more damage to riders and their mounts."],
         "craft": craft("scythe")},
        # Arms III (batch 46).
        {"title": "Arms: Two Hands", "icon": f"{MOD}:steel_greatsword", "text": [
            "Greatswords, war hammers, glaives, battle axes, scythes, quarterstaves, pikes and the two-handers swing "
            "with both hands: a click starts the swing, and the blow lands as it comes round, on every foe in its arc.",
            f"You slow to {round((1 - arms.TWO_HANDED_SLOW) * 100)}% of your speed while the swing is in the air. A click "
            "near its end follows straight on.",
            f"The last swing of each combo is the finishing blow, {round((arms.FINISHER - 1) * 100)}% stronger.",
            "There is no hand left for a shield: with one in the off hand, a two-handed arm will not swing."],
         "craft": craft("zweihander")},
        {"title": "Arms: The Two-Handers", "icon": f"{MOD}:steel_maul", "text": [
            f"Zweihander: the widest cleave, up to {arms.TWO_HANDED['zweihander']['targets']} foes; hold use to guard "
            f"against {round(k['zweihander']['parry'] * 100)}% of a blow from in front.",
            f"Maul: the heaviest blow; its finishing blow shakes the ground, striking foes within {arms.QUAKE_RADIUS:g} "
            "blocks and slowing them.",
            f"Executioner's sword: {round(arms.EXECUTE * 100)}% more damage to a foe at or below "
            f"{round(arms.EXECUTE_HEALTH * 100)}% of its health.",
            "Bill: a hooked polearm that pulls the foes it strikes towards you and drags riders from the saddle."],
         "craft": craft("maul")},
        # Arms IV (batch 47).
        {"title": "Arms: Masterworks", "icon": f"{MOD}:steel_labrys", "text": [
            "Two-handed, set with a garnet (bronze) or a lit phosphor stone (steel):",
            f"Labrys: a double-bitted axe whose finishing blow whirls right round, striking up to {arms.WHIRL_TARGETS} foes "
            "about you.",
            f"Battleblade: a saw-backed cleaver; each hit wears every piece of the foe's armor by {arms.SUNDER} more.",
            f"War fork: a barbed fork set against a charge: {round(arms.BRACE * 100)}% more damage to a foe coming at you."],
         "craft": craft("labrys")},
        {"title": "Arms: Kama and War Pick", "icon": f"{MOD}:steel_war_pick", "text": [
            "Kama: quick hooking cuts. Use it on grass, ferns, vines or leaves to cut all of them about it, 3 by 3 by 3, "
            "dropping what they drop.",
            "War pick: a beaked pick that fights and mines stone and ore as its metal's pickaxe does."],
         "craft": craft("war_pick")},
        # Arms V (batch 48): weapon arts.
        {"title": "Arms: Weapon Arts", "icon": f"{MOD}:steel_moonblade", "text": [
            "Six arms each have a weapon art: a special move of their own, used with the use key. Each plays its own "
            "move and strikes in its own way; then the arm needs a few seconds before its art is ready again (shown "
            "on the hotbar). Plain blows are not held back.",
            "An art's hits are the arm's own damage times a share, with its enchantments, and land in full even in "
            "quick succession. While busy with one you cannot swing.",
            "Against one foe an art does no better than plain blows: it pays against many, or to get somewhere."],
         "craft": craft("moonblade")},
        {"title": "Arms: Twinblade, Nodachi, Earthbreaker", "icon": f"{MOD}:steel_earthbreaker", "text": [
            "Two-handed, all three.",
            f"Twinblade, Cyclone: {arms.CYCLONE_HITS} spins, each cutting every foe within {arms.CYCLONE_RADIUS:g} blocks "
            "all round and drawing them in.",
            f"Nodachi, Iaido: a dash of about {arms.IAIDO_SPEED * arms.IAIDO_DASH:g} blocks; every foe you pass is cut a "
            "moment later, all at once.",
            f"Earthbreaker, Leap Slam: leap from the ground and slam where you land: hardest at the centre, and "
            f"{round(arms.LEAP_PER_BLOCK * 100)}% more for each block you came down below your take-off."],
         "craft": craft("earthbreaker")},
        {"title": "Arms: Katar, Moonblade, Kusarigama", "icon": f"{MOD}:steel_kusarigama", "text": [
            f"Katar, Flurry: {arms.FLURRY_JABS} quick jabs at the foe ahead, then a driving finish.",
            f"Moonblade (two-handed), Crescent: a wave that runs ahead about {arms.CRESCENT_SPEED * arms.CRESCENT_TICKS:g} "
            "blocks, through every foe in its way, weakening as it goes, until a wall stops it.",
            f"Kusarigama, Chain Lash: the chain catches the first foe in line up to {arms.LASH_RANGE:g} blocks off, hauls "
            "it in and the sickle reaps it as it comes."],
         "craft": craft("kusarigama")},
        # Arms VI (batch 55).
        {"title": "Arms: Katana and Brazier Mace", "icon": f"{MOD}:steel_katana", "text": [
            f"Katana, Seven Cuts: {arms.CUTS_COUNT} cuts in a breath, each across every foe ahead (up to "
            f"{arms.CUTS_TARGETS}), leaving arcs in the air: crimson from bronze, pale gold from steel.",
            f"Brazier mace: a burning brazier on a haft. A hit sets the foe alight for {arms.IGNITE_SECONDS} seconds; use "
            "it on a campfire, a candle or the ground to light it, as flint and steel does. Coal in its recipe."],
         "craft": craft("brazier_mace")},
        {"title": "Arms: Longbow and Arbalest", "icon": f"{MOD}:steel_longbow", "text": [
            f"Longbow: slower to draw than a bow ({arms.RANGED[('longbow', 'steel')]['draw'] / 20:g} s for a full draw), "
            "but its arrows fly faster and flatter, and hit harder for it.",
            "Arbalest: a crossbow with a metal prod, loaded as a crossbow is; its bolts fly faster and hit harder.",
            "Shot for shot they beat a bow and crossbow, but not a second for a second. Both take their vanilla "
            "counterparts' enchantments and shoot ordinary arrows and (the arbalest) fireworks."],
         "craft": craft("longbow")},
        {"title": "Arms: Shields", "icon": f"{MOD}:steel_tower_shield", "text": [
            "Heater shield: a light shield of planks and metal, quicker to raise than a shield.",
            f"Tower shield: a great board that covers {arms.SHIELDS[('tower_shield', 'steel')]['angle']:g} degrees either "
            "side of ahead (a shield: 90), wears less for each blow it stops and braces you against being knocked back, "
            f"but is slower to raise and slows you by {round(arms.SHIELDS[('tower_shield', 'steel')]['weight'] * 100)}% "
            "while held.",
            "Hold use to block with either, as with a shield. An axe's blow still knocks them down for a while."],
         "craft": craft("tower_shield")},
        # Arms VIII (batch 59).
        {"title": "Arms: Thrown Arms", "icon": f"{MOD}:steel_javelin", "text": [
            "A javelin, francisca, chakram or harpoon fights in the hand like any arm. Hold use to wind it back and let go "
            f"to throw it, as a trident is thrown; a steel javelin's throw hits for {arms.THROWN[('javelin', 'steel')]['damage']:g}, "
            "more with Sharpness and the like. It comes down where it struck, as itself, to be picked up again.",
            "Javelin: flies far and straight. Francisca: tumbles end over end and knocks a raised shield down for "
            f"{arms.FRANCISCA_DISABLE:g} seconds.",
            f"Chakram: flies flat, cuts every foe on its way out (up to {arms.CHAKRAM_RANGE:g} blocks) and back, and "
            "returns to your hand. Harpoon: keeps its speed underwater and hauls what it strikes towards you."],
         "craft": craft("javelin")},
    ] + variant_pages()


def variant_pages():
    """Arms VII (batch 56): the styles' patterns, the bosses' trophies and the armor sets' arms. A boss that is built
    names its lair (tools/arms_variants.py BOSSES), so the trophy page lists it among the foes met, the rest among those
    yet to be met."""
    import arms_variants as av
    import lairs
    rows, key = av.STYLES["gilded"]["pattern_recipe"]
    grid = [item_for(key[ch]) if ch in key else None for row in rows for ch in row.ljust(3)]
    styles = ", ".join(info["display"].lower() for info in av.STYLES.values())

    def trophies(boss, info):
        # "Vesperine, the Last Reaper, in the Hollow Acre: Vesper Scythe."
        name = info["display"][0].upper() + info["display"][1:]
        if "lair" in info:
            lair = lairs.LAIRS[info["lair"]]["display"]
            name += ", in " + ("the " + lair[4:] if lair.startswith("The ") else lair)
        return f"{name}: " + " and ".join(av.BY_ID[trophy][3] for trophy in av.trophies(boss)) + "."
    met = [trophies(boss, info) for boss, info in av.BOSSES.items() if "lair" in info]
    unmet = [trophies(boss, info) for boss, info in av.BOSSES.items() if "lair" not in info]
    trophy_text = ["Great foes carry arms of their own, with a boon."]
    if met:
        trophy_text += ["These are met in their lairs. Anyone who takes part in one's fall may win its trophy, and "
                        "always does the first time:"] + met
    if unmet:
        trophy_text += ["These are yet to be met in the world, and will each carry two:"] + unmet
    trophy_text += ["Trophies last twice as long as steel, and fight as their kinds do."]
    return [
        {"title": "Arms: Styles", "icon": f"{MOD}:gilded_longsword", "text": [
            f"Four styles restyle a steel arm at a smithing table: {styles}. Put the style's pattern, the steel arm and "
            "the style's material in; the arm keeps its enchantments and wear.",
            f"Gilded (a gold ingot): longsword, rapier, sabre, halberd. Takes enchantments as gold does.",
            f"Ironclad (a steel plate): zweihander, maul, war pick, battle axe. Painted, plated and bolted; lasts twice as long.",
            f"Bonecarved (a bone block): dagger, flail, glaive, labrys. {round(av.GRAVEBANE * 100)}% harder against the undead.",
            "Runebound (ectoplasm): nodachi, moonblade, staff, war hammer. Its runes glow, and a foe it strikes glows "
            f"for {av.MARK_TICKS // 20} seconds, seen through walls.",
            "Each fights as its kind does: the same swing, reach, trait and art."],
         "craft": {"grid": grid, "result": f"{MOD}:gilders_pattern", "count": 1}},
        {"title": "Arms: Trophies", "icon": f"{MOD}:glacier_maul", "text": trophy_text},
    ] + set_pages()


def set_pages():
    """The armor sets' arms and shields (tools/arms_variants.py SETS and SET_SHIELDS). None drops from a foe yet, so the
    page says so rather than where to win one."""
    import arms
    import arms_variants as av
    sets = [(info["display"], av.set_arms(armor_set) + av.set_shields(armor_set)) for armor_set, info in av.SETS.items()
            if av.set_arms(armor_set)]
    if not sets:
        return []

    def named(name):
        if name in av.SET_SHIELDS:
            info = av.SET_SHIELDS[name]
            return f"{info['display']} (a shield)"
        _kind, _line, boon, display = av.BY_ID[name]
        return f"{display} ({av.trait(av.BOONS[boon])[0]})" if boon else display
    shields = ", ".join(sorted({f"a {av.SET_SHIELD_METAL} {arms.SHIELD_KINDS[info['base']]['display'].lower()}"
                                for info in av.SET_SHIELDS.values()}))
    return [{"title": "Arms: Armor Sets", "icon": f"{MOD}:{sets[0][1][0]}", "text": [
        "Some armor sets have an arm of their own, made in the set's look, with a boon, and some a shield:",
        ] + [f"{display}: " + " and ".join(named(name) for name in names) + "." for display, names in sets] + [
        "How they are won is still to be settled; until then they are found only in creative. They last twice as long "
        f"as steel, and fight as their kinds do; a set's shield blocks as {shields} does."]}]


def thallite_gear_pages():
    """Thallite's tools and armor, and Earthbound armor with its Earthbinding Template (docs/features/thallite.md)."""
    import gear
    pickaxe = [item_for(gear.GEAR_TIERS["thallite"]["ingot"]) if ch == "#" else ("minecraft:stick" if ch == "S" else None)
               for row in gear.PATTERNS["pickaxe"] for ch in row.ljust(3)]
    style = gear.ARMOR_STYLES["earthbound_thallite"]
    rows, key = style["template_recipe"]
    template = [item_for(key[ch]) if ch in key else None for row in rows for ch in row.ljust(3)]
    return [
        {"title": "Thallite Gear", "icon": f"{MOD}:thallite_pickaxe", "text": [
            "Thallite makes swords, pickaxes, axes, shovels, hoes and armor, shaped like iron ones. They mine and "
            "protect as iron does, wear out a little sooner, and take enchantments best of all.",
            f"Regrowth: thallite gear you wear or hold mends while you stand on living soil (grass, dirt, moss, mud "
            f"or farmland): one use every {gear.REGROWTH_SECONDS} seconds, up to {gear.REGROWTH_CAP_PERCENT}% of "
            "full. It never brings back a broken piece, so mending and anvils still matter."],
         "craft": {"grid": pickaxe, "result": f"{MOD}:thallite_pickaxe", "count": 1}},
        {"title": "Earthbound Armor", "icon": f"{MOD}:earthbound_thallite_chestplate", "text": [
            "At a smithing table, an Earthbinding Template, a piece of thallite armor and a gold ingot bind the piece "
            "into Earthbound armor, trimmed in gold, for good. It keeps its enchantments and wear.",
            "Rooted: on natural ground (soil, stone, sand or gravel), each Earthbound piece takes 7.5% off knockback, "
            f"30% for a full set. With {gear.EARTHBOUND_FOR_STONE} or more worn, Regrowth works on stone, sand and "
            "gravel too."],
         "craft": {"grid": template, "result": f"{MOD}:{style['template']}", "count": style["template_count"]}},
    ]


def armor_style_pages():
    """Steampunk and Kaiser Armor (docs/features/steampunk-and-kaiser-armor.md): bronze and steel armor in another look,
    smithed with a pattern."""
    import gear

    def grid(style):
        rows, key = gear.ARMOR_STYLES[style]["template_recipe"]
        return [item_for(key[ch]) if ch in key else None for row in rows for ch in row.ljust(3)]
    steampunk, kaiser = gear.ARMOR_STYLES["steampunk"], gear.ARMOR_STYLES["kaiser"]
    return [
        {"title": "Steampunk and Kaiser Armor", "icon": f"{MOD}:kaiser_helmet", "text": [
            "Steampunk armor is a bronze engineer's rig: an aviator cap with teal-glassed goggles, a breastplate with a "
            "pressure gauge, a copper boiler on the back, and buckled boots. Kaiser armor is the parade dress of the "
            "Winged Cog: a black spiked helmet with a gold plate, a field-grey tunic under a steel cuirass, gilt "
            "epaulettes and black jackboots.",
            "At a smithing table, a Steampunk Pattern, a piece of bronze armor and a copper ingot make the Steampunk "
            f"piece. A Kaiser Pattern, a piece of steel armor and a gold ingot make the Kaiser piece. Each pattern "
            f"craft makes {steampunk['template_count']}, one for each piece of a set. The Kaiser Pattern needs an "
            "Imperial Crest, made from black lacquer plates.",
            "Same protection as the bronze or steel piece, in its own look: bronze and steel armor are knight's plate. "
            "Enchantments, wear, trims and plating carry over. The same pattern and an ingot of the metal turn it "
            "back."],
         "craft": {"grid": grid("steampunk"), "result": f"{MOD}:{steampunk['template']}",
                   "count": steampunk["template_count"]}},
        {"title": "Kaiser Pattern", "icon": f"{MOD}:{kaiser['template']}", "text": [
            "The Kaiser Pattern takes an Imperial Crest, the Winged Cog of the Kaiserworks blocks: three black lacquer "
            "plates, four gold nuggets, a gold ingot and a red dye make two crests.",
            "Black lacquer plates come from iron plates and black dye."],
         "craft": {"grid": grid("kaiser"), "result": f"{MOD}:{kaiser['template']}", "count": kaiser["template_count"]}},
    ]


def gear_pages():
    """Batch 25: bronze and steel tools and armor, and paxels; batch 27 gear; batch 28 exosuit."""
    import exosuit
    import grapple
    import field_chemistry as fc
    import construction as cn
    import gear
    grid = [item_for(gear.GEAR_TIERS["steel"]["ingot"]) if ch == "#" else ("minecraft:iron_ingot" if ch == "S" else None)
            for row in gear.PATTERNS["pickaxe"] for ch in row.ljust(3)]
    return [
        {"title": "Bronze and Steel Gear", "icon": f"{MOD}:steel_pickaxe", "text": [
            "Use sticks for bronze tools. Steel tools use iron ingots in place of sticks. Armor uses the usual patterns.",
            "Bronze tools get the same drops as iron and last a little longer. Bronze armor matches iron's and is "
            "slightly tougher: knight's plate in copper-bronze, riveted in brass, with a brass collar.",
            "Steel tools mine obsidian and ancient debris, and last over three times as long as iron. Steel armor sits "
            "between iron and diamond: knight's plate with a crested helm, layered pauldrons and a skirt of plates.",
            "Steampunk and Kaiser armor keep the stylized looks bronze and steel armor were first made in, as sets of "
            "their own."],
         "craft": {"grid": grid, "result": f"{MOD}:steel_pickaxe", "count": 1}},
    ] + armor_style_pages() + thallite_gear_pages() + arms_pages() + [
        {"title": "Paxels", "icon": f"{MOD}:steel_paxel", "text": [
            "A paxel is a pickaxe, an axe and a shovel in one tool: it mines stone, wood and dirt at full speed.",
            "Put an axe, pickaxe and shovel of one material across the top row. Place two sticks down the middle. "
            "For steel, use two iron ingots instead. Worn tools make a worn paxel.",
            "Use a smithing table to upgrade a diamond paxel to netherite. Right-click logs to strip them or grass to make paths."]},
        {"title": "Workshop Equipment", "icon": f"{MOD}:osmium_shield", "text": [
            "Lapis lazuli, osmium, refined glowstone and refined obsidian make tools, paxels, armor and shields. "
            "Lapis takes enchantments well. Osmium lasts longer. Refined glowstone mines fast. Refined obsidian gear survives fire.",
            "Plate a shield with six matching pieces. Bronze and steel work too. Combine the new shield with a banner to decorate it."],
         "craft": {"grid": [f"{MOD}:osmium_ingot", "minecraft:shield", f"{MOD}:osmium_ingot",
                            *([f"{MOD}:osmium_ingot"] * 3), None, f"{MOD}:osmium_ingot", None],
                   "result": f"{MOD}:osmium_shield", "count": 1}},
        {"title": "Scuba Gear", "icon": f"{MOD}:scuba_tank", "text": [
            "Wear the scuba mask and the scuba tank together to breathe under water.",
            f"The tank holds {gear.SCUBA_OXYGEN:,} mB of oxygen. Use it on anything holding oxygen to fill it: a gas "
            "holder, or the oxygen tank of an electrolytic cell or air separation unit.",
            f"Under water it keeps your air full for {gear.SCUBA_OXYGEN_PER_TICK} mB a tick: a full tank lasts "
            f"{gear.SCUBA_OXYGEN // gear.SCUBA_OXYGEN_PER_TICK // 20} seconds of breathing."]},
        {"title": "Free Runners", "icon": f"{MOD}:free_runners", "text": [
            "Step up a full block without jumping. Charge the boots at an Energy Cube to cushion falls.",
            "Every heart saved costs 100 JE. They protect like iron boots and are mended with rubber."]},
        {"title": "Power Katana and Power Bow", "icon": f"{MOD}:power_katana", "text": [
            "Two weapons that run on JE instead of wearing out. Charge them at a charging station; capacity modules fit "
            "both.",
            "The power katana hits harder and faster than a netherite sword, for 1,000 JE a hit. Empty, it hits for 1.",
            "The power bow fires arrows of energy for 500 JE a shot: no arrows needed, and they fly faster and hit "
            "harder. Empty, it is an ordinary bow that shoots your arrows."]},
        {"title": "Powered Exosuit", "icon": f"{MOD}:exosuit_helmet", "text": [
            "Four pieces of armor as strong as netherite that run on JE. Each piece holds "
            f"{exosuit.CAPACITY:,} JE and charges at a charging station; two capacity modules double storage each time.",
            "Helmet: night vision whenever it is dark. Chestplate: an energy shield that regrows up to four hearts of "
            "absorption, and a jetpack (hold jump in the air). Leggings: 30% more speed. Boots: no fall damage and a "
            "full-block step.",
            "Boots spend 100 JE per heart of fall damage actually prevented. Shield recovery costs 1,000 JE per point; thrust costs 20 JE/t. Legs spend only during boosted movement. A flat piece is plain armor."]},
        {"title": "Liveries", "icon": f"{MOD}:ronin_livery", "text": [
            "The exosuit comes in Vanguard gunmetal. A Ronin livery at a smithing table, with a piece and red dye, "
            "repaints it crimson and silver, with the Ronin's hat and skirt; the power katana becomes the crimson Ronin "
            "katana.",
            "A Vanguard livery with cyan dye paints it back. Repainting keeps the charge, modules and enchantments."]},
        {"title": "Pneumatic Grapple", "icon": f"{MOD}:pneumatic_grapple", "text": [
            f"A harpoon gun on compressed nitrogen. It holds {grapple.CAPACITY:,} mB; fill it by using it on the air "
            f"separation unit's nitrogen or a gas holder. Each shot uses {grapple.SHOT_COST} mB.",
            f"The hook flies up to {grapple.RANGE} blocks on its line. In a block, it reels you in fast with no fall "
            "damage and lets go with a hop at the end, so you can climb cliffs and cross gaps. In a mob, it drags the "
            "mob to you; bosses and golems are too heavy.",
            "Use it again to let go. You cannot hook other players."]},
        {"title": "Chemical Grenades", "icon": f"{MOD}:chlorine_grenade", "text": [
            "Thrown by hand or fired from the grenade launcher like the frag grenade. None of them breaks or burns a block.",
            f"Chlorine: a {fc.CHLORINE_RADIUS:g}-block cloud for {fc.CHLORINE_TICKS // 20} s that hurts whatever breathes "
            "inside, through armor (not fish or the undead). Steel plate and nugget with 500 mB of chlorine in the "
            "chemical reactor.",
            f"Smoke: a {fc.SMOKE_RADIUS:g}-block screen for {fc.SMOKE_TICKS // 20} s. Mobs lose sight of anyone inside; "
            "players inside without a mask can't see. Steel plate and sugar with ammonia in the reactor.",
            f"Thermite: a white-hot pool for {fc.THERMITE_TICKS // 20} s that burns whatever stands in it, through armor. "
            "Thermite is an aluminum ingot and two iron dust; fill grenades like frag grenades.",
            "Flashbang: blinds players who see it and staggers mobs (they lose their target, slowed and weakened). "
            "No damage."]},
        {"title": "Gas Mask", "icon": f"{MOD}:gas_mask", "text": [
            "Keeps out chlorine and smoke; its tinted lenses keep out a flashbang.",
            f"The filter wears a point a second in gas or smoke ({11 * fc.GAS_MASK_DURABILITY} s in all): repair it "
            "with charcoal on an anvil.",
            f"The scuba mask and tank also keep gas out while the tank has oxygen ({fc.SCUBA_GAS_OXYGEN} mB a second)."]},
        {"title": "Foam Sprayer", "icon": f"{MOD}:foam_sprayer", "text": [
            f"Aim at a block up to {cn.SPRAY_RANGE} blocks away: foam fills the open space in front of it, up to "
            f"{cn.SPRAY_BLOCKS} blocks at a time, through air, water, lava and plants. It never replaces a solid block or "
            "fills a space a mob stands in.",
            f"Bridge gaps, seal caves, stop a flood or a lava flow. Each canister holds {cn.CANISTER_FOAM} blocks of foam; "
            "make canisters in the chemical reactor from plastic pellets and an iron nugget in ammonia.",
            "Foam breaks in a moment and drops nothing. Use cement on it to set it into concrete."]},
        {"title": "Concrete", "icon": f"{MOD}:blastproof_concrete", "text": [
            "Cement mix: calcite (or a bone block), clay and sand; smelt it into cement.",
            "Four cement, four gravel and a water bucket make eight concrete, as hard as stone and tougher.",
            "Eight concrete round a rebar make eight blast-proof concrete: as blast-proof as obsidian, mined with a "
            "diamond or steel pickaxe. Both come as slabs and stairs."]},
        {"title": "Medicines", "icon": f"{MOD}:first_aid_kit", "text": [
            "Made in the chemical reactor. First aid kit: two cotton and a soap in bioethanol. Heals four hearts, "
            f"then a {fc.FIRST_AID_COOLDOWN} s wait.",
            "Antidote: two charcoal and a bottle in lye. Clears its listed vanilla harmful effects and keeps "
            "benefits (milk clears both). Activated Charcoal handles drug drawbacks.",
            "Stimulant: four cocoa beans and a bottle in bioethanol. Speed II and Haste II for 60 s, with "
            "Stimulant Appetite and shared caffeine-family dosing. See Pharmacology for all sustained medicines."]},
    ]


def biome_names(biomes):
    """'Lush Caves and the Glowcap Grotto' for a worldgen entry's biome ids (biome tags are left out)."""
    import biomes as bm
    names = []
    for biome in biomes:
        if biome.startswith("#"):
            continue
        namespace, path = biome.split(":")
        names.append(f"the {bm.BIOMES[path]['display']}" if namespace == MOD and path in bm.BIOMES
                     else " ".join(word.capitalize() for word in path.split("_")))
    return " and ".join(names) if len(names) < 3 else ", ".join(names[:-1]) + " and " + names[-1]


def ores_page():
    lines = []
    for metal, info in METALS.items():
        if info["mined"]:
            gen = info["gen"]
            line = f"{info['display']}: Y {gen['min_y']} to {gen['max_y']}, needs a {info['tool']} pickaxe."
            if "rich_gen" in info and info["rich_gen"].get("biomes"):
                line += f" Richer in {biome_names(info['rich_gen']['biomes'])}."
            lines.append(line)
    for mineral, info in MINERALS.items():
        gen = info["gen"]
        line = f"{info['ore_display']}: Y {gen['min_y']} to {gen['max_y']}."
        if mineral == "fluorite":
            line += (f" Large pockets below permanently snowy inland biomes; needs an {info['tool']} pickaxe. "
                     "Mineral faces in small stone outcrops can point to a pocket below. Seasonal snow, beaches, rivers and oceans do not qualify. "
                     "The prospector and ore drill work here; nine fluorite make a decorative storage block. "
                     "Crush fluorite into dust for Polonium and Plutonium Pellets.")
        elif mineral == "spodumene":
            line += (" Large pockets below Shield, Highland, Basin, Windswept Hills, Windswept Gravelly Hills, "
                     "Windswept Forest and Stony Peaks; most centers are near Y 24. Needs an iron pickaxe. "
                     "Look for pale-green mineral faces in small stone outcrops, or use the prospector and ore drill. "
                     "Crusher (JUGANISM) or Pulverizer gives two spodumene per ore. Nine make a storage block. "
                     "Fire spodumene in the Industrial Oven, then condition two activated spodumene with 500 mB sulfuric acid into two Lithium Carbonate. See Batteries and Power Management; existing lepidolite processing remains available.")
        elif mineral == "vanadium_iron":
            line += (" Vanadiferous magnetite: richest below Shield and Volcano, with smaller, rarer pockets below "
                     "Highland, Basin, Windswept Hills, Windswept Gravelly Hills, Windswept Forest and Stony Peaks. "
                     "Centers peak near Y -8. Small stone outcrops sometimes mark pockets, except in Volcano. "
                     "Needs an iron pickaxe; Fortune cannot increase the one raw feed per block. "
                     "Crush one raw feed or intact ore into one Vanadium-bearing Iron Concentrate (200 ticks at 16 JE/t), "
                     "then wash with 500 mB water into one Vanadium Oxide (200 ticks at 16 JE/t). "
                     "Two bricks and the oxide make a reusable Vanadium Contact Bed, without acid. "
                     "The prospector and ore drill work here; nine raw feeds compact into a storage block. "
                     "Deposits never replenish. Ordinary iron shortcuts require the legacy configuration option.")
        lines.append(line)
    from mineral_sands import SANDS
    from mineral_sand_processing import FIRST_STEPS
    for name, info in SANDS.items():
        lines.append(f"{info['display']}: shallow beds in {biome_names(info['biomes'])}. "
                     "Look for surface streaks, then shovel the buried bed or use the prospector and powered Ore Drill. "
                     "Each mineral-sand block is one finite feed unit; Fortune does not increase it. "
                     f"The Ore Drill leaves ordinary sand. First step: {FIRST_STEPS[name]}; see Mineral Sand Processing. "
                     "The Deposit Drill and generic ore-doubling recipes do not process it.")
    return {"title": "Ores", "icon": f"{MOD}:tin_ore",
            "text": ["Jugcraft ores appear in Overworld stone and deepslate. Regional exceptions are listed below:"] + lines}


# The path through the mod, stage by stage (the "Progression" chapter). Each stage: title, icon, what it is for, a
# plan in a few lines, and the steps in order, each an item and a short label. Shown as a chain of numbered steps.
PROGRESSION = [
    ("JUGANISM", "metallurgic_infuser", "Make your first circuit with just two machines.", [
        "Smelt three raw osmium. Spend one ingot on a Heat Generator and one on a Metallurgic Infuser. "
        "Place them side by side and burn one coal in the generator.",
        "Put two redstone dust in Feed and your last osmium ingot in Input. Take your Basic Circuit after ten seconds.",
        "Next, infuse iron twice with carbon and smelt the dust into steel. See Getting Started for the grids."], [
        ("raw_osmium", "Find osmium"), ("heat_generator", "Heat Generator"),
        ("metallurgic_infuser", "Metallurgic Infuser"), ("basic_circuit", "Basic Circuit"),
        ("steel_ingot", "Steel"), ("basic_universal_cable", "Cable"), ("enrichment_chamber", "Enrich redstone")]),
    ("Workshop", "basic_circuit", "Optional equipment for larger batches.", [
        "For bronze, mix three copper ingots with one tin ingot and smelt the blend. Add zinc for a Machine Casing.",
        "Use the workshop bench for plates and wire. For four Basic Circuits, put one Silicon, three Copper Wire "
        "and one Solder Ingot in a powered Assembly Table.",
        "Store power in a Battery Box. Wash one iron ore block in the Ore Washer, pulverize the three washed ores "
        "and smelt the dust for three ingots.",
        "Find surface deposits with the prospector and put a deposit drill on them."], [
        ("metal_press", "Metal press"), ("wire_drawer", "Wire drawer"), ("jimta_assembly_table", "Assembly Table"),
        ("battery_box", "Battery box"), ("alloy_smelter", "Alloy smelter"), ("pulverizer", "Pulverizer"),
        ("ore_washer", "Ore washer: 3x ore"), ("prospector", "Prospector"), ("deposit_drill", "Deposit drill")]),
    ("Rotation and Logistics", "iron_shaft", "Move power by shaft and items by pipe and belt.", [
        "A steam engine or water wheel turns shafts; machines run on rotation directly, or a dynamo makes power.",
        "Item pipes, extractors and conveyors carry ore from drills to furnaces without you."], [
        ("hand_crank", "Hand crank"), ("steam_engine", "Steam engine"), ("iron_shaft", "Shafts"),
        ("dynamo", "Dynamo"), ("water_wheel", "Water wheel"), ("brass_item_pipe", "Item pipes"),
        ("pneumatic_extractor", "Extractor"), ("conveyor", "Conveyors"), ("auto_crafter", "Auto-crafter")]),
    ("Steel", "steel_ingot", "Steel opens every heavy machine and the powered tools.", [
        "Infuse iron twice with carbon and smelt the dust. For an unpowered route, refine iron and coke in the foundry.",
        "The arc furnace melts what furnaces cannot. Advanced circuits need steel.",
        "Charge a mining drill at the charging station."], [
        ("coke_oven", "Coke oven"), ("coke", "Coke"), ("steel_foundry", "Steel foundry"), ("steel_ingot", "Steel"),
        ("arc_furnace_controller", "Arc furnace"), ("advanced_circuit", "Advanced circuit"),
        ("charging_station", "Charging station"), ("mining_drill", "Mining drill")]),
    ("Oil", "crude_oil_bucket", "Crude oil becomes fuel, plastic and asphalt.", [
        "Prospect for a reservoir and pump it with a pumpjack. Steel pipes and tanks carry the oil.",
        "Distil it; burn diesel in a diesel generator. Crack heavy oil and reform naphtha in the cracker, make plastic, "
        "and run a gas turbine."], [
        ("prospector", "Find oil"), ("pumpjack", "Pumpjack"), ("steel_fluid_pipe", "Steel pipes"),
        ("distillation_tower", "Distillation tower"), ("diesel_generator", "Diesel generator"),
        ("catalytic_cracker", "Cracker"), ("plastic_sheet", "Plastic"), ("gas_turbine", "Gas turbine"),
        ("diesel_engine", "Diesel engine"), ("hydrotreater", "Premium fuels"), ("heat_recovery_unit", "Heat recovery")]),
    ("Chemistry", "electrolytic_cell", "Salt, sulfur and air become acids, metals and gases.", [
        "Make brine and split it in the electrolytic cell into chlorine, hydrogen and lye.",
        "The chemical reactor makes sulfuric acid, titanium sponge, lithium and rare earths.",
        "Store a lot of power in a lithium battery bank. Split air for nitrogen and make ammonia and nitric acid."], [
        ("brine_bucket", "Brine"), ("electrolytic_cell", "Electrolytic cell"), ("chemical_reactor", "Chemical reactor"),
        ("sulfuric_acid_bucket", "Sulfuric acid"), ("titanium_ingot", "Titanium"), ("neodymium_magnet", "Magnets"),
        ("lithium_battery_bank", "Lithium bank"), ("air_separation_unit", "Air separation"),
        ("synthesis_converter", "Ammonia, nitric acid")]),
    ("Electronics", "processor", "Silicon becomes chips and processors.", [
        "Pull silicon boules in the arc furnace, saw them into wafers and etch microchips in the lithography station.",
        "Make a Processor in an Assembly Table or Presser. Combine four Microchips and one Advanced Circuit "
        "with a gold ingot, two Optical Fibre or one Finished Alumina Plate."], [
        ("silicon_boule", "Boule: arc furnace"), ("silicon_wafer", "Wafers"), ("lithography_station", "Lithography"),
        ("microchip", "Microchips"), ("processor", "Processor"), ("network_terminal", "Network terminal")]),
    ("Late Game", "flow_battery", "Big, efficient power.", [
        "Magnet dynamos and motors lose almost nothing. Fit a turbocharger to the advanced engine and give it "
        "coolant water; a flywheel smooths out a bursty shaft line.",
        "Solar trackers follow the sun; a field of heliostats around a tower boils water at a solar receiver. A flow "
        "battery stores 64 million JE."], [
        ("magnet_dynamo", "Magnet dynamo"), ("advanced_engine", "Advanced engine"), ("turbocharger", "Turbocharger"),
        ("flywheel", "Flywheel"), ("advanced_solar_panel", "Advanced solar"), ("solar_tracker", "Solar tracker"),
        ("heliostat", "Heliostats"), ("solar_receiver", "Solar receiver"), ("flow_battery", "Flow battery")]),
    ("Special Materials", "borosilicate_glass", "Rubber, glass and weapons from the chemistry you already run.", [
        "Naphtha cracked to butadiene in the chemical reactor becomes rubber and gaskets, for sealed pipes and the "
        "turbocharger.",
        "Borax turns sand into borosilicate glass: glass tanks that join into big see-through stores, tank gauges "
        "and optical fibre for processors. Guncotton fills grenades."], [
        ("rubber", "Rubber"), ("gasket", "Gaskets"), ("borosilicate_glass", "Borosilicate glass"),
        ("glass_tank", "Glass tanks"), ("tank_gauge", "Tank gauge"), ("optical_fibre", "Optical fibre"),
        ("grenade_launcher", "Grenade launcher")]),
]


def progression_pages():
    """An overview of the stages, then one page per stage with its plan and the steps in order."""
    overview = {"title": "The Road Ahead", "icon": f"{MOD}:engineers_handbook", "text": [
        "Start with JUGANISM for power, circuits and steel. Pick the workshop projects you want next. "
        "Choose a stage on the left to see its steps."],
        "steps": [{"item": f"{MOD}:{icon}", "label": title}
                  for title, icon, _, _, _ in PROGRESSION]}
    pages = [overview]
    for n, (title, icon, summary, plan, steps) in enumerate(PROGRESSION):
        pages.append({"title": f"{n + 1}. {title}", "icon": f"{MOD}:{icon}", "text": [summary] + plan,
                      "steps": [{"item": f"{MOD}:{item}", "label": label} for item, label in steps]})
    return pages


def build():
    import pharmacology
    chapters = [
        {"title": "Progression", "icon": f"{MOD}:engineers_handbook", "pages": progression_pages()},
        {"title": "Getting Started", "icon": f"{MOD}:engineers_handbook", "pages": [
            {"title": "Welcome, Engineer", "icon": f"{MOD}:engineers_handbook", "text": [
                "This handbook covers every Jugcraft machine: what it does, what it needs and how to build it.",
                "Search with Ctrl+F. Try first circuit, osmium or a recipe ingredient. Use the arrows to browse results. Escape clears the search.",
                "New here? Start with Your First Power on the next page. See Progression for project ideas.",
                "Power is measured in JE (Jugcraft Energy) per tick, fluids in mB (1,000 mB is a bucket)."]},
            {"title": "Your First Power", "icon": f"{MOD}:heat_generator",
             "products": [f"{MOD}:osmium_ingot", f"{MOD}:raw_osmium"], "text": [
                "In the Field Guide, open Build list, First builds, then Power. Pin the packing list or choose Look for osmium, then Check for osmium. Mine blue flecks around Y 12 or high in new mountains. "
                "Mine osmium with stone or better and redstone with iron or better. Smelt three raw osmium, seven raw iron and two raw copper on two coal in one furnace.",
                "Save one more coal. Bring four redstone dust, two planks and three empty furnaces in total. Craft this Heat Generator and "
                "the Metallurgic Infuser on the next page. Set them side by side.",
                "One coal in the generator produces 16,000 JE. Each nearby lava block touching a face adds 30 JE/t."],
             "craft": compact_grid("generator/heat")},
            {"title": "Your First Circuit", "icon": f"{MOD}:metallurgic_infuser",
             "products": [f"{MOD}:basic_circuit"], "text": [
                "Put 2 redstone dust in Feed and 1 osmium ingot in Input. One circuit takes 10 seconds at 50 JE/t.",
                "Automate with input on top, feed at the sides and output below.",
                "Search for Four more circuits to pin your next list."],
             "craft": compact_grid("metallurgic_infuser")},
            {"title": "Power from Redstone", "icon": "minecraft:redstone", "text": [
                "Pick up dust and click the vertical JE bar in a Metallurgic Infuser or factory. One dust adds 10,000 JE. A block needs 90,000 JE of free space.",
                "Feed still supplies infusion. To run an unpowered infuser, bring one osmium ingot and three dust. Click the meter once and put the other two into Feed."]},
            {"title": "Infusing Steel", "icon": f"{MOD}:steel_casing",
             "products": [f"{MOD}:steel_ingot", f"{MOD}:steel_dust", f"{MOD}:enriched_iron"], "text": [
                "Place two coal in Feed and an iron ingot in Input. Move the Enriched Iron from Output back into "
                "Input. The second pass gives Steel Dust. Smelt that dust in a furnace for one steel ingot.",
                "One charcoal also covers both passes. The generator needs its own fuel. Four steel ingots, "
                "four glass and an osmium ingot make this Steel Casing."],
             "craft": compact_grid("steel_casing")},
            {"title": "Basic Universal Cable", "icon": f"{MOD}:basic_universal_cable", "text": [
                "Put redstone dust between two steel ingots for eight cables. Run them from the Heat Generator "
                "to any face of a compact machine. Keep cables for builds where the machines are apart.",
                "The same JE network supplies existing equipment through its power ports."],
             "craft": compact_grid("transmitter/universal_cable/basic")},
            {"title": "Enrichment Chamber", "icon": f"{MOD}:enrichment_chamber",
             "products": [f"{MOD}:enriched_redstone", f"{MOD}:enriched_carbon"], "text": [
                "Turn one redstone dust into Enriched Redstone. Each piece supplies 80 units in the infuser, "
                "enough to make four Basic Circuits from four osmium ingots. Unused units stay in the infuser.",
                "Try three raw osmium for four dust, then smelt the dust. Use the chamber on coal for Enriched Carbon."],
             "craft": compact_grid("enrichment_chamber")},
            {"title": "Energized Smelter", "icon": f"{MOD}:energized_smelter", "text": [
                "Power it to run ordinary furnace recipes. Put Steel Dust here after the second carbon pass."],
             "craft": compact_grid("energized_smelter")},
            {"title": "JUGANISM Crusher", "icon": f"{MOD}:juganism_crusher",
             "products": [f"{MOD}:{material}_dust" for material in ("diamond", "obsidian", "lapis_lazuli", "netherite")]
                         + [f"{MOD}:bio_fuel"], "text": [
                "Use Crusher (JUGANISM). One diamond, lapis lazuli or netherite ingot gives one matching dust. One obsidian gives four dust.",
                "Try an apple, carrot or wheat for two Bio Fuel. Crush intact ore blocks from Silk Touch for raw metal."],
             "craft": compact_grid("crusher")},
            {"title": "Energy Tablet", "icon": f"{MOD}:energy_tablet", "text": [
                "Use a tablet on a Heat Generator or Energy Cube to take up to 1,000,000 JE. Use it on an idle "
                "processor to deliver power, or sneak-use it on a cube to put power back.",
                "You can also fill the tablet at a Charging Station."],
             "craft": compact_grid("energy_tablet")},
            {"title": "Energy Cube", "icon": f"{MOD}:basic_energy_cube", "text": [
                "Point the gold face at your machine or its cable. Green faces accept power. Sneak-use an empty hand "
                "on any face to make it the output. Basic stores 4 million JE and moves 4,000 JE/t each way.",
                "Use an empty hand to see flow or change the output. Shift-click to charge a tool. Place a battery in "
                "Drain item to fill the cube. Both items return on close. Mining and tier upgrades keep stored power."],
             "craft": compact_grid("energy_cube/basic")},
            {"title": "Parallel Processing", "icon": f"{MOD}:basic_infusing_factory", "text": [
                "A Basic Factory runs three jobs at once. Try an Infuser or Smelter first. "
                "Use a Tier Installer on a placed machine to keep its inventory and work.",
                "Auto moves whole batches into free lanes. Turn it off to assign different jobs by hand."],
             "craft": compact_grid("factory/basic/infusing")},
            {"title": "Tier Installers", "icon": f"{MOD}:basic_tier_installer", "text": [
                "Use Basic on a single processor. Advanced, Elite and Ultimate raise the lane count to five, seven "
                "and nine. These three also upgrade an Energy Cube, Bin or Tank one tier at a time.",
                "Budget power for each busy lane. See Sizing your power for the rates."],
             "craft": compact_grid("tier_installer/basic")},
            {"title": "Bio Generator", "icon": f"{MOD}:juganism_bio_generator", "text": [
                "Crush a wheat, carrot or apple for two Bio Fuel. Each piece powers this generator at 350 JE/t "
                "for ten seconds. Insert fuel by hand or hopper.",
                "It can also burn bioethanol, biogas or clean biogas. Connect a pipe or put a filled tank in Fuel."],
             "craft": compact_grid("generator/bio")},
            {"title": "Electrolytic Core", "icon": f"{MOD}:electrolytic_core", "text": [
                "Enrich raw osmium, gold and iron in batches of three. Keep some dust unsmelted to craft this core.",
                "Make Infused Alloy with copper and redstone in the Metallurgic Infuser."],
             "craft": compact_grid("electrolytic_core")},
            {"title": "Gas Burner", "icon": f"{MOD}:juganism_gas_burning_generator", "text": [
                "Pipe Ethylene from a Reaction Chamber for 28,200 JE per mB. Hydrogen gives 200. A fuller tank burns either gas faster. Methane gives 448 per mB at a steady 256 JE/t.",
                "Or insert a tank and collect it on the right. The burner pauses when full."],
             "craft": compact_grid("generator/gas_burning")},
            {"title": "Solar Cell", "icon": f"{MOD}:solar_cell", "text": [
                "Make the alloy by infusing copper with redstone. Craft three cells for one Solar Generator."],
             "craft": compact_grid("solar_panel")},
            {"title": "Solar Generator", "icon": f"{MOD}:solar_generator", "text": [
                "Drain the Energy Tablet before crafting. Set the generator under open sky for 50 JE/t during daylight. Rain halves output. Use an empty hand "
                "to check production, or use an Energy Tablet to take a charge.",
                "Connect a Universal Cable to the base and store spare daylight in an Energy Cube for the night."],
             "craft": compact_grid("generator/solar")},
            {"title": "Advanced Solar Generator", "icon": f"{MOD}:advanced_solar_generator", "text": [
                "Combine four generators. Leave room for a 3 by 3 canopy two blocks above the base.",
                "The six wing panels each supply 50 JE/t in clear daylight. Shading one panel only costs "
                "that panel's output. Connect your cable at the foot of the mast."],
             "craft": compact_grid("generator/advanced_solar")},
        ] + milestone_pages()},
        {"title": "JUGANISM", "icon": f"{MOD}:purification_chamber", "pages": [
            {"title": "Which machine first?", "icon": f"{MOD}:basic_circuit", "text": [
                "Click Topics, then First steps. Place a Heat Generator against a Metallurgic Infuser. One coal can power the pair. Find Your First Circuit with Ctrl+F.",
                "For more ingots, try an Enrichment Chamber first. Move on to clumps and then shards when "
                "you have spare power. These steps work with iron, gold, copper, osmium, tin, silver, uranium and lead."]},
            {"title": "Wind Generator", "icon": f"{MOD}:wind_generator", "text": [
                "Leave five blocks of vertical space, including the base. Give the rotor clear sky. A higher hub "
                "makes more JE, even at night. Wind needs atmosphere.",
                "Connect the foot to an Energy Cube. Use an empty hand at the base to check production."],
             "craft": compact_grid("generator/wind")},
            {"title": "Large Heat Generator", "icon": f"{MOD}:large_heat_generator", "text": [
                "Clear a 3 by 3 by 3 space. Connect power to the rear center. Pipe lava above or below that socket. "
                "A full 240,000 mB tank gives 100,000 JE/t. Each mB pays 100 JE.",
                "For passive heat, place lava against the casing. Each face adds 350 JE/t. Or feed furnace fuel at the side."],
             "craft": compact_grid("large_heat_generator")},
            {"title": "Large Gas Burner", "icon": f"{MOD}:juganism_large_gas_burning_generator", "text": [
                "Give it a 3 by 3 by 3 space. Feed the side or rear sockets with hydrogen, methane or ethylene. "
                "Take power from the roof center.",
                "Fill the 180,000 mB tank to burn faster. A full tank of ethylene can supply 11,550,720 JE/t. "
                "The generator stops when it runs out of storage."],
             "craft": compact_grid("juganism_large_gas_burning_generator")},
            {"title": "Large Wind Generator", "icon": f"{MOD}:large_wind_generator", "text": [
                "Aim at the center of a 7 by 7 pad. Leave 51 blocks of clear height and 35 across the rotor. "
                "Keep two clear chunks between towers.",
                "Build high under open sky in an atmosphere for up to 3,750,000 JE/t. Connect cables to the green sockets around the base."],
             "craft": compact_grid("large_wind_generator")},
            {"title": "Solar Heat Generator", "icon": f"{MOD}:solar_heat_generator", "text": [
                "Drain a Large Heat Generator. Add four Advanced Solar Generators and four fresh Reflectors. They come fitted.",
                "Center the base in a clear 7 by 7 by 7 space under open sky. Face the console east or west to track the sun."],
             "craft": compact_grid("solar_heat_generator")},
            {"title": "Connect the trough", "icon": f"{MOD}:liquid_sodium_bucket", "text": [
                "Stand behind the generator. Feed water to either lower corner and sodium gas to the upper right. Take hot sodium from the upper left.",
                "Use Pressurized Tubes to send hot sodium to a boiler and return cooled sodium. Green sockets send power to cables."]},
            {"title": "Look after the mirrors", "icon": f"{MOD}:reflector", "text": [
                "The trough starts converting heat above 1,400 K. Each generating tick uses 100 mB of water. The amount of sodium heated depends on the heat available.",
                "Above 50,000 K the Reflectors wear. Keep the coolant moving or power the block underneath the center to pause heating."]},
            {"title": "Running large plants", "icon": f"{MOD}:energy_tablet", "text": [
                "Dock a rechargeable tool to charge it first. The remaining power goes to cables. A redstone signal under "
                "the center pauses generation. Stored power still flows.",
                "Each plant stores 256,600,000 JE. Empty tanks before crafting. Mining returns one plant with its stored JE and fuel. "
                "Pick up the items that fall out separately."]},
            {"title": "Speed Upgrade", "icon": f"{MOD}:juganism_speed_upgrade", "text": [
                "Try one in the Speed slot on the right. Watch your JE per tick before adding more. Eight speed "
                "upgrades alone cut a ten-second job to one second, raising a Smelter to 5,000 JE/t."],
             "craft": compact_grid("upgrade/speed")},
            {"title": "Energy Upgrade", "icon": f"{MOD}:juganism_energy_upgrade", "text": [
                "Fit up to eight to expand storage and lower processor demand. With eight of each upgrade, "
                "a Smelter takes one second and draws 500 JE/t per busy lane.",
                "The separator always spends 400 JE per split. Energy upgrades there increase storage."],
             "craft": compact_grid("upgrade/energy")},
            {"title": "Chemical Upgrade", "icon": f"{MOD}:juganism_chemical_upgrade", "text": [
                "The Purifier, Chemical Injector and Osmium Compressor use more feed at higher speeds. Fit one Chemical Upgrade per Speed Upgrade to keep the normal cost.",
                "Eight Chemical Upgrades at normal speed cut consumption to 10%. Changes affect only the remaining work."],
             "craft": compact_grid("upgrade/chemical")},
            {"title": "Start a line", "icon": f"{MOD}:configurator", "text": [
                "Run a line from a container to a destination. Use the Configurator on the arm touching "
                "the source. Look for the pull direction. Use that arm again to stop pulling.",
                "Redstone pauses the inlet. If nothing moves, check the destination has room."],
             "craft": compact_grid("configurator")},
            {"title": "Machine sides", "icon": f"{MOD}:configurator", "text": [
                "Use a Configurator on an Infuser. Click a face under Items to choose Input for osmium, Extra for redstone, Output for circuits or Off.",
                "Toggle Power and Tube separately. Left and right are as you face the machine. Rotate turns the machine with its settings."]},
            {"title": "Four more circuits", "icon": f"{MOD}:basic_circuit",
             "packing": {f"{MOD}:basic_circuit": 1, "minecraft:iron_ingot": 11, f"{MOD}:osmium_ingot": 7,
                         "minecraft:glass": 4, "minecraft:redstone": 8, "minecraft:cobblestone": 8, "minecraft:coal": 29},
             "text": [
                "Keep both machines and their charge. Green rows are packed.",
                "Put 14 coal in the generator. Make a second circuit with 1 osmium and 2 dust. Take it out.",
                "Use 14 more coal as Feed. Run 7 iron through twice. Smelt the 7 Steel Dust in a new furnace with the last coal."]},
            {"title": "Wire the square", "icon": f"{MOD}:basic_universal_cable", "text": [
                "Craft a Steel Casing, 8 Basic Universal Cables, an Enrichment Chamber and a Configurator.",
                "Place one cable and the chamber as shown from above. Touching edges matter."],
             "layout": [
                 {"item": f"{MOD}:heat_generator", "label": "Heat", "right": "JE", "down": "JE"},
                 {"item": f"{MOD}:metallurgic_infuser", "label": "Infuser"},
                 {"item": f"{MOD}:basic_universal_cable", "label": "Cable", "right": "JE"},
                 {"item": f"{MOD}:enrichment_chamber", "label": "Chamber", "up": "Feed"}]},
            {"title": "Feed the Infuser", "icon": f"{MOD}:enriched_redstone", "text": [
                "Use your Configurator on the chamber. Set the face touching the Infuser to Output and the bottom to Off. Turn on Auto-eject.",
                "Put your last dust into the chamber and 4 osmium ingots in the Infuser. The chamber sends Enriched Redstone straight to Feed. Take 4 circuits about 50 seconds later.",
                "Next, open Stock the glass line to pin the supplies for automatic smelting."]},
            {"title": "Stock the glass line", "icon": f"{MOD}:energized_smelter",
             "packing": {f"{MOD}:basic_circuit": 4, "minecraft:iron_ingot": 6, f"{MOD}:osmium_ingot": 1,
                         "minecraft:glass": 6, "minecraft:redstone": 6, "minecraft:cobblestone": 5,
                         "minecraft:oak_planks": 8, "minecraft:coal": 14, "minecraft:sand": 2},
             "text": [
                "Keep the square, furnace, Configurator and cable. Mix any planks.",
                "Put 11 coal in the generator and 2 in the chamber. The Infuser gets 160 carbon. Pass all 6 iron through twice. Smelt the Steel Dust in your furnace with the last coal.",
                "Craft a Steel Casing and a chest. Spend 2 circuits on a Smelter, 1 on a batch of transporters and 1 on a Bin."]},
            {"title": "Stack the glass line", "icon": f"{MOD}:basic_bin", "text": [
                "Leave a gap after the Infuser. Build up from the Bin. Use the Configurator on both transporters' top arms."],
             "column": [
                 {"item": "minecraft:chest", "label": "Chest", "hint": "Add two sand"},
                 {"item": f"{MOD}:basic_logistical_transporter", "label": "Upper", "hint": "Pull sand"},
                 {"item": f"{MOD}:energized_smelter", "label": "Smelter", "hint": "Power at back"},
                 {"item": f"{MOD}:basic_logistical_transporter", "label": "Lower", "hint": "Pull glass"},
                 {"item": f"{MOD}:basic_bin", "label": "Bin", "hint": "Two glass"}]},
            {"title": "Power the glass line", "icon": f"{MOD}:basic_universal_cable",
             "rear": {"source": f"{MOD}:heat_generator", "cable": f"{MOD}:basic_universal_cable", "target": f"{MOD}:energized_smelter"},
             "text": [
                "Stand behind the machines. Put cable 1 on the back of the Heat Generator. Go up two, then left three. Cable 6 touches the Smelter.",
                "Put two sand in the chest. Sand stuck? Set the upper transporter to pull from above. Glass stuck? Do the same below the Smelter.",
                "Expect two glass in the Bin, six spare transporters, one spare cable and 40 carbon in the Infuser. Keep the cable in the original square."]},
            {"title": "Automatic output", "icon": f"{MOD}:energized_smelter", "text": [
                "Put a chest below a powered Smelter. Use a Configurator to turn on Auto-eject. Smelt sand. Look in the chest for glass.",
                "For a Sawmill or Planting Station, use Main out for the main product and Byproduct for the second slot. Output takes both.",
                "High needs a signal. Low needs no signal. Run always ignores redstone.",
                "On processors, choose Run on pulse. Load sand in a Smelter and tap a button. One job runs per occupied lane. Auto-eject still delivers."]},
            {"title": "Logistical Transporter", "icon": f"{MOD}:basic_logistical_transporter", "text": [
                "Stack a Bin, transporter, powered Smelter, transporter and chest, in that order. "
                "Use the Configurator on the upper arm of both transporters to pull from above. Try sand in the chest."],
             "craft": compact_grid("transmitter/logistical_transporter/basic")},
            {"title": "Bins", "icon": f"{MOD}:basic_bin", "text": [
                "Use a stack to deposit it. Use an empty hand to take up to a stack. A Basic Bin holds 4,096 "
                "of one stackable item. Matching names and other properties matter.",
                "Use a Configurator on a filled Bin to lock its item type even when empty. Use it again to unlock.",
                "Sneak with an empty hand to toggle output below. Mining and tier upgrades keep the lock and contents."],
             "craft": compact_grid("bin/basic")},
            {"title": "Packing a bin", "icon": f"{MOD}:advanced_bin", "text": [
                "In a crafting grid, combine the bin with matching goods. Each occupied slot adds one item. "
                "Items that do not fit stay in the grid.",
                "Craft the bin alone to take one stack. The bin stays behind with the balance. "
                "Craft a recorded formula or configuration card alone to erase its settings."]},
            {"title": "Fluid Tanks", "icon": f"{MOD}:basic_fluid_tank", "text": [
                "Store 32 buckets of liquid in a Basic Fluid Tank. Use a bucket to fill or drain it. Read the "
                "level with an empty hand. Sneak with an empty hand to toggle output below.",
                "Hold the tank and sneak-use open air to switch bucket mode on. Use a water or lava source to collect one bucket. Sneak-use a dry face to pour into empty space. Toggle off before placing.",
                "Tanks keep their contents when mined or upgraded. A comparator reads the fill level."],
             "craft": compact_grid("fluid_tank/basic")},
            {"title": "Mechanical Pipe", "icon": f"{MOD}:basic_mechanical_pipe", "text": [
                "Use for liquids. Try moving water into the top of a separator. A Basic Fluid Tank can feed "
                "the pipe below it, or set the pipe to pull with your Configurator."],
             "craft": compact_grid("transmitter/mechanical_pipe/basic")},
            {"title": "Electrolytic Separator", "icon": f"{MOD}:juganism_electrolytic_separator", "text": [
                "Face the front. Feed water from above. Collect hydrogen on your left and oxygen on your right. "
                "Brine produces sodium on the left and chlorine on the right.",
                "Keep stops when full. Excess releases gas above 90%. Vent discards the gas on that side."],
             "craft": compact_grid("electrolytic_separator")},
            {"title": "Pressurized Tube", "icon": f"{MOD}:basic_pressurized_tube", "text": [
                "Use for gases. Pull oxygen from the separator into the Purification Chamber. Pull hydrogen "
                "from the other side into a Chemical Tank. Separate the two lines so the gases stay apart."],
             "craft": compact_grid("transmitter/pressurized_tube/basic")},
            {"title": "Chemical Tanks", "icon": f"{MOD}:basic_chemical_tank", "text": [
                "One gas per tank. Basic holds 64,000 mB. Use an empty hand to read the amount or sneak to "
                "toggle output below. A redstone signal pauses automatic output.",
                "Try a hydrogen tank above a Gas Burner. Mining keeps the gas inside."],
             "craft": compact_grid("chemical_tank/basic")},
            {"title": "Mid Chemical Tank", "icon": f"{MOD}:basic_mid_chemical_tank", "text": [
                "Combine two Basic Chemical Tanks with seven Dynamic Tanks. Mid needs two clear blocks and holds 160,000 mB.",
                "Use the same gas in both tanks. Mining any section packs the entire vessel."],
             "craft": compact_grid("mid_chemical_tank/use_tank/basic")},
            {"title": "Max Chemical Tank", "icon": f"{MOD}:basic_max_chemical_tank", "text": [
                "Combine two Mid tanks with seven Dynamic Tanks. Max is three blocks high. Basic holds 256,000 mB and Ultimate holds 32,768,000 mB.",
                "Drain any excess first. A Tier Installer upgrades the whole vessel."],
             "craft": compact_grid("max_chemical_tank/use_tank/basic")},
            {"title": "Triple ore", "icon": f"{MOD}:purification_chamber", "text": [
                "Put an ore block from Silk Touch into a Purification Chamber. Pipe in 200 mB of oxygen or "
                "add 20 flint. Collect three clumps. One raw metal gives two clumps.",
                "Crush each clump into dirty dust. Enrich it into clean dust, then smelt it into an ingot."],
             "craft": compact_grid("purification_chamber")},
            {"title": "Four ingots per ore", "icon": f"{MOD}:chemical_injection_chamber", "text": [
                "Feed one ore block and 200 mB of hydrogen chloride for four shards. Three raw metal give eight. "
                "Pipe the gas from a Chemical Infuser or add salt in batches. Each salt supplies 2 mB.",
                "Purify each shard into one clump. Crush, enrich and smelt as on the previous page."],
             "craft": compact_grid("chemical_injection_chamber")},
            {"title": "Osmium Compressor", "icon": f"{MOD}:osmium_compressor",
             "products": [f"{MOD}:refined_obsidian_ingot", f"{MOD}:refined_glowstone_ingot"], "text": [
                "Place one osmium ingot in Feed. Use glowstone dust or refined obsidian dust as the input. "
                "An osmium block pays for nine jobs. The remaining balance stays inside.",
                "To refine obsidian, crush a block and infuse its dust with diamond first. Each dust makes one ingot in the Compressor."],
             "craft": compact_grid("osmium_compressor")},
            {"title": "Precision Sawmill", "icon": f"{MOD}:precision_sawmill",
             "products": [f"{MOD}:sawdust"], "text": [
                "For guaranteed Sawdust, put a wooden button in the sawmill.",
                "Cut an oak log into six planks with a one in four chance of sawdust. Try a bookshelf to "
                "get six planks and all three books back.",
                "Leave room in both outputs. Collect from below. Sawing Factories put recovered items "
                "in the bottom row."],
             "craft": compact_grid("precision_sawmill")},
            {"title": "Combiner", "icon": f"{MOD}:combiner", "text": [
                "Put eight raw iron in Input and one cobblestone in Extra to rebuild iron ore. "
                "Use cobbled deepslate instead for deepslate iron ore. Copper takes twenty raw copper.",
                "Feed Input from above and Extra from the side. Combining Factories share one Extra slot."],
             "craft": compact_grid("combiner")},
            {"title": "Mixing dyes", "icon": "minecraft:purple_dye", "text": [
                "Put blue dye in Input. Red in Extra makes four purple dye. Green makes four cyan. "
                "White makes four light blue.",
                "Shift-click the main item first. Finish the batch before changing colors. "
                "Changing the recipe starts a fresh batch.",
                "For a larger order, put a stack in a Combining Factory with Auto on. "
                "It divides complete batches across free lanes. Supply enough Extra for each lane."]},
            {"title": "Alloy Forge", "icon": f"{MOD}:alloy_forge", "text": [
                "Once you have basic circuits, build a second Infuser to turn into a forge. Your original Infuser "
                "still makes the first Infused Alloy with copper. This forge starts with iron.",
                "Choose an icon under Desired. One ingot takes 10 redstone for Infused, then 20 diamond for "
                "Reinforced and 40 refined obsidian for Atomic. Supply dust or enriched items. "
                "Each step takes five seconds. You can start partway with an unfinished alloy."],
             "craft": compact_grid("alloy_forge")},
            {"title": "Circuit Forge", "icon": f"{MOD}:circuit_forge", "text": [
                "One osmium ingot and 20 redstone make a Basic Circuit in ten seconds. For Advanced, add two "
                "Infused Alloys. Elite also needs two Reinforced. Ultimate costs all that plus two Atomic.",
                "Set Desired before filling the reserves. Both forges start at the highest tier. "
                "Changing it leaves paid work alone. The machine waits for all supplies and output space."],
             "craft": compact_grid("circuit_forge")},
            {"title": "Forge batches", "icon": "minecraft:iron_block", "text": [
                "One iron or osmium block makes nine items in twice the time of one. Pay nine times the supplies. "
                "The right panel shows the cost for one batch. Hover a supply to check the balance.",
                "Each dust gives 10 units. Enriched items give 80. Whole alloys in the Circuit Forge stay in "
                "reserve. Mining or crafting into a factory keeps the contents and stored JE." ]},
            {"title": "Forge connections", "icon": f"{MOD}:energy_tablet", "text": [
                "Face the machine. Alloys take iron on the left and dust above. Circuits take osmium above "
                "and supplies on the left. Collect from the right of either forge or under the Circuit Forge.",
                "Use a Configurator on a face to change its item role. Batteries go behind. Power cables and "
                "infusion gases work on any face. Each working line draws 100 JE/t before upgrades.",
                "A continuous Laser on the back gains up to 50% speed in four minutes. Two Lasers feeding "
                "one Amplifier can reach 100%. A gap resets the boost."]},
            *[{"title": tier.title() + " " + family.title() + " Factory", "icon": f"{MOD}:{tier}_{family}_forge_factory",
               "text": [
                   f"Upgrade the {family} forge to {lines} lines. Each line has its own input, progress and output. "
                   f"Allow {lines * 100:,} JE/t with every line busy before upgrades.",
                   "Use Split to share a stack between free lines. All lines use the same supplies. "
                   "Speed and Energy Upgrades affect every line. Four Muffling Upgrades silence the finish sound."],
               "craft": compact_grid(f"{tier}_{family}_forge_factory")}
              for family in ("alloy", "circuit")
              for tier, lines in (("basic", 3), ("advanced", 5), ("elite", 7), ("ultimate", 9))],
            {"title": "Wireless power", "icon": f"{MOD}:basic_quantum_energy_receiver", "text": [
                "Feed JE into a Quantum Entangloporter. Click a machine face with the Basic receiver. "
                "Open the plate and pick the same private frequency. The six buttons change its target.",
                "Basic supplies up to 4,000 JE/t. The next three tiers carry 16,000, 64,000 and 256,000 JE/t. "
                "Each uses the matching Energy Cube."], "craft": compact_grid("basic_quantum_energy_receiver")},
            {"title": "Receiver upgrades", "icon": f"{MOD}:advanced_quantum_energy_receiver", "text": [
                "Held JE from the ingredients goes first. A full machine draws nothing. If the plate reports "
                "no input, check the target face on the machine. Cycle the signal button to require high or low power.",
                "Pick up a plate to keep its redstone setting and stored JE. Select a link again after placement."],
             "craft": compact_grid("advanced_quantum_energy_receiver")},
            {"title": "Quantum Chargepad", "icon": f"{MOD}:quantum_chargepad", "text": [
                "Run a cable below or behind the pad. Stand on it to charge armor first, then hands, hotbar, "
                "inventory and worn accessories. Each player can draw up to 256 million JE/t. Robits can dock here.",
                "Use quantum draws from a private frequency. Use local JE restores the pad's separate reserve. "
                "Anyone standing on the pad can charge."], "craft": compact_grid("quantum_chargepad")},
            {"title": "Wireless Charging", "icon": f"{MOD}:wireless_charging_station", "text": [
                "Leave three blocks of height. Cable the base or put a charged item in Feed. Dock charges one item first.",
                "Switch on Armor, Inventory or Trinkets. A loaded station follows its owner across dimensions. "
                "The dock and wireless gear share 100,000 JE/t. Redstone pauses both."],
             "craft": compact_grid("wireless_charging_station")},
            {"title": "Wireless Transmission", "icon": f"{MOD}:wireless_transmission_station", "text": [
                "Supply the base. Feed takes a battery and Load takes cargo. Connect liquid, chemical and heat lines here too.",
                "Link a machine with the Connector. Choose a resource and set a rate. All five start off. Each rate is shared "
                "across that line. A redstone signal pauses the tower."], "craft": compact_grid("wireless_transmission_station")},
            {"title": "Connector", "icon": f"{MOD}:connector", "text": [
                "Use in air to pick power, items, liquid, chemical or heat. Click your Wireless Transmission Station and "
                "then an input face. Repeat on that face to disconnect it.",
                "Stay within one dimension and claim. Both ends must be loaded. Sneak-use in air to forget the station."],
             "craft": compact_grid("connector")},
            {"title": "Network Controller", "icon": f"{MOD}:quantum_network_controller", "text": [
                "Choose one of your sixteen links. Blue marks show stored resources or loaded connections. "
                "Select energy, items, fluids or chemicals and allow two seconds for a sample. Heat shows temperature.",
                "Compare Input and Output to see why the buffer is draining. The list below shows which machines "
                "used the most. Hover a reading for the exact total."], "craft": compact_grid("quantum_network_controller")},
            {"title": "Network Tablet", "icon": f"{MOD}:quantum_network_tablet", "text": [
                "Put a Controller alone in the crafting grid to take the same screen with you. Craft it alone again "
                "to get the Controller back. You can also make a Tablet directly.",
                "Both screens show your own frequencies. They remember your last selection until you log out. "
                "Opening the screen uses no JE and keeps no machines loaded."], "craft": compact_grid("quantum_network_tablet")},
            {"title": "Separate gas links", "icon": f"{MOD}:radioactive_quantum_entangloporter", "text": [
                "Place two Radioactive Quantum Entangloporters. Pick the same private number. Leave the first on "
                "Send and switch the second to Receive. Feed both with JE. Green faces take gas, blue faces export it.",
                "Send nuclear waste, spent waste, plutonium or polonium. Each receiver takes 10 mB/t. Both ends "
                "spend 100 JE per mB before upgrades."], "craft": compact_grid("radioactive_quantum_entangloporter")},
            {"title": "Drain before moving", "icon": f"{MOD}:radioactive_waste_barrel", "text": [
                "Each end stores 64,000 mB of one gas. Use an Energy Upgrade on the casing to fit it. Sneak and "
                "use an empty hand to remove one. Redstone stops gas transfer.",
                "To empty a sender, unlink it, switch to Receive and connect an open face to a suitable tank. "
                "Stored JE is lost on removal. Public gas links allow other players to receive your gas."]},
            {"title": "Industrial Fluid Pump", "icon": f"{MOD}:quantum_fluid_pump", "text": [
                "Place the pump in the bottom center of a clear three-block cube. Face the front. "
                "Connect power to the middle of the back. Put a tank outside the lower right rear corner.",
                "Run Mechanical Pipes from the left rear corner. Put the last pipe inside a water "
                "source. Keep the intake and outlet pipes separate."],
             "craft": compact_grid("quantum_fluid_pump")},
            {"title": "How much water?", "icon": "minecraft:water_bucket", "text": [
                "One renewable source supplies 16 buckets per tick for 32,000 JE. The slowest pipe "
                "limits throughput and lowers that bill. Cycle ports with the arrow between their names.",
                "Empty the tank before switching to a Filter Upgrade. It makes up to 120 mB of heavy water "
                "per tick. Use a Gauge Dropper on the selected fluid or turn on Export."]},
            {"title": "Source Stabilizer", "icon": f"{MOD}:source_stabilizer_upgrade", "text": [
                "Lava normally costs one source per bucket. The pump follows connected sources up to 32 "
                "blocks from the immersed pipe. Put other bucketable liquids beside a pipe at the end.",
                "Sneak and use a Stabilizer on the pump to keep the source. Preserving lava costs at "
                "least 50 JE per mB, even with Energy Upgrades."],
             "craft": compact_grid("source_stabilizer_upgrade")},
            {"title": "Quantum Digital Pump", "icon": f"{MOD}:quantum_digital_pump", "text": [
                "Use the Industrial Pump in the center. Drain it to 1,000 buckets or less. "
                "Empty both spare Electric Pumps. Compatible upgrades and JE carry over.",
                "This pump starts stopped. Feed power from below or either side. Open Zone to set "
                "the radius and heights. Hold Shift to change a value by eight."],
             "craft": compact_grid("quantum_digital_pump")},
            {"title": "Drain a lake", "icon": f"{MOD}:quantum_digital_pump", "text": [
                "Click a filter with a full bucket. The bucket stays yours. Click again with an empty "
                "cursor to cycle through the mod and fluid tags. Shift-click removes a filter.",
                "Exclude leaves matching liquids in place. An empty list drains everything. Press Start "
                "to drain nearby sources first. Stop restores natural source renewal."]},
            {"title": "Choose the outlet", "icon": f"{MOD}:quantum_entangloporter", "text": [
                "The Digital Pump shares 1,000 buckets between eight fluids. Select a bucket on Stock "
                "and turn on Export to push from the blue rear port one block up.",
                "Cycle Rear port to pick a private Entangloporter frequency. Local JE cycles power "
                "links independently. Moving the pump clears both links."]},
            {"title": "Petrogenic Synthesizer", "icon": f"{MOD}:petrogenic_synthesizer", "text": [
                "Pipe water into one side and lava into the other. Connect JE and put a chest in front. "
                "Use the arrows to browse all 13 rocks. Hover a rock for the bill, then select it.",
                "One Cobblestone needs 250 mB of each liquid and 100 JE/t for half a second. "
                "One Obsidian needs a bucket of each and 200 JE/t for two seconds."],
             "craft": compact_grid("petrogenic_synthesizer")},
            {"title": "Supply and speed", "icon": "minecraft:obsidian", "text": [
                "A thin supply slows a line. Losing a supply pauses it. A blocked output costs nothing. "
                "Low runs without redstone. High waits for a signal.",
                "Each tank holds 16 buckets. Eight Speed Upgrades make this machine ten times faster but "
                "each rock takes ten times as much liquid. That is 2,500 mB of each per Cobblestone. "
                "Energy Upgrades reduce JE use. They leave fluid costs unchanged."]},
            {"title": "Synthesis Plant", "icon": f"{MOD}:petrogenic_synthesis_plant", "text": [
                "Use four empty Synthesizers and two empty Ultimate Fluid Tanks. Place the Plant in the "
                "bottom center of a clear three-block cube. The front door faces you.",
                "The Plant holds 2,000 buckets of each fluid. Each line makes four Cobblestone per second "
                "at 160 JE/t. Speed Upgrades keep the original fluid cost per block."],
             "craft": compact_grid("petrogenic_synthesis_plant")},
            {"title": "Plant connections", "icon": "minecraft:lava_bucket", "text": [
                "Stand facing the door. Look for the sockets at ground level. Feed water into the back of "
                "the left tower and lava into the back of the right. Power goes between them at the back.",
                "Put a chest beside each front corner. Products go out through the sides. If a chest "
                "fills, the other takes over. Open Buffer to collect from the 36 internal stacks.",
                "An Anchor keeps a working Plant loaded within the shared chunk limit while its owner is in the dimension."]},
            {"title": "Eight at once", "icon": "minecraft:smooth_basalt", "text": [
                "Click a line, then click a rock. Shift-click the rock to set every line at once. "
                "Use x to clear just that line. Changing a product loses its unfinished work. Finished blocks stay.",
                "Hover a warning to see what the line needs. If the buffer is full, clear space for that rock. "
                "Mining the Plant keeps its tanks, work, stored power, upgrades and products together."]},
            {"title": "Hydro Condenser", "icon": f"{MOD}:hydro_condenser_upgrade", "text": [
                "Each module makes up to 1,000 mB of water per tick at 5 JE per mB. Fit up to four in the "
                "left bay or sneak and use one on the Plant. Empty the bay before feeding water buckets.",
                "Pipes can still fill the tank. Modules pay only for missing fluid and keep working even "
                "with no products selected."], "craft": compact_grid("hydro_condenser_upgrade")},
            {"title": "Magma Synthesizer", "icon": f"{MOD}:magma_synthesizer_upgrade", "text": [
                "Fit up to four in the right bay. Each makes up to 1,000 mB of lava a tick at 1,000 JE per mB. "
                "One module at full speed costs a million JE per tick. Energy Upgrades do not discount that.",
                "Supply lava by pipe if the rest of the workshop needs the power."],
             "craft": compact_grid("magma_synthesizer_upgrade")},
            {"title": "Sizing your power", "icon": f"{MOD}:basic_energy_cube", "text": [
                "Before upgrades, allow 50 JE/t per busy lane for smelting, crushing, enriching, infusing, sawing and combining. "
                "Compression uses 100, purification 200, injection 400 and item replication 102,400 JE/t.",
                "Multiply by the busy lanes. A Basic Injecting Factory at full load draws 1,200 JE/t "
                "before upgrades. Use an Energy Cube to cover short bursts.",
                "Check the rate under Upgrades. A lane pauses if it cannot pay for its next tick."]},
            {"title": "Chemical Infuser", "icon": f"{MOD}:juganism_chemical_infuser", "text": [
                "Face the front. Pipe hydrogen into the left side and chlorine into the right. Get these "
                "from two Separators running water and brine.",
                "Pull hydrogen chloride from the top to an Injection Chamber. Each mB costs 200 JE."],
             "craft": compact_grid("chemical_infuser")},
            {"title": "Rotary Condensentrator", "icon": f"{MOD}:rotary_condensentrator", "text": [
                "Connect a Pressurized Tube on the left and a Mechanical Pipe on the right. Feed water "
                "on the right to make water vapor.",
                "Press Reverse to turn gas back into liquid. Both tanks keep their contents. Each mB costs 50 JE."],
             "craft": compact_grid("rotary_condensentrator")},
            {"title": "Bottling steam", "icon": f"{MOD}:liquid_steam_bucket", "text": [
                "Condense boiler steam in a Rotary Condensentrator and carry it in liquid tanks or buckets. Reverse the machine to feed Steam back into a turbine.",
                "Keep Condensed Steam separate from water. Vaporizing ordinary water makes Water Vapor for chemical recipes. It cannot drive a turbine."]},
            {"title": "Making sulfuric acid", "icon": f"{MOD}:juganism_chemical_infuser", "text": [
                "Feed oxygen on the left and sulfur dioxide on the right. Each batch uses one mB of "
                "oxygen and two of sulfur dioxide to make two mB of sulfur trioxide.",
                "In another Infuser, combine sulfur trioxide on the left with water vapor on the right. "
                "Send the acid vapor to the left side of a Rotary set to Condense.",
                "For catalyst beds, biogas and older jobs, upgrade either Chemical Infuser to the Bulk Chemical Infuser."]},
            {"title": "Chargepad", "icon": f"{MOD}:chargepad", "text": [
                "Lay the pad over a powered cable. Stand on the plate with a tool or Energy Tablet in "
                "your hand. It fills that item first, then your other gear.",
                "Use an empty hand to read the stored JE. The light goes out when charging stops."],
             "craft": compact_grid("chargepad")},
            {"title": "Assembly Table", "icon": f"{MOD}:jimta_assembly_table", "text": [
                "Make your first Basic Circuit in the Metallurgic Infuser. Add this optional table if you "
                "need processors, chips, lithium cells or batches of circuits.",
                "Connect power and put up to three ingredients in any input slots. The Integration Table "
                "and older Circuit Assemblers run the same jobs."], "craft": craft("jimta_assembly_table")},
            {"title": "Electric Pump", "icon": f"{MOD}:juganism_electric_pump", "text": [
                "Put the pump directly above a water source. Place a Separator on top, or connect a "
                "Mechanical Pipe there. Run a Universal Cable to the side.",
                "Water stays in place. Lava costs one source per bucket. Redstone pauses the pump."],
             "craft": compact_grid("electric_pump")},
            {"title": "Sawdust paper", "icon": "minecraft:paper", "text": [
                "Use spare sawdust from the Precision Sawmill. Three piles make six sheets of paper."],
             "craft": compact_grid("paper")},
            {"title": "Nutritional Liquifier", "icon": f"{MOD}:nutritional_liquifier", "text": [
                "Feed food from above and collect bowls or bottles below. A loaf of bread gives 250 mB of paste. "
                "Food effects stay behind. Each cycle takes 100 ticks at 200 JE per tick.",
                "Put a Canteen in Fill or connect a tank to the back. A redstone signal pauses the machine."],
             "craft": compact_grid("nutritional_liquifier")},
            {"title": "Canteen", "icon": f"{MOD}:canteen", "text": [
                "Use four tin ingots and a bowl. A Canteen carries 64 buckets of paste.",
                "Hold use to drink. Each missing hunger point costs 50 mB. If you only need one point, "
                "the rest stays in your Canteen."], "craft": compact_grid("canteen")},
            {"title": "Industrial Alarm", "icon": f"{MOD}:industrial_alarm", "text": [
                "Mount the signal on a floor, wall or ceiling. Run redstone from a comparator or lever. "
                "While powered, the amber lamp shines and the alarm repeats every 30 ticks.",
                "Cut the signal to silence it. It needs no cable or JE."], "craft": compact_grid("industrial_alarm")},
            {"title": "Muffling Upgrade", "icon": f"{MOD}:juganism_muffling_upgrade", "text": [
                "Use on a noisy machine or factory, Teleporter or Industrial Alarm. Each one cuts the volume by a "
                "quarter. Four silence it. Tier Installers keep the setting.",
                "Sneak and use an empty hand to recover one. Each end of a teleporter link has its own setting."],
             "craft": compact_grid("upgrade/muffling")},
            {"title": "Fluidic Plenisher", "icon": f"{MOD}:fluidic_plenisher", "text": [
                "Enclose a pond and put this just above its highest water level. Supply water or lava on top "
                "or at the back. Each source costs one bucket and 2,000 JE.",
                "The scan spreads down and sideways. Redstone pauses it. Use Rescan after changing the walls "
                "or loading nearby chunks."], "craft": compact_grid("fluidic_plenisher")},
            {"title": "Heavy water", "icon": f"{MOD}:juganism_filter_upgrade", "text": [
                "Drain the Electric Pump before fitting a Filter Upgrade. Over a water source, the pump now collects 10 mB of heavy water per cycle.",
                "Feed the Separator. Each 2 mB makes 2 mB of deuterium and 1 mB of oxygen for 800 JE. Leave room on both outlets."],
             "craft": compact_grid("upgrade/filter")},
            {"title": "Five ingots per ore", "icon": f"{MOD}:osmium_crystal", "text": [
                "Save ore blocks with Silk Touch. Dissolve one ore, wash the slurry and grow five crystals. "
                "Send those through your Injection Chamber, Purification Chamber, Crusher, Enrichment "
                "Chamber and Smelter for five ingots.",
                "This works for iron, gold, copper, osmium, tin and lead. Got raw ore instead? "
                "Three pieces give ten crystals. A raw storage block gives thirty."]},
            {"title": "Acid by hand", "icon": f"{MOD}:sulfur_dust", "text": [
                "Pick up ordinary Sulfur Dust and click the Acid gas gauge in a Chemical Dissolution Chamber. Each dust adds 2 mB.",
                "Right-click for one dust. Left-click for as many whole doses as fit. Use Pressurized Tubes for larger jobs."]},
            {"title": "Dissolution Chamber", "icon": f"{MOD}:juganism_chemical_dissolution_chamber", "text": [
                "Put one ore in the slot or feed it from above. Pipe 200 mB of sulfuric acid gas into "
                "the left side. Pull 1,000 mB of dirty slurry out on the right.",
                "A raw storage block takes twice the acid. Empty the outlet before changing metals."],
             "craft": compact_grid("chemical_dissolution_chamber")},
            {"title": "Chemical Washer", "icon": f"{MOD}:chemical_washer", "text": [
                "Feed dirty slurry from the left. Bring water from a pump into the top or back. "
                "Each mB of slurry needs 5 mB of water and 200 JE.",
                "Pull clean slurry from the right. Use Pressurized Tubes on both sides and a Mechanical Pipe for water."],
             "craft": compact_grid("chemical_washer")},
            {"title": "Chemical Crystallizer", "icon": f"{MOD}:chemical_crystallizer", "text": [
                "Pipe clean slurry into the left side. Every 200 mB makes one crystal.",
                "Pull crystals out below into an Injection Chamber. Each crystal needs 200 mB of hydrogen chloride "
                "to become a shard."],
             "craft": compact_grid("chemical_crystallizer")},
            {"title": "Oredictionificator", "icon": f"{MOD}:oredictionificator", "text": [
                "Standardize ore stacks before sorting. Put one example in the input and choose a preferred version "
                "with the arrows. Save up to four material filters. No JE required.",
                "Try regular and deepslate iron ore. Feed matching items from above or the sides and extract below. "
                "Redstone pauses work. Named stacks and unrelated materials stay separate."],
             "craft": compact_grid("oredictionificator")},
            {"title": "Security Desk", "icon": f"{MOD}:security_desk", "text": [
                "Use any desk to manage access to your placed Personal Chests and Barrels. Invite a player within "
                "16 blocks, then enable sharing. Guests still need permission on the land.",
                "Pause sharing to close guest access everywhere. Remove guests even when offline. "
                "Portable storage stays owner-only. Nobody else can change your list."],
             "craft": compact_grid("security_desk")},
            {"title": "Personal Chest", "icon": f"{MOD}:personal_chest", "text": [
                "Use it in your hand or place it and lift the lid. Your six rows of supplies travel with the chest when mined.",
                "The first person to use or place it owns it. Pipes and hoppers cannot reach inside. Keep a block clear above the lid."],
             "craft": compact_grid("personal_chest")},
            {"title": "Personal Barrel", "icon": f"{MOD}:personal_barrel", "text": [
                "Short on headroom? A barrel opens under a low ceiling. It has the same private storage as the chest.",
                "Either empty container fits the Chemical Oxidizer recipe. Take everything out before crafting."],
             "craft": compact_grid("personal_barrel")},
            {"title": "Dynamic Tank", "icon": f"{MOD}:dynamic_tank", "text": [
                "Start with a hollow 3 by 3 by 3 cube. Put Dynamic Tank blocks along every edge. Replace one face center with a Dynamic Valve.",
                "Keep the inside empty. Each outside dimension can grow to 18 blocks. Leave a gap between tanks."],
             "craft": compact_grid("dynamic_tank")},
            {"title": "Structural Glass", "icon": f"{MOD}:structural_glass", "text": [
                "Fill the flat faces with casing or Structural Glass. Keep the whole shell inside one land claim.",
                "The smallest tank holds 9,450 buckets of liquid. Use a separate tank for each liquid or gas."],
             "craft": compact_grid("structural_glass")},
            {"title": "Dynamic Valve", "icon": f"{MOD}:dynamic_valve", "text": [
                "Use a valve to check the tank. Connect Mechanical Pipes for liquids or Pressurized Tubes for gases.",
                "All valves share the same contents. When moving the tank, keep the filled valve. Put it back in a wall to recover the contents."],
             "craft": compact_grid("dynamic_valve")},
            {"title": "Chemical Oxidizer", "icon": f"{MOD}:juganism_chemical_oxidizer", "text": [
                "Feed sulfur dust from above to make sulfur dioxide. Pull the gas from the right with a Pressurized Tube.",
                "For automated infusion, send two Bio Fuel through the Oxidizer. Pipe the gas into a Metallurgic Infuser with a clay ball to make slime."],
             "craft": compact_grid("chemical_oxidizer")},
            {"title": "Choosing a feed", "icon": f"{MOD}:metallurgic_infuser",
             "products": [f"{MOD}:bronze_ingot", f"{MOD}:bronze_nugget"], "text": [
                "Put one Tin Dust in Feed and three copper ingots in Input for four Bronze Ingots. Split one ingot into nine Bronze Nuggets.",
                "For Infused Alloy, put redstone in Feed before adding copper.",
                "Dirt with a mushroom grows mycelium. Dirt with two Bio Fuel makes podzol. The feed you put in selects the next job. A running job keeps its original recipe."],
             "column": process_column(("tin_dust", "Tin", "Prepare one Tin Dust"),
                                      ("metallurgic_infuser", "Infuse", "3 copper into 4 bronze"))},
            {"title": "Thermal Evaporation", "icon": f"{MOD}:thermal_evaporation_block", "text": [
                "Make a solid 4 by 4 floor from 16 Thermal Evaporation Blocks. Add two wall layers for the smallest tower. Leave the middle 2 by 2 open all the way up.",
                "Keep casing on the four upright edges. Fit a controller and a valve into the flat sides. Taller towers work faster, up to 18 blocks."],
             "craft": compact_grid("thermal_evaporation/block")},
            {"title": "Evaporation Controller", "icon": f"{MOD}:thermal_evaporation_controller", "text": [
                "Place the controller facing out. Open it to check the build and temperature. Water starts turning into brine above 300 K.",
                "Replace one or more top corners with Advanced Solar Generators. Keep the panels in daylight. Hot biomes help too."],
             "craft": compact_grid("thermal_evaporation/controller")},
            {"title": "Evaporation Valve", "icon": f"{MOD}:thermal_evaporation_valve", "text": [
                "Pump water into a valve. Use another Mechanical Pipe to pull brine from a second valve. Ten buckets of water make one bucket of brine.",
                "Power the controller with redstone to pause and drain leftover input. Mine the controller to keep both liquids when moving the tower."],
             "craft": compact_grid("thermal_evaporation/valve")},
            {"title": "Lithium from water", "icon": f"{MOD}:lithium_dust",
             "products": [f"{MOD}:lithium_dust"], "text": [
                "Feed brine into a second tower. Every bucket of brine gives 100 mB of liquid lithium. You can also drain one tower completely and feed the brine back in.",
                "Pipe liquid lithium into the right side of a Rotary Condensentrator in Vaporize mode. Pull the vapor from the left into a Chemical Crystallizer. Each 100 mB gives one Lithium Dust.",
                "A Chemical Oxidizer can turn the dust back into vapor."]},
            {"title": "Induction Matrix", "icon": f"{MOD}:induction_casing", "text": [
                "Build a hollow box four blocks wide, three deep and three tall. Put Induction Casing along all edges and corners. Use casing or Structural Glass on flat faces.",
                "Leave one flat face open to place a Cell and a Provider inside. Finish with two Ports. Larger boxes can reach 18 blocks per side."],
             "craft": compact_grid("induction/casing")},
            {"title": "Induction Cell", "icon": f"{MOD}:basic_induction_cell", "text": [
                "Cells hold the energy. A Basic Cell stores 8 billion JE. Mine a Cell to take its charge with you.",
                "Craft the next tier with four Cells around a matching Energy Cube and four Energy Tablets in the corners. The new Cell keeps the combined charge."],
             "craft": compact_grid("induction/cell/basic")},
            {"title": "Induction Provider", "icon": f"{MOD}:basic_induction_provider", "text": [
                "Providers set the speed. Each Basic Provider adds 256,000 JE per tick in each direction. Higher tiers multiply that by eight per tier.",
                "Use an empty Energy Cube for this recipe. Spend stored energy first or use a fresh cube."],
             "craft": compact_grid("induction/provider/basic")},
            {"title": "Induction Port", "icon": f"{MOD}:induction_port", "text": [
                "Connect a generator to one Port. Use the Configurator on the other Port to switch it to output. Run Universal Cable from there to your machines.",
                "Use an empty hand on any Port to see total charge and speed or find out why the frame is incomplete. All Ports share the Providers."],
             "craft": compact_grid("induction/port")},
            {"title": "Fuelwood Heater", "icon": f"{MOD}:fuelwood_heater", "text": [
                "Place against an Evaporation Valve or a Boiler Valve, or connect through a Thermodynamic Conductor. Add water first.",
                "Insert furnace fuel. One tick of fuel gives 400 heat units. Collect any empty bucket below. Apply redstone to pause."],
             "craft": compact_grid("fuelwood_heater")},
            {"title": "Resistive Heater", "icon": f"{MOD}:resistive_heater", "text": [
                "Connect Universal Cable or insert a charged Energy Tablet. The heater spends up to 100 JE per tick at first. Adjust the limit in its panel.",
                "Use an empty Tablet to craft the heater. Check the valve and plant feed if the heater is idle."],
             "craft": compact_grid("resistive_heater")},
            {"title": "Thermodynamic Conductor", "icon": f"{MOD}:basic_thermodynamic_conductor", "text": [
                "Link a heater to a boiler or evaporation plant. Short lines waste less heat. Insulation improves at each tier.",
                "Upgrade eight Basic Conductors around an Infused Alloy. Repeat with Reinforced Alloy for Elite, then Atomic Alloy for Ultimate."],
             "craft": compact_grid("transmitter/thermodynamic_conductor/basic")},
            {"title": "Build a boiler", "icon": f"{MOD}:boiler_casing", "text": [
                "Start with a 3 x 3 casing floor. Raise the walls to five layers including the roof. Keep all edges and corners solid. Add glass windows in the faces.",
                "Inside, stack a Superheating Element and a Pressure Disperser. Leave one air space above. Close the roof."],
             "craft": compact_grid("boiler_casing")},
            {"title": "Boiler valves", "icon": f"{MOD}:boiler_valve", "text": [
                "Replace two wall panels with Boiler Valves. Pump water into one. Connect a heater to a valve. Sneak-use a Configurator on the other valve to send steam through a Pressurized Tube.",
                "Open a valve to check heat and flow. Boiling starts above 373.15 K."],
             "craft": compact_grid("boiler_valve")},
            {"title": "Sodium cooling", "icon": f"{MOD}:liquid_sodium_bucket", "text": [
                "Stop the reactor. Drain water and steam, including any drops left in the tanks. Open a port and switch Coolant to Sodium.",
                "Feed sodium gas from an Electrolytic Separator to the Sodium port. Each 1 mB of fuel heats 10,000 mB. Send Hot Na to a boiler."]},
            {"title": "Return the coolant", "icon": f"{MOD}:liquid_superheated_sodium_bucket", "text": [
                "Add two more Boiler Valves. Use a Configurator twice on one for hot sodium input, three times on the other for sodium return. Connect both with Pressurized Tubes.",
                "Keep water and steam on their own valves. A full sodium return stops heat transfer."]},
            {"title": "Build a turbine", "icon": f"{MOD}:turbine_casing", "text": [
                "Build a 5 x 5 floor and take the casing up to six layers including the roof. Use Structural Glass in the flat faces.",
                "On the center of the floor stack two Turbine Rotors. Use two blades on each. Top the shaft with a Rotational Complex."],
             "craft": compact_grid("turbine/casing")},
            {"title": "Cap the shaft", "icon": f"{MOD}:rotational_complex", "text": [
                "Surround the complex with eight Pressure Dispersers. Place an Electromagnetic Coil on the complex. A coil serves four blades.",
                "Above the dispersers fit a Turbine Vent into a wall. Add two Turbine Valves to other flat wall spaces. Seal the roof."],
             "craft": compact_grid("rotational_complex")},
            {"title": "Steam to JE", "icon": f"{MOD}:turbine_valve", "text": [
                "Run a Pressurized Tube from the boiler steam outlet to a Turbine Valve. Connect Universal Cable to the other valve and charge a cube.",
                "Open a valve to check pressure and output. Fill the steam tank to speed up the turbine. A full battery stops the rotor."],
             "craft": compact_grid("turbine/valve")},
            {"title": "Return the water", "icon": f"{MOD}:saturating_condenser", "text": [
                "With tin available, place a Saturating Condenser beside the coil. Connect a Mechanical Pipe from the vent back to the boiler water inlet.",
                "Each condenser returns up to 64 buckets per tick. Excess steam escapes if the water tank is full."],
             "craft": compact_grid("saturating_condenser")},
            {"title": "Pressurized Reaction Chamber", "icon": f"{MOD}:pressurized_reaction_chamber", "text": [
                "Insert items on top. Facing the front, connect gas on the left, liquid behind and a gas outlet on the right. Collect solid products underneath.",
                "Use empty tanks to build it. If either output fills, the chamber waits without using power or consuming the next batch."],
             "craft": compact_grid("pressurized_reaction_chamber")},
            {"title": "From plants to plastic", "icon": f"{MOD}:substrate",
             "products": [f"{MOD}:substrate"], "text": [
                "Crush crops for Bio Fuel. Split water in a Separator. Save both hydrogen and oxygen.",
                "Feed the Reaction Chamber two Bio Fuel, 100 mB of hydrogen and 10 mB of water. You get one Substrate and 100 mB of Ethylene gas.",
                "For more Substrate, run one with 100 mB of Ethylene and 200 mB of water. This gives eight Substrate and 10 mB of oxygen."],
             "column": process_column(("bio_fuel", "Fuel", "Crush one apple"),
                                      ("juganism_electrolytic_separator", "Split", "Save both gases"),
                                      ("pressurized_reaction_chamber", "React", "Take Substrate below"))},
            {"title": "HDPE Pellets", "icon": f"{MOD}:hdpe_pellets",
             "products": [f"{MOD}:hdpe_pellets"], "text": [
                "Switch a Rotary Condensentrator to Condense. Use its left side for Ethylene gas and take Liquid Ethene from the right.",
                "React one Substrate with 50 mB of that liquid and 10 mB of oxygen. Supply 1,005 JE/t for 60 ticks to make a pellet."],
             "column": process_column(("substrate", "Start", "Substrate and Ethylene"),
                                      ("rotary_condensentrator", "Cool", "Make Liquid Ethene"),
                                      ("pressurized_reaction_chamber", "React", "Take pellets below"))},
            {"title": "HDPE Rod", "icon": f"{MOD}:hdpe_rod", "products": [f"{MOD}:hdpe_stick"], "text": [
                "Four pellets in a square make a rod. Stack two rods to make a stick. Save three pellets per sheet for the Enrichment Chamber."],
             "craft": compact_grid("hdpe_rod")},
            {"title": "HDPE Reinforced Elytra", "icon": f"{MOD}:hdpe_elytra", "text": [
                "Fit five HDPE Sheets and two Atomic Alloys around a pair of Elytra. The reinforced wings have 648 durability.",
                "They keep their name, enchantments and wear. Repair with HDPE Sheets at an anvil. Broken wings need a repair before flying."],
             "craft": compact_grid("hdpe_elytra")},
            {"title": "Recovering hydrogen", "icon": f"{MOD}:charcoal_dust", "text": [
                "Supply water and oxygen to the Reaction Chamber. Eight Sawdust and 25 mB of each make 25 mB of hydrogen. Four logs plus 400 mB of each also yield Charcoal Dust.",
                "With sulfur enabled, one coal or charcoal plus 100 mB of each makes Sulfur Dust and 100 mB of hydrogen. Empty incompatible outputs before changing jobs."]},
            {"title": "Building with gases", "icon": "minecraft:oxidized_copper", "text": [
                "Feed the Injection Chamber a copper block and 200 mB of oxygen to age it by one stage. Use the Enrichment Chamber to reverse a stage. Crush waxed copper to remove the wax.",
                "Vaporize water in a Rotary Condensentrator. Pipe 200 mB of vapor per concrete powder or 1,000 mB per dead coral block into the Injection Chamber."]},
            {"title": "Ancient debris", "icon": "minecraft:ancient_debris", "text": [
                "Enrich one Ancient Debris for two Netherite Scrap. Or crush it first to get three Dirty Netherite Scrap, then enrich each piece.",
                "Infuse four clean scrap with 40 gold. Smelt the Netherite Dust into an ingot. The same infuser accepts Gold Dust and Enriched Gold."]},
            {"title": "Pigment Extractor", "icon": f"{MOD}:pigment_extractor", "text": [
                "Put a cornflower in the input. It gives 768 mB of blue pigment. A blue dye gives 256. JEI lists flowers, dyes and colored building blocks.",
                "Pull pigment from the right with a Pressurized Tube. Store each color in its own Chemical Tank."],
             "craft": compact_grid("pigment_extractor")},
            {"title": "Pigment Mixer", "icon": f"{MOD}:pigment_mixer", "text": [
                "Pipe red and blue pigment into the left and right sides. Each pair of 1 mB portions makes 2 mB of purple.",
                "Pull the blend from the top or bottom. Connect the tube to the left of a Painting Machine. Empty old colors before switching."],
             "craft": compact_grid("pigment_mixer")},
            {"title": "Painting Machine", "icon": f"{MOD}:painting_machine", "text": [
                "Feed a banner, bed, wool, glass or concrete from above. Insert pigment from the left. Collect the recolored item underneath.",
                "To make dye, craft two Sawdust and one clay ball into three Dye Base. Paint each with 256 mB of pigment."],
             "craft": compact_grid("painting_machine")},
            {"title": "Formulaic Assemblicator", "icon": f"{MOD}:formulaic_assemblicator", "text": [
                "Craft a blank Crafting Formula with paper and a Basic Control Circuit. Put it in the Card slot.",
                "Lay out an ordinary recipe in the grid. Try eight cobblestone around an empty center. Press Record to save the furnace recipe."],
             "craft": compact_grid("formulaic_assemblicator")},
            {"title": "Repeating a formula", "icon": f"{MOD}:crafting_formula", "text": [
                "Connect power. Press Once for one batch or Auto to repeat. The first furnace uses the grid. Gray icons show what to supply next.",
                "Shift-click more cobblestone into Supplies or pipe it in from the sides. Collect results and returned containers below. Leave space for every bucket.",
                "Redstone pauses work. Move the card to reuse the recipe elsewhere. Erase clears the card and cancels progress."]},
            {"title": "Reserve supplies", "icon": f"{MOD}:formulaic_assemblicator", "text": [
                "If one ingredient fills both rows, turn Stock on. Record an iron pickaxe. Each group reserves three spaces for iron and two for sticks.",
                "Pipes and shift-click follow the faded samples. A dash closes a slot. Remove orange-marked goods by hand.",
                "Keep the recorded card inserted. Turn Stock off to accept mixed supplies again."]},
            {"title": "Logistical Sorter", "icon": f"{MOD}:logistical_sorter", "text": [
                "Place the wide plate against a chest. Connect the narrow end to an inventory or an item line.",
                "Shift-click a sample. Select its filter to adjust limits or match a whole mod or tag. Hold Shift for steps of eight. "
                "The first match waits for its minimum. Single item ignores limits. Right-click clears. Redstone stops the sorter."],
             "craft": compact_grid("logistical_sorter")},
            {"title": "Sort by tag", "icon": f"{MOD}:logistical_sorter", "text": [
                "Try an oak log. Change Item type to Same mod, then Item tag. Use the arrows to choose #minecraft:logs.",
                "Put specific items before broad filters. The sorter checks each type separately for a minimum batch.",
                "If the tag disappears or no longer fits, routing pauses. Change or clear the highlighted filter."]},
            {"title": "Engineering Guide", "icon": f"{MOD}:juganism_engineering_guide", "text": [
                "Craft this guide with a book and an Infused Alloy. Click Topics to browse. Click a teal corner for a recipe, then Back to return.",
                "Press Ctrl+F. Try Basic Control Circuit, Crafting Pattern or QIO Crafting Terminal. For one circuit, open Your First Power and Your First Circuit."],
             "craft": {"grid": ["minecraft:book", f"{MOD}:infused_alloy"] + [None] * 7,
                       "result": f"{MOD}:juganism_engineering_guide", "count": 1}},
            {"title": "Multiblock Constructor", "icon": f"{MOD}:precision_multiblock_constructor", "text": [
                "Leave two blocks of height. The plan starts behind the machine, level with its base. Preview first.",
                "Choose a Dynamic Tank in Plan. Check counts any blocks already there. Shift-click the missing parts into Supply."],
             "craft": compact_grid("precision_multiblock_constructor")},
            {"title": "Build and repair", "icon": f"{MOD}:precision_multiblock_constructor", "text": [
                "Cable the base or add a charged battery. Each new block costs 5,000 JE. Reading the plan and skipping correct blocks are free.",
                "Build works from the floor up. Stop keeps the work. Check again after changing the site. Clear any red obstructions yourself."]},
            {"title": "Blueprint Table", "icon": f"{MOD}:blueprint_table", "text": [
                "Use any planks for the legs and sides. Put a copper ingot in the centre and three sheets of paper across the top.",
                "Print your plan before using the table to craft a Blueprint Builder. Keep a second table if you want to print more plans."],
             "craft": compact_grid("blueprint_table")},
            {"title": "Blueprint Builder", "icon": f"{MOD}:blueprint_builder", "text": [
                "Print a plan at the Blueprint Table. Place it to set a Survey Stake. Face the Builder toward your stake on the same level, up to eight blocks away.",
                "Load plain blocks and connect a cable or Energy Tablet. Build spends 5,000 JE per new block."],
             "craft": compact_grid("blueprint_builder")},
            {"title": "At the stake", "icon": f"{MOD}:blueprint_table", "text": [
                "Stay within 64 blocks. Supply both halves of a double slab. Matching blocks are free.",
                "Clear obstructions yourself. Fit special blocks by hand, then press Retry. After a pause or reload, the Builder checks the site again from the bottom."]},
            {"title": "Builder supplies", "icon": f"{MOD}:portable_qio_dashboard", "text": [
                "Pause and click Slots only to include adjacent single chests and barrels. Your slots always come first.",
                "Use a Portable QIO Dashboard on the idle Builder to link your frequency. The button shows its number. Click again to return to Slots only."]},
            {"title": "Builder speed", "icon": f"{MOD}:juganism_speed_upgrade", "text": [
                "Click Speed to choose a batch every 20, 10 or 3 ticks. Speed Upgrades in SPD add one block per batch.",
                "Energy Upgrades in ECO save 250 JE per block. Fit up to eight of each. The Builder checks the supply and cost for every block."]},
            {"title": "Upgrade Controller", "icon": f"{MOD}:precision_upgrade_controller", "text": [
                "Connect a cable or add a charged Energy Tablet. Scan looks eight blocks each way, including up and down.",
                "Shift-click upgrades into the vault. Use the small Speed slot to make the controller itself faster."],
             "craft": compact_grid("precision_upgrade_controller")},
            {"title": "One per machine", "icon": f"{MOD}:juganism_speed_upgrade", "text": [
                "Pick Speed, then turn on a row of machines and set it to 1. With three Smelters, Apply hands out three upgrades.",
                "Short on stock? Each machine gets a turn before the nearest gets another. Refill and press Apply again."]},
            {"title": "Collect extras", "icon": f"{MOD}:precision_upgrade_controller", "text": [
                "Lower a managed row to collect spare upgrades. Zero takes them all. Check the red warning before you press Apply.",
                "Shift-click a vault row to take a stack. Stop keeps completed moves. Packed controllers keep supplies and settings. Scan again after moving."]},
            {"title": "Precision Distributor", "icon": f"{MOD}:precision_logistical_distributor", "text": [
                "Push items into the red back. Put barrels or transporters on the three blue sides. No power needed.",
                "One kind leaves at a time. Nine stacks fit. Speed Upgrades cut two seconds to four ticks."],
             "craft": compact_grid("precision_logistical_distributor")},
            {"title": "Splitting a stack", "icon": f"{MOD}:precision_logistical_distributor", "text": [
                "Select a face and adjust its share of 64. Balanced keeps your custom numbers for later.",
                "Wait keeps a batch together. Turn it off to send refused shares elsewhere. Purple takes and sends but never returns its own input." ]},
            {"title": "Sorting a barrel", "icon": f"{MOD}:logistical_sorter", "text": [
                "Try apples and carrots. Copy an apple into the first slot. Apples move every half second. Carrots wait until you turn on Auto-eject.",
                "Choose Single item to meter supplies. Round robin alternates ordinary destinations. A colored button sets a route color for lines with filter lenses.",
                "Set the fallback color separately for unlisted items. A full or blocked apple route leaves the apples in the barrel."]},
            {"title": "Restrictive Transporter", "icon": f"{MOD}:restrictive_transporter", "text": [
                "Run a normal item line to your workshop. Branch through a Restrictive Transporter to a spare barrel.",
                "The spare route takes overflow when ordinary destinations cannot accept the item. This branch moves one item per push."],
             "craft": compact_grid("transmitter/restrictive_transporter")},
            {"title": "Diversion Transporter", "icon": f"{MOD}:diversion_transporter", "text": [
                "Sneak-use the Configurator on each arm to cycle Always, Powered and Unpowered.",
                "Set opposite branches to Powered and Unpowered. Flip a lever to choose a destination. Each gate checks traffic in both directions."],
             "craft": compact_grid("transmitter/diversion_transporter")},
            {"title": "Gauge Dropper", "icon": f"{MOD}:gauge_dropper", "text": [
                "Pick up the dropper in a pump, Separator or chemical machine screen. Left-click a gauge to draw. Right-click a compatible input gauge to return the contents.",
                "It holds up to 16 buckets of one liquid or gas. Sneak-use a port in the world to draw when empty or pour when full."],
             "craft": compact_grid("gauge_dropper")},
            {"title": "Configuration Card", "icon": f"{MOD}:configuration_card", "text": [
                "Sneak-use a Logistical Sorter to save its filters, colors and switches. Use the card on a second sorter to apply the same rules.",
                "Copy diversion gates, heater rates or machine sides too. Matching factories share sides, sorting, redstone and Auto-eject across tiers."],
             "craft": compact_grid("configuration_card")},
            {"title": "Network Reader", "icon": f"{MOD}:network_reader", "text": [
                "Charge on an Energy Cube. Use the reader on a cable, tube, pipe or transporter to see connected sections and the range of transfer rates.",
                "Check a cable for sources, receivers, spare space and the slowest section. A closed face can explain a stalled machine. Inspect private or multiblock stores directly.",
                "Each reading costs 400 JE and covers up to 256 loaded sections. Check a powered face for stored JE. Sneak to read a cube."],
             "craft": compact_grid("network_reader")},
            {"title": "Teleporter Frame", "icon": f"{MOD}:teleporter_frame", "text": [
                "Make an upright ring 3 blocks wide and 4 tall. Use the nine frame blocks and a Teleporter at bottom center.",
                "Keep both spaces inside empty. You can set the floor flush with the top of the controller."],
             "craft": compact_grid("teleporter_frame")},
            {"title": "Teleporter", "icon": f"{MOD}:teleporter", "text": [
                "Give two gates the same private frequency. Feed JE to the departure gate and walk through. Sneak to stand inside.",
                "Open the controller to check the trip cost and destination. A return trip needs power at the far end. Keep both gates loaded."],
             "craft": compact_grid("teleporter")},
            {"title": "Portable Teleporter", "icon": f"{MOD}:portable_teleporter", "text": [
                "Charge it at an Energy Cube. Use it in either hand, pick your frequency, check the destination and press Travel.",
                "The nearest loaded gate in this dimension takes priority. If there is none, you can reach another dimension."],
             "craft": compact_grid("portable_teleporter")},
            {"title": "Quantum Portable Teleporter", "icon": f"{MOD}:quantum_portable_teleporter", "text": [
                "Upgrade a Portable Teleporter. Keep its charge and frequency. Remove capacity modules before crafting.",
                "Store 1 billion JE. Travel to a personal gate for 1%, checked coordinates for 50% or a random safe place for 25%."],
             "craft": compact_grid("quantum_portable_teleporter")},
            {"title": "Checking a landing", "icon": f"{MOD}:quantum_portable_teleporter", "text": [
                "Pick Coordinates and enter X, Y and Z or choose Surface. Here copies your position. Random searches 1,000 to 8,000 blocks away.",
                "Checking is free. Jump within ten seconds. Use Last to check a previous destination again. Protected or unsafe landings cost nothing."]},
            {"title": "Quantum Entangloporter", "icon": f"{MOD}:quantum_entangloporter", "text": [
                "Set two blocks to the same private frequency. Feed items, JE, liquid, chemicals or heat into one.",
                "At the other, choose an output side per row. Receive accepts all sides. Off closes that row."],
             "craft": compact_grid("quantum_entangloporter")},
            {"title": "Free Runners", "icon": f"{MOD}:free_runners", "text": [
                "Step straight up a block. Charge the boots at an Energy Cube to soften falls. Every heart saved costs 100 JE.",
                "Both Energy Tablets contribute their charge. The boots recharge to 64,000 JE."],
             "craft": compact_grid("free_runners")},
            {"title": "Armored Free Runners", "icon": f"{MOD}:free_runners_armored", "text": [
                "Reinforce your boots with steel, diamond dust and bronze. They keep their charge, name and enchantments.",
                "Stepping works on an empty battery. Fall protection needs JE."],
             "craft": compact_grid("free_runners_armored")},
            {"title": "Scuba Mask", "icon": f"{MOD}:scuba_mask", "text": [
                "Fit the mask over your head and wear a Scuba Tank on your chest. Both pieces are needed to breathe underwater.",
                "Split water in an Electrolytic Separator for oxygen."],
             "craft": compact_grid("scuba_mask")},
            {"title": "Scuba Tank", "icon": f"{MOD}:scuba_tank", "text": [
                "Use the tank on oxygen storage to fill it. A full tank holds 24,000 mB, enough for 20 minutes underwater.",
                "Craft with an empty Chemical Tank or one holding up to 24,000 mB of oxygen."],
             "craft": compact_grid("scuba_tank")},
            {"title": "Jetpack", "icon": f"{MOD}:jetpack", "text": [
                "Use on a hydrogen tank to fill. Wear it and hold jump in the air. Each tick of thrust costs 1 mB.",
                "Shift-use in hand to select Normal, Hover, Vector or Off. In Hover, sneak to land."],
             "craft": compact_grid("jetpack")},
            {"title": "Armored Jetpack", "icon": f"{MOD}:jetpack_armored", "text": [
                "The armored pack keeps its fuel and flight mode. Both packs hold 24,000 mB of hydrogen.",
                "Vector follows your aim. Hover holds altitude while fuel lasts. Watch your supply."],
             "craft": compact_grid("jetpack_armored")},
            {"title": "Seismic Vibrator", "icon": f"{MOD}:seismic_vibrator", "text": [
                "Set it on a solid floor with two blocks of headroom. Connect JE at the base. While the piston moves, the reader works in this chunk.",
                "The rig draws 50 JE per tick. Use it empty-handed to check power."],
             "craft": compact_grid("seismic_vibrator")},
            {"title": "Seismic Reader", "icon": f"{MOD}:seismic_reader", "text": [
                "Stand above the spot you want to check. Use a charged reader in the same chunk as a working rig. Each scan costs 250 JE.",
                "Scroll through the layers below you or select Ores. The Y column gives exact heights."],
             "craft": compact_grid("seismic_reader")},
            {"title": "Robit", "icon": f"{MOD}:robit", "text": [
                "Place Robit on a powered Chargepad. Open its pack to toggle Follow and Collect. Home sends it back to the pad.",
                "Place furnace inputs in Smelt for 10,000 JE per item. Cargo stays separate. Empty both, then sneak-use with an empty hand to pack Robit."],
             "craft": compact_grid("robit")},
            {"title": "Paint Robit", "icon": f"{MOD}:robit", "text": [
                "Open your Robit and choose Paint. Point at a finish to preview it, then click to equip it. Press Back to see your cargo.",
                "Have an Allay bring you an item to unlock the winged costume. Your Robit keeps its finish when packed."]},
            {"title": "Digital Miner", "icon": f"{MOD}:digital_miner", "text": [
                "Drain your packed Robit into an Energy Cube before crafting. Clear a 3 by 3 area two blocks tall.",
                "Set depth and radius. Click the filter with an ore block to keep your sample."],
             "craft": compact_grid("digital_miner")},
            {"title": "Quantum Digital Miner", "icon": f"{MOD}:quantum_digital_miner", "text": [
                "Stop a Digital Miner. Sneak-use it with both hands empty to pack its battery, upgrades and output.",
                "Use the packed machine in the center and an empty Ultimate Induction Cell below. Only the owner can place it."],
             "craft": compact_grid("quantum_digital_miner")},
            {"title": "Plan a dig", "icon": f"{MOD}:quantum_digital_miner", "text": [
                "Try Ores / item with an empty cursor for every ore, or hold one block for that type. Configure opens a draft. Set the radius and Y limits. Use Filters to add up to six samples.",
                "Scan estimates the work. Push while stopped and reset, then Start. Scan never loads terrain. An Anchor can fetch missing chunks while mining."]},
            {"title": "Supply the miner", "icon": f"{MOD}:juganism_stone_generator_upgrade", "text": [
                "Feed JE below the center or at the lower sides. Send fill blocks into the top center. Take ores from the upper back.",
                "In Filters, select a plain block in the hotbar and press Fill. A Stone Generator supplies stone or cobblestone for free. Links can use private Quantum or QIO storage. Push to apply."]},
            {"title": "Search for blocks", "icon": f"{MOD}:quantum_digital_miner", "text": [
                "In Configure, use Search without a sample. Try diamond, #iron_ores or @minecraft. Press Enter for the first result or + beside a row.",
                "Survey accepts typed radius and Y limits. Press Enter after each. Push the draft when ready."]},
            {"title": "Backfill by rule", "icon": f"{MOD}:juganism_stone_generator_upgrade", "text": [
                "In Filters, Fill sets the default. Select a plain block and press F by one rule. Pick an empty slot for air. Repeat to restore the default.",
                "The first matching rule wins. Click a rule name to move it first. Feed its numbered slot or supply the top. Orange means a missing block."]},
            {"title": "Filter library", "icon": f"{MOD}:digital_miner_surveyor", "text": [
                "Save up to twelve named lists per player. Library keeps filters, inclusion mode and fill blocks. Use loads a draft without changing the zone or links.",
                "Push applies the draft. Save and Load on a Companion still keep a separate full preset on that device."]},
            {"title": "Miner warnings", "icon": f"{MOD}:quantum_digital_miner", "text": [
                "The wide display turns amber when work stops. For low power, check the JE input. If one tick costs more than the buffer holds, fit Energy Upgrades.",
                "Empty a full output. Supply a missing fill. Check redstone and claims. For an unloaded area, visit it or fit an Anchor while in the dimension."]},
            {"title": "Digital Miner Companion", "icon": f"{MOD}:digital_miner_surveyor", "text": [
                "Sneak-use your miner to link it. Sneak-use a block to sample it. Open the device to control a loaded miner.",
                "Finish a Quantum zone to relocate. Each jump costs 80 million JE from the Companion. Charge it at an Energy Cube."],
             "craft": compact_grid("digital_miner_companion")},
            {"title": "Dimensional Stabilizer", "icon": f"{MOD}:dimensional_stabilizer", "text": [
                "Connect power and choose up to four loaded chunks in the five by five grid. Keep the center selected. North is up.",
                "Start to spend 5,000 JE per chunk each tick. Redstone pauses. Stay in this dimension. Other owners' land is off limits."],
             "craft": compact_grid("dimensional_stabilizer")},
            {"title": "Stone Generator Upgrade", "icon": f"{MOD}:juganism_stone_generator_upgrade", "text": [
                "Fit it beside Natural in the Digital Miner. While paused, choose Stone or Cobblestone to fill each hole.",
                "Removing the upgrade restores the local rock. You keep the mined ore either way."],
             "craft": compact_grid("upgrade/stone_generator")},
            {"title": "Anchor Upgrade", "icon": f"{MOD}:juganism_anchor_upgrade", "text": [
                "Fit it at the bottom right of the Digital Miner. While you are in this dimension, a working miner keeps its own chunk active.",
                "Standard skips distant gaps. Quantum can load one gap at a time. Pause releases both. You can hold four chunks across all workshop anchors."],
             "craft": compact_grid("upgrade/anchor")},
            {"title": "Portable QIO Dashboard", "icon": f"{MOD}:portable_qio_dashboard", "text": [
                "Use it in either hand to open your own network. Pick the same frequency as the Drive Array.",
                "Click the frequency to see capacity or switch. Two dashes mean offline. The dashboard remembers the channel and needs no battery."],
             "craft": compact_grid("portable_qio_dashboard")},
            {"title": "QIO Autocrafter", "icon": f"{MOD}:qio_autocrafter", "text": [
                "Use fresh parts. Right-click the machine with your Portable QIO Dashboard to link it to that frequency.",
                "Power it with a cable or energy item. Add up to eight Energy Upgrades. A redstone signal pauses work."],
             "craft": compact_grid("qio_autocrafter")},
            {"title": "Order a craft", "icon": f"{MOD}:qio_autocrafter", "text": [
                "Store two oak logs in QIO. Find Wooden Pickaxe and click it to check the cost. Press Craft to make the planks, sticks and pick.",
                "The number means new items. Shift-click a recipe for a stack. Surplus and empty buckets go back into QIO.",
                "Only plain materials and standard crafting or stonecutting recipes work. Supply machine-made parts yourself."]},
            {"title": "Check your queue", "icon": f"{MOD}:qio_autocrafter", "text": [
                "Keep the array and crafter loaded. Open Missing and hover each ingredient to see its use. Pin the list to compare recipes.",
                "Jobs wait for stock or space. A job spends the ingredients when it finishes. Cancelling keeps them but costs the power used.",
                "Select a job to cancel it. Clear done frees queue slots. Empty the queue before switching frequencies."]},
            {"title": "Hyper-Dense QIO Drive", "icon": f"{MOD}:qio_drive_hyper_dense", "text": [
                "Holds 128,000 items of up to 256 types. Withdraw everything from each drive before upgrading it.",
                "Look up Plutonium Pellets in the recipe viewer."],
             "craft": compact_grid("qio_drive_hyper_dense")},
            {"title": "Time-Dilating QIO Drive", "icon": f"{MOD}:qio_drive_time_dilating", "text": [
                "Holds 1,048,000 items of up to 1,024 types. Use four empty Hyper-Dense Drives.",
                "The center pellet comes from the Solar Neutron Activator line."],
             "craft": compact_grid("qio_drive_time_dilating")},
            {"title": "Salt from brine", "icon": f"{MOD}:salt", "text": [
                "Run liquid brine through a Rotary Condensentrator set to gas output. Pipe the vapor into a Chemical Crystallizer.",
                "Every 15 mB makes one salt. Pack nine salt into a block or unpack it to get nine back."]},
            {"title": "Reprocessing fuel", "icon": f"{MOD}:reprocessed_fissile_fragment", "text": [
                "Supply one Plutonium Pellet and 200 mB of hydrogen chloride to a Chemical Injection Chamber. Take out four fragments.",
                "A Chemical Oxidizer turns each fragment into 2,000 mB of Fissile Fuel. Pipe it back to a reactor port."]},
            {"title": "Isotopic Centrifuge", "icon": f"{MOD}:isotopic_centrifuge", "text": [
                "Allow two blocks of height and connect JE. The front sends the product out. Feed gas from another side.",
                "Look up Fissile Fuel or Plutonium in the recipe viewer."],
             "craft": compact_grid("isotopic_centrifuge")},
            {"title": "Solar Neutron Activator", "icon": f"{MOD}:solar_neutron_activator", "text": [
                "Place outdoors with clear sky above both blocks. Feed Nuclear Waste from the side. Collect Polonium from the front.",
                "It pauses overnight and needs no JE."],
             "craft": compact_grid("solar_neutron_activator")},
            {"title": "Fission Reactor Casing", "icon": f"{MOD}:fission_reactor_casing", "text": [
                "Begin with a closed 3 by 3 box four blocks tall. Keep every edge solid casing.",
                "Put a Fuel Assembly inside with a Control Rod Assembly on top. Fit four ports in the walls."],
             "craft": compact_grid("fission_reactor/casing")},
            {"title": "Fission Reactor Port", "icon": f"{MOD}:fission_reactor_port", "text": [
                "Sneak-use to cycle the port. Set two to Fuel and Water. Set the others to Steam and Waste.",
                "Open any port to check all four tanks, set a rate and start."],
             "craft": compact_grid("fission_reactor/port")},
            {"title": "Fission Fuel Assembly", "icon": f"{MOD}:fission_fuel_assembly", "text": [
                "Start each column on the inside floor. Stack assemblies, cap each column once and leave other interior cells empty.",
                "Extra assemblies raise the rate limit."],
             "craft": compact_grid("fission_reactor/fuel_assembly")},
            {"title": "Control Rod Assembly", "icon": f"{MOD}:fission_control_rod_assembly", "text": [
                "Cap each fuel column with this JUGANISM block. Leave room for the roof above it.",
                "Output ports send steam to an Industrial Turbine and waste to the processing line."],
             "craft": compact_grid("fission_reactor/control_rod_assembly")},
            {"title": "Reactor Logic Adapter", "icon": f"{MOD}:fission_reactor_logic_adapter", "text": [
                "Replace a flat wall panel. Use an empty hand to choose a mode or check the signal. Sneak-use to cycle. Stop when powered is the default. Activation requires power and manual Start. Disabled ignores redstone.",
                "Insufficient fuel and Critical waste each send a signal of 15 out through the wall. Critical waste starts at 90% full. Attach an Industrial Alarm.",
                "Lost water and full outputs also pause production without spending more fuel."],
             "craft": compact_grid("fission_reactor/logic_adapter")},
            {"title": "Radioactive Waste Barrel", "icon": f"{MOD}:radioactive_waste_barrel", "text": [
                "Stores up to 512,000 mB of one waste type. Use with an empty hand to check.",
                "Raw waste stays for processing. Spent waste clears by 1 mB per minute."],
             "craft": compact_grid("radioactive_waste_barrel")},
            {"title": "SPS Casing", "icon": f"{MOD}:sps_casing", "text": [
                "Build six matching faces seven blocks wide. Each row spans 3, 5, 7, 7, 7, 5, 3 centered blocks.",
                "Use casing along each outline. Fill the panels with Structural Glass and three ports."],
             "craft": compact_grid("sps_casing")},
            {"title": "SPS Port", "icon": f"{MOD}:sps_port", "text": [
                "Give one port a coil, feed a second Polonium gas and sneak-use a third for output.",
                "1,000 mB and 1 billion JE make 1 mB of antimatter. Open a port to check progress."],
             "craft": compact_grid("sps_port")},
            {"title": "Supercharged Coil", "icon": f"{MOD}:supercharged_coil", "text": [
                "Before sealing the SPS, place this against the inside of a port, pointing inward. Leave the rest clear.",
                "Feed that port JE from outside. Empty the Laser before crafting."],
             "craft": compact_grid("supercharged_coil")},
            {"title": "Laser", "icon": f"{MOD}:laser", "text": [
                "Aim at a coil port within 16 blocks. Leave the path clear. Supply JE from behind.",
                "Moves up to 10,000 JE per tick. Redstone pauses the link. Sneak-use on an Energy Cube to drain."],
             "craft": compact_grid("laser")},
            {"title": "Laser Amplifier", "icon": f"{MOD}:laser_amplifier", "text": [
                "Aim one or more Lasers at the sides or back. The front sends a pulse once it has 100,000 JE.",
                "Use a Configurator to select 1M, 10M, 10k or 100k. An Energy Cube can take a pulse in smaller steps."],
             "craft": compact_grid("laser_amplifier")},
            {"title": "Laser Tractor Beam", "icon": f"{MOD}:laser_tractor_beam", "text": [
                "Use an empty, unlocked Personal Chest or Barrel. Put a chest behind the beam and aim a Laser at its side.",
                "Sweeps a clear 16-block line for unreserved drops twice a second. Each pickup uses 250 JE. Redstone pauses it."],
             "craft": compact_grid("laser_tractor_beam")},
            {"title": "Supermassive Drive", "icon": f"{MOD}:qio_drive_supermassive", "text": [
                "Crystallize 1,000 mB of antimatter for the center pellet. Use four empty Time-Dilating Drives.",
                "Holds 16 billion items and 8,192 types in a QIO Drive Array."],
             "craft": compact_grid("qio_drive_supermassive")},
            {"title": "Nucleosynthesizer", "icon": f"{MOD}:antiprotonic_nucleosynthesizer", "text": [
                "Pipe antimatter into the left. Insert a plain item above and collect below.",
                "One coal and 4 mB make a diamond in 1,000 ticks at 100,000 JE per tick. See recipes for other conversions."],
             "craft": compact_grid("antiprotonic_nucleosynthesizer")},
            {"title": "Cardboard Box", "icon": f"{MOD}:cardboard_box", "text": [
                "Shift-use an empty box on a closed single chest, barrel or ordinary solid block. Mine the parcel and place it at its destination.",
                "Shift-use with an empty hand to unpack it and recover the box."],
             "craft": compact_grid("cardboard_box")},
            {"title": "Flamethrower", "icon": f"{MOD}:flamethrower", "text": [
                "Use a hydrogen tank to fill up. Hold use to fire. Sneak and use in the air to switch modes. "
                "Combat targets creatures. Heat smelts loose materials and fires sand, clay or cobblestone in place.",
                "Inferno lights campfires and candles. It leaves buildings and loose items intact. "
                "Carry up to 24,000 mB. Each tick costs 1 mB."],
             "craft": compact_grid("flamethrower")},
            {"title": "Electric Bow", "icon": f"{MOD}:electric_bow", "text": [
                "Bring arrows. Each shot costs 120 JE. Sneak and use the bow to switch to flaming arrows "
                "for 1,200 JE each. A short draw costs nothing if the arrow never leaves the bow.",
                "Your Energy Tablet carries its charge into the bow. Recharge up to 120,000 JE."],
             "craft": compact_grid("electric_bow")},
            {"title": "Atomic Disassembler", "icon": f"{MOD}:atomic_disassembler", "text": [
                "Charge it at an Energy Cube. Shift-use in air to cycle Normal, Slow, Fast and Off.",
                "Normal costs 200 JE a block. Slow costs 80. Fast costs 1,280. Instant breaks cost half."],
             "craft": compact_grid("atomic_disassembler")},
            {"title": "Modification Station", "icon": f"{MOD}:modification_station", "text": [
                "Power the station. Shift-click your suit piece, Meka-Tool, weapon or Magnetizer, then its unit. Use + to install or - to recover one unit for 4,000 JE.",
                "Clear the unit slot before recovering a different type."],
             "craft": compact_grid("modification_station")},
            {"title": "Module Base", "icon": f"{MOD}:module_base", "text": [
                "Combine bronze nuggets, tin ingots and HDPE for two bases. Craft a unit from a base and take it to the Modification Station.",
                "An Energy Unit doubles storage. Up to eight fit per piece."],
             "craft": compact_grid("module_base")},
            {"title": "MekaSuit", "icon": f"{MOD}:mekasuit_helmet", "text": [
                "Use fresh netherite armor and an empty cell. Charge each piece to block damage. The boots also cushion falls.",
                "Helmet units offer solar charging, night vision and underwater breathing."],
             "craft": compact_grid("mekasuit_helmet")},
            {"title": "Meka-Tool", "icon": f"{MOD}:meka_tool", "text": [
                "Upgrade an Atomic Disassembler with an empty cell. Its charge carries over. Fit Excavation units for speed.",
                "Choose Silk Touch or Fortune. Recover one before fitting the other."],
             "craft": compact_grid("meka_tool")},
            {"title": "Meka-Bow", "icon": f"{MOD}:meka_bow", "text": [
                "Build three fiberglass limbs from string and glass panes. Fit them to a riser with HDPE, plutonium and an empty Basic Induction Cell.",
                "Charge the bow. Hold use to draw, then release. Keep special arrows in your offhand."],
             "craft": compact_grid("weapons/meka_bow")},
            {"title": "Energy arrows", "icon": f"{MOD}:module_arrowenergy_unit", "text": [
                "Fit this unit at the Modification Station. Each shot costs 625,000 extra JE and leaves your ammo untouched. Energy arrows vanish after five seconds.",
                "Fit Auto Fire to shoot whenever the bow reaches full draw."],
             "craft": compact_grid("weapons/module_arrowenergy_unit")},
            {"title": "Bow handling", "icon": f"{MOD}:module_drawspeed_unit", "text": [
                "Each Draw Speed Unit saves five ticks from a 20-tick draw. Fit up to three. Arrow Velocity raises flight speed by a quarter.",
                "Fit a Gravity Dampener for a straight shot at full draw. Auto Fire, Gravity and each Draw Speed Unit cost 125,000 JE extra."],
             "craft": compact_grid("weapons/module_drawspeed_unit")},
            {"title": "Meka-Tana", "icon": f"{MOD}:meka_tana", "text": [
                "The blade works even with a flat battery. Fit Sweeping for charged strikes that catch nearby hostile mobs while you stand your ground.",
                "With Teleport installed, sneak-use a ledge with clear space above. The jump costs 500 JE times distance squared."],
             "craft": compact_grid("weapons/meka_tana")},
            {"title": "Meka-Gun", "icon": f"{MOD}:meka_gun", "text": [
                "Hold use in your main hand to pulse a beam up to 20 blocks. Solid walls stop it. Each pulse adds 5 heat. Rest to lose 5 heat per second.",
                "Each Laser Dissipation Unit in a suit deflects a quarter of the beam."],
             "craft": compact_grid("weapons/meka_gun")},
            {"title": "Weapon upgrades", "icon": f"{MOD}:module_attackamplification_unit", "text": [
                "The three weapons start at 625,000 JE and 32 damage. Each Advanced Attack unit adds 16 against mobs. Up to four fit. Weapons cannot harm other players.",
                "Fit Energy units to hold more JE or Looting to improve drops."],
             "craft": compact_grid("weapons/module_attackamplification_unit")},
            {"title": "Magnetizer", "icon": f"{MOD}:magnetizer", "text": [
                "Feed power into a Quantum Entangloporter. Use the Magnetizer, select the same private frequency and switch on. Sneak-use to pause or resume.",
                "Carry it to charge your gear and accessories. All your Magnetizers share a limit of 2,500,000 JE per tick."],
             "craft": compact_grid("weapons/magnetizer")},
            {"title": "Mining a vein", "icon": f"{MOD}:module_vein_mining_unit", "text": [
                "Mine one ore to follow its matching neighbors. Each Vein Mining Unit adds up to eight blocks to the total, including the first.",
                "Every block costs JE. Sneak to take just one. Silk Touch and Fortune apply to the whole vein."],
             "craft": compact_grid("module_vein_mining_unit")},
            {"title": "Shaping a tunnel", "icon": f"{MOD}:module_blasting_unit", "text": [
                "Face a wall of natural stone and mine its center. Each Blasting Unit adds a ring of matching terrain, from 3 x 3 up to 9 x 9.",
                "Look down for a floor. Sneak for one block. Ores and containers stay in place.",
                "Put the tool in an idle Modification Station. Click Blast to change the area or turn it off."],
             "craft": compact_grid("module_blasting_unit")},
            {"title": "Farming with the tool", "icon": f"{MOD}:module_farming_unit", "text": [
                "Use on a clear patch of dirt or grass to till matching blocks. Sneak to make a path. Each unit widens the patch by one ring.",
                "Use on a log to strip just that log. Each changed block costs 10 JE. Set the area with Farm at the Modification Station."],
             "craft": compact_grid("module_farming_unit")},
            {"title": "Shearing", "icon": f"{MOD}:module_shearing_unit", "text": [
                "Fit a Shearing Unit and use the tool on a sheep with wool. One shearing uses 10 JE. A bare sheep costs nothing."],
             "craft": compact_grid("module_shearing_unit")},
            {"title": "Attack Amplification", "icon": f"{MOD}:module_attack_amplification_unit", "text": [
                "Fit up to five units for 4, 8, 16, 24 or 32 extra damage. Each four points cost 2,000 JE per hit.",
                "If the full charge is unavailable the tool deals its normal damage."],
             "craft": compact_grid("module_attack_amplification_unit")},
            {"title": "Tool teleportation", "icon": f"{MOD}:module_teleportation_unit", "text": [
                "Sneak and use the tool while aiming at a distant ledge within 100 blocks. Choose solid ground with two air blocks above it.",
                "Cost scales with distance squared. Ten blocks cost 10,000 JE. Twenty cost 40,000 JE."],
             "craft": compact_grid("module_teleportation_unit")},
            {"title": "Fusion Reactor Frame", "icon": f"{MOD}:fusion_reactor_frame", "text": [
                "Repeat this diamond on all six faces of a five-block cube. Use F for frames and + for panels. Leave the middle 3 x 3 x 3 empty.",
                "..F.. / .F+F. / F+++F / .F+F. / ..F.."],
             "craft": compact_grid("reactor/frame")},
            {"title": "Reactor Glass", "icon": f"{MOD}:reactor_glass", "text": [
                "Use 36 frames for the six rims. The rims share their tips. Fill 26 of the 30 panel spaces with glass. Reserve the rest for two ports, a controller and a Laser Focus Matrix."],
             "craft": compact_grid("reactor/glass")},
            {"title": "Fusion Reactor Port", "icon": f"{MOD}:fusion_reactor_port", "text": [
                "Shift-use one port empty-handed for JE and steam out. Leave another on input. Pipe in D-T Fuel or equal Deuterium and Tritium. Add water if you want steam."],
             "craft": compact_grid("reactor/port")},
            {"title": "Making D-T Fuel", "icon": f"{MOD}:juganism_chemical_infuser", "text": [
                "Separate Heavy Water for Deuterium. Run Lithium gas through a Solar Neutron Activator in sunlight for Tritium.",
                "Mix equal parts in the Chemical Infuser (JUGANISM) or feed both gases directly to the reactor."]},
            {"title": "Laser Focus Matrix", "icon": f"{MOD}:laser_focus_matrix", "text": [
                "Infuse four Gold Dust with 10 carbon for one Hohlraum. Use it on the reactor. Aim a powered Laser straight at the matrix across up to 16 blocks. Supply 1 million JE to prime the first burn."],
             "craft": compact_grid("laser_focus_matrix")},
            {"title": "Fusion Reactor Controller", "icon": f"{MOD}:fusion_reactor_controller", "text": [
                "Place at the center of the roof. Open the panel and start at 2 mB/t for 1 million JE/t. Increase in pairs up to 98 mB/t.",
                "When JE backs up, the reactor saves the fuel."],
             "craft": compact_grid("reactor/controller")},
            {"title": "Fusion Reactor Logic Adapter", "icon": f"{MOD}:fusion_reactor_logic_adapter", "text": [
                "Replace a glass panel. Choose a mode and check the signal with an empty hand. Sneak-use to cycle. Stop when powered pauses the reaction and keeps the starter primed. Activation requires power and manual Start. Disabled ignores redstone.",
                "Insufficient fuel and Ready for ignition send 15 through the outside face. Check fuel, Hohlraum, laser charge and output space before ignition."],
             "craft": compact_grid("reactor/logic_adapter")},
            {"title": "Geothermal Generator Unit", "icon": f"{MOD}:module_geothermal_generator_unit", "text": [
                "Fit up to eight to MekaSuit Pants. Each cuts fire damage by 10% and adds 2,000 JE/t while burning or 10,000 JE/t in lava. You still take damage."],
             "craft": compact_grid("module_geothermal_generator_unit")},
            {"title": "Solar Recharging Unit", "icon": f"{MOD}:module_solar_recharging_unit", "text": [
                "Fit up to eight to your helmet. Each supplies 500 JE/t in open daylight or 100 JE/t in rain. One in clear daylight pays for the Night Vision unit."],
             "craft": compact_grid("module_solar_recharging_unit")},
            {"title": "Hydraulic Propulsion Unit", "icon": f"{MOD}:module_hydraulic_propulsion_unit", "text": [
                "Fit up to four in MekaSuit Boots. Each adds half a block of step height and 25% jump strength. Each jump costs 1,000 JE per unit.",
                "Sneak for normal movement. Empty your Free Runners and Energy Tablets before crafting."],
             "craft": compact_grid("module_hydraulic_propulsion_unit")},
            {"title": "Locomotive Boosting Unit", "icon": f"{MOD}:module_locomotive_boosting_unit", "text": [
                "Fit up to four in MekaSuit Pants. Sprint to move faster by 5, 10, 25 or 50% of base speed.",
                "Moving costs 50, 100, 250 or 500 JE per sprint tick. Empty both Energy Tablets before crafting."],
             "craft": compact_grid("module_locomotive_boosting_unit")},
            {"title": "Gyroscopic Stabilization", "icon": f"{MOD}:module_gyroscopic_stabilization_unit", "text": [
                "Fit one unit in MekaSuit Pants. Mine at normal ground speed while jumping, floating or flying.",
                "Water still slows mining without Aqua Affinity."],
             "craft": compact_grid("module_gyroscopic_stabilization_unit")},
            {"title": "Hydrostatic Repulsor", "icon": f"{MOD}:module_hydrostatic_repulsor_unit", "text": [
                "Fit three units in MekaSuit Pants to remove water resistance in steps of one third.",
                "A fourth unit powers faster swimming for 500 JE per tick. Float normally to save charge."],
             "craft": compact_grid("module_hydrostatic_repulsor_unit")},
            {"title": "Motorized Servo", "icon": f"{MOD}:module_motorized_servo_unit", "text": [
                "Fit up to five units in MekaSuit Pants. Each adds 15 percentage points to sneaking speed.",
                "You still stop at ledges while sneaking."],
             "craft": compact_grid("module_motorized_servo_unit")},
            {"title": "Soul Surfer", "icon": f"{MOD}:module_soul_surfer_unit", "text": [
                "Fit up to three units in MekaSuit Boots for Soul Speed and better footing on slow blocks.",
                "Start with uncharged Free Runners or Armored Free Runners."],
             "craft": compact_grid("module_soul_surfer_unit")},
            {"title": "Frost Walker", "icon": f"{MOD}:module_frost_walker_unit", "text": [
                "Use liquid hydrogen buckets for this unit. Fit one or two in MekaSuit Boots for a temporary ice path.",
                "Walk over still water. The boots leave flowing water and other players' protected land alone."],
             "craft": compact_grid("module_frost_walker_unit")},
            {"title": "Magnetic Attraction", "icon": f"{MOD}:module_magnetic_attraction_unit", "text": [
                "Fit up to four in Boots or Pants. Sneak to pause. Every pull costs 250 JE per item stack.",
                "With both equipped, the stronger powered set pulls. The ranges do not add together."],
             "craft": compact_grid("module_magnetic_attraction_unit")},
            {"title": "Nutritional Injection", "icon": f"{MOD}:module_nutritional_injection_unit", "text": [
                "Craft with an empty Canteen. Fit this unit in a MekaSuit Helmet. Put the helmet in the right slot of a Nutritional Liquifier.",
                "Each missing hunger point uses 50 mB of paste and 20,000 JE. Removing the unit leaves the paste in the helmet."],
             "craft": compact_grid("module_nutritional_injection_unit")},
            {"title": "Jetpack Unit", "icon": f"{MOD}:module_jetpack_unit", "text": [
                "Fit up to four units in Bodyarmor. Use it on a hydrogen tank. Shift-use in air to cycle Normal, Hover, Vector and Off.",
                "Hold jump to climb. Hover holds altitude and sneak descends. Higher levels increase thrust. Each powered tick uses 1 mB."],
             "craft": compact_grid("module_jetpack_unit")},
            {"title": "Gravitational Modulation", "icon": f"{MOD}:module_gravitational_modulating_unit", "text": [
                "Fit this unit in Bodyarmor instead of Jetpack units. Double-tap jump to start or stop flying.",
                "Flight costs 1,000 JE per tick while airborne. Leave spare charge for the trip home."],
             "craft": compact_grid("module_gravitational_modulating_unit")},
            {"title": "Elytra Unit", "icon": f"{MOD}:module_elytra_unit", "text": [
                "Upgrade with a fresh HDPE Elytra. Fit the unit into charged Bodyarmor. Jump during a fall to spread your wings.",
                "Gliding uses 32,000 JE per second. Sneaking or a fueled Jetpack in Hover mode folds the wings."],
             "craft": compact_grid("module_elytra_unit")},
            {"title": "Dosimeter", "icon": f"{MOD}:dosimeter", "text": [
                "Hold it in either hand to check your accumulated dose silently. For a live rate and clicks, switch to a Geiger Counter."],
             "craft": compact_grid("dosimeter")},
            {"title": "Geiger Counter", "icon": f"{MOD}:geiger_counter", "text": [
                "Make one from four lead ingots and a Basic Control Circuit. The original iron recipe works too.",
                "Hold the counter in either hand. Faster clicks mean a stronger field. The lower bar tracks accumulated dose."],
             "craft": compact_grid("geiger_counter")},
            {"title": "Lead Hazmat Mask", "icon": f"{MOD}:juganism_hazmat_mask", "text": [
                "Lead ingots and orange dye make the mask, gown and pants. Use black dye for boots.",
                "Each piece protects one slot. Mix with your other hazmat gear. Keep a counter handy."],
             "craft": compact_grid("hazmat_mask")},
            {"title": "Lead Hazmat Gown", "icon": f"{MOD}:juganism_hazmat_gown", "text": [
                "Wear this on your chest. It provides the same radiation protection as a Hazmat Coverall."],
             "craft": compact_grid("hazmat_gown")},
            {"title": "Lead Hazmat Pants", "icon": f"{MOD}:juganism_hazmat_pants", "text": [
                "Wear these on your legs. Shielding works while worn and takes no JE."],
             "craft": compact_grid("hazmat_pants")},
            {"title": "Lead Hazmat Boots", "icon": f"{MOD}:juganism_hazmat_boots", "text": [
                "Fit the last piece to bring the full set to 90% protection against ordinary nuclear radiation."],
             "craft": compact_grid("hazmat_boots")},
            {"title": "Radiation Shielding", "icon": f"{MOD}:module_radiation_shielding_unit", "text": [
                "Fit one unit per MekaSuit piece. Each protected slot counts as one hazmat piece. The Meka-Tool has no armor slot."],
             "craft": compact_grid("module_radiation_shielding_unit")},
            {"title": "Geiger Unit", "icon": f"{MOD}:module_geiger_unit", "text": [
                "Install in Bodyarmor to hear the counter and see the live radiation meter while keeping both hands free."],
             "craft": compact_grid("module_geiger_unit")},
            {"title": "Dosimeter Unit", "icon": f"{MOD}:module_dosimeter_unit", "text": [
                "Install in Bodyarmor for a quiet dose display. The Geiger meter includes this reading."],
             "craft": compact_grid("module_dosimeter_unit")},
            {"title": "Inhalation Purification", "icon": f"{MOD}:module_inhalation_purification_unit", "text": [
                "Craft with a fresh Lead Hazmat Mask and Scuba Mask. Fit in a MekaSuit Helmet to shorten harmful effects.",
                "Spend 40,000 JE to remove up to nine extra ticks per effect. Helpful effects last as long as usual."],
             "craft": compact_grid("module_inhalation_purification_unit")},
            {"title": "Color Modulation", "icon": f"{MOD}:module_color_modulation_unit", "text": [
                "Install in one MekaSuit piece at a time. Pick up a dye and right-click the armor in your inventory.",
                "Each new shade uses one dye. Remove the unit at the station to restore bare metal."],
             "craft": compact_grid("module_color_modulation_unit")},
            {"title": "Laser Dissipation", "icon": f"{MOD}:module_laser_dissipation_unit", "text": [
                "Drain the Amplifier before crafting. Install one unit per MekaSuit piece to deflect a quarter of a Guardian beam.",
                "A full set protects against the entire beam. Stay clear of the spikes."],
             "craft": compact_grid("module_laser_dissipation_unit")},
            {"title": "Quantum Ore Refinery", "icon": f"{MOD}:ore_refinery_controller", "text": [
                "Build a 10 by 3 floor, four high. Hold the Controller for a guide. It sits one block in from the left front corner.",
                "Or select Ore Refinery on the Constructor. Choose a level, zero to eight Accelerators and an optional Quantum Module."],
             "craft": compact_grid("ore_refinery_controller")},
            {"title": "Refinery frame", "icon": f"{MOD}:ore_refinery_girder", "text": [
                "Use four Pillars at each corner. Front, left to right after the Controller, place Dissolution, Washing, Crystallization, Injection, Purification, Enrichment, Smelting.",
                "Above them put Conveyors, Glass, then Girders. Run Girders around the whole roof."],
             "craft": compact_grid("ore_refinery_girder")},
            {"title": "Refinery ports", "icon": f"{MOD}:ore_refinery_input_port", "text": [
                "Five inputs, at least one Energy Port. Put power on the back. At either end, the bottom center takes items. Send output into a chest.",
                "Sneak-use a Configurator on a back input to cycle Items, Fluids and Gases. Put pipes on ports, never tanks."],
             "craft": compact_grid("ore_refinery_input_port")},
            {"title": "Refinery levels", "icon": f"{MOD}:ore_refinery_tank_oxygen", "text": [
                "Try x2 with JE alone. For x3 pipe in oxygen. Add hydrogen chloride for x4. Add sulfuric acid gas and water for x5.",
                "Always run allows lower tiers down to x2. In Quantum Digital Miner filters, choose Refinery and enable Silk Touch for ore blocks."],
             "craft": compact_grid("ore_refinery_tank_oxygen")},
            {"title": "Sending ingots", "icon": f"{MOD}:ore_refinery_module_quantum", "text": [
                "Place a Quantum Module above or instead of the output. Select your own QIO or Entangloporter frequency on the Controller.",
                "Overflow goes to the Output Port. If both fill, the Controller holds the rest. Empty the destination to resume."],
             "craft": compact_grid("ore_refinery_module_quantum")},
            {"title": "Time Overclockers", "icon": f"{MOD}:basic_time_overclocker", "text": [
                "Feed a Basic unit with JE beside a powered machine. At x16, each busy side costs up to 1,500 JE per tick. Each machine also pays its own costs.",
                "Click a compass face to turn it off. Hover to learn why a face is waiting. Always, High and Low choose a redstone mode."],
             "craft": compact_grid("basic_time_overclocker")},
            {"title": "Faster factories", "icon": f"{MOD}:advanced_time_overclocker", "text": [
                "Advanced reaches x32. Place one between two workshops to serve both. Supply enough JE, ingredients and output space for each.",
                "Extra steps advance production only. Cables, pipes and hoppers still transfer normally. Two clocks cannot boost one machine twice in the same tick."],
             "craft": compact_grid("advanced_time_overclocker")},
            {"title": "Clock targets", "icon": f"{MOD}:elite_time_overclocker", "text": [
                "Elite reaches x64. Try a factory, lit Forge, Ore Refinery, separator, washer or other chemical processor.",
                "Heat generators need fuel. Sunlight and nearby lava give no extra JE. A clock cannot speed up a second clock."],
             "craft": compact_grid("elite_time_overclocker")},
            {"title": "Factory limits", "icon": f"{MOD}:ultimate_time_overclocker", "text": [
                "Ultimate reaches x256. One clock face can accelerate every lane of a factory. Try Slower if the clock drains too quickly.",
                "Skip a stalled lane by fixing its input or clearing the output. At the server limit clocks share the available work."],
             "craft": compact_grid("ultimate_time_overclocker")},
            {"title": "Supraquantum speed", "icon": f"{MOD}:supraquantum_time_overclocker", "text": [
                "Starts at x16. Faster steps up to x1024. At full speed budget up to 102,300 JE per busy side per tick.",
                "Can ripen wheat, carrots, potatoes, beets, cocoa, berries and nether wart. Cactus and cane need room to grow."],
             "craft": compact_grid("supraquantum_time_overclocker")},
            {"title": "Digital Overclocker", "icon": f"{MOD}:quantum_digital_time_overclocker", "text": [
                "Leave a 3 by 3 space two high. Config sets radius and world heights. Add a block, #minecraft:crops or @jugcraft, then choose Monitor and Start.",
                "Boosts nearby matches at x16. Stop to edit. Use Cable only or pick a private Quantum frequency. Rescan after moving machines."],
             "craft": compact_grid("quantum_digital_time_overclocker")},
            {"title": "CNC Rolling Mill", "icon": f"{MOD}:cnc_rolling_mill", "text": [
                "Running cable? Feed copper or aluminum ingots from above. Each ingot rolls into two wires. Silver makes three.",
                "Take wire from the bottom. Allow 50 JE/t for ten seconds per ingot. Upgrade to a Rolling Mill Factory for more lanes."],
             "craft": compact_grid("cnc_rolling_mill")},
            {"title": "CNC Lathe", "icon": f"{MOD}:cnc_lathe", "text": [
                "Use two empty, uncharged Robits in the grid. One steel ingot turns into two Rebar. A Steel Plate makes a Steel Shaft Blank.",
                "Feed four HDPE Pellets to turn a rod. Run two rods through again for one HDPE Stick."],
             "craft": compact_grid("cnc_lathe")},
            {"title": "CNC Stamper", "icon": f"{MOD}:cnc_stamper", "text": [
                "Fit a Plate Die on the left, then drop an ingot in from above. Collect plates underneath. The die stays in place.",
                "A Rod Die turns steel into shaft blanks. With a Beam Die, seven steel ingots make six Steel I-Beams."],
             "craft": compact_grid("cnc_stamper")},
            {"title": "Presser", "icon": f"{MOD}:presser", "products": [f"{MOD}:reflector"], "text": [
                "Use the Stamper in this grid. For a Reflector, load three Silver Ingots on the left, three HDPE Sheets beside them and three glass panes in the main slot.",
                "Hoppers send both feeds in through the sides. Supply panes from the top and collect Reflectors underneath."],
             "craft": compact_grid("presser")},
            {"title": "Print circuits", "icon": f"{MOD}:jimta_printed_silicon", "text": [
                "Crush sand for one Silicon or enrich Certus Quartz Dust for two. Put the Inscriber Silicon Press in a CNC Stamper and feed in Silicon.",
                "Collect Printed Silicon below. Keep the press for the next batch."]},
            {"title": "Network chips", "icon": f"{MOD}:jimta_calculation_processor", "text": [
                "Stamp a Certus Quartz Crystal with an Inscriber Calculation Press. Load the Printed Calculation Circuit into a Presser from above.",
                "Add redstone dust and Printed Silicon at the sides. For Logic, stamp gold with its own press. For Engineering, stamp a diamond."]},
            {"title": "Silver backing", "icon": f"{MOD}:enriched_silver", "text": [
                "Already processing Silver Dust? Enrich three clean dust in the Enrichment Chamber. Put the three Enriched Silver in the first feed of the Presser.",
                "Use the same three panes and three HDPE Sheets. This makes one Reflector without smelting any silver."]},
            {"title": "Workshop dolls", "icon": f"{MOD}:modeler_doll", "text": [
                "Place 64 solid UU-Matter in the Osmium Compressor input. Leave the feed slot empty.",
                "Pipe in 200 mB of UU-Matter gas to make a TedXenon Doll. For a LostMyself Doll, pipe in 200 mB of Antimatter from the SPS instead. Both dolls sit on a shelf."]},
            {"title": "Press circuits", "icon": f"{MOD}:basic_pressing_factory", "text": [
                "For two Advanced Circuits, feed three Silver Wire and one Invar Ingot from the sides. Drop two Basic Circuits in from above.",
                "For a Processor, switch to one Advanced Circuit and a gold ingot. Feed four Microchips through the top."],
             "craft": compact_grid("factory/basic/pressing")},
            {"title": "Nine at a time", "icon": f"{MOD}:ultimate_pressing_factory", "text": [
                "Each Presser lane needs its own share of both feeds. Stock 27 panes, 27 sheets and 27 silver for nine Reflectors.",
                "A Stamper shares a single die across all nine lanes. Mix metals with a Plate Die to stamp different plates at once."],
             "craft": compact_grid("factory/ultimate/pressing")},
            {"title": "Planting Station", "icon": f"{MOD}:planting_station", "text": [
                "Leave two blocks of height. Run power and a Pressurized Tube to the base. Feed seeds through the roof.",
                "One wheat seed and 200 mB of nutrient gas grow five wheat in ten seconds. Check the second output for seeds."],
             "craft": compact_grid("planting_station")},
            {"title": "Indoor harvest", "icon": f"{MOD}:planting_station", "text": [
                "Try a Cascading Archwood Sapling for six logs or a Magebloom Seed for three blooms. For the kitchen, plant tomatoes, rice, cabbage or lettuce.",
                "Each batch uses 200 mB of nutrient gas. Check JEI for the crops available in your world."]},
            {"title": "Kitchen cuts", "icon": f"{MOD}:precision_sawmill", "text": [
                "With Agriculture enabled, put a raw chicken in the Precision Sawmill for two Chicken Cuts. Leave room in the second slot for bone meal.",
                "Try cod, salmon, ham and mutton too. A Sawing Factory can split the work across several lanes."]},
            {"title": "More lanes", "icon": f"{MOD}:basic_dissolving_factory", "text": [
                "Use Basic, Advanced, Elite and Ultimate Tier Installers in order. Your machine keeps its stock, power and work in progress.",
                "Split shares full batches between empty lanes. Turn it off to keep separate stacks. Hover a lane to see why it stopped."],
             "craft": compact_grid("factory/basic/dissolving")},
            {"title": "Shared tanks", "icon": f"{MOD}:basic_washing_factory", "text": [
                "Feed one ore type at a time. The Dissolving Factory shares a slurry outlet. A different metal will wait until you drain it.",
                "Pipe dirty slurry to the left of the Washer and water to its back. Send clean slurry to a Crystallizing Factory."],
             "craft": compact_grid("factory/basic/washing")},
            {"title": "Food by the stack", "icon": f"{MOD}:basic_liquifying_factory", "text": [
                "Feed ordinary food from above. Collect bowls or bottles from below. Each lane has its own return slot.",
                "Fill a Canteen in the right slot or pipe paste out the back. Redstone pauses the line."],
             "craft": compact_grid("factory/basic/liquifying")},
            {"title": "Chemical factories", "icon": f"{MOD}:basic_pressurised_reacting_factory", "text": [
                "Upgrade the Reaction Chamber, Oxidizer, Pigment Extractor and Painting Machine the same way. Leave the same sides free for pipes.",
                "Keep two blocks of height for a Centrifuging Factory. Install a tier on either half."],
             "craft": compact_grid("factory/basic/pressurised_reacting")},
            {"title": "Large machines", "icon": f"{MOD}:large_chemical_infuser", "text": [
                "Aim at the middle of a clear 3 by 3 floor. Leave three blocks of height. A Large Separator needs only two.",
                "Pipe both gases into opposite sides. Draw product from the front, back, roof or floor. Use JEI to check the order."],
             "craft": compact_grid("large_chemical_infuser")},
            {"title": "Advanced electrolysis", "icon": f"{MOD}:advanced_electrolysis_core", "text": [
                "Make two cores. Use both in the Large Electrolytic Separator with a fresh Robit and empty tanks.",
                "Each powered large processor starts at four operations a tick. Fit Speed Upgrades to raise the limit."],
             "craft": compact_grid("advanced_electrolysis_core")},
            {"title": "Large Separator", "icon": f"{MOD}:large_electrolytic_separator", "text": [
                "Use a Mechanical Pipe for water or brine. Pull gases from the two sides with Pressurized Tubes.",
                "Each tank holds 24 million mB. Leave room for both products or set an outlet to vent."],
             "craft": compact_grid("large_electrolytic_separator")},
            {"title": "Large Pigment Mixer", "icon": f"{MOD}:large_pigment_mixer", "text": [
                "Feed the two colors from opposite sides. Black and white make gray. Pipe the result to a Painting Factory.",
                "Each inlet holds 10 million mB. The mixed color tank holds twice as much."],
             "craft": compact_grid("large_pigment_mixer")},
            {"title": "Large Rotary", "icon": f"{MOD}:large_rotary_condensentrator", "text": [
                "Keep gas on the left and liquid on the right. Start with liquid and power to make vapor.",
                "Press Reverse to condense the gas again. Neither tank empties when you change direction."],
             "craft": compact_grid("large_rotary_condensentrator")},
            {"title": "Large solar array", "icon": f"{MOD}:large_solar_neutron_activator", "text": [
                "Feed lithium vapor to make tritium, or nuclear waste to make polonium. Use Pressurized Tubes.",
                "Each sunlit roof panel adds a batch each tick. Covering one panel leaves eight working. Needs daylight and no JE."],
             "craft": compact_grid("large_solar_neutron_activator")},
            {"title": "Bulk synthesis", "icon": f"{MOD}:large_antiprotonic_nucleosynthesizer", "text": [
                "Supply antimatter on the left and items from above. A full batch of 64 coal needs 256 mB of antimatter and 6.4 million JE each tick.",
                "Add items before power. Once work starts, extra items wait for the next batch. Collect from below."],
             "craft": compact_grid("large_antiprotonic_nucleosynthesizer")},
            {"title": "Make nutrient gas", "icon": f"{MOD}:juganism_chemical_dissolution_chamber", "text": [
                "Turn food into paste in a Nutritional Liquifier. Vaporize the paste in a Rotary Condensentrator.",
                "Feed the Dissolution Chamber four Bio Fuel and 400 mB of vapor. Two batches supply one harvest."],
             "craft": compact_grid("chemical_dissolution_chamber")},
            {"title": "Workshop Recycler", "icon": f"{MOD}:recycler", "text": [
                "A block of dirt, grass or stone has a 17% chance to yield Workshop Scrap. Substrate has a 43% chance. Each try uses 10,000 JE.",
                "Compress 64 Workshop Scrap with an osmium ingot for a Scrap Box."],
             "craft": compact_grid("recycler")},
            {"title": "Collect unstable gas", "icon": f"{MOD}:ambient_gas_collector", "text": [
                "Leave air directly over the Ambient Gas Collector. Connect power and pull gas from below through a Pressurized Tube.",
                "A full 10,000 mB tank supplies one Empty Crystal. A single collector takes about 2 hours 38 minutes."],
             "craft": compact_grid("ambient_gas_collector")},
            {"title": "Make UU-Matter", "icon": f"{MOD}:uu_matter", "products": [f"{MOD}:uu_matter"], "text": [
                "Put 64 Scrap Boxes in a Reaction Chamber with 10 buckets each of unstable gas and liquid D-T fuel. Drain the nuclear waste.",
                "Synthesize 64 Empty Crystals with 2 mB of antimatter for one UU-Matter. Oxidize it for 500 mB of UU gas."]},
            {"title": "Copy a sample", "icon": f"{MOD}:replicator", "text": [
                "Keep a plain sample in the Replicator. Each ingot costs 5 mB of UU, logs cost 4, and ores, stones and planks cost 1. Feed solid UU or pipe gas.",
                "Supply 102,400 JE/t per lane. One copy takes ten seconds."],
             "craft": compact_grid("replicator")},
            {"title": "Fluid Replicator", "icon": f"{MOD}:fluid_replicator", "text": [
                "Feed UU gas from the left. Pipe a bucket of water or lava into the back as a permanent sample.",
                "Pull from the right. Each 1 mB of UU makes 500 mB. Use a Gauge Dropper to change samples."],
             "craft": compact_grid("fluid_replicator")},
            {"title": "Chemical Replicator", "icon": f"{MOD}:chemical_replicator", "text": [
                "Pipe 1 mB of the gas you want to copy into the back. Supply UU gas from the left and pull copies from the right.",
                "1 mB of UU makes 100 mB of fissile fuel. 249 mB of UU makes 1 mB of antimatter."],
             "craft": compact_grid("chemical_replicator")},
            {"title": "Colored HDPE", "icon": f"{MOD}:white_hdpe_block",
             "products": [f"{MOD}:orange_hdpe_block", f"{MOD}:gray_hdpe_block"], "text": [
                "Put one dye between four HDPE Sheets to make four building blocks. Surround the same dye with eight sheets for eight clear blocks.",
                "Use the Painting Machine for Aqua and Dark Red. Supply the same shape in a different color plus the destination pigment."],
             "craft": compact_grid("additions/plastic/block/white")},
            {"title": "HDPE Fences", "icon": f"{MOD}:orange_hdpe_fence", "text": [
                "Use two HDPE Rods between four matching blocks for three fences. Reverse rods and blocks for a gate.",
                "Place posts one block apart diagonally to turn a corner. Gates open by hand or redstone."],
             "craft": compact_grid("additions/plastic/fence/orange")},
            {"title": "HDPE Roads", "icon": f"{MOD}:gray_hdpe_road", "text": [
                "Run HDPE blocks through the Enrichment Chamber or surround a slimeball with four blocks to make Slick HDPE. Sandwich a row of slick blocks between sand.",
                "Walk onto the road for a speed boost. Crouch to avoid it. The road leaves parked carts and standing players in place."],
             "craft": compact_grid("additions/plastic/road/gray")},
            {"title": "Glow Panels", "icon": f"{MOD}:yellow_glow_panel", "text": [
                "Attach two slim lights to walls, floors or ceilings. Break the support to get the panel back.",
                "For glowing stairs or slabs, first combine three matching HDPE blocks with glowstone dust."],
             "craft": compact_grid("additions/glow_panel/yellow")},
            {"title": "Lift Balloons", "icon": f"{MOD}:aqua_balloon", "text": [
                "Craft a Lift Balloon with leather, string and dye. For Aqua or Dark Red, repaint another balloon with 256 mB of pigment.",
                "Use to release. Sneak-use a fence or a clear post to tie it. Try this on a cow for a short lift off the ground. Hit the balloon to pop it."]},
            {"title": "Walkie-Talkie", "icon": f"{MOD}:walkie_talkie", "text": [
                "Use to open the dial. Choose channel 1 through 9 to listen. Carry a powered radio in your inventory. Sneak-use to toggle power without losing your channel.",
                "Hold the radio and press Enter to send text or use /radio say. Anyone tuned to that channel can read it."],
             "craft": compact_grid("additions/walkie_talkie")},
            {"title": "Obsidian TNT", "icon": f"{MOD}:obsidian_tnt", "text": [
                "Use in open ground. This charge has a five-second fuse and a much wider blast than ordinary TNT. Keep well clear.",
                "Land claims and protected towns block ignition. The world's TNT rule still applies."],
             "craft": compact_grid("additions/obsidian_tnt")},
            {"title": "Dictionary", "icon": f"{MOD}:dictionary", "text": [
                "Use on a block to see its ID and tags in chat. To inspect an item instead, hold it in your other hand and use the Dictionary in air.",
                "Compare two materials to find shared tags for recipes that accept substitutes."],
             "craft": compact_grid("dictionary")},
            {"title": "Teleportation Core", "icon": f"{MOD}:teleportation_core", "text": [
                "Surround a diamond with gold, atomic alloys and ender pearls. The core links machines over a distance.",
                "For wireless storage, start with a QIO Drive Array, a drive and a dashboard."],
             "craft": compact_grid("teleportation_core")},
            {"title": "QIO Drive Array", "icon": f"{MOD}:qio_drive_array", "text": [
                "Craft with an empty Personal Chest or Barrel. Open the array and shift-click a drive into one of twelve bays.",
                "Click F1 to see all 16 private frequencies. Choose one or name the current one and press Save. Only loaded arrays share stock."],
             "craft": compact_grid("qio_drive_array")},
            {"title": "QIO Drive", "icon": f"{MOD}:qio_drive_base", "text": [
                "Each drive holds 16,000 items across 128 types. Named items count separately.",
                "Eject a drive to carry your stock. A filled drive stays bound to you. Put it back in your array to use it again."],
             "craft": compact_grid("qio_drive_base")},
            {"title": "QIO Dashboard", "icon": f"{MOD}:qio_dashboard", "text": [
                "Match the array frequency. Shift-click inventory items to store them. Sort by name, count, ID or mod.",
                "Search by name, ID, tag (#minecraft:logs) or family (@JugFactory). Use the focus icon to start typing on open.",
                "Click a result for a stack, right-click for one or shift-click to move a stack straight to your inventory."],
             "craft": compact_grid("qio_dashboard")},
            {"title": "Craft in QIO", "icon": f"{MOD}:portable_qio_dashboard", "text": [
                "Both dashboards have three crafting grids. Click 1, 2 or 3 to switch recipes. Ingredients stay in each grid until you close the dashboard.",
                "With JEI, open a crafting recipe and press + to fill the current grid. Shift-click + for a batch.",
                "Turn Refill on to replace spent ingredients from QIO. Shift-click the result to make up to a stack.",
                "To QIO stores the current grid. Take back moves it to your inventory. Anything that cannot fit stays put."]},
            {"title": "QIO Importer", "icon": f"{MOD}:qio_importer", "text": [
                "Attach to a chest to move its contents into QIO. Shift-click a sample to limit imports to that item. Right-click the filter to clear it.",
                "Choose the frequency and start transfers. A redstone signal pauses imports."],
             "craft": compact_grid("qio_importer")},
            {"title": "QIO Exporter", "icon": f"{MOD}:qio_exporter", "text": [
                "Attach to a container or Logistical Transporter. Choose a frequency. Shift-click an item to copy its filter.",
                "Use Round robin to alternate pipe destinations. Start transfers. A new filter or frequency pauses the exporter."],
             "craft": compact_grid("qio_exporter")},
            {"title": "QIO Redstone Adapter", "icon": f"{MOD}:qio_redstone_adapter", "text": [
                "Shift-click a sample to count that item. Leave the filter empty to count all stock.",
                "Choose a threshold and switch between At least and Below. The signal turns off when there are no drives."],
             "craft": compact_grid("qio_redstone_adapter")},
        ] + workshop_parts()},
        {"title": "Materials", "icon": f"{MOD}:bronze_ingot", "pages": [
            ores_page(),
            block_page("prospector", TOOLS["prospector"]),
            machine_page("deposit_drill"),
            machine_page("ore_drill"),
            {"title": "Ore Processing", "icon": f"{MOD}:tin_dust", "text": [
                "Smelting an ore gives one ingot.",
                f"Crushing or pulverizing it first gives {ORE_PROCESSING_MULTIPLIER}.",
                f"Washing it, then pulverizing the washed ore, gives {ORE_WASHING_MULTIPLIER}.",
                f"Dissolving it in sulfuric acid in the chemical reactor gives {ORE_LEACHING_MULTIPLIER} washed ores: "
                f"{ORE_LEACHING_MULTIPLIER} ingots.",
                "Pulverizing ore sometimes gives a second metal's dust: " + ", ".join(
                    f"{a} gives {b}" for a, (b, _) in list(BYPRODUCTS.items())[:6]) + "."]},
            {"title": "Parts", "icon": f"{MOD}:bronze_gear", "text": [
                "Plates (Metal Press): " + ", ".join(COMPONENTS["plate"]) + ".",
                "Gears (four plates): " + ", ".join(COMPONENTS["gear"]) + ".",
                "Wires (Wire Drawer): " + ", ".join(COMPONENTS["wire"]) + ".",
                "Every part works with other mods' parts through c: tags."]},
        ]},
        {"title": "Power", "icon": f"{MOD}:heat_generator", "pages":
            [machine_page(m) for m in ("coal_generator", "solar_panel", "steam_generator", "geothermal_generator",
                                       "wind_turbine", "battery_box", "advanced_solar_panel")]
            + [block_page(c, CABLES[c]["display"]) for c in CABLES]
            + [block_page(b, KINETIC_BLOCKS[b]["display"]) for b in ("steam_engine",)]
            + [machine_page("large_steam_engine")]
            + [block_page(b, KINETIC_BLOCKS[b]["display"]) for b in ("hand_crank", "iron_shaft", "brass_gearbox",
                                                                     "belt_pulley")]
            + [block_page("belt", TOOLS["belt"])]
            + [block_page(b, KINETIC_BLOCKS[b]["display"]) for b in ("dynamo", "electric_motor", "magnet_dynamo",
                                                                     "magnet_motor", "flywheel")]
            + [block_page(b, KINETIC_BLOCKS[b]["display"]) for b in ("solar_tracker", "heliostat", "solar_receiver")]},
        {"title": "Processing", "icon": f"{MOD}:juganism_crusher", "pages":
            [machine_page(m) for m in ("electric_furnace", "crusher", "alloy_smelter", "metal_press", "wire_drawer",
                                       "circuit_assembler", "arc_furnace_controller", "auto_crafter")]},
        {"title": "Ore Processing", "icon": f"{MOD}:pulverizer", "pages":
            [machine_page(m) for m in ("pulverizer", "ore_washer", "sieve", "sawmill")]},
        {"title": "Pharmacology", "icon": f"{MOD}:caffeine_drink", "pages": pharmacology.handbook_pages()},
        {"title": "Steel", "icon": f"{MOD}:steel_ingot", "pages":
            [machine_page(m) for m in ("coke_oven", "steel_foundry")]
            + [block_page(b, TOOL_BLOCKS[b]["display"]) for b in TOOL_BLOCKS]
            + [block_page(t, POWERED_TOOLS[t]) for t in POWERED_TOOLS]
            + [block_page(m, UPGRADE_MODULES[m][0]) for m in UPGRADE_MODULES]
            + gear_pages()},
        {"title": "Fluids", "icon": f"{MOD}:fluid_tank", "pages":
            [block_page(p, PIPES[p]["display"]) for p in ("bronze_fluid_pipe", "steel_fluid_pipe", "fluid_valve",
                                                          "fluid_filter")]
            + [block_page(b, FLUID_BLOCKS[b]["display"]) for b in ("fluid_tank", "electric_pump", "heavy_pump")]
            + [{"title": "Joined Tanks and Gauges", "icon": f"{MOD}:tank_gauge", "text": [
                "Tinplate and glass tanks touching face to face join into one tank of one fluid, up to 64 of them. "
                "They fill from the bottom and drain from the top; pipes, buckets and comparators see the whole group.",
                "A glass tank (four borosilicate glass in a steel frame) shows the fluid inside it.",
                "Hang a tank gauge on the side of any tank or machine: its sight glass shows how full it is in "
                "eighths. Right-click it to read the fluid and amount; a comparator reads it too."]}]},
        {"title": "Oil", "icon": f"{MOD}:crude_oil_bucket", "pages": [
            {"title": "Crude Oil", "icon": f"{MOD}:crude_oil_bucket", "text": [
                "Crude oil lies in hidden reservoirs under some Overworld chunks. The prospector reports Oil (pumpable) "
                "and Shale oil (needs fracking) under the 3x3 chunks around you.",
                "It is a thick, slow fluid that never makes new sources, so every reservoir runs dry in the end.",
                "Pipes, pumps and tanks carry it like water; refineries turn it into fuels."]},
            machine_page("pumpjack"),
            machine_page("distillation_tower"),
            machine_page("catalytic_cracker"),
            machine_page("fracking_rig"),
            machine_page("flowback_treatment_unit"),
            {"title": "Fuel Values", "icon": f"{MOD}:diesel_bucket", "text": [
                "What a bucket is worth: diesel 256,000 JE (diesel generator) or KE (diesel engine); heavy fuel oil "
                "128,000; gasoline 384,000 and refinery gas 192,000 (gas turbine). Bioethanol from crops: 192,000 in "
                "the gas turbine, 256,000 KE in the advanced engine.",
                "Refined all the way, a bucket of crude oil gives about 525 mB of diesel, 293 mB of gasoline and 183 mB "
                "of gas: about 282,000 JE, for about 40,000 JE of pumping and refining.",
                "Oil never comes back: every reservoir runs dry."]},
            machine_page("diesel_generator"),
            machine_page("gas_turbine"),
            machine_page("polymerization_reactor"),
            machine_page("diesel_engine"),
            machine_page("advanced_engine"),
            machine_page("hydrotreater"),
            {"title": "Premium Fuels", "icon": f"{MOD}:premium_diesel_bucket", "text": [
                "Premium diesel burns a quarter better: 320,000 JE a bucket in the diesel generator, 320,000 KE in the "
                "diesel engine and 400,000 KE in the advanced engine.",
                "Premium gasoline: 448,000 JE a bucket in the gas turbine (gasoline and bioethanol apart give 364,800) "
                "and 512,000 KE in the advanced engine.",
                "Hydrotreating pays best with the electrolytic cell's spare hydrogen. Its hydrogen sulfide goes to the "
                "chemical reactor: 200 mB make a sulfur dust, so oil becomes a source of sulfur for the acids."]},
            machine_page("heat_recovery_unit"),
            {"title": "Asphalt", "icon": f"{MOD}:asphalt", "text": [
                "Eight gravel around an asphalt binder (heavy fuel oil boiled in the distillation tower) make eight "
                "asphalt.",
                "Walking on asphalt, its slabs or road line is 1.3 times as fast. Three asphalt make six slabs.",
                "Four asphalt and a yellow dye make four road line blocks; the dashed line points the way you face "
                "when you place it."],
             "craft": {"grid": ["minecraft:gravel"] * 4 + [f"{MOD}:asphalt_binder"] + ["minecraft:gravel"] * 4,
                       "result": f"{MOD}:asphalt", "count": 8}},
            {"title": "Cracking Catalyst", "icon": f"{MOD}:cracking_catalyst", "text": [
                "Bauxite (alumina) and sand (silica) with a nickel ingot make four. The catalytic cracker uses one for "
                "each bucket of heavy fuel oil it cracks or naphtha it reforms."], "craft": craft("cracking_catalyst")},
        ]},
        {"title": "Chemistry", "icon": f"{MOD}:brine_bucket", "pages": [
            {"title": "Industrial Chemistry", "icon": f"{MOD}:salt", "text": [
                "Salt, sulfur, phosphate and bauxite get their real uses here.",
                "Dissolve salt in water to make brine (chemical reactor), then split it in the electrolytic cell into "
                "chlorine, hydrogen and lye. Gases live only in tanks, pipes and gas cylinders."]},
            machine_page("electrolytic_cell"),
            form_page("electrolytic_separator"),
            form_page("bulk_electrolytic_separator"),
            machine_page("chemical_reactor"),
            form_page("chemical_oxidizer"),
            form_page("bulk_chemical_oxidizer"),
            form_page("industrial_fermenter"),
            form_page("bulk_fermenter"),
            form_page("bulk_chemical_reactor"),
            form_page("anaerobic_digester"),
            form_page("coal_gasifier"),
            form_page("gas_cleanup_rack"),
            machine_page("fuel_cell"),
            form_page("gas_burning_generator"),
            form_page("large_gas_burning_generator"),
            form_page("bio_generator"),
            form_page("large_bio_generator"),
            form_page("combined_cycle_power_plant"),
            machine_page("electroplating_bath"),
            {"title": "Rubber", "icon": f"{MOD}:rubber", "text": [
                "Crack a bucket of naphtha in the chemical reactor: 500 mB of butadiene. The polymerization reactor "
                "turns 500 mB of butadiene into four synthetic rubber.",
                "Rubber and string make two belts. A steel plate faced with rubber cuts into four gaskets, and "
                "gasketed steel pipe comes four to a steel plate pair, without a bronze pipe."],
             "craft": craft("gasket")},
            {"title": "Glass Chemistry", "icon": f"{MOD}:borosilicate_glass", "text": [
                "Tincal, natural borax, crusts the sand of deserts and badlands; mine it for 1-3 borax.",
                "Two sand and a borax melt into two borosilicate glass in the alloy smelter; the wire drawer pulls "
                "each into four optical fibre, which can carry a processor's signals instead of gold.",
                "Iron and borax make ferroboron; a rare earth oxide with ferroboron gives two neodymium magnets, "
                "twice the old recipe."]},
            {"title": "Plastic Blocks", "icon": f"{MOD}:light_blue_plastic", "text": [
                "Eight plastic sheets around a dye make eight plastic blocks of that colour, in all sixteen dye "
                "colours.",
                "They are smooth, bright building blocks, as hard as concrete; mine them with a pickaxe."]},
            {"title": "Chlorine and Lye", "icon": f"{MOD}:pvc_resin", "text": [
                "PVC: the synthesis converter joins 250 mB of refinery gas and 250 mB of chlorine into 250 mB of vinyl "
                "chloride; the polymerization reactor turns 500 mB of it into four PVC resin, and the metal press "
                "makes two plastic sheets from each.",
                "Soap: boil two rotten flesh in 250 mB of lye in the chemical reactor for four bars. Use a bar to "
                "wash every status effect off, as milk does."]},
            {"title": "Nitrogen Chemistry", "icon": f"{MOD}:nitric_acid_bucket", "text": [
                "Air is four parts nitrogen to one of oxygen. The air separation unit splits it; hydrogen comes from "
                "the electrolytic cell.",
                "The synthesis converter joins hydrogen and nitrogen into ammonia, and burns ammonia in oxygen over "
                "water into nitric acid.",
                "Ammonia and phosphate make fertilizer (six for two phosphate, against four with sulfuric acid). "
                "Nitric acid etches eight microchips per wafer with 50 mB of acid; sulfuric makes four with 100 mB."]},
            machine_page("air_separation_unit"),
            machine_page("synthesis_converter"),
            form_page("chemical_infuser"),
            form_page("bulk_chemical_infuser"),
            machine_page("ammonia_chiller"),
            machine_page("cryogenic_liquefier"),
            {"title": "Gas Cylinders", "icon": f"{MOD}:gas_cylinder", "text": [
                "A gas cylinder carries 8 buckets of one gas: hydrogen to a far-off fuel cell, ammonia to a chiller, "
                "oxygen or nitrogen into the field.",
                "Use it on a tank, gas holder, pipe or machine to fill it from there; sneak and use it to empty it "
                "back. Its bar shows how full it is.",
                "Used in the air with a scuba tank or a pneumatic grapple in the other hand, it tops that up with "
                "oxygen or nitrogen."]},
            {"title": "Grenades", "icon": f"{MOD}:grenade", "text": [
                "Two cotton in 250 mB of nitric acid in the chemical reactor make two guncotton.",
                "Two steel plates, a guncotton and an iron nugget make four grenades. Throw one with right-click; it "
                "goes off where it hits.",
                "The blast hurts living things within 4 blocks, up to eight hearts at the centre, and walls shield "
                "from it. It never breaks a block.",
                "The grenade launcher fires grenades from your inventory much further."]},
            {"title": "Aluminum, the Real Way", "icon": f"{MOD}:alumina", "text": [
                "Digest a bauxite in 250 mB of lye in the chemical reactor: two alumina.",
                "Smelt two alumina with a coal coke anode in the electrolytic cell: two aluminum ingots, every 8 "
                "seconds.",
                "That is two ingots from each bauxite, twice what the arc furnace gets and far more than the blast "
                "furnace's nugget."]},
            {"title": "Titanium", "icon": f"{MOD}:titanium_ingot", "text": [
                "No furnace can smelt titanium. Chlorinate it instead: a raw titanium, a coal coke and 250 mB of "
                "chlorine in the chemical reactor make a titanium sponge.",
                "The arc furnace melts the sponge into a titanium ingot. Titanium frames the lithium battery bank."]},
            {"title": "Leaching", "icon": f"{MOD}:lithium_carbonate", "text": [
                "Dissolve ores in sulfuric acid in the chemical reactor: a lepidolite and 250 mB of acid give two "
                "lithium carbonate, a monazite two rare earth oxide.",
                "That is twice what the blast furnace gets.",
                "Two lithium carbonate, four aluminum plates and a copper wire make two lithium cells.",
                "The alloy smelter melts a rare earth oxide with an iron ingot into a neodymium magnet, for the "
                "magnet dynamo and magnet motor."]},
            machine_page("lithium_battery_bank"),
            machine_page("flow_battery"),
            {"title": "Fertilizer", "icon": f"{MOD}:fertilizer", "text": [
                "Two phosphate and 250 mB of sulfuric acid in the chemical reactor make four fertilizer.",
                "Use one on the ground or a crop: every crop in the 5x5 area around it (a block up or down too) gets "
                "two doses of bone meal. Grass and saplings are left alone."]},
        ]},
        {"title": "Electronics", "icon": f"{MOD}:silicon_wafer", "pages": [
            {"title": "From Sand to Silicon", "icon": f"{MOD}:silicon_boule", "text": [
                "The electronics tier turns silicon into chips. It has the cyan look: dark casings, cyan glass and "
                "screens, violet conduits.",
                "Pull a silicon boule from 4 silicon and a phosphate in the arc furnace, then saw it into 8 silicon "
                "wafers in the sawmill."]},
            machine_page("lithography_station"),
            {"title": "Processors", "icon": f"{MOD}:processor", "text": [
                "Use a powered Assembly Table or Presser. Put four Microchips and one Advanced Circuit in separate slots.",
                "In the third slot, put one gold ingot, two Optical Fibre or one Finished Alumina Plate. Take one Processor."]},
            block_page("network_terminal", ELECTRONICS_BLOCKS["network_terminal"]["display"]),
            {"title": "Control Networks", "icon": f"{MOD}:sensor", "text": [
                "Data cable (optical fibre in a plastic sheath) joins sensors, relays and a logic controller. It "
                "carries no power. Channels are the sixteen dye colours: use a dye on a sensor or relay to set its "
                "channel.",
                "A sensor goes on a tank, battery, machine or chest and reads how full it is: energy first, then "
                "fluids, then items. It gives a redstone signal like a comparator's and reports the exact percentage "
                "on its channel. Right-click it to see the reading.",
                "A relay gives a full redstone signal on every side while the controller has its channel on. Set a "
                "machine beside it to a redstone mode and the controller runs the machine."]},
            block_page("logic_controller", "Logic Controller"),
            {"title": "The Control Room", "icon": f"{MOD}:control_monitor", "text": [
                "Six control monitor panels in a wall, three wide and two tall, all facing the same way, form one "
                "screen. Run a data cable from any panel to a logic controller and it shows every channel: its "
                "colour, reading, a bar, a two-minute graph and whether the controller has it on.",
                "An alarm klaxon is switched like a relay: while its channel is on it lights up and sounds.",
                "A control remote flips one channel by hand. Use it on a logic controller to bind it, sneak and use it "
                "to pick the channel, and use it to switch. The controller's rules may switch the channel back when "
                "their condition next holds. It works within 256 blocks of the controller."]},
        ]},
        {"title": "Rocketry", "icon": f"{MOD}:survey_rocket", "pages": [
            {"title": "Rocket Fuel", "icon": f"{MOD}:solid_propellant", "text": [
                "Rockets burn solid propellant: ammonium perchlorate (the oxidizer), aluminum and a rubber binder.",
                "Ammonium perchlorate: a salt and 250 mB of ammonia in the chemical reactor make two. Iodine: eight "
                "dried kelp and 100 mB of sulfuric acid make one; with silver dust it makes silver iodide, which "
                "seeds clouds."]},
            machine_page("rocket_workshop"),
            {"title": "Rockets", "icon": f"{MOD}:rocket_motor", "text": [
                "A rocket motor is a casing, a nozzle and two solid propellant. Fire any rocket with right-click under "
                "open sky; it rises like a firework and does its work at the top.",
                "Survey rocket (motor, guidance unit, sensor): surveys ores and oil under 7x7 chunks. Cloud-seeding "
                "rocket (motor, two silver iodide): five minutes of rain. Clear-sky rocket (motor, two guncotton): "
                "five minutes of clear sky. Weather rockets share a two-minute cooldown.",
                "Signal flares (four from propellant, paper and red dye) burst red and tell players within 512 blocks "
                "where they went up. Illumination flares (with glowstone) make hostile mobs within 48 blocks glow for "
                "30 seconds."]},
            {"title": "Rocket Post", "icon": f"{MOD}:delivery_rocket", "text": [
                "A rocket pad sends its cargo to another pad up to 4096 blocks away in the same dimension. Sneak and "
                "use a flight plan on the pad to deliver to, then put the plan, a delivery rocket (motor, casing, "
                "guidance unit) and up to nine stacks of cargo in the sending pad.",
                "Press Launch, or give the pad a redstone pulse. It needs open sky. The flight takes three seconds "
                "plus a second for every 80 blocks; the cargo lands in the target pad's slots.",
                "If nobody is near the target, the rocket waits and lands as soon as that area is loaded again. "
                "Hoppers load a pad from the top and sides and unload it from the bottom."]},
            {"title": "Ziplines", "icon": f"{MOD}:line_rocket", "text": [
                "Place two zipline anchors up to 96 blocks apart with nothing solid between them. Stand within 4 "
                "blocks of one and use a line-throwing rocket while looking at the other: it strings a steel line.",
                "Use either anchor with an empty hand to ride the line to the other end, hanging below it. A steeper "
                "drop is faster. Sneak to let go early (you fall from there).",
                "Breaking either anchor takes the line down. Each anchor holds one line."]},
            {"title": "Rocket Launcher", "icon": f"{MOD}:rocket_launcher", "text": [
                "The rocket launcher fires a rocket from your inventory (the other hand first), straight and fast. One "
                "shot every two seconds.",
                "High-explosive rockets (four from two solid propellant, two guncotton and a rocket casing in the "
                "rocket workshop) burst hard where they hit: twelve hearts at the centre, falling off over 5 blocks.",
                "Homing rockets (with a guidance unit instead of the casing) lock on to the hostile mob nearest your "
                "crosshair within 48 blocks, if you can see it, and steer into it. Their blast is smaller.",
                "Like grenades, rockets hurt living things only: they never break, move or burn a block."]},
            {"title": "Liquid Fuels", "icon": f"{MOD}:lox_tank", "text": [
                "RP-1 kerosene: hydrocrack heavy fuel oil with hydrogen (in the water tank) over the catalyst in the "
                "catalytic cracker. A bucket and 200 mB of hydrogen give 800 mB of kerosene, drawn off with the "
                "naphtha. It is jet fuel too: 448 JE/mB in the gas turbine, 480 in the advanced engine.",
                "Liquid oxygen: the cryogenic liquefier condenses a bucket of oxygen into 250 mB.",
                "Fill a rocket casing with a bucket of each in the chemical reactor to make a kerosene tank and a "
                "liquid oxygen tank. With two nozzles they make three rocket motors in the rocket workshop, with no "
                "solid propellant."]},
            {"title": "Booster Rails", "icon": f"{MOD}:booster_rail", "text": [
                "A booster rail is a straight rail with rocket thrusters. Power it with redstone like a powered rail; "
                "unpowered it is an ordinary rail and does not brake.",
                "Load it with solid propellant (use it on the rail, or feed it from a hopper): each gives 8 boosts, "
                "up to 64 held.",
                "A cart that rolls on to a powered, loaded booster rail (or stands on it) is kicked to full speed and "
                "held there for 10 seconds, up slopes too, trailing flame. A cart standing still goes uphill, or away "
                "from a block at one end."]},
        ]},
        {"title": "Logistics", "icon": f"{MOD}:brass_item_pipe", "pages": [
            {"title": "Factory lines", "icon": f"{MOD}:wire_drawer", "text": [
                "Open Factory lines from a machine or from Technology. Search for copper plate. Pick an input to find suppliers, or a result to see where it goes.",
                "Pick a batch count. Plan lets you choose the source for each input. Gather totals your supplies. Run order starts with the earliest job. Copy list keeps a text copy.",
                "A plan stays until reload or disconnect. It leaves your machines alone."]},
            {"title": "Your first line", "icon": f"{MOD}:metal_press", "text": [
                "Stand facing the front of a powered Metal Press. Put a powered Wire Drawer on your right facing the same way. Put a barrel to its right.",
                "On both machines open Sides, then Layouts. Preview Left to right. Apply to accept items from your left and push results right.",
                "Put copper in the press. One plate goes to the drawer. Three wires arrive in the barrel. In a hurry? Feed the ingot straight to the drawer."]},
            {"title": "When a line stops", "icon": f"{MOD}:brass_item_pipe", "text": [
                "Use Port map for the connection layer and compass face. Touch that face with the Workshop Diagnostic Probe to check it. Check power, redstone and room for bonus drops.",
                "Two jobs use the same input? On an idle item processor, choose the job in Factory lines and set its Output filter. This also guides helpers.",
                "Clear the filter to switch back. Use companion settings for stock targets and longer lists."]},
            {"title": "Read a running line", "icon": f"{MOD}:copper_cable", "text": [
                "Sneak and use the Workshop Diagnostic Probe on a machine, pipe, cable, shaft, tank or electric pump. Pick a compass face to compare both ends of that joint. Move away to close.",
                "Stored amounts plots the last 30 seconds while open. A flat line can mean steady production. Check the receiving store too. Matching directions still need space, permission and compatible contents."]},
            {"title": "Power a wire line", "icon": f"{MOD}:battery_box", "text": [
                "Face a Solid Heat Generator and a Stirling Generator toward each other. Feed coal to the heater. Put a Battery Box against the back of the Stirling with the battery front pointing away.",
                "Cable the battery front to the press and drawer. Route plates and wires with Layouts. Below reserve, recharge five percentage points above the setting before discharge resumes. At zero reserve there is no restart band."]},
            {"title": "Stack a steam line", "icon": f"{MOD}:bronze_fluid_pipe", "text": [
                "Point a heat source into the front of a heat-fed Steam Generator. Pipe water into a side. Place a Steam Kinetic Generator below with its front aimed along a shaft toward a load.",
                "Switch the boiler outlet to Auto down. It can also send through a pipe. Use a second turbine for superheated exhaust. Feed ordinary condensate down to a tank. Redstone pauses sending. Switch back to Pull only for an external extractor."]},
            {"title": "Measure delivery", "icon": f"{MOD}:battery_box", "text": [
                "Sneak and use the probe on the sending block. Choose Sent here and pick a face. Watch delivered charge, fluid and shaft work, even when the storage level stays flat.",
                "Totals start when you open the probe. Rates average the last five game seconds. Only standard network pushes count. Inspect the source, since passing lines, pulls and item transfers do not register."]},
            {"title": "Build a first line", "icon": f"{MOD}:pulverizer", "text": [
                "Choose Build guides in Factory lines, or use the Workshop Diagnostic Probe in the air. Pick a drawing. Stand where part 1 belongs. Turn the drawing if needed and pin it.",
                "Hold the probe in either hand to see nearby outlines. Gold needs a block, red needs a correction, green fits. Blue marks the front or shaft axis.",
                "Parts counts what to bring and opens known recipes. Use a brass wrench to turn a small machine. Check fuel and settings with Start + test. Clear the pin in the guide or leave the game."]},
            {"title": "Run a pump", "icon": f"{MOD}:electric_pump", "text": [
                "Put water below an Electric Pump and a tank above. Supply JE on any face. Open the pump with an empty hand. Build guide shows a complete example.",
                "Select Always, run with a signal, run without one, or pause. Switch individual outlets on or off. These settings control automatic delivery. Another machine can still pull from the buffer.",
                "To change liquids, select Intake open to close the intake. Keep power connected until the panel reads Drained. Change the supply and reopen intake."]},
            {"title": "Read joined tanks", "icon": f"{MOD}:glass_tank", "text": [
                "Use a bucket to fill or empty a tank. Use an empty hand to inspect it. The left side compares the visible bank with one selected tank. Here marks the block you opened.",
                "The lowest tanks fill first. The highest drain first. One reading covers up to 64 connected, loaded tanks you may inspect. Breaking a tank keeps its own share.",
                "If different liquids touch, separate the groups or drain one liquid before refilling."]},
            {"title": "Read a reserve", "icon": f"{MOD}:battery_box", "text": [
                "The front sends charge. Other faces receive it. Keep sets the share held back. Out limits the rate. Charge chooses priority when several banks compete for supply.",
                "At Keep 10%, a bank stops sending at 10% and waits until 15% to restart. In between, read Reserve held or Output ready. The bank remembers which mark it crossed. Keep 0% removes the restart band.",
                "Net measures the change in stored energy. A steady level can mean equal supply and demand. Use Sent here on the probe to measure actual pushes."]},
            {"title": "Mark a machine socket", "icon": f"{MOD}:brine_concentrator", "text": [
                "At an installed machine, open Factory lines and select a recipe. Open Port map. Each marked liquid shows its share of one batch. Keep means the recipe needs the liquid present and leaves it in place.",
                "Choose a connection. On a shared casing, Other face cycles through exposed alternatives. Pin face and return to the world. Hold the Workshop Diagnostic Probe to see a frame, a flow arrow and the coordinates for the adjoining pipe.",
                "Use the probe in air and select Clear socket to return to your build drawing. The mark is personal. It never rotates the machine or changes a pipe."]},
            {"title": "Read a conversion", "icon": f"{MOD}:dynamo", "text": [
                "Sneak and use the Workshop Diagnostic Probe on a motor, dynamo, electric heater, electric shaft generator or Stirling generator. Conversion shows the last actual trade, totals and a short average. JE is charge, KE is shaft work and HU is heat.",
                "A dynamo keeps fractions. If it gets 1 KE at 75%, the first turn makes zero whole JE and keeps 75 hundredths. The next 3 KE bring it to 3 JE. Sent here shows what left the machine later.",
                "Open Build guide for an example with a source and load. Drives switches from the four starter drawings to four more."]},
            {"title": "Choose a drive", "icon": f"{MOD}:electric_motor", "text": [
                "Use cable to move charge and a shaft to move rotation. A furnace accepts both. Convert only where a machine or an existing line needs the other kind.",
                "A full copper motor stroke costs 128 JE for 96 KE. A copper dynamo turns that back into just 72 JE. Put a shaft between them to stop the dynamo feeding its own motor. The probe warns about this loop where the two touch.",
                "Try Loss bench to see four conversions in series. Keep redstone away from heat machines. Switch on just the workshop dynamo. Its rear takes shaft work and its front sends charge."]},
            {"title": "From a build list", "icon": f"{MOD}:metal_press", "text": [
                "In the Field Guide build a list, then choose Factory order. The order brings over missing supplies. It already credits your pack. A separate machine plan stays available through Resume.",
                "Select a material. Use stock assigns part of your extra storage to this input. Enter the total you own once, then choose how much this branch can use. Apply saves the estimate. No items move.",
                "If the pack or list changes, reopen Factory order. You can keep the old worksheet or start over from the new shortages."]},
            {"title": "Use earlier leftovers", "icon": f"{MOD}:wire_drawer", "text": [
                "Suppose a step makes three plates and you need two. A later step can use the spare. Earlier moves the selected branch ahead of its neighbor so you control which step gets first choice.",
                "Only guaranteed output counts. For interchangeable materials, select a source or pick Exact only in Use stock to draw that variant. Tools and retained liquid stay set aside.",
                "Gather lists the shortfall. Balance shows how much of each store was used and what extra production remains. Run order starts with dependencies."]},
            {"title": "Walk a fluid line", "icon": f"{MOD}:bronze_fluid_pipe", "text": [
                "Open a pump or sneak and use a Workshop Diagnostic Probe on a processor outlet. Choose Connections, the outgoing face and Fluid. The arrows below the reading page through destinations.",
                "Pin route and hold the probe. Follow blue arrows to the framed joint. Red means blocked, green means space, amber needs checking. The reading has a timestamp. Use the probe in air to clear it.",
                "Refresh after changes. Scans stop at inaccessible edges and cover up to 48 pipes and 12 results. They check known receivers. Check power, priorities, other mods and actual flow separately under Sent here."]},
            {"title": "One bell per shortage", "icon": f"{MOD}:stock_relay", "text": [
                "Point a tank meter away from a glass tank. Put a Stock Relay behind the meter's arrow tip, pointing the same way. Finish with a Shift Bell at the gold arrow. Open the relay with an empty hand.",
                "Leave Power when low at 3 and 12. Drain to 3 to ring. The signal stays on through small deliveries. Refill to 12 to arm the next warning. A missing input shuts it off."]},
            {"title": "Refill while away", "icon": f"{MOD}:stock_relay", "text": [
                "Open Build guides from a relay. In Alerts choose Refill. Rotate the drawing, pin the source at your feet and hold the probe to check placement.",
                "The meter watches the tank. The relay switches a powered pump set to Signal on. Pipes take the long way back to the tank. Try the Store and Cell drawings for a full barrel light and a low battery warning."]},
            {"title": "Follow a sample", "icon": f"{MOD}:item_sorter", "text": [
                "Put one example in your off hand. Sneak and use the probe on an extractor. In Connections choose an outgoing face and Items. Your sample stays put.",
                "Try an apple. An empty sorter filter stops it. Add an apple to the filter and refresh. Pin the route to follow the arrows to storage.",
                "Space means the stack fits at least one item there now. Check supply, other branches and throughput separately. Locked, double or unopened loot chests need local inspection."]},
            {"title": "Find a weak cable", "icon": f"{MOD}:copper_cable", "text": [
                "In Connections choose the sending face of a generator, battery or cable and press Power. Page through the results and pin a receiver or the slowest cable.",
                "Even a short side branch can lower the rate. Compare the lowest rating with Sent here under load. Free space and priority describe demand at the instant you checked.",
                "A partial scan can miss slower branches. Move the probe closer. Check reserve, switches and charge at the source before replacing wire. Refresh to inspect the changed line."]},
            {"title": "Follow rotation", "icon": f"{MOD}:flywheel", "text": [
                "Start at the drive. Sneak and use the probe. Choose Connections, the sending face and Shaft. A steam engine drives from the back. A crank pushes along its handle axis.",
                "Straight shafts only pass work along their axis. Fit a gearbox to turn a corner. Pin a load to follow arrows across a linked belt, even on an incline.",
                "A flywheel takes work on any unmarked side. Its marked face starts a separate line. Trace again there. Some rotation is lost to friction."]},
            {"title": "Reuse a machine", "icon": f"{MOD}:pulverizer", "text": [
                "One iron ore block gives two raw iron in the Crusher (JUGANISM) or two Iron Dust in the Pulverizer. Check the output before connecting a pipe.",
                "The Metal Press can flatten spare casings in pairs and laminate several dense plates in nines. Keep the Compressor for dense steel and lead, storage blocks and high compression.",
                "Press steel plate into siding for the factory. Roll a Millworks plate into tread flooring."]},
            {"title": "Machine Sides", "icon": f"{MOD}:pulverizer", "text": [
                "For compact machines like the Energized Smelter, use a Configurator. See Machine sides in JUGANISM.",
                "On the Pulverizer and other machines with a Sides button, open Sides and click a face to set input, output, both or closed.",
                "Switch on Eject to push results through output faces into pipes or inventories.",
                "Use the Redstone button to run all the time, only with a signal or only without one."]},
            block_page("brass_item_pipe", ITEM_PIPES["brass_item_pipe"]["display"]),
            block_page("pneumatic_extractor", LOGISTICS_BLOCKS["pneumatic_extractor"]["display"]),
            block_page("high_pressure_extractor", LOGISTICS_BLOCKS["high_pressure_extractor"]["display"]),
            block_page("item_sorter", LOGISTICS_BLOCKS["item_sorter"]["display"]),
            block_page("conveyor", KINETIC_BLOCKS["conveyor"]["display"]),
            block_page("conveyor_splitter", KINETIC_BLOCKS["conveyor_splitter"]["display"]),
            block_page("conveyor_slope", SLOPE_BLOCKS["conveyor_slope"]["display"]),
            block_page("brass_wrench", TOOLS["brass_wrench"]),
        ]},
        {"title": "Storage", "icon": f"{MOD}:item_crate", "pages":
            [block_page("item_crate", STORAGE_BLOCKS["item_crate"]["display"])]
            + [machine_page(m) for m in ("capacitor_bank", "steel_tank", "gas_holder")]},
        {"title": "Renewables", "icon": f"{MOD}:tree_farm", "pages":
            [machine_page(m) for m in ("water_wheel", "cobblestone_generator", "tree_farm")]},
        {"title": "Farming", "icon": f"{MOD}:crop_harvester", "pages": [
            machine_page("crop_harvester"),
            machine_page("hydroponic_bay"),
            block_page("sprinkler", FARMING_BLOCKS["sprinkler"]["display"]),
            {"title": "Cotton", "icon": f"{MOD}:cotton", "text": [
                "Sift coarse dirt in the sieve: now and then it turns up cotton seeds (and wheat seeds).",
                "Plant them on farmland like wheat. A ripe plant gives one to three cotton and more seeds; the harvester, "
                "sprinkler and fertilizer all work on it.",
                "One cotton spins into one string."]},
        ]},
        {"title": "Upgrades", "icon": f"{MOD}:speed_upgrade", "pages":
            [block_page(u, UPGRADES[u]) for u in UPGRADES] + [
            {"title": "Comparators", "icon": "minecraft:comparator", "text": [
                "A comparator next to a generator or battery shows how full it is.",
                "Next to a processing machine, it shows how full its slots are, like a chest."]}]},
    ]
    # Keep every registered industrial form discoverable, including later chemistry/farm additions.
    # Existing authored pages keep their positions; only missing station pages are appended.
    import industrial_forms
    # A tutorial can borrow a machine icon without explaining its construction.
    covered = {(page.get("icon"), page["title"]) for chapter in chapters for page in chapter["pages"]}
    chemistry = next(chapter for chapter in chapters if chapter["title"] == "Chemistry")
    for form in industrial_forms.FORMS:
        if (f"{MOD}:{form}", industrial_forms.FORMS[form]["display"]) not in covered:
            chemistry["pages"].append(form_page(form))
    chemistry["pages"].append({"title": "Four shared process machines", "icon": "jugcraft:brine_concentrator", "text": [
        "Build a Concentrator for seawater or acid; a Gas Scrubber for synthesis gas, biogas or fermentation gas; a Filter Press for aluminate or digestate; and an Industrial Oven for drying, calcination or PTFE sintering. Each handles multiple resources without a separate named machine for every output.",
        "The five retired specialists still work in existing factories. Use the four shared machines for new builds. The four recommended machines also keep their original saved block IDs, inventories and ports. The Oven gains one connected solution inlet on its lower rear face.",
        "Open Recipes to search and preview inputs, outputs and costs. Lock recipe chooses the only job new batches may start; Automatic restores input-driven selection. Saved locks also filter automated inputs. Drain incompatible input AND output fluids and clear other feed items when changing jobs; running batches finish unchanged."]})
    import ceramics
    chapters.append({"title": "Ceramics and Precision", "icon": "jugcraft:porcelain_insulator",
                     "pages": ceramics.GUIDE_PAGES + [form_page('precision_finisher')]})
    import mineral_sand_processing
    chapters.append({'title': 'Mineral Sand Processing', 'icon': 'jugcraft:rare_earth_sand',
                     'pages': [mineral_sand_processing.start_page(biome_names)] + mineral_sand_processing.GUIDE_PAGES})
    import structural_alloys
    chapters.append({"title": "Stainless and Structural Alloys", "icon": "jugcraft:stainless_steel_ingot",
                     "pages": structural_alloys.GUIDE_PAGES})
    import battery_expansion
    chapters.append(dict(title='Batteries and Power Management', icon='jugcraft:lead_acid_battery_bank', pages=battery_expansion.GUIDE_PAGES))
    import cryogenic_fuels
    chapters.append(dict(title='Cryogenics and Rocket Fuels', icon='jugcraft:hydrolox_motor', pages=cryogenic_fuels.GUIDE_PAGES))
    import synthetic_fuels
    chapters.append(dict(title='Synthetic Fuels and Recovery', icon='jugcraft:synthetic_crude_bucket', pages=synthetic_fuels.GUIDE_PAGES))
    import phosphate_processing
    chapters.append(dict(title='Phosphate Processing and Fertilizers', icon='jugcraft:triple_superphosphate', pages=phosphate_processing.GUIDE_PAGES))
    import advanced_electronics
    chapters.append(dict(title='Advanced Electronics and Automation', icon='jugcraft:advanced_chip', pages=advanced_electronics.GUIDE_PAGES))
    import trains
    chapters.append(dict(title='Railways', icon='jugcraft:locomotive', pages=trains.GUIDE_PAGES))
    import starter_workshop
    chapters.insert(1, starter_workshop.chapter())
    import storage_crates
    chapters.insert(2, storage_crates.chapter())
    import powered_equipment
    chapters.append({"title": "Powered Ore Surveys", "icon": "jugcraft:jimta_ore_scanner", "pages": powered_equipment.SCANNER_PAGES})
    import winter_fair
    chapters.append(winter_fair.chapter())
    import tideworks
    chapters.append(tideworks.chapter())
    import railway_station
    chapters.append(railway_station.chapter())
    import starfall
    chapters.append(starfall.chapter())
    import citadel
    chapters.append(citadel.chapter())
    import millworks
    chapters.append(millworks.chapter())
    import pattern_shop
    chapters.append(pattern_shop.chapter())
    import sunline
    chapters.append(sunline.chapter())
    import juganism_engineering
    return {"chapters": chapters, "engineering": juganism_engineering.guide_chapters(chapters)}
