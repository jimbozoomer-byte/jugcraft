"""Regression checks for building patterns and the registry audit."""
from fractions import Fraction
from pathlib import Path
import json
import sys
from zipfile import ZipFile
import tempfile
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "tools"))
import tablet_building_sets as sets
import audit_tablet_buildings as audit


class BuildingPatternTests(unittest.TestCase):
    def test_each_reviewed_family_is_accounted_for(self):
        families, denied = sets.selection()
        allowed = sets.ids(sets.read(sets.OUTPUTS))
        values = sets.read(sets.VALUES)["items"]
        self.assertFalse(denied.keys() & allowed)
        self.assertFalse(sets.RESERVED & allowed)
        self.assertFalse(families.keys() - denied.keys() - allowed)
        self.assertEqual({v for k, v in denied.items() if k not in sets.reviewed()}, {"Stonecuts back to " + key for key in sets.RESERVED})
        self.assertFalse({"jugcraft:" + name for name in sets.FAIR_PRIZES} & allowed)
        for key in families:
            self.assertGreater(sets.amount(values[key]), 0, key)
            if key not in denied:
                self.assertNotIn("fallback", values[key]["source"], key)

    def test_merchant_yard_displays_pay_for_their_individual_inlays(self):
        allowed = sets.ids(sets.read(sets.OUTPUTS))
        values = sets.read(sets.VALUES)["items"]
        frame = 2 * (sets.amount(values["minecraft:stick"]) + sets.amount(values["minecraft:oak_planks"]))
        fittings = set()
        for path in (sets.DATA / "recipe").glob("yard_*.json"):
            recipe = sets.read(path)
            if recipe.get("pattern") != [" I ", "SPS", " P "]:
                continue
            key = recipe["result"]["id"]
            fittings.add(key)
            self.assertIn(key, allowed)
            self.assertEqual(sets.amount(values[key]), frame + sets.amount(values[recipe["key"]["I"]]), key)
        self.assertEqual(len(fittings), 24)
        self.assertEqual(fittings, {k for k, row in sets.reviewed().items() if row["family"] == "Merchant Yard fittings"})

    def test_winter_builds_use_exact_batch_yields_and_cannot_copy_gifts(self):
        allowed = sets.ids(sets.read(sets.OUTPUTS))
        values = sets.read(sets.VALUES)["items"]

        def price(key):
            self.assertIn(key, allowed)
            return sets.amount(values[key])

        self.assertEqual(price("minecraft:blue_ice"), 9 * price("minecraft:packed_ice"))
        self.assertEqual(price("jugcraft:eave_icicle_fringe"), Fraction(1, 2))
        self.assertEqual(price("jugcraft:shovelled_snow_pile"), Fraction(3, 2))
        self.assertEqual(price("jugcraft:ice_race_left"), Fraction(27, 2))
        self.assertEqual(price("jugcraft:ice_race_right"), Fraction(35, 2))
        for mark in ("split", "start"):
            self.assertEqual(price("jugcraft:ice_race_" + mark), Fraction(79, 4))
        self.assertIn("jugcraft:starlight_parcel_fir", allowed)
        self.assertNotIn("jugcraft:harbour_gift_fir", allowed)
        self.assertNotIn("jugcraft:addressed_winter_gift", allowed)

    def test_registry_keeps_placement_kits_and_matching_assets_in_different_packs(self):
        rows = {"jugcraft:tile": ("tiles", "wall")}
        blocks, tab = audit.include_registry(rows, {
            "plain": {},
            "block_items": {"jugcraft:kit": "jugcraft:placed", "jugcraft:tile": "jugcraft:tile"},
            "building_tab": ["minecraft:bricks", "jugcraft:custom_placer"],
        })
        self.assertEqual(blocks["jugcraft:kit"], "jugcraft:placed")
        self.assertEqual(tab, {"minecraft:bricks", "jugcraft:custom_placer"})
        self.assertEqual(set(rows), tab | set(blocks))
        self.assertEqual(rows["jugcraft:tile"], ("tiles", "wall"))
        self.assertEqual(audit.overlap(["assets/minecraft/items/sub/key.json",
            "assets/minecraft/blockstates/sub/key.json"], "assets/minecraft"), {"sub/key"})
        with self.assertRaisesRegex(ValueError, "tabletAuditBuildings"):
            audit.include_registry({}, {"plain": {}})

    def test_registry_report_distinguishes_restrictions_from_price_errors(self):
        plain = {"ok": [3, 5, 2], "blocked": [0, 5, 2]}
        value = ("recorded", "5/2", "recipe")
        self.assertEqual(audit.availability("ok", plain, value), "available")
        self.assertEqual(audit.availability("blocked", plain, value), "no output")
        self.assertEqual(audit.availability("missing", plain, value), "ineligible or absent")
        self.assertEqual(audit.availability("ok", plain, ("recorded", "2", "recipe")), "review price")
        self.assertEqual(audit.availability("ok", plain, ("placeholder", "5/2", "fallback")), "review price")

        self.assertEqual(audit.availability("ok", {"ok": [2, 5, 2]}, value), "review price")

    def test_prior_report_only_excuses_the_same_unresolved_item_and_price_state(self):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "previous.csv"
            path.write_text("item,building_tab,in_game,price_status\n"
                            "old,yes,no output,recorded\n"
                            "other,no,no output,recorded\n"
                            "reserved,yes,reserved,placeholder\n"
                            "paid,yes,available,recorded\n", encoding="utf-8")
            self.assertEqual(audit.previous_gaps(path), {("old", "no output", "recorded")})

    def test_wax_works_in_both_directions_without_an_essence_gain(self):
        allowed = sets.ids(sets.read(sets.OUTPUTS))
        values = sets.read(sets.VALUES)["items"]
        wax = sets.amount(values["minecraft:honeycomb"])
        matches = {k for k in values if "waxed_" in k and k.replace("waxed_", "") in allowed}
        self.assertEqual(matches, {k for k in allowed if "waxed_" in k})
        self.assertTrue({"minecraft:waxed_cut_copper", "minecraft:waxed_oxidized_copper_lantern",
                         "jugcraft:twigworks_waxed_weathered_copper_pillar"} <= matches)
        for k in matches:
            dry = sets.amount(values[k.replace("waxed_", "")])
            coated = sets.amount(values[k])
            self.assertLessEqual(dry, coated, k)
            self.assertLessEqual(coated, dry + wax, k)
            for stage in ("exposed_", "weathered_", "oxidized_"):
                if stage in k:
                    self.assertEqual(coated, sets.amount(values[k.replace(stage, "")]), k)

    def test_home_catalogue_has_paid_patterns_and_returns_empty_containers(self):
        import home_interiors
        allowed = sets.ids(sets.read(sets.OUTPUTS))
        values = sets.read(sets.VALUES)["items"]
        for name in home_interiors.CATALOG:
            key = "jugcraft:" + name
            self.assertIn(key, allowed)
            self.assertGreater(sets.amount(values[key]), 0, key)
        def cost(name):
            return sets.amount(values["minecraft:" + name])
        self.assertEqual(sets.amount(values["jugcraft:citrus_preserve_jars"]),
                         cost("honey_bottle") + cost("sugar") + cost("iron_nugget"))
        self.assertEqual(sets.amount(values["jugcraft:college_rain_glass"]),
                         cost("water_bucket") - cost("bucket") + cost("glass_bottle")
                         + cost("iron_nugget") + cost("dark_oak_slab"))

    def test_ship_building_supplies_do_not_unlock_vessels_or_life_support(self):
        allowed = sets.ids(sets.read(sets.OUTPUTS))
        for name in ("orbital_hull", "orbital_rib", "orbital_glass", "orbital_strip_light",
                     "launch_plating", "lunar_regolith", "lunar_basalt", "pressure_bulkhead"):
            self.assertIn("jugcraft:" + name, allowed)
        for name in ("wayfarer_lander", "orbital_fuel", "eva_life_pack", "eva_full_cylinder",
                     "station_life_support", "lunar_selenite"):
            self.assertNotIn("jugcraft:" + name, allowed)

    def test_moon_souvenirs_pay_for_pictures_without_copying_discoveries(self):
        allowed = sets.ids(sets.read(sets.OUTPUTS))
        values = sets.read(sets.VALUES)["items"]

        def price(name):
            return sets.amount(values["jugcraft:" + name])

        for tale in ("market", "choir", "signal"):
            song = "lunar_" + tale + "_music_box"
            tile = "lunar_" + tale + "_mural"
            self.assertNotIn("jugcraft:" + song, allowed)
            self.assertIn("jugcraft:" + tile, allowed)
            self.assertEqual(price(song), price("lunar_selenite"))
            self.assertEqual(9 * price(tile), price(song) + 8 * price("lunaryan_ivory"))
        self.assertEqual(price("archive_seal"), 4 * price("choir_fresco"))
        for name in ("bellmarket_reliquary", "curd_cap", "moon_curd", "crescent_cream_wheel",
                     "sunward_gold_wheel", "crescent_cream_wedge", "sunward_gold_wedge"):
            self.assertNotIn("jugcraft:" + name, allowed)
        self.assertEqual(price("bellmarket_reliquary"), 2 * price("curd_cap"))
        self.assertEqual(price("crescent_cream_wheel"), 4 * price("moon_curd"))
        self.assertEqual(price("crescent_cream_wheel"), price("sunward_gold_wheel"))
        for kind in ("crescent_cream", "sunward_gold"):
            self.assertEqual(price(kind + "_wheel"), 4 * price(kind + "_wedge"))

    def test_workshop_cuts_trade_tiles_and_stripping(self):
        allowed = sets.ids(sets.read(sets.OUTPUTS))
        values = sets.read(sets.VALUES)["items"]
        groups = sets.reviewed()
        for item, row in groups.items():
            amount = sets.amount(values[item])
            if row["family"] == "Stripped forest timber":
                self.assertEqual(amount, sets.amount(values[item.replace("_stripped_", "_")]), item)
            if row["family"] == "Meridian tilework":
                self.assertEqual(8 * amount, 2 * sets.amount(values["minecraft:amethyst_shard"]), item)
            if row["family"] in ("Reversible magic slabs", "Network materials"):
                self.assertNotIn(item, allowed)
            if row["family"] in ("Finished magical joinery", "Cut network stone", "Station fittings"):
                self.assertIn(item, allowed)
        for base in ("cut_quartz", "smooth_quartz", "chiseled_quartz", "quartz_pillar", "fluix"):
            key = "jugcraft:jimta_" + base
            self.assertEqual(2 * sets.amount(values[key + "_slab"]), sets.amount(values[key + "_stairs"]))

    def test_servings_return_the_bucket_and_never_create_value_by_refilling(self):
        values = sets.read(sets.VALUES)["items"]
        def value(item):
            return sets.amount(values[item])
        allowed = sets.ids(sets.read(sets.OUTPUTS))
        self.assertFalse({"jugcraft:sugartea_cupcake", "jugcraft:milkglass_water"} & allowed)
        self.assertEqual(value("jugcraft:milkglass_water"), value("jugcraft:milkglass_cup"))
        ingredients = ("sweet_berries", "milk_bucket", "sugar", "paper", "wheat")
        self.assertEqual(value("jugcraft:sugartea_cupcake"),
                         sum(value("minecraft:" + i) for i in ingredients) - value("minecraft:bucket"))

    def test_builders_get_finishes_while_convertible_stock_and_invitations_stay_reserved(self):
        reviewed = sets.reviewed()
        allowed = sets.ids(sets.read(sets.OUTPUTS))
        for key in ("minecraft:cinnabar", "minecraft:sulfur_brick_slab", "jugcraft:krampus_bellstone",
                    "jugcraft:twigworks_pink_silt_shingles", "jugcraft:wilds_clawed_log"):
            self.assertTrue(reviewed[key]["allow"], key)
            self.assertIn(key, allowed)
        for key in ("minecraft:sulfur", "minecraft:sulfur_spike", "minecraft:waxed_copper_block",
                    "jugcraft:rubber_log", "jugcraft:krampus_gilt_bellstone", "jugcraft:krampus_clockwork_mask"):
            self.assertFalse(reviewed[key]["allow"], key)
            self.assertNotIn(key, allowed)

    def test_secondary_outputs_and_retained_buckets_are_accounted_for(self):
        values = sets.read(sets.VALUES)["items"]
        def price(key):
            return sets.amount(values[key])
        self.assertEqual(price("minecraft:sulfur"), 4 * price("jugcraft:sulfur_dust"))
        self.assertEqual(price("minecraft:sulfur"), 4 * price("minecraft:sulfur_spike"))
        self.assertEqual(price("minecraft:sulfur"), 2 * price("minecraft:sulfur_brick_slab"))
        self.assertGreaterEqual(price("jugcraft:wilds_clawed_log"), price("minecraft:charcoal"))
        self.assertGreaterEqual(price("jugcraft:wilds_clawed_log"), 4 * price("minecraft:jungle_planks"))
        self.assertEqual(price("jugcraft:bobbing_tub"), 40)
        self.assertEqual(price("jugcraft:nouveau_ritual_sunrise"),
                         price("minecraft:sunflower") + price("jugcraft:nouveau_red_archwood_log"))
        self.assertEqual(price("jugcraft:twigworks_pink_silt_shingles"), Fraction(897, 32))

    def test_fractional_material_cost_survives_cutting(self):
        values = sets.read(sets.VALUES)["items"]
        for key, expected in {"citadel_ashlar": Fraction(17, 2), "concrete": Fraction(141, 32),
                              "millworks_paving": Fraction(141, 64)}.items():
            self.assertEqual(sets.amount(values["jugcraft:" + key]), expected)

    def test_registry_must_match_both_permissions_and_exact_prices(self):
        values = {key: sets.record(Fraction(1, 2), "fixture") for key in ("yes", "no")}
        def check(plain):
            sets.check_snapshot(plain, values, {"yes"}, {"no"})
        check({"yes": [1, 1, 2], "no": [0, 1, 2]})
        for bad in ({"yes": [1, 1, 2]}, {"yes": [1, 1, 3], "no": [0, 1, 2]},
                    {"yes": [1, 1, 2], "no": [1, 1, 2]}):
            with self.assertRaises(ValueError):
                check(bad)

    def test_live_price_comparison_covers_older_off_tab_items(self):
        # A rounded formation price alone would hide this difference in reclaim.
        plain = {"older": [1, 1, 3], "reserved": [0, 1, 3], "other": [9, 9, 1]}
        items = {"older", "reserved", "absent"}
        exact = {"older": sets.record(Fraction(1, 3), "fixture")}
        wrong = {"older": sets.record(Fraction(1, 2), "fixture")}
        check = audit.check_available_prices
        self.assertEqual(check(items, plain, exact, exact), 1)
        for current, proposed in ((exact, wrong), (wrong, exact), (exact, {})):
            with self.assertRaisesRegex(ValueError, "older"):
                check(items, plain, current, proposed)

    def test_upgrade_compares_against_the_previous_package(self):
        values = {k: sets.record(Fraction(1), "fixture") for k in ("old", "new")}
        with tempfile.TemporaryDirectory() as directory:
            prior = Path(directory) / "old.jar"
            with ZipFile(prior, "w") as z:
                z.writestr("data/jugcraft/alchemy/values.json", json.dumps({"items": values}))
                z.writestr("data/jugcraft/tags/item/tablet_outputs.json",
                           json.dumps({"values": [{"id": "old", "required": False}]}))
            self.assertEqual(sets.check_upgrade(prior, values, [], set(values)), (1, 1))
            with self.assertRaisesRegex(ValueError, "Lost 1 previous tablet permissions"):
                sets.check_upgrade(prior, values, [], {"new"})
            # Both prices are unchanged, but making the input available opens this route.
            edges = [("jugcraft:split", [{"new"}], "old", 2)]
            with self.assertRaisesRegex(ValueError, "gains 1 essence"):
                sets.check_upgrade(prior, values, edges, set(values))

    def test_retained_bucket_cannot_fund_more_concrete(self):
        values = {k: sets.record(Fraction(n), "fixture") for k, n in {
            "minecraft:water_bucket": 10, "minecraft:bucket": 9, "cement": 3, "block": 1}.items()}
        edges = [("jugcraft:concrete", [{"minecraft:water_bucket"}, {"cement"}], "block", 4)]
        sets.check_routes(values, values, edges, {"block"}, set(values))
        overpriced = dict(values, block=sets.record(Fraction(5, 4), "fixture"))
        with self.assertRaisesRegex(ValueError, "gains 1 essence"):
            sets.check_routes(values, overpriced, edges, {"block"}, set(values))


if __name__ == "__main__":
    unittest.main()
