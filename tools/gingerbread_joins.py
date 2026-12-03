"""Neighbour-shaped art for the gingerbread storefront. Local west/east/up/down use bits 1, 2, 4, 8."""
from PIL import Image, ImageDraw

WEST, EAST, UP, DOWN = 1, 2, 4, 8


def biscuit_face(mask, stamp):
    # The north face maps the left of the sprite to the east (+X) edge of the model.
    left, right = bool(mask & EAST), bool(mask & WEST)
    top, bottom = bool(mask & UP), bool(mask & DOWN)
    tile = Image.new("RGB", (32, 32), "#bc743d")
    draw = ImageDraw.Draw(tile)
    for x, y in ((4, 5), (26, 2), (2, 23), (29, 27), (11, 1), (27, 12), (6, 29), (1, 9)):
        draw.line((x, y, x + 1, y), fill="#d9904d")
        draw.point((x, y + 1), fill="#a86234")
    tile.paste(stamp.crop((6, 6, 27, 27)), (6, 6))

    # Icing lozenges start at the snowflake tips and meet their mirror at each joined seam.
    for joined, stem, berries in (
        (left, [(7, 16), (3, 13), (0, 16)], [(4, 18), (2, 19)]),
        (right, [(25, 16), (28, 13), (31, 16)], [(27, 18), (29, 19)]),
        (top, [(16, 7), (13, 3), (16, 0)], [(18, 4), (19, 2)]),
        (bottom, [(16, 25), (13, 28), (16, 31)], [(18, 27), (19, 29)]),
    ):
        if joined:
            draw.line([(x, y + 1) for x, y in stem], fill="#985733")
            draw.line(stem, fill="#ffe6b7")
            draw.line(berries, fill="#853b36")

    # A single toasted crust follows the outline of the wall. Through joints have no border.
    for distance, color in enumerate(("#77432b", "#d59550", "#ebad6a")):
        if not left:
            draw.line((distance, 0, distance, 31), fill=color)
        if not right:
            draw.line((31-distance, 0, 31-distance, 31), fill=color)
        if not top:
            draw.line((0, distance, 31, distance), fill=color)
        if not bottom:
            draw.line((0, 31-distance, 31, 31-distance), fill=color)
    return tile


def window_glass():
    # Periodic stained-sugar lattice, with half and quarter sweets at the edges.
    tile = Image.new("RGBA", (32, 32), (249, 213, 157, 43))
    draw = ImageDraw.Draw(tile)
    for dx in (-32, 0, 32):
        for dy in (-32, 0, 32):
            def line(points, color):
                draw.line([(x + dx, y + dy) for x, y in points], fill=color)
            line([(0, 16), (16, 0), (32, 16), (16, 32), (0, 16)], (153, 99, 53, 125))
            line([(0, 17), (16, 1), (31, 16)], (255, 222, 151, 111))
            for x, y, rad, dark, fill, light in (
                (16, 16, 5, (155, 45, 61, 187), (225, 76, 79, 170), (255, 178, 134, 201)),
                (0, 0, 4, (58, 115, 105, 174), (92, 169, 137, 152), (184, 228, 169, 184)),
                (16, 0, 3, (175, 103, 43, 190), (233, 166, 66, 164), (255, 221, 139, 194)),
                (0, 16, 3, (67, 130, 135, 165), (122, 194, 176, 144), (191, 234, 195, 188)),
            ):
                cx, cy = x + dx, y + dy
                draw.polygon([(cx, cy-rad), (cx+rad, cy), (cx, cy+rad), (cx-rad, cy)], fill=dark)
                draw.polygon([(cx, cy-rad+1), (cx+rad-1, cy), (cx, cy+rad-1), (cx-rad+1, cy)], fill=fill)
                draw.line((cx-rad+2, cy, cx, cy-rad+2), fill=light)
    for x, y in ((6, 10), (19, 10), (21, 25), (8, 22)):
        draw.line((x, y, x + 2, y - 2), fill=(255, 249, 217, 125))
    return tile


def biscuit_model(mask):
    boxes = [((0, 0, 14.35), (16, 16, 16), {"*": "biscuit", "north": "stamp!"})]
    x0 = 0 if mask & WEST else 1
    x1 = 16 if mask & EAST else 15
    y0 = 0 if mask & DOWN else 1.5
    y1 = 16 if mask & UP else 14.5
    for visible, a, b in (
        (not mask & WEST, (.75, y0, 14.02), (1.4, y1, 14.36)),
        (not mask & EAST, (14.6, y0, 14.02), (15.25, y1, 14.36)),
        (not mask & DOWN, (x0, .82, 14), (x1, 1.5, 14.36)),
        (not mask & UP, (x0, 14.5, 14), (x1, 15.18, 14.36)),
    ):
        if visible:
            boxes.append((a, b, "icing"))
    return boxes


def window_model(mask):
    # Glass occupies the entire opening, including behind the rim, to keep its UVs continuous.
    boxes = [((0, 0, 7.85), (16, 16, 8.15), {"north": "sugar!", "south": "sugar!"})]
    low = 0 if mask & DOWN else 1.4
    high = 16 if mask & UP else 14.6
    for side, a, b in (
        (WEST, (0, low, 6), (1.4, high, 10)),
        (EAST, (14.6, low, 6), (16, high, 10)),
        (DOWN, (0, 0, 6), (16, 1.4, 10)),
        (UP, (0, 14.6, 6), (16, 16, 10)),
    ):
        if not mask & side:
            boxes.append((a, b, "biscuit"))
    for z in (5.82, 9.94):
        x0 = 0 if mask & WEST else 1
        x1 = 16 if mask & EAST else 15
        for side, a, b in (
            (WEST, (.8, low, z), (1.25, high, z+.24)),
            (EAST, (14.75, low, z), (15.2, high, z+.24)),
            (DOWN, (x0, .85, z), (x1, 1.3, z+.24)),
            (UP, (x0, 14.7, z), (x1, 15.15, z+.24)),
        ):
            if not mask & side:
                boxes.append((a, b, "icing"))
    return boxes


def connected_facades(paint, custom_model, biscuit, frosting, texture, stamp):
    paint("joined_sugar_glass", window_glass())
    base = {"particle": biscuit, "biscuit": biscuit, "icing": frosting}
    for mask in range(1, 16):
        name = f"joined_biscuit_{mask}"
        paint(name, biscuit_face(mask, stamp))
        custom_model(f"gingerbread_storefront/biscuit_{mask}", biscuit_model(mask), {**base, "stamp": texture + name}, mask)
        custom_model(f"gingerbread_storefront/window_{mask}", window_model(mask), {
            **base, "sugar": {"sprite": texture + "joined_sugar_glass", "force_translucent": True},
        }, mask)

