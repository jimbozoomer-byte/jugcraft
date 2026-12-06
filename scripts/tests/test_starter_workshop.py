"""Starter progression must bootstrap from vanilla clay/metals and retain powered yields."""
import sys
import json
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[2]/'tools'))
import starter_workshop as workshop
from audit_survival_recipes import build, reachable

class StarterWorkshopTests(unittest.TestCase):
    def test_cable_routes_reward_processing(self):
        recipes=Path(__file__).resolve().parents[2]/'src/main/resources/data/jugcraft/recipe'
        for name, count in [('copper_cable',4),('starter_workshop/insulated_copper_cable',8),('insulated_copper_cable',16)]:
            result=json.loads((recipes/(name+'.json')).read_text())['result']
            self.assertEqual({'id':'jugcraft:copper_cable','count':count},result,name)

    def test_approved_recipes_only_and_equal_material_yields(self):
        processes=workshop.processes()
        rows=dict(processes)
        self.assertEqual(len(processes),len(rows),'Every workshop choice keeps a distinct recipe ID')
        original={f'{metal}_plate' for metal in ['iron','copper','tin','zinc','lead','bronze','brass','steel']} | {
            'copper_wire','basic_circuit','basic_circuit_raw','basic_circuit_wired','basic_circuit_soldered','bronze_ingot','brass_ingot','solder_ingot',
            'fire_lining','fire_crucible','fire_insulators','silicon'}
        sanding={'sands_smooth_sandstone','sands_smooth_red_sandstone'}
        casting={'casting_'+name for name in (
            'green_fireclay_lining','fired_fireclay_lining','green_gear_mould','steel_gear_mould',
            'steel_gear','green_shaft_mould','steel_shaft_mould','steel_shaft_blank',
            'green_beam_mould','steel_beam_mould','steel_i_beam')}
        dies={'die_'+stage+kind+'_die' for stage in ('green_', '') for kind in ('plate','rod','beam')}
        pressed={'die_'+metal+'_plate' for metal in (
            'iron','copper','tin','zinc','lead','nickel','brass','bronze','steel','aluminum',
            'aluminum_magnesium','invar','stainless_steel','titanium','tungsten','thallite')}
        pressed.update({'die_steel_shaft_blank','die_steel_i_beam'})
        self.assertEqual(original | sanding | casting | dies | pressed,set(rows))
        self.assertEqual(pressed,{k for k,v in rows.items() if v['station']==4})
        self.assertEqual({'casting_steel_gear','casting_steel_shaft_blank','casting_steel_i_beam'},
                         {k for k,v in rows.items() if v['station']==3})
        self.assertEqual(20,len(original))
        self.assertEqual(13,sum(rows[name]['station']==0 for name in original))
        self.assertEqual(15,sum(rows[k]['station']==0 for k in original | sanding))
        self.assertEqual(22,sum(r['station']==0 for r in rows.values()))
        self.assertEqual((200,4),(rows['bronze_ingot']['time'],rows['bronze_ingot']['result']['count']))
        self.assertEqual((120,2),(rows['solder_ingot']['time'],rows['solder_ingot']['result']['count']))
        self.assertEqual(100,rows['copper_wire']['time'])
        self.assertEqual(3,rows['copper_wire']['result']['count'])
        for name,count in [('basic_circuit_raw',1),('basic_circuit_wired',2),('basic_circuit_soldered',2),('basic_circuit',4)]:
            self.assertEqual((200,count),(rows[name]['time'],rows[name]['result']['count']))
            self.assertTrue(rows[name]['heated'])
            self.assertEqual({'id':'jugcraft:soldering_tool'},rows[name]['tool'])
        self.assertTrue(all(r['time']==100 for n,r in rows.items() if n.endswith('_plate')))
        self.assertEqual(2,rows['fire_insulators']['ingredients'][0]['count'])
        self.assertFalse(any(c['feature']=='drones' for c in rows['fire_insulators']['fabric:load_conditions']))
        silicon=rows['silicon']
        self.assertTrue(silicon['high_heat'])
        self.assertEqual((2,200,1),(silicon['station'],silicon['time'],silicon['result']['count']))
        self.assertEqual([{'ingredient':'minecraft:quartz','count':1},{'ingredient':'minecraft:charcoal','count':1}],silicon['ingredients'])

    def test_approved_sanding_is_one_for_one_with_a_retained_tool(self):
        rows=dict(workshop.processes())
        for name,feed,output in [
            ('sands_smooth_sandstone','cut_sandstone','smooth_sandstone'),
            ('sands_smooth_red_sandstone','cut_red_sandstone','smooth_red_sandstone'),
        ]:
            with self.subTest(recipe=name):
                recipe=rows[name]
                self.assertEqual('jugcraft:starter_working',recipe['type'])
                self.assertEqual((0,200,False),(recipe['station'],recipe['time'],recipe['heated']))
                self.assertFalse(recipe.get('high_heat',False))
                self.assertEqual([{'ingredient':'minecraft:'+feed,'count':1}],recipe['ingredients'])
                self.assertEqual({'id':'minecraft:'+output,'count':1},recipe['result'])
                # The separate tool field is retained by WorkshopRecipe/WorkLane;
                # it must never become an ingredient consumed with every block.
                self.assertEqual({'id':'jugcraft:garnet_sanding_block'},recipe['tool'])
                self.assertNotIn('jugcraft:garnet_sanding_block',
                    [part['ingredient'] for part in recipe['ingredients']])
                self.assertEqual({'machines','mineral_sands'},
                    {condition['feature'] for condition in recipe['fabric:load_conditions']})

    def test_bootstrap_excludes_powered_stations_and_requires_installed_parts(self):
        report=build()
        edges=[e for e in report['edges'] if '/starter_workshop/' in e['source'] or e['source'].endswith('/iron_shaft.json')]
        seeds={i:'ordinary feed' for i in ['minecraft:crafting_table','minecraft:oak_planks','minecraft:cobblestone',
            'minecraft:iron_ingot','minecraft:copper_ingot','minecraft:stick','minecraft:bricks','minecraft:furnace','minecraft:clay_ball',
            'jugcraft:tin_ingot','jugcraft:zinc_ingot','jugcraft:lead_ingot','minecraft:quartz','minecraft:charcoal','minecraft:leather']}
        reached=reachable(edges,seeds)
        # Bulk foundry and powered press equipment needs later feeds outside these seeds.
        starter=workshop.NAMES.keys()-workshop.steel_casting.NAMES.keys()-workshop.batch_press.NAMES.keys()
        self.assertEqual(13,len(starter))
        for name in [*starter,'bronze_ingot','brass_ingot','solder_ingot','basic_circuit','copper_cable','ceramic_insulator']:
            self.assertIn('jugcraft:'+name,reached,name)
        without_lining=[e for e in edges if 'jugcraft:basic_ceramic_lining' not in e['outputs']]
        self.assertNotIn('jugcraft:brass_ingot',reachable(without_lining,seeds))
        self.assertIn('jugcraft:silicon',reached)
        for part in ['crucible_heat_insert','crucible_bellows']:
            without=[e for e in edges if 'jugcraft:'+part not in e['outputs']]
            self.assertNotIn('jugcraft:silicon',reachable(without,seeds))
