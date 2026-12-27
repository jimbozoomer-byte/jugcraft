"""The owner's Engineering expansion in native Jugcraft format. Forge-style resource data only."""
import json

TIERS = ('basic', 'advanced', 'elite', 'ultimate')
ALLOYS = ('infused', 'reinforced', 'atomic')
FORGES = tuple(name for kind in ('alloy', 'circuit') for name in
               (kind + '_forge', *(f'{tier}_{kind}_forge_factory' for tier in TIERS)))


# The add-ons supply the cubes, infusions and the first builds. Their ENGINEERING
# jobs alone cannot bootstrap a craftable line. Keep these out of FORGES and out
# of the import ledger, even though the owner pack includes their recipe files.
OPTIONAL_FORGES = {
    'mekanism_extras': ('radiant', ('absolute', 'supreme', 'cosmic', 'infinite'),
                        ('radiance', 'thermonuclear', 'shining', 'spectrum')),
    'evolvedmekanism': ('exoversal', ('overclocked', 'quantum', 'dense', 'multiversal'),
                        ('hypercharged', 'subatomic', 'singular', 'exoversal'))
}


def forge_expansion(name, recipe):
    """Classify only the supplied conditional grids and jobs. Flag changed gates for review."""
    for mod, (family, tiers, alloys) in OPTIONAL_FORGES.items():
        if recipe.get('conditions') != [{'type': 'forge:mod_loaded', 'modid': mod}]:
            continue
        if name in {f'{tier}_{family}_forge' for tier in tiers}:
            expected = ('minecraft:crafting_shaped' if name.startswith(tiers[0] + '_')
                        else 'mekanismengineering:' + name + '_crafting')
            if recipe.get('type') == expected and recipe.get('result', {}).get('item') == 'mekanismengineering:' + name:
                return mod
        elif recipe.get('type') == 'mekanismengineering:alloy_forging':
            if name in {'alloy_forging_' + alloy for alloy in alloys}:
                return mod
            if family == 'radiant' and name in {'alloy_forging_circuit_' + tier for tier in tiers}:
                return mod
    return None


def forge_jobs(read, item):
    """Compile the supplied chain once. The server and recipe viewer use the same complete bills."""
    rows = []
    steps = [read('alloy_forging_' + step) for step in ALLOYS]
    batch = read('alloy_forging_infused_block')
    assert steps[0]['input'] == {'tag': 'forge:ingots/iron'}
    assert batch['input'] == {'tag': 'forge:storage_blocks/iron'}
    assert batch['result'] == dict(steps[0]['result'], count=9)
    assert batch['chemical'] == steps[0]['chemical'] and batch['amount'] == steps[0]['amount'] * 9
    assert [r['chemical'] for r in steps] == ['mekanism:' + key for key in ('redstone', 'diamond', 'refined_obsidian')]
    for i, step in enumerate(steps):
        assert step['type'] == batch['type'] == 'mekanismengineering:alloy_forging'
        assert step['result'] == {'item': 'mekanism:alloy_' + ALLOYS[i]}
        if i:
            assert step['input'] == steps[i - 1]['result']
    for start, source in enumerate(('minecraft:iron_ingot', 'jugcraft:infused_alloy', 'jugcraft:reinforced_alloy')):
        for count in ([1, 9] if start == 0 else [1]):
            costs = [0, 0, 0, 0]
            for i in range(start, len(steps)):
                costs[i] = steps[i]['amount'] * count
                rows.append(dict(kind='alloy', target=i + 1, input=source if count == 1 else 'minecraft:iron_block',
                                 result=item(steps[i]['result']['item']), count=count, costs=list(costs),
                                 ticks=(i + 1 - start) * (100 if count == 1 else 200)))
    for i, tier in enumerate(TIERS):
        for count, category in [(1, 'ingots'), (9, 'storage_blocks')]:
            job = read('circuit_forging/' + tier + '_control_circuit' + ('_block' if count == 9 else ''))
            assert job['type'] == 'mekanismengineering:circuit_forging' and job['tier'] == i + 1
            assert job['input'] == 'forge:' + category + '/osmium' and job['osmium'] == 1
            assert job['result']['id'] == 'mekanism:' + tier + '_control_circuit'
            assert job['result'].get('count', 1) == count
            costs = [job[k] if k in job else 0 for k in ('redstone', *ALLOYS)]
            assert costs == [count * 20] + [count * 2] * i + [0] * (3 - i)
            rows.append(dict(kind='circuit', target=i + 1,
                             input='jugcraft:osmium_' + ('ingot' if count == 1 else 'block'),
                             result=item(job['result']['id']), count=count, costs=costs,
                             ticks=200 if count == 1 else 400))
    return rows


def forges(port, res, item, ingredient, conditions):
    from model_writer import close_open_faces, separate_coplanar

    source = port.engineering / 'data/mekanismengineering/recipes'
    assets = res / 'assets/jugcraft'
    namespace = 'mekanismengineering'

    def read(key):
        return json.loads(port.read(source / (key + '.json')))

    port.put(res / 'jugcraft/juganism_forging.json', forge_jobs(read, item))
    for name in FORGES:
        kind = 'alloy' if 'alloy' in name else 'circuit'
        craft = read(name)
        factory = name.endswith('_factory')
        assert craft['conditions'] == [{'type': namespace + ':forge_enabled', 'forge': kind}]
        assert craft['result'] == {'item': namespace + ':' + name, 'count': 1}
        assert craft['type'] == (namespace + ':' + name + '_crafting' if factory else 'minecraft:crafting_shaped')
        keys = {}
        for key, node in craft['key'].items():
            if 'tag' in node:
                node = {'tag': node['tag'].replace('forge:', 'c:')}
            keys[key] = ingredient(node)
        port.put(res / f'data/jugcraft/recipe/juganism/{name}.json', {
            'fabric:load_conditions': conditions, 'category': 'misc',
            'type': 'jugcraft:forge_upgrade' if factory else 'minecraft:crafting_shaped',
            'pattern': craft['pattern'], 'key': keys, 'result': {'id': 'jugcraft:' + name, 'count': 1}})
        model = port.block_model(name, namespace)
        close_open_faces(model['elements'])
        separate_coplanar(model['elements'])
        port.put(assets / f'models/block/{name}.json', model)
        variants = {}
        states = json.loads(port.read(port.art[namespace] / f'blockstates/{name}.json'))
        for state, entry in states['variants'].items():
            assert entry['model'] == namespace + ':block/' + name
            variants[state.replace('active=', 'lit=')] = dict(entry, model='jugcraft:block/' + name)
        port.put(assets / f'blockstates/{name}.json', {'variants': variants})
        port.item(name, {'parent': 'jugcraft:block/' + name})


PETROGENIC = ('petrogenic_synthesizer', 'petrogenic_synthesis_plant')
MODULES = ('hydro_condenser_upgrade', 'magma_synthesizer_upgrade', 'source_stabilizer_upgrade')


def petrogenic(port, res, ingredient, condition):
    """Read the supplied rock selector, machine crafts, lamps, tanks and module artwork."""
    from model_writer import close_open_faces, separate_coplanar
    from copy import deepcopy

    namespace = 'mekanismengineering'
    source = port.engineering / 'data/mekanismengineering/recipes'
    art = port.art[namespace]
    assets = res / 'assets/jugcraft'
    single, plant = PETROGENIC

    def load(path):
        return json.loads(port.read(path))

    def mesh(name):
        model = port.block_model(name, namespace)
        for box in model['elements']:
            for face in box['faces'].values():
                face.pop('cullface', None)
        close_open_faces(model['elements'])
        separate_coplanar(model['elements'])
        return model

    def facing(states, key, name):
        for i, side in enumerate(('north', 'east', 'south', 'west')):
            states[f'{key},facing={side}'] = {'model': 'jugcraft:block/' + name, 'y': 90 * i}

    jobs = sorted([load(path) for path in (source / 'petrogenic').glob('*.json')], key=lambda r: r['order'])
    assert len(jobs) == 13 and len({row['result']['id'] for row in jobs}) == 13
    rows = []
    for index, row in enumerate(jobs):
        assert row['order'] == index and row['type'] == namespace + ':petrogenic'
        assert row['result']['count'] == 1 and row['result']['id'].startswith('minecraft:')
        assert min(row['water'], row['lava'], row['time'], row['energy']) > 0
        assert row['time'] * 10 % 1 == 0 and row['energy'] * 100 % 1 == 0
        rows.append(dict(result=row['result']['id'], water=row['water'], lava=row['lava'],
                         ticks=int(10 * row['time']), power=int(100 * row['energy'])))
    port.put(res / 'jugcraft/juganism_petrogenic.json', rows)

    for name in (*PETROGENIC, *MODULES):
        craft = load(source / (name + '.json'))
        assert craft['result'] == {'count': 1, 'item': namespace + ':' + name}
        keys = {}
        for key, node in craft['key'].items():
            if 'tag' in node:
                node = {'tag': node['tag'].replace('forge:', 'c:')}
            keys[key] = ingredient(node)
        conditions = condition('machines')
        if 'jugcraft:polonium_pellet' in keys.values():
            conditions += condition('uranium')
        port.put(res / f'data/jugcraft/recipe/juganism/{name}.json', {
            'fabric:load_conditions': conditions, 'category': 'misc',
            'type': 'jugcraft:empty_parts' if name in PETROGENIC else 'minecraft:crafting_shaped',
            'pattern': craft['pattern'], 'key': keys, 'result': {'id': 'jugcraft:' + name, 'count': 1}})
        if name in MODULES:
            model = load(art / f'models/item/{name}.json')
            model['textures']['layer0'] = port.texture(model['textures']['layer0'])
            port.item(name, model)

    variants = {}
    plant_states = {}
    for lit, suffix in (('false', ''), ('true', '_active')):
        port.put(assets / f'models/block/{single}{suffix}.json', mesh(single + suffix))
        facing(variants, f'lit={lit}', single + suffix)
        assembly = mesh(plant + '/part_x0_y1_z0' + suffix)
        if not suffix:
            assembly['display'] = load(art / f'models/block/{plant}.json')['display']
            cells = plant_shell(assembly['elements'])
            port.put(res / f'jugcraft/hearth/{plant}.json', cells)
        port.put(assets / f'models/block/{plant}{suffix}.json', assembly)
        facing(plant_states, f'part=1,lit={lit}', plant + suffix)
    port.put(assets / f'blockstates/{single}.json', {'variants': variants})
    port.item(single, {'parent': 'jugcraft:block/' + single})
    # An empty glass tower almost disappears at inventory scale. In the item
    # view alone, show both working fluids behind the original glass.
    icon = deepcopy(load(art / f'models/block/{plant}.json')['display'])
    icon['gui']['translation'] = [0, 0, 0]

    # Render the shell once at the middle layer. The four tower blocks independently
    # show fill and fitted modules, without a block entity renderer or ticker.
    air = {'model': 'minecraft:block/air'}
    for part, cell in enumerate(cells):
        x, y, z = cell['at']
        if part == 1:
            continue
        if y == 0 or z != 1 or x == 0:
            plant_states[f'part={part}'] = air
            continue
        liquid = 'water' if x == 1 else 'lava'
        plant_states[f'part={part},level=0'] = air
        source_name = plant + '/fluid_' + liquid if y == 1 else 'petrogenic_module_' + liquid
        template = port.block_model(source_name, namespace)
        for level in range(1, 5):
            name = f'{plant}_{liquid}_{"tank" if y == 1 else "bay"}_{level}'
            model = deepcopy(template)
            if y == 1:
                lo, hi = model['elements']
                top = -6 + level * 6.5
                if top <= 10:
                    lo['faces']['up'] = hi['faces']['up']
                    model['elements'] = [lo]
                if liquid == 'water':
                    model['textures']['fluid'] = 'jugcraft:block/distilled_water_still'
                for box in model['elements']:
                    box['to'][1] = min(box['to'][1], top)
                    for side in ('from', 'to'):
                        box[side][0] = round(box[side][0] - 16*x, 3)
                        box[side][2] -= 16
                    for face in box['faces'].values():
                        face.pop('tintindex', None)
                    if liquid == 'lava':
                        box['light_emission'] = 13
            else:
                base = model['elements'][0]
                model['elements'] = []
                for slot in range(level):
                    module = deepcopy(base)
                    for side in ('from', 'to'):
                        module[side][0] += 2.25 if slot % 2 else -2.25
                        module[side][1] += 11
                        module[side][2] += .25 if slot >= 2 else -4.25
                    module['light_emission'] = 9
                    model['elements'].append(module)
            close_open_faces(model['elements'])
            separate_coplanar(model['elements'])
            port.put(assets / f'models/block/{name}.json', model)
            facing(plant_states, f'part={part},level={level}', name)
    port.put(assets / f'blockstates/{plant}.json', {'variants': plant_states})
    miniature = mesh(plant + '/part_x0_y1_z0_active')
    miniature['display'] = icon
    for liquid in ('water', 'lava'):
        fluid = port.block_model(plant + '/fluid_' + liquid, namespace)
        miniature['textures'][liquid] = ('jugcraft:block/distilled_water_still' if liquid == 'water'
                                          else fluid['textures']['fluid'])
        for box in fluid['elements']:
            for face in box['faces'].values():
                face.pop('tintindex', None)
                face['texture'] = '#' + liquid
            box['light_emission'] = 9
            miniature['elements'].append(box)
    close_open_faces(miniature['elements'])
    separate_coplanar(miniature['elements'])
    port.item(plant, miniature)


def plant_shell(elements):
    """Project the centred, three-storey model onto occupied cells, relative to the bottom controller."""
    from itertools import product
    from math import ceil, floor
    assert not any('rotation' in e for e in elements)
    # Keep these indices stable across importer runs and artwork refinements.
    order = [(0, 0, 0), (0, 1, 0)] + [at for at in product(range(-1, 2), (0,), range(-1, 2)) if any(at)]
    order += [(x, y, 1) for x in (1, -1) for y in (1, 2)]
    cells = []
    for at in order:
        delta = (16 * at[0], 16 * (at[1]-1), 16 * at[2])
        boxes = []
        for box in elements:
            lo = [max(0, floor(v - n + .01)) for v, n in zip(box['from'], delta)]
            hi = [min(16, ceil(v - n - .01)) for v, n in zip(box['to'], delta)]
            if all(a < b for a, b in zip(lo, hi)):
                boxes.append(lo + hi)
        assert boxes, at
        if at[1] == 2:
            boxes.append([3, 11, 1, 13, 15, 11])
        cells.append({'at': at, 'boxes': boxes})
    return cells


PUMPS = ('quantum_fluid_pump', 'quantum_digital_pump')


def fit_shell(elements):
    # The outer LED overlays sit 0.19 px beyond the permitted box. Keep their
    # separation from the port faces by scaling the mesh and its pivots together.
    def fit(point):
        return [round(8 + .99 * (v - 8), 6) for v in point]
    for element in elements:
        for key in ('from', 'to'):
            element[key] = fit(element[key])
        if rotation := element.get('rotation'):
            rotation['origin'] = fit(rotation['origin'])


def pump_shell(elements):
    """Build a stable controller-first list of occupied cells from both working and idle pump meshes."""
    from itertools import product
    from math import ceil, cos, floor, radians, sin
    order = [(0, 0, 0), (0, 1, 0)]
    order += [p for p in product(range(-1, 2), range(3), range(-1, 2)) if p not in order]
    bounds = []
    for box in elements:
        lo, hi = box['from'], box['to']
        if any(a >= b for a, b in zip(lo, hi)):
            continue
        if turn := box.get('rotation'):
            assert turn['axis'] == 'x'
            a = radians(turn['angle'])
            _, cy, cz = turn['origin']
            corners = [(x, cy + (y-cy)*cos(a) - (z-cz)*sin(a), cz + (y-cy)*sin(a) + (z-cz)*cos(a))
                       for x, y, z in product(*zip(lo, hi))]
            lo, hi = zip(*[(min(axis), max(axis)) for axis in zip(*corners)])
        bounds.append((lo, hi))
    cells = []
    for x, y, z in order:
        delta = 16*x, 16*(y-1), 16*z
        boxes = []
        for low, high in bounds:
            lo = [max(0, floor(a-n+.01)) for a, n in zip(low, delta)]
            hi = [min(16, ceil(b-n-.01)) for b, n in zip(high, delta)]
            if all(a < b for a, b in zip(lo, hi)) and lo + hi not in boxes:
                boxes.append(lo + hi)
        if boxes:
            cells.append({'at': [x, y, z], 'boxes': boxes})
    assert cells[0]['at'] == [0, 0, 0] and cells[1]['at'] == [0, 1, 0]
    return cells


def pumps(port, res, ingredient, condition):
    from model_writer import close_open_faces, separate_coplanar
    namespace = 'mekanismengineering'
    source = port.engineering / 'data/mekanismengineering/recipes'
    assets = res / 'assets/jugcraft'
    for name in PUMPS:
        craft = json.loads(port.read(source / (name + '.json')))
        assert craft['result'] == {'count': 1, 'item': namespace + ':' + name}
        assert craft['type'] == namespace + (':quantum_pump_crafting' if name == PUMPS[0] else ':quantum_digital_pump_crafting')
        keys = {}
        for key, node in craft['key'].items():
            if 'tag' in node:
                node = {'tag': node['tag'].replace('forge:', 'c:')}
            keys[key] = ingredient(node)
        port.put(res / f'data/jugcraft/recipe/juganism/{name}.json', {
            'fabric:load_conditions': condition('machines'), 'category': 'misc', 'type': 'jugcraft:pump_upgrade',
            'pattern': craft['pattern'], 'key': keys, 'result': {'id': 'jugcraft:' + name, 'count': 1}})
        variants = {}
        elements = []
        for lit, suffix in (('false', ''), ('true', '_active')):
            model = port.block_model(name + suffix, namespace)
            if name == 'quantum_digital_pump':
                fit_shell(model['elements'])
            for box in model['elements']:
                for face in box['faces'].values():
                    face.pop('cullface', None)
            close_open_faces(model['elements'])
            separate_coplanar(model['elements'])
            elements.extend(model['elements'])
            model['display']['gui']['translation'] = [0, 0, 0]
            port.put(assets / f'models/block/{name}{suffix}.json', model)
            for turn, side in enumerate(('north', 'east', 'south', 'west')):
                variants[f'part=1,facing={side},lit={lit}'] = {
                    'model': 'jugcraft:block/' + name + suffix, 'y': 90 * turn}
        cells = pump_shell(elements)
        port.put(res / f'jugcraft/hearth/{name}.json', cells)
        for index in range(len(cells)):
            if index != 1:
                variants[f'part={index}'] = {'model': 'minecraft:block/air'}
        port.put(assets / f'blockstates/{name}.json', {'variants': variants})
        port.item(name, {'parent': 'jugcraft:block/' + name})

RECEIVERS = tuple(tier + '_quantum_energy_receiver' for tier in TIERS)
CHARGERS = (*RECEIVERS, 'quantum_chargepad')


def grid(port, res, name, ingredient, conditions, kind, serializer, result=None):
    namespace = 'mekanismengineering'
    source = port.engineering / 'data/mekanismengineering/recipes'
    craft = json.loads(port.read(source / (name + '.json')))
    assert craft['type'] == kind and 'conditions' not in craft, name
    result = result or name
    assert craft['result'] == {'count': 1, 'item': f'{namespace}:{result}'}, name
    keys = {k: ingredient({'tag': v['tag'].replace('forge:', 'c:')} if 'tag' in v else v)
            for k, v in craft['key'].items()}
    port.put(res / f'data/jugcraft/recipe/juganism/{name}.json', {
        'fabric:load_conditions': conditions, 'category': craft['category'], 'type': serializer,
        'pattern': craft['pattern'], 'key': keys, 'result': {'id': 'jugcraft:' + result, 'count': 1}})


def oriented(port, res, name, tall=False):
    # The source blockstates specify both wall and floor mounting. Preserve the same rotations on every face.
    from model_writer import close_open_faces, separate_coplanar
    source = port.engineering / 'assets/mekanismengineering'
    assets = res / 'assets/jugcraft'
    states = json.loads(port.read(source / f'blockstates/{name}.json'))['variants']
    variants = {}
    meshes = set()
    for selector, variant in states.items():
        mesh = variant['model'].split('/')[-1]
        assert mesh in (name, name + '_active'), mesh
        meshes.add(mesh)
        variant['model'] = 'jugcraft:block/' + mesh
        for dim in ('x', 'y'):
            if dim in variant:
                variant[dim] %= 360
        key = selector.replace('active=', 'lit=')
        variants[key + (',half=lower' if tall else '')] = variant
    if tall:
        variants['half=upper'] = {'model': 'minecraft:block/air'}
    port.put(assets / f'blockstates/{name}.json', {'variants': variants})
    for key in sorted(meshes):
        model = port.block_model(key, 'mekanismengineering')
        if model.get('parent') == 'minecraft:block/orientable' and 'elements' not in model:
            if 'bottom' in model['textures']:
                model['parent'] = 'minecraft:block/orientable_with_bottom'
            port.put(assets / f'models/block/{key}.json', model)
            continue
        model['parent'] = 'minecraft:block/block'
        for box in model['elements']:
            for face in box['faces'].values():
                face.pop('cullface', None)
        close_open_faces(model['elements'])
        separate_coplanar(model['elements'])
        port.put(assets / f'models/block/{key}.json', model)
    item = json.loads(port.read(source / f'models/item/{name}.json'))
    assert item['parent'].split('/')[-1] in meshes
    item['parent'] = item['parent'].replace('mekanismengineering:', 'jugcraft:')
    port.item(name, item)


def chargers(port, res, ingredient, condition):
    for name in CHARGERS:
        kind = ('minecraft:crafting_shaped' if name == RECEIVERS[0] else
                'mekanismengineering:receiver_upgrade' if name in RECEIVERS else
                'mekanismengineering:quantum_chargepad_crafting')
        grid(port, res, name, ingredient, condition('machines'), kind, 'jugcraft:quantum_charger')
        oriented(port, res, name)


CONTROLLER, TABLET = 'quantum_network_controller', 'quantum_network_tablet'


def network(port, res, ingredient, condition):
    for name, other in ((CONTROLLER, TABLET), (TABLET, CONTROLLER)):
        grid(port, res, name, ingredient, condition('machines'), 'minecraft:crafting_shaped', 'minecraft:crafting_shaped')
        transform = name + '_to_' + other.rsplit('_', 1)[1]
        grid(port, res, transform, ingredient, condition('machines'), 'mekanismengineering:quantum_network_convert',
             'minecraft:crafting_shaped', result=other)
    oriented(port, res, CONTROLLER)
    source = port.engineering / 'assets/mekanismengineering'
    model = json.loads(port.read(source / f'models/item/{TABLET}.json'))
    model['textures']['layer0'] = port.texture(model['textures']['layer0'])
    port.item(TABLET, model)


RADIOACTIVE = 'radioactive_quantum_entangloporter'


def radioactive(port, res, ingredient, condition):
    grid(port, res, RADIOACTIVE, ingredient, condition('machines') + condition('uranium'),
         'minecraft:crafting_shaped', 'minecraft:crafting_shaped')
    oriented(port, res, RADIOACTIVE)


MINER, REMOTE = 'quantum_digital_miner', 'digital_miner_surveyor'


def miner(port, res, ingredient, condition):
    grid(port, res, MINER, ingredient, condition('machines') + condition('lead') + condition('lithium'),
         'mekanismengineering:quantum_miner_crafting', 'jugcraft:miner_upgrade')
    grid(port, res, 'digital_miner_companion', ingredient, condition('machines'), 'mekanism:mek_data',
         'jugcraft:miner_upgrade', REMOTE)
    port.digital_miner(MINER, 'mekanismengineering')
    assets = res / 'assets/jugcraft'
    original = port.engineering / 'assets/mekanismengineering/models/item'

    def layer(model, key):
        assert model['parent'] == 'minecraft:item/generated'
        layers = {k: port.texture(v) for k, v in model['textures'].items()}
        port.put(assets / f'models/item/{key}.json', {'parent': model['parent'], 'textures': layers})
        return {'type': 'minecraft:model', 'model': 'jugcraft:item/' + key}

    # The supplied animated multilayer display stays in hand. A dedicated 16px
    # sprite uses a ten-pixel strip instead of illegibly small percentage lettering.
    def icon(key, state, step):
        import io
        from PIL import Image
        colors = dict(o='16191e', h='ebf3f3', s='98aab0', d='48545b', g='d49e43', l='ffdf82',
                      b='0c2a20', v='1d5847', m='3afe9a', r='c34a44', p='fbad46')
        rows = [
            '..........oooo..',
            '..........oXXo..',
            '...........oo...',
            '...oooooooooo...',
            '.oohssssssssdoo.',
            'ohdddddddddddddo',
            'osobbbbbbbbbbodo',
            'osobvbbvbbvbbodo',
            'osobbbbbbbbbbodo',
            'osobbbbbbbbbbodo',
            'osovvvvvvvvvvodo',
            'osoooooooooooodo',
            'odsgdgdgdgdgsddo',
            '.oddddddddddddo.',
            '..oooooooooooo..',
            '................',
        ]
        rows[1] = rows[1].replace('X', 'drmpl'[state])
        if state in (2, 3, 4):
            n = 10 if state == 4 else step
            rows[10] = 'oso' + ('p' if state == 3 else 'm') * n + 'v' * (10 - n) + 'odo'
            glyph = {2: ('mbb', 'mmm', 'mbb'), 3: ('pbp', 'pbp', 'pbp'), 4: ('bbm', 'mbm', 'bmb')}[state]
            for y, run in enumerate(glyph, 7):
                rows[y] = rows[y][:6] + run + rows[y][9:]
        assert all(len(row) == 16 for row in rows), rows
        image = Image.new('RGBA', (16, 16))
        image.putdata([tuple(bytes.fromhex(colors[c])) + (255,) if c != '.' else (0, 0, 0, 0)
                       for row in rows for c in row])
        buf = io.BytesIO()
        image.save(buf, format='PNG')
        sprite = 'item/juganism/companion/icon_' + str(10 * state + step)
        port.put(assets / ('textures/' + sprite + '.png'), buf.getvalue())
        port.put(assets / f'models/item/{key}.json', {'parent': 'minecraft:item/generated',
                                                       'textures': {'layer0': 'jugcraft:' + sprite}})
        return {'type': 'minecraft:model', 'model': 'jugcraft:item/' + key}

    body = json.loads(port.read(original / (REMOTE + '.json')))
    entries, icons = [], []
    for override in body['overrides']:
        variant = override['model'].rsplit('/', 1)[1]
        state = override['predicate']['mekanismengineering:state']
        step = override['predicate'].get('mekanismengineering:progress', 0)
        model = json.loads(port.read(original / 'companion' / (variant + '.json')))
        entries.append({'threshold': 10 * state + step, 'model': layer(model, 'companion/' + variant)})
        icons.append({'threshold': 10 * state + step, 'model': icon('companion/icon_' + variant, state, step)})
    base = {'type': 'minecraft:range_dispatch', 'property': 'minecraft:custom_model_data', 'index': 0}
    port.put(assets / f'items/{REMOTE}.json', {'hand_animation_on_swap': False, 'model': {
        'type': 'minecraft:select', 'property': 'minecraft:display_context',
        'cases': [{'when': ['gui', 'ground', 'fixed', 'head'],
                   'model': dict(base, entries=icons, fallback=icon(REMOTE, 0, 0))}],
        'fallback': dict(base, entries=entries, fallback=layer(body, 'companion/off'))}})


DISTRIBUTOR = 'precision_logistical_distributor'
UPGRADE_CONTROLLER = 'precision_upgrade_controller'
TELEPORTER = 'quantum_portable_teleporter'


CLOCKS = tuple(tier + '_time_overclocker' for tier in (*TIERS, 'supraquantum', 'quantum_digital'))


def clocks(port, res, ingredient, condition):
    namespace = 'mekanismengineering'
    source = port.engineering / 'data/mekanismengineering/recipes'
    art = port.engineering / 'assets/mekanismengineering'
    assets = res / 'assets/jugcraft'
    for index, name in enumerate(CLOCKS):
        path = name + ('_laser' if index == 4 else '')
        grid = json.loads(port.read(source / (path + '.json')))
        assert grid['type'] == ('minecraft:crafting_shaped' if not index else namespace + ':overclocker_upgrade')
        assert grid['result'] == {'count': 1, 'item': namespace + ':' + name}
        assert grid['conditions'][-1] == {'type': namespace + ':overclocker_enabled'}
        if index == 4:
            # GENERATORS ships in Jugcraft. The no-GENERATORS alternative cannot bypass the laser requirement.
            alt = json.loads(port.read(source / (name + '.json')))
            assert alt['conditions'][0] == {'type': 'forge:not', 'value': grid['conditions'][0]}
            assert grid['conditions'][0] == {'type': 'forge:mod_loaded', 'modid': 'mekanismgenerators'}
            assert alt['key'].pop('L') == {'item': 'mekanism:structural_glass'}
            assert alt['key'] == {k: v for k, v in grid['key'].items() if k != 'L'}
            assert alt['pattern'] == grid['pattern'] and alt['result'] == grid['result']
        keys = {k: ingredient({'tag': v['tag'].replace('forge:', 'c:')} if 'tag' in v else v)
                for k, v in grid['key'].items()}
        features = condition('machines') + condition('uranium')
        if index == 5:
            features += condition('lead') + condition('lithium')
        port.put(res / f'data/jugcraft/recipe/juganism/{name}.json', {
            'fabric:load_conditions': features, 'category': 'misc', 'type': 'jugcraft:overclocker_upgrade',
            'pattern': grid['pattern'], 'key': keys, 'result': {'id': 'jugcraft:' + name, 'count': 1}})
        if index == 5:
            port.digital_miner(name, namespace)
            continue
        states = json.loads(port.read(art / f'blockstates/{name}.json'))['variants']
        variants = {}
        for selector, variant in states.items():
            variant['model'] = variant['model'].replace(namespace + ':', 'jugcraft:')
            if 'y' in variant:
                variant['y'] %= 360
            variants[selector.replace('active=', 'lit=')] = variant
        port.put(assets / f'blockstates/{name}.json', {'variants': variants})
        for key in (name, name + '_off'):
            model = port.block_model(key, namespace)
            port.put(assets / f'models/block/{key}.json', model)
        item = json.loads(port.read(art / f'models/item/{name}.json'))
        assert item['parent'] == namespace + ':block/' + name
        item['parent'] = 'jugcraft:block/' + name
        port.item(name, item)


def teleporter(port, res, ingredient, condition):
    grid(port, res, TELEPORTER, ingredient, condition('machines') + condition('uranium'),
         'mekanismengineering:teleporter_upgrade', 'jugcraft:teleporter_upgrade')
    source = port.engineering / 'assets/mekanismengineering'
    model = json.loads(port.read(source / f'models/item/{TELEPORTER}.json'))
    model['textures']['layer0'] = port.texture(model['textures']['layer0'])
    port.item(TELEPORTER, model)


CONSTRUCTOR = 'precision_multiblock_constructor'


def constructor(port, res, ingredient, condition):
    grid(port, res, CONSTRUCTOR, ingredient, condition('machines'),
         'minecraft:crafting_shaped', 'minecraft:crafting_shaped')
    oriented(port, res, CONSTRUCTOR, tall=True)


def upgrade_controller(port, res, ingredient, condition):
    grid(port, res, UPGRADE_CONTROLLER, ingredient, condition('machines'),
         'minecraft:crafting_shaped', 'minecraft:crafting_shaped')
    oriented(port, res, UPGRADE_CONTROLLER)
    source = port.engineering / 'assets/mekanismengineering/guide/upgrade_controller.json'
    tips = json.loads(port.read(source))['tips']
    # Locally the packed controller uses the normal block loot path.
    port.put(res / 'assets/jugcraft/juganism/upgrade_controller_tips.json',
             [{'title': tip['title'], 'icon': 'jugcraft:' + UPGRADE_CONTROLLER, 'text': [tip['text']]}
              for tip in tips if tip['title'] != 'Break it, keep everything'])


def distributor(port, res, ingredient, condition):
    from struct import unpack
    grid(port, res, DISTRIBUTOR, ingredient, condition('machines'), 'minecraft:crafting_shaped',
         'minecraft:crafting_shaped')
    source = port.engineering / 'assets/mekanismengineering'
    assets = res / 'assets/jugcraft'
    states = json.loads(port.read(source / f'blockstates/{DISTRIBUTOR}.json'))['variants']
    variants = {}
    for selector, variant in states.items():
        assert variant['model'] == 'mekanismengineering:block/' + DISTRIBUTOR
        variant['model'] = 'jugcraft:block/' + DISTRIBUTOR
        variants[selector.replace('active=', 'lit=')] = variant
    port.put(assets / f'blockstates/{DISTRIBUTOR}.json', {'variants': variants})
    port.put(assets / f'models/block/{DISTRIBUTOR}.json', port.block_model(DISTRIBUTOR, 'mekanismengineering'))
    item = json.loads(port.read(source / f'models/item/{DISTRIBUTOR}.json'))
    item['parent'] = item['parent'].replace('mekanismengineering:', 'jugcraft:')
    port.item(DISTRIBUTOR, item)
    # Relative ports change independently. Render only the configured faces instead of baking 4**6 combinations.
    template = json.loads(port.read(source / 'models/block/template/cube_all_led.json'))
    assert len(template['elements']) == 2
    for mode in ('input', 'output', 'io'):
        model = json.loads(port.read(source / f'models/block/{DISTRIBUTOR}_port_{mode}.json'))
        assert model['parent'] == 'mekanismengineering:block/template/cube_all_led'
        if mode == 'input':
            port.texture(model['textures']['all'])
        path = port.texture(model['textures']['led'])
        image = assets / 'textures' / (path.split(':')[1] + '.png')
        width, height = unpack(
            '>II', port.generated[image.relative_to(res).as_posix()][16:24])
        assert height == width, (width, height)


GUIDE = 'juganism_engineering_guide'


def guide(port, res, ingredient, condition):
    source = port.engineering / 'assets/mekanismengineering'
    recipe = json.loads(port.read(port.engineering / 'data/mekanismengineering/recipes/guide_book.json'))
    assert recipe['type'] == 'minecraft:crafting_shapeless'
    assert recipe['result'] == {'item': 'mekanismengineering:guide_book', 'count': 1}
    ingredients = [ingredient(value) for value in recipe['ingredients']]
    assert sorted(ingredients) == ['jugcraft:infused_alloy', 'minecraft:book']
    port.put(res / f'data/jugcraft/recipe/juganism/{GUIDE}.json', {
        'fabric:load_conditions': condition('machines'), 'type': recipe['type'], 'category': recipe['category'],
        'ingredients': ingredients, 'result': {'id': 'jugcraft:' + GUIDE, 'count': 1}})
    model = json.loads(port.read(source / 'models/item/guide_book.json'))
    model['textures']['layer0'] = port.texture(model['textures']['layer0'])
    port.item(GUIDE, model)
    index = json.loads(port.read(source / 'guide/index.json'))['chapters']
    assert {'start_here', 'distributor', 'alloy_forge', 'pumps', 'quantum_miner'}.issubset(index)
    # Only include advice that applies to the native machines. The owner's remaining chapters
    # describe several devices and screens that are not available in Jugcraft yet.
    tips = json.loads(port.read(source / 'guide/distributor.json'))['tips']
    port.put(res / 'assets/jugcraft/juganism/distributor_tips.json',
             [{'title': tip['title'], 'icon': 'jugcraft:' + DISTRIBUTOR, 'text': [tip['text']]} for tip in tips])


def guide_chapters(chapters):
    from pathlib import Path
    root = Path(__file__).resolve().parents[1] / 'src/main/resources'
    source = next(c['pages'] for c in chapters if c['title'] == 'JUGANISM')
    starters = next(c['pages'] for c in chapters if c['title'] == 'Getting Started')
    by_name = {page['title']: page for page in (*starters, *source)}
    # Topics share the original pages, including their ingredient grids and output counts.
    # Keep links title-based so adding a page cannot silently point a topic at a different machine.
    topics = []
    used = set()

    def section(group, title, hint, *names):
        pages = [by_name[name] for name in names]
        used.update(names)
        tips = {'Item routing': 'distributor', 'Upgrades': 'upgrade_controller'}.get(title)
        if tips:
            path = root / f'assets/jugcraft/juganism/{tips}_tips.json'
            pages.extend(json.loads(path.read_bytes()))
        topics.append({'group': group, 'title': title, 'hint': hint, 'icon': pages[0]['icon'], 'pages': pages})

    section('Start here', 'First steps', 'Make your first circuit',
            'Engineering Guide', 'Which machine first?', 'Your First Power', 'Your First Circuit',
            'Power from Redstone', 'Infusing Steel', 'Basic Universal Cable', 'Enrichment Chamber',
            'Start a line', 'Machine sides', 'Four more circuits', 'Wire the square', 'Feed the Infuser',
            'Stock the glass line', 'Stack the glass line', 'Power the glass line',
            'Automatic output', 'Sizing your power')
    section('Start here', 'First machines', 'Make circuits and alloys',
            'Enrichment Chamber', 'Energized Smelter', 'JUGANISM Crusher', 'Dust for upgrades',
            'Infused Alloy', 'Advanced Circuit', 'Reinforced Alloy', 'Elite Circuit',
            'Refined Obsidian Dust', 'Atomic Alloy', 'Ultimate Circuit', 'Energy Tablet', 'Energy Cube',
            'Advanced Energy Cube', 'Elite Energy Cube', 'Ultimate Energy Cube',
            'Parallel Processing', 'Tier Installers', 'Assembly Table')
    section('Start here', 'Alloy Forge', 'Produce alloys in batches',
            'Alloy Forge', 'Forge batches', 'Forge connections', 'Basic Alloy Factory',
            'Advanced Alloy Factory', 'Elite Alloy Factory', 'Ultimate Alloy Factory')
    section('Start here', 'Circuit Forge', 'Scale up circuit production',
            'Circuit Forge', 'Forge batches', 'Forge connections', 'Basic Circuit Factory',
            'Advanced Circuit Factory', 'Elite Circuit Factory', 'Ultimate Circuit Factory')
    section('Start here', 'Upgrades', 'Fit or collect upgrades',
            'Upgrade Controller', 'One per machine', 'Collect extras', 'Speed Upgrade', 'Energy Upgrade',
            'Chemical Upgrade', 'Muffling Upgrade', 'Tier Installers', 'Advanced Tier Installer',
            'Elite Tier Installer', 'Ultimate Tier Installer')
    section('Start here', 'Construction', 'Preview large machines',
            'Multiblock Constructor', 'Build and repair', 'Blueprint Table', 'Blueprint Builder', 'At the stake', 'Builder supplies', 'Builder speed',
            'Running large plants', 'Cardboard Box')

    section('Automation', 'Item routing', 'Split stacks and sort by filter',
            'Precision Distributor', 'Splitting a stack', 'Logistical Transporter', 'Logistical Sorter',
            'Sorting a barrel', 'Sort by tag', 'Restrictive Transporter', 'Diversion Transporter', 'Faster lines',
            'Bins', 'Packing a bin')
    section('Automation', 'Machine sides', 'Set ports and auto-eject',
            'Machine sides', 'Automatic output', 'Start a line', 'Four more circuits', 'Wire the square',
            'Feed the Infuser', 'Stock the glass line', 'Stack the glass line', 'Power the glass line',
            'Gauge Dropper', 'Configuration Card',
            'Network Reader', 'Dictionary')
    section('Automation', 'Storage', 'Secure items and build tanks',
            'Security Desk', 'Personal Chest', 'Personal Barrel', 'Fluid Tanks', 'Chemical Tanks',
            'Mid Chemical Tank', 'Max Chemical Tank', 'Larger tanks', 'Dynamic Tank', 'Structural Glass', 'Dynamic Valve')
    section('Automation', 'QIO storage', 'Move items and manage drives',
            'QIO Drive Array', 'QIO Drive', 'QIO Dashboard', 'Portable QIO Dashboard', 'Craft in QIO', 'QIO Importer',
            'QIO Exporter', 'QIO Redstone Adapter', 'Hyper-Dense QIO Drive', 'Time-Dilating QIO Drive',
            'Supermassive Drive')
    section('Automation', 'Auto crafting', 'Save formulas and queue work',
            'QIO Autocrafter', 'Order a craft', 'Check your queue', 'Formulaic Assemblicator',
            'Repeating a formula', 'Reserve supplies')
    section('Automation', 'Digital mining', 'Survey, filter and backfill',
            'Digital Miner', 'Seismic Vibrator', 'Seismic Reader', 'Quantum Digital Miner', 'Plan a dig',
            'Supply the miner', 'Search for blocks', 'Backfill by rule', 'Filter library', 'Miner warnings',
            'Digital Miner Companion', 'Dimensional Stabilizer', 'Stone Generator Upgrade', 'Anchor Upgrade')

    section('Materials', 'Ore processing', 'Get 3 to 5 ingots per ore',
            'Triple ore', 'Four ingots per ore', 'Osmium Compressor', 'Five ingots per ore', 'Acid by hand',
            'Dissolution Chamber', 'Chemical Washer', 'Chemical Crystallizer', 'Oredictionificator',
            'Chemical Oxidizer', 'Tin and lead', 'Choosing a feed', 'Steel and osmium blocks', 'Fluorite')
    section('Materials', 'Machining', 'Roll, stamp and print parts',
            'CNC Rolling Mill', 'CNC Lathe', 'CNC Stamper', 'Presser', 'Print circuits', 'Network chips',
            'Silver backing', 'Workshop dolls', 'Press circuits', 'Pressing Factories', 'Nine at a time')
    section('Materials', 'Pumps', 'Collect fluids and drain lakes',
            'Electric Pump', 'Industrial Fluid Pump', 'How much water?', 'Source Stabilizer',
            'Quantum Digital Pump', 'Drain a lake', 'Choose the outlet', 'Fluidic Plenisher',
            'Mechanical Pipe')
    section('Materials', 'Stone', 'Mix water and lava',
            'Petrogenic Synthesizer', 'Supply and speed', 'Synthesis Plant', 'Plant connections',
            'Eight at once', 'Hydro Condenser', 'Magma Synthesizer', 'Precision Sawmill', 'Combiner',
            'Sawdust paper')
    section('Materials', 'Chemistry', 'Split fluids and make acid',
            'Electrolytic Separator', 'Pressurized Tube', 'Chemical Infuser', 'Rotary Condensentrator',
            'Bottling steam', 'Liquid Hydrogen', 'Making sulfuric acid', 'Thermal Evaporation', 'Evaporation Controller',
            'Evaporation Valve', 'Lithium from water', 'Salt from brine')
    section('Materials', 'Plastic and dye', 'Make HDPE and color blocks',
            'Pressurized Reaction Chamber', 'From plants to plastic', 'HDPE Pellets', 'HDPE Sheet', 'HDPE Rod', 'Recovering hydrogen',
            'Building with gases', 'Ancient debris', 'Mixing dyes', 'Pigment Extractor', 'Pigment Mixer',
            'Dye Base', 'Painting Machine', 'Colored HDPE', 'HDPE Fences', 'Slick HDPE', 'HDPE Roads', 'Glow Panels')

    section('Power', 'Generators', 'Use fuel, sunlight or wind',
            'Your First Power', 'Bio Generator', 'Electrolytic Core', 'Gas Burner', 'Solar Cell',
            'Solar Generator', 'Advanced Solar Generator', 'Wind Generator', 'Sizing your power')
    section('Power', 'Large plants', 'Set up towers and mirrors',
            'Large Heat Generator', 'Large Gas Burner', 'Large Wind Generator', 'Solar Heat Generator',
            'Connect the trough', 'Look after the mirrors', 'Running large plants')
    section('Power', 'Wireless power', 'Charge gear around your base',
            'Wireless power', 'Receiver upgrades', 'Chargepad', 'Quantum Chargepad', 'Wireless Charging',
            'Wireless Transmission', 'Connector', 'Network Controller', 'Network Tablet',
            'Quantum Entangloporter', 'Separate gas links', 'Drain before moving')
    section('Power', 'Steam and storage', 'Build boilers and turbines',
            'Fuelwood Heater', 'Resistive Heater', 'Thermodynamic Conductor', 'Build a boiler',
            'Superheating Element', 'Boiler valves', 'Sodium cooling', 'Return the coolant', 'Build a turbine',
            'Cap the shaft', 'Steam to JE', 'Return the water', 'Induction Matrix', 'Induction Cell',
            'Induction Provider', 'Induction Port', 'Advanced Induction Cell', 'Elite Induction Cell',
            'Ultimate Induction Cell', 'Advanced Induction Provider', 'Elite Induction Provider',
            'Ultimate Induction Provider')
    section('Power', 'Fission', 'Handle fuel and waste',
            'Reprocessing fuel', 'Isotopic Centrifuge', 'Solar Neutron Activator', 'Fission Reactor Casing',
            'Fission Reactor Port', 'Fission Fuel Assembly', 'Control Rod Assembly', 'Reactor Logic Adapter',
            'Radioactive Waste Barrel', 'Polonium Pellet', 'Plutonium Pellet', 'Dosimeter', 'Geiger Counter')
    section('Power', 'Fusion reactor', 'Ignite D-T fuel with lasers',
            'Fusion Reactor Frame', 'Reactor Glass', 'Fusion Reactor Port', 'Making D-T Fuel',
            'Laser Focus Matrix', 'Fusion Reactor Controller', 'Fusion Reactor Logic Adapter', 'Heavy water')

    section('Field gear', 'Travel', 'Link gates and teleport',
            'Teleportation Core', 'Teleporter Frame', 'Teleporter', 'Portable Teleporter',
            'Quantum Portable Teleporter', 'Checking a landing')
    section('Field gear', 'Movement', 'Dive, fly and land safely',
            'Free Runners', 'Armored Free Runners', 'Scuba Mask', 'Scuba Tank', 'Jetpack', 'Armored Jetpack',
            'HDPE Reinforced Elytra')
    section('Field gear', 'Robit and tools', 'Choose a helper and gear',
            'Robit', 'Paint Robit', 'Dictionary', 'Gauge Dropper', 'Network Reader', 'Industrial Alarm',
            'Lift Balloons', 'Walkie-Talkie', 'Obsidian TNT')
    section('Field gear', 'Meka-Tool', 'Mine, farm and shape tunnels',
            'Atomic Disassembler', 'Meka-Tool', 'Modification Station', 'Module Base', 'Mining a vein',
            'Shaping a tunnel', 'Farming with the tool', 'Shearing', 'Attack Amplification',
            'Tool teleportation')
    section('Field gear', 'MekaSuit', 'Power armor and fit modules',
            'MekaSuit', 'Modification Station', 'Module Base', 'Geothermal Generator Unit',
            'Solar Recharging Unit', 'Hydraulic Propulsion Unit', 'Locomotive Boosting Unit',
            'Gyroscopic Stabilization', 'Hydrostatic Repulsor', 'Motorized Servo', 'Soul Surfer',
            'Frost Walker', 'Magnetic Attraction', 'Nutritional Injection', 'Jetpack Unit',
            'Gravitational Modulation', 'Elytra Unit', 'Color Modulation', 'Laser Dissipation')
    section('Field gear', 'Weapons', 'Fit PvE weapon upgrades',
            'Flamethrower', 'Electric Bow', 'Meka-Bow', 'Fiberglass Bow Limb', 'Bow Riser', 'Energy arrows',
            'Bow handling', 'Meka-Tana', 'Katana Blade', 'Meka-Gun', 'Fiber Optic Glass', 'Weapon upgrades', 'Magnetizer')

    section('Advanced', 'Factory lines', 'Run several jobs at once',
            'Planting Station', 'Indoor harvest', 'Kitchen cuts', 'More lanes', 'Shared tanks',
            'Food by the stack', 'Chemical factories', 'Make nutrient gas', 'Nutritional Liquifier',
            'Canteen')
    section('Advanced', 'Bulk processing', 'Process gas and pigments',
            'Large machines', 'Advanced electrolysis', 'Large Separator', 'Large Pigment Mixer',
            'Large Rotary', 'Large solar array', 'Bulk synthesis')
    section('Advanced', 'Ore refinery', 'Supply a Quantum Ore Refinery',
            'Quantum Ore Refinery', 'Ore Refinery Casing', 'Refinery frame', 'Refinery ports', 'Refinery levels', 'Sending ingots')
    section('Advanced', 'Overclockers', 'Speed up loaded machines',
            'Time Overclockers', 'Faster factories', 'Clock targets', 'Factory limits', 'Supraquantum speed',
            'Digital Overclocker')
    section('Advanced', 'Radiation', 'Check exposure and suit up',
            'Dosimeter', 'Geiger Counter', 'Lead Hazmat Mask', 'Lead Hazmat Gown', 'Lead Hazmat Pants',
            'Lead Hazmat Boots', 'Radiation Shielding', 'Geiger Unit', 'Dosimeter Unit',
            'Inhalation Purification')
    section('Advanced', 'Antimatter', 'Run the SPS and copy items',
            'SPS Casing', 'SPS Port', 'Supercharged Coil', 'Antimatter Pellet', 'Laser', 'Laser Amplifier', 'Laser Tractor Beam',
            'Nucleosynthesizer', 'Workshop Recycler', 'Collect unstable gas', 'Make UU-Matter',
            'Copy a sample', 'Fluid Replicator', 'Chemical Replicator')

    missing = {page['title'] for page in source} - used
    if missing:
        raise ValueError(f'Assign these JUGANISM pages to a guide topic: {sorted(missing)}')
    return topics
