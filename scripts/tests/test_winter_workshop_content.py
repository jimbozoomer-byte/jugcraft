"""Cross-check the December 7 craftable sets without booting a world."""
from fractions import Fraction
from pathlib import Path
import sys
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "tools"))
import tablet_building_sets as tablet


class WinterWorkshopContent(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.values = tablet.read(tablet.VALUES)["items"]
        cls.allowed = tablet.ids(tablet.read(tablet.OUTPUTS))
        family, _ = tablet.selection()
        cls.camp = {k.split(":")[1] for k, v in family.items() if v == "woodland"}
        cls.signs = {"snowy_" + s + "_sign" for s in ("pet", "blacksmith", "cosmetics", "general_store", "furniture")}
        cls.figures = {"little_elf_bearer", "pocket_santa_sleigh", "gold_ribbon_parcel"}
        cls.clothing = set(("rednose_hood rednose_jumper rednose_trousers parcel_bow_hat parcel_costume "
                            "jingle_crown folded_santa_cap workshop_bib workshop_overalls parade_drum "
                            "frosty_hood frosty_suit ice_bow_candy_cane starlight_tree_hood starlight_tree_dress").split())

    def recipe(self, name):
        doc = tablet.read(tablet.DATA / "recipe" / (name + ".json"))
        self.assertEqual(doc["result"]["id"], "jugcraft:" + name)
        return doc

    def test_furniture_and_clothing_respect_the_farming_switch(self):
        self.assertGreaterEqual(len(self.camp), 18)
        condition = {"condition": "jugcraft:feature_enabled", "feature": "agriculture"}
        for name in sorted(self.camp | self.signs | self.figures | self.clothing):
            with self.subTest(name=name):
                self.assertIn(condition, self.recipe(name)["fabric:load_conditions"])

    def test_buildable_decor_can_be_learned_but_commissions_stay_earned(self):
        for name in self.camp | self.signs | self.figures:
            self.assertTrue("jugcraft:" + name in self.allowed, name)
            self.assertTrue((tablet.DATA / "loot_table/blocks" / (name + ".json")).is_file(), name)
        for name in ("tide_world", "ember_world", "orchard_world", "impossible_clock"):
            self.assertFalse("jugcraft:meridian_" + name in self.allowed, name)

    def test_vehicle_and_clothing_values_track_the_exact_crafting_cost(self):
        # These patterns have only fixed ingredients and no returned containers.
        for name in sorted(self.clothing | {"crew_snowcat_kit", "expedition_snowcoach_kit"}):
            with self.subTest(name=name):
                recipe = self.recipe(name)
                cost = sum((tablet.amount(self.values[recipe["key"][c]])
                            for row in recipe["pattern"] for c in row if c != " "), Fraction())
                self.assertEqual(tablet.amount(self.values["jugcraft:" + name]),
                                 cost / recipe["result"].get("count", 1))


if __name__ == "__main__":
    unittest.main()
