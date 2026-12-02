from pathlib import Path
import sys
import unittest

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))
import agriculture
import wood_style


class WinterCanopyTests(unittest.TestCase):
    def test_saved_winter_states_keep_a_full_coloured_canopy(self):
        directory = ROOT / "src/main/resources/assets/jugcraft/textures/block"
        generated = wood_style.wood_textures()
        for tree, info in agriculture.TREES.items():
            if not info.get("season"):
                continue
            looks = agriculture.leaf_looks(tree)
            for texture in looks["bare"]:
                with self.subTest(tree=tree, texture=texture):
                    with Image.open(directory / (texture + ".png")) as source:
                        winter = source.convert("RGBA")
                    summer = generated["block", info["leaves"]]
                    self.assertEqual(winter.size, (16, 16))
                    self.assertGreater(sum(bool(v) for v in winter.getchannel("A").tobytes()), 200)
                    if texture.endswith("_bare"):
                        self.assertEqual(winter.getchannel("A").tobytes(), summer.getchannel("A").tobytes())
                        self.assertNotEqual(winter.tobytes(), summer.tobytes())
                        for suffix in (("", "_unripe", "_ripe") if "fruit" in info else ("",)):
                            name = texture + suffix
                            with Image.open(directory / (name + ".png")) as packed:
                                self.assertEqual(packed.convert("RGBA").tobytes(), generated["block", name].tobytes())
