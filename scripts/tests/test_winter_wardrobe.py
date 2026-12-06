"""Check the packed winter garments, two seller catalogs and the additive square revision."""
import gzip
import json
from pathlib import Path
import sys
import unittest

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/"tools"))
import tailor_shop
from town_wayfinding import SHOP_LINES
import winter_costumes
import winter_wardrobe as wardrobe


class WardrobeTests(unittest.TestCase):
    def test_equipment_and_costume_layers_resolve(self):
        assets = wardrobe.ASSETS
        outfits=json.loads((assets/"costumes.json").read_text(encoding="utf8"))
        sprites=set()
        with Image.open(wardrobe.FUR) as fur:
            for key in wardrobe.STOCK:
                with self.subTest(key=key):
                    icon=Image.open(assets/"textures/item"/(key+".png"))
                    self.assertEqual(icon.tobytes(), wardrobe.icon(key,fur).tobytes())
                    self.assertIsNotNone(icon.getbbox())
                    sprites.add(icon.tobytes())
                    if key in wardrobe.COSTUMES:
                        geometry,image=winter_costumes.outfit(key)
                        self.assertEqual(outfits[key],geometry)
                        packed=Image.open(assets/"textures/entity/costume"/(key+".png"))
                        self.assertEqual(packed.tobytes(), image.tobytes())
                        self.assertEqual(set(piece["part"] for piece in geometry["pieces"]),
                              {"body"} if key=="candy_cane_scarf" else {"head","body","left_arm","right_arm","left_leg","right_leg"})
                    else:
                        layer="humanoid_leggings" if key.endswith("_pants") else "humanoid"
                        eq=json.loads((assets/"equipment"/(key+".json")).read_text())
                        self.assertEqual(eq,{"layers":{layer:[{"texture":"jugcraft:"+key}]}})
                        packed=Image.open(assets/"textures/entity/equipment"/layer/(key+".png"))
                        self.assertEqual(packed.tobytes(),wardrobe.equipment(key,fur).tobytes())
        for key in winter_costumes.DETAILS:
            geometry,image=winter_costumes.outfit(key)
            self.assertEqual(outfits[key],geometry)
            self.assertEqual(image.tobytes(),Image.open(assets/"textures/entity/costume"/(key+".png")).tobytes())
        self.assertEqual(len(sprites),26)

    def test_seller_catalogs_and_tagged_costumes(self):
        data=ROOT/"src/main/resources/data/jugcraft"
        shops=json.loads((data/"town/shops.json").read_text())["shops"]
        for name,expected in (("western_tailor",25),("square_haberdasher",4)):
            stock=[(a["item"],a["count"],a["price"]) for a in shops[name]["sells"]]
            self.assertEqual(stock,[tuple(row) for row in wardrobe.offers(name)])
            self.assertEqual(len(set(stock)),expected)
        for tag in ("costume_hats","trick_or_treat_costumes"):
            values=json.loads((data/"tags/item"/(tag+".json")).read_text())["values"]
            self.assertTrue(all("jugcraft:"+key in values for key in wardrobe.COSTUMES))

    def test_building_revisions_only_touch_their_authorised_cells(self):
        town=ROOT/"src/main/resources/data/jugcraft/town"
        previous=json.loads(gzip.decompress((town/"revisions/4.json.gz").read_bytes()))
        actual=json.loads(gzip.decompress((town/"town.json.gz").read_bytes()))
        reserved={tuple(cell[:3]) for site in previous["sites"] for cell in site["blocks"]}
        self.assertFalse(reserved & tailor_shop.square().keys())
        self.assertEqual(len(tailor_shop.square()),61)
        tailor_shop.add_to_blueprint(previous)
        # Later counter service changed only the lettering at these three posts.
        changes={(41,3,93):'baker', (55,3,93):'innkeeper', (93,3,121):'innkeeper'}
        for sign in previous['signs']:
            role=changes.pop(tuple(sign['pos']),None)
            if role:
                sign['lines']=SHOP_LINES[role]
        self.assertFalse(changes)
        self.assertEqual(actual,previous)
        expected=tailor_shop.western()
        self.assertEqual(expected,tailor_shop.read("western_wardrobe"))
        cells={tuple(row[:3]) for row in expected["changes"]}
        self.assertEqual(len(cells),225)
        for name in ("western_apartment_lobbies","western_frontages"):
            self.assertFalse(cells.intersection(tuple(r[:3]) for r in tailor_shop.read(name)["changes"]))