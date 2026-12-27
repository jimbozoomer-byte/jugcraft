"""Regression checks for the acquisition graph, not a substitute for game tests."""
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / 'tools'))
from audit_survival_recipes import expand, reachable, build


class SurvivalGraphTests(unittest.TestCase):
    def edge(self, out, *inputs):
        return {'source': out + '_recipe', 'outputs': [out], 'inputs': list(inputs)}

    def test_reversible_compression_cannot_bootstrap_itself(self):
        routes = [self.edge('ingot', ['nugget']), self.edge('nugget', ['ingot'])]
        self.assertEqual({}, reachable(routes, {}))
        routes.append(self.edge('ingot', ['ore', 'raw_ore'], ['furnace']))
        self.assertNotIn('ingot', reachable(routes, {'ore': 'world'}))
        self.assertIn('nugget', reachable(routes, {'ore': 'world', 'furnace': 'crafted'}))

    def test_one_reachable_alternative_suffices_but_every_slot_is_required(self):
        routes = [self.edge('tool', ['iron', 'steel'], ['handle']), self.edge('handle', ['wood'])]
        self.assertIn('tool', reachable(routes, {'iron': 'mining', 'wood': 'tree'}))
        self.assertNotIn('tool', reachable(routes, {'iron': 'mining'}))

    def test_missing_tag_and_self_drop_do_not_create_resources(self):
        self.assertEqual(set(), expand('#missing', {}))
        self.assertEqual({'stone'}, expand('#a', {'a': ['#b', 'stone'], 'b': ['#a']}))
        self.assertEqual({}, reachable([self.edge('block', ['block'])], {}))

    def test_empty_inputs_are_not_implicitly_creative_generators(self):
        self.assertNotIn('treasure', reachable([self.edge('treasure')], {}))

    def check_workshop_and_space(self, report, rows):
        edges = report['edges']

        def job(suffix):
            matches = [e for e in edges if e['source'].endswith('/juganism/' + suffix + '.json')]
            self.assertEqual(1, len(matches), suffix)
            return matches[0]

        # The Builder uses a component-preserving shaped serializer.
        builder = job('blueprint_builder')
        self.assertEqual(9, len(builder['inputs']))
        for item in ('energy_tablet', 'steel_casing', 'blueprint_table'):
            self.assertIn(['jugcraft:' + item], builder['inputs'])
        self.assertEqual(['jugcraft:blueprint_builder'], builder['outputs'])

        circuit = job('control_circuit/basic')
        self.assertIn(['jugcraft:metallurgic_infuser'], circuit['inputs'])
        self.assertIn(['jugcraft:osmium_ingot'], circuit['inputs'])
        self.assertTrue(any({'minecraft:redstone', 'fluid:jugcraft:infusion_redstone'} <= set(slot)
                            for slot in circuit['inputs']))
        reflector = job('pressing/reflector')
        for item in ('jugcraft:presser', 'minecraft:glass_pane', 'jugcraft:silver_ingot', 'jugcraft:hdpe_sheet'):
            self.assertTrue(any(item in slot for slot in reflector['inputs']), item)
        self.assertIn(['jugcraft:plate_die'], job('stamping/aluminum_magnesium_plate')['inputs'])
        planter = job('planting/cabbage')
        self.assertIn(['fluid:jugcraft:nutrient_solution_gas'], planter['inputs'])
        self.assertIn(['jugcraft:cabbage_seeds'], planter['inputs'])
        self.assertIn('jugcraft:cabbage_seeds', planter['outputs'])
        self.assertIn(['fluid:jugcraft:uu_matter_gas'], job('compressing/modeler_doll')['inputs'])

        # One coolant powers one branch. Neither can create waste from an empty reactor.
        fission = [e for e in edges if e['source'].endswith('/FissionPlant.java')]
        self.assertEqual(2, len(fission))
        for e in fission:
            self.assertIn(['fluid:jugcraft:fissile_fuel'], e['inputs'])
            self.assertIn(['jugcraft:fission_control_rod_assembly'], e['inputs'])
            self.assertIn('fluid:jugcraft:nuclear_waste', e['outputs'])
            self.assertEqual(['fluid:jugcraft:sodium'] in e['inputs'], 'fluid:jugcraft:superheated_sodium' in e['outputs'])
            self.assertEqual(['fluid:minecraft:water'] in e['inputs'], 'fluid:jugcraft:steam' in e['outputs'])
        for name in ('polonium_pellet', 'plutonium_pellet', 'antimatter_pellet', 'uu_matter',
                     'liquid_superheated_sodium_bucket', 'aqua_glow_panel', 'osmium_crystal'):
            self.assertEqual('chain_with_acquisition_evidence', rows['jugcraft:' + name]['status'], name)

        self.assertTrue(any(e['type'] == 'jugcraft:circuit_assembly'
                            and 'jugcraft:advanced_chip' in e['outputs']
                            and any({'jugcraft:jimta_assembly_table', 'jugcraft:jimta_integration_table'} <= set(slot)
                                    for slot in e['inputs']) for e in edges))
        for name in ('circuit_assembler', 'coal_generator', 'crusher', 'jimta_induction_furnace',
                     'jimta_macerator', 'chloride_dryer', 'chemical_infuser'):
            old = rows['jugcraft:' + name]
            self.assertEqual('intentional_noncraftable', old['status'], name)
            self.assertIn('Retired machine', old['reason'])
            self.assertFalse(old['evidence'])
        self.assertIn('jugcraft:electric_furnace', rows['jugcraft:jimta_induction_furnace']['blocked_by'])

        for gift, encounter, source in (
                ('grip_down', 'grip_hare', 'GripHare'),
                ('undertone_stone', 'choir_foundry', 'InvertedChoir'),
                ('inverted_skyline', 'bell_below', 'InvertedChoir')):
            key = 'encounter:jugcraft:' + encounter
            self.assertIn(key, report['non_item_source_evidence'])
            self.assertEqual('chain_with_acquisition_evidence', rows['jugcraft:' + gift]['status'])
            route, = [e for e in edges if e['source'].endswith('/space/' + source + '.java')
                      and 'jugcraft:' + gift in e['outputs']]
            self.assertIn([key], route['inputs'])
            self.assertIn(['travel:jugcraft:wayfarer'], route['inputs'])
            if gift == 'grip_down':
                self.assertIn(['minecraft:brush'], route['inputs'])
        for name in ('grip_nest', 'gripfelt_ladder'):
            self.assertTrue(any('jugcraft:' + name in e['outputs'] and ['jugcraft:grip_down'] in e['inputs']
                                and ['jugcraft:tether_root'] in e['inputs'] for e in edges))

    def test_repository_ingredients_and_known_entry_routes(self):
        report = build()
        self.assertFalse(report['invalid_ingredients'],
                         f"{len(report['invalid_ingredients'])} invalid ingredients; first 20: {report['invalid_ingredients'][:20]}")
        self.assertEqual([], report['invalid_template_loot_links'])
        rows = {r['item']: r for r in report['items']}
        self.check_workshop_and_space(report, rows)
        for tier, metal in enumerate(('bronze', 'steel', 'invar', 'stainless_steel', 'aluminum', 'titanium', 'tungsten')):
            names = [metal + '_crate'] + ([metal + '_storage_crate_upgrade'] if tier else [])
            for name in names:
                row = rows['jugcraft:' + name]
                # Metal processing depends on natural acquisition evidence in this audit.
                self.assertIn(row['status'], ('recipe_chain_reachable', 'chain_with_acquisition_evidence'), name)
                self.assertTrue(any('/recipe/storage_crates/' in route for route in row['routes']), name)
                self.assertEqual([], row['blocked_by'], name)
                self.assertNotIn('jugcraft:' + name, report['unregistered_model_definitions'])
        for name in ('botanical_resin', 'dreamcap', 'prism_cactus_fruit', 'lucid_imprint',
                     'pattern_imprint', 'oneiric_imprint', 'lsd', 'dmt'):
            self.assertIn(rows['jugcraft:' + name]['status'],
                          ('recipe_chain_reachable', 'chain_with_acquisition_evidence'), name)
            self.assertEqual([], rows['jugcraft:' + name]['blocked_by'], name)
        # A copying recipe cannot supply the first globe. Require the bound
        # chest, and keep conditional awards tied to their gameplay sources.
        for name, source in {
            'bellmarket_reliquary': 'space/LunarChoir.java',
            'stage_capsule': 'space/ZeroDepot.java',
            'last_arrival_reel': 'space/ZeroWorks.java',
            'meridian_impossible_clock': 'clockwork/Workshop.java',
            'krampus_airship_globe': 'chests/lost_airmail.json',
            'krampus_sleigh_globe': 'chests/fallen_sleigh.json',
            'krampus_village_globe': 'chests/broken_globe.json',
            'krampus_fair_globe': 'chests/still_fair.json',
            'krampus_throne': 'krampus/WinterCourt.java',
            'starfall_sample_drift': 'sky/FallingStars.java',
            'fair_champion': 'agriculture/WinterFair.java',
            'fair_sunny_down': 'lineage/StableCare.java',
        }.items():
            row = rows['jugcraft:' + name]
            self.assertTrue(any(e['source'].endswith(source) for e in row['evidence']), name)
            self.assertNotEqual('recipe_chain_reachable', row['status'], name)
        # A portable projector can be crafted before either trip. Pair
        # recordings or recover both voices at the flooded archive.
        for name in ('glass_fig', 'sunwheel_tart', 'station_zero_chart', 'canal_tide_clock',
                     'harbor_miniature', 'water_stair_hanging', 'twin_sails_hanging', 'wind_harp_hanging'):
            self.assertEqual('chain_with_acquisition_evidence', rows['jugcraft:' + name]['status'], name)
        surveys = [e for e in report['edges'] if 'jugcraft:station_zero_chart' in e['outputs']]
        lunar = {'jugcraft:choir_cantor', 'jugcraft:lunar_choir_music_box',
                 'jugcraft:lunar_market_music_box', 'jugcraft:lunar_signal_music_box'}
        intercepted = [e for e in surveys if ['jugcraft:red_broadcast'] in e['inputs']]
        self.assertEqual(1, len(intercepted))
        for required in ('glassway_chart', 'tidal_lining', 'conch_valve', 'shore_projector'):
            self.assertIn(['jugcraft:' + required], intercepted[0]['inputs'])
        surveys.remove(intercepted[0])
        self.assertEqual(len(lunar), len(surveys))
        for route in surveys:
            self.assertIn(['jugcraft:memory_of_the_sea'], route['inputs'])
            self.assertIn(['jugcraft:shore_projector'], route['inputs'])
            sources = {item for slot in route['inputs'] for item in slot} & lunar
            self.assertEqual(1, len(sources))
            lunar -= sources
        self.assertFalse(lunar)
        unresolved = [r['item'] for r in report['items'] if r['status'] in ('no_documented_route','recipe_chain_needs_review')]
        self.assertEqual([], unresolved, 'Every active survival chain needs a real source')
        from survival_jimtafacts_routes import DEFERRED_ACQUISITION
        self.assertEqual(len(DEFERRED_ACQUISITION), report['summary'].get('deferred_acquisition_design', 0))
        # The owner's armour tiers and their sets' arms: smithed, or dropped by their boss (docs/features/armor-tier-sources.md).
        for name in ('bloodthorn_helmet', 'banana_boots', 'reaper_chestplate', 'sentinel_shield', 'frost_knight_greatsword'):
            self.assertIn(rows['jugcraft:' + name]['status'], ('recipe_chain_reachable', 'chain_with_acquisition_evidence', 'loot_only'), name)
        for name in DEFERRED_ACQUISITION:
            self.assertEqual('deferred_acquisition_design', rows['jugcraft:jimta_spellbooks_'+name]['status'])
        for table in ('landscape_keep_loot_table','landscape_camp_loot_table','cavern_caveman_house','cavern_underground_cabin','cavern_gingerbread_town'):
            self.assertNotIn('jugcraft:chests/'+table, report['unbound_chest_tables'])
        for name in ('household_light_freezer', 'household_dark_freezer', 'household_package',
                     'fauna_bug_habitat_empty', 'cavern_spelunkery_table', 'cavern_nuclear_furnace', 'landscape_scoria'):
            self.assertEqual('recipe_chain_reachable', rows['jugcraft:' + name]['status'], name)
        self.assertEqual('intentional_noncraftable', rows['jugcraft:nouveau_creative_spell_book']['status'])
        for name in ('walnut_log', 'walnut_leaves', 'walnut_sapling', 'walnut_planks',
                     'stripped_walnut_log', 'walnut_husk', 'roasted_walnuts', 'walnut_mooncake'):
            self.assertIn('jugcraft:' + name, rows, 'Walnut items must exist in the real registry snapshot')
            self.assertNotIn('jugcraft:' + name, report['unregistered_model_definitions'])
        self.assertTrue(any(e['source'].endswith('/WalnutTree.java')
                            for e in rows['jugcraft:walnut_log']['evidence']))
        self.assertTrue(any(e['source'].endswith('/WalnutLeavesBlock.java')
                            and e['inputs'] == [['jugcraft:walnut_leaves']]
                            and set(e['outputs']) == {'jugcraft:ecology_walnut', 'jugcraft:walnut_husk'}
                            for e in report['edges']))
        for form in ('walnut_log', 'walnut_wood', 'stripped_walnut_log', 'stripped_walnut_wood',
                     'walnut_planks', 'walnut_stairs', 'walnut_slab', 'walnut_fence',
                     'walnut_fence_gate', 'walnut_leaves', 'walnut_sapling'):
            retired = rows['jugcraft:ecology_' + form]
            self.assertEqual('intentional_noncraftable', retired['status'])
            self.assertEqual([], retired['evidence'], 'Retired IDs must not seed acquisition chains')
        for name in ('ecology_walnut', 'ecology_walnut_door', 'ecology_walnut_cabinet',
                     'ecology_walnut_shelf', 'ecology_walnut_boat'):
            self.assertEqual('', rows['jugcraft:' + name]['reason'], 'Active walnut items must not be excluded')
        for name in ('hdpe_offcut', 'rubber_offcut'):
            self.assertEqual('intentional_noncraftable', rows['jugcraft:'+name]['status'])
            self.assertIn('compatibility offcut', rows['jugcraft:'+name]['reason'])
        # Treasure is not silently converted into an ordinary crafting product.
        self.assertFalse(any(e['source'].find('survival_completion') >= 0 and
                             any(o in {'jugcraft:needle_rapier', 'jugcraft:vesper_scythe'} for o in e['outputs'])
                             for e in report['edges']))


if __name__ == '__main__': unittest.main()
