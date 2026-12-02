"""Inspect the player UVs actually shipped for each ordinary town resident."""
import random
import sys
import unittest
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "tools"))
from town_skins import OUT, SKINS, SKIN_TONES, faces, person


class ResidentSkinTests(unittest.TestCase):
    def test_bare_fingers_and_palms_match_each_resident(self):
        for name, (seed, outfit) in SKINS.items():
            if name == "park_mime":  # costume gloves
                continue
            with self.subTest(name=name), Image.open(OUT / f"{name}.png") as packed:
                skin = random.Random(seed).choice(SKIN_TONES)
                self.assertEqual(packed.tobytes(), person(seed, outfit, clean=True, bare_hands=True).img.tobytes())
                for arm in ("left_arm", "right_arm"):
                    for face, (u, v, w, h) in faces(arm).items():
                        if face == "top":
                            continue
                        start = 0 if face == "bottom" else 10
                        colour = tuple(int(c * 0.8) for c in skin) if face == "bottom" else skin
                        for y in range(start, h):
                            for x in range(w):
                                self.assertEqual(packed.getpixel((u + x, v + y)), (*colour, 255))
