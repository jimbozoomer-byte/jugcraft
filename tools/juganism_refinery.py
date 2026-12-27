"""Owner-supplied Engineering refinery, adapted to Jugcraft's native machines and recipe tables."""
import json

PARTS = tuple('ore_refinery_' + part for part in (
    'controller', 'pillar', 'casing', 'girder', 'glass', 'conveyor', 'accelerator',
    'module_dissolution', 'module_washing', 'module_crystallization', 'module_injection',
    'module_purification', 'module_enrichment', 'module_smelting', 'module_quantum',
    'tank_sulfuric_acid', 'tank_water', 'tank_hydrogen_chloride', 'tank_oxygen',
    'input_port', 'energy_port', 'output_port'))


def blocks(port, res, ingredient, condition):
    from model_writer import close_open_faces, separate_coplanar
    namespace = 'mekanismengineering'
    recipes = port.engineering / 'data/mekanismengineering/recipes'
    source = port.art[namespace]
    assets = res / 'assets/jugcraft'
    for name in PARTS:
        craft = json.loads(port.read(recipes / (name + '.json')))
        assert craft['type'] == 'minecraft:crafting_shaped' and 'conditions' not in craft
        assert craft['result']['item'] == f'{namespace}:{name}'
        keys = {k: ingredient({'tag': v['tag'].replace('forge:', 'c:')} if 'tag' in v else v)
                for k, v in craft['key'].items()}
        conditions = condition('machines')
        for needed, feature in (('ultimate_induction_cell', 'lithium'), ('chemical_crystallizer', 'fluorite'),
                                ('quantum_entangloporter', 'lead')):
            if 'jugcraft:' + needed in keys.values():
                conditions += condition(feature)
        port.put(res / f'data/jugcraft/recipe/juganism/{name}.json', {
            'fabric:load_conditions': conditions, 'category': craft['category'], 'type': 'jugcraft:empty_parts',
            'pattern': craft['pattern'], 'key': keys,
            'result': {'id': 'jugcraft:' + name, 'count': craft['result']['count']}})

        states = json.loads(port.read(source / f'blockstates/{name}.json'))['variants']
        meshes = set()
        for variant in states.values():
            mesh = variant['model'].split('/', 1)[1]
            assert mesh.startswith('ore_refinery/')
            meshes.add(mesh)
            variant['model'] = 'jugcraft:block/' + mesh
        variants = {key.replace('active=', 'lit='): v for key, v in states.items()}
        port.put(assets / f'blockstates/{name}.json', {'variants': variants})
        for mesh in sorted(meshes):
            model = port.block_model(mesh, namespace)
            for element in model['elements']:
                light = element.pop('forge_data', {}).get('block_light', 0)
                for face in element['faces'].values():
                    face.pop('cullface', None)
                    light = max(light, face.pop('forge_data', {}).get('block_light', 0))
                if light:
                    element['light_emission'] = light
            close_open_faces(model['elements'])
            separate_coplanar(model['elements'])
            port.put(assets / f'models/block/{mesh}.json', model)
        item = json.loads(port.read(source / f'models/item/{name}.json'))
        assert item['parent'].split('/', 1)[1] in meshes
        item['parent'] = item['parent'].replace('mekanismengineering:', 'jugcraft:')
        port.item(name, item)


def lines(jobs, slurry):
    """One batch per recipe. A three-raw batch at x2 does not imply three are needed for purification."""
    index = {job['id'].split('/processing/')[1]: job for job in jobs if '/processing/' in job['id']}
    stages = {row['id']: row for row in slurry}
    lines = []

    def level(job, oxygen=0, chloride=0, acid=0, water=0):
        return [job.get('input_count', 1), job['result']['count'], oxygen, chloride, acid, water]

    for key, enriched in index.items():
        if enriched['type'] != 'jugcraft:enriching' or not key.endswith(('/from_ore', '/from_raw_ore', '/from_raw_block')):
            continue
        metal = key.split('/')[0]
        row = {'ingredient': enriched['ingredient'], 'levels': [level(enriched)]}
        if '/dust/' in key:
            form = key.split('/from_')[1]
            purified = index[metal + '/clump/from_' + form]
            injected = index[metal + '/shard/from_' + form]
            assert enriched['ingredient'] == purified['ingredient'] == injected['ingredient']
            oxygen = index[metal + '/clump/from_shard']['units']
            chloride = index[metal + '/shard/from_crystal']['units']
            row['levels'].append(level(purified, purified['units']))
            row['levels'].append(level(injected, oxygen * injected['result']['count'], injected['units']))
            dissolved = stages[metal + '_' + form]
            washed = stages[metal + '_wash']
            crystal = stages[metal + '_crystal']
            volume = dissolved['fluid_results'][0][1]
            count, remainder = divmod(volume, crystal['fluids'][0][1])
            assert not remainder and washed['fluids'][0][1] == washed['fluid_results'][0][1] == 1
            row['levels'].append([dissolved['items'][0][1], count, count * oxygen, count * chloride,
                                  dissolved['fluids'][0][1], volume * washed['fluids'][1][1]])
            namespace = 'minecraft' if metal in ('gold', 'iron', 'copper') else 'jugcraft'
            row.update(result=f'{namespace}:{metal}_ingot', feature=dissolved['feature'])
        else:
            row.update(result=enriched['result']['id'], feature='fluorite' if metal == 'fluorite' else 'machines')
        lines.append(row)

    iron = next(row for row in lines if row['result'] == 'minecraft:iron_ingot'
                and 'minecraft:iron_ore' in row['ingredient'])
    for row in lines:
        if len(row['levels']) == 1:
            # Non-metal lines borrow the iron chain. Diamond and emerald double the chemical costs.
            factor = 2 if row['result'] in ('minecraft:diamond', 'minecraft:emerald') else 1
            for tier, (_, _, *cost) in enumerate(iron['levels'][1:], 3):
                row['levels'].append([1, (tier * row['levels'][0][1] + 1) // 2, *(n * factor for n in cost)])
    assert len(lines) == 31
    return lines
