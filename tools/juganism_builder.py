"""Import the owner's SCHEMACANNON housing, turret and recipe into the JUGANISM workshop."""
import json
from copy import deepcopy

from model_writer import finish_elements

NAME = 'blueprint_builder'
TURRET = ('turntable', 'cannon_body', 'barrel', 'barrel_inner')


def models(port, assets):
    source = port.art['mekacannon']
    states = json.loads(port.read(source / f'blockstates/{NAME}.json'))['variants']
    variants = {}
    for facing, variant in states.items():
        assert variant['model'] == 'mekacannon:block/' + NAME
        for lit, suffix in [('false', ''), ('true', '_active')]:
            variants[f'{facing},lit={lit}'] = dict(variant, model='jugcraft:block/' + NAME + suffix)
    port.put(assets / f'blockstates/{NAME}.json', {'variants': variants})

    # The supplied case leaves a well for a retracting cannon. Our bearing stays at y=14.
    case = port.block_model(NAME, 'mekacannon')
    case.pop('comment', None)
    case['elements'].append({'name': 'bearing_mount', 'from': [2, 13, 2], 'to': [14, 14, 14],
                             'faces': {'up': {'uv': [2, 2, 14, 14], 'texture': '#top'},
                                       'down': {'uv': [2, 2, 14, 14], 'texture': '#inner'}}})
    finish_elements(case['elements'])
    port.put(assets / f'models/block/{NAME}.json', case)
    active = deepcopy(case)
    active['textures']['lamp'] = port.texture('mekacannon:block/led')
    active['elements'].append({'name': 'status_lamp', 'from': [5.5, 8.5, -.125], 'to': [10.5, 9.875, -.125],
                               'shade': False, 'light_emission': 12,
                               'faces': {'north': {'uv': [0, 0, 16, 16], 'texture': '#lamp', 'cullface': 'north'}}})
    port.put(assets / f'models/block/{NAME}_active.json', active)

    item = json.loads(port.read(source / f'models/item/{NAME}.json'))
    assert item['parent'] == 'mekacannon:block/' + NAME
    # Item rendering has no block entity. Mount the same four baked parts on its casing, facing north.
    item = deepcopy(case)
    for name in TURRET:
        part = port.block_model('turret/' + name, 'mekacannon')
        part['parent'] = 'minecraft:block/block'
        finish_elements(part['elements'])
        port.put(assets / f'models/block/juganism/builder/{name}.json', part)
        for key, texture in part['textures'].items():
            if key != 'particle' and item['textures'].setdefault(key, texture) != texture:
                raise ValueError(f'Conflicting turret texture {key} in {name}')
        for element in part['elements']:
            item['elements'].append(mounted(element))

    # Centre the 24-pixel tall assembly for all inherited block display contexts.
    for element in item['elements']:
        for corner in ('from', 'to'):
            x, y, z = element[corner]
            element[corner] = [round(8 + .8 * offset, 5) for offset in (x - 8, y - 12, z - 8)]
        for face in element['faces'].values():
            face.pop('cullface', None)
    finish_elements(item['elements'])
    port.item(NAME, item)


def mounted(element):
    """Turn local +Z toward the case front, including the top and bottom UVs."""
    opposite = {'north': 'south', 'east': 'west', 'south': 'north', 'west': 'east'}
    part = deepcopy(element)
    x, y, z = part['from']
    x2, y2, z2 = part['to']
    part['from'], part['to'] = [16 - x2, 14 + y, 16 - z2], [16 - x, 14 + y2, 16 - z]
    part['faces'] = {opposite.get(side, side): face for side, face in part['faces'].items()}
    for side in ('up', 'down'):
        face = part['faces'][side]
        face['rotation'] = (face.get('rotation', 0) + 180) % 360
    return part


def recipe(port, data, ingredient, condition):
    source = port.source / 'JUGANISM SCHEMACANNON/data/mekacannon'
    grid = json.loads(port.read(source / f'recipe/{NAME}.json'))
    assert grid['type'] == 'mekanism:mek_data' and grid['result'] == {'id': 'mekacannon:' + NAME, 'count': 1}
    assert grid['key']['S'] == {'item': 'create:schematicannon'}
    # The Blueprint Table is the native plan source. A charged Energy Tablet carries its JE into the machine.
    keys = {k: 'jugcraft:blueprint_table' if k == 'S' else ingredient(v) for k, v in grid['key'].items()}
    port.put(data / f'recipe/juganism/{NAME}.json', {
        'fabric:load_conditions': condition('machines'), 'type': 'jugcraft:energy_cube',
        'category': grid['category'], 'pattern': grid['pattern'], 'key': keys,
        'result': {'id': 'jugcraft:' + NAME, 'count': 1}})
