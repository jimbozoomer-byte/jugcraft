"""Owner's JUGANISM MM machinery. Import unconditional recipes and adapt the supplied material tables."""

import json

TIERS = ('basic', 'advanced', 'elite', 'ultimate')
FACTORIES = {f'{tier}_{process}_factory': (tier, process)
             for tier in TIERS for process in ('planting', 'recycling', 'replicating', 'oxidizing', 'dissolving',
                                              'washing', 'crystallizing', 'pressurised_reacting', 'painting',
                                              'lathing', 'rolling_mill', 'stamping', 'pressing',
                                              'pigment_extracting', 'centrifuging', 'liquifying')}
REPLICATORS = ('replicator', 'fluid_replicator', 'chemical_replicator')
MACHINING = ('cnc_lathe', 'cnc_rolling_mill', 'cnc_stamper', 'presser')
MACHINES = ('planting_station', 'recycler', *MACHINING, *REPLICATORS, *FACTORIES)
TANKS = {f'{tier}_{size}_chemical_tank': (size, tier) for size in ('mid', 'max') for tier in TIERS}
TRANSMITTER = 'wireless_transmission_station'
WIRELESS = ('wireless_charging_station', TRANSMITTER)
COLLECTOR = 'ambient_gas_collector'
CORE = 'advanced_electrolysis_core'
ITEMS = ('scrap', 'scrap_box', 'empty_crystal', 'uu_matter', 'reflector', 'enriched_silver', CORE)
DOLLS = ('author_doll', 'modeler_doll')
WIND = 'large_wind_generator'
SOLAR = 'solar_heat_generator'
GENERATOR_BLOCKS = (SOLAR, 'large_heat_generator', 'juganism_large_gas_burning_generator', WIND)
LARGE = (*GENERATOR_BLOCKS, 'large_chemical_infuser', 'large_pigment_mixer', 'large_rotary_condensentrator',
         'large_electrolytic_separator', 'large_solar_neutron_activator',
         'large_antiprotonic_nucleosynthesizer')


def labels():
    return {**{'item.jugcraft.' + key: key.replace('_', ' ').title() for key in ITEMS},
            'block.jugcraft.author_doll': 'LostMyself Doll',
            'block.jugcraft.modeler_doll': 'TedXenon Doll',
            'item.jugcraft.connector': 'Connector',
            'item.jugcraft.scrap': 'Workshop Scrap',
            'item.jugcraft.uu_matter': 'UU-Matter',
            'block.jugcraft.uu_matter_gas': 'UU-Matter (Gas)',
            'block.jugcraft.unstable_dimensional_gas': 'Unstable Dimensional Gas',
            'block.jugcraft.juganism_large_gas_burning_generator': 'Large Gas-Burning Generator (JUGANISM)',
            **{'block.jugcraft.' + name: name.replace('_', ' ').title().replace('Cnc', 'CNC') for name in MACHINING},
            'block.jugcraft.recycler': 'Workshop Recycler',
            'block.jugcraft.nutritional_paste_vapor': 'Nutritional Paste Vapor',
            'block.jugcraft.nutrient_solution_gas': 'Nutrient Solution (Gas)'}


def tracking_generator(pack, assets, machine):
    """The native rig carries the moving parts. Bake the three working console displays in the shell."""
    import math
    root = pack.art['mekmm']
    path = root / 'models/block/large_machine' / machine
    pack.put(assets / f'textures/entity/juganism/{machine}.png', pack.read(root / f'render/{machine}.png'))
    solar = machine == SOLAR
    model = 'ModelSolarHeatGenerator' if solar else 'ModelLargeWindGenerator'
    source = pack.mm / f'com/jerry/meklg/client/model/{model}.class'
    # Record the source for the manually adapted native model. Never load a foreign class into the game.
    pack.read(source)
    empty = {'textures': {'particle': pack.texture('mekanism:block/base/base_bottom')}}
    pack.put(assets / f'models/block/{machine}.json', empty)
    if not solar:
        pack.put(assets / 'blockstates/juganism_wind_mast.json', {'variants': {'': {'model': 'jugcraft:block/' + machine}}})
    screen = 52 if solar else 45  # upper front of collector or rear of wind tower
    variants = {f'part={i}': {'model': 'jugcraft:block/' + machine} for i in range(343 if solar else 49) if i != screen}
    obj = pack.read(path / (machine + '.obj')).decode().split('\no ')[1:]
    assert len(obj) == 3
    for lit in (True, False):
        src = json.loads(pack.read(path / ('on.json' if lit else 'off.json')))
        textures = {k: pack.texture(v) for k, v in src['textures'].items()}
        parts = []
        for panel in obj:
            xyz = [tuple(map(float, row.split()[1:])) for row in panel.splitlines() if row.startswith('v ')]
            normal = next(list(map(float, row.split()[1:])) for row in panel.splitlines() if row.startswith('vn '))
            material = next(row.split()[1] for row in panel.splitlines() if row.startswith('usemtl '))
            x, y, z = [sum(v) * 16 / len(v) for v in zip(*xyz)]
            z += 48 if solar else -48
            if solar:
                y -= 16
                # The OBJ supplies both faces of a one-pixel display. Draw just in front of its bezel.
                x += normal[0] * .55
                z += normal[2] * .55
                normal = [-value for value in normal]
            angle = round(math.degrees(math.atan2(normal[0], normal[2])), 1)
            part = {'from': [x - 6, y - 4, z], 'to': [x + 6, y + 4, z],
                    'faces': {'north' if solar else 'south': {'uv': [0, 0, 12, 8], 'texture': '#' + material}}}
            if angle:
                part['rotation'] = {'angle': angle, 'axis': 'y', 'origin': [x, y, z]}
            if lit:
                part['light_emission'] = 12
            parts.append(part)
        name = machine + '_console' + ('_active' if lit else '')
        pack.put(assets / f'models/block/{name}.json', {'textures': textures, 'elements': parts})
        for turn, facing in enumerate(('north', 'east', 'south', 'west')):
            variants[f'facing={facing},part={screen},lit={str(lit).lower()}'] = {
                'model': 'jugcraft:block/' + name, 'y': turn * 90}
    pack.put(assets / f'blockstates/{machine}.json', {'variants': variants})
    display = json.loads(pack.read(root / f'models/item/{machine}.json'))['display']
    pack.put(assets / f'models/item/{machine}.json', {'parent': 'jugcraft:block/' + machine, 'display': display})
    pack.put(assets / f'items/{machine}.json', {'model': {
        'type': 'minecraft:special', 'base': 'jugcraft:item/' + machine, 'model': {'type': 'jugcraft:' + machine}}})


def large_model(pack, assets, name):
    from model_writer import close_open_faces, separate_coplanar
    root = pack.art['mekmm']
    source_name = name.removeprefix('juganism_')
    directory = 'large_machine/' + source_name
    # Part 0 is always the floor controller. Most supplied models pivot one block higher.
    anchor, cells = (0, 18) if name == 'large_electrolytic_separator' else (9, 27)
    variants = {f'part={i}': {'model': 'minecraft:block/air'} for i in range(cells) if i != anchor}
    source = json.loads(pack.read(root / f'blockstates/{source_name}.json'))['variants']
    for lit in (False, True):
        path = directory + ('/on' if lit else '/off')
        base = json.loads(pack.read(root / f'models/block/{path}.json'))
        if 'children' in base:
            parent = base['children']['base']['parent'].split('/', 1)[1]
            model = pack.block_model(parent, 'mekmm')
            layer = base['children']['translucent']
            for key, value in layer['textures'].items():
                tex = pack.texture(value)
                model['textures']['window_' + key] = tex
            for part in layer['elements']:
                for face in part['faces'].values():
                    face['texture'] = '#window_' + face['texture'].removeprefix('#')
            model['elements'].extend(layer['elements'])
        else:
            model = pack.block_model(path, 'mekmm')
        if lit and name == 'large_pigment_mixer':
            rod = pack.block_model(directory + '/rod', 'mekmm')
            # Keep the stopped shaft in the off model. The active one turns in ClientProcessorRenderer.
            shaft, = rod['elements']
            assert shaft['from'] == [-2, 17, -2] and shaft['to'] == [2, 21, 2]
            assert all(face['uv'] == [0, 4, 4, 8] and face['texture'] == '#0' for face in shaft['faces'].values())
        model['parent'] = 'minecraft:block/block'
        model.pop('groups', None)
        parts = model['elements']
        for part in parts:
            # Inset the housing one tenth at the envelope to keep the raised ports and LEDs.
            for corner in ('from', 'to'):
                part[corner] = [round(v + (0.1 if v <= -16 else -0.1 if v >= 32 else 0), 5)
                                for v in part[corner]]
            if name == 'large_chemical_infuser' and part.get('name') == 'support2':
                # The rear face is explicitly unmapped in both originals. Match the front strut.
                part['faces']['south'] = dict(part['faces']['north'])
            # Both fans in the supplied rotary model use the opposite corner first.
            if part.get('name') == 'fan' and all(a > b for a, b in zip(part['from'], part['to'])):
                part['from'], part['to'] = part['to'], part['from']
            for face in part['faces'].values():
                face.pop('cullface', None)
                light = face.pop('neoforge_data', {}).get('block_light', 0)
                if light:
                    part['light_emission'] = light
        for part in parts:
            for face in part['faces'].values():
                assert face['texture'].removeprefix('#') in model['textures'], (path, face)
        separate_coplanar(parts)
        close_open_faces(parts)
        separate_coplanar(parts)
        suffix = '_active' if lit else ''
        pack.put(assets / f'models/block/{name}{suffix}.json', model)
        for turn, facing in enumerate(('north', 'east', 'south', 'west')):
            key = f'facing={facing},active={str(lit).lower()}'
            assert source[key]['model'] == 'mekmm:block/' + path
            variants[key.replace('active=', f'part={anchor},lit=')] = {
                'model': 'jugcraft:block/' + name + suffix, 'y': turn * 90}
    pack.put(assets / f'blockstates/{name}.json', {'variants': variants})
    item = json.loads(pack.read(root / f'models/item/{source_name}.json'))
    assert item['parent'] == 'mekmm:block/' + directory + '/off'
    pack.item(name, {'parent': 'jugcraft:block/' + name, 'display': item['display']})


def models(pack, assets):
    from model_writer import close_open_faces, separate_coplanar
    root = pack.art['mekmm'] / 'models'
    for name in LARGE:
        if name in (WIND, SOLAR):
            tracking_generator(pack, assets, name)
        else:
            large_model(pack, assets, name)
    for key in DOLLS:
        model = pack.block_model(key, 'mekmm')
        model.pop('groups', None)
        separate_coplanar(model['elements'])
        close_open_faces(model['elements'])
        pack.put(assets / f'models/block/{key}.json', model)
        source = json.loads(pack.read(root.parent / f'blockstates/{key}.json'))
        for view in source['variants'].values():
            assert view['model'] == 'mekmm:block/' + key
            view['model'] = 'jugcraft:block/' + key
            if 'y' in view:
                view['y'] %= 360
        pack.put(assets / f'blockstates/{key}.json', source)
        icon = json.loads(pack.read(root / f'item/{key}.json'))
        assert icon['parent'] == 'mekmm:block/' + key
        pack.item(key, {'parent': 'jugcraft:block/' + key})
    for key in ITEMS:
        model = json.loads(pack.read(root / f'item/{key}.json'))
        model['textures']['layer0'] = pack.texture(model['textures']['layer0'])
        pack.item(key, model)
    for name, (size, tier) in TANKS.items():
        path = f'chemical_tank/{size}_chemical_tank/{tier}'
        model = pack.block_model(path, 'mekmm')
        model['parent'] = 'minecraft:block/block'
        model.pop('groups', None)
        # The three-high vessel is drawn from the middle. Both place from the floor.
        anchor, height = (1, 3) if size == 'max' else (0, 2)
        assert min(part['from'][1] for part in model['elements']) == -16 * anchor
        for part in model['elements']:
            if part['name'] == 'bottom_led':
                part['from'][2] = part['to'][2] = 16.03
            if part['name'] == 'top_led':
                part['from'][1] = part['to'][1] = 29.03
            for face in part['faces'].values():
                face.pop('cullface', None)
        separate_coplanar(model['elements'])
        close_open_faces(model['elements'])
        separate_coplanar(model['elements'])
        pack.put(assets / f'models/block/{name}.json', model)
        original = json.loads(pack.read(pack.art['mekmm'] / f'blockstates/{name}.json'))['variants']
        variants = {f'part={i}': {'model': 'minecraft:block/air'} for i in range(height) if i != anchor}
        for facing, row in original.items():
            assert row['model'] == 'mekmm:block/' + path
            variants[f'part={anchor},{facing}'] = {'model': 'jugcraft:block/' + name, 'y': row.get('y', 0) % 360}
        pack.put(assets / f'blockstates/{name}.json', {'variants': variants})
        item = json.loads(pack.read(root / f'item/{name}.json'))
        assert item['parent'] == 'mekmm:block/' + path
        pack.item(name, {'parent': 'jugcraft:block/' + name})
    connector = json.loads(pack.read(root / 'item/connector.json'))
    entries = []
    for i, mode in enumerate(('energy', 'items', 'fluids', 'chemicals', 'heat')):
        name = 'connector_' + mode
        variant = json.loads(pack.read(root / f'item/{name}.json'))
        # MM assigns power both as the default and mode 4. Use one mode per resource here.
        override = next(row for row in connector['overrides'] if row['model'] == 'mekmm:item/' + name)
        assert override['predicate'] == {'mekmm:mode': (4, 1, 2, 3, 5)[i]}
        if not i:
            assert connector['textures'] == variant['textures']
        assert variant['parent'] == 'item/handheld'
        variant['parent'] = 'minecraft:item/handheld'
        variant['textures']['layer0'] = pack.texture(variant['textures']['layer0'])
        pack.put(assets / f'models/item/{name}.json', variant)
        entries.append({'threshold': i, 'model': {'type': 'minecraft:model', 'model': 'jugcraft:item/' + name}})
    pack.put(assets / 'items/connector.json', {'model': {'type': 'minecraft:range_dispatch',
             'property': 'minecraft:custom_model_data', 'index': 0, 'entries': entries, 'fallback': entries[0]['model']}})
    for name in WIRELESS:
        model = pack.block_model(name, 'mekmm')
        model['parent'] = 'minecraft:block/block'
        model.pop('groups', None)
        for part in model['elements']:
            for face in part['faces'].values():
                face.pop('cullface', None)
            if part['name'] == 'side_led':
                for axis in range(3):
                    edge = part['from'][axis]
                    if edge == part['to'][axis]:
                        part['to'][axis] = part['from'][axis] = edge + (0.04 if edge == 16 else -0.04)
        separate_coplanar(model['elements'])
        close_open_faces(model['elements'])
        separate_coplanar(model['elements'])
        # Keep the LED at the lower render limit and inset the port and base behind it.
        for part in model['elements']:
            if part['name'] == 'bottom_led':
                part['from'][1] = part['to'][1] = -16
            elif part['from'][1] < -15:
                part['from'][1] = -15.88 if part['name'] == 'port' else -15.76
        pack.put(assets / f'models/block/{name}.json', model)
        original = json.loads(pack.read(pack.art['mekmm'] / f'blockstates/{name}.json'))['variants']
        variants = {f'part={i}': {'model': 'minecraft:block/air'} for i in (0, 2)}
        for facing, row in original.items():
            assert row['model'] == 'mekmm:block/' + name
            variants[f'part=1,{facing}'] = {'model': 'jugcraft:block/' + name, 'y': row.get('y', 0) % 360}
        pack.put(assets / f'blockstates/{name}.json', {'variants': variants})
        item = json.loads(pack.read(root / f'item/{name}.json'))
        assert item['parent'] == 'mekmm:block/' + name
        pack.item(name, {'parent': 'jugcraft:block/' + name})
    collector = pack.block_model(COLLECTOR, 'mekmm')
    separate_coplanar(collector['elements'])
    close_open_faces(collector['elements'])
    pack.put(assets / f'models/block/{COLLECTOR}.json', collector)
    source = json.loads(pack.read(root / f'item/{COLLECTOR}.json'))
    assert source['parent'] == 'mekmm:block/' + COLLECTOR
    pack.item(COLLECTOR, {'parent': 'jugcraft:block/' + COLLECTOR})
    original = json.loads(pack.read(pack.art['mekmm'] / f'blockstates/{COLLECTOR}.json'))
    variants = {}
    for state, value in original['variants'].items():
        assert value['model'] == source['parent']
        variants[state] = {'model': 'jugcraft:block/' + COLLECTOR, 'y': value.get('y', 0) % 360}
    pack.put(assets / f'blockstates/{COLLECTOR}.json', {'variants': variants})

    for name in MACHINES:
        if name in REPLICATORS:
            composite = json.loads(pack.read(root / f'block/{name}.json'))['children']
            shell, glass = composite['base'], composite['translucent']
            model = pack.block_model(shell['parent'].split('/', 1)[1], 'mekmm')
            for layer in [shell, glass]:
                for key, value in layer['textures'].items():
                    model['textures'][key] = pack.texture(value)
            model['elements'].extend(glass['elements'])
            separate_coplanar(model['elements'])
            close_open_faces(model['elements'])
            model.pop('groups', None)
            pack.put(assets / f'models/block/{name}.json', model)
            variants = json.loads(pack.read(pack.art['mekmm'] / f'blockstates/{name}.json'))['variants']
            for state in variants.values():
                assert state['model'] == 'mekmm:block/' + name
                state['model'] = 'jugcraft:block/' + name
            pack.put(assets / f'blockstates/{name}.json', {'variants': variants})
            item = json.loads(pack.read(root / f'item/{name}.json'))
            assert item['parent'] == 'mekmm:block/' + name
            pack.item(name, {'parent': 'jugcraft:block/' + name})
            continue
        tall = 'planting' in name or 'centrifuging' in name
        states = {'half=upper': {'model': 'minecraft:block/air'}} if tall else {}
        for lit in (False, True):
            suffix = '_active' if lit else ''
            if name in FACTORIES:
                tier, process = FACTORIES[name]
                path = 'factory/' + process + ('/active/' if lit else '/') + tier
                composite = json.loads(pack.read(root / f'block/{path}.json'))['children']
                base = composite['base']['parent'].split('/', 1)[1]
                model = pack.block_model(base, 'mekmm')
                if process == 'lathing':
                    # Match the left pillar's underside. The supplied mirrored UV has an unresolved slot.
                    for part in model['elements']:
                        bottom = part['faces'].get('down', {})
                        if part.get('name') == 'pillar_b' and bottom.get('texture') == '#missing':
                            assert model['textures']['5'].endswith('/lathing_factory_bottom')
                            bottom['texture'] = '#5'
                if tall:
                    led = composite['led' if process == 'planting' else 'translucent']
                    for key, value in led['textures'].items():
                        model['textures'][key] = pack.texture(value)
                    for part in led['elements']:
                        for face in part['faces'].values():
                            data = face.pop('neoforge_data', {})
                            if data.get('block_light'):
                                part['light_emission'] = data['block_light']
                        model['elements'].append(part)
                else:
                    node = composite['front_led']
                    led = pack.block_model(node['parent'].split('/', 1)[1])
                    assert not model['textures'].keys() & led['textures'].keys()
                    model['textures'].update(led['textures'])
                    for key, tex in node.get('textures', {}).items():
                        model['textures'][key] = pack.texture(tex)
                    model['elements'].extend(led['elements'])
            else:
                model = pack.block_model(name + suffix, 'mekmm')
            model.pop('groups', None)
            if tall or name in FACTORIES:
                # A two-cell model renders from the lower block. Do not cull the dome or LEDs
                # against the upper cell or a pipe connected below the glass.
                for part in model['elements']:
                    if part.get('name') == 'port' and part['to'][1] == 32:
                        # Reserve room for the luminous cap at the 32-unit model limit.
                        part['to'][1] = 31.9
                    for face in part['faces'].values():
                        face.pop('cullface', None)
                separate_coplanar(model['elements'])
                close_open_faces(model['elements'])
                separate_coplanar(model['elements'])
            model['textures'].setdefault('particle', 'jugcraft:block/juganism/bottom')
            pack.put(assets / f'models/block/{name}{suffix}.json', model)
            for turn, facing in enumerate(('north', 'east', 'south', 'west')):
                half = 'half=lower,' if tall else ''
                states[f'facing={facing},{half}lit={str(lit).lower()}'] = {
                    'model': 'jugcraft:block/' + name + suffix, 'y': turn * 90}
        pack.put(assets / f'blockstates/{name}.json', {'variants': states})
        source = json.loads(pack.read(root / f'item/{name}.json'))
        item = {'parent': 'jugcraft:block/' + name}
        if 'display' in source:
            item['display'] = source['display']
        pack.item(name, item)


def read(pack, path):
    row = json.loads(pack.read(pack.mm / f'data/mekmm/recipe/{path}.json'))
    assert 'neoforge:conditions' not in row
    return row


def gas_jobs(pack, rows):
    source = read(pack, 'rotary/nutritional_paste')
    assert source['fluid_output'] == {'amount': 1, 'id': 'mekanism:nutritional_paste'}
    assert source['chemical_output'] == {'amount': 1, 'id': 'mekmm:nutritional_paste'}
    liquid = ['jugcraft:nutritional_paste', 1]
    vapor = ['jugcraft:nutritional_paste_vapor', 1]
    for mode, src, dst in [('vaporize', liquid, vapor), ('condense', vapor, liquid)]:
        rows.append(dict(id=mode + '_nutritional_paste', fluids=[src], fluid_results=[dst],
                         mode=mode, feature='machines'))


def conversion(pack):
    feed = read(pack, 'chemical_conversion/uuitem_to_uuchemical')
    oxidize = read(pack, 'oxidizing/uu_matter')
    assert feed['input'] == oxidize['input'] == {'item': 'mekmm:uu_matter', 'count': 1}
    assert feed['output'] == oxidize['output'] == {'id': 'mekmm:uu_matter', 'amount': 500}
    return [['jugcraft:uu_matter', feed['output']['amount']]]


def replication(pack, rows):
    root = pack.mm / 'data/mekmm/data_maps'
    rules = json.loads(pack.read(root / 'item/item_replicator.json'))['values']
    assert rules.keys() == {'#c:stones', '#c:ores', '#c:ingots', '#minecraft:logs', '#minecraft:planks'}
    costs = {tag[1:]: rule['uu_amount'] for tag, rule in rules.items()}
    assert all(0 < cost <= 500 for cost in costs.values())
    from juganism import RES
    pack.put(RES / 'jugcraft/juganism_replication.json', costs)
    rows.append(dict(id='oxidize_uu_matter', step='oxidizing', feature='machines',
                     items=[['jugcraft:uu_matter', 1]], results=[], fluids=[],
                     fluid_results=[['jugcraft:uu_matter_gas', conversion(pack)[0][1]]],
                     ticks=200, energy_per_tick=200))
    for kind, rel, aliases in (
            ('replicate_liquid', 'fluid/fluid_replicator', {'#c:water': 'minecraft:water', '#c:lava': 'minecraft:lava'}),
            ('replicate_gas', 'mekanism/chemical/chemical_replicator',
             {'mekanism:fissile_fuel': 'jugcraft:fissile_fuel', 'mekanism:antimatter': 'jugcraft:antimatter'})):
        entries = json.loads(pack.read(root / f'{rel}.json'))['values']
        assert entries.keys() == aliases.keys()
        for name, values in entries.items():
            sample = aliases[name]
            rows.append(dict(id='replicate_' + sample.split(':')[1], step=kind,
                             feature='uranium' if kind == 'replicate_gas' else 'machines',
                             items=[], results=[], ticks=200, energy_per_tick=102_400,
                             fluids=[['jugcraft:uu_matter_gas', values['uu_amount']], [sample, values['input_amount']]],
                             fluid_results=[[sample, values['output_amount']]], retained_inputs=[1]))


def slurry_jobs(pack, rows):
    replication(pack, rows)
    crystal = read(pack, 'reaction/empty_crystal')
    assert crystal['chemical_input']['chemical'] == 'mekmm:unstable_dimensional_gas'
    assert crystal['fluid_input']['tag'] == 'c:fusion_fuel'
    assert crystal['chemical_output']['id'] == 'mekanism:nuclear_waste'
    assert crystal['item_input']['item'] == 'mekmm:scrap_box' and crystal['item_output']['id'] == 'mekmm:empty_crystal'
    rows.append(dict(id='empty_crystal', step='reacting', feature='uranium', requires='lithium',
                     items=[['jugcraft:scrap_box', crystal['item_input']['count']]],
                     results=[['jugcraft:empty_crystal', crystal['item_output']['count']]],
                     fluids=[['jugcraft:unstable_dimensional_gas', crystal['chemical_input']['amount']],
                             ['jugcraft:liquid_fusion_fuel', crystal['fluid_input']['amount']]],
                     fluid_results=[['jugcraft:nuclear_waste', crystal['chemical_output']['amount']]],
                     ticks=crystal['duration'], energy_per_tick=5))
    uu = read(pack, 'nucleosynthesizing/uu_matter')
    assert not uu['per_tick_usage'] and uu['chemical_input']['chemical'] == 'mekanism:antimatter'
    assert uu['item_input']['item'] == 'mekmm:empty_crystal' and uu['output']['id'] == 'mekmm:uu_matter'
    rows.append(dict(id='synthesize_uu_matter', step='nucleosynthesizing', feature='lithium',
                     items=[['jugcraft:empty_crystal', uu['item_input']['count']]],
                     results=[['jugcraft:uu_matter', uu['output']['count']]],
                     fluids=[['jugcraft:antimatter', uu['chemical_input']['amount']]], fluid_results=[],
                     ticks=uu['duration'], energy_per_tick=100_000))

    for form, item in [('bio', 'bio_fuel'), ('bio_block', 'bio_fuel_block')]:
        row = read(pack, 'dissolution/nutrient_solution/from_' + form)
        assert row['per_tick_usage'] and row['chemical_input']['chemical'] == 'mekmm:nutritional_paste'
        assert row['output']['id'] == 'mekmm:nutrient_solution'
        rows.append(dict(id='nutrient_solution_from_' + form, step='dissolving', feature='machines',
                         items=[['jugcraft:' + item, row['item_input']['count']]], results=[],
                         fluids=[['jugcraft:nutritional_paste_vapor', 200 * row['chemical_input']['amount']]],
                         fluid_results=[['jugcraft:nutrient_solution_gas', row['output']['amount']]],
                         ticks=200, energy_per_tick=400))


def silver_routes(pack, data, item):
    """Keep the shared silver crafts. Check both directions and the six heated recipes."""
    def check(key, native):
        source = read(pack, 'processing/silver/' + key)
        row = json.loads((data / f'recipe/{native}.json').read_bytes())
        assert row['type'] == source['type']
        assert row['result']['id'] == item(source['result']['id'])
        assert row['result'].get('count', 1) == source['result'].get('count', 1)
        assert any(c['feature'] == 'silver' for c in row['fabric:load_conditions'])
        return source, row

    for key, native, unpack, units, form in (
            ('storage_blocks/from_ingots', 'silver_block', 'ingot/from_block', 'silver_ingot_from_silver_block', 'ingots'),
            ('raw_storage_blocks/from_raw', 'raw_silver_block', 'raw/from_raw_block', 'raw_silver_from_raw_silver_block', 'raw_materials'),
            ('ingot/from_nuggets', 'silver_ingot_from_nuggets', 'nugget/from_ingot', 'silver_nugget', 'nuggets')):
        source, row = check(key, native)
        tag = 'c:' + form + '/silver'
        assert source['pattern'] == ['###', '#P#', '###'] and row['pattern'] == ['###'] * 3
        assert source['key']['#'] == {'tag': tag} and row['key'] == {'#': '#' + tag}
        inverse, output = check(unpack, units)
        assert item(source['key']['P']['item']) == output['result']['id']
        assert item(inverse['ingredients'][0]['item']) == row['result']['id']
        assert output['ingredients'] == (['#c:ingots/silver'] if form == 'nuggets' else [row['result']['id']])

    for form, material, tag in [('raw', 'raw_silver', 'raw_materials'), ('ore', 'silver_ore', 'ores'),
                                ('dust', 'silver_dust', 'dusts')]:
        for action in ('smelting', 'blasting'):
            source, row = check(f'ingot/from_{form}_{action}', f'silver_ingot_from_{action}_{material}')
            choice = source['ingredient']
            expected = [material] + (['deepslate_silver_ore'] if form == 'ore' else [])
            assert [item(v['item']) for v in (choice if isinstance(choice, list) else [choice])] == [
                'jugcraft:' + key for key in expected]
            assert row['ingredient'] == '#c:' + tag + '/silver' and source['cookingtime'] == row['cookingtime']


def machining_jobs(pack, data, ingredient):
    """Adapt MM jobs only where Jugcraft has the product. Keep local dies and downstream yields."""
    import batch_press
    import machines
    from generate_material_data import condition
    workshop = machines.machine_recipes()

    def job(kind, name, inputs, output, count, features=('machines',)):
        assert len(inputs) == {'lathing': 1, 'rolling_mill': 1, 'stamping': 2, 'pressing': 3}[kind]
        path = f'juganism/{kind}/{name}'
        recipe = dict(type='jugcraft:juganism_' + kind, ingredient=inputs[0][0], input_count=inputs[0][1],
                      result={'id': output, 'count': count}, time=200)
        for key, (part, amount) in zip(('extra_input', 'third_input'), inputs[1:]):
            recipe[key] = dict(ingredient=part, count=amount)
        gates = [condition(f)[0] for f in features]
        pack.put(data / f'recipe/{path}.json', {'fabric:load_conditions': gates, **recipe})
        pack.jobs.append(dict(recipe, id='jugcraft:' + path))

    def equivalent(process, name, result):
        source = pack.mm / f'data/mekmm/recipe/compat/immersiveengineering/{process}/{name}.json'
        row = json.loads(pack.read(source))
        assert row['neoforge:conditions'] == [{'type': 'neoforge:mod_loaded', 'modid': 'immersiveengineering'}]
        assert row['type'] == 'mekmm:' + process
        assert row['output']['id'] == 'immersiveengineering:' + result
        return row

    # Two steel rods per ingot are the same as the existing six rebar per three ingots.
    rod = equivalent('lathe', 'steel_stick', 'stick_steel')
    assert rod['input'] == {'count': 1, 'tag': 'c:ingots/steel'} and rod['output']['count'] == 2
    job('lathing', 'rebar', [(ingredient(rod['input']), 1)], 'jugcraft:rebar', 2)
    job('lathing', 'shaft_blank', [('jugcraft:steel_plate', 1)], 'jugcraft:steel_shaft_blank', 1)
    for key, raw, count in [('rod', 'pellets', 4), ('stick', 'rod', 2)]:
        job('lathing', 'hdpe_' + key, [('jugcraft:hdpe_' + raw, count)], 'jugcraft:hdpe_' + key, 1)

    for metal in ('copper', 'aluminum', 'silver'):
        output = 'jugcraft:' + metal + '_wire'
        local = next(r for r in workshop['wire_drawer'] if r['output'] == output and r['input'].endswith('_ingot'))
        # MM rolls a pair. Silver follows Jugcraft's own wire recipe.
        count = local['count']
        if metal != 'silver':
            row = equivalent('rolling_mill', metal + '_wire', 'wire_' + metal)
            assert row['input'] == {'count': 1, 'tag': 'c:ingots/' + metal}
            count = row['output']['count']
        job('rolling_mill', metal + '_wire', [(local['input'], 1)], output, count, local['features'])

    for _, row in batch_press.jobs(workshop):
        if row['station'] != 4:
            continue
        material, = row['ingredients']
        output = row['result']['id'].split(':')[1]
        count, amount = row['result']['count'], material['count']
        if output.endswith('_plate'):
            assert count == amount
            count = amount = 1
            metal = output.removesuffix('_plate')
            if metal in ('iron', 'copper', 'steel', 'aluminum', 'nickel', 'lead'):
                src = equivalent('stamper', output, 'plate_' + metal)
                assert src['mold'] == {'item': 'immersiveengineering:mold_plate', 'count': 1}
                assert src['input']['tag'] == 'c:ingots/' + metal and src['output']['count'] == count
        elif output == 'steel_shaft_blank':
            assert count == amount
            count = amount = 1
        job('stamping', output, [(material['ingredient'], amount), (row['tool']['id'], 1)], 'jugcraft:' + output, count)

    row = read(pack, 'presser/reflector')
    assert row['type'] == 'mekmm:pressing' and row['output'] == {'id': 'mekmm:reflector', 'count': 1}
    parts = [row[key + '_input'] for key in ('primary', 'secondary', 'tertiary')]
    bill = [(ingredient(p), p['count']) for p in parts]
    job('pressing', 'reflector', bill, 'jugcraft:reflector', 1, ('machines', 'silver'))
    # MM supplies enriched silver but no consumer. Allow a one-for-one substitution
    # for the silver backing without changing the original reflector job.
    assert bill[1] == ('#c:ingots/silver', 3)
    bill[1] = ('jugcraft:enriched_silver', 3)
    job('pressing', 'reflector_enriched', bill, 'jugcraft:reflector', 1, ('machines', 'silver'))
    # The network already owns the four presses and the printed components.
    import juganism_compat
    juganism_compat.processors(pack, ingredient, job)
    # Retain Jugcraft's industrial circuit bills alongside the network processors.
    for source in workshop['circuit_assembler']:
        if source['output'] == 'jugcraft:processor' or source.get('name') == 'advanced_circuit_wired':
            job('pressing', source.get('name', 'processor'), source['inputs'],
                source['output'], source['count'], source['features'])


def recipes(pack, data, ingredient, conditions):
    machining_jobs(pack, data, ingredient)
    def emit(name, recipe, *features):
        gates = conditions + [{'condition': 'jugcraft:feature_enabled', 'feature': key} for key in features]
        pack.put(data / f'recipe/juganism/{name}.json', {'fabric:load_conditions': gates, **recipe})
        if recipe['type'] != 'minecraft:crafting_shaped':
            pack.jobs.append(dict(recipe, id='jugcraft:juganism/' + name))

    # No grid is present in MM. A Large Heat Generator upgrades into a fully fitted collector.
    # The four reflectors are real removable inventory, including after automated crafting.
    water = json.loads(pack.read(pack.mm / 'data/mekmm/data_maps/fluid/solar_heat_fluid.json'))
    coolant = json.loads(pack.read(pack.core / 'data/mekanism/data_maps/mekanism/chemical/chemical_attribute_cooled_coolant.json'))
    assert water['values']['minecraft:water'] == {'consumption': 100, 'generation_modifier': 1.0}
    assert coolant['values']['mekanism:sodium'] == {'hot_variant': 'mekanism:superheated_sodium', 'thermal_enthalpy': 5.0}
    pack.put(data / f'recipe/juganism/{SOLAR}.json', {
        'fabric:load_conditions': conditions + [{'condition': 'jugcraft:feature_enabled', 'feature': key}
                                                 for key in ('silver', 'salt')],
        'type': 'jugcraft:energy_cube', 'category': 'misc', 'pattern': ['RPR', 'PHP', 'RPR'],
        'key': {'R': 'jugcraft:reflector', 'P': 'jugcraft:advanced_solar_generator', 'H': 'jugcraft:large_heat_generator'},
        'result': {'id': 'jugcraft:' + SOLAR, 'count': 1, 'components': {'minecraft:container': [
            {'slot': slot, 'item': {'id': 'jugcraft:reflector', 'count': 1}} for slot in range(4)]}}})

    for name in (CORE, *LARGE):
        if name == SOLAR:
            continue
        source_name = name.removeprefix('juganism_')
        src = json.loads(pack.read(pack.mm / f'data/mekmm/recipe/{source_name}.json'))
        assert src['type'] == 'mekanism:mek_data' and src['result']['id'] == 'mekmm:' + source_name
        requires = conditions
        if name in GENERATOR_BLOCKS or name == 'large_solar_neutron_activator':
            assert src['neoforge:conditions'] == [{'type': 'neoforge:mod_loaded', 'modid': 'mekanismgenerators'}]
            if name == 'large_solar_neutron_activator':
                requires = conditions + [{'condition': 'jugcraft:feature_enabled', 'feature': 'tin'}]
            elif name == WIND:
                requires = conditions + [{'condition': 'jugcraft:feature_enabled', 'feature': 'lithium'}]
        else:
            assert 'neoforge:conditions' not in src
            if name == 'large_antiprotonic_nucleosynthesizer':
                requires = conditions + [{'condition': 'jugcraft:feature_enabled', 'feature': 'uranium'}]
        pack.put(data / f'recipe/juganism/{name}.json', {
            'fabric:load_conditions': requires, 'category': 'misc',
            'type': 'jugcraft:energy_cube' if name in GENERATOR_BLOCKS else 'jugcraft:empty_parts',
            'pattern': src['pattern'], 'key': {k: ingredient(v) for k, v in src['key'].items()},
            'result': {'id': 'jugcraft:' + name, 'count': 1}})

    for block, (size, tier) in TANKS.items():
        paths = [f'{size}_chemical_tank/use_tank/{tier}']
        if tier != 'basic':
            paths.append(f'{size}_chemical_tank/{tier}')
        for path in paths:
            row = read(pack, path)
            assert row['type'] == 'mekanism:mek_data' and row['result'] == {'id': 'mekmm:' + block, 'count': 1}
            pack.put(data / f'recipe/juganism/{path}.json', {
                'fabric:load_conditions': conditions, 'type': 'jugcraft:tank_upgrade', 'category': 'misc',
                'pattern': row['pattern'], 'key': {k: ingredient(v) for k, v in row['key'].items()},
                'result': {'id': 'jugcraft:' + block, 'count': 1}})
    wand = read(pack, 'connector')
    assert wand['type'] == 'minecraft:crafting_shaped' and wand['result'] == {'id': 'mekmm:connector', 'count': 1}
    emit('connector', {'type': wand['type'], 'category': wand['category'], 'pattern': wand['pattern'],
                       'key': {k: ingredient(v) for k, v in wand['key'].items()},
                       'result': {'id': 'jugcraft:connector', 'count': 1}})
    for name in WIRELESS:
        row = read(pack, name)
        assert row['type'] == 'minecraft:crafting_shaped' and row['result'] == {'id': 'mekmm:' + name, 'count': 1}
        pack.put(data / f'recipe/juganism/{name}.json', {
            'fabric:load_conditions': conditions + ([{'condition': 'jugcraft:feature_enabled', 'feature': 'uranium'}]
                                                     if name == TRANSMITTER else []),
            'type': 'jugcraft:energy_cube', 'category': 'misc',
            'pattern': row['pattern'], 'key': {k: ingredient(v) for k, v in row['key'].items()},
            'result': {'id': 'jugcraft:' + name, 'count': 1}})
    machine = read(pack, COLLECTOR)
    assert machine['type'] == 'minecraft:crafting_shaped' and machine['result']['id'] == 'mekmm:' + COLLECTOR
    pack.put(data / f'recipe/juganism/{COLLECTOR}.json', {
        'fabric:load_conditions': conditions, 'type': 'jugcraft:empty_parts', 'category': machine['category'],
        'pattern': machine['pattern'], 'key': {k: ingredient(v) for k, v in machine['key'].items()},
        'result': {'id': 'jugcraft:' + COLLECTOR, 'count': 1}})
    for block in MACHINES:
        name = block
        if block in FACTORIES:
            tier, process = FACTORIES[block]
            name = f'factory/{tier}/{process}'
        row = read(pack, name)
        assert row['type'] == 'mekanism:mek_data' and row['result']['id'] == 'mekmm:' + block
        if block in MACHINING or block in REPLICATORS or 'centrifuging' in block:
            needs = [{'condition': 'jugcraft:feature_enabled', 'feature': 'lead'}] if 'centrifuging' in block else []
            pack.put(data / f'recipe/juganism/{name}.json', {
                'fabric:load_conditions': conditions + needs, 'type': 'jugcraft:empty_parts', 'category': row['category'],
                'pattern': row['pattern'], 'key': {k: ingredient(v) for k, v in row['key'].items()},
                'result': {'id': 'jugcraft:' + block, 'count': 1}})
            continue
        emit(name, dict(type='minecraft:crafting_shaped', category=row['category'], pattern=row['pattern'],
                        key={k: ingredient(v) for k, v in row['key'].items()},
                        result={'id': 'jugcraft:' + block, 'count': row['result']['count']}))

    import juganism_compat
    juganism_compat.planting(pack, ingredient, emit)
    plant = pack.mm / 'data/mekmm/recipe/planting'
    files = sorted(plant.rglob('*.json'))
    assert len(files) == 48
    for path in files:
        name = path.relative_to(plant.parent).with_suffix('').as_posix()
        row = read(pack, name)
        assert row['type'] == 'mekmm:planting' and row['item_input']['count'] == 1 and row['per_tick_usage']
        assert row['chemical_input'] == {'amount': 1, 'chemical': 'mekmm:nutrient_solution'}
        recipe = dict(type='jugcraft:juganism_planting', ingredient=ingredient(row['item_input']),
                      result=row['main_output'], time=200, infusion='nutrient_solution_gas', units=200)
        if 'secondary_output' in row:
            recipe['secondary'] = dict(result=row['secondary_output'], chance=row['secondary_chance'])
        elif 'secondaryOutput' in row:
            # The supplied beetroot file uses the earlier camel-case item format.
            recipe['secondary'] = dict(result={'id': row['secondaryOutput']['item'], 'count': 1},
                                       chance=row['secondaryChance'])
        emit(name, recipe)

    for material in ('dirt', 'stone', 'substrate'):
        name = 'recycler/from_' + material
        row = read(pack, name)
        assert row['type'] == 'mekmm:recycler' and row['input']['count'] == 1 and row['output']['count'] == 1
        emit(name, dict(type='jugcraft:juganism_recycling', ingredient=ingredient(row['input']),
                        result={'id': 'jugcraft:scrap', 'count': 1}, time=200, chance=row['chance']))
    # The source calls this file carbon, but both ends of the recipe specify silver.
    row = read(pack, 'enriching/enriched/carbon')
    assert row['input'] == {'tag': 'c:dusts/silver', 'count': 1}
    assert row['output'] == {'id': 'mekmm:enriched_silver', 'count': 1}
    emit('enriching/enriched_silver', dict(type='jugcraft:enriching', ingredient='#c:dusts/silver',
                                           result={'id': 'jugcraft:enriched_silver', 'count': 1}, time=200), 'silver')
    for key, source, gas, gates in ((DOLLS[0], 'mekanism:antimatter', 'antimatter', ('uranium',)),
                                     (DOLLS[1], 'mekmm:uu_matter', 'uu_matter_gas', ())):
        row = read(pack, 'compressing/' + key)
        assert row['per_tick_usage'] and row['chemical_input'] == {'amount': 1, 'chemical': source}
        assert row['item_input'] == {'item': 'mekmm:uu_matter', 'count': 64}
        assert row['output'] == {'id': 'mekmm:' + key, 'count': 1}
        emit('compressing/' + key, dict(type='jugcraft:compressing', ingredient='jugcraft:uu_matter',
             input_count=row['item_input']['count'], time=200, infusion=gas, units=200,
             result={'id': 'jugcraft:' + key, 'count': 1}), *gates)
    row = read(pack, 'compressing/scrap_box')
    assert row['per_tick_usage'] and row['chemical_input'] == {'amount': 1, 'chemical': 'mekanism:osmium'}
    emit('compressing/scrap_box', dict(type='jugcraft:compressing', ingredient='jugcraft:scrap',
                                      input_count=row['item_input']['count'], time=200, infusion='osmium',
                                      units=200, result={'id': 'jugcraft:scrap_box', 'count': 1}))
