"""A missing optional tag must never turn a shaped recipe into a smaller recipe."""
import json
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "tools"))
import audit_recipe_overlaps as audit


class RecipeOverlapTests(unittest.TestCase):
    def test_only_blank_rows_can_be_trimmed(self):
        with tempfile.TemporaryDirectory() as work, patch.object(audit, "ROOT", Path(work)):
            recipes = Path(work) / "src/main/resources/data/demo/recipe"
            recipes.mkdir(parents=True)
            for name, pattern in (("top", ["M", "L"]), ("bottom", ["L", "M"]),
                                  ("padded", [" ", "L", " "]), ("single", ["L"])):
                keys = {"L": "minecraft:oak_log"}
                if "M" in pattern:
                    keys["M"] = "#demo:missing"
                (recipes / (name + ".json")).write_text(json.dumps({
                    "type": "minecraft:crafting_shaped", "key": keys, "pattern": pattern,
                    "result": {"id": "demo:" + name},
                }), encoding="utf-8")
            report = audit.audit()
            self.assertCountEqual(report["skipped_empty_ingredients"], ["demo:top", "demo:bottom"])
            self.assertEqual(len(report["crafting_overlaps"]), 1)
            witness = report["crafting_overlaps"][0]
            self.assertCountEqual(witness["recipes"], ["demo:single", "demo:padded"])
            self.assertEqual(witness["witness"], {"width": 1, "height": 1, "items": ["minecraft:oak_log"]})
