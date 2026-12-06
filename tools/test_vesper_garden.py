"""Check the saved garden, live lessons, display stems and physical gallery pieces."""
import gzip
import json
import unittest

import market_stock
import model_writer
from home_vesper import CATALOG, SPECIES, models
from retro_game_shop import nbt_bytes
from vesper_garden import OUT, SIZE, build


class GardenTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.data = build()
        cls.cells = {tuple(row["pos"]): cls.data["palette"][row["state"]] for row in cls.data["blocks"]}

    def test_structure(self):
        self.assertEqual(gzip.decompress(OUT.read_bytes()), gzip.decompress(nbt_bytes(self.data)))
        self.assertEqual(len(self.cells), len(self.data["blocks"]))
        self.assertTrue({"jugcraft:" + k for k in CATALOG} <= {s["id"] for s in self.cells.values()})
        for pos in self.cells:
            self.assertTrue(all(0 <= v < n for v, n in zip(pos, SIZE)))

    def test_live_beds(self):
        for i, key in enumerate(SPECIES):
            side = -1 if i < 4 else 1
            x, z = 19 + 4 * side, 13 + 5 * (i % 4)
            self.assertEqual(self.cells[x, 0, z]["id"], "minecraft:grass_block")
            self.assertEqual(self.cells[x, 1, z]["id"], "jugcraft:" + key)
            dial = self.cells[x - side, 1, z]
            self.assertEqual(dial["id"], "jugcraft:vesper_reader")
            self.assertEqual(dial["properties"]["facing"], "east" if side < 0 else "west")
        self.assertEqual(self.cells[19, 1, 4]["id"], "jugcraft:observatory")
        self.assertFalse(any(x == 19 and z == 4 and h > 1 for x, h, z in self.cells))
        for z in range(5, 35):
            for y in (1, 2):
                self.assertEqual(self.cells.get((19, y, z), {"id": "minecraft:air"})["id"], "minecraft:air")

    def test_flower_stock(self):
        self.assertEqual(market_stock.JAVA.read_text(encoding="utf8"), market_stock.java())
        items = [item["id"] for row in self.data["blocks"] for item in row.get("nbt", {}).get("items", [])]
        self.assertCountEqual(items, ["jugcraft:" + k for k in SPECIES])
        for key in SPECIES:
            item = OUT.parents[4] / "assets/jugcraft/items/market_stock/jugcraft" / (key + ".json")
            self.assertEqual(json.loads(item.read_bytes())["model"]["model"], "jugcraft:block/market_stock/" + key)

    def test_art(self):
        for k, v in models().items():
            path = OUT.parents[4] / "assets/jugcraft/models/block/home" / (k + ".json")
            model_writer.finish_elements(v["elements"])
            self.assertEqual(json.loads(path.read_bytes()), v, k)


if __name__ == "__main__":
    unittest.main()
