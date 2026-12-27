"""Contracts for the Moon assets, manual and shared exchange rates."""
from fractions import Fraction
import json
from pathlib import Path
import re
import unittest

ROOT=Path(__file__).resolve().parents[2]
RES=ROOT/'src/main/resources'
ART=RES/'assets/jugcraft'
DATA=RES/'data/jugcraft'
SPACE=ROOT/'src/main/java/io/github/jimbozoomer/jugcraft/space'

def read(p):
    return json.loads(p.read_text(encoding='utf8'))

def reviewed():
    return {k.split(':')[1]:group['allow'] for group in read(ROOT/'tools/data/tablet_building_review.json')
            if group['family'] in ('Lunaryan encounters','Moon creamery and meals','District finishes','Milkglass porch','Lunar field survey')
            for k in group['items']}

def values():
    return {k:Fraction(v['numerator'],v['denominator']) for k,v in read(DATA/'alchemy/values.json')['items'].items()}

class LunarDistricts(unittest.TestCase):
    def test_every_purchase_and_fixture_has_a_name_and_art(self):
        lang=read(ART/'lang/en_us.json')
        models=set()
        def refs(node):
            if isinstance(node,dict):
                if isinstance(node.get('model'),str):models.add(node['model'])
                for child in node.values():refs(child)
            elif isinstance(node,list):
                for child in node:refs(child)
        for name in reviewed():
            with self.subTest(item=name):
                refs(read(ART/'items'/(name+'.json')))
                block=ART/'blockstates'/(name+'.json')
                prefix='block' if block.exists() else 'item'
                self.assertIn(prefix+'.jugcraft.'+name,lang)
                if block.exists():
                    refs(read(block))
                    self.assertTrue(read(DATA/'loot_table/blocks'/(name+'.json'))['pools'])
        self.assertGreater(len(models),100)
        for key in sorted(models):
            if not key.startswith('jugcraft:'):continue
            with self.subTest(model=key):
                data=read(ART/'models'/(key.split(':')[1]+'.json'))
                textures=data.get('textures',{})
                for texture in textures.values():
                    if isinstance(texture,str) and texture.startswith('jugcraft:'):
                        self.assertTrue((ART/'textures'/(texture.split(':')[1]+'.png')).is_file(),texture)
                for part in data.get('elements',[]):
                    self.assertTrue(all(a<b for a,b in zip(part['from'],part['to'])),part)
                    for face in part['faces'].values():
                        self.assertTrue(all(0<=u<=16 for u in face.get('uv',[])),face)
                        if face['texture'].startswith('#'):self.assertIn(face['texture'][1:],textures)

    def test_cream_kitchen_and_moon_collections_are_disjoint(self):
        kitchen=set('base cart cup dispenser drawers fridge kettle pendant press range sink toaster upper water'.split())
        fixtures={p.stem for p in (ART/'blockstates').glob('milkglass_*.json')}
        self.assertEqual({key for key in fixtures if not key.startswith('milkglass_pear_')}-set(reviewed()),{'milkglass_'+n for n in kitchen})

    def test_whole_and_portion_credit(self):
        v=values()
        def val(n):return v['jugcraft:'+n]
        self.assertEqual(val('filled_moon_milk_can'),val('moon_milk_can'))
        self.assertEqual(val('swiss_fondue_plate')*4,val('crater_swiss_fondue'))
        for name in ('crater_swiss','sunward_gold','eclipse_blue','crescent_cream'):
            self.assertEqual(val(name+'_wheel'),val(name+'_wedge')*4)
        self.assertLessEqual(32*val('milkglass_tile'),val('crater_swiss_wheel'))
        self.assertEqual(val('eva_air_cylinder'),val('eva_full_cylinder'))
        # Bound the direct porter, herder and chart deals priced in crystals.
        for item,count,paid in [('eva_full_cylinder',1,7),('moon_milk_can',1,2),('silver_clover_bed',1,2),
                                ('bellmarket_rose_glass',25,8),('milkglass_awning',6,3),('four_moons_board',1,2)]:
            self.assertLessEqual(count*val(item),paid*val('lunar_selenite'),item)

    def test_book_sections_and_localization(self):
        keys=read(ART/'lang/en_us.json')
        entries=re.findall(r'new Topic\(Section\.(\w+),"([^"]+)"',(SPACE/'FlightManual.java').read_text())
        self.assertEqual(len(set(k for _,k in entries)),len(entries))
        self.assertEqual({s for s,_ in entries},set("FLIGHT STATION MOON MARKET FARM GATE ORCHARD MARS SHORE CUT TEMPLES BELT VENUS".split()))
        for section,key in entries:
            self.assertLessEqual(sum(s==section for s,_ in entries),8)
            for word in ('section.'+section.lower(),key,key+'.body'):
                self.assertTrue(keys['screen.jugcraft.flight_guide.'+word])
                self.assertNotIn(r'\n',keys['screen.jugcraft.flight_guide.'+word],word)

    def test_each_exhibit_has_all_facings_and_frames(self):
        for name,prop,count in [('guild_orrery','dial',8),('earthrise_clock','dial',8),
                                ('lunar_market_cart','display',5),('milkglass_prize_cabinet','display',5)]:
            variants=read(ART/'blockstates'/(name+'.json'))['variants']
            self.assertEqual(set(variants),{'facing='+f+','+prop+'='+str(i)
                for i in range(count) for f in ('north','east','south','west')})
        for city in ('bellmarket','milkglass','closed_gate'):
            variants=read(ART/'blockstates'/(city+'_rose_glass.json'))['variants']
            self.assertEqual(len(variants),25)
