"""Native models and recipes for the owner's JUGANISM WEAPONS expansion."""
import json

from model_writer import close_open_faces, separate_coplanar

DEVICES = ('meka_bow', 'meka_tana', 'meka_gun', 'magnetizer')
PARTS = ('bow_limb', 'bow_riser', 'katana_blade', 'fiber_optic_glass')
UNITS = {
    'arrowenergy': 'Energy Arrows', 'autofire': 'Auto Fire', 'drawspeed': 'Draw Speed',
    'gravitydampener': 'Gravity Dampener', 'arrowvelocity': 'Arrow Velocity',
    'attackamplification': 'Advanced Attack Amplification', 'looting': 'Looting', 'sweeping': 'Sweeping',
}
ITEMS = (*PARTS, *DEVICES, *(f'module_{key}_unit' for key in UNITS))
PREFIX = 'mekaweapons:'


def labels():
    return {'entity.jugcraft.meka_arrow': 'Energy Arrow', **{'item.jugcraft.' + key: value for key, value in {
        'bow_limb': 'Fiberglass Bow Limb', 'bow_riser': 'Bow Riser', 'katana_blade': 'Katana Blade',
        'fiber_optic_glass': 'Fiber Optic Glass', 'meka_bow': 'Meka-Bow', 'meka_tana': 'Meka-Tana',
        'meka_gun': 'Meka-Gun', 'magnetizer': 'Wireless Charger (Magnetizer)',
        **{f'module_{key}_unit': label + ' Unit' for key, label in UNITS.items()}
    }.items()}}


def models(pack, assets):
    pack.texture(PREFIX + 'entity/meka_arrow')
    root = pack.art['mekaweapons'] / 'models/item'

    def sprite(key):
        result = {'type': 'minecraft:model', 'model': 'jugcraft:item/' + key}
        if key in DEVICES or key.startswith('meka_bow_pulling_'):
            result['tints'] = [{'type': 'minecraft:dye', 'default': 16777215}]
        return result

    def bake(key):
        supplied = json.loads(pack.read(root / (key + '.json')))
        for field in ('groups', 'format_version', 'texture_size'):
            supplied.pop(field, None)
        for slot, name in supplied['textures'].items():
            supplied['textures'][slot] = pack.texture(name)
        if 'elements' in supplied:
            if key == 'meka_gun':
                supplied['textures']['particle'] = '#6'
                # Two small fittings sample a repeated tile. Atlas sprites cannot address the next tile.
                for part in supplied['elements']:
                    for face in part['faces'].values():
                        u, v, end, bottom = face['uv']
                        if u >= 16 and end > 16:
                            face['uv'] = [u - 16, v, end - 16, bottom]
            if key == 'meka_tana':
                # The supplied pose places the entire blade outside a narrow first-person viewport.
                for side, yaw in (('right', 90), ('left', -90)):
                    supplied['display'][f'firstperson_{side}hand'] = {
                        'rotation': [-26, yaw, 0], 'translation': [-1, 12.5, -4], 'scale': [.93, .93, .93]}
            separate_coplanar(supplied['elements'])
            close_open_faces(supplied['elements'])
        legacy = supplied.pop('overrides', [])
        pack.put(assets / ('models/item/' + key + '.json'), supplied)
        return legacy

    for key in ITEMS:
        legacy = bake(key)
        model = sprite(key)
        if key == 'meka_bow':
            # The three drawn poses advance relative to the installed Draw Speed units.
            entries = []
            for i, step in enumerate(legacy):
                pose = f'meka_bow_pulling_{i}'
                assert step['model'] == PREFIX + 'item/' + pose
                bake(pose)
                entries.append({'threshold': step['predicate'].get('mekanism:pull', 0), 'model': sprite(pose)})
            assert len(entries) == 3
            model = {'type': 'minecraft:condition', 'property': 'minecraft:using_item', 'on_false': model,
                     'on_true': {'type': 'minecraft:range_dispatch', 'property': 'jugcraft:meka_draw',
                                 'fallback': entries[0]['model'], 'entries': entries[1:]}}
        definition = {'model': model}
        if key in DEVICES:
            # Spending or receiving JE while using a weapon must not lower the player's hand each tick.
            definition['hand_animation_on_swap'] = False
        pack.put(assets / f'items/{key}.json', definition)


def recipes(pack, data, ingredient, condition):
    root = pack.weapons / 'data/mekaweapons/recipe'
    seen = set()
    for path in sorted(root.glob('*.json')):
        src = json.loads(pack.read(path))
        key = src['result']['id'].removeprefix(PREFIX)
        assert key in ITEMS and key not in seen and src['type'] == 'minecraft:crafting_shaped'
        seen.add(key)
        pattern = src['pattern']
        if key == 'bow_limb':
            # The source has one short row. Preserve the diagonal of string and glass.
            assert pattern == ['   ', 's', ' g ']
            pattern = ['s ', ' g']
        elif key == 'bow_riser':
            pattern = pattern[1:]
        parts = {k: ingredient(v) for k, v in src['key'].items()}
        gates = condition('machines')
        if key.startswith('module_') or key in DEVICES[:3]:
            gates += condition('uranium')
        if key.startswith('module_'):
            gates += condition('tin')
        if key == 'module_attackamplification_unit':
            gates += condition('lead')
        guarded = key in DEVICES or key.startswith('module_')
        pack.put(data / f'recipe/juganism/weapons/{key}.json', {
            'fabric:load_conditions': gates,
            'type': 'jugcraft:empty_parts' if guarded else 'minecraft:crafting_shaped',
            'pattern': pattern, 'key': parts, 'result': {'id': 'jugcraft:' + key, 'count': 1}})
    assert seen == set(ITEMS)
