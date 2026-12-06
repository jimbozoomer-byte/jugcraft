"""Keep the physical book, reader, crafting grids and advancement progress in sync."""
import json
from pathlib import Path
import unittest

import blackpine_atlas as atlas

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
DATA = ROOT / "data/jugcraft"
ASSETS = ROOT / "assets/jugcraft"


def read(path):
    return json.loads(path.read_bytes())


class AtlasTest(unittest.TestCase):
    def setUp(self):
        self.pages = read(DATA / "blackpine_atlas.json")

    def test_saved_pages_and_routes(self):
        self.assertEqual(self.pages, atlas.pages(DATA))
        self.assertEqual(tuple(p["trail"] for p in self.pages["stops"]), atlas.TRAILS)
        self.assertEqual(len({p["icon"] for p in self.pages["goods"]}), 120)
        for pages in self.pages.values():
            for page in pages:
                self.assertIn(page["trail"], ("", *atlas.TRAILS))
                self.assertTrue(page["note"].strip())

    def test_grids_against_shipped_recipes(self):
        for page in self.pages["goods"]:
            if not page["cells"]:
                continue
            with self.subTest(item=page["icon"]):
                recipe = read(DATA / "recipe" / (page["icon"].split(":")[1] + ".json"))
                self.assertEqual(recipe["result"]["id"], page["icon"])
                self.assertEqual(recipe["result"].get("count", 1), page["count"])
                rows = recipe["pattern"]
                grid = [recipe["key"].get(c, "") for row in rows for c in row.ljust(3)]
                self.assertEqual(grid + [""] * (9 - len(grid)), page["cells"])

    def test_progress_uses_actual_criteria_and_translations(self):
        names = read(ASSETS / "lang/en_us.json")
        for page in self.pages["goals"]:
            doc = read(DATA / "advancement/long_night" / (page["goal"] + ".json"))
            self.assertEqual(len(doc["criteria"]), page["count"])
            for key in ("title", "note"):
                self.assertTrue(names[page[key]])

    def test_all_rotations_and_distinct_scenes(self):
        states = read(ASSETS / "blockstates/blackpine_atlas.json")["variants"]
        self.assertEqual(len(states), 32)
        scenes = set()
        for i, trail in enumerate(atlas.TRAILS):
            name = "block/blackpine_atlas_" + trail
            for facing, angle in atlas.FACING_Y.items():
                state = states[f"facing={facing},page={i}"]
                self.assertEqual(state, {"model": "jugcraft:" + name, "y": angle})
            model = read(ASSETS / "models" / (name + ".json"))
            for path in model["textures"].values():
                self.assertTrue((ASSETS / "textures" / (path.split(":")[1] + ".png")).is_file())
            for part in model["elements"]:
                # Painted edge shading extends a fraction of a pixel into the support.
                for low, high in zip(part["from"], part["to"]):
                    self.assertTrue(-.1 <= low < high <= 16, (name, low, high))
            scenes.add(json.dumps(model["elements"], sort_keys=True))
        self.assertEqual(len(scenes), 8)


if __name__ == "__main__":
    unittest.main()
