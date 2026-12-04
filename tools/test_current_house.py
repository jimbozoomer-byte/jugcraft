"""Verify the packaged Current House, its lesson circuit and each charge indicator."""
import gzip
import json
import unittest

import model_writer
from current_house import OUT, SIZE, build
from home_works import CATALOG, models
from retro_game_shop import nbt_bytes


class CurrentHouseTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.design = build()
        cls.cells = {tuple(b["pos"]): cls.design["palette"][b["state"]] for b in cls.design["blocks"]}

    def test_template(self):
        self.assertEqual(gzip.decompress(OUT.read_bytes()), gzip.decompress(nbt_bytes(self.design)))
        self.assertEqual(len(self.cells), len(self.design["blocks"]))
        self.assertTrue({"jugcraft:" + k for k in CATALOG} <= {v["id"] for v in self.cells.values()})
        for p in self.cells:
            self.assertTrue(all(0 <= v < n for v, n in zip(p, SIZE)))

    def test_lesson(self):
        for x, k in enumerate(["ley_pylon", "dynamo", "iron_shaft", "hand_crank"], 13):
            self.assertEqual(self.cells[x, 2, 9]["id"], "jugcraft:" + k)
            self.assertEqual(self.cells[x if x != 13 else 12, 1, 10]["properties"]["facing"], "west")
        self.assertEqual(self.cells[16, 2, 9]["properties"]["facing"], "west")
        self.assertEqual(self.cells[15, 2, 9]["properties"]["axis"], "x")
        self.assertEqual(self.cells[13, 2, 10]["properties"]["facing"], "south")
        self.assertEqual(self.cells[13, 3, 9]["id"], "jugcraft:works_lamp")
        for z in range(11, 27):
            for y in (1, 2):
                self.assertEqual(self.cells.get((14, y, z), {"id": "minecraft:air"})["id"], "minecraft:air")

    def test_models(self):
        art = models()
        extras = {"works_meter_" + str(i) for i in range(1, 6)} | {"works_lamp_lit"}
        self.assertEqual(set(art), set(CATALOG) | extras)
        for k, v in art.items():
            path = OUT.parents[4] / "assets/jugcraft/models/block/home" / (k + ".json")
            model_writer.finish_elements(v["elements"])
            self.assertEqual(json.loads(path.read_bytes()), v, k)
        self.assertEqual(len({json.dumps(art["works_meter" + s]) for s in ("", "_1", "_2", "_3", "_4", "_5")}), 6)
        self.assertNotEqual(art["works_lamp"], art["works_lamp_lit"])


if __name__ == "__main__":
    unittest.main()
