import json
import math
import sys
import unittest
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))
import geo_preview
import winter_vehicles as design


class WinterVehicleModelTests(unittest.TestCase):
    def test_packed_models_seats_and_ground(self):
        for vehicle, height, seat_z in ((design.motorbike(), 14, 1), (design.snowmobile(), 13, 3)):
            with self.subTest(vehicle=vehicle.name):
                geo, clips = vehicle.files()
                path = design.ASSETS / "geckolib"
                self.assertEqual(geo, json.loads((path / f"models/entity/{vehicle.name}.geo.json").read_text()))
                self.assertEqual(clips, json.loads((path / f"animations/entity/{vehicle.name}.animation.json").read_text()))
                points = [point * 16 for face, _ in geo_preview.quads(geo, {}) for point in face]
                ground = min(point[1] for point in points)
                self.assertGreaterEqual(ground, 0)
                self.assertLess(ground, .06)
                self.assertLess(min(point[2] for point in points), -17)
                self.assertGreater(max(point[2] for point in points), 17)
                self.assertLess(vehicle.bones["steering"]["pivot"][2], seat_z)
                tops = []
                for box in vehicle.bones["body"]["cubes"]:
                    x, y, z = box["origin"]
                    w, h, depth = box["size"]
                    if "rotation" not in box and x <= 0 <= x + w and z <= seat_z <= z + depth:
                        tops.append(y + h)
                self.assertAlmostEqual(max(tops), height, delta=.02)
                with Image.open(design.ASSETS / f"textures/entity/{vehicle.name}.png") as sheet:
                    self.assertEqual(sheet.tobytes(), design.paint(vehicle.used).tobytes())
                with Image.open(design.ASSETS / f"textures/item/{vehicle.name}_kit.png") as kit:
                    self.assertEqual(kit.size, (16, 16))
                    render = design.render_vehicle(vehicle, design.paint(vehicle.used), -58, 12, (153, 91))
                    self.assertEqual(kit.convert("RGBA").tobytes(), design.inventory_sprite(render).tobytes())
                    self.assertGreater(kit.getchannel("A").histogram()[255], 70)

    def test_every_track_shoe_travels_to_the_next_shoe_without_a_loop_jump(self):
        for vehicle, loops in ((design.motorbike(), ("front", "rear")), (design.snowmobile(), ("rear",))):
            clips = vehicle.files()[1]["animations"]
            self.assertEqual(set(clips), {"idle", "drive", "reverse"})
            self.assertEqual(set(vehicle.drive), set(clips["reverse"]["bones"]))
            self.assertLessEqual(vehicle.drive.keys(), vehicle.bones.keys())
            for name in loops:
                with self.subTest(vehicle=vehicle.name, track=name):
                    shoes = sorted(key for key in vehicle.bones if key.startswith(name + "_shoe_"))
                    self.assertGreater(len(shoes), 15)
                    for key, following in zip(shoes, shoes[1:] + shoes[:1]):
                        pivot = vehicle.bones[key]["pivot"]
                        next_pivot = vehicle.bones[following]["pivot"]
                        motion = vehicle.drive[key]["position"][str(design.DRIVE)]
                        self.assertLess(math.dist([a + b for a, b in zip(pivot, motion)], next_pivot), .001)
                        self.assertNotIn(key, vehicle.idle)
                        if pivot[1] < .45 and next_pivot[1] < .45:
                            self.assertGreater(motion[2], 0, "ground-side track shoes move toward the rear")
                        reverse = clips["reverse"]["bones"][key]["position"]
                        for t, position in vehicle.drive[key]["position"].items():
                            self.assertEqual(reverse[str(round(design.DRIVE-float(t),4))], position)

    def test_ski_linkages_share_the_kingpin_and_reach_their_chassis_hardpoints(self):
        vehicle = design.snowmobile()
        self.assertEqual(vehicle.bones["body"]["pivot"], [0,8,2])
        for side, sign in (("left",-1),("right",1)):
            base = vehicle.bones[side+"_ski_steer"]["pivot"]
            for name, x, y, z in (("aft_arm",4.2,6.25,-8.27),("fore_arm",3.9,6.53,-12.5),
                                   ("damper",5.5,8.03,-9.85)):
                link = vehicle.bones[side+"_"+name]
                self.assertEqual(link["pivot"], base)
                delta = [x*sign-base[0], y-base[1], z-base[2]]
                length = math.sqrt(sum(value**2 for value in delta))
                pitch,_,roll = map(math.radians, link["rotation"])
                endpoint = [base[0] + length*math.sin(roll)*math.cos(pitch),
                            base[1] + length*math.cos(roll)*math.cos(pitch),
                            base[2] - length*math.sin(pitch)]
                self.assertLess(math.dist(endpoint, [x*sign,y,z]), .001)

    def test_instruments_and_lens_geometry(self):
        with Image.open(design.ASSETS/"textures/entity/winter_vehicle_instruments.png") as saved:
            self.assertEqual(saved.tobytes(),design.instrument_atlas().tobytes())
            self.assertNotEqual(saved.getpixel((197,12)),saved.getpixel((197,40)),
                                "the R lamp must visibly change when reversing")
            sprites=[saved.crop((2+n*10,105,8+n*10,115)).tobytes() for n in range(10)]
            self.assertEqual(len(set(sprites)),10)
        for vehicle,panel_parent,panel_pitch in ((design.motorbike(),"steering",53),(design.snowmobile(),"body",56)):
            panel=vehicle.bones["instruments"]
            self.assertEqual(panel["parent"],panel_parent)
            self.assertEqual(panel["rotation"],[panel_pitch,0,0])
            self.assertGreater(panel["pivot"][1],vehicle.bones["steering"]["pivot"][1])
            self.assertEqual(vehicle.bones["headlight_glass"]["parent"],panel_parent)
            self.assertEqual(len(vehicle.bones["headlight_glass"]["cubes"]),2)
            self.assertGreater(vehicle.bones["brake_filaments"]["pivot"][2],vehicle.bones["taillight_glass"]["pivot"][2])
            self.assertEqual(len(vehicle.bones["brake_filaments"]["cubes"]),3)
