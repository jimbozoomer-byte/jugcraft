from pathlib import Path
import json
import sys
import unittest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools'))
import menu
import menu_data
import menu_meal_models
import table_produce
import feast_data
from PIL import Image


class FeastPresentationTests(unittest.TestCase):
    def test_meal_faces_use_opaque_texels_and_fit_their_collision(self):
        for name, spec in menu.all_placed().items():
            # The sculpted meals (tools/menu_meal_models.py) have their own test below: their
            # buried faces are left out and they use their own textures, not single texels of the icon.
            if spec[0] not in ('bowl', 'plate') or name in menu_meal_models.MEALS:
                continue
            with self.subTest(meal=name):
                model = menu_data.dish_model(name)
                image = menu_data.icon(name)
                height = 6.5 if spec[0] == 'bowl' else 5.5
                for element in model['elements']:
                    self.assertTrue(all(a < b for a, b in zip(element['from'], element['to'])))
                    self.assertGreaterEqual(min(element['from']), 0)
                    self.assertLessEqual(element['to'][1], height)
                    self.assertLessEqual(max(element['to'][0], element['to'][2]), 16)
                    self.assertEqual(set(element['faces']), {'up','down','north','south','east','west'})
                    for face in element['faces'].values():
                        u0,v0,u1,v1 = face['uv']
                        self.assertEqual(int(u0), int(u1))
                        self.assertEqual(int(v0), int(v1))
                        self.assertEqual(image.getpixel((int(u0),int(v0)))[3], 255)
                saved = ROOT / 'src/main/resources/assets/jugcraft/models/block' / (name+'.json')
                self.assertEqual(json.loads(saved.read_text(encoding='utf-8')), model)

    def test_sculpted_meals_fit_their_collision_and_draw_only_opaque_texels(self):
        """The sculpted meals (docs/features/placed-food-remodels.md): every box is real and inside the block, no
        higher than the registered outline, keeps at least one face (buried faces are left out),
        draws only opaque texels of a texture that exists, and the saved model is the generator's."""
        textures = ROOT / 'src/main/resources/assets'
        placed = menu.all_placed()
        saucers = {name for name, spec in placed.items() if spec[0] == 'saucer'}
        servings = {v: k for k, v in table_produce.IDS.items()}
        servings['apple_cider_donut'] = 'jugcraft:apple_cider_donut'
        manifest = ROOT / 'src/main/resources/jugcraft/food_servings.json'
        bounds = {row['id']: row['bounds'] for row in json.loads(manifest.read_text(encoding='utf-8'))}
        for name in sorted(menu_meal_models.MEALS.keys() | saucers):
            with self.subTest(meal=name):
                if name in placed:
                    path = name
                    height = {'bowl': 6.5, 'plate': 5.5, 'saucer': 3.0, 'box': 9.5, 'stack': 8.0, 'stand': 13.0}[placed[name][0]]
                    model = menu_data.dish_model(name)
                else:
                    item = servings[name]
                    suffix = item.replace(':', '/')
                    path = 'food_serving/' + suffix
                    height = bounds[item][4]
                    model = menu_meal_models.model(name, 'jugcraft:block/food_serving_material/' + suffix)
                for element in model['elements']:
                    self.assertTrue(all(a < b for a, b in zip(element['from'], element['to'])), element)
                    self.assertGreaterEqual(min(element['from']), 0)
                    self.assertLessEqual(max(element['to']), 16)
                    self.assertLessEqual(element['to'][1], height)
                    self.assertTrue(element['faces'], element)
                    for face in element['faces'].values():
                        ref = face['texture']
                        while ref.startswith('#'):
                            ref = model['textures'][ref[1:]]
                        namespace, texture_path = ref.split(':', 1) if ':' in ref else ('minecraft', ref)
                        if namespace == 'minecraft':
                            continue
                        image = Image.open(textures / namespace / 'textures' / (texture_path + '.png')).convert('RGBA')
                        u0, v0, u1, v1 = face['uv']
                        scale = image.width / 16
                        for x in range(int(min(u0, u1) * scale), max(int(min(u0, u1) * scale) + 1, int(max(u0, u1) * scale))):
                            for y in range(int(min(v0, v1) * scale), max(int(min(v0, v1) * scale) + 1, int(max(v0, v1) * scale))):
                                self.assertEqual(image.getpixel((min(x, image.width - 1), min(y, image.width - 1)))[3], 255, (ref, x, y))
                saved = textures / 'jugcraft/models/block' / (path + '.json')
                self.assertEqual(json.loads(saved.read_text(encoding='utf-8')), model)

    def test_linen_cloth_only_has_end_drapes_at_exposed_ends(self):
        for part, expected_ends in [('single',2),('start',1),('middle',0),('end',1)]:
            model=feast_data.table_model(part,'linen')
            cloth=[e for e in model['elements'] if any(f['texture']=='#linen' for f in e['faces'].values())]
            self.assertEqual(len(cloth), 3+expected_ends)
            self.assertEqual(model['textures']['linen'], 'minecraft:block/white_wool')
            top=cloth[0]
            self.assertEqual(top['from'][0], 0)
            self.assertEqual(top['to'][0], 16)
            for element in cloth:
                self.assertGreaterEqual(min(element['from']), 0)
                self.assertLessEqual(max(element['to']),16)

    def test_every_table_axis_and_part_has_linen_model(self):
        root=ROOT/'src/main/resources/assets/jugcraft'
        states=json.loads((root/'blockstates/feast_table.json').read_text(encoding='utf-8'))['variants']
        for axis in ('x','z'):
            for part in feast_data.PARTS:
                target=states[f'axis={axis},part={part},runner=linen']['model'].split(':')[1]
                self.assertTrue((root/'models'/(target+'.json')).is_file())


if __name__ == '__main__':
    unittest.main()
