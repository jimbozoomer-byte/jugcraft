"""Offline contracts for the creative examples and survival shopping lists."""
from collections import Counter
from pathlib import Path
import tempfile
import unittest
import zipfile

import building_examples as examples


class BuildingExamplesTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.plans = {key: examples.plan(pack, key)
                     for pack in examples.PACKS for key in examples.PACKS[pack]}
        cls.recipes = examples.recipes()

    def test_volumes_and_empty_spaces(self):
        occupied = {"gate": 2606, "hall": 1571, "factory": 2605, "pattern_shop": 2035,
                    "sunline_dispatch": 3498}
        for key, p in self.plans.items():
            with self.subTest(key=key):
                self.assertEqual(len(p["layers"]), p["h"])
                self.assertTrue(all(len(row) == p["w"] * p["d"] for row in p["layers"]))
                cells = Counter(i for row in p["layers"] for i in row)
                self.assertEqual(-1 in cells, p["pack"] == "three-buildings")
                self.assertEqual(sum(n for i, n in cells.items()
                                     if i >= 0 and p["palette"][i]["id"] != examples.AIR), occupied[key])

    def test_fit_once_and_separate_inventory(self):
        shop = self.plans["pattern_shop"]
        for machine in ("bulk_steel_foundry", "casting_basin", "batch_metal_press"):
            self.assertEqual(shop["items"]["jugcraft:" + machine], 1)
        self.assertNotIn("jugcraft:steel_ingot", shop["items"])
        self.assertEqual(shop["stock"]["jugcraft:steel_ingot"], 128)
        self.assertEqual(shop["stock"]["jugcraft:plate_die"], 2)
        hall = self.plans["sunline_dispatch"]
        self.assertEqual(hall["items"]["jugcraft:meridian_tower_clock"], 1)
        self.assertEqual(hall["items"]["jugcraft:sunline_door"], 2)
        mill = self.plans["factory"]
        self.assertEqual(mill["items"]["jugcraft:millworks_shutter"], 3)
        self.assertEqual(mill["items"]["jugcraft:millworks_clinker_wall"], 8)
        self.assertFalse(any("diagonal_" in item for item in mill["items"]))
        gate = self.plans["gate"]
        self.assertEqual(gate["items"]["jugcraft:citadel_gate"], 3)
        self.assertEqual(gate["items"]["minecraft:water_bucket"], 1)
        self.assertEqual(gate["water"], 80)

    def test_shared_batches_and_direct_demand(self):
        brick = "jugcraft:patternshop_firebrick"
        slab, stair = brick + "_slab", brick + "_stairs"
        result = examples.materials({brick: 2, slab: 1, stair: 3}, self.recipes)
        self.assertEqual(result["gather"], {"minecraft:bricks": 3, "minecraft:clay_ball": 3,
                                            "minecraft:sandstone": 3})
        self.assertEqual(result["crafts"], {brick: 3, slab: 1, stair: 1})
        self.assertEqual(next(iter(result["crafts"])), brick)
        self.assertEqual(result["spare"], {brick: 1, slab: 5, stair: 1})

    def test_every_list_builds_in_order(self):
        by_id = {r["id"]: r for r in self.recipes}
        self.assertEqual(len(by_id), 284)
        orders = [p["items"] for p in self.plans.values()] + [dict.fromkeys(by_id, 7)]
        for wanted in orders:
            result = examples.materials(wanted, self.recipes)
            stock = Counter(result["gather"])
            for item, runs in result["crafts"].items():
                recipe = by_id[item]
                for ingredient in filter(None, recipe["slots"]):
                    stock[ingredient] -= runs
                    self.assertGreaterEqual(stock[ingredient], 0, ingredient)
                stock[item] += runs * recipe["amount"]
            stock.subtract(wanted)
            self.assertEqual(stock, Counter(result["spare"]))

    def test_cycle_fails_explicitly(self):
        with self.assertRaisesRegex(ValueError, "Cycle"):
            examples.materials({"a": 1}, [{"id": "a", "slots": ["b"]}, {"id": "b", "slots": ["a"]}])

    def test_pack_roots_and_reproducibility(self):
        with tempfile.TemporaryDirectory() as folder:
            for pack, buildings in examples.PACKS.items():
                target = Path(folder) / (pack + ".zip")
                examples.write_pack(pack, Path(folder))
                before = target.read_bytes()
                examples.write_pack(pack, Path(folder))
                self.assertEqual(target.read_bytes(), before)
                with zipfile.ZipFile(target) as archive:
                    self.assertIsNone(archive.testzip())
                    names = ["pack.mcmeta", "README.md"]
                    for key in buildings:
                        rel = examples.STRUCTURES / (key + ".nbt")
                        names.append(rel.as_posix())
                        self.assertEqual(archive.read(rel.as_posix()),
                                         (examples.EXAMPLES / pack / rel).read_bytes())
                    self.assertCountEqual(archive.namelist(), names)


if __name__ == "__main__":
    unittest.main()
