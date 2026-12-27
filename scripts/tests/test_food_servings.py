import unittest,sys,json
from itertools import product
from pathlib import Path
from unittest.mock import patch
ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'tools'))
import food_servings as f
import menu_meal_models
import table_produce
import cookie_plate_art
import christmas_candy_bowl
import tabletop_drinks
import cafe_drinks
import orchard_table_drinks
import pantry_table_drinks
import model_writer
from PIL import Image

INDUSTRIAL_MUGS = {
    'jimta_coffee_mug', 'jimta_dark_coffee_mug', 'jimta_iced_coffee_mug',
    'jimta_beer_mug', 'jimta_empty_mug',
}

CAFE_SERVINGS = {'pumpkin_spice_latte', 'mint_tea', 'pocket_egg_nog'}
CAVERN_COCOA = 'cavern_hot_chocolate_bottle'
SCULPTED_SERVINGS = {
    **dict.fromkeys(INDUSTRIAL_MUGS, tabletop_drinks.model),
    **dict.fromkeys(CAFE_SERVINGS, cafe_drinks.model),
    CAVERN_COCOA: orchard_table_drinks.model,
    'apple_cider_donut': menu_meal_models.model,
}

class FoodServingAssets(unittest.TestCase):
 def test_catalog_and_models(self):
  rows=json.loads((ROOT/'tools/food_servings_catalog.json').read_text())
  manifest=json.loads((f.RES/'jugcraft/food_servings.json').read_text())
  from deepstead_shop_goods import FOODS
  guild={'jugcraft:'+key for key in FOODS}
  self.assertIn("jugcraft:jugtania_mana_cookie",{r["id"] for r in rows})
  harvest={'jugcraft:'+name for name in ('moon_pear','helix_fig','glass_fig','glazier_date_square','tether_root','mica_fan','orchid_nectar','dawn_drop')}
  self.assertTrue(harvest <= set(table_produce.IDS))
  self.assertTrue(harvest <= {r['id'] for r in rows})
  self.assertEqual(len(rows),402+len(guild)+len(INDUSTRIAL_MUGS)+1+len(harvest));self.assertEqual(len({r['id'] for r in rows}),len(rows))
  self.assertEqual({r['id'] for r in rows if r['id'] in guild and r.get('native_geometry')},guild)
  self.assertEqual({r['id'] for r in rows},{r['id'] for r in manifest})
  atlas=json.loads((f.RES/'assets/minecraft/atlases/blocks.json').read_text())['sources']
  for row in rows:
   with self.subTest(item=row['id']):
    ns,n=row['id'].split(':');path='food_serving/'+ns+'/'+n
    ref,source,tex=f.source(row['id'])
    self.assertEqual(row['source_model'],ref)
    model=json.loads((f.RES/'assets/jugcraft/models/block'/f'{path}.json').read_text())
    sculpt = SCULPTED_SERVINGS.get(n) if ns == 'jugcraft' else None
    if sculpt:
     if n in INDUSTRIAL_MUGS:
      self.assertEqual(row['family'],'mug')
     self.assertEqual(model,sculpt(n,model['textures']['particle']))
    elif row['id'] in table_produce.COOKIES:
     self.assertEqual(model,cookie_plate_art.single_cookie(table_produce.COOKIES[row['id']],model['textures']['particle']))
    elif row['id'] in table_produce.SWEETS:
     self.assertEqual(model,christmas_candy_bowl.single_sweet(n,model['textures']['particle']))
    elif not row.get('native_geometry'):
     self.assertEqual(model,menu_meal_models.model(table_produce.IDS[row['id']],model['textures']['particle']))
    else:
     self.assertEqual(len(model['elements']),len(source['elements']))
     self.assertEqual(model['textures'],source['textures'])
    for e in model['elements']:
     for i in range(3):self.assertLess(e['from'][i],e['to'][i]);self.assertGreaterEqual(e['from'][i],0);self.assertLessEqual(e['to'][i],16)
     self.assertTrue(e['faces'])
     for face in e['faces'].values():
      self.assertIn(face['texture'].removeprefix('#'),model['textures'])
      self.assertTrue(all(0 <= value <= 16 for value in face['uv']))
    if not row.get('native_geometry'):
     sprite=model['textures']['particle']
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

 def assert_drink_closed(self, elements):
  # A narrow shoulder can fall between the usual grid probes. Check the
  # entire area of each omitted face, including the bottom on the table.
  from art_check import _uncovered
  def rectangle(box, u, v):
   return box['from'][u], box['to'][u], box['from'][v], box['to'][v]

  boxes = [e for e in elements if not e.get('rotation')]
  for piece in elements:
   for face, (u, v, axis, positive) in model_writer.FACE_AXES.items():
    if face in piece['faces']:
     continue
    self.assertFalse(piece.get('rotation'), 'Turned garnishes need all six faces')
    plane = piece['to' if positive else 'from'][axis]
    probe = plane + (1e-7 if positive else -1e-7)
    covers = [rectangle(box, u, v) for box in boxes if box['from'][axis] < probe < box['to'][axis]]
    self.assertLess(_uncovered(rectangle(piece, u, v), covers), 1e-7, (face, piece['from']))

 def test_pantry_drink_models_match_shipped_resources(self):
  import menu_data
  assets = f.RES / 'assets/jugcraft'
  outlines = {
      'creamy_corn_drink': (4, 0, 5, 12, 8.5, 11),
      'melon_juice': (4, 0, 5, 12, 8.5, 11),
      'milk_bottle': (5, 0, 5, 11, 9.5, 11),
      'orange_juice': (5, 0, 5, 11.5, 9, 11),
      'lemonade': (5, 0, 5, 11.5, 9, 11),
  }
  paintings = {}
  def collect(image, kind, name):
   paintings[f'jugcraft:{kind}/{name}'] = image.convert('RGBA')
  for collection in (pantry_table_drinks, orchard_table_drinks):
   collection.draw_all(collect)
  manifest = json.loads((f.RES / 'jugcraft/food_servings.json').read_text())
  cocoa_bounds = next(row['bounds'] for row in manifest if row['id'] == 'jugcraft:' + CAVERN_COCOA)
  for name in [*outlines, CAVERN_COCOA]:
   with self.subTest(drink=name):
    key = name if name in outlines else 'food_serving/jugcraft/' + name
    model = json.loads((assets / 'models/block' / (key + '.json')).read_text())
    if name in outlines:
     self.assertEqual(model, menu_data.dish_model(name))
     self.assertEqual(model['textures']['particle'], 'jugcraft:block/menu/' + name)
    elements = model['elements']
    self.assert_drink_closed(elements)
    corners = [model_writer._world(e, point) for e in elements
               for point in product(*zip(e['from'], e['to']))]
    low = list(map(min, zip(*corners)))
    high = list(map(max, zip(*corners)))
    self.assertEqual(low[1], 0)
    self.assertGreater(high[2] - low[2], 4, 'Vessel needs depth when viewed from the side')
    if name in outlines:
     expected = outlines[name]
     self.assertTrue(all(lo >= edge for lo, edge in zip(low, expected[:3])))
     self.assertTrue(all(hi <= edge for hi, edge in zip(high, expected[3:])))
    else:
     self.assertEqual(low + high, cocoa_bounds)
    for slot in ('side', 'top'):
     texture = model['textures'][slot]
     self.assertEqual(texture, f'jugcraft:block/tabletop/{name}_{slot}')
     with Image.open(assets / 'textures' / (texture.split(':')[1] + '.png')) as image:
      self.assertEqual(image.size, (16,16))
      self.assertEqual(image.convert('RGBA').getchannel('A').getextrema(), (255,255))
      self.assertEqual(image.convert('RGBA').tobytes(), paintings[texture].tobytes())

 def test_regenerating_existing_drinks_preserves_shared_resource_order(self):
  emitted = {}
  selected = {'jugcraft:' + name for name in CAFE_SERVINGS | {CAVERN_COCOA}}
  with patch.object(f, 'write', side_effect=emitted.__setitem__):
   f.generate(only=selected)
  for path in (f.RES/'jugcraft/food_servings.json', f.RES/'assets/minecraft/atlases/blocks.json'):
   with self.subTest(resource=path.name):
    self.assertEqual(emitted[path], json.loads(path.read_text(encoding='utf-8')))

 def test_reviewed_food_families(self):
  rows={r['id'].split(':')[1]:r['family'] for r in json.loads((ROOT/'tools/food_servings_catalog.json').read_text())}
  for name,family in [('chocolate_pie_slice','slice'),('jimta_eternal_steak','meat'),('toasted_marshmallow','candy'),('aquatic_sushi','sushi'),('pancakes','pancake'),('peppermint_pinwheel','pinwheel')]:self.assertEqual(rows[name],family)
if __name__=='__main__':unittest.main()
