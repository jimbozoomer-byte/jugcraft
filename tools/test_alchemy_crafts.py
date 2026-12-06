import unittest

from audit_alchemy_crafts import check, choices, registry_review, tablet_review
from build_alchemy_values import copy_yield


def price(n, d=1, source="recipe"):
    return dict(numerator=n, denominator=d, source=source)


class CraftAudit(unittest.TestCase):
    def test_copy_cost_uses_only_the_extra_products(self):
        originals = [{"print"}, {"paper"}]
        self.assertEqual(copy_yield(originals, "print", 2), ([{"paper"}], 1))
        self.assertEqual(copy_yield(originals * 2, "print", 5), ([{"paper"}] * 2, 3))
        self.assertEqual(originals, [{"print"}, {"paper"}])

    def test_copy_cost_preserves_ambiguous_or_unanchored_inputs(self):
        for inputs, count in [([{"print", "card"}, {"paper"}], 2),
                              ([{"print"}, {"paper"}], 1), ([{"print"}], 2)]:
            self.assertEqual(copy_yield(inputs, "print", count), (inputs, count))

    def test_optional_nested_and_cyclic_tags(self):
        tags = {"c:one": ["#c:two", {"id": "a:x", "required": False}], "c:two": ["#c:one", "stone"]}
        self.assertEqual(choices("#c:two", tags), {"a:x", "minecraft:stone"})

    def test_repeated_slots_and_exact_reversal(self):
        old = {"a:ingot": price(5, 3)}
        new = dict(old, **{"a:block": price(20, 3)})
        recipes = {
            "press": dict(type="minecraft:crafting_shaped", pattern=["AA", "AA"], key={"A": "a:ingot"}, result={"id": "a:block"}),
            "unpack": dict(type="minecraft:crafting_shapeless", ingredients=["a:block"], result={"id": "a:ingot", "count": 4}),
        }
        r = check(recipes, {}, old, new)
        self.assertEqual([p["returned"] for p in r["pairs"]], ["1"])
        self.assertEqual(r["directions"]["candidate"], [])
        self.assertEqual(r["directions"]["installed"][0]["difference"], "17/3")
        recipes["unpack"]["result"]["count"] = 5
        self.assertEqual(check(recipes, {}, old, new)["pairs"][0]["returned"], "5/4")

    def test_other_serializers_are_review_leads_only(self):
        new = {"a:stone": price(1, source="fallback"), "a:model": price(1)}
        r = check({"mill": dict(type="a:mill", yields=[{"tag": "a:raw"}])},
                  {"a:raw": ["a:stone"]}, {}, new)
        self.assertEqual(r["touched"], 0)
        self.assertEqual(r["provisional"]["a:stone"]["inspect_other"], ["mill"])
        self.assertEqual(registry_review(["minecraft:paper", "a:stone"], {}, new, r)["new_missing"], ["a:model"])
        with self.assertRaises(ValueError):
            registry_review([], {}, new, r)

    def test_loaded_tablet_uses_formable_alternative_and_rounds_once(self):
        old = {"a:cheap": price(1), "a:allowed": price(2)}
        recipes = {key: dict(type="minecraft:stonecutting", ingredient=list(old),
                             result={"id": "a:slab", "count": 4}) for key in ("cut", "disabled")}
        r = check(recipes, {}, old, dict(old, **{"a:slab": price(1, 4)}))
        snap = dict(recipes=["cut"], plain={"a:cheap": [0, 1, 1], "a:allowed": [2, 2, 1], "a:slab": [0, 3, 4]})
        first, second = tablet_review(r, recipes, {}, snap)
        self.assertEqual((first["cost"], first["gain"], first["status"]), (2, 3, "review gain"))
        self.assertEqual(second["status"], "not loaded")
        del snap["plain"]["a:allowed"]
        self.assertEqual(tablet_review(r, recipes, {}, snap)[0]["status"], "no tablet input for a slot")

    def test_tag_minimum_and_unknowns(self):
        old = {"a:rich": price(10), "a:poor": price(2)}
        new = dict(old, **{"a:stone": price(1, source="fallback (balance pending)")})
        recipes = {
            "cut": dict(type="minecraft:stonecutting", ingredient="#c:raw", result={"id": "a:stone", "count": 4}),
            "lost": dict(type="minecraft:crafting_shapeless", ingredients=["#c:absent"], result={"id": "a:stone"}),
            "mix": dict(type="minecraft:crafting_shapeless", ingredients=["a:stone", "a:other"], result={"id": "a:poor"}),
        }
        r = check(recipes, {"c:raw": list(old)}, old, new)
        self.assertEqual(r["directions"]["candidate"][0]["inputs"], {"a:poor": 1})
        self.assertEqual(r["unresolved"], ["lost"])
        self.assertEqual(r["absent_from_candidate"], ["a:other"])
        self.assertEqual(r["provisional"]["a:stone"]["used_by"], ["mix"])
        self.assertEqual(r["pairs"], [])


if __name__ == "__main__":
    unittest.main()
