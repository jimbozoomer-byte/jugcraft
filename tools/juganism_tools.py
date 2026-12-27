"""JUGANISM TOOLS. Import the owner's item art, worn layers and equipment recipes."""
import json

MATERIALS = ('lapis_lazuli', 'osmium', 'refined_glowstone', 'refined_obsidian')
SHARED = ('bronze', 'steel')
VANILLA = ('wood', 'stone', 'iron', 'gold', 'diamond', 'netherite')
TOOLS = {'sword': 'swords', 'pickaxe': 'pickaxes', 'axe': 'axes', 'shovel': 'shovels', 'hoe': 'hoes'}
ARMOR = {'helmet': 'head_armor', 'chestplate': 'chest_armor', 'leggings': 'leg_armor', 'boots': 'foot_armor'}
PAXELS = {f'{m}_paxel' for m in (*SHARED, *MATERIALS, *VANILLA)}
SHIELDS = {f'{m}_shield' for m in (*SHARED, *MATERIALS)}
IMPORTED = PAXELS | SHIELDS | {f'{m}_{piece}' for m in (*MATERIALS, *SHARED) for piece in TOOLS} | {
    f'{m}_{piece}' for m in MATERIALS for piece in ARMOR}
SHARED_MODELS = {f'{m}_paxel' for m in (*VANILLA, *SHARED)} | {f'{m}_{p}' for m in SHARED for p in TOOLS}
SHARED_GRIDS = {f'{m}_paxel' for m in (*VANILLA, *SHARED)} | {f'steel_{p}' for p in TOOLS}
NEW_ITEMS = IMPORTED - SHARED_MODELS


def labels():
    return {f'item.jugcraft.{name}': name.replace('_', ' ').title() for name in NEW_ITEMS}


def item_tags():
    # As with Jugcraft's other tools, the canonical vanilla tags are written once in gear.py.
    groups = {}
    for tier in MATERIALS:
        for part, tag in {**TOOLS, **ARMOR}.items():
            groups.setdefault(tag, []).append(f'jugcraft:{tier}_{part}')
        for group in ('axes', 'pickaxes', 'shovels'):
            groups[group].append(f'jugcraft:{tier}_paxel')
    return groups


def tags(table):
    def add(tag, item):
        table.add('item', tag, 'jugcraft:' + item)

    for tool in sorted(PAXELS):
        for tag in ('paxel', 'melee_weapon', 'mining_tool'):
            add('c:tools/' + tag, tool)
    for shield in sorted(SHIELDS):
        add('c:tools/shield', shield)
    for piece in ARMOR:
        add('minecraft:freeze_immune_wearables', 'refined_glowstone_' + piece)
        add('minecraft:piglin_safe_armor', 'refined_glowstone_' + piece)
    for item in sorted(IMPORTED):
        if item == 'gold_paxel' or item.startswith('refined_glowstone_'):
            add('minecraft:piglin_loved', item)


def recipes(pack, data, condition):
    def ingredient(entry):
        if isinstance(entry, list):
            return [ingredient(part) for part in entry]
        if 'tag' in entry:
            return {'c:rods/wooden': 'minecraft:stick', 'c:ingots/iron': 'minecraft:iron_ingot',
                    'c:gems/lapis': 'minecraft:lapis_lazuli'}.get(entry['tag'], '#' + entry['tag'])
        return entry['item'].replace('mekanismtools:', 'jugcraft:')

    for tier in MATERIALS:
        repair = 'minecraft:lapis_lazuli' if tier == 'lapis_lazuli' else '#c:ingots/' + tier
        pack.put(data / f'tags/item/repairs_{tier}_gear.json', dict(values=[repair]))

    folder = pack.toolkit / 'data/mekanismtools/recipe'
    files = sorted(folder.rglob('*.json'))
    assert len(files) == 87
    for path in files:
        rel = path.relative_to(folder)
        row = json.loads(pack.read(path))
        kind = row['type']
        name = row.get('result', {}).get('id', '').removeprefix('mekanismtools:')
        dest = data / 'recipe/juganism/tools' / rel
        if name in SHARED_GRIDS:
            dest = data / f'recipe/{name}.json'
        load = condition('machines') + (condition('tin') if rel.parts[0] == 'bronze' else [])
        if kind == 'mekanismtools:banner_shield':
            pack.put(dest, {'fabric:load_conditions': load, 'type': 'jugcraft:banner_shield'})
            continue
        if kind in ('minecraft:smelting', 'minecraft:blasting'):
            row['ingredient'] = ingredient(row['ingredient'])
            if name.startswith('mekanism:nugget_'):
                row['result']['id'] = 'jugcraft:' + rel.parts[0] + '_nugget'
        else:
            row['result']['id'] = 'jugcraft:' + name
            if kind == 'minecraft:smithing_transform':
                for key in ('base', 'template', 'addition'):
                    row[key] = ingredient(row[key])
            else:
                row['key'] = {k: ingredient(v) for k, v in row['key'].items()}
                if kind == 'mekanismtools:paxel' or name in SHIELDS:
                    row['type'] = 'jugcraft:tool_assembly'
                if name not in IMPORTED or name in SHARED_MODELS - SHARED_GRIDS:
                    # Jugcraft already provides the bronze hand tools and both knight sets.
                    # Fail if either grid changes instead of registering a second recipe.
                    existing = json.loads((data / f'recipe/{name}.json').read_bytes())
                    def grid(recipe):
                        return [[recipe['key'].get(c) for c in r] for r in recipe['pattern']]
                    assert grid(existing) == grid(row) and existing['result'] == row['result'], name
                    continue
        pack.put(dest, {'fabric:load_conditions': load, **row})


def models(pack, assets):
    art = pack.art['mekanismtools']
    for name in sorted(IMPORTED - SHIELDS):
        icon = json.loads(pack.read(art / f'models/item/{name}.json'))
        layer = pack.texture(icon['textures']['layer0'])
        icon['textures'] = {'layer0': layer}
        icon.pop('overrides', None)
        piece = name.rsplit('_', 1)[1]
        if piece not in ARMOR:
            pack.item(name, icon)
            continue
        pack.put(assets / f'models/item/{name}.json', icon)
        cases = []
        for path in sorted((art / 'models/item').glob(f'{name}_*_trim.json')):
            mat = path.stem[len(name)+1:-5]
            variant = json.loads(pack.read(path))
            variant['textures']['layer0'] = layer
            pack.put(assets / 'models/item' / path.name, variant)
            cases.append({'when': 'minecraft:' + mat, 'model': {'type': 'minecraft:model',
                          'model': 'jugcraft:item/' + path.stem}})
        assert len(cases) == 10
        pack.put(assets / f'items/{name}.json', {'model': {'type': 'minecraft:select',
                 'property': 'minecraft:trim_material', 'cases': cases,
                 'fallback': {'type': 'minecraft:model', 'model': 'jugcraft:item/' + name}}})
    for tier in MATERIALS:
        layers = {}
        for i, kind in enumerate(('humanoid', 'humanoid_leggings'), 1):
            pack.put(assets / f'textures/entity/equipment/{kind}/juganism/{tier}.png',
                     pack.read(art / f'textures/models/armor/{tier}_layer_{i}.png'))
            layers[kind] = [{'texture': 'jugcraft:juganism/' + tier}]
        pack.put(assets / f'equipment/{tier}.json', {'layers': layers})
    shields(pack, assets)


def shields(pack, assets):
    # Supplied 64x64 entity sheets use a 12x22 plate and a 2x6 handle. UVs in item models are in sixteenths.
    def box(low, high, rects):
        return {'from': low, 'to': high, 'faces': {
            face: {'texture': '#metal', 'uv': [v / 4 for v in rect]}
            for face, rect in zip(('south', 'north', 'west', 'east', 'up', 'down'), rects, strict=True)}}

    plate = box([-6, -11, 1], [6, 11, 2], [
        (1, 1, 13, 23), (14, 1, 26, 23), (0, 1, 1, 23), (13, 1, 14, 23),
        (1, 0, 13, 1), (13, 0, 25, 1)])
    handle = box([-1, -3, -5], [1, 3, 1], [
        (32, 6, 34, 12), (40, 6, 42, 12), (26, 6, 32, 12), (34, 6, 40, 12),
        (32, 0, 34, 6), (34, 0, 36, 6)])
    for name in sorted(SHIELDS):
        tier = name.removesuffix('_shield')
        atlas = 'item/juganism/shield/' + tier
        pack.put(assets / f'textures/{atlas}.png',
                 pack.read(pack.art['mekanismtools'] / f'textures/entity/shield/{tier}.png'))
        def pose(raised):
            suffix = '_blocking' if raised else ''
            pack.put(assets / f'models/item/{name}{suffix}.json',
                     {'parent': 'jugcraft:item/arms_tower_shield' + suffix,
                      'textures': {'metal': 'jugcraft:' + atlas, 'particle': '#metal'},
                      'elements': [plate, handle]})
            return {'type': 'minecraft:model', 'model': 'jugcraft:item/' + name + suffix}

        def patterned(suffix):
            return {'type': 'minecraft:special', 'base': 'minecraft:item/shield' + suffix,
                    'model': {'type': 'minecraft:shield'}}

        # The vanilla special renderer reads every banner layer, including data-pack patterns.
        plain = {'type': 'minecraft:condition', 'property': 'minecraft:using_item',
                 'on_false': pose(False), 'on_true': pose(True)}
        decorated = {'type': 'minecraft:condition', 'property': 'minecraft:using_item',
                     'on_false': patterned(''), 'on_true': patterned('_blocking'),
                     'transformation': {'scale': [1, -1, -1], 'translation': [0, 0, 0],
                                        'left_rotation': [0, 0, 0, 1], 'right_rotation': [0, 0, 0, 1]}}
        pack.put(assets / f'items/{name}.json', {'model': {
            'type': 'minecraft:condition', 'property': 'minecraft:has_component', 'component': 'minecraft:base_color',
            'on_false': plain, 'on_true': decorated}, 'swap_animation_scale': 1.0})
