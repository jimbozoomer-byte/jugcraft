"""Reading paths through existing advancements. No new currencies, rewards or progression gates."""

# Destination is an existing lesson, a handbook chapter, or the Hollow atlas.
# The reader prefers a precise matching item in that guide when possible.
PATHS = [
    ("Workshop", "Tin to turning shafts", "book/Starter workshop",
     "Dig tin and work copper into bronze. Start a small bench before scaling up. A hand crank is enough to try rotation. Use pulleys where a straight shaft would cross a walkway. Trade for parts if a neighbor already has a workshop.",
     "root bronze hand_crank belt_pulley flywheel"),
    ("Workshop", "First electricity", "page/route_technology",
     "Place a Heat Generator beside a Metallurgic Infuser. Use coal in the generator, two redstone dust in Feed and one osmium ingot in Input. Take your first Basic Circuit. A dynamo can power the same line.",
     "magnet_dynamo coal_generator metallurgic_infuser first_control_circuit battery_box charging_station"),
    ("Workshop", "Work in steel", "book/Steel",
     "Infuse iron with carbon twice and smelt the resulting dust. The foundry also makes steel without electricity. Share stock with a builder or make your own larger engines. Armor is an optional use of spare ingots. You can work on power alongside this branch.",
     "steel enrichment_chamber steel_foundry steel_armor large_steam_engine"),
    ("Workshop", "Bring ore home", "book/Ore Processing",
     "Locate a deposit before taking out the drill. Allow room for its output and put processing near storage. Test the Crusher (JUGANISM) on one intact ore block. Check which outputs you actually need before committing rare metals to another machine.",
     "deposit_drill crusher alumina titanium neodymium_magnet"),
    ("Workshop", "Move and sort goods", "book/Logistics",
     "Try a short conveyor between two stations. Add a splitter and check both exits before connecting the entire line. For a digital store, look up Network Terminal and read the network chapter about capacity and access.",
     "conveyor conveyor_splitter auto_crafter network_terminal"),
    ("Workshop", "Power beyond the workshop", "book/Power",
     "Size storage around the time your supply is idle. Solar generation and fuel engines suit different sites. Try a small bank first, then compare larger stores. The options here are independent projects.",
     "advanced_solar_panel capacitor_bank lithium_battery_bank flow_battery"),
    ("Workshop", "A working greenhouse", "book/Farming",
     "Grow a small outdoor plot before automating it. Check coverage at the far corners and leave a route for harvested crops. Reserve seed stock. Expand into a hydroponic bay when indoor growing is worth the power.",
     "cotton sprinkler fertilizer crop_harvester hydroponic_bay"),
    ("Workshop", "The tank room", "book/Fluids",
     "Label one vessel for each product. Read a gauge at both ends of the line, then add a valve and a filter. Leave space to service the pipes. Check the guide before choosing a holder for a gas.",
     "tank_gauge fluid_valve fluid_filter gas_holder"),
    ("Workshop", "Recover waste heat", "book/Synthetic Fuels and Recovery",
     "Inspect the output of a running generator. Look for a use for its exhaust before expanding fuel supply. Compare the recovery unit with a combined cycle installation. Keep a buffer so a full output cannot stall the line.",
     "diesel_generator heat_recovery_unit gas_turbine combined_cycle_power_plant"),
    ("Workshop", "Precision and control", "book/Advanced Electronics and Automation",
     "Follow the ceramics and precision chapter for the workshop tools, then check the live component recipes. Make one working controller and monitor before outfitting a whole plant. Keep spares for the next bench.",
     "silicon_boule microchip logic_controller control_monitor optical_fibre"),
    ("Magic", "Your first spellbook", "page/nouveau",
     "Start with the notebook and a novice book. Open the composer, choose a form and an effect, then save a slot and try it in a clear space. The higher books expand what you can make later. Read Jug Nouveau for a worked first spell.",
     "nouveau_root nouveau_novice_spell_book nouveau_apprentice_spell_book nouveau_archmage_spell_book"),
    ("Magic", "A source workshop", "page/nouveau",
     "Make a place to store source. Check the imbuement chamber instructions and keep space around the enchanting apparatus for its supporting pieces. A brazier opens rituals as another branch. Follow the lesson for the actual inputs.",
     "nouveau_source_jar nouveau_imbuement_chamber nouveau_enchanting_apparatus nouveau_ritual_brazier"),
    ("Magic", "Garden helpers", "page/nouveau",
     "Plant magebloom and keep a seed supply. Read about each helper before crafting its charm. Choose a job and leave space for supplies and outputs. These helpers can be collected in any order.",
     "nouveau_magebloom_crop nouveau_starby_charm nouveau_whirlisprig_charm nouveau_drygmy_charm nouveau_wixie_charm"),
    ("Magic", "Potions and travel", "page/nouveau",
     "Build a small potion store and choose a portable flask or a diffuser for a shared room. For longer trips, look up the warp scroll. Carry a return option and test the destination before bringing friends.",
     "nouveau_potion_jar nouveau_potion_flask nouveau_potion_diffuser nouveau_warp_scroll nouveau_create_portal"),
    ("Magic", "Light and living gardens", "page/discover",
     "Begin with First Light. Open the Concordance journal for your current research and the precise actions that count. Try the night garden and animal lines as separate studies. The Astrawand reads an animal’s line. Watch the sky when you breed.",
     "concordance_first_light_mastered concordance_garden_regard_mastered concordance_verdant_husbandry_mastered concordance_star_husbandry_mastered"),
    ("Magic", "Stone, winter and stars", "page/magic_start",
     "Open the Concordance reference for each study. Look under stone for field work, winter for cold magic and the sky for attunement. Check the journal as you travel. Each badge here tracks a different mastery.",
     "concordance_assay_mastered concordance_stratawrighting_mastered concordance_rimekeeping_mastered concordance_celestial_attunement_mastered"),
    ("Hollow", "Across the snow", "atlas",
     "Make a Crossing Bell and ring it on solid ground in the Overworld. Keep it for the return trip. Find a striped camp and follow a trail with a Wayfinder. The atlas has recipes, destinations and the full collection.",
     "root camp colors payday seal"),
    ("Hollow", "The four houses", "atlas",
     "Visit the four houses in any order. Search upstairs, then offer a Stolen Ribbon on the house mask. Move clear of the marked ground before the third bell. Save one token from each house if you want a crowned invitation.",
     "theatre fort waxworks depot houses"),
    ("Hollow", "Gifts for the party", "atlas",
     "Each keeper prize can make a reusable gift. Choose one that complements your friends. Collect another token if you also want a crowned seal. Copy each musical globe before combining them for the concert.",
     "glass_slippers regent_watch kindly_wick bottomless_hamper snowfall encore"),
    ("Hollow", "The last invitation", "atlas",
     "Offer an ordinary seal on Gilt Bellstone to meet Krampus. Combine a seal with all four keeper prizes for the crowned fight. Stay clear on the third bell, except inside the safe center of the hollow ring. The group shares the drops.",
     "heart star mantel crown hart"),
]


def generate(write, assets, data):
    import json

    def read(path):
        return json.loads(path.read_bytes())

    chapters = {c["title"] for c in read(assets / "handbook/en_us.json")["chapters"]}
    names = read(assets / "lang/en_us.json")
    seen = set()
    paths = []
    for group, title, target, intro, ids in PATHS:
        if target.startswith("book/"):
            assert target[5:] in chapters, target
        goals = []
        for key in ids.split():
            if group == "Hollow":
                key = "long_night/" + key
            doc = read(data / f"advancement/{key}.json")
            view = doc["display"]
            assert key not in seen and not view.get("hidden"), key
            seen.add(key)
            # Partial counts are meaningful only when every criterion is needed.
            criteria = set(doc["criteria"])
            if "requirements" in doc:
                assert sorted(doc["requirements"]) == sorted([k] for k in criteria), key
            label = view["title"]["translate"]
            detail = view["description"]["translate"]
            assert label in names and detail in names, key
            goals.append(dict(id=key, title=label, hint=detail, icon=view["icon"]["id"], total=len(criteria)))
        paths.append(dict(group=group, title=title, target=target, intro=intro, goals=goals))
    write(data / "field_journal.json", paths)
