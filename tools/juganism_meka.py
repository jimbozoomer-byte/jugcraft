"""Bake the owner's Blockbench armor and tool files into the native Jugcraft and Minecraft model formats."""
import json
import math

from model_writer import separate_coplanar

SUIT = {'helmet': 'mekasuit_helmet', 'chest': 'mekasuit_bodyarmor', 'leggings': 'mekasuit_pants', 'boots': 'mekasuit_boots'}
MODULES = ('module_base', *(f'module_{name}_unit' for name in (
    'energy', 'excavation_escalation', 'silk_touch', 'fortune', 'vision_enhancement',
    'electrolytic_breathing', 'magnetic_attraction', 'charge_distribution',
    'solar_recharging', 'geothermal_generator', 'locomotive_boosting', 'hydraulic_propulsion',
    'attack_amplification', 'farming', 'shearing', 'blasting', 'vein_mining', 'teleportation',
    'gyroscopic_stabilization', 'hydrostatic_repulsor', 'motorized_servo', 'soul_surfer', 'frost_walker',
    'nutritional_injection', 'jetpack', 'gravitational_modulating', 'elytra',
    'radiation_shielding', 'geiger', 'dosimeter', 'inhalation_purification',
    'color_modulation', 'laser_dissipation')))
ITEMS = (*SUIT.values(), 'meka_tool', *MODULES)


def objects(importer, name):
    """Read indexed quads and the referenced material names. Ignore authoring-only player guides."""
    root = importer.art['mekanism'] / 'models/entity'
    materials = {}
    for line in importer.read(root / (name + '.mtl')).decode().splitlines():
        if line.startswith('newmtl '):
            key = line.split()[1]
        if line.startswith('map_Kd '):
            materials[key] = line.split()[1]
    points, normals, uv, groups = [], [], [], {}
    for line in importer.read(root / (name + '.obj')).decode().splitlines():
        if not line.strip() or line.startswith('#'):
            continue
        command, *fields = line.split()
        if command == 'o':
            group = fields[0]
            assert group not in groups
            groups[group] = []
        elif command == 'usemtl':
            material = materials.get(fields[0])
        elif command == 'v':
            points.append(tuple(16 * float(v) for v in fields))
        elif command == 'vn':
            normals.append(tuple(map(float, fields)))
        elif command == 'vt':
            u, v = map(float, fields)
            uv.append((u, 1 - v))
        elif command == 'f' and material and not material.endswith('/mekasuit_player'):
            face = [tuple(int(v) - 1 for v in slot.split('/')) for slot in fields]
            assert len(face) == 4 and len({i[2] for i in face}) == 1
            groups[group].append((material, normals[face[0][2]], [(points[i], uv[j]) for i, j, _ in face]))
    return {key: faces for key, faces in groups.items() if faces}


def fit(bone, point):
    # OBJ is in world space, with the sole at -0.5 and the shoulder line at 23.5 pixels.
    # WornModelLayer applies the player bone pivot and a half turn about Z.
    x, y, z = point
    if bone == 'head':
        # The supplied helmet replaces a head. Fit its liner over the skin and hat layer.
        return x * 1.52, 4.22 + (y - 27.5) * 1.44, z * (1.53 if z > 0 else 1.16)
    if bone == 'body':
        return x, y - 23.5, z
    sign = 1 if bone.startswith('right') else -1
    if bone.endswith('arm'):
        return x - sign * 5, y - 21.5, z
    return x - sign * 1.9, y - 11.5, z


def glide(point, side, *, normal=False):
    # Open the wing around its shoulder pivot. In a glide the player's local Y
    # points forward and Z points up. Rotate the normals with the shell.
    px, py, pz = (0, 0, 0) if normal else (side * 7.25, 24.25, 2)
    x, y, z = (a - b for a, b in zip(point, (px, py, pz)))
    spread = math.radians(side * 48)
    sweep = math.radians(side * -10)
    c, s = math.cos(spread), math.sin(spread)
    x, z = x * c + z * s, z * c - x * s
    c, s = math.cos(sweep), math.sin(sweep)
    return x * c - y * s + px, y * c + x * s + py, z + pz


def suit(importer, worn):
    textures = {}
    for name, faces in objects(importer, 'mekasuit').items():
        tokens = name.split('_')
        if tokens[0] == 'excl':
            continue
        if tokens[0] == 'shared':
            tokens = [tokens[1], *tokens[3:]]
        part = SUIT[tokens[0]]
        bone = '_'.join(tokens[1:3]) if tokens[1] in ('left', 'right') else tokens[1]
        assert bone in ('body', 'head', 'right_leg', 'left_leg', 'right_arm', 'left_arm')
        group = ('lights/' if 'led' in name else '') + part + '_' + bone
        for material, normal, face in faces:
            if material not in textures:
                textures[material] = importer.texture(material).split(':')[1]
            texture = textures[material]
            vertices = [[round(n, 5) for n in (*fit(bone, xyz), *uv)] for xyz, uv in face]
            worn.setdefault(group, []).append({'texture': texture, 'normal': [round(n, 5) for n in normal],
                                                'vertices': vertices})
    # The two wing poses share their material. Folded wings follow the arms, open wings
    # follow the gliding torso. Keep the supplied hardware separate from the base armor.
    for name, faces in objects(importer, 'mekasuit_modules').items():
        offset = 0
        if name.startswith(('jetpack_', 'override_jetpack_')):
            unit, bone = 'jetpack', 'body'
            offset = .55
        elif name.startswith('modulator_'):
            unit, bone = 'gravitational_modulating', 'body'
            offset = .55
        elif name.startswith('inactive_elytra_'):
            unit = 'elytra'
            bone = 'right_arm' if '_right_arm_' in name else 'left_arm'
        else:
            assert name.startswith('elytra_'), name
            unit, bone = 'elytra', 'body'
        group = ('lights/' if '_led' in name else '') + f'module_{unit}_unit_{bone}'
        for material, normal, face in faces:
            if material not in textures:
                textures[material] = importer.texture(material).split(':')[1]
            if unit == 'elytra' and bone == 'body':
                side = 1 if '_right_' in name else -1
                normal = glide(normal, side, normal=True)
                face = [(glide(xyz, side), uv) for xyz, uv in face]
            vertices = [[round(n, 5) for n in (*fit(bone, (x, y, z + offset)), *uv)] for (x, y, z), uv in face]
            worn.setdefault(group, []).append({'texture': textures[material], 'normal': [round(n, 5) for n in normal],
                                                'vertices': vertices})
    for key in ITEMS:
        if key == 'meka_tool':
            continue
        ns = 'mekanismgenerators' if key in ('module_solar_recharging_unit', 'module_geothermal_generator_unit') else 'mekanism'
        model = json.loads(importer.read(importer.art[ns] / f'models/item/{key}.json'))
        assert model['parent'] == 'minecraft:item/generated'
        model['textures'] = {layer: importer.texture(src) for layer, src in model['textures'].items()}
        importer.item(key, model)


def dot(a, b):
    return sum(x*y for x, y in zip(a, b))


def cross(a, b):
    return (a[1]*b[2]-a[2]*b[1], a[2]*b[0]-a[0]*b[2], a[0]*b[1]-a[1]*b[0])


def unit(v, index):
    length = math.copysign(math.sqrt(dot(v, v)), v[index])
    return tuple(n / length for n in v)


def tool_element(name, faces, materials, center, scale):
    # Each named mesh is a cuboid. Recover perpendicular local axes from its normals,
    # then preserve each face's authored UV orientation including mirrored rectangles.
    normals = [normal for _, normal, _ in faces]
    x = unit(max(normals, key=lambda v: abs(v[0])), 0)
    y = unit(max((v for v in normals if abs(dot(v, x)) < .01), key=lambda v: abs(v[1])), 1)
    z = cross(x, y)
    axes = x, y, z
    points = {p for _, _, face in faces for p, uv in face}
    assert len(points) == 8
    middle = [sum(column)/8 for column in zip(*sorted(points))]
    origin = [8 + scale * (v - c) for v, c in zip(middle, center)]
    local = {p: [scale * dot(axis, [n - m for n, m in zip(p, middle)]) for axis in axes] for p in points}
    extent = [max(col) for col in zip(*local.values())]
    assert all(abs(abs(v) - e) < .002 for coords in local.values() for v, e in zip(coords, extent))
    def point(sign):
        return [round(o + sign*r, 5) for o, r in zip(origin, extent)]
    result = {'name': name, 'from': point(-1), 'to': point(1), 'faces': {}}
    angles = [math.atan2(y[2], z[2]), math.asin(-x[2]), math.atan2(x[1], x[0])]
    if any(abs(v) > 1e-6 for v in angles):
        result['rotation'] = {'origin': [round(v, 5) for v in origin],
                              **{k: round(math.degrees(v), 5) for k, v in zip('xyz', angles)}}
    orientation = {'north': (-1, -2), 'south': (1, -2), 'east': (-3, -2), 'west': (3, -2),
                   'up': (1, 3), 'down': (1, -3)}
    for material, normal, face in faces:
        i = max(range(3), key=lambda j: abs(dot(normal, axes[j])))
        side = (('west', 'east'), ('down', 'up'), ('north', 'south'))[i][int(dot(normal, axes[i]) > 0)]
        u, v = orientation[side]
        corners = {(local[p][abs(u)-1] * u > 0, local[p][abs(v)-1] * v > 0): uv for p, uv in face}
        a, b, c = corners[False, False], corners[True, False], corners[True, True]
        mapped = {'texture': '#' + materials[material]}
        if a[1] == b[1]:
            rect = [*a, *c]
        else:
            assert a[0] == b[0]
            rect = [a[0], c[1], c[0], a[1]]
            mapped['rotation'] = 90
        mapped['uv'] = [round(v * 16, 6) for v in rect]
        result['faces'][side] = mapped
        if material.endswith('/leds'):
            result['light_emission'] = 12
    return result


def tool(importer, assets):
    groups = objects(importer, 'mekatool_right')
    source = json.loads(importer.read(importer.art['mekanism'] / 'models/item/meka_tool.json'))
    assert source['base']['model'].endswith('mekatool_right.obj')
    materials, textures = {}, {}
    for group in groups.values():
        for material, normal, face in group:
            if material not in materials:
                key = materials[material] = 'layer' + str(len(materials))
                ref = importer.texture(material)
                # 26.3 bakes each item from one atlas. Put the shared block LEDs and
                # armor sheets on the item atlas too, preserving the source pixels.
                if not ref.startswith('jugcraft:item/'):
                    path = material.split(':')[1]
                    ref = 'jugcraft:item/juganism/' + path.split('/')[-1]
                    importer.put(assets / ('textures/' + ref.split(':')[1] + '.png'),
                                 importer.read(importer.art['mekanism'] / ('textures/' + path + '.png')))
                textures[key] = ref
    cloud = [p for faces in groups.values() for _, _, face in faces for p, _ in face]
    spans = [(min(values), max(values)) for values in zip(*cloud)]
    center = [(a + b)/2 for a, b in spans]
    scale = 15.75 / max(b - a for a, b in spans)
    elements = [tool_element(name, faces, materials, center, scale) for name, faces in groups.items()]
    separate_coplanar(elements)
    display = {'gui': {'rotation': [28, 53, -48], 'scale': [.95] * 3},
               'ground': {'rotation': [90, 0, 0], 'translation': [0, 3, 0], 'scale': [.45] * 3}}
    for hand in ('left', 'right'):
        display['firstperson_' + hand + 'hand'] = {'rotation': [102, 8, -10], 'translation': [-2.0, 2.35, 0],
                                                  'scale': [.94] * 3}
        display['thirdperson_' + hand + 'hand'] = {'rotation': [90, 0, 0], 'translation': [0, 1, 0],
                                                  'scale': [1.05] * 3}
    importer.item('meka_tool', {'textures': dict(textures, particle='#layer0'), 'elements': elements, 'display': display})
