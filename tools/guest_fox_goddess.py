"""Sumire's crossed silk wrap, shrine ornament and nine brush-shaped tails."""
import math

import numpy as np
from PIL import Image

from guest_portrait_models import TAU, bezier, unit
from guest_skins import rgb


def paint(atlas, dyes, skin, boxes):
    silk, ivory, plum, gold, _ = map(rgb, dyes)
    for region, (ox, oy, width, height) in boxes.items():
        row, col = np.mgrid[:height, :width]
        angle = (col / (width - 1) - .5) * TAU
        y = row * 24.1 / (height - 1)
        cloth = np.empty((height, width, 3), dtype=float)
        cloth[:] = silk
        if region == "torso":
            front = np.cos(angle) > 0
            neckline = 2.0 + 2.0 * np.maximum(0, 1 - abs(angle) / .85)
            cloth[(y < 1.90) | (front & (y < neckline))] = skin
            diagonal = 4.08 + 2.60 * np.sin(angle)
            lapel = front & (y >= neckline) & (y > 1.95)
            cloth[lapel & (abs(y - diagonal) < .32)] = ivory
            cloth[lapel & (abs(y - diagonal - .32) < .075)] = gold
            cloth[(y > 6.85) & (y < 9.4)] = plum
            cloth[(abs(y - 7.03) < .09) | (abs(y - 9.17) < .09)] = gold
            cloth[y >= 9.4] = plum
        elif region == "arm":
            cloth[:] = skin
            cuff = 6.1 + .40 * np.cos(angle)
            cloth[(y > cuff) & (y < 11.75)] = silk
            cloth[(abs(y - cuff) < .10) | (abs(y - 11.55) < .12)] = gold
            cloth[(y > 10.75) & (y < 11.35)] = ivory
        else:
            cloth[:] = plum
            stocking = 15.35 + .32 * np.cos(angle)
            cloth[(y > 13) & (y < stocking)] = skin
            cloth[(abs(y - stocking) < .13) | (abs(y - stocking - .38) < .06)] = gold
            cloth[y > 20.5] = rgb("513244")
            cloth[(abs(y - 20.55) < .10) | (abs(y - 21.12) < .06)] = silk
        sheen = np.cos(3 * angle + y / 5) * 2.7 + np.cos(row * .8) * .65
        atlas.paste(Image.fromarray(np.uint8(np.clip(cloth + sheen[..., None], 0, 255))), (ox, oy))


def fur_swatch(width, height):
    v, u = np.mgrid[:height, :width]
    u = u / (width - 1) * TAU
    v = v / (height - 1)
    strand = u + .085 * np.sin(v * 7 + u)
    edge = v + .045 * np.sin(5 * strand) + .024 * np.sin(11 * strand)
    stops = [0, .32, .57, .72, .82, .91, 1]
    colors = np.array([rgb(h) for h in ("49304f", "63416d", "856187", "ae88a0",
                                         "d9bdc1", "f3dfd2", "fff0d9")])
    base = np.stack([np.interp(edge, stops, channel) for channel in colors.T], axis=-1)
    stroke = (np.cos(9 * strand + .6 * np.sin(2 * u)) + .6 * np.cos(17 * strand)) * 4
    return Image.fromarray(np.uint8(np.clip(base + stroke[..., None], 0, 255)))


def tails(rig):
    # Three alternating depths leave separate tips readable in front and profile.
    theta = np.arange(12) * TAU / 12
    for index in range(-4, 5):
        fraction = abs(index) / 4
        side = np.sign(index)
        angle = math.radians(index * 19)
        tip = np.array([11.7 * math.sin(angle), 5.0 - 11.9 * math.cos(angle),
                        5.2 + (abs(index) % 3) * 1.35])
        tip += [1.2 * math.sin(index * 1.8 + .6), .85 * math.sin(index * 2.0), .55 * math.cos(index)]
        root = np.array([index * .22, 9.65, 1.40])
        path = [root, root + [side * (2 + 2 * fraction), 5.0, 4.2],
                tip + [side * (2.7 + fraction), 5.2, 1.9], tip]
        rings = []
        for t in np.linspace(0, 1, 17):
            point = bezier(path, t)
            tangent = unit(bezier(path, min(1, t + .002)) - bezier(path, max(0, t - .002)))
            across = unit(np.cross(tangent, [0., 0., 1.]))
            depth = unit(np.cross(across, tangent))
            radius = .04 + .36 * (1 - t) + 1.52 * math.sin(math.pi * t) ** .82
            rings.append(point + radius * (np.sin(theta)[:, None] * across -
                                           .84 * np.cos(theta)[:, None] * depth))
        rig.grid("body", "lens", rings)


def accessories(rig, parts, ring, hp, hair_front):
    from guest_roblox_portraits import envelope, surface
    tails(rig)
    # A split overdress curves around the hip and opens over the plum-lined shorts.
    under = np.concatenate([surface(parts[name]) for name in ("body", "left_leg", "right_leg")])
    for bone, start, end in (("left_leg", .74, math.pi - .03),
                             ("right_leg", -math.pi + .03, -.56)):
        theta = np.linspace(start, end, 20)
        pivot = np.asarray(parts[bone]["pose"])
        rows = []
        for t in np.linspace(0, 1, 13):
            y = 9.22 + 6.0 * t
            row = envelope(under, y, theta, .16 + .31 * t, (0, -.13))
            row[:, 1] += t ** 2 * (.7 - .85 * np.cos(theta))
            rows.append(np.vstack([row, row[::-1] * [.992, 1, .992]]) - pivot)
        rig.grid(bone, "coat", rows, caps=False)
        rig.grid(bone, "trim", np.array(rows[-2:]) * [1.009, 1, 1.009], caps=False)
    for sign in (-1, 1):
        anchor = ring(8.1, .16)[0]
        cord = [anchor + [sign * x, y, z] for x, y, z in
                ((.04, 0, -.11), (.7, -.35, -.17), (1.02, -.04, -.06), (.09, .04, -.10))]
        rig.cord("body", "gold", cord, .085)
    knot = ring(8.1, .22)[0]
    rig.orb("body", "gold", knot, (.22, .22, .15))
    # Five-petal camellia and two unequal bell chains, all following the head pivot.
    x, y = -3.38, -4.35
    surface_z = hair_front(x, y)
    pin = hp(x, y, (-2.57 if surface_z is None else surface_z) - .18)
    for a in np.arange(5) * TAU / 5:
        rig.orb("headwear", "coat", pin + [.34 * np.sin(a), .34 * np.cos(a), -.08], (.34, .32, .16), 9)
    rig.orb("headwear", "gold", pin + [0, 0, -.24], (.20, .20, .13))
    for dx, length in ((-.33, 1.48), (.24, .97)):
        end = pin + [dx, length, .06]
        rig.cord("headwear", "gold", [pin, pin + [dx, .42, 0], end], .058)
        rig.orb("headwear", "gold", end, (.17, .23, .15), 9)
