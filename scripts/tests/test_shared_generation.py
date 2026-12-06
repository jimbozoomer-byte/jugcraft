"""Regressions where a later contributor to a shared resource hid earlier content."""
import json
from pathlib import Path
import sys
import unittest

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "src/main/resources"
sys.path.insert(0, str(ROOT / "tools"))


class SharedGenerationTests(unittest.TestCase):
    def test_tutorial_icon_does_not_replace_construction_page(self):
        import handbook
        pages = [page for chapter in handbook.build()["chapters"] for page in chapter["pages"]]
        recipes = [p for p in pages if p.get("icon") == "jugcraft:brine_concentrator" and p.get("craft")]
        self.assertEqual(len(recipes), 1)
        self.assertEqual(recipes[0]["craft"]["result"], "jugcraft:brine_concentrator")

    def test_standalone_collections_survive_shared_generation(self):
        from night_letters import TEXT
        from christmas_furnishing_data import UNIFORM_TOOLTIPS
        lang = json.loads((RES / "assets/jugcraft/lang/en_us.json").read_bytes())
        for key, value in TEXT.items():
            self.assertEqual(lang["oriel.jugcraft." + key], value)
        for key, value in UNIFORM_TOOLTIPS.items():
            self.assertEqual(lang[key], value)
        self.assertEqual(lang["message.jugcraft.reverie.cast_name"].count("%s"), 3)
        self.assertTrue(lang["entity.minecraft.villager.jugcraft.astrologer"])
        self.assertTrue(lang["item.jugcraft.night_letter"])
        jobs = json.loads((RES / "data/minecraft/tags/point_of_interest_type/acquirable_job_site.json").read_bytes())
        self.assertEqual(jobs["values"].count("jugcraft:astrologer"), 1)

    def test_placed_food_uses_final_imported_labels(self):
        lang = json.loads((RES / "assets/jugcraft/lang/en_us.json").read_bytes())
        for row in json.loads((ROOT / "tools/food_servings_catalog.json").read_bytes()):
            key = row["id"].replace(":", ".")
            label = lang.get("item." + key, lang.get("block." + key))
            if label:
                self.assertEqual(lang["block.jugcraft.food_serving." + key], "Placed " + label, key)
