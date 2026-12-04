"""Correct the supplied Crafted end meshes while preserving already placed couch states."""
import json


def couch_ends(assets):
    folder = assets / "models/crafted/block/couch"
    left, right = (folder / f"{side}.json" for side in ("left", "right"))
    a, b = left.read_bytes(), right.read_bytes()

    def arm_x(model):
        # The tall back and seat span almost the whole block. Only the arm is narrow.
        arms = [e for e in json.loads(model)["elements"] if e["to"][0] - e["from"][0] < 7]
        return sum(e["from"][0] + e["to"][0] for e in arms) / (2 * len(arms))

    if arm_x(a) > 8 > arm_x(b):
        left.write_bytes(b)
        right.write_bytes(a)
    elif not arm_x(a) < 8 < arm_x(b):
        raise ValueError("Expected mirrored Crafted couch arms")
