"""Check shipped pixels, timing and loop boundaries through the production writers."""
import json
from pathlib import Path
import unittest

from PIL import Image

import aged_wood
import petro_textures as painter
from petro import FLUIDS, GASES
import process_art as art

ROOT = Path(__file__).resolve().parents[1]/"src/main/resources/assets/jugcraft/textures"


class MaterialArtTests(unittest.TestCase):
    def pixels(self, expected, path):
        with Image.open(path) as image:
            self.assertEqual(image.size, expected.size, path)
            self.assertEqual(image.convert("RGBA").tobytes(), expected.tobytes(), path.name)

    def test_icons(self):
        icons = {"cola":painter.cola(), "glucose_syrup":painter.glucose_syrup(),
                 "control_rod_assembly":painter.control_rod_assembly()}
        for name in art.LIQUID:
            icons[name+"_bucket"]=painter.bucket(FLUIDS[name]["colors"],name=name)
        self.assertEqual(len({im.tobytes() for im in icons.values()}),len(icons))
        for name,img in icons.items():
            self.assertEqual(img.size,(16,16))
            self.assertEqual(set(img.getchannel("A").tobytes()),{0,255})
            self.pixels(img,ROOT/"item"/(name+".png"))

    def test_loops(self):
        for name in art.GAS | art.LIQUID:
            gas = name in art.GAS
            colors=(GASES if gas else FLUIDS)[name]["colors"]
            for flow in ([False] if gas else [False,True]):
                frames=(painter.flowing if flow else painter.still)(colors,42,name=name)
                self.assertEqual(len(frames),16)
                self.assertEqual(len({im.tobytes() for im in frames}),16,name)
                self.assertEqual(frames[0].tobytes(),art.surface(name,16,flow).tobytes(),name)
                strip=Image.new("RGBA",(16,256))
                for i,im in enumerate(frames):
                    strip.paste(im,(0,i*16))
                path=ROOT/"block"/(name+("_flow.png" if flow else "_still.png"))
                self.pixels(strip,path)
                timing=json.loads(path.with_suffix(".png.mcmeta").read_bytes())["animation"]
                self.assertEqual(timing["frametime"],4 if gas else 2 if flow else 3)

    def test_maple_and_pine(self):
        for wood in ("pine","maple"):
            with Image.open(ROOT/"block"/(wood+"_planks.png")) as img:
                self.pixels(aged_wood.texture(wood,img),ROOT/"block"/("aged_"+wood+"_planks.png"))
