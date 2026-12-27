"""Build the owner's ADDITIONS palette without replacing Jugcraft's oil-based plastic blocks."""

import json

NAMESPACE = 'mekanismadditions:'
# Source suffix, local suffix. Separate IDs preserve old worlds and the petroleum recipe.
FORMS = {
    'plastic': 'hdpe_block',
    'plastic_slab': 'hdpe_slab',
    'plastic_stairs': 'hdpe_stairs',
    'plastic_fence': 'hdpe_fence',
    'plastic_fence_gate': 'hdpe_fence_gate',
    'plastic_glow': 'glowing_hdpe_block',
    'plastic_glow_slab': 'glowing_hdpe_slab',
    'plastic_glow_stairs': 'glowing_hdpe_stairs',
    'plastic_transparent': 'clear_hdpe_block',
    'plastic_transparent_slab': 'clear_hdpe_slab',
    'plastic_transparent_stairs': 'clear_hdpe_stairs',
    'reinforced_plastic': 'reinforced_hdpe_block',
    'slick_plastic': 'slick_hdpe_block',
    'plastic_road': 'hdpe_road',
    'glow_panel': 'glow_panel',
}
COLORS = ('black', 'blue', 'green', 'cyan', 'dark_red', 'purple', 'orange', 'light_gray', 'gray',
          'light_blue', 'lime', 'aqua', 'red', 'magenta', 'yellow', 'white', 'brown', 'pink')
BALLOONS = tuple(color + '_balloon' for color in COLORS)
ITEMS = {*BALLOONS, 'walkie_talkie'}
BLOCKS = {color + '_' + key: color + '_' + dest for key, dest in FORMS.items() for color in COLORS}


def labels():
    return {'block.jugcraft.' + key: key.replace('_', ' ').title().replace('Hdpe', 'HDPE')
            for key in BLOCKS.values()} | {
        'item.jugcraft.' + key: key.removesuffix('_balloon').replace('_', ' ').title() + ' Lift Balloon' for key in BALLOONS
    } | {'entity.jugcraft.workshop_balloon': 'Balloon', 'item.jugcraft.walkie_talkie': 'Walkie-Talkie',
         'block.jugcraft.obsidian_tnt': 'Obsidian TNT'}


def building_values():
    """Repainting must never increase the value reclaimable from an existing shape."""
    from fractions import Fraction
    sheet, rod, glow, pane = 3, 4, 384, Fraction(3, 8)
    # One per HDPE Pellet at the existing salvage rate. Color, power and the
    # unpriced osmium treatment give no extra credit. The Chamber makes slick
    # plastic without a slimeball. Each road tile uses two more blocks of sand.
    whole = {'hdpe': sheet, 'clear_hdpe': sheet, 'glowing_hdpe': sheet + glow // 3}
    costs = {'hdpe_fence': Fraction(4 * sheet + 2 * rod, 3), 'hdpe_fence_gate': 2 * sheet + 4 * rod,
             'reinforced_hdpe_block': sheet, 'slick_hdpe_block': sheet, 'hdpe_road': sheet + 2,
             'glow_panel': (4 * sheet + 2 * pane + 2 * glow) / 2}
    for base, price in whole.items():
        costs[base + '_block'] = price
        costs[base + '_slab'] = Fraction(price, 2)
        costs[base + '_stairs'] = Fraction(3 * price, 2)
    assert set(costs) == set(FORMS.values())
    result = {'jugcraft:' + color + '_' + shape: (price, 'local HDPE finish accounting')
              for shape, price in costs.items() for color in COLORS}
    result['jugcraft:hdpe_sheet'] = sheet, 'local three HDPE Pellets'
    result['jugcraft:hdpe_rod'] = rod, 'local four HDPE Pellets'
    return result


def tags(table):
    for key in BLOCKS.values():
        name = 'jugcraft:' + key
        table.add('block', 'minecraft:mineable/pickaxe', name)
        for form in ('slab', 'stairs', 'fence_gate', 'fence'):
            if key.endswith('_' + form):
                tag = 'minecraft:' + (form if form == 'stairs' else form + 's')
                table.add('block', tag, name)
                table.add('item', tag, name)
                break


def models(pack, assets, data):
    import diagonal_connections as diagonal
    import petro
    from generate_material_data import self_drop
    from model_writer import close_open_faces, separate_coplanar
    root = pack.art['mekanismadditions']
    compiled = set()

    def geometry(ref):
        # Only one baked model per shape. Block and item tinting share the pigment palette.
        assert ref.startswith(NAMESPACE + 'block/')
        key = ref.split('/', 1)[1]
        name = 'jugcraft:block/juganism/additions/' + key
        if key in compiled:
            return name
        compiled.add(key)
        model = json.loads(pack.read(root / f'models/block/{key}.json'))
        parent = model.get('parent', '')
        if parent == 'mekanism:block/colored_cube':
            shape = json.loads(pack.read(pack.art['mekanism'] / 'models/block/colored_cube.json'))
            model['elements'] = shape['elements']
            model['textures']['particle'] = '#all'
        elif parent.startswith(NAMESPACE + 'block/colored/'):
            shape = json.loads(pack.read(root / ('models/' + parent.split(':')[1] + '.json')))
            model['elements'] = shape['elements']
            model['textures'].update(shape.get('textures', {}))
            for prop in ('display', 'credit', 'ambientocclusion'):
                if prop in shape:
                    model[prop] = shape[prop]
        else:
            assert key in ('glow_panel', 'obsidian_tnt')
            model['textures']['particle'] = '#all'
            separate_coplanar(model['elements'])
            close_open_faces(model['elements'])
        if key == 'plastic/fence_side':
            close_open_faces(model['elements'])
            arms = diagonal.fence_arm()
            close_open_faces(arms)
            for part in [*model['elements'], *arms]:
                for face in part['faces'].values():
                    face['tintindex'] = 0
            pack.put(assets / 'models/block/diagonal/hdpe_fence.json', {'parent': name, 'elements': arms})
        model['parent'] = 'minecraft:block/block'
        model.pop('render_type', None)
        model.pop('groups', None)
        for slot, texture in model['textures'].items():
            if texture.startswith(NAMESPACE):
                model['textures'][slot] = pack.texture(texture)
        pack.put(assets / f'models/block/juganism/additions/{key}.json', model)
        return name

    def remap(obj):
        if isinstance(obj, list):
            for child in obj:
                remap(child)
        elif isinstance(obj, dict):
            if 'model' in obj:
                obj['model'] = geometry(obj['model'])
            for child in obj.values():
                remap(child)

    assert set(COLORS) == set(petro.PIGMENTS)
    balloons(pack, assets, root, petro.PIGMENTS)
    radio(pack, assets, root)
    state = json.loads(pack.read(root / 'blockstates/obsidian_tnt.json'))
    remap(state)
    pack.put(assets / 'blockstates/obsidian_tnt.json', state)
    carried = json.loads(pack.read(root / 'models/item/obsidian_tnt.json'))
    carried['parent'] = geometry(carried['parent'])
    hand = carried['display'].pop('thirdperson')
    for side in ('righthand', 'lefthand'):
        carried['display']['thirdperson_' + side] = hand
    pack.put(assets / 'models/item/obsidian_tnt.json', carried)
    pack.put(assets / 'items/obsidian_tnt.json', {'model': {
        'type': 'minecraft:model', 'model': 'jugcraft:item/obsidian_tnt'}})
    drop = self_drop('obsidian_tnt')
    drop['pools'][0]['entries'][0]['condition'] = {
        'type': 'minecraft:match_block', 'blocks': 'jugcraft:obsidian_tnt', 'state': {'unstable': 'false'}}
    pack.put(data / 'loot_table/blocks/obsidian_tnt.json', drop)
    for src, local in FORMS.items():
        for color in COLORS:
            source, name = f'{color}_{src}', f'{color}_{local}'
            state = json.loads(pack.read(root / f'blockstates/{source}.json'))
            remap(state)
            if local == 'hdpe_fence':
                arm, = diagonal.arm_models('jugcraft:' + name)
                state['multipart'].extend(diagonal.diagonal_parts(arm, uvlock=True))
            pack.put(assets / f'blockstates/{name}.json', state)
            icon = json.loads(pack.read(root / f'models/item/{source}.json'))['parent']
            if icon == NAMESPACE + 'item/glow_panel':
                icon = json.loads(pack.read(root / 'models/item/glow_panel.json'))['parent']
            # The supplied road icon points to the glow block. Keep the road surface in hand.
            if src == 'plastic_road':
                icon = NAMESPACE + 'block/plastic/road'
            pack.put(assets / f'models/item/{name}.json', {'parent': geometry(icon)})
            rgb = int.from_bytes(bytes(petro.PIGMENTS[color]), 'big')
            item_path = assets / f'items/{name}.json'
            model = {'type': 'minecraft:model', 'model': 'jugcraft:item/' + name,
                     'tints': [{'type': 'minecraft:constant', 'value': rgb}]}
            pack.put(item_path, {'model': model})
            loot = self_drop(name)
            if local.endswith('_slab'):
                loot['pools'][0]['entries'][0]['modifier'] = [
                    {'type': 'minecraft:set_count', 'count': 2, 'add': False,
                     'condition': {'type': 'minecraft:match_block', 'blocks': 'jugcraft:' + name,
                                   'state': {'type': 'double'}}},
                    {'type': 'minecraft:explosion_decay'}]
            pack.put(data / f'loot_table/blocks/{name}.json', loot)


def native(ref):
    assert ref.startswith(NAMESPACE), ref
    key = ref.removeprefix(NAMESPACE)
    return 'jugcraft:' + (key if key in BALLOONS else BLOCKS[key])


def excluding(pack, part):
    family = part['base']['tag'].removeprefix(NAMESPACE)
    tag = pack.additions / f'data/mekanismadditions/tags/item/{family}.json'
    items = json.loads(pack.read(tag))['values']
    target = part['subtracted']['item']
    assert part['type'] == 'neoforge:difference' and target in items and len(set(items)) == 18
    return [native(x) for x in items if x != target]


def recipes(pack, data, conditions):
    root = pack.additions / 'data/mekanismadditions/recipe'

    def convert(part):
        if part.get('type'):
            return excluding(pack, part)
        if 'item' in part:
            return 'jugcraft:hdpe_sheet' if part['item'] == 'mekanism:hdpe_sheet' else native(part['item'])
        tag = part['tag']
        if tag.startswith('c:dyes/'):
            return 'minecraft:' + tag.split('/')[1] + '_dye'
        return {'c:leathers': 'minecraft:leather', 'c:strings': 'minecraft:string',
                'c:rods/plastic': 'jugcraft:hdpe_rod', 'c:dusts/glowstone': 'minecraft:glowstone_dust',
                'c:glass_panes': 'minecraft:glass_pane', 'c:slimeballs': 'minecraft:slime_ball',
                'c:sands': '#minecraft:sand', 'c:dusts/osmium': 'jugcraft:osmium_dust'}[tag]

    tnt_grid = json.loads(pack.read(root / 'obsidian_tnt.json'))
    assert tnt_grid['key']['O']['tag'] == 'c:obsidians/normal'
    tnt_grid['result']['id'] = 'jugcraft:obsidian_tnt'
    tnt_grid['key'] = {'O': 'minecraft:obsidian', 'T': tnt_grid['key']['T']['item']}
    pack.put(data / 'recipe/juganism/additions/obsidian_tnt.json', {'fabric:load_conditions': conditions, **tnt_grid})

    radio_grid = json.loads(pack.read(root / 'walkie_talkie.json'))
    radio_grid['result']['id'] = 'jugcraft:walkie_talkie'
    radio_grid['key'] = {k: '#' + v['tag'] for k, v in radio_grid['key'].items()}
    pack.put(data / 'recipe/juganism/additions/walkie_talkie.json', {'fabric:load_conditions': conditions, **radio_grid})

    for group in ('plastic', 'glow_panel', 'balloon'):
        for path in sorted((root / group).rglob('*.json')):
            if path.parent.name == 'painting':
                continue
            source = json.loads(pack.read(path))
            key = 'juganism/additions/' + path.relative_to(root).with_suffix('').as_posix()
            if source['type'] == 'mekanism:enriching':
                part = source['input']
                row = dict(type='jugcraft:enriching', ingredient=native(part['item']), input_count=part['count'],
                           time=200, result={'id': native(source['output']['id']), 'count': source['output']['count']})
                pack.jobs.append(dict(row, id='jugcraft:' + key))
            else:
                row = source
                row['result']['id'] = native(row['result']['id'])
                if row['type'] == 'minecraft:crafting_shaped':
                    row['key'] = {k: convert(x) for k, x in row['key'].items()}
                else:
                    assert row['type'] == 'minecraft:crafting_shapeless'
                    row['ingredients'] = [convert(x) for x in row['ingredients']]
            pack.put(data / f'recipe/{key}.json', {'fabric:load_conditions': conditions, **row})


def pigments(pack, rows):
    root = pack.additions / 'data/mekanismadditions/recipe'
    for path in sorted((root / 'pigment_extracting').rglob('*.json')):
        src = json.loads(pack.read(path))
        assert src['type'] == 'mekanism:pigment_extracting'
        # Some files are named "transparentwhite" in the plain slab folder.
        # The input ID is always the precise shape and shade.
        item = native(src['input']['item'])
        rows.append(dict(id='extract_' + item.split(':')[1], step='extracting', feature='machines',
                         items=[[item, src['input']['count']]], results=[], fluids=[],
                         fluid_results=[pack.pigment(src['output'])], ticks=100, energy_per_tick=200))
    for group in ('plastic', 'glow_panel', 'balloon'):
        for path in sorted((root / group).rglob('painting/*.json')):
            src = json.loads(pack.read(path))
            assert src['type'] == 'mekanism:painting' and not src['per_tick_usage']
            part, result = src['item_input'], src['output']
            assert part['subtracted']['item'] == result['id']
            item = native(result['id'])
            rows.append(dict(id='paint_' + item.split(':')[1], step='painting', feature='machines',
                             items=[[excluding(pack, part), part['count']]], results=[[item, result['count']]],
                             fluids=[pack.pigment(src['chemical_input'])], fluid_results=[],
                             ticks=200, energy_per_tick=100))


def balloons(pack, assets, root, colors):
    # Separate transforms for inventory, carried string, tied string and the loose wavy string.
    source = json.loads(pack.read(root / 'models/item/balloon.json'))
    assert source['base']['parent'].endswith('balloon_latched')
    assert source['perspectives']['gui']['parent'].endswith('balloon_gui')
    for shape in ('latched', 'free', 'gui', 'fixed'):
        model = json.loads(pack.read(root / f'models/item/balloon_{shape}.json'))
        # These are baked as item models, so both sprites belong in the item atlas.
        for slot, ref in model['textures'].items():
            name = ref.split('/')[-1]
            pack.put(assets / f'textures/item/juganism/{name}.png', pack.read(root / f'textures/entity/{name}.png'))
            model['textures'][slot] = 'jugcraft:item/juganism/' + name
        model['textures']['particle'] = '#all'
        pack.put(assets / f'models/item/juganism/balloon_{shape}.json', model)

    def tinted(shape, rgb):
        return {'type': 'minecraft:model', 'model': 'jugcraft:item/juganism/balloon_' + shape,
                'tints': [{'type': 'minecraft:constant', 'value': rgb}]}

    for key in BALLOONS:
        assert json.loads(pack.read(root / f'models/item/{key}.json'))['parent'] == NAMESPACE + 'item/balloon'
        color = int.from_bytes(bytes(colors[key.removesuffix('_balloon')]), 'big')
        model = {'type': 'minecraft:select', 'property': 'minecraft:display_context', 'cases': [
            {'when': 'gui', 'model': tinted('gui', color)},
            {'when': ['ground', 'fixed'], 'model': tinted('fixed', color)}],
            'fallback': {'type': 'minecraft:condition', 'property': 'minecraft:custom_model_data',
                         'index': 0, 'on_true': tinted('free', color), 'on_false': tinted('latched', color)}}
        pack.put(assets / f'items/{key}.json', {'model': model})
        pack.put(assets / f'models/item/{key}.json', {'parent': 'jugcraft:item/juganism/balloon_latched'})


def radio(pack, assets, root):
    """Move the nine legacy predicates to modern item display dispatch."""
    def sprite(name, model):
        model['textures']['layer0'] = pack.texture(model['textures']['layer0'])
        pack.put(assets / f'models/item/{name}.json', model)
        return {'type': 'minecraft:model', 'model': 'jugcraft:item/' + name}

    base = json.loads(pack.read(root / 'models/item/walkie_talkie.json'))
    entries = []
    for entry in base.pop('overrides'):
        channel = entry['predicate'][NAMESPACE + 'channel']
        name = entry['model'].removeprefix(NAMESPACE + 'item/')
        assert name == f'walkie_talkie_ch{channel}'
        source = json.loads(pack.read(root / f'models/item/{name}.json'))
        entries.append({'threshold': channel, 'model': sprite(name, source)})
    assert [e['threshold'] for e in entries] == list(range(1, 10))
    off = sprite('walkie_talkie', base)
    channels = {'type': 'minecraft:range_dispatch', 'property': 'minecraft:custom_model_data',
                'index': 0, 'fallback': off, 'entries': entries}
    pack.put(assets / 'items/walkie_talkie.json', {'model': {
        'type': 'minecraft:condition', 'property': 'minecraft:custom_model_data',
        'index': 0, 'on_false': off, 'on_true': channels}})
