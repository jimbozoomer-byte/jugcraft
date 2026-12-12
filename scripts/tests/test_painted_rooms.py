"""Regression checks for authored furniture and the generated resources shipped with it."""
import json
from pathlib import Path
import sys
import unittest

ROOT=Path(__file__).resolve().parents[2]
RES=ROOT/'src/main/resources'
ART=RES/'assets/jugcraft'
DATA=RES/'data/jugcraft'
GROUPS=('nightbloom','ashcombe','folio','den','milkglass','orchard','rosebow','sugartea','cider')
def read(path):
    return json.loads(path.read_text(encoding='utf8'))
def rooms():
    # The cream kitchen and the lunar district both use milkglass_ IDs.
    # Check the complete kitchen here, including missing files. District assets
    # and their multi-state models are covered in test_lunar_districts.
    kitchen={'milkglass_'+n for n in 'base cart cup dispenser drawers fridge kettle pendant press range sink toaster upper water'.split()}
    others={p.stem for g in GROUPS if g!='milkglass' for p in (ART/'blockstates').glob(g+'_*.json')}
    return kitchen | (others - {'orchard_handcart','orchard_ladder','cider_press','cider_barrel'})
def recipe_key(o):
    if o.get('type')!='minecraft:crafting_shaped':return None
    rows=[r for r in o['pattern'] if r.strip()]
    used=[x for r in rows for x,k in enumerate(r) if k!=' ']
    cells=tuple(tuple(json.dumps(o['key'].get(c),sort_keys=True)
                      for c in row[min(used):max(used)+1]) for row in rows)
    return min(cells,tuple(r[::-1] for r in cells))

class PaintedRooms(unittest.TestCase):
    def test_survival_and_tablet(self):
        names=rooms()
        self.assertTrue(all(any(n.startswith(g+'_') for n in names) for g in GROUPS))
        # The filled cup is obtained at the sink or water station. Buying the
        # empty vessel leaves the water source relevant.
        crafted=names-{'milkglass_water'}
        prices=read(ROOT/'tools/data/tablet_room_furnishings.json')
        self.assertEqual({n for g in GROUPS for n in prices[g]},crafted-{'sugartea_cupcake'})
        lang=read(ART/'lang/en_us.json')
        for n in names:
            with self.subTest(piece=n):
                self.assertIn('block.jugcraft.'+n,lang)
                loot=read(DATA/'loot_table/blocks'/(n+'.json'))
                self.assertIn('jugcraft:'+n,json.dumps(loot))
                if n not in crafted:continue
                recipe=read(DATA/'recipe'/(n+'.json'))
                self.assertEqual(recipe['result']['id'],'jugcraft:'+n)
                self.assertEqual(recipe['fabric:load_conditions'][0]['feature'],'agriculture')
                unlock=read(DATA/'advancement/recipes/building_blocks'/(n+'.json'))
                self.assertIn('jugcraft:'+n,unlock['rewards']['recipes'])

    def test_no_duplicate_or_mirrored_patterns(self):
        by_pattern={}
        for p in (DATA/'recipe').rglob('*.json'):
            k=recipe_key(read(p))
            if k:by_pattern.setdefault(k,[]).append(p.relative_to(DATA/'recipe').with_suffix('').as_posix())
        names=rooms()
        for group in by_pattern.values():
            if names.intersection(group):self.assertEqual(len(group),1,group)

    def test_models_and_uv(self):
        paths=set()
        for name in rooms():
            paths.add(read(ART/'items'/(name+'.json'))['model']['model'])
            model=read(ART/'blockstates'/(name+'.json'))
            for choice in model.get('multipart',[]):
                self.assertNotEqual(choice.get('when'),{},name)
                paths.add(choice['apply']['model'])
        for key in paths:
            with self.subTest(model=key):
                data=read(ART/'models'/(key.removeprefix('jugcraft:')+'.json'))
                textures=data['textures']
                for source in textures.values():
                    self.assertTrue((ART/'textures'/(source.removeprefix('jugcraft:')+'.png')).is_file(),source)
                self.assertTrue(data['elements'])
                for e in data['elements']:
                    self.assertTrue(all(-16<=x<y<=32 for x,y in zip(e['from'],e['to'])),e)
                    for face in e['faces'].values():
                        self.assertIn(face['texture'][1:],textures)
                        u,v,r,b=face['uv']
                        self.assertTrue(0<=u<r<=16 and 0<=v<b<=16,face)

    def test_paint_survives_cell_boundaries(self):
        try:
            from PIL import Image
        except ImportError:
            self.skipTest('Pillow is needed to regenerate face art')
        sys.path.insert(0,str(ROOT/'tools'))
        try:
            from furniture_paint import Paint,partition
            art=Image.new('RGBA',(32,8),'#9c4122')
            art.putpixel((0,0),(33,22,11,255))
            p=Paint(motifs={'banner':art})
            p.add(0,0,0,32,8,1,'banner')
            a,b=partition(p.elements,2,1,1)
            left=a[0]['faces']['north']
            right=b[0]['faces']['north']
            self.assertEqual(left['uv'][2],right['uv'][0])
            self.assertEqual(left['texture'],right['texture'])
            x,y=[round(v*p.size/16) for v in left['uv'][:2]]
            self.assertEqual(p.pages[0].getpixel((x-2,y-2)),(33,22,11,255))
            p.elements.clear()
            p.add(0,0,-.5,28,1,1,'oak',('z',8,14,0,0))
            cells=partition(p.elements,2,1,1)
            self.assertEqual(sum(map(len,cells)),1)
            self.assertEqual(next(c[0] for c in cells if c)['rotation']['angle'],8)
        finally:
            sys.path.pop(0)

if __name__=='__main__':unittest.main()
