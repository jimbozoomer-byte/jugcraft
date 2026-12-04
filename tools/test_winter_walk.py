"""The separate creative exhibition must agree with its six source buildings."""
import json
import tempfile
import unittest
from pathlib import Path
from zipfile import ZipFile

import export_winter_walk as walk
import winter_walk_guide as guide
from retro_game_shop import nbt_bytes


class WinterWalkTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.walk = walk.build()
        cls.cells = {tuple(b["pos"]): cls.walk["palette"][b["state"]]["id"] for b in cls.walk["blocks"]}

    def test_manual_only(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "walk.zip"
            walk.export(path)
            with ZipFile(path) as z:
                name = "data/winter_walk/structure/exhibition.nbt"
                self.assertEqual(set(z.namelist()), {"pack.mcmeta", name})
                self.assertEqual(json.loads(z.read("pack.mcmeta"))["pack"]["min_format"], 121)
                self.assertEqual(z.read(name), nbt_bytes(self.walk))
        self.assertFalse(self.walk["entities"])

    def test_all_pieces_and_stock(self):
        sets = ("market_", "vesper_", "oriel_", "dome_", "works_", "kettle_")
        expected = {k for k in walk.home_interiors.CATALOG if k.startswith(sets) and k != "market_kitchen_shelf"}
        for row in walk.exhibits():
            self.assertEqual(len(row), 8)
            for stall in row:
                expected.update(stall)
        self.assertEqual(len(expected), 524)
        self.assertFalse({"jugcraft:" + k for k in expected} - set(self.cells.values()))
        saved = lambda t: sorted(json.dumps(b["nbt"], sort_keys=True) for b in t["blocks"] if "nbt" in b)
        self.assertEqual(saved(self.walk), sorted(item for _, m in walk.NORTH + walk.SOUTH for item in saved(m.build())))

    def test_guide_recipes_and_maps(self):
        mapped = {k.removeprefix("jugcraft:") for k in self.cells.values() if k.startswith("jugcraft:")}
        self.assertTrue(set(guide.pieces) <= mapped)
        self.assertEqual(len(guide.pieces), 524)
        self.assertTrue(set(guide.tips) <= set(guide.pieces))
        self.assertEqual(set(guide.pieces.values()), {room[0] for room in guide.rooms if room[0]})
        names = set()
        models = {}
        for key in guide.pieces:
            recipe = guide.read(guide.d / "recipe" / (key + ".json"))
            self.assertEqual(recipe["type"], "minecraft:crafting_shapeless")
            self.assertEqual(recipe["result"]["id"], "jugcraft:" + key)
            self.assertTrue(1 <= len(recipe["ingredients"]) <= 9)
            self.assertTrue(all(isinstance(v, str) and not v.startswith("#") for v in recipe["ingredients"]))
            names.add(guide.title("jugcraft:" + key))
            path = guide.ROOT / "assets/jugcraft/models/block/home" / (key + ".json")
            model = guide.read(path)
            signature = json.dumps([model["textures"], model["elements"]], sort_keys=True)
            self.assertIsNone(models.get(signature), f"{key} repeats {models.get(signature)}")
            models[signature] = key
        self.assertEqual(len(names), len(guide.pieces))

    def test_passages_and_rotation(self):
        self.assertEqual(len(self.walk["blocks"]), len(self.cells))
        example = dict(facing="north", east="true", west="false", half="top", shape="inner_left")
        self.assertEqual(walk.rotate(walk.rotate(example)), example)
        self.assertEqual(walk.rotate(example)["west"], "true")
        for x in range(121):
            for z in range(109):
                self.assertIn((x, 0, z), self.cells)
        for z in (47, 56, 70, 79):
            for x in range(1, 120):
                for y in (1, 2):
                    self.assertIsNone(self.cells.get((x, y, z)), (x, y, z))
        for x in (55, 60, 65):
            for z in (range(42, 85) if x == 60 else range(56, 71)):
                if x == 60 and 60 <= z <= 66:
                    continue
                for y in (1, 2):
                    self.assertIsNone(self.cells.get((x, y, z)), (x, y, z))


if __name__ == "__main__":
    unittest.main()
