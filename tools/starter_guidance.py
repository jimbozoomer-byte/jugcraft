"""Shared starter lessons: practical guidance, not quests, rewards or unlock gates."""
import json
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
PATH = ROOT / "src/main/resources/jugcraft/starter_guidance.json"
def link(title, page): return {"title": title, "page": page}
def route(title, name): return {"title": title, "route": name}
def topic(title, text, items=(), recipes=(), links=()):
    return dict(title=title, text=text, items=list(items), recipes=list(recipes), links=list(links))
LESSONS = {
"find_content": [
 dict(topic("Search JEI by subject", [
  "Type a subject in JEI as ordinary text. Add a second word to narrow the results. Try aeronautic hull or JugBuild sofa. The @jugcraft filter still finds the whole mod.",
  "Hold a Jugcraft item and reopen this chapter to see its search terms. Search all guides also finds chapters about these items, even without JEI."]), inspect=True),
 topic("JugFactory and JUGANISM", [
  "Search JUGANISM for the core machines and their parts. Try JugFactory for the wider workshop, including logistics, electronics, computing, kinetics and vehicles.",
  "For a first Basic Circuit, smelt osmium and set a Heat Generator beside a Metallurgic Infuser. Follow Start Technology for the shopping list and power connections."],
  ["jugcraft:basic_circuit"], links=[link("Start Technology", "technology_start"), link("Digital Workshops", "jimta_network")]),
 topic("Aeronautic parts and aircraft", [
  "Search aeronautic to bring together airships, aircraft and drones. Search aircraft for the planes, hulls, engines, sails and upgrades that go with them.",
  "A Biplane takes three Hulls, one Engine and a Propeller. Search aeronautic hull and open its recipe to see where to start."],
  ["jugcraft:aircraft_hull", "jugcraft:aircraft_engine", "jugcraft:aircraft_propeller"], ["jugcraft:aircraft/biplane"]),
 topic("JugMagic and transmutation", [
  "Try JugMagic for the whole collection, transmutation for the tablet and its tools, Jugtania for magical flowers or Nouveau for spellcraft."],
  ["jugcraft:transmutation_tablet"], links=[link("Start Magic", "magic_start"), link("Transmutation and equipment", "alchemy_start")]),
 topic("JugBuild and furniture", [
  "Search JugBuild for a building palette. Narrow it with furniture, kitchen, timber, garden or winter. Try furniture bench to compare seats across collections."],
  ["jugcraft:homeworks_oak_sofa"], links=[link("Furniture and kitchens", "household")]),
 topic("JugLife and farming", [
  "Search JugLife for farms, food and companions. Try farming seeds, aquaculture or mounts. The Astrawand reads an animal’s lineage."],
  ["jugcraft:astrawand"], links=[link("Wildlife and companions", "menagerie")]),
 topic("JugAdventure and exploration", [
  "Search JugAdventure for exploration, treasure and travel. Try spaceflight, caverns, Krampus or clockwork. The Meridian market is the way to Vesper."],
  ["jugcraft:lunar_field_book"], links=[link("Cave exploration", "caverns")]),
 dict(topic("Vesper, Mother of Bells", [
  "Start in the Overworld. Bring a Dream Study Canvas to a Dream Study Plinth. During the in-game DMT effect, choose Reverie.",
  "For each of the three symbols, trace the next one in the cycle Sun, Wave, Leaf, Star, then Sun again. Success trades one canvas for an Oneiric Imprint.",
  "Use the imprint to craft a Meridian Dream Dial. Place the dial where you can build and use it while standing on solid ground during the vision. A Meridian Pocket Watch also works. Each vision allows one crossing of up to three minutes.",
  "Walk north across the market. Under the big clock arch, hold Sneak while using the dial. Ordinary use sends you home. Wait for the lower hall to open.",
  "Face north at the landing. Walk forward to the nave and turn left into the west court. Look for the keeper with bell earrings. You can meet her without solving any songs.",
  "Check /meridian status for the time left or /meridian leave to go home."],
  ["jugcraft:meridian_dial", "jugcraft:study_canvas", "jugcraft:oneiric_imprint"],
  ["jugcraft:study_canvas", "jugcraft:dream_study_plinth", "jugcraft:meridian_dial"]), feature="agriculture"),
],
"technology_start": [
 topic("Start here: your first working machine", [
  "At the Current House? Choose topic 5, Share materials with magic, to turn the crank and light the lamp.",
  "Get a Basic Circuit out of two machines in JUGANISM. Bring a crafting table, a stone pickaxe for osmium and an iron pickaxe for redstone.",
  "Gather three raw osmium, seven raw iron, two raw copper, four redstone dust, two planks and 24 cobblestone. Bring three coal for fuel. Tools are extra.",
  "Use the grids below to check what you have. You can also trade for the parts."], links=[route("Browse all technology chapters", "technology")]),
 topic("1. Find osmium", [
  "Open Build list, First builds, then Power. Choose Look for osmium and check nearby ground. Mine pale blue flecks around Y 12 or high in new mountains.",
  "Smelt three raw osmium, seven raw iron and two raw copper. Use two coal in one furnace. Make two more furnaces. Pick up the first so you have three in total."],
  ["jugcraft:osmium_ingot", "minecraft:iron_ingot", "minecraft:copper_ingot"],
  ["jugcraft:juganism/processing/osmium/ingot/from_raw_smelting"]),
 topic("2. Place two machines together", [
  "Craft the Heat Generator and Metallurgic Infuser below. Set them side by side and put one coal in the generator. Each coal makes 16,000 JE of electrical energy.",
  "Watch the green power gauge on the infuser. Both blocks can touch on any face. When you want to move them apart, connect them with Basic Universal Cable."],
  ["jugcraft:heat_generator", "jugcraft:metallurgic_infuser"],
  ["jugcraft:juganism/generator/heat", "jugcraft:juganism/metallurgic_infuser"]),
 topic("3. Infuse your first circuit", [
  "Put two redstone dust in Feed and one osmium ingot in Input. Redstone supplies 10 units per dust. The circuit needs 20 units and 10,000 JE.",
  "After ten seconds, take the Basic Circuit from Output. If the arrow stops, check the status line, the green energy bar and the space in Output."],
  ["jugcraft:basic_circuit"], ["jugcraft:juganism/control_circuit/basic"]),
 topic("4. Make steel and enrich redstone", [
  "Put two coal or one charcoal in Feed and an iron ingot in Input. Put the Enriched Iron back in Input for a second pass, then smelt the Steel Dust. Refuel your generator separately.",
  "Two steel ingots and a redstone dust give eight cables. Four steel, four glass and one osmium make the Steel Casing for an Enrichment Chamber.",
  "Enrich one redstone dust and use it to infuse four circuits. The chamber can also turn three raw osmium into four dust."],
  ["jugcraft:steel_ingot", "jugcraft:enrichment_chamber"],
  ["jugcraft:juganism/steel_casing", "jugcraft:juganism/enrichment_chamber"],
  links=[route("Choose a technology specialty", "technology"), link("Digital storage and automation", "jimta_network")]),
 topic("5. Share materials with magic", [
  "Copper, glass, crops and storage are useful to magical workshops too. Trade surplus components rather than requiring every player to build both branches.",
  "Try the Current House circuit. Put an Iron Shaft between a Hand Crank and a Dynamo. Point the crank into the shaft. Touch a Ley Pylon to the dynamo and face a Ley Charge Meter away from the pylon on its front.",
  "Use the crank once with an empty hand. In an isolated line the crank runs for five seconds. The dynamo delivers 1,200 JE. Read the meter for one Ley Charge and 200 JE toward the next. Another consumer can take part of that electricity.",
  "Place a Ley Inspection Lamp directly on the pylon. Crouch and use it empty-handed to spend one charge for five minutes of light. Check the meter again. The leftover electricity stays in the pylon.",
  "If nothing moves, check the shaft axis and which way the crank drives. If the shaft spins but storage stays flat, check the dynamo connection, other loads and the pylon capacity."],
  ["jugcraft:hand_crank", "jugcraft:iron_shaft", "jugcraft:dynamo", "jugcraft:ley_pylon", "jugcraft:works_meter", "jugcraft:works_lamp"],
  links=[link("Explore the magic branches", "magic_start"), link("Find a town mentor", "mentors")])],
"magic_start": [
 topic("Start here: choose your kind of magic", [
  "Magic is not one compulsory ladder. Choose spellcasting, magical workshops and helpers, or transmutation and equipment. You may combine them later.",
  "Owning usable equipment is enough to use it; this guide adds no research gate. Existing research explains discoveries and advances the Concordance. No new items are granted by reading or consulting a mentor."],
  links=[link("First Light: live step-by-step guidance", "discover"), link("Spell composition and controls", "spellcraft")]),
 topic("1. Try a wand", [
  "Collect a luminous specimen such as amethyst, glow berries or glow lichen, plus a stick and copper. Craft the Initiate's Wand using this server's recipe.",
  "Sneak-use your instrument to open the constellation composer. Choose a delivery and an available effect, review its cost, and save. Use the instrument to cast. Start with a simple light spell rather than a large combat combination.",
  "For the research route, sneak-use a luminous specimen to examine it. First Light below shows the server's current requirements and your own progress."],
  ["jugcraft:initiate_wand"], ["jugcraft:initiate_wand"], [link("Open First Light", "discover"), link("Open Spellcraft", "spellcraft")]),
 topic("2. Build a magical workshop", [
  "The Lampwright's Bench supports luminous research. Jug Nouveau offers another entry: a Novice Spell Book and Imbuement Chamber, then Source Gems and a Dominion Wand.",
  "For a first Ley experiment, use one crank turn through a shaft and dynamo beside a Ley Pylon. Read the pylon after five seconds. The Start Technology lesson walks through the circuit. Ley Charge and Jug Nouveau Source are separate.",
  "An Imbuement Chamber works slowly without charge. Source Jars, Sourcelinks and Dominion Wand connections support powered workshops and helpers. Use the workshop guide for exact recipes, links and setup."],
  ["jugcraft:lampwright_bench", "jugcraft:nouveau_novice_spell_book"], ["jugcraft:lampwright_bench"], [link("Jug Nouveau: stations, helpers and glyphs", "nouveau")]),
 topic("3. Magic without casting", [
  "Transmutation turns valued supplies into essence and recreates learned permitted materials at their value. It is a building convenience, not a way to print valuables.",
  "Dark/Red Matter equipment, utility artifacts and collectors are a separate specialty. They do not require choosing every spell school first."],
  links=[link("Transmutation and magical equipment", "alchemy_start")]),
 topic("4. Explore schools and workshops", [
  "The Concordance reference contains the current traditions and their apparatus. The imported Workshop Guides cover spellbooks and the other supplied systems. Read these from this same Encyclopedia.",
  "Encounter records appear as you discover their content. An empty bestiary is not a requirement to fight a boss before using ordinary tools or magic."],
  links=[route("All magic reference chapters", "magic"), link("Spellbooks and workshop manuals", "jimta_guides"), link("Expeditions and discovered bosses", "expedition")]),
 topic("5. Pick a first-session goal", [
  "Caster: make a wand and cast a small light spell. Gardener: build an Imbuement Chamber and make a Source Gem. Alchemist: read the Scale and transmutation chain before spending rare materials.",
  "Focus fuels casting; Ley Charge supports compatible apparatus; essence pays for transmutation. They are not interchangeable just because each is magical."], links=[link("Find a mentor", "mentors")])],
"alchemy_start": [
 topic("Start here: materials and convenience", [
  "This branch is useful without spellcasting. Start by inspecting the Assayer's Scale and Philosopher's Stone recipes. Gold, copper, iron, smooth stone slabs and dark oak begin the Scale chain; later equipment has its own material costs."],
  ["jugcraft:assayers_scale", "jugcraft:philosophers_stone"], ["jugcraft:assayers_scale", "jugcraft:philosophers_stone"]),
 topic("The table comes before the portable tablet", [
  "The Transmutation Table requires Dark Matter, obsidian and stone. The portable Tablet is an upgrade made from the table and more advanced materials, not a free starting item.",
  "Use the table's item menu to dissolve supported supplies, learn permitted patterns and select what to create. Creation spends the displayed essence value with no extra surcharge."],
  ["jugcraft:transmutation_table", "jugcraft:transmutation_tablet"], ["jugcraft:transmutation_table", "jugcraft:transmutation_tablet"]),
 topic("Protect the server economy", [
  "Learning and output permission are separate. Building and convenience outputs are allowed; valuable metals, powerful equipment and restricted outputs stay blocked even if you previously learned them.",
  "Condensers and density gems follow the same convenience-output policy. Keep rare gear out of a dissolve slot unless you genuinely want to consume it. Saved balances and learned patterns belong to you."], links=[route("Read magical equipment and alchemy references", "magic")]),
 topic("Choose an upgrade", [
  "Collectors and relays supply essence; condensers create an allowed selected output. Matter tools and utility artifacts provide different jobs. Start with a useful building supply or one tool rather than trying to complete the whole collection.",
  "Consult Ivo at Curios for this lesson. Learning from a mentor costs nothing and never consumes inventory."], links=[link("Back to magic choices", "magic_start")])],
"night_garden": [
 topic("1. Keep a second cutting", [
  "Speak to me normally with eight empty inventory slots. You can collect my eight flowers once per world. Save a living copy before you make a mosaic, lamp or frame.",
  "Set a cutting on grass or dirt. Ravenquill Lupine needs two blocks of height. Give a small flower bone meal until it blooms, then feed it once more. Pick up the spare cutting. The parent stays planted.",
  "In the Vesper Garden try the beds beside the central path. At home you can do this anywhere."],
  ["minecraft:bone_meal","jugcraft:stolas_starflower","jugcraft:ravenquill_lupine"]),
 topic("2. Compare two plants", [
  "Leave one flower in the light and shade the other. Stand a Garden Light Reader immediately beside each plant at flower height. Face its dial away from the flower and use it with an empty hand.",
  "Small cuttings have three stages. At growth light 9 or above they can advance naturally on random ticks. The reader uses the same light calculation, including sky access. A slow flower may just need time.",
  "The reader works on planted Nightglass flowers. Display stems in a florist box keep their items but cannot grow."],
  ["jugcraft:vesper_reader"],["jugcraft:vesper_reader"]),
 topic("3. Plan a night outside", [
  "Use a Moon Phase Teaching Model or Public Forecast Board with an empty hand. Find a pattern coming up tonight. Check the season and any clear-weather requirement before you head out.",
  "For a first watch, look for the New Moon. It comes around every eight days and tolerates cloud. Forecasts help you plan. You still need to witness the sky to earn an observation."],
  ["jugcraft:vesper_lunar","jugcraft:dome_board"],["jugcraft:vesper_lunar"]),
 topic("4. Record what you saw", [
  "Use an Orrery Observatory under open sky with an empty hand while your pattern is visible. If the sky is quiet, compare the date, weather and overhead clearance with your forecast.",
  "Following the Binding Arts? Check Pacts in your journal for your own observation and next step with Stolas. Come back to me for a hint. You can follow the garden lessons independently."],
  ["jugcraft:observatory"],links=[link("Explore magic","magic_start"),link("Other town mentors","mentors")])],
"mentors": [
 topic("Styx - Nightglass Observatory", ["Crouch and talk with an empty hand for a field lesson. Speak normally for cuttings or conversation. A Field Lectern also opens his lessons."], links=[link("Grow cuttings and observe the night sky","night_garden")]),
 topic("Free help, no new unlock requirements", [
  "Town mentors open these same Encyclopedia lessons. You can read them anywhere with the Encyclopedia key or inventory button; visiting town is optional.",
  "At participating shops, click Ask mentor. Sneak-interact with the resident for the lesson without opening their shop. Sleeping residents rest; the Encyclopedia remains available at all hours." ]),
 topic("Kester Barrow - General Store", ["Ask Kester about your first powered machine, fuel, cable connections and what to build next. Normal interaction still opens the shop during opening hours."], links=[link("Kester's technology lesson", "technology_start")]),
 topic("Linnea Barrow - Florist", ["Ask Linnea how to start magic, choose a first instrument, or build a magical garden and workshop. Her shop remains unchanged."], links=[link("Linnea's magic lesson", "magic_start")]),
 topic("Ivo Brook - Curios", ["Ask Ivo about the Scale, transmutation, essence and useful magical gear. No free valuables or mentor rewards are added."], links=[link("Ivo's alchemy lesson", "alchemy_start")]),
 topic("Osric Finch - Town Hall", ["Speak to the mayor for this directory. Academy instructors retain their existing lessons; sneak-interact with the Radiance instructor for the shared magic starting guide."], links=[route("Technology reference", "technology"), route("Magic reference", "magic")])]
}
def generate(write):
    write(PATH, LESSONS)
    # The Encyclopedia's route maps share these lessons' loader path and are written beside them.
    import encyclopedia_progression
    encyclopedia_progression.generate(write)
if __name__ == "__main__":
    PATH.parent.mkdir(parents=True,exist_ok=True)
    PATH.write_text(json.dumps(LESSONS,indent=2)+"\n",encoding="utf-8")
