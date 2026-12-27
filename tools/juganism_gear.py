"""Fit the supplied equipment meshes to Jugcraft's worn layer and vanilla item renderer.

The data file records texture coordinates, mirror bit, origin and dimensions for
each box. Poses are offsets and XYZ angles in radians. Only numeric geometry is
needed at build time. Never execute code from the supplied distribution.
"""
import hashlib
import json
import math
import struct
from pathlib import Path

import armor_models as armor
import juganism_meka
from model_writer import separate_coplanar

BASE = ('scuba_mask', 'scuba_tank', 'free_runners')
PIECES = {
    'free_runners': ('free_runners', 'FreeRunners'),
    'free_runners_armored': ('free_runners', 'FreeRunners', 'ArmoredFreeRunners'),
    'jetpack': ('jetpack', 'Jetpack'),
    'jetpack_armored': ('jetpack', 'Jetpack', 'ArmoredJetpack'),
    'scuba_mask': ('scuba_set', 'ScubaMask'),
    'scuba_tank': ('scuba_set', 'ScubaTank'),
}


def parts(shapes, keys):
    for key in keys:
        for name, spec in shapes[key]['parts'].items():
            pivot = spec['pose'][:3]
            rotation = [math.degrees(v) for v in spec['pose'][3:]]
            for index, (u, v, mirror, x, y, z, w, h, d) in enumerate(spec['boxes']):
                # Thin wing panels have two textured sides and no edge strip on the atlas.
                # Leave the front and back UVs adjacent as in the supplied zero-depth panel.
                skip = () if d else ('top', 'bottom', 'left', 'right')
                # The hidden rear of the mouthpiece extends two texels past the
                # edge of the supplied mask sheet. It sits inside the face.
                if name == 'mouthIntake':
                    skip = ('back',)
                origin = (x + pivot[0], y + pivot[1], z + pivot[2] - (0 if d else .025))
                uv = ()
                if not d:
                    uv = (('front', ((w, 0), (0, 0), (0, h), (w, h))),
                          ('back', ((2*w, 0), (w, 0), (w, h), (2*w, h))))
                part = armor.Part(f'{name}_{index}', origin, (w, h, d or .05), pivot=pivot,
                                  mirror=bool(mirror), rotation=rotation, uvs=uv, skip=skip)
                yield name, part, u, v


def item_model(pieces, size, texture, source, rear):
    # Center the *posed* bounds. Item model X and Y are opposite to the character axes.
    cloud = [point for _, part, _, _ in pieces for point in armor.corners(part)]
    spans = [(min(axis), max(axis)) for axis in zip(*cloud)]
    cx, cy, cz = [(a + b) / 2 for a, b in spans]
    scale = min(1, 15.8 / max(b - a for a, b in spans))
    def convert(p):
        x, y, z = p
        return [round(8 + scale * v, 5) for v in (cx - x, cy - y, z - cz)]

    elements = []
    for _, part, u, v in pieces:
        left = 'east' if part.mirror else 'west'
        right = 'west' if part.mirror else 'east'
        labels = {'front': 'north', 'back': 'south', 'left': left, 'right': right, 'top': 'up', 'bottom': 'down'}
        faces = {}
        w, h, d = part.size
        for face, (a, b, c, e) in armor.face_rects(w, h, 0 if part.uvs else d).items():
            if face in part.skip:
                continue
            if part.mirror:
                a, c = c, a
            if face in ('top', 'bottom'):
                a, c = c, a
            if face == 'top':
                b, e = e, b
            uv = [16*(a+u)/size[0], 16*(b+v)/size[1], 16*(c+u)/size[0], 16*(e+v)/size[1]]
            faces[labels[face]] = {'texture': '#body', 'uv': uv}
        limits = list(zip(convert(part.origin), convert(part.to)))
        element = {'name': part.name, 'from': list(map(min, limits)), 'to': list(map(max, limits)), 'faces': faces}
        if any(part.rotation):
            x, y, z = part.rotation
            element['rotation'] = {'origin': convert(part.pivot),
                                   'x': round(-x, 5), 'y': round(-y, 5), 'z': round(z, 5)}
        elements.append(element)
    separate_coplanar(elements)
    display = source['display']
    display['gui'] = {'rotation': [18, -30 if rear else 150, 0], 'scale': [.9, .9, .9]}
    return {'textures': {'body': 'jugcraft:' + texture, 'particle': '#body'},
            'display': display, 'elements': elements}


def export(importer, assets):
    shapes = json.loads((Path(__file__).parent / 'data/juganism-equipment.json').read_bytes())
    for key, source in shapes.items():
        snapshot = importer.read(importer.core / f'mekanism/client/model/Model{key}.class')
        if hashlib.sha256(snapshot).hexdigest() != source['sha256']:
            raise ValueError(f'Review the new {key} pivots and UVs before regenerating equipment')
    worn = {}
    folder = importer.art['mekanism']
    equipment = dict(PIECES, atomic_disassembler=('atomic_disassembler', 'AtomicDisassembler'),
                     flamethrower=('flamethrower', 'Flamethrower'))
    for item, (atlas, *keys) in equipment.items():
        pixels = importer.read(folder / f'render/{atlas}.png')
        size = struct.unpack('>II', pixels[16:24])
        texture = f'item/juganism/{atlas}'
        importer.put(assets / f'textures/{texture}.png', pixels)
        source = json.loads(importer.read(folder / f'models/item/{item}.json'))
        if item.endswith('_armored'):
            base = item.removesuffix('_armored')
            assert source['parent'] == 'mekanism:item/' + base
            source = json.loads(importer.read(folder / f'models/item/{base}.json'))
        pieces = list(parts(shapes, keys))
        rear = item.startswith('jetpack') or item == 'scuba_tank'
        if item == 'flamethrower':
            model = item_model(pieces, size, texture, source, False)
            display = model['display']
            display['gui'] = {'rotation': [20, 65, 25], 'scale': [.98, .98, .98]}
            display['ground'] = {'translation': [0, 3, 0], 'scale': [.65, .65, .65]}
            display['fixed'] = {'rotation': [0, 90, 0]}
            for hand in ('left', 'right'):
                display[f'firstperson_{hand}hand'] = {'rotation': [0, -165, 0], 'translation': [-2.1, 3.4, -3.1],
                                                       'scale': [.95, .95, .95]}
                display[f'thirdperson_{hand}hand'] = {'rotation': [85, 180, 0], 'translation': [0, 3, 2],
                                                       'scale': [1.28, 1.28, 1.28]}
            for element in model['elements']:
                if element['name'].startswith('Flame_'):
                    element['light_emission'] = 12
            importer.item(item, model)
            continue
        if item == 'atomic_disassembler':
            display = source['display'].copy()
            model = item_model(pieces, size, texture, source, False)
            display['gui'] = {'rotation': [38, 83, 0], 'scale': [.82, .82, .82]}
            for hand in ('left', 'right'):
                display[f'firstperson_{hand}hand'] = {'rotation': [-6, 20, 0], 'translation': [-3.6, 2.9, 0],
                                                       'scale': [.77, .77, .77]}
                display[f'thirdperson_{hand}hand'] = {'rotation': [12, 0, 0], 'translation': [0, 4, 1],
                                                        'scale': [1.24, 1.24, 1.24]}
            model['display'] = display
            for element in model['elements']:
                if element['name'].startswith(('bladeFront', 'bladeBack')):
                    element['light_emission'] = 10
            importer.item(item, model)
            continue
        importer.item(item, item_model(pieces, size, texture, source, rear))
        for name, part, u, v in pieces:
            bone = 'body' if rear else 'head'
            quads = armor.part_quads(part, (u, v), size, texture)
            if atlas == 'free_runners':
                # Original boots are in full player space. Rebase each onto its own moving leg.
                bone = 'left_leg' if name.endswith('L') else 'right_leg'
                for q in quads:
                    for vertex in q['vertices']:
                        vertex[0] = round(vertex[0] + (1.9 if bone == 'left_leg' else -1.9), 4)
                        vertex[1] = round(vertex[1] + 12, 4)
            for q in quads:
                if any(not 0 <= c <= 1 for point in q['vertices'] for c in point[3:]):
                    raise ValueError(f'Out of range UV on {item} {name}')
            layer = 'glass/' if name.startswith('glass') else 'lights/' if 'light' in name.lower() else ''
            worn.setdefault(f'{layer}{item}_{bone}', []).extend(quads)
    juganism_meka.suit(importer, worn)
    juganism_meka.tool(importer, assets)
    importer.put(assets / 'juganism/worn.json', json.dumps(worn, separators=(',', ':')).encode() + b'\n')
