"""Regression checks for painted furniture and the Workshop atlas (OpenAI Codex, GPT-6)."""
import json
import unittest

from PIL import Image
import christmas_fireside as hearth
import workshop_cathedral as cathedral
from fireside_paint import Swatches


class PaintedFurniture(unittest.TestCase):
    def test_shared_box_does_not_depend_on_fireside_atlas(self):
        # The camp, costumes and tracked vehicles supply their own materials.
        board = hearth.box(0, 0, 0, 2, 9, 2, 'oak', grain=True)
        self.assertEqual(board['faces']['north']['texture'], '#oak')
        self.assertEqual(board['faces']['north']['rotation'], 90)

    def test_back_boards_keep_the_same_grain_across_cells(self):
        boards = [e for e in hearth.sled() if e['to'][1] > 20 and e.get('rotation')]
        self.assertEqual(len(boards), 5)
        self.assertEqual(len({tuple(e['faces']['north']['uv']) for e in boards}), 5)
        for board in boards:
            self.assertEqual(board['rotation']['angle'], 22.5)
            parts = [b for cell in hearth.cells([board], 1, 2, 2) for b in cell]
            self.assertEqual(len(parts), 2)
            bottom, top = [p['faces']['north']['uv'] for p in parts]
            source = board['faces']['north']['uv']
            self.assertEqual(top[3], bottom[1])
            self.assertEqual(top[1], round(source[1], 4))
            self.assertEqual(bottom[3], round(source[3], 4))
            self.assertNotIn('up', parts[0]['faces'])
            self.assertNotIn('down', parts[1]['faces'])

    def test_held_and_placed_models_resolve_every_painted_face(self):
        folder = hearth.A/'models'
        models = list((folder/'block/fireside').glob('*.json'))
        models.extend(folder/'item'/(name+'.json') for name in hearth.items)
        self.assertGreater(len(models), len(hearth.items))
        for path in models:
            data = json.loads(path.read_bytes())
            for element in data['elements']:
                for face in element['faces'].values():
                    tex = data['textures'][face['texture'][1:]]
                    if tex.startswith('jugcraft:'):
                        self.assertTrue((hearth.A/'textures'/(tex.split(':')[1]+'.png')).is_file(), path)
                    if tex == 'jugcraft:block/fireside/joinery':
                        x,y,X,Y = face['uv']
                        self.assertTrue(0 <= x < X <= 16 and 0 <= y < Y <= 16, path)

    def test_fitted_art_has_values_and_cutouts(self):
        sheet = Swatches()
        for name in ('pillow', 'pad', 'throw', 'bough', 'berries'):
            uv = sheet.get(name, 1, 1)
            tile = sheet.image.crop(tuple(int(n*sheet.size/16) for n in uv))
            self.assertGreaterEqual(len(tile.getcolors()), 4, name)
            self.assertEqual(tile.getchannel('A').getextrema()[0], 0 if name in ('bough','berries') else 255)

    def test_workshop_paint_matches_renderer_layout(self):
        atlas = cathedral.materials()
        self.assertEqual(atlas.size, (512,512))
        self.assertEqual(atlas.getpixel((0,0)), (255,255,255,255))
        with Image.open(hearth.A/'textures/misc/workshop/alloys.png') as shipped:
            self.assertEqual(shipped.tobytes(), atlas.tobytes())
        for i in range(32,44):
            x,y = i%8*64,i//8*64
            self.assertGreater(len(atlas.crop((x,y,x+64,y+64)).getcolors(4096)), 3)


if __name__ == '__main__':
    unittest.main()
