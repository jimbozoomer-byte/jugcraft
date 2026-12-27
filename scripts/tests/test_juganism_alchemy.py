"""JUGANISM salvage regression checks. OpenAI Codex (GPT-6)."""
from fractions import Fraction as Q
from pathlib import Path
import sys
import unittest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))
import juganism_alchemy as ledger

J, M = ledger.J, ledger.M
ITEMS = ledger.read(ledger.CATALOG)["items"]
PRICES = {k: ledger.amount(v) for k, v in ITEMS.items()}
PERMITTED = {s if isinstance(s, str) else s["id"]
             for s in ledger.read(ledger.DATA / "tags/item/tablet_outputs.json")["values"]}


class SalvageTests(unittest.TestCase):
    def test_entire_review_is_priced_but_stays_unlearnable(self):
        reviewed = ledger.reviewed()
        self.assertEqual(605, len(reviewed))
        self.assertFalse(reviewed & PERMITTED)
        for item in reviewed:
            row = ITEMS[item]
            self.assertIs(row.get("formable"), False, item)
            self.assertGreater(PRICES[item], 0, item)
            self.assertTrue(row["source"].startswith(("recipe ", "reference tag ", "local ")), item)
            self.assertNotIn("fallback", row["source"])

    def test_registry_catches_both_price_and_permission_mistakes(self):
        entry = {"part": {"numerator": 3, "denominator": 2}}
        ledger.check_registry({"plain": {"part": [0, 3, 2]}}, entry)
        for wrong in ([2, 3, 2], [0, 1, 1], None):
            with self.assertRaisesRegex(ValueError, "part"):
                ledger.check_registry({"plain": {"part": wrong}}, entry)

    def test_tag_choices_reusable_containers_and_counts(self):
        route = ledger.Route("job", (({"dear", "cheap"}, 2), ledger.slot("milk")),
                             "result", 4, (("bucket", 1),))
        table = {"cheap": Q(3, 2), "dear": Q(5), "milk": Q(11), "bucket": Q(8)}
        self.assertEqual(Q(3, 2), route.cost(table))
        del table["bucket"]
        self.assertIsNone(route.cost(table))
        examples = [("jugcraft:juganism/crusher", [{M+"lava_bucket"}], "crusher", 1),
                    ("jugcraft:citrus_preserve_jars", [{M+"honey_bottle"}], "jars", 1)]
        routes = ledger.routes({"crusher", "jars"}, examples, lambda key: {str(key)})
        self.assertEqual(((M+"bucket", 1),), next(routes).returned)
        self.assertEqual(((M+"glass_bottle", 1),), next(routes).returned)

    def test_fractional_purchases_and_indirect_routes(self):
        # Buying a stack of slabs costs 32, even when buying a single slab costs one.
        paths = [ledger.Route("press", (ledger.slot("dust", 3),), "part", 2),
                 ledger.Route("grind", (ledger.slot("block"),), "dust", 2)]
        edges = [("reassemble", [{"slab"}, {"slab"}], "block", 1)]
        costs, _ = ledger.withdrawal_costs({"slab": Q(1, 2)}, {"part"}, paths, edges, {"slab"})
        self.assertEqual(Q(3, 4), costs["part"])
        with self.assertRaisesRegex(ValueError, "Salvage item"):
            ledger.withdrawal_costs({}, {"part"}, paths, edges, {"part"})
        with self.assertRaisesRegex(ValueError, "compounding"):
            ledger.withdrawal_costs({"slab": Q(1, 2)}, set(), [],
                                    [("double", [{"slab"}], "slab", 2)], {"slab"})

    def test_whole_ore_batches_and_reversible_dust(self):
        unit = PRICES[J+"osmium_ingot"]
        self.assertEqual(unit*10, 3*PRICES[J+"raw_osmium"])
        for ore in ("osmium_ore", "deepslate_osmium_ore"):
            self.assertEqual(unit*5, PRICES[J+ore])
        for metal, ns in (("steel", J), ("netherite", M)):
            self.assertEqual(PRICES[ns+metal+"_ingot"], PRICES[J+metal+"_dust"])

    def test_leaves_do_not_buy_a_farm_of_flowers_or_plastic(self):
        leaves = M+"flowering_azalea_leaves"
        self.assertIn(leaves, PERMITTED)
        cost = PRICES[leaves]
        flowers = PRICES[J+"twigworks_azalea_flowers"] * 6
        self.assertLessEqual(flowers, cost)
        self.assertLessEqual(PRICES[J+"bio_fuel"] * 6, flowers)
        self.assertLessEqual(PRICES[J+"substrate"] * 24, cost)
        self.assertLessEqual(PRICES[J+"hdpe_stick"] * 2, 3 * cost)
        self.assertLessEqual(PRICES[J+"planted_grave"], 17 + flowers / 6)

    def test_galena_stays_buildable_without_a_steel_profit(self):
        ore, cut = J+"cavern_galena", J+"cavern_galena_slab"
        self.assertTrue({ore, cut} <= PERMITTED)
        self.assertEqual(PRICES[ore], PRICES[cut] * 2)
        self.assertEqual(PRICES[J+"cavern_packed_galena"], 9 * PRICES[ore])
        # Nine packed galena make nine nuggets. Ignore fuel and carbon entirely.
        self.assertLessEqual(PRICES[J+"steel_ingot"], 81 * PRICES[ore])


if __name__ == "__main__":
    unittest.main()
