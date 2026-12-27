"""Machine recipes for recipe viewers (JEI), generated from the same tables as the mod's recipe data.

Written to assets/jugcraft/recipe_view.json by generate_material_data.py. Recipes live on the server
in 26.x, so the client-side JEI plugin (client/compat/JugcraftJeiPlugin) reads this copy instead.
Data packs that change machine recipes are not reflected here.

Format: {"machines": [{"block": id, "type": recipe type, "recipes": [
  {"in": [[ref, count]], "out": [id, count], "extra": [[id, count, chance]], "ticks": n}]}]}
Input refs may be tags ("#c:ingots/tin"); the plugin shows every item in the tag.

Fluid machines (tools/petro.py) are listed under "fluid_machines": {"block", "type", "recipes": [
  {"items": [[ref, count]], "fluids": [[fluid, mB]], "fluid_results": [[fluid, mB]], "results": [[id, count]],
   "ticks": n}]}.

Things only a ritual or a lair boss gives (tools/acquisition.py) are listed under "acquisition_info": [{"item": id,
"key": key}], each shown as an information page with the words of jei.jugcraft.acquire.<key>.

The "retired_stations" object maps existing-only items to advice for new builds. Their process
pages stay in the catalog after the craftable routes, with the original ingredients and yields.

The Mulch Maw's compost worths (tools/concordance_ecology.py compost_view) are listed under "garden_compost":
[{"tag": tag, "quarters": n}]; each tag's items are shown as information pages, an item at its highest worth.
"""
from machines import MACHINES, machine_recipes

MOD = "jugcraft"
# Recipe list (machine_recipes()) and recipe type for each machine block.
LISTS = {"crusher": ("crusher", "crushing"), "arc_furnace_controller": ("arc_furnace", "arc_smelting"),
         "alloy_smelter": ("alloy_smelter", "alloying"), "metal_press": ("metal_press", "pressing"),
         "wire_drawer": ("wire_drawer", "wire_drawing"), "circuit_assembler": ("circuit_assembler", "circuit_assembly"),
         "pulverizer": ("pulverizer", "pulverizing"), "ore_washer": ("ore_washer", "ore_washing"),
         "sieve": ("sieve", "sifting"), "sawmill": ("sawmill", "sawing"), "coke_oven": ("coke_oven", "coking"),
         "steel_foundry": ("steel_foundry", "steelmaking"), "tree_farm": ("tree_farm", "tree_growing"),
         "hydroponic_bay": ("hydroponic_bay", "hydroponics"), "rocket_workshop": ("rocket_workshop", "rocket_assembly"),
         "gas_centrifuge_cascade": ("gas_centrifuge_cascade", "enrichment"), "fuel_fabricator": ("fuel_fabricator", "fuel_fabrication")}


def retired_stations():
    import juganism
    import machine_consolidation
    routes = {
        "coal_generator": "Heat Generator",
        "electric_furnace": "Energized Smelter",
        "crusher": "Crusher (JUGANISM) for ore processing or the Pulverizer for Jimta dusts",
        "circuit_assembler": "Metallurgic Infuser for Basic Circuits or the Assembly Table for the full assembly list",
        **juganism.REPLACED_FORMS,
        **{old: machine_consolidation.PRIMARY[new][0] for old, new in machine_consolidation.LEGACY.items()},
    }
    return {f"{MOD}:{old}": route for old, route in routes.items()}


def build():
    recipes = machine_recipes()
    machines = []
    for block, (key, kind) in LISTS.items():
        assert block in MACHINES, block
        rows = []
        for recipe in recipes[key]:
            rows.append({
                "in": [[ref, count] for ref, count in (recipe.get("inputs") or [[recipe["input"], recipe.get("input_count", 1)]])],
                "out": [recipe["output"], recipe["count"]],
                "extra": [[item, count, chance] for item, count, chance, _ in recipe.get("byproducts", [])],
                "ticks": recipe["ticks"],
                **({"required_features": recipe["features"]} if kind == "circuit_assembly" else {}),
            })
        station = "jimta_assembly_table" if block == "circuit_assembler" else block
        machines.append({"block": f"{MOD}:{station}", "type": kind, "recipes": rows})
    # Include independently generated Crusher jobs alongside their matching Pulverizer routes.
    from machines import _other_crushing
    crushing = next(m for m in machines if m["type"] == "crushing")
    crushing["recipes"].extend({"in": [[r["input"], 1]], "out": [r["output"], r["count"]],
                                "extra": [], "ticks": r["ticks"]} for r in _other_crushing())
    # CORE takes priority in its own crusher. Jimta keeps its original diamond
    # and obsidian products in the existing Crusher and Pulverizer.
    import juganism
    import json
    jobs = json.loads((juganism.ASSETS / "juganism/jobs.json").read_text(encoding="utf-8"))
    overrides = {ref for row in jobs if row["type"] == "jugcraft:juganism_crushing"
                 for ref in (row["ingredient"] if isinstance(row["ingredient"], list) else [row["ingredient"]])}
    shared = [dict(r, ticks=200) for r in crushing["recipes"]
              if r["in"][0][0] not in overrides and not r["extra"]]
    compact = {"juganism_crushing": shared}
    machines.append({"block": "jugcraft:juganism_crusher", "type": "juganism_crushing", "recipes": shared})
    for kind, block in [("metallurgic_infusing", "metallurgic_infuser"), ("enriching", "enrichment_chamber"),
                        ("purifying", "purification_chamber"), ("compressing", "osmium_compressor"),
                        ("injecting", "chemical_injection_chamber"), ("combining", "combiner"),
                        ("juganism_sawing", "precision_sawmill"), ("juganism_planting", "planting_station"),
                        ("juganism_recycling", "recycler"), ("juganism_lathing", "cnc_lathe"),
                        ("juganism_rolling_mill", "cnc_rolling_mill"), ("juganism_stamping", "cnc_stamper"),
                        ("juganism_pressing", "presser")]:
        compact[kind] = []
        machines.append({"block": f"{MOD}:{block}", "type": kind, "recipes": compact[kind]})
    for job in jobs:
        kind = job["type"].split(":")[1]
        row = {"in": [[job["ingredient"], job.get("input_count", 1)]],
               "out": [job["result"]["id"], job["result"].get("count", 1)],
               "extra": [], "ticks": job["time"]}
        # The guide is built once. Preserve the same feature gates that the
        # server applies to native jobs, including optional tin and lead.
        path = juganism.DATA / "recipe" / (job["id"].split(":", 1)[1] + ".json")
        conditions = json.loads(path.read_bytes()).get("fabric:load_conditions", [])
        row["required_features"] = [gate["feature"] for gate in conditions
                                    if gate["condition"] == "jugcraft:feature_enabled"]
        if "extra_input" in job:
            extra = job["extra_input"]
            row["in"].append([extra["ingredient"], extra["count"]])
        if "third_input" in job:
            third = job["third_input"]
            row["in"].append([third["ingredient"], third["count"]])
        if "secondary" in job:
            by = job["secondary"]
            row["extra"].append([by["result"]["id"], by["result"]["count"], by["chance"]])
        if "chance" in job:
            row["chance"] = job["chance"]
        if "infusion" in job:
            row.update(infusion=job["infusion"], units=job["units"])
        compact[kind].append(row)
    # Engineering pays for an entire chain. Show the complete input bill and exact batch duration.
    forging = json.loads((juganism.RES / "jugcraft/juganism_forging.json").read_bytes())
    for family in ("alloy", "circuit"):
        rows = []
        for job in forging:
            if job["kind"] != family:
                continue
            inputs = [[job["input"], 1]]
            feeds = []
            for cell, cost in enumerate(job["costs"]):
                if cost == 0:
                    continue
                if family == "circuit" and cell:
                    inputs.append([f"{MOD}:" + ("infused", "reinforced", "atomic")[cell - 1] + "_alloy", cost])
                else:
                    material = ("redstone", "diamond", "refined_obsidian")[cell]
                    inputs.append(list(juganism.feed_example(material, cost)))
                    feeds.append([len(inputs) - 1, material, cost])
            rows.append({"in": inputs, "out": [job["result"], job["count"]], "extra": [], "ticks": job["ticks"],
                         "forge_supplies": feeds, "required_features": ["machines"]})
        machines.append({"block": f"{MOD}:{family}_forge", "type": family + "_forging", "recipes": rows})
    # These five native processors use the same MachineRecipe/JEI shape but
    # retain their owner-authored industrial recipe catalog.
    import jimtafacts_industry
    industrial = jimtafacts_industry.recipes()
    # Retained blade requirements are shared by the full sawmill and compact cutting mill.
    sawmill = next(machine for machine in machines if machine['type']=='sawing')
    sawmill['recipes'] += [{"in":[[r['ingredient'],r.get('input_count',1)]],
        "out":[r['result']['id'],r['result'].get('count',1)],"extra":[],"ticks":r['time'],
        "blade_hardness":r['blade_hardness']} for r in industrial.values() if r.get('blade_hardness',0)>0]
    for block, kind in {'jimta_compressor':'jimta_compressing',
                        'jimta_extractor':'jimta_extracting',
                        'jimta_recycler':'jimta_recycling',
                        'jimta_metal_cutter':'jimta_metal_cutting',
                        'jimta_thermal_centrifuge':'jimta_thermal_centrifuging'}.items():
        rows = [{"in":[[r['ingredient'],r.get('input_count',1)]],
                 "out":[r['result']['id'],r['result'].get('count',1)],
                 "extra":[[b['result']['id'],b['result'].get('count',1),b['chance']] for b in r.get('byproducts',[])],
                 "ticks":r['time'], "minimum_heat":r.get('minimum_heat',0), "blade_hardness":r.get('blade_hardness',0)}
                for r in industrial.values() if r['type']=='jugcraft:'+kind]
        machines.append({"block":"jugcraft:"+block,"type":kind,"recipes":rows})
    import petro
    separation = [{"items": [], "results": [], "ticks": 1, "energy_per_tick": juganism.SEPARATOR_JE * (2 if source == "heavy_water" else 1),
                   "feature": {"brine": "salt", "heavy_water": "tin"}.get(source, "machines"),
                   "fluids": [["minecraft:water" if source == "water" else "jugcraft:" + source, volume]],
                   "fluid_results": [["jugcraft:" + left, left_mb], ["jugcraft:" + right, 1]]}
                  for source, (volume, left, left_mb, right) in juganism.SEPARATION.items()]
    fluid_machines = [{"block": "jugcraft:juganism_electrolytic_separator", "type": "separating", "recipes": separation}]
    rocks = json.loads((juganism.RES / "jugcraft/juganism_petrogenic.json").read_bytes())
    fluid_machines.append({"block": "jugcraft:petrogenic_synthesizer", "type": "petrogenic", "recipes": [
        {"items": [], "results": [[row["result"], 1]], "feature": "machines", "ticks": row["ticks"],
         "energy_per_tick": row["power"], "fluids": [["minecraft:water", row["water"]], ["minecraft:lava", row["lava"]]],
         "fluid_results": []} for row in rocks]})
    gas_jobs = json.loads((juganism.RES / "jugcraft/juganism_gases.json").read_bytes())
    for block, kind, power, category in [
            ("juganism_chemical_infuser", "juganism_chemical_infusing", 200, "gas"),
            ("rotary_condensentrator", "rotary", 50, "rotary"),
            ("isotopic_centrifuge", "juganism_centrifuging", 200, "centrifuging"),
            ("solar_neutron_activator", "juganism_activating", 0, "activating"),
            ("pigment_mixer", "juganism_pigment_mixing", 200, "mixer")]:
        rows = [dict(row, items=[], results=[], ticks=1, energy_per_tick=power)
                for row in gas_jobs if row.get("column", "rotary" if "mode" in row else "mixer" if row.get("mixer") else "gas") == category]
        fluid_machines.append({"block": "jugcraft:" + block, "type": kind, "recipes": rows})
    refinery = []
    supplies = ("jugcraft:oxygen", "jugcraft:hydrogen_chloride", "jugcraft:sulfuric_acid_vapor", "minecraft:water")
    for row in json.loads((juganism.RES / "jugcraft/juganism_refinery.json").read_bytes()):
        ingredient = row["ingredient"]
        # Tier 1 asks the world's furnace recipe manager. Show only the default smeltable ores and raw items.
        stages = dict(enumerate(row["levels"], 2))
        if not (isinstance(ingredient, str) and ("storage_blocks/" in ingredient or
                                                ingredient.endswith("_block") or ingredient == "#c:ores/fluorite")):
            stages = {1: [1, 1, 0, 0, 0, 0], **stages}
        for level, (take, made, *doses) in stages.items():
            ticks = max(1, 50 * (level - 1))
            refinery.append({"items": [[ingredient, take]], "results": [[row["result"], made]],
                             "fluids": [[key, mb] for key, mb in zip(supplies, doses, strict=True) if mb],
                             "fluid_results": [], "feature": row["feature"], "ticks": ticks,
                             "energy_per_tick": take * 10_000 // ticks})
    fluid_machines.append({"block": "jugcraft:ore_refinery_controller", "type": "juganism_refining", "recipes": refinery})
    slurry = json.loads((juganism.RES / "jugcraft/juganism_slurry.json").read_bytes())
    for block, step in zip((*juganism.SLURRY_MACHINES, 'fluid_replicator', 'chemical_replicator'), (
            "dissolving", "washing", "crystallizing", "oxidizing", "reacting", "extracting", "painting",
            "nucleosynthesizing", "replicate_liquid", "replicate_gas"), strict=True):
        fluid_machines.append({"block": "jugcraft:" + block, "type": "juganism_" + step,
                               "recipes": [entry for entry in slurry if entry["step"] == step]})
    fluid_machines.append({"block": "jugcraft:thermal_evaporation_controller", "type": "juganism_evaporating",
                           "recipes": json.loads((juganism.RES / "jugcraft/juganism_evaporation.json").read_bytes())})
    for block, recipes in petro.FLUID_RECIPES.items():
        rows = [{"items": [[ref, count] for ref, count in recipe.get("items", [])],
                 "fluids": [[fluid, mb] for fluid, mb in recipe.get("fluids", [])],
                 "fluid_results": [[r[0], r[1]] for r in recipe.get("fluid_results", [])],
                 "results": [[item, count] for item, count in recipe.get("results", [])],
                 "ticks": recipe["ticks"], "tool": recipe.get("tool", ""), "retained_inputs": recipe.get("retained_inputs", []),
                 **({'result_chances': recipe['result_chances']} if recipe.get('result_chances') else {})} for recipe in recipes]
        fluid_machines.append({"block": f"{MOD}:{block}", "type": petro.FLUID_MACHINES[block]["recipe_type"],
                               "recipes": rows})
    # Industrial forms run their own capability recipes, so each form is its own category.
    import industrial_forms
    fluid_machines += industrial_forms.recipe_view()
    import starter_workshop
    for index, station in enumerate(starter_workshop.STATIONS):
        rows = []
        for _, r in starter_workshop.processes():
            if r['station'] != index: continue
            inputs = [[p['ingredient'], p['count']] for p in r['ingredients']]
            retained = []
            if index == 2:
                retained = [len(inputs), len(inputs)+1]
                inputs += [['jugcraft:basic_ceramic_lining',1],['jugcraft:ceramic_crucible',1]]
            if index == 3:
                retained += list(range(len(inputs),len(inputs)+3))
                inputs += [['jugcraft:fired_fireclay_lining',1],['jugcraft:crucible_bellows',1],['jugcraft:bulk_steel_foundry',1]]
            elif r.get('high_heat'):
                retained += [len(inputs),len(inputs)+1]
                inputs += [['jugcraft:crucible_heat_insert',1],['jugcraft:crucible_bellows',1]]
            rows.append(dict(items=inputs, fluids=[], fluid_results=[], results=[[r['result']['id'],r['result']['count']]],
                ticks=r['time'], tool=r.get('tool',{}).get('id',''), retained_inputs=retained, energy_per_tick=0))
        fluid_machines.append(dict(block='jugcraft:'+station,type='starter_'+station,recipes=rows))
    import concordance
    import acquisition
    import station_recipe_view
    # Keep the extraction of shared jobs above independent of the order used for browsing.
    # Stable sorting preserves the order of unrelated station families.
    retired = retired_stations()
    first = {"metallurgic_infusing": 0, "enriching": 1, "juganism_crushing": 2}
    machines.sort(key=lambda row: (row["block"] in retired, first.get(row["type"], 3 if row["type"] in compact else 4)))
    fluid_machines.sort(key=lambda row: row["block"] in retired)
    return {"machines": machines, "fluid_machines": fluid_machines, "retired_stations": retired,
            "concordance": concordance.recipe_view(),
            "stations": station_recipe_view.build(),
            "concordance_stations": concordance.recipe_stations(),
            "alchemy_ingredients": concordance.alchemy.recipe_ingredients(), "acquisition_info": acquisition.rows(),
            # Concordance Chunk C, C-07 (C-P57): what a Mulch Maw makes of each tag it eats, for JEI's information pages.
            "garden_compost": concordance.ecology.compost_view()}
