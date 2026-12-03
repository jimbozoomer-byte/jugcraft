import unittest,sys,json
from pathlib import Path
from unittest.mock import patch
ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'tools'))
import food_servings as f
import tabletop_drinks
import cafe_drinks
from PIL import Image

INDUSTRIAL_MUGS = {
    'jimta_coffee_mug', 'jimta_dark_coffee_mug', 'jimta_iced_coffee_mug',
    'jimta_beer_mug', 'jimta_empty_mug',
}

CAFE_SERVINGS = {'pumpkin_spice_latte', 'mint_tea', 'pocket_egg_nog'}

class FoodServingAssets(unittest.TestCase):
 def test_catalog_and_models(self):
  rows=json.loads((ROOT/'tools/food_servings_catalog.json').read_text())
  manifest=json.loads((f.RES/'jugcraft/food_servings.json').read_text())
  from deepstead_shop_goods import FOODS
  guild={'jugcraft:'+key for key in FOODS}
  self.assertEqual(len(rows),402+len(guild)+len(INDUSTRIAL_MUGS));self.assertEqual(len({r['id'] for r in rows}),len(rows))
  self.assertEqual({r['id'] for r in rows if r['id'] in guild and r.get('native_geometry')},guild)
  self.assertEqual({r['id'] for r in rows},{r['id'] for r in manifest})
  atlas=json.loads((f.RES/'assets/minecraft/atlases/blocks.json').read_text())['sources']
  for row in rows:
   with self.subTest(item=row['id']):
    ns,n=row['id'].split(':');path='food_serving/'+ns+'/'+n
    ref,source,tex,image=f.source(row['id'])
    model=json.loads((f.RES/'assets/jugcraft/models/block'/f'{path}.json').read_text())
    sculpted_mug=ns=='jugcraft' and n in INDUSTRIAL_MUGS
    cafe_serving=ns=='jugcraft' and n in CAFE_SERVINGS
    if cafe_serving:
     self.assertEqual(model,cafe_drinks.model(n,model['textures']['particle']))
    elif sculpted_mug:
     self.assertEqual(row['family'],'mug')
     self.assertEqual(model,tabletop_drinks.model(n,model['textures']['particle']))
    elif not row.get('native_geometry'):
     self.assertEqual(model['elements'],f.geometry(n,row['family'],image))
    else:
     self.assertEqual(len(model['elements']),len(source['elements']))
     self.assertEqual(model['textures'],source['textures'])
    for e in model['elements']:
     for i in range(3):self.assertLess(e['from'][i],e['to'][i]);self.assertGreaterEqual(e['from'][i],0);self.assertLessEqual(e['to'][i],16)
     if row.get('native_geometry') or sculpted_mug or cafe_serving:continue
     for face in e['faces'].values():
      u,v,U,V=face['uv'];self.assertEqual(image.getpixel((int((u+U)/32*image.width),int((v+V)/32*image.height)))[3],255)
    if not row.get('native_geometry'):
     sprite=model['textures']['particle' if sculpted_mug or cafe_serving else 'food']
     self.assertTrue(any(a.get('sprite')==sprite and a.get('resource')==tex for a in atlas),'Missing block-atlas alias for '+tex)
    self.assertEqual(json.loads((f.RES/'data/jugcraft/loot_table/blocks'/f'{path}.json').read_text())['pools'],[])
 def test_sculpted_drinks_match_textures_and_outline(self):
  assets = f.RES / 'assets/jugcraft'
  bounds = {row['id']: row['bounds'] for row in json.loads((f.RES/'jugcraft/food_servings.json').read_text())}
  for name in sorted({'hot_cocoa'} | INDUSTRIAL_MUGS):
   with self.subTest(item=name):
    cocoa = name == 'hot_cocoa'
    key = name if cocoa else 'food_serving/jugcraft/' + name
    model = json.loads((assets/'models/block'/f'{key}.json').read_text())
    pieces = model['elements']
    actual = [min(p['from'][i] for p in pieces) for i in range(3)] + [max(p['to'][i] for p in pieces) for i in range(3)]
    if cocoa:
     self.assertEqual(actual, [4, 0, 5, 12, 6.5, 11])
     self.assertEqual(model['textures']['dish'], 'jugcraft:block/menu/hot_cocoa')
    else:
     self.assertEqual(bounds['jugcraft:'+name], actual)
    self.assertEqual({face['texture'] for p in pieces for face in p['faces'].values()} - {'#side','#top'}, set())
    for slot, expected in zip(('top','side'), tabletop_drinks.paint(name)):
     texture = model['textures'][slot].removeprefix('jugcraft:')
     with Image.open(assets/'textures'/f'{texture}.png') as image:
      self.assertEqual(image.size, (16,16))
      self.assertEqual(image.convert('RGBA').getchannel('A').getextrema(), (255,255))
      self.assertEqual(image.convert('RGB').tobytes(), expected.convert('RGB').tobytes())
    # A clear hole through the handle and a deep central well distinguish a mug from a solid cylinder.
    def occupies(x, y, z):
     return any(all(p['from'][i] < v < p['to'][i] for i,v in enumerate((x,y,z))) for p in pieces)
    self.assertFalse(occupies(10.7, 3, 8))
    self.assertTrue(occupies(11.8, 3, 8))
    self.assertEqual(occupies(7, 3, 8), name != 'jimta_empty_mug')

 def test_cafe_drinks_have_distinct_vessels_and_matching_selection(self):
  assets = f.RES / 'assets/jugcraft'
  manifest = {row['id']: row['bounds'] for row in json.loads((f.RES/'jugcraft/food_servings.json').read_text())}
  silhouettes = set()
  for name in sorted(CAFE_SERVINGS | {'mulled_cider'}):
   with self.subTest(item=name):
    cider = name == 'mulled_cider'
    key = name if cider else 'food_serving/jugcraft/' + name
    model = json.loads((assets/'models/block'/f'{key}.json').read_text())
    elements = model['elements']
    silhouettes.add(tuple(sorted((tuple(e['from']), tuple(e['to'])) for e in elements)))
    bounds = [min(e['from'][i] for e in elements) for i in range(3)] + [max(e['to'][i] for e in elements) for i in range(3)]
    self.assertEqual(bounds, [4,0,5,12,7.5,11] if cider else manifest['jugcraft:'+name])
    self.assertEqual(bounds[1], 0, 'The vessel should sit flush on its table')
    if cider:
     self.assertEqual(model['textures']['dish'], 'jugcraft:block/menu/mulled_cider')
    for slot, expected in zip(('top','side'), cafe_drinks.paint(name)):
     texture = model['textures'][slot]
     self.assertEqual(texture, f'jugcraft:block/tabletop/{name}_{slot}')
     with Image.open(assets/'textures'/(texture.split(':')[1]+'.png')) as image:
      self.assertEqual(image.size,(16,16))
      self.assertEqual(image.convert('RGBA').getchannel('A').getextrema(), (255,255))
      self.assertEqual(image.convert('RGB').tobytes(), expected.convert('RGB').tobytes())
  self.assertEqual(len(silhouettes), 4, 'Each drink should have its own glass, flask or mug')

 def test_regenerating_three_existing_drinks_preserves_shared_resource_order(self):
  emitted = {}
  selected = {'jugcraft:' + name for name in CAFE_SERVINGS}
  with patch.object(f, 'write', side_effect=emitted.__setitem__):
   f.generate(only=selected)
  for path in (f.RES/'jugcraft/food_servings.json', f.RES/'assets/minecraft/atlases/blocks.json'):
   with self.subTest(resource=path.name):
    self.assertEqual(emitted[path], json.loads(path.read_text(encoding='utf-8')))

 def test_reviewed_food_families(self):
  rows={r['id'].split(':')[1]:r['family'] for r in json.loads((ROOT/'tools/food_servings_catalog.json').read_text())}
  for name,family in [('chocolate_pie_slice','slice'),('jimta_eternal_steak','meat'),('toasted_marshmallow','candy'),('aquatic_sushi','sushi'),('pancakes','pancake'),('peppermint_pinwheel','pinwheel')]:self.assertEqual(rows[name],family)
if __name__=='__main__':unittest.main()
