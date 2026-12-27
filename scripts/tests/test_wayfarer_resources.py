"""Check the offline Wayfarer catalog against the exported server and shared resources."""
import json
from pathlib import Path
import sys
import unittest

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools'))
import wayfarer_registry as wayfarer

RES = ROOT / 'src/main/resources'
ASSETS = RES / 'assets/jugcraft'


class WayfarerResources(unittest.TestCase):
    def test_server_items_and_block_only_states(self):
        live = set(json.loads((ROOT / 'docs/audits/survival-item-registry.json').read_bytes()))
        self.assertFalse({'jugcraft:' + k for k in wayfarer.ITEMS} - live)
        self.assertFalse({'jugcraft:' + k for k in wayfarer.BLOCKS - wayfarer.ITEMS} & live)
        for block in wayfarer.BLOCKS:
            self.assertTrue((ASSETS / 'blockstates' / (block + '.json')).is_file(), block)
        self.assertFalse(set(wayfarer.FEATURE) - wayfarer.ITEMS)

    def test_reapplying_shared_labels_and_tags_preserves_packaged_data(self):
        def check(path, value):
            self.assertEqual(json.loads(path.read_bytes()), value, path)
        wayfarer.merge_resources(RES, check)

    def test_model_uv_sheets_keep_their_exact_dimensions(self):
        for key, expected in wayfarer.MODEL_SHEETS.items():
            with Image.open(ASSETS / 'textures' / (key.split(':')[1] + '.png')) as image:
                self.assertEqual(expected, image.size, key)
