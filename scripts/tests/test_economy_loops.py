"""Economy conversion audit (12 November 2026): essence, Jugs and the convenience-only output rule.

Essence is renewable by design (daylight collectors) and every default item dissolves into it, so the transmutation
tablet, condensers and density gems may only form the convenience supplies in jugcraft:tablet_outputs. These checks
read the shipped data and guard the places where those supplies could still turn into currency or more essence:
the town's shops, the civic commissions, collector fuel upgrades and single recipe conversions. Runtime transactions
(dissolving, forming, selling, replays) are covered by EconomyLoopGameTests; vanilla's own recipes are not in the
repository, so conversions through them are reasoned in docs/features/convenience-transmutation.md instead.
"""
from collections import defaultdict
from copy import deepcopy
from fractions import Fraction
import json
import math
from pathlib import Path
import re
import sys
import unittest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools'))
import town_shops  # noqa: E402

RES = ROOT / 'src/main/resources'
VALUES = {k: Fraction(v['numerator'], v['denominator']) for k, v in json.loads(
    (RES / 'data/jugcraft/alchemy/values.json').read_text(encoding='utf-8'))['items'].items()}
FORMABLE = {v if isinstance(v, str) else v['id'] for v in json.loads(
    (RES / 'data/jugcraft/tags/item/tablet_outputs.json').read_text(encoding='utf-8'))['values']}
RUNTIME_SHOPS = json.loads((RES / 'data/jugcraft/town/shops.json').read_text(encoding='utf-8'))['shops']
# The pre-audit General Store offers that paid Jugs for formable supplies (tools/town_shops.py before 12 November).
REMOVED_OFFERS = [['minecraft:white_wool', 32, 1], ['minecraft:oak_log', 64, 1], ['minecraft:spruce_log', 64, 1],
                  ['minecraft:birch_log', 64, 1], ['minecraft:cobblestone', 64, 1]]
FREE_FLUIDS = {'minecraft:water'}
FEEDS = json.loads((RES / 'jugcraft/juganism_conversions.json').read_text(encoding='utf-8'))


def essence(item):
    """Catalogue value; an unlisted item takes the runtime's explicit one-essence fallback (AlchemyValues.java)."""
    return VALUES.get(item, Fraction(1))


def item_tags():
    """26.3's vanilla and convention item tags (tools/data/survival-reference-26.3.json), then the mod's own files."""
    found = defaultdict(list)
    for tag, values in json.loads((ROOT / 'tools/data/survival-reference-26.3.json').read_text(encoding='utf-8'))['tags'].items():
        found[tag] += values
    for path in sorted((RES / 'data').glob('*/tags/item/**/*.json')):
        namespace = path.relative_to(RES / 'data').parts[0]
        key = namespace + ':' + path.relative_to(RES / 'data' / namespace / 'tags/item').with_suffix('').as_posix()
        data = json.loads(path.read_text(encoding='utf-8'))
        found[key] = ([] if data.get('replace') else found[key]) + [v if isinstance(v, str) else v.get('id', '') for v in data.get('values', [])]
    return found


TAGS = item_tags()


def expand(ref, seen=frozenset()):
    if isinstance(ref, dict):
        ref = ref.get('ingredient', ref.get('item', ref.get('id', '#' + ref['tag'] if 'tag' in ref else ref.get('items', ''))))
    if isinstance(ref, list):
        return set().union(*(expand(r, seen) for r in ref)) if ref else set()
    if not isinstance(ref, str) or not ref:
        return set()
    if not ref.startswith('#'):
        return {ref}
    if ref[1:] in seen or ref[1:] not in TAGS:
        return set()
    return set().union(*(expand(v, seen | {ref[1:]}) for v in TAGS[ref[1:]]))


def input_stack(entry):
    return expand(entry), entry.get('count', 1) if isinstance(entry, dict) else 1


def parse(path):
    """Return paid item slots, required fluids and all (item, count, chance) outputs."""
    r = json.loads(path.read_text(encoding='utf-8'))
    kind, consumed, outputs = r.get('type', ''), [], []
    if isinstance(r.get('pattern'), list) and 'key' in r:
        for symbol in set(''.join(r['pattern'])) - {' '}:
            consumed.append((expand(r['key'][symbol]), ''.join(r['pattern']).count(symbol)))
    elif kind == 'minecraft:smithing_transform':
        consumed = [(expand(r[k]), 1) for k in ('template', 'base', 'addition') if k in r]
    else:
        for entry in (r.get('items') if isinstance(r.get('items'), list) else None) or r.get('ingredients') or []:
            consumed.append(input_stack(entry))
        if 'ingredient' in r:
            options, count = input_stack(r['ingredient'])
            consumed.append((options, r.get('input_count', count)))
        # WorkshopEntity spends the combiner and press feeds, but keeps the stamping die.
        if 'extra_input' in r and kind != 'jugcraft:juganism_stamping':
            consumed.append(input_stack(r['extra_input']))
        if 'third_input' in r:
            consumed.append(input_stack(r['third_input']))
    fluids = [f.get('fluid') for f in r.get('fluids') or [] if isinstance(f, dict) and not f.get('retained')]
    if 'infusion' in r:
        feed, units = r['infusion'], r['units']
        if feed in ('water_vapor', 'oxygen', 'hydrogen_chloride'):
            # The vaporizer, separator and brine line supply these from water + power alone.
            fluids.append('minecraft:water')
        elif feed in ('nutrient_solution_gas', 'antimatter', 'uu_matter_gas'):
            # The planter and non-osmium compressor require a real network feed.
            fluids.append('jugcraft:' + feed)
        else:
            # A buffer saves unused units across batches. Each alternative pays only its
            # exact share, e.g. 10 carbon costs 1 coal or 1/8 of an enriched carbon.
            counts = {item: Fraction(units, per_item) for item, per_item in FEEDS[feed]}
            consumed.append((set(counts), counts))

    def result(entry, chance=1):
        if isinstance(entry, dict):
            chance = entry.get('chance', chance)
            entry = entry.get('result', entry)
        item = entry if isinstance(entry, str) else entry.get('id') or entry.get('item')
        if item:
            outputs.append((item, 1 if isinstance(entry, str) else entry.get('count', 1), chance))

    chances = r.get('result_chances') or []
    for i, out in enumerate(r.get('results') or []):
        result(out, chances[i] if i < len(chances) else 1)
    if isinstance(r.get('result'), (str, dict)):
        result(r['result'], r.get('chance', 1))
    for extra in r.get('byproducts') or []:
        result(extra)
    if 'secondary' in r:
        result(r['secondary'])
    return consumed, fluids, outputs


def batch_cost(consumed, price):
    """Cheapest complete batch, or None when a required slot cannot be bought."""
    spent = Fraction()
    for options, count in consumed:
        costs = [unit * (count[o] if isinstance(count, dict) else count)
                 for o in options if (unit := price(o)) is not None]
        if not costs:
            return None
        spent += min(costs)
    return spent


RECIPES = {path.relative_to(RES / 'data').with_suffix('').as_posix(): parse(path)
           for path in sorted((RES / 'data').glob('*/recipe/**/*.json'))}


def formable_conversions():
    """Every recipe whose each slot can be filled with formable supplies and whose fluids are only water.

    Yields (recipe, essence spent forming the cheapest formable inputs, essence of the maximum output). Chanced outputs
    count whole: a lucky batch must not mint essence either (the rare-earth allocation rule)."""
    for name, (consumed, fluids, outputs) in RECIPES.items():
        if not consumed or not outputs or any(f not in FREE_FLUIDS for f in fluids):
            continue
        spent = batch_cost(consumed, lambda item: essence(item) if item in FORMABLE else None)
        if spent is None:
            continue
        returned = sum(essence(item) * n for item, n, chance in outputs if chance > 0)
        yield name, spent, returned


# Maximum per-batch returns approved by the owner. Keep exact fractions and scan the entire shipped catalogue.
# Each entry is (cheapest formable input cost, maximum output value including every possible byproduct).
RECORDED_MINTING = {
    # 1 mud (reviewed decorative root: five essence) -> 4 clay balls at the 16-essence reference.
    'jugcraft/recipe/water_treatment/mud': (5, 64),
    # Sawmill: 1 log (32) -> 6 planks (8 each) + a chanced sawdust (fallback 1); a crafting grid makes 4 planks.
    **{f'jugcraft/recipe/sawing/{wood}_logs': (32, 49) for wood in
       ('acacia', 'birch', 'cherry', 'dark_oak', 'jungle', 'mangrove', 'oak', 'pale_oak', 'spruce',
        'aspen', 'bald_cypress', 'baobab', 'cedar', 'chestnut', 'tamarisk', 'walnut', 'willow', 'yew', 'yucca')},
    # The local walnut cutting recipes strip a 32-essence log/wood and return one sawdust (1).
    **{f'jugcraft/recipe/ecology/cutting/walnut_{part}': (32, 33) for part in ('log', 'wood')},
    # Sawmill: 1 plank (8) -> 3 sticks (4 each); a crafting grid makes 4 sticks from 2 planks.
    'jugcraft/recipe/sawing/planks': (8, 12),
    # Crusher: 1 cobblestone (1) -> 1 gravel (4).
    'jugcraft/recipe/crushing/cobblestone': (1, 4),
    # The powered pulverizer also runs this exact crusher job, at the same yield.
    'jugcraft/recipe/pulverizing/cobblestone': (1, 4),
    # Sifter: 1 gravel (4) -> flint (4), 12% iron nugget and 8% tin nugget (256/9 each), all counted whole.
    'jugcraft/recipe/sifting/gravel': (4, Fraction(548, 9)),
    # Sifter: 1 coarse dirt (5/2) -> dirt (1), 15% cotton seeds (1) and 10% wheat seeds (16), counted whole.
    'jugcraft/recipe/sifting/coarse_dirt': (Fraction(5, 2), 18),
    # The combined catalogue derives cinder bricks and mud furnishings from
    # their recipes. Their 22 former fallback-price exceptions are now closed.
}
# These additional rates were measured in the shipped November 18 build, independently of current recipe data.
RECORDED_MINTING.update({
    name: tuple(Fraction(amount) for amount in amounts)
    for name, amounts in json.loads((Path(__file__).parent / 'fixtures/town_conversions_20261118.json').read_text(
        encoding='utf-8')).items()
})


# The November ledger stays intact. Both old flower conversions now return exactly one essence per batch.
FLOWER_RETURNS = {
    'jugcraft/recipe/newest/twigworks/azalea_flowers_from_flowering_azalea': (32, 1),
    'jugcraft/recipe/newest/twigworks/azalea_flowers_from_flowering_azalea_leaves': (1, 1),
}

# December 25 measurements, separate from the November decision. Powered yields were left in place.
# Pin each named route to both numbers so a new recipe, an extra byproduct or a cheaper input still fails.
OBSERVED_INDUSTRIAL = {
    'compat/ae2/sand_to_silicon': (1, 128),
    'crushing/cobblestone_to_gravel': (1, 4),
    'enriching/conversion/mud/to_clay': (5, 64),
    'enriching/conversion/sand_to_gravel': (1, 4),
    'injecting/dirt_to_mud': (1, 5),
    **{f'injecting/coral/{kind}_coral_{shape}': amounts
       for kind in ('brain', 'bubble', 'fire', 'horn', 'tube')
       for shape, amounts in [('block', (4, 64)), ('fan', (1, 16))]},
    'sawing/fences': (1, 12),
    **{f'sawing/log/{wood}': (32, 49) for wood in (
        'acacia', 'birch', 'cherry', 'crimson', 'dark_oak', 'jungle', 'mangrove', 'oak', 'spruce', 'warped')},
    'sawing/planks': (8, 25),
    'sawing/slabs': (4, 13),
    'sawing/stairs': (12, 37),
    'sawing/torch': (36, 132),
}

def collector_fuel_price(current, upgraded):
    """AlchemicalWorkshopBlockEntity.upgradeFuel: max(1, form(next) - dissolve(current)), forming rounds up."""
    return max(1, math.ceil(essence(upgraded)) - math.floor(essence(current)))


class RecipeParsingTests(unittest.TestCase):
    def test_all_consumed_slots_and_retained_dies(self):
        rows = 'jugcraft/recipe/juganism/'
        self.assertEqual([({'minecraft:glass_pane'}, 3), ({'jugcraft:silver_ingot'}, 3), ({'jugcraft:hdpe_sheet'}, 3)],
                         RECIPES[rows + 'pressing/reflector'][0])
        self.assertEqual([({'minecraft:black_dye'}, 1), ({'minecraft:white_dye'}, 2)],
                         RECIPES[rows + 'combining/dye/black_to_light_gray'][0])
        self.assertEqual([({'minecraft:iron_ingot'}, 1)], RECIPES[rows + 'stamping/iron_plate'][0])
        self.assertEqual([({'jugcraft:steel_plate'}, 3)], RECIPES['jugcraft/recipe/rocket_assembly/rocket_casing'][0])

    def test_infusion_uses_the_cheapest_available_feed_per_unit(self):
        consumed, _, _ = RECIPES['jugcraft/recipe/juganism/processing/iron/enriched']
        prices = {'minecraft:iron_ingot': 10}
        self.assertIsNone(batch_cost(consumed, prices.get))
        prices['minecraft:coal'] = 5
        self.assertEqual(15, batch_cost(consumed, prices.get))
        prices['jugcraft:enriched_carbon'] = 9
        self.assertEqual(10 + Fraction(9, 8), batch_cost(consumed, prices.get))

    def test_planting_requires_nutrients_and_can_return_the_seed(self):
        _, fluids, outputs = RECIPES['jugcraft/recipe/juganism/planting/cabbage']
        self.assertEqual(['jugcraft:nutrient_solution_gas'], fluids)
        self.assertEqual([('jugcraft:cabbage', 4, 1), ('jugcraft:cabbage_seeds', 1, 0.95)], outputs)
        self.assertEqual(['minecraft:water'], RECIPES['jugcraft/recipe/juganism/injecting/dirt_to_mud'][1])

    def test_machine_outputs_include_every_possible_secondary(self):
        rows = 'jugcraft/recipe/juganism/'
        self.assertEqual(([({'minecraft:torch'}, 4)], [], [('minecraft:stick', 1, 1), ('minecraft:coal', 1, 1)]),
                         RECIPES[rows + 'sawing/torch'])
        self.assertEqual([('minecraft:oak_planks', 6, 1), ('jugcraft:sawdust', 1, 0.25)],
                         RECIPES[rows + 'sawing/log/oak'][2])
        self.assertEqual([('jugcraft:scrap', 1, 0.17)], RECIPES[rows + 'recycler/from_dirt'][2])


class TownShopEssenceTests(unittest.TestCase):
    def test_no_town_purchase_is_a_formable_supply(self):
        self.assertEqual(town_shops.loop_errors(), [])
        self.assertEqual(RUNTIME_SHOPS, town_shops.data(), 'shops.json is regenerated from tools/town_shops.py')
        for shop, info in RUNTIME_SHOPS.items():
            for offer in info['buys']:
                self.assertFalse(offer['item'] in FORMABLE, f"{shop} would pay Jugs for essence: {offer['item']}")
        # Ordinary farm, mob and mine output still sells (the 1 gold = 1 Jug anchor is unchanged).
        bought = {o['item']: (o['count'], o['price']) for o in RUNTIME_SHOPS['general']['buys']}
        self.assertEqual(bought['minecraft:gold_ingot'], (4, 4))
        self.assertNotIn("minecraft:string", bought)  # The Crusher still accepts wool.
        self.assertEqual(len(bought), 27)

    def test_the_audited_formable_offers_are_reported(self):
        """Negative case: restoring any pre-audit offer fails the generator's loop check."""
        for offer in REMOVED_OFFERS:
            with self.subTest(offer=offer[0]):
                shops = deepcopy(town_shops.SHOPS)
                shops['general']['buys'].append(list(offer))
                errors = town_shops.loop_errors(shops)
                self.assertEqual(1, len(errors), errors)
                self.assertIn(offer[0], errors[0])
        # The check reads the tag: an item the tag does not list stays buyable.
        self.assertEqual([], town_shops.loop_errors(formable=set()))

    def test_essence_cannot_round_trip_through_the_town(self):
        """The reproduced loop, in exact numbers, and the invariant that closes it."""
        # Compare every counter, including different offers for the same item. The map now gives the highest return.
        best = max(essence(o['item']) * Fraction(o['count'], o['price'])
                   for info in RUNTIME_SHOPS.values() for o in info['sells'])
        self.assertEqual(Fraction(224), best)
        # Pre-audit: 64 cobblestone (one essence each) sold for 1 Jug, so a Jug cost 64 essence; a 6-Jug bucket
        # dissolves for 768. 384 formed cobblestone -> 6 Jugs -> 1 bucket -> 768 essence: double, every lap.
        cobble_jug = 64 * essence('minecraft:cobblestone')
        self.assertEqual(64, cobble_jug)
        self.assertEqual(768, essence('minecraft:bucket'))
        self.assertEqual(2, essence('minecraft:bucket') / (6 * cobble_jug))
        for item, count, price in REMOVED_OFFERS:
            self.assertIn(item, FORMABLE)
        # Logs and white wool sat at 2,048 and 1,536 essence a Jug: no lap gain, but daylight collectors made Jugs.
        self.assertEqual(2048, 64 * essence('minecraft:oak_log'))
        self.assertEqual(1536, 32 * essence('minecraft:white_wool'))
        # Now nothing formable is bought, so no essence reaches Jugs through a shop at any price.
        bought = {o['item'] for info in RUNTIME_SHOPS.values() for o in info['buys']}
        self.assertFalse(bought & FORMABLE)

    def test_town_trades_cannot_profit_through_recipes(self):
        """Buy anything the town sells, process it with the mod's recipes, sell the product back: never a gain."""
        cost = {}
        for info in RUNTIME_SHOPS.values():
            for o in info['sells']:
                cost[o['item']] = min(cost.get(o['item'], Fraction(10 ** 9)), Fraction(o['price'], o['count']))
        for _ in range(32):
            changed = False
            for name, (consumed, fluids, outputs) in RECIPES.items():
                if not consumed or any(f not in FREE_FLUIDS for f in fluids):
                    continue
                spent = batch_cost(consumed, cost.get)
                if spent is None:
                    continue
                for item, n, chance in outputs:
                    if chance >= 1 and (item not in cost or spent / n < cost[item]):
                        cost[item] = spent / n
                        changed = True
            if not changed:
                break
        for info in RUNTIME_SHOPS.values():
            for o in info['buys']:
                if o['item'] in cost:
                    self.assertGreaterEqual(cost[o['item']], Fraction(o['price'], o['count']),
                                            f"{o['item']} is made from town goods for less than the town pays")

    def test_commission_orders_are_not_formable(self):
        source = (ROOT / 'src/main/java/io/github/jimbozoomer/jugcraft/town/TownCommissions.java').read_text(encoding='utf-8')
        orders = re.findall(r'new Order\("(\w+)", "[^"]*", "[^"]*", "([a-z_]+:[a-z_/]+)", (\d+), (\d+)\)', source)
        self.assertEqual(4, len(orders), orders)
        for order, item, count, reward in orders:
            self.assertNotIn(item, FORMABLE, f'Commission {order} would pay Jugs for essence')
            self.assertLessEqual(int(reward), 2, 'Hourly civic rewards stay modest at the gold peg')


class TransmutationOutputConversionTests(unittest.TestCase):
    def test_recorded_minting_conversions_keep_their_audited_numbers(self):
        batches = {name: (spent, returned) for name, spent, returned in formable_conversions()}
        expected = RECORDED_MINTING.copy()
        for name, amounts in FLOWER_RETURNS.items():
            self.assertEqual((amounts[0], 96), expected.pop(name))
            self.assertEqual(amounts, batches[name])
        for name, amounts in OBSERVED_INDUSTRIAL.items():
            key = 'jugcraft/recipe/juganism/' + name
            self.assertNotIn(key, expected)
            expected[key] = amounts
        found = {name: pair for name, pair in batches.items() if pair[1] > pair[0]}
        self.assertSetEqual(set(expected), set(found))
        for name, numbers in expected.items():
            self.assertEqual(numbers, found[name], name)

    def test_crushed_wool_keeps_its_use_without_the_general_store_buyback(self):
        wool = json.loads((RES / 'data/jugcraft/recipe/juganism/crushing/wool_to_string.json').read_bytes())
        self.assertEqual(('#minecraft:wool', 'minecraft:string', 4),
                         (wool['ingredient'], wool['result']['id'], wool['result']['count']))
        self.assertFalse(any(o['item'] == 'minecraft:string' for o in RUNTIME_SHOPS['general']['buys']))

    def test_pulverizer_shares_only_the_existing_cobble_rate(self):
        # A change to ingredients, quantities or byproducts needs a fresh review.
        self.assertEqual(RECIPES['jugcraft/recipe/crushing/cobblestone'],
                         RECIPES['jugcraft/recipe/pulverizing/cobblestone'])

    def test_conversion_audit_detects_a_minting_recipe(self):
        """Negative case: the scan sees a formable input that returns more essence than it costs."""
        found = {name: (spent, returned) for name, spent, returned in formable_conversions()}
        self.assertEqual((5, 64), found['jugcraft/recipe/water_treatment/mud'])
        # A conserving conversion is scanned too and passes: dyed wool washes back to white wool, 48 for 48.
        self.assertEqual((48, 48), found['jugcraft/recipe/jimtafacts_industry/extract_red_wool'])

    def test_saleable_byproducts_match_the_tree_growers_and_two_recovery_jobs(self):
        bought = {o['item'] for info in RUNTIME_SHOPS.values() for o in info['buys']}
        found = {}
        for name, (consumed, fluids, outputs) in RECIPES.items():
            if not consumed or any(f not in FREE_FLUIDS for f in fluids):
                continue
            if all(options & FORMABLE for options, _ in consumed):
                sellable = sorted((item, n, Fraction(str(chance))) for item, n, chance in outputs if item in bought and chance > 0)
                if sellable:
                    found[name] = sellable
        fruit = {'dark_oak': 'minecraft:apple', 'oak': 'minecraft:apple', 'jungle': 'minecraft:cocoa_beans'}
        expected = {f'jugcraft/recipe/tree_growing/{tree}_sapling': [(item, 1, Fraction(1, 10))]
                    for tree, item in fruit.items()}
        # Recovery recipes remain unchanged. Pin their feed, time, output and store rates.
        for source, count, item, batch in [('item_frame', 1, 'minecraft:leather', 16), ('torch', 4, 'minecraft:coal', 32)]:
            name = 'jugcraft/recipe/juganism/sawing/' + source
            expected[name] = [(item, 1, Fraction(1))]
            recipe = json.loads((RES / 'data' / (name + '.json')).read_bytes())
            self.assertEqual(('minecraft:' + source, count, 200),
                             (recipe['ingredient'], recipe.get('input_count', 1), recipe['time']))
            self.assertEqual([('general', batch, 1)],
                             [(shop, o['count'], o['price']) for shop, info in RUNTIME_SHOPS.items()
                              for o in info['buys'] if o['item'] == item])
        self.assertEqual(expected, found)
        for tree in fruit:
            name = f'jugcraft/recipe/tree_growing/{tree}_sapling'
            recipe = json.loads((RES / 'data' / (name + '.json')).read_text(encoding='utf-8'))
            self.assertEqual(([({f'minecraft:{tree}_sapling'}, 1)], [], 400),
                             (RECIPES[name][0], RECIPES[name][1], recipe['time']))
            self.assertEqual('jugcraft:tree_growing', recipe['type'])
        rates = sorted((shop, o['item'], o['count'], o['price'])
                       for shop, info in RUNTIME_SHOPS.items() for o in info['buys'] if o['item'] in fruit.values())
        self.assertEqual([('general', 'minecraft:apple', 32, 1), ('general', 'minecraft:cocoa_beans', 64, 1)], rates)


class CollectorFuelUpgradeTests(unittest.TestCase):
    FUELS = ['minecraft:coal', 'jugcraft:alchemical_coal', 'jugcraft:mobius_fuel', 'jugcraft:aeternalis_fuel']

    def test_java_fuel_ladder_matches(self):
        source = (RES.parent / 'java/io/github/jimbozoomer/jugcraft/concordance/assay/AlchemicalWorkshopBlockEntity.java').read_text(encoding='utf-8')
        ladder = re.search(r'FUELS=\{([^}]*)\}', source).group(1)
        self.assertEqual(self.FUELS, re.findall(r'"([^"]+)"', ladder))

    def test_each_upgrade_pays_at_least_the_value_it_adds(self):
        for current, upgraded in zip(self.FUELS, self.FUELS[1:]):
            with self.subTest(upgrade=upgraded):
                price = collector_fuel_price(current, upgraded)
                self.assertGreaterEqual(essence(current) + price, essence(upgraded))
        # coal 128 + 393 -> alchemical coal 2081/4; + 601 -> mobius 2241/2; + 3385 -> aeternalis 4505.
        self.assertEqual([393, 601, 3385], [collector_fuel_price(a, b) for a, b in zip(self.FUELS, self.FUELS[1:])])

    def test_no_recipe_turns_a_fuel_into_more_essence(self):
        """Fuels only climb (crafting or the collector) and feed Dark Matter; nothing returns a lower tier for profit."""
        fuels = set(self.FUELS[1:]) | {fuel + '_block' for fuel in self.FUELS[1:]}
        audited = 0
        for name, (consumed, fluids, outputs) in RECIPES.items():
            if not any(options & fuels for options, _ in consumed):
                continue
            audited += 1
            spent = batch_cost(consumed, essence)
            returned = sum(essence(item) * n for item, n, _ in outputs)
            self.assertLessEqual(returned, spent, name)
            self.assertFalse({item for item, _, _ in outputs} & ({'minecraft:coal'} | FORMABLE), name)
        self.assertGreaterEqual(audited, 8)


if __name__ == '__main__':
    unittest.main()
