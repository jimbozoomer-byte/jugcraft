"""Bridge supplied conditional recipes only where Jugcraft already provides the inputs and outputs."""
import json

FEATURES = {
    'ae2': 'machines',
    'farmersdelight': 'agriculture',
    'kaleidoscope_cookery': 'agriculture',
    'ars_nouveau': 'concordance',
}
ALIASES = {
    'ae2:silicon': 'silicon',
    'kaleidoscope_cookery:lettuce_seed': 'lettuce_seeds',
    'kaleidoscope_cookery:tomato_seed': 'tomato_seeds',
}
PREFIXES = {'ae2': 'jimta_', 'ars_nouveau': 'nouveau_', 'farmersdelight': '', 'kaleidoscope_cookery': ''}


def item(value):
    namespace, key = value.split(':')
    if namespace not in PREFIXES:
        return None
    return 'jugcraft:' + ALIASES.get(value, PREFIXES[namespace] + key)


def check(source, provider):
    assert source['neoforge:conditions'] == [{'type': 'neoforge:mod_loaded', 'modid': provider}]
    # New or mixed providers need an explicit review before exposing a recipe.
    for node in source.values():
        if isinstance(node, dict):
            for key in ('item', 'id'):
                if key in node:
                    assert node[key].split(':')[0] in ('minecraft', provider)


def core(pack, convert):
    root = pack.core / 'data/mekanism/recipe'
    for provider, count, kinds in (('ae2', 56, ('mekanism:crushing', 'mekanism:enriching')),
                                   ('farmersdelight', 12, ('mekanism:sawing',))):
        sources = sorted((root / 'compat' / provider).rglob('*.json'))
        assert len(sources) == count
        for path in sources:
            row = json.loads(pack.read(path))
            check(row, provider)
            assert row['type'] in kinds and row['input']['count'] == 1
            feature = FEATURES[provider]
            if row.get('output', {}).get('id') == 'ae2:silicon':
                feature = 'silicon'
            convert(path.relative_to(root).with_suffix('').as_posix(), feature)


def processors(pack, ingredient, job):
    root = pack.mm / 'data/mekmm/recipe/compat/ae2'
    files = sorted(root.rglob('*.json'))
    assert len(files) == 7
    for path in files:
        row = json.loads(pack.read(path))
        check(row, 'ae2')
        output = item(row['output']['id'])
        assert row['output']['count'] == 1 and output == 'jugcraft:jimta_' + path.stem
        if row['type'] == 'mekmm:stamper':
            family, parts = 'stamping', ('input', 'mold')
            assert row['mold']['item'] == 'ae2:' + path.stem.removeprefix('printed_') + '_press'
        else:
            assert row['type'] == 'mekmm:pressing'
            family, parts = 'pressing', ('primary_input', 'secondary_input', 'tertiary_input')
        inputs = [(ingredient(row[part]), row[part]['count']) for part in parts]
        features = ('machines', 'silicon') if family == 'pressing' or path.stem == 'printed_silicon' else ('machines',)
        job(family, 'network/' + path.stem, inputs, output, 1, features)


def planting(pack, ingredient, emit):
    root = pack.mm / 'data/mekmm/recipe/compat'
    emitted = {}
    for provider, keys in (('farmersdelight', ('cabbage', 'tomato')),
                           ('kaleidoscope_cookery', ('lettuce', 'rice_panicle', 'tomato')),
                           ('ars_nouveau', ('bastion_pod', 'bombegranate_pod', 'frostaya_pod', 'mendosteen_pod',
                                            'blue_archwood_sapling', 'green_archwood_sapling', 'red_archwood_sapling',
                                            'purple_archwood_sapling', 'magebloom', 'sourceberry_bush'))):
        for key in keys:
            path = root / provider / 'planting' / (key + '.json')
            row = json.loads(pack.read(path))
            check(row, provider)
            assert row['type'] == 'mekmm:planting' and row['item_input']['count'] == 1 and row['per_tick_usage']
            assert row['chemical_input'] == {'amount': 1, 'chemical': 'mekmm:nutrient_solution'}
            def output(part):
                return {'id': item(part['id']), 'count': part['count']}

            source = ingredient(row['item_input'])
            recipe = dict(type='jugcraft:juganism_planting', ingredient=source, result=output(row['main_output']),
                          time=200, infusion='nutrient_solution_gas', units=200)
            if 'secondary_output' in row:
                recipe['secondary'] = dict(result=output(row['secondary_output']), chance=row['secondary_chance'])
            if source in emitted:
                # Both packs supply tomato seeds. Verify that both agree before publishing one entry.
                assert key == 'tomato' and emitted[source] == recipe
                continue
            emitted[source] = recipe
            emit('planting/' + key, recipe, FEATURES[provider])
