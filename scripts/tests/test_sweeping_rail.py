"""Reassemble both track sizes from shipped models. Detect seams, double faces and drift."""
import json
import math
from pathlib import Path
import sys
import unittest

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))
import sweeping_rail

ASSETS = ROOT / "src/main/resources/assets/jugcraft"


class SweepingRailArtTests(unittest.TestCase):
    def test_shipped_quadrants_cover_each_steel_pixel_exactly_once(self):
        variants = json.loads((ASSETS / "blockstates/sweeping_rail.json").read_bytes())["variants"]
        pieces = list(sweeping_rail.pieces())
        self.assertEqual(len(variants), 4 * (9 + 17))
        for n in (5, 9):
            layers = [set(), set()]
            cells = []
            for i, piece in enumerate(pieces):
                size, x, z, _, _ = piece
                if size != n:
                    continue
                cells.append((x, z))
                name = f"block/sweeping_rail_{i}"
                for turn, facing in enumerate(("north", "east", "south", "west")):
                    entry = variants[f"piece={i},facing={facing}"]
                    self.assertEqual((entry["model"], entry.get("y", 0)), ("jugcraft:" + name, turn * 90))
                model = json.loads((ASSETS / "models" / (name + ".json")).read_bytes())
                for j, generated in enumerate(sweeping_rail.paint(piece)):
                    element = model["elements"][j]
                    self.assertEqual((element["from"][::2], element["to"][::2]), ([-8, -8], [24, 24]))
                    face = element["faces"]["up"]
                    self.assertEqual(face["uv"], [0, 0, 16, 16])
                    texture = model["textures"][face["texture"][1:]].removeprefix("jugcraft:")
                    with Image.open(ASSETS / "textures" / (texture + ".png")) as image:
                        pixels = image.convert("RGBA")
                    self.assertEqual(pixels.size, (64, 64))
                    self.assertEqual(pixels.tobytes(), generated.tobytes(), texture)
                    for v in range(64):
                        for u in range(64):
                            if pixels.getpixel((u, v))[3]:
                                point = (x * 32 + u - 16, z * 32 + v - 16)
                                self.assertNotIn(point, layers[j], (name, point))
                                layers[j].add(point)
            self.assertEqual(len(set(cells)), n * 2 - 1)
            self.assertEqual((cells[0], cells[-1]), ((0, 0), (n - 1, n - 1)))
            # Inspect the whole square independently of the generator's angular cuts.
            # A thin continuous core on each rail must survive every cell boundary.
            for u in range(32 * n):
                for v in range(32 * n):
                    radius = math.hypot(n - (u + .5) / 32, (v + .5) / 32)
                    if abs(abs(radius - (n - .5)) - .331) < .05:
                        self.assertIn((u, v), layers[1], (n, u, v))
            for layer in layers:
                self.assertTrue(layer and all(0 <= a < n * 32 and 0 <= b < n * 32 for a, b in layer))

    def test_tool_icon_is_native_scale(self):
        with Image.open(ASSETS / "textures/item/rail_bender.png") as image:
            self.assertEqual(image.size, (16, 16))
            self.assertEqual(image.convert("RGBA").tobytes(), sweeping_rail.tool().tobytes())


if __name__ == "__main__":
    unittest.main()
