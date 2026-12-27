"""Supply ConnectedGlassModel with the owner's original 2x2 glass border sheets."""
import json
import struct


def models(importer, assets):
    reactor = {'reactor_glass', 'laser_focus_matrix'}
    for name in ('structural_glass', 'reactor_glass', 'laser_focus_matrix'):
        namespace = 'mekanismgenerators' if name in reactor else 'mekanism'
        root = importer.art[namespace] / 'textures'
        source = root / f'block/{name}.png.mcmeta'
        ctm = json.loads(importer.read(source))['ctm']
        # Keep the client join groups and material rules in step with the supplied block metadata.
        expected = {f'{namespace}:{block}' for block in (reactor if name in reactor else {name})}
        extra = ctm.get('extra', {})
        targets = extra.get('connect_to', [{'block': f'{namespace}:{name}'}])
        if (ctm['ctm_version'] != 1 or ctm['type'] != 'CTM' or extra.get('connect_inside')
                or {target['block'] for target in targets} != expected
                or ctm['layer'] != ('TRANSLUCENT' if name in reactor else 'CUTOUT')
                or ctm['textures'] != [f'{namespace}:ctm/{name}']):
            raise ValueError(f'Review the connected glass rules for {source}')
        data = importer.read(root / f'ctm/{name}.png')
        if struct.unpack_from('>II', data, 16) != (32, 32):
            raise ValueError(f'Expected four 16x16 CTM tiles for {name}')
        path = f'block/juganism/connected/{name}'
        importer.put(assets / f'textures/{path}.png', data)
        # A separate model puts this sheet on the block atlas without changing inventory models.
        importer.put(assets / f'models/{path}.json', {
            'parent': 'minecraft:block/cube_all', 'textures': {'all': 'jugcraft:' + path}
        })
