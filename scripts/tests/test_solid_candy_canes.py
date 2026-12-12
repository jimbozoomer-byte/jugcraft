"""Rebuild the candy finishes away from the source tree and check the shipped data."""
import importlib.util
import shutil
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
spec = importlib.util.spec_from_file_location("solid_candy_canes", ROOT / "tools/solid_candy_canes.py")
candy = importlib.util.module_from_spec(spec)
spec.loader.exec_module(candy)


class SolidCandyTests(unittest.TestCase):
    def test_generated_finishes(self):
        source = candy.RES
        with tempfile.TemporaryDirectory() as tmp:
            res = Path(tmp)
            art = res / "assets/jugcraft"
            data = res / "data/jugcraft"
            (art / "textures/block").mkdir(parents=True)
            originals = candy.ART / "textures/menagerie/cavern/block"
            for src in (candy.ART / "lang/en_us.json",
                        source / "data/minecraft/tags/block/mineable/pickaxe.json",
                        originals / "candy_cane_block.png", originals / "candy_cane_block_top.png"):
                dst = res / src.relative_to(source)
                dst.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(src, dst)
            with patch.multiple(candy, RES=res, ART=art, DATA=data):
                candy.main()

            self.assertEqual(set(candy.BLOCKS), {"red", "white"})
            for name in candy.BLOCKS.values():
                pool, = candy.load(data / "loot_table/blocks" / (name + ".json"))["pools"]
                # In 26.3 a plural conditions list is silently ignored.
                self.assertEqual(pool["condition"], {"type": "minecraft:survives_explosion"})
                self.assertEqual(pool["entries"], [{"type": "minecraft:item", "name": "jugcraft:" + name}])
            for generated in res.rglob("*.json"):
                shipped = source / generated.relative_to(res)
                self.assertEqual(candy.load(generated), candy.load(shipped), str(shipped))
            textures = sorted((art / "textures/block").glob("*.png"))
            self.assertEqual(len(textures), 4)
            for generated in textures:
                shipped = source / generated.relative_to(res)
                with Image.open(generated) as a, Image.open(shipped) as b:
                    self.assertEqual(a.size, b.size)
                    self.assertEqual(a.convert("RGBA").tobytes(), b.convert("RGBA").tobytes(), str(shipped))
