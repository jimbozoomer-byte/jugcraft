"""Keep the Moon's local building kit, orchard loop and player unlocks together."""
import json
from pathlib import Path
import unittest
import sys

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "src/main/resources"
ART = RES / "assets/jugcraft"
DATA = RES / "data/jugcraft"
TREES = {"bell_willow": "chiming_seed", "milkglass_pear": "moon_pear", "rift_spire": "ember_resin"}


def read(path):
    return json.loads(path.read_text(encoding="utf8"))


def names(node):
    if isinstance(node, dict):
        if isinstance(node.get("model"), str):
            yield node["model"]
        for child in node.values():
            yield from names(child)
    elif isinstance(node, list):
        for child in node:
            yield from names(child)


class LunarArtAudit(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        sys.path.insert(0, str(ROOT / "tools"))
        try:
            import audit_lunar_art
            cls.art = audit_lunar_art
        finally:
            sys.path.pop(0)

    def test_requires_every_generated_sample(self):
        log = [line for town in ("BELL", "MILK", "GATE")
               for area in ("court", "archive", "district")
               for line in ("Local art [pear, willow]", f"Lunar palette {town} {area} local types=2 Earth={{}}")]
        self.assertEqual(self.art.sampled(log), {"pear", "willow"})
        for incomplete in (log[:-1], log[1:], log[:-1] + [log[-1].replace("{}", "{oak=1}")]):
            with self.assertRaises(ValueError):
                self.art.sampled(incomplete)

    def test_follows_overrides_and_direct_faces(self):
        class Archive(dict):
            def read(self, name):
                return json.dumps(self[name])

        child = {"parent": "block/template", "textures": {"wood": "jugcraft:block/pear"}}
        face = {"texture": "#side"}
        template = {"textures": {"side": "#wood", "wood": "block/oak"},
                    "elements": [{"faces": {"north": face}}]}
        jars = {"minecraft": Archive({"assets/minecraft/models/block/template.json": template}),
                "jugcraft": Archive({"assets/jugcraft/models/block/bench.json": child})}
        self.assertEqual(self.art.inspect_model("jugcraft:block/bench", jars), {"block/pear"})
        for bad in ("minecraft:block/oak", "block/oak", "#missing"):
            face["texture"] = bad
            with self.assertRaises(ValueError):
                self.art.inspect_model("jugcraft:block/bench", jars)

    def test_cyclic_alias_fails(self):
        with self.assertRaises(ValueError):
            self.art.resolve("#side", {"side": "#end", "end": "#side"})


class LunarGroves(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        groups = read(ROOT / "tools/data/tablet_building_review.json")
        cls.reviewed = {key for group in groups for key in group["items"]}
        cls.stock = {key: group["allow"] for group in groups
                     if group["family"] in {"Native Moon finishes", "Lunar orchard stock", "Milkglass apiaries",
                                            "Wild lunar grove decorations", "Bellmarket boat shed"}
                     for key in group["items"]}

    def test_sample_permissions_preserve_farming(self):
        reserved = {"silver_comb", "silverbee_hive", "silverbee_hollow", "honey_pear_tart"}
        reserved.update(TREES.values())
        reserved.update(tree + "_sapling" for tree in TREES)
        self.assertEqual({k for k, v in self.stock.items() if not v}, {"jugcraft:" + k for k in reserved})
        self.assertGreaterEqual(sum(self.stock.values()), 99)
        prices = read(DATA / "alchemy/values.json")["items"]
        self.assertFalse(self.stock.keys() - prices.keys())

    def test_models_resolve_to_local_art(self):
        lang = read(ART / "lang/en_us.json")
        todo = set()
        blocks = {tree + "_cluster" for tree in TREES}
        for key in self.stock:
            name = key.split(":")[1]
            prefix = "item"
            if (ART / "blockstates" / (name + ".json")).exists():
                blocks.add(name)
                prefix = "block"
            self.assertIn(prefix + ".jugcraft." + name, lang)
            todo.update(names(read(ART / "items" / (name + ".json"))))
        for name in blocks:
            todo.update(names(read(ART / "blockstates" / (name + ".json"))))
            self.assertTrue(read(DATA / "loot_table/blocks" / (name + ".json"))["pools"])
        seen = set()
        while todo:
            key = todo.pop()
            if key in seen or not key.startswith("jugcraft:"):
                continue
            seen.add(key)
            model = read(ART / "models" / (key.split(":")[1] + ".json"))
            if "parent" in model:
                todo.add(model["parent"])
            for tex in model.get("textures", {}).values():
                if tex.startswith("#"):
                    continue
                self.assertTrue(tex.startswith("jugcraft:"), (key, tex))
                path = ART / "textures" / (tex.split(":")[1] + ".png")
                self.assertEqual(path.read_bytes()[:8], bytes.fromhex("89504e470d0a1a0a"), path)
        self.assertGreater(len(seen), 200)

    def test_harvest_to_cutting_and_native_joinery(self):
        for wood, crop in TREES.items():
            recipe = read(DATA / "recipe" / (wood + "_sapling.json"))
            self.assertEqual(recipe["ingredients"], ["jugcraft:" + crop])
            self.assertEqual(recipe["result"]["id"], "jugcraft:" + wood + "_sapling")
            stages = read(ART / "blockstates" / (wood + "_cluster.json"))["variants"]
            self.assertEqual(set(stages), {"growth=" + str(i) for i in range(4)})
            self.assertEqual(len(set(names(stages))), 4)
            fence = wood + "_fence"
            models = set(names(read(ART / "blockstates" / (fence + ".json"))))
            self.assertIn("jugcraft:block/diagonal/" + fence, models)
            for suffix in ("stairs", "slab", "fence", "fence_gate", "door", "trapdoor", "sign",
                           "hanging_sign", "button", "pressure_plate", "ladder", "bookshelf", "workbench", "chart_table"):
                self.assertTrue(self.stock["jugcraft:" + wood + "_" + suffix])

    def test_unlocks_point_to_craftable_items(self):
        unlocks = list((DATA / "advancement/recipes/lunar").glob("*.json"))
        # Mars now shares this recipe directory. Verify every unlock and
        # keep the lunar coverage threshold independent of the other towns.
        lunar_unlocks = 0
        for path in unlocks:
            self.assertEqual(read(path)["rewards"]["recipes"], ["jugcraft:" + path.stem])
            recipe = read(DATA / "recipe" / path.name)
            result = recipe["result"]["id"]
            self.assertIn(result, self.reviewed)
            if result in self.stock:
                lunar_unlocks += 1
        self.assertGreaterEqual(lunar_unlocks, 104)

    def test_aging_bays_have_two_ends_and_one_live_batch(self):
        parts = read(ART / "blockstates/lunar_aging_rack.json")["multipart"]
        for facing in ("north", "east", "south", "west"):
            for left in ("true", "false"):
                for right in ("true", "false"):
                    for stage in range(10):
                        state = dict(facing=facing, join_left=left, join_right=right, batch=str(stage))
                        models = [p["apply"]["model"].split(":")[1] for p in parts
                                  if all(state[k] == v for k, v in p["when"].items())]
                        self.assertCountEqual(models, [
                            "block/lunar_aging_rack_" + str(stage),
                            "block/lunar_aging_rack_left_" + ("joint" if left == "true" else "end"),
                            "block/lunar_aging_rack_right_" + ("joint" if right == "true" else "end"),
                        ])
        for key in set(names(parts)):
            model = read(ART / "models" / (key.split(":")[1] + ".json"))
            for texture in model["textures"].values():
                self.assertTrue(texture.startswith("jugcraft:"))
                self.assertTrue((ART / "textures" / (texture.split(":")[1] + ".png")).is_file(), texture)
