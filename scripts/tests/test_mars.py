"""Check Mars as shipped, including alternate block states and the two kitchen letters."""
import json
import struct
import sys
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))
RES = ROOT / "src/main/resources"
ART = RES / "assets/jugcraft"
DATA = RES / "data/jugcraft"


def read(path):
    return json.loads(path.read_text(encoding="utf8"))


def models(node):
    if isinstance(node, dict):
        if isinstance(node.get("model"), str):
            yield node["model"]
        for child in node.values():
            yield from models(child)
    elif isinstance(node, list):
        for child in node:
            yield from models(child)


class MarsAssets(unittest.TestCase):
    def test_packaged_glass_texture(self):
        from audit_lunar_art import resolve
        glass = read(ART / "models/block/pressure_glass.json")["textures"]
        self.assertEqual(resolve("#side", dict(glass, side="#all")), "block/pressure_glass")
        self.assertEqual(resolve("#a", {"a": "jugcraft:block/reed"}), "block/reed")
        for bad in ({}, {"sprite": "#a"}, {"sprite": "minecraft:block/glass"}):
            with self.subTest(bad=bad), self.assertRaises(ValueError):
                resolve("#a", {"a": bad})

    def test_offline_registrations(self):
        import mars_registry
        entries = mars_registry.entries()
        blocks = entries["block"]
        items = entries["item"]
        self.assertFalse(blocks - items)
        self.assertFalse(mars_registry.NO_RECOVERY - items)
        self.assertTrue({"rose_rind_wedge", "rose_rind_wheel"} <= blocks)
        # Exercise each generated family, including the far end of both arrays.
        for region in ("water_stair", "twin_sails", "wind_harp"):
            self.assertIn(region + "_chart", items - blocks)
            self.assertIn(region + "_loom", blocks)
            self.assertIn(region + "_hanging", blocks)
        for film in ("first_step", "empty_stage", "last_arrival"):
            self.assertIn(film + "_print", blocks)
            self.assertIn(film + "_reel", blocks)
        for prefix, count in (("soundings_", 3), ("lost_shore_", 6)):
            self.assertEqual({x for x in blocks if x.startswith(prefix) and x[len(prefix):].isdigit()},
                             {prefix + str(n) for n in range(1, count + 1)})
        for folder, keys in (("items", items), ("blockstates", blocks)):
            for key in sorted(keys):
                with self.subTest(folder=folder, key=key):
                    self.assertTrue(read(ART / folder / (key + ".json")))

    def test_rose_rind_ingredients(self):
        import mars_registry

        recipe = read(DATA / "recipe/rose_rind_wheel.json")
        grid = [[recipe["key"].get(cell) for cell in row] for row in recipe["pattern"]]
        cheese = "jugcraft:milkglass_cloud_cheese"
        self.assertEqual(grid, [[None, cheese, None],
                                [cheese, "jugcraft:rose_salt", cheese],
                                [None, cheese, None]])
        self.assertEqual(recipe["result"]["id"], "jugcraft:rose_rind_wheel")
        self.assertEqual(recipe["result"].get("count", 1), 1)
        # Both ingredients and the finished servings have zero recoverable metal.
        foods = {key.removeprefix("jugcraft:") for key in recipe["key"].values()}
        foods.update(("rose_rind_wheel", "rose_rind_wedge"))
        self.assertFalse(foods - mars_registry.NO_RECOVERY)

    def test_expedition_faces(self):
        # Include brief film exposures and intermediate brood stages.
        import art_check
        names = """
            amber_seam_basalt bellmarket_pennant boatwright_sign cabin_quilt canal_tide_clock
            empty_stage_print empty_stage_reel expedition_bunk expedition_camera expedition_enamel
            expedition_grating expedition_ladder expedition_orange expedition_pillow expedition_rib
            fallen_pear_blossoms film_case first_step_print first_step_reel harbor_miniature
            last_arrival_print last_arrival_reel mirror_beetle_basin platform_chevron prop_crate
            prop_saucer saucer_basalt saucer_glass saucer_script saucer_silver sealed_willow
            pressure_glass sunburst_glass honey_kiln_bricks verdigris_faience glassworks_embers
            reed_carillon wind_date mirror_burrow pearl_ashlar ammonite_limestone deep_sea_tile
            whitecap_frieze soundings_1 soundings_2 soundings_3 tidal_lining conch_valve red_broadcast
            glazier_date_mat saucer_post miniature_canal_pump horizon_capstone stage_saucer returning_saucer
            shore_projector stage_aerial stage_capsule stage_foil stage_landing_foot studio_earth
            studio_floodlight studio_sky studio_strip_light sunwheel_tart tram_bell tram_guide
            twin_sails_hanging twin_sails_loom water_stair_hanging water_stair_loom willow_fringe
            willow_landing wind_harp_hanging wind_harp_loom wind_packed_ochre zero_wind_mast
        """.split()
        refs = {ref for name in names for ref in models(read(ART / "blockstates" / (name + ".json")))}
        paths = [ART / "models" / (ref.removeprefix("jugcraft:") + ".json") for ref in sorted(refs)]
        errors, _, count = art_check.check_model_files((path, (ART,)) for path in paths)
        self.assertGreater(count, len(names))
        self.assertEqual([], errors)

    def test_terraces(self):
        biome = read(DATA / "worldgen/biome/martian_seabed.json")
        self.assertIn(["jugcraft:canal_sites"], biome["features"])
        placement = read(DATA / "worldgen/placed_feature/canal_sites.json")
        self.assertEqual(placement["feature"], "jugcraft:canal_sites")
        self.assertEqual(read(DATA / "worldgen/feature/canal_sites.json"),
                         dict(type="jugcraft:canal_sites", schema=1, enabled=True, spacing=24))

    def test_model_bindings(self):
        families = {"Martian building materials", "Canal market furnishings", "Martian farming",
                    "River temple", "Canal navigation", "Water Stair mirror", "Canal hangings", "Canal looms",
                    "Station Zero furnishings", "Station Zero exhibits", "Lost Shore Projector",
                    "Mirror beetle harvest", "Canal nursery", "Wild lunar grove decorations", "Bellmarket boat shed",
                    "Glass market and old sea masonry", "Singing Cut farms and archive", "Martian equipment and film rewards"}
        review = read(ROOT / "tools/data/tablet_building_review.json")
        keys = {item.split(":")[1] for group in review if group["family"] in families for item in group["items"]}
        self.assertTrue({"canal_sluice", "sunward_gratin", "martian_wind_string", "mesa_afterimage"} <= keys)
        names = read(ART / "lang/en_us.json")
        pending = set()
        for key in sorted(keys):
            self.assertTrue(any(names.get(kind + ".jugcraft." + key) for kind in ("item", "block")), key)
            pending.update(models(read(ART / f"items/{key}.json")))
            state = ART / f"blockstates/{key}.json"
            if state.exists():
                pending.update(models(read(state)))
        seen = set()
        while pending:
            ref = pending.pop()
            if ref in seen or not ref.startswith("jugcraft:"):
                continue
            seen.add(ref)
            model = read(ART / ("models/" + ref.split(":")[1] + ".json"))
            pending.add(model.get("parent", ""))
            textures = model.get("textures", {})
            for binding in textures.values():
                if isinstance(binding, dict):
                    binding = binding["sprite"]
                if binding.startswith("jugcraft:"):
                    path = ART / ("textures/" + binding.split(":")[1] + ".png")
                    self.assertTrue(path.is_file(), (ref, binding))
            for element in model.get("elements", []):
                for face in element["faces"].values():
                    self.assertIn(face["texture"].removeprefix("#"), textures, ref)
                    self.assertTrue(all(0 <= v <= 16 for v in face.get("uv", [])), (ref, face))
        self.assertGreater(len(seen), 75)

    def test_residents_and_panels(self):
        for pair in [("martian_grower", "martian_surveyor", "martian_pilot"), ("canal_chicken", "canal_chicken_iris")]:
            skins = {(ART / f"textures/entity/{name}.png").read_bytes() for name in pair}
            self.assertEqual(len(skins), len(pair))
        panels = {tuple(models(read(ART / f"blockstates/lost_shore_{n}.json"))) for n in range(1, 7)}
        self.assertEqual(len(panels), 6)

    def test_vehicle_and_pollinator_atlases(self):
        rigs = {
            "martian_pilot": {"hull", "pole", "cargo", "head"},
            "post_saucer": {"hull", "rim"},
            "sailback": {"leg0", "leg1", "leg2", "pack", "head", "sail"},
            "keeper_of_tides": {"leg0", "leg1", "leg2", "lid0", "lid1", "crown", "claw0", "claw1"},
            "red_archivist": {"head", "book", "arm0", "arm1", "reed"},
            "hover_freight_cart": {"hull", "load", "lift"},
            "studio_tram": {"body", "lamps"},
            "mirror_beetle": {"fruit", "left_mirror", "right_mirror", "left_silk", "right_silk", "pollen"},
            "willow_post_boat": {"hull", "port", "starboard"},
        }
        for key, moving in rigs.items():
            rig = read(ART / f"wildlife_models/{key}.json")
            png = (ART / f"textures/entity/{key}.png").read_bytes()
            width, height = struct.unpack(">II", png[16:24])
            self.assertEqual([width, height], rig["textureSize"], key)
            parents = {"$mesh"}
            for part in rig["parts"]:
                self.assertIn(part["parent"], parents, (key, part["name"]))
                parents.add(part["name"])
                for cube in part["cubes"]:
                    w, h, d = cube["box"][3:]
                    u, v = cube["uv"]
                    self.assertGreaterEqual(min(u, v), 0)
                    self.assertLessEqual(u+2*(w+d), width, key)
                    self.assertLessEqual(v+h+d, height, key)
            self.assertTrue(moving <= parents, key)

    def test_cut_states_and_worn_layers(self):
        for name, prop, count in (("mirror_burrow", "shell", 4), ("wind_date", "part", 5),
                                  ("tidal_lining", "depth", 4), ("miniature_canal_pump", "motion", 7),
                                  ("stage_saucer", "motion", 7), ("returning_saucer", "motion", 7)):
            variants = read(ART / f"blockstates/{name}.json")["variants"]
            self.assertEqual({f"{prop}={i}" for i in range(count)}, set(variants))
            self.assertEqual(count, len({v["model"] for v in variants.values()}))
        for key in ("surveyor", "eva_surveyor"):
            layers = read(ART / f"equipment/{key}.json")["layers"]
            for kind in ("humanoid", "humanoid_leggings"):
                names = [v["texture"] for v in layers[kind]]
                self.assertEqual((["jugcraft:eva"] if key.startswith("eva_") else []) + ["jugcraft:surveyor"], names)
                png = (ART / f"textures/entity/equipment/{kind}/surveyor.png").read_bytes()
                self.assertEqual((64, 32), struct.unpack(">II", png[16:24]))
        post = read(ART / "blockstates/saucer_post.json")["variants"]
        self.assertEqual(set(post), {f"facing={face},mail={n}"
                                    for face in ("north", "east", "south", "west") for n in range(3)})
        for key in ("pressure_glass", "sunburst_glass"):
            binding = read(ART / f"models/block/{key}.json")["textures"]["all"]
            self.assertTrue(binding["force_translucent"])
        self.assertNotEqual((ART / "textures/entity/sailback.png").read_bytes(),
                            (ART / "textures/entity/sailback_salt.png").read_bytes())

    def test_films_and_instruments(self):
        films = []
        for title in ("first_step", "empty_stage", "last_arrival"):
            parts = read(ART / f"blockstates/{title}_reel.json")["multipart"]
            slides = {int(frame): p["apply"]["model"] for p in parts
                      if "_slide_" in p["apply"]["model"] for frame in p["when"]["frame"].split("|")}
            self.assertEqual(set(slides), set(range(1, 13)))
            images = set()
            for model in slides.values():
                obj = read(ART / ("models/" + model.split(":")[1] + ".json"))
                for ref in obj["textures"].values():
                    if "_slide_" in ref:
                        images.add((ART / ("textures/" + ref.split(":")[1] + ".png")).read_bytes())
            self.assertGreaterEqual(len(images), 8, title)
            films.append(images)
        self.assertFalse(any(a & b for i, a in enumerate(films) for b in films[:i]))
        clock = read(ART / "blockstates/canal_tide_clock.json")["multipart"]
        for facing in ("north", "east", "south", "west"):
            positions = [p["when"] for p in clock if p["when"].get("facing") == facing]
            self.assertEqual({int(p["hand"]) for p in positions if "hand" in p}, set(range(16)))
            self.assertEqual({int(p["tide"]) for p in positions if "tide" in p}, {0, 1, 2})

    def test_wild_grove_and_landing(self):
        features = read(DATA / "worldgen/biome/moon.json")["features"]
        self.assertIn(["jugcraft:choir_field", "jugcraft:lunar_districts", "jugcraft:wild_grove", "jugcraft:lunar_survey"], features)
        for folder, key in [("placed_feature","feature"), ("feature","type")]:
            self.assertEqual(read(DATA / f"worldgen/{folder}/lunar_survey.json")[key], "jugcraft:lunar_survey")
        self.assertEqual(read(DATA / "worldgen/placed_feature/wild_grove.json")["feature"], "jugcraft:wild_grove")
        self.assertEqual(read(DATA / "worldgen/feature/wild_grove.json")["type"], "jugcraft:wild_grove")
        prices = read(DATA / "alchemy/values.json")["items"]
        allowed = {v if isinstance(v, str) else v["id"]
                   for v in read(DATA / "tags/item/tablet_outputs.json")["values"]}
        for key in ("willow_fringe", "fallen_pear_blossoms", "amber_seam_basalt", "sealed_willow",
                    "bellmarket_pennant", "boatwright_sign", "willow_landing"):
            name = "jugcraft:" + key
            self.assertIn(name, allowed)
            self.assertGreater(prices[name]["numerator"], 0)
            self.assertEqual(read(DATA / f"recipe/{key}.json")["result"]["id"], name)
            self.assertEqual(read(DATA / f"loot_table/blocks/{key}.json")["pools"][0]["entries"][0]["name"], name)
        for key in ("canal_tide_clock", "harbor_miniature", "first_step_print", "glass_fig", "mirror_beetle_pod"):
            self.assertNotIn("jugcraft:" + key, allowed)

    def test_copyable_letters(self):
        for card, dish, cheese, crop in [
                ("milkglass_recipe_card", "crescent_figs", "crescent_cream_wedge", "helix_fig"),
                ("canal_recipe_card", "sunward_gratin", "sunward_gold_wedge", "reed_grain")]:
            note = "jugcraft:" + card
            copy = read(DATA / f"recipe/{card}.json")
            self.assertCountEqual(copy["ingredients"], [note, "minecraft:paper"])
            self.assertEqual(copy["result"], dict(id=note, count=2))
            view = read(ART / f"models/block/{dish}.json")["display"]["gui"]
            self.assertGreaterEqual(view["rotation"][0], 40, "Show the filling in inventory")
            meal = read(DATA / f"recipe/{dish}.json")
            self.assertCountEqual(meal["ingredients"], ["jugcraft:" + cheese] + ["jugcraft:" + crop] * 2)
            unlock = read(DATA / f"advancement/recipes/wayfarer/{card}.json")
            self.assertIn(dict(items=note), unlock["criteria"]["sample"]["conditions"]["items"])
            self.assertCountEqual(unlock["rewards"]["recipes"], [note, "jugcraft:" + dish])
