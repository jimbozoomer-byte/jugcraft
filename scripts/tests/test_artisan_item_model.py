"""Check the Artisan stack preview contract without launching a client or running the full art audit."""
import json
from pathlib import Path
import sys
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / 'tools'))
import artisan_furniture
import check_mod_data as audit


class ArtisanItemModelTests(unittest.TestCase):
    def setUp(self):
        self.path = 'assets/jugcraft/items/artisan_furniture.json'
        self.definition = json.loads((audit.RES / self.path).read_bytes())
        errors = patch.object(audit, 'errors', [])
        self.errors = errors.start()
        self.addCleanup(errors.stop)

    def test_generated_preview_and_registered_codec_match(self):
        self.assertEqual(artisan_furniture.RESOURCES[self.path], self.definition)
        with patch.object(audit, 'model', wraps=audit.model) as references:
            audit.item_models(self.definition['model'], 'artisan_furniture')
            references.assert_called_once_with('minecraft:block/oak_planks')
        self.assertEqual([], self.errors)

    def test_stale_static_preview_wrong_codec_and_malformed_fields_are_rejected(self):
        model = self.definition['model']
        for invalid in (
                {'type': 'minecraft:model', 'model': 'minecraft:block/oak_planks'},
                dict(model, base='minecraft:block/stone'),
                dict(model, base=None),
                dict(model, model={'type': 'jugcraft:wind_generator'}),
                dict(model, model={'type': 'jugcraft:artisan_furniture', 'kind': 'stool'}),
                dict(model, model='jugcraft:artisan_furniture'),
                dict(model, model={'type': []})):
            with self.subTest(invalid=invalid):
                self.errors.clear()
                audit.item_models(invalid, 'artisan_furniture')
                self.assertTrue(self.errors)

    def test_client_bootstrap_and_renderer_id_are_both_required(self):
        read = Path.read_text
        for name, original, replacement in (
                ('JugcraftClient.java', 'ArtisanItemRenderer.register();', '// ArtisanItemRenderer.register();'),
                ('ArtisanItemRenderer.java', '"artisan_furniture"', '"furniture_material"'),
                ('ArtisanItemRenderer.java', 'MapCodec.unit', 'MapCodec.other')):
            def changed(path, *args, **kwargs):
                text = read(path, *args, **kwargs)
                return text.replace(original, replacement) if path.name == name else text
            with self.subTest(name=name, original=original), patch.object(Path, 'read_text', changed):
                self.errors.clear()
                audit.item_models(self.definition['model'], 'artisan_furniture')
                self.assertTrue(any(name[:-5] in message for message in self.errors), self.errors)


if __name__ == '__main__':
    unittest.main()
