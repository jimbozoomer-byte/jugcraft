"""Regression coverage for the original-anatomy/UV import, not palette-based reconstruction."""
import json
from pathlib import Path
import sys
import unittest
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools'))
from recover_wildlife_models import geometry, number

ASSET = ROOT / 'src/main/resources/assets/jugcraft'
MODELS = ASSET / 'wildlife_models'


# getChild paths used by the alien renderers in setupAnim. These poses live in Java.
CONVOY_RIGS = {
    'draco_jailer': ('JailerRenderer', [
        'body/head', 'body/tail/end', 'body/arm0/hand0', 'body/arm1', 'leg0', 'leg1',
    ]),
    'grey_observer': ('ConvoyRenderer', [
        'cloak/skull/lid0', 'cloak/skull/lid1', 'cloak/reach0', 'cloak/reach1/wrist1',
    ]),
    'pleiadian': ('PleiadianRenderer', [
        'coat/head/sweep', 'coat/head/queue', 'coat/head/halo', 'coat/head/beard', 'coat/mantle',
        'coat/arm0/fore0/hand0', 'coat/arm1/fore1/hand1',
    ]),
}


class RecoveredWildlifeTests(unittest.TestCase):
    def test_convoy_renderer_bone_paths(self):
        client = ROOT / 'src/client/java/io/github/jimbozoomer/jugcraft/client'
        for name, (renderer, paths) in CONVOY_RIGS.items():
            with self.subTest(model=name):
                java = (client / (renderer + '.java')).read_text(encoding='utf-8')
                self.assertIn(f'RecoveredWildlifeModel.read("{name}")', java)
                self.assertIn('void setupAnim(', java)
                model = json.loads((MODELS / (name + '.json')).read_bytes())
                edges = {(p['parent'], p['name']) for p in model['parts']}
                for path in paths:
                    parent = '$mesh'
                    for child in path.split('/'):
                        self.assertIn((parent, child), edges, path)
                        parent = child

    def test_archived_gestures_use_their_own_layers(self):
        from wildlife_gestures import ARCHIVE, selected
        archive = json.loads(ARCHIVE.read_bytes())
        pairs = 0
        for file in MODELS.glob("*.json"):
            model = json.loads(file.read_bytes())
            for action, clip in selected(file.stem,model,archive).items():
                pairs += 1
                self.assertEqual(model["actions"][action], clip, (file.stem,action))
                bones = {p["name"] for p in model["parts"]}
                self.assertTrue(any(c["bone"] in bones for c in clip["channels"]), (file.stem,action))
        self.assertEqual(pairs,56)

    def test_all_registered_wildlife_have_compatible_base_and_overlay_atlases(self):
        catalog = json.loads((ROOT / 'src/main/resources/jugcraft/menagerie/catalog.json').read_text())
        bindings = json.loads((MODELS / 'bindings.json').read_text())
        species = {s['id']: s for s in catalog['species'] if s['id'].startswith('wildlife_')}
        self.assertEqual(set(species), set(bindings))
        self.assertEqual(47, len(bindings))
        for name, binding in bindings.items():
            self.assertEqual({v['name'] for v in species[name]['variants']}, set(binding['variants']))
            for variant in binding['variants'].values():
                for pairing in variant.values():
                    model = json.loads((MODELS / (pairing['model'] + '.json')).read_text())
                    for texture in [pairing['skin'], pairing['dye']]:
                        if texture:
                            with Image.open(ASSET / 'textures' / (texture + '.png')) as image:
                                self.assertEqual(tuple(model['textureSize']), image.size, (name, pairing))
                    self.assertNotIn('/dye/', pairing['skin'], 'A partial dye overlay must never replace the base skin')

    def test_missing_juvenile_art_uses_the_recovered_infant_layout(self):
        original = json.loads((ROOT / 'art/owner-library/catalog/naturalist-models-2026-10-19/recovery.json').read_bytes())
        current = json.loads((MODELS / 'bindings.json').read_bytes())
        missing = {(species, name) for species, name, _ in original['unavailableTexturePairings']}
        self.assertEqual(len(missing), 46)
        for species, entry in original['species'].items():
            for name, ages in entry['variants'].items():
                pair = current[species]['variants'][name]
                self.assertEqual(pair['adult'], ages['adult'])
                if (species, name) not in missing:
                    self.assertEqual(pair['baby'], ages['baby'])
                    continue
                young = pair['baby']
                self.assertEqual(young['model'], entry['baby'])
                if species == 'wildlife_bird':
                    with Image.open(ASSET / 'textures' / (young['skin']+'.png')) as skin:
                        rgba = skin.convert('RGBA')
                        self.assertEqual(rgba.getpixel((7,14)), rgba.getpixel((9,14)))
                        for xy in ((7,14),(11,1),(1,0),(10,12)):
                            self.assertEqual(255, rgba.getpixel(xy)[3])
                if name.startswith('dye_'):
                    with Image.open(ASSET / 'textures' / (young['dye']+'.png')) as trim:
                        alpha = trim.convert('RGBA').getchannel('A')
                        self.assertTrue(alpha.getbbox())
                        self.assertEqual(0, alpha.getextrema()[0])

    def test_snail_retains_original_shell_eye_and_mirrored_uv_geometry(self):
        model = json.loads((MODELS / 'snail.json').read_text())
        self.assertEqual([64, 64], model['textureSize'])
        bones = {b['name']: b for b in model['parts']}
        self.assertEqual([4, 7, 7], bones['shell']['cubes'][0]['box'][3:])
        self.assertEqual([0, 0], bones['shell']['cubes'][0]['uv'])
        self.assertEqual([0.5, 0.5, 0.5], bones['shell']['cubes'][1]['inflate'])
        self.assertTrue(bones['leftEye']['cubes'][0]['mirror'])
        self.assertFalse(bones['rightEye']['cubes'][0]['mirror'])
        self.assertIn('walk', model['actions'])
        self.assertIn('idle', model['actions'])

    def test_all_part_hierarchies_and_animation_values_are_well_formed(self):
        for path in MODELS.glob('*.json'):
            if path.name == 'bindings.json': continue
            model = json.loads(path.read_text())
            names = {'$mesh'}
            children = set()
            parents = {bone['parent'] for bone in model['parts']}
            for bone in model['parts']:
                name, parent = bone['name'], bone['parent']
                self.assertIn(parent, names, path.name)
                self.assertNotIn((parent, name), children, path.name)
                # Java poses look up mirrored leaves under a specific limb.
                # Parent references and imported animation targets are global.
                if 'actions' in model or name in parents:
                    self.assertNotIn(name, names, path.name)
                children.add((parent, name))
                names.add(name)
            # These bespoke rigs animate in Java. Keep the list explicit so a
            # missing animation table on an imported animal still fails here.
            if path.stem in CONVOY_RIGS or path.stem in {
                'balloon_sheep', 'bell_below', 'bell_moth', 'burrowbee', 'canal_chicken',
                'canal_chicken_iris', 'crew_snowcat', 'expedition_snowcoach', 'festive_wardrobe',
                'grim_reaper', 'grip_hare', 'harbor_salvager', 'hover_freight_cart', 'keeper_of_tides',
                'lantern_moth', 'lunaryan_charter', 'lunaryan_dairy', 'lunaryan_keeper',
                'lunaryan_porter', 'lunaryan_rancher', 'lunaryan_shellkeeper',
                'lunaryan_shorehand', 'lunaryan_tuner',
                'lunaryan_warden', 'martian_glazier', 'martian_grower', 'martian_pilot',
                'martian_surveyor', 'mirror_beetle', 'moon_cow', 'nutcracker_golem',
                'orchid_apothecary', 'parade_resident', 'parade_villager', 'post_saucer',
                'red_archivist', 'sailback', 'santa_flight', 'silverbee',
                'starlight_tree_costume', 'stone_grazer', 'studio_tram', 'wayfarer_lander',
                'willow_post_boat', 'woodland_mechanisms',
            }:
                self.assertTrue(model['parts'])
                self.assertNotIn('actions', model)
                continue
            self.assertIn('actions', model, path.name)
            for clip in model['actions'].values():
                self.assertGreaterEqual(clip['length'], 0, path.name)
                for channel in clip['channels']:
                    times = [f['time'] for f in channel['frames']]
                    self.assertEqual(sorted(times), times, path.name)
                    if clip['length'] == 0: self.assertTrue(all(t == 0 for t in times), path.name)
                    self.assertIn(channel['target'], ['POSITION', 'ROTATION', 'SCALE'])

    def test_data_parser_does_not_evaluate_unexpected_code(self):
        with self.assertRaises(ValueError): number('System.exit(0)')
        with self.assertRaises(ValueError):
            geometry('public static LayerDefinition createBodyLayer() { Runtime.getRuntime().exec("bad"); }')


if __name__ == '__main__': unittest.main()
