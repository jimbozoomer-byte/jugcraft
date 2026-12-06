"""Check the inn, current prices, town signs and uninterrupted route to both residents."""
import gzip
import json
import unittest

import model_writer
import town_shops
import town_wayfinding
from copper_kettle import OUT, SIZE, build
from home_kettle import CATALOG, models
from retro_game_shop import nbt_bytes


class KettleTests(unittest.TestCase):
    def test_example(self):
        data = build()
        self.assertEqual(gzip.decompress(OUT.read_bytes()), gzip.decompress(nbt_bytes(data)))
        cells = {tuple(b["pos"]): data["palette"][b["state"]]["id"] for b in data["blocks"]}
        self.assertEqual(len(cells), len(data["blocks"]))
        self.assertTrue({"jugcraft:" + k for k in CATALOG} <= set(cells.values()))
        for pos in cells:
            self.assertTrue(all(0 <= v < n for v, n in zip(pos, SIZE)))
        for x in (6, 18):
            for z in (6, 7, 9, 10, 11):
                for y in (1, 2):
                    self.assertEqual(cells[x, y, z], "minecraft:air")
        for z in range(10, 23):
            self.assertIn(cells.get((12, 1, z)), (None, "minecraft:air", "jugcraft:kettle_runner"))
            self.assertIn(cells.get((12, 2, z)), (None, "minecraft:air"))
        self.assertEqual(data["entities"], [])

    def test_shops_and_signs(self):
        folder = OUT.parents[2] / "town"
        shops = json.loads((folder / "shops.json").read_bytes())["shops"]
        self.assertEqual(shops, town_shops.data())
        self.assertEqual(town_shops.loop_errors(), [])
        self.assertEqual(shops["bakery_counter"]["hours"], [1000, 12000])
        self.assertEqual(shops["tavern_supper"]["hours"], [0, 24000])
        signs = json.loads(gzip.decompress((folder / "town.json.gz").read_bytes()))["signs"]
        for role in ("baker", "innkeeper"):
            self.assertIn(town_wayfinding.SHOP_LINES[role], [s["lines"] for s in signs])

    def test_models(self):
        for k, v in models().items():
            path = OUT.parents[4] / "assets/jugcraft/models/block/home" / (k + ".json")
            model_writer.finish_elements(v["elements"])
            self.assertEqual(json.loads(path.read_bytes()), v, k)


if __name__ == "__main__":
    unittest.main()
