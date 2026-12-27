"""JUGANISM workshop. Re-import with python tools/juganism.py <owner JUGANISM directory>.

Uses supplied JSON and artwork as data only. Native resources are checked in so an
ordinary build and generate_material_data never require the owner's source tree.
"""
import argparse
import hashlib
import juganism_gear
import juganism_glass as glass
import juganism_meka
import juganism_builder as builder
import juganism_engineering as engineering
import juganism_refinery as refinery
import juganism_additions as additions
import juganism_weapons as weapons
import juganism_compat as compat
import juganism_mm as more
import juganism_tools as kit
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'src/main/resources'
ASSETS = RES / 'assets/jugcraft'
DATA = RES / 'data/jugcraft'
GENERATORS = ('heat_generator', 'juganism_bio_generator', 'juganism_gas_burning_generator')
REPLACED_FORMS = {
    'bio_generator': 'Bio Generator (JUGANISM)',
    'chemical_oxidizer': 'Chemical Oxidizer (JUGANISM) for one-item feeds or the Bulk Chemical Oxidizer for all original jobs',
    'chemical_infuser': 'Chemical Infuser (JUGANISM) for simple gases or the Bulk Chemical Infuser for all original jobs',
    'gas_burning_generator': 'Gas Burner (JUGANISM)',
}
MACHINES = (*GENERATORS, 'metallurgic_infuser', 'enrichment_chamber', 'energized_smelter', 'juganism_crusher')
BLOCKS = {'bio_fuel_block': 'block_bio_fuel', 'osmium_ore': 'osmium_ore', 'deepslate_osmium_ore': 'deepslate_osmium_ore',
          'osmium_block': 'block_osmium', 'raw_osmium_block': 'block_raw_osmium', 'steel_casing': 'steel_casing'}
ITEMS = {
    'osmium_ingot': 'ingot_osmium', 'raw_osmium': 'raw_osmium', 'osmium_nugget': 'nugget_osmium',
    'osmium_dust': 'dust_osmium', 'enriched_iron': 'enriched_iron', 'steel_dust': 'dust_steel',
    'enriched_redstone': 'enriched_redstone', 'enriched_carbon': 'enriched_carbon',
    'infused_alloy': 'alloy_infused', 'reinforced_alloy': 'alloy_reinforced', 'atomic_alloy': 'alloy_atomic',
    'diamond_dust': 'dust_diamond', 'obsidian_dust': 'dust_obsidian', 'refined_obsidian_dust': 'dust_refined_obsidian',
    'enriched_diamond': 'enriched_diamond', 'enriched_refined_obsidian': 'enriched_refined_obsidian',
    'elite_circuit': 'elite_control_circuit', 'ultimate_circuit': 'ultimate_control_circuit',
}
BLOCKS['charcoal_block'] = 'block_charcoal'
ITEMS.update(charcoal_dust='dust_charcoal', enriched_gold='enriched_gold', enriched_tin='enriched_tin')
CIRCUITS = ('basic', 'advanced', 'elite', 'ultimate')
CABLES = tuple(tier + '_universal_cable' for tier in CIRCUITS)
LINES = ('logistical_transporter', 'mechanical_pipe', 'pressurized_tube', 'thermodynamic_conductor')
TRANSPORT = {tier + '_' + kind: (tier, kind) for tier in CIRCUITS for kind in LINES}
SPECIAL_TRANSPORT = ('restrictive_transporter', 'diversion_transporter')
TRANSPORT.update({name: (None, name) for name in SPECIAL_TRANSPORT})
BINS = tuple(tier + '_bin' for tier in CIRCUITS)
TANKS = tuple(tier + '_' + kind + '_tank' for tier in CIRCUITS for kind in ('chemical', 'fluid')) + tuple(more.TANKS)
TANK_TINT = {'basic': 0x6BC86A, 'advanced': 0xE35A5E, 'elite': 0x51B9EE, 'ultimate': 0xBF76F2}
CUBES = tuple(tier + '_energy_cube' for tier in CIRCUITS)
SOLAR = ('solar_generator', 'advanced_solar_generator')
RENEWABLES = (*SOLAR, 'wind_generator')
PERSONAL = ('personal_barrel', 'personal_chest')
TELEPORTERS = ('teleporter', 'teleporter_frame')
QIO = ('qio_drive_array', 'qio_dashboard', 'qio_importer', 'qio_exporter', 'qio_redstone_adapter')
QIO_DRIVES = ('qio_drive_base', 'qio_drive_hyper_dense', 'qio_drive_time_dilating', 'qio_drive_supermassive')
ITEMS.update({name: name for name in (*QIO_DRIVES, 'portable_qio_dashboard', 'teleportation_core', 'portable_teleporter', 'seismic_reader', 'robit', 'atomic_disassembler')})
ITEMS.update({key: key for key in (*juganism_gear.PIECES, *juganism_meka.ITEMS, *weapons.ITEMS)})
HAZMAT = ('hazmat_mask', 'hazmat_gown', 'hazmat_pants', 'hazmat_boots')
ITEMS.update({'juganism_' + part: part for part in HAZMAT})
ITEMS['dosimeter'] = 'dosimeter'
CELLS = tuple(tier + '_induction_cell' for tier in CIRCUITS)
PROVIDERS = tuple(tier + '_induction_provider' for tier in CIRCUITS)
INDUCTION = (*CELLS, *PROVIDERS, 'induction_casing', 'induction_port')
EVAPORATION = ('thermal_evaporation_block', 'thermal_evaporation_valve', 'thermal_evaporation_controller')
DYNAMIC = ('dynamic_tank', 'dynamic_valve', 'structural_glass')
BLOCKS.update({key: key for key in DYNAMIC})
ITEMS['solar_cell'] = 'solar_panel'
ITEMS['configurator'] = 'configurator_config'
ITEMS.update(juganism_speed_upgrade='upgrade_speed', juganism_energy_upgrade='upgrade_energy')
ITEMS['dye_base'] = 'dye_base'
BOILER = ('boiler_casing', 'boiler_valve', 'superheating_element', 'pressure_disperser')
TURBINE = ('turbine_casing', 'turbine_valve', 'turbine_rotor', 'turbine_vent', 'rotational_complex',
           'electromagnetic_coil', 'saturating_condenser')
ITEMS['turbine_blade'] = 'turbine_blade'
ITEMS['hohlraum'] = 'hohlraum'
ITEMS['canteen'] = 'canteen'
ITEMS['crafting_formula'] = 'crafting_formula'
ITEMS['juganism_filter_upgrade'] = 'upgrade_filter'
ITEMS['juganism_chemical_upgrade'] = 'upgrade_chemical'
ITEMS['juganism_anchor_upgrade'] = 'upgrade_anchor'
ITEMS['juganism_muffling_upgrade'] = 'upgrade_muffling'
ITEMS['juganism_stone_generator_upgrade'] = 'upgrade_stone_generator'
TOOLS = ('gauge_dropper', 'configuration_card', 'network_reader', 'dictionary')
ITEMS.update({key: key for key in TOOLS})
ITEMS['dirty_netherite_scrap'] = 'dirty_netherite_scrap'
ITEMS.update(hdpe_elytra='hdpe_elytra', substrate='substrate', hdpe_sheet='hdpe_sheet', hdpe_rod='hdpe_rod', hdpe_stick='hdpe_stick')
ITEMS['electric_bow'] = 'electric_bow'
ITEMS['flamethrower'] = 'flamethrower'
ITEMS.update(energy_tablet='energy_tablet', bio_fuel='bio_fuel', electrolytic_core='electrolytic_core')

# Input mB, left product and mB, right product (always 1 mB).
SEPARATION = {'water': (2, 'hydrogen', 2, 'oxygen'), 'brine': (10, 'sodium', 1, 'chlorine'),
              'heavy_water': (2, 'deuterium', 2, 'oxygen')}
SEPARATOR_JE = 400
ORE_METALS = ('osmium', 'iron', 'gold', 'copper', 'tin', 'lead', 'uranium', 'silver')
for metal in ORE_METALS:
    ITEMS[f'{metal}_crystal'] = f'crystal_{metal}'
    ITEMS[f'{metal}_shard'] = f'shard_{metal}'
    ITEMS[f'{metal}_clump'] = f'clump_{metal}'
    ITEMS[f'dirty_{metal}_dust'] = f'dirty_dust_{metal}'
REFINED = ('refined_glowstone', 'refined_obsidian')
for metal in REFINED:
    BLOCKS[metal + '_block'] = 'block_' + metal
    for shape in ('ingot', 'nugget'):
        ITEMS[metal + '_' + shape] = shape + '_' + metal
MACHINES += ('purification_chamber', 'juganism_electrolytic_separator', 'osmium_compressor', 'chemical_injection_chamber')
MACHINES += ('combiner', 'precision_sawmill', 'nutritional_liquifier')
GAS_MACHINES = ('juganism_chemical_infuser', 'rotary_condensentrator', 'pigment_mixer')
SLURRY_MACHINES = ('juganism_chemical_dissolution_chamber', 'chemical_washer', 'chemical_crystallizer',
                   'juganism_chemical_oxidizer', 'pressurized_reaction_chamber', 'pigment_extractor', 'painting_machine',
                   'antiprotonic_nucleosynthesizer')
HEATERS = ('resistive_heater', 'fuelwood_heater')
MACHINES += GAS_MACHINES + SLURRY_MACHINES + HEATERS + ('logistical_sorter', 'formulaic_assemblicator', 'chargepad', 'juganism_electric_pump', 'fluidic_plenisher')
COMBINER_DUSTS = ('coal', 'emerald', 'lapis_lazuli', 'fluorite', 'netherite', 'quartz')
ITEMS.update({name + '_dust': 'dust_' + name for name in (*COMBINER_DUSTS, 'lithium')})
PROCESSES = ('infusing', 'enriching', 'smelting', 'crushing', 'purifying', 'compressing', 'injecting', 'combining', 'sawing')
FACTORIES = {f'{tier}_{process}_factory': (tier, process) for tier in CIRCUITS for process in PROCESSES}
MACHINES += tuple(FACTORIES) + ('modification_station',)
ITEMS.update({tier + '_tier_installer': tier + '_tier_installer' for tier in CIRCUITS})
OSMIUM_VEINS = {
    'upper': (65, 7, 'trapezoid', {'absolute': 72}, {'below_top': -24}),
    'middle': (6, 9, 'trapezoid', {'absolute': -32}, {'absolute': 56}),
    'small': (8, 4, 'uniform', {'above_bottom': 0}, {'absolute': 64}),
}
FUSION = ('fusion_reactor_controller', 'fusion_reactor_frame', 'fusion_reactor_port',
          'fusion_reactor_logic_adapter', 'reactor_glass', 'laser_focus_matrix')
LASERS = ('laser', 'laser_amplifier', 'laser_tractor_beam')
SPS = ('sps_casing', 'sps_port', 'supercharged_coil', *LASERS)
FISSION = ('fission_reactor_casing', 'fission_reactor_port', 'fission_fuel_assembly',
           'fission_control_rod_assembly', 'fission_reactor_logic_adapter')
COLUMNS = ('isotopic_centrifuge', 'solar_neutron_activator')
ITEMS.update({key: key for key in engineering.MODULES})
ENGINEERING_ITEMS = {engineering.TABLET, engineering.REMOTE, engineering.GUIDE, engineering.TELEPORTER}
CRAFTER = 'qio_autocrafter'
SIGNALS = (CRAFTER, more.COLLECTOR, *more.LARGE, *more.WIRELESS, *more.MACHINES, *engineering.FORGES, *engineering.PETROGENIC, *engineering.PUMPS, *engineering.CHARGERS, engineering.CONTROLLER, engineering.RADIOACTIVE, engineering.MINER, engineering.DISTRIBUTOR, engineering.UPGRADE_CONTROLLER, engineering.CONSTRUCTOR, builder.NAME, *engineering.CLOCKS, *refinery.PARTS, 'industrial_alarm', 'dimensional_stabilizer', 'security_desk', 'oredictionificator', 'seismic_vibrator', 'digital_miner', *COLUMNS, *FISSION, *FUSION, *SPS, 'radioactive_waste_barrel')
ITEMS['reprocessed_fissile_fragment'] = 'reprocessed_fissile_fragment'
ITEMS.update(yellow_cake_uranium='yellow_cake_uranium', plutonium_pellet='pellet_plutonium',
             polonium_pellet='pellet_polonium', antimatter_pellet='pellet_antimatter')
# Each factory tier uses the same loop as its single-lane machine.
# The key is the base Jugcraft block ID. The source event and file can differ.
MOTORS = {
    'heat_generator': ('heat', 'Heat generator hums'),
    'juganism_bio_generator': ('bio', 'Bio generator hums'),
    'juganism_gas_burning_generator': ('gas', 'Gas generator hums'),
    'metallurgic_infuser': ('metallurgic_infuser', 'Metallurgic infuser hums'),
    'enrichment_chamber': ('enrichment_chamber', 'Enricher hums'),
    'energized_smelter': ('energized_smelter', 'Smelter whines'),
    'juganism_crusher': ('crusher', 'Crusher clangs'),
    'purification_chamber': ('purification_chamber', 'Purifier hums'),
    'osmium_compressor': ('compressor', 'Compressor hums'),
    'chemical_injection_chamber': ('chemical_injection_chamber', 'Injection Chamber processes'),
    'combiner': ('combiner', 'Combiner hums'),
    'precision_sawmill': ('precision_sawmill', 'Sawmill cuts'),
}
SOUNDS = {'juganism.industrial_alarm': {
    'sounds': [{'attenuation_distance': 128, 'name': 'jugcraft:juganism/industrial_alarm'}],
    'subtitle': 'subtitles.jugcraft.juganism.industrial_alarm'}}
for _station in MOTORS:
    SOUNDS['juganism.' + _station] = {
        'sounds': [{'attenuation_distance': 10, 'name': 'jugcraft:juganism/' + _station}],
        'subtitle': 'subtitles.jugcraft.juganism.' + _station}
ALL_BLOCKS = {'obsidian_tnt', *additions.BLOCKS.values(), *SIGNALS, *more.DOLLS, *BLOCKS, *MACHINES, *CABLES, *CUBES, *BINS, *TANKS, *TRANSPORT, *RENEWABLES, *INDUCTION, *EVAPORATION, *BOILER, *TURBINE, 'cardboard_box', *PERSONAL, *TELEPORTERS, *QIO, 'quantum_entangloporter'}


def feed_example(material, units):
    """Concrete ingredients for guide grids. Show ordinary feed first."""
    if material == 'hydrogen_chloride':
        return 'jugcraft:salt', (units + 1) // 2
    if material == 'osmium':
        return 'jugcraft:osmium_ingot', (units + 199) // 200
    item = {"carbon": "minecraft:coal", "redstone": "minecraft:redstone",
            "oxygen": "minecraft:flint", "diamond": "jugcraft:diamond_dust", "refined_obsidian": "jugcraft:refined_obsidian_dust"}[material]
    return item, (units + 9) // 10


ROBIT_SKINS = {
    'robit': (2, 'Default'),
    'pride': (6, 'Pride'),
    'ace': (4, 'Ace Pride'),
    'agender': (6, 'Agender Pride'),
    'aro': (5, 'Aro Pride'),
    'bi': (5, 'Bi Pride'),
    'enby': (4, 'Enby Pride'),
    'gay': (7, 'Gay Pride'),
    'genderfluid': (5, 'Genderfluid Pride'),
    'lesbian': (8, 'Lesbian Pride'),
    'pan': (6, 'Pan Pride'),
    'trans': (4, 'Trans Pride'),
    'allay': (2, 'Allay Costume'),
}


def labels():
    names = {f'item.jugcraft.{item}': item.replace('_', ' ').title() for item in ITEMS}
    names.update({f'block.jugcraft.{block}': block.replace('_', ' ').title() for block in (*BLOCKS, *MACHINES, *CABLES, *CUBES, *BINS, *TANKS, *TRANSPORT, *RENEWABLES, *INDUCTION, *EVAPORATION, *BOILER, *TURBINE, *more.DOLLS, *SIGNALS, 'cardboard_box', *PERSONAL, *TELEPORTERS, *QIO, 'quantum_entangloporter')})
    names.update(more.labels())
    names.update(additions.labels())
    names.update(weapons.labels())
    names.update({'robit_skin.jugcraft.' + key: label for key, (_, label) in ROBIT_SKINS.items()})
    names.update(kit.labels())
    names['block.jugcraft.' + CRAFTER] = 'QIO Autocrafter'
    names['item.jugcraft.' + engineering.GUIDE] = 'JUGANISM Engineering Guide'
    names['item.jugcraft.' + engineering.REMOTE] = 'Digital Miner Companion'
    names['item.jugcraft.' + engineering.TELEPORTER] = 'Quantum Portable Teleporter'
    names['item.jugcraft.' + engineering.TABLET] = 'Quantum Network Tablet'
    names.update({'jugcraft.miner.' + key: label for key, label in {
        'warning': 'WARNING', 'no_power': 'Low power', 'full': 'Output full', 'owner': 'Check access',
        'missing': 'Area unloaded', 'signal': 'Redstone hold', 'need_fill': 'Supply backfill',
        'storage': 'Fit Energy Upgrades', 'no_filter': 'Set a filter',
    }.items()})
    names['subtitles.jugcraft.juganism.industrial_alarm'] = 'Industrial alarm sounds'
    for key, (_, subtitle) in MOTORS.items():
        names['subtitles.jugcraft.juganism.' + key] = subtitle
    names['block.jugcraft.juganism_bio_generator'] = 'Bio Generator (JUGANISM)'
    names['block.jugcraft.juganism_gas_burning_generator'] = 'Gas Burner (JUGANISM)'
    for key, label in zip(juganism_meka.SUIT.values(), ('Helmet', 'Bodyarmor', 'Pants', 'Boots')):
        names['item.jugcraft.' + key] = 'MekaSuit ' + label
    for part in HAZMAT:
        names['item.jugcraft.juganism_' + part] = 'Lead ' + part.replace('_', ' ').title()
    names['item.jugcraft.meka_tool'] = 'Meka-Tool'
    for key in juganism_meka.MODULES[1:]:
        names['item.jugcraft.' + key] = key.removeprefix('module_').replace('_', ' ').title()
    names['item.jugcraft.free_runners_armored'] = 'Armored Free Runners'
    names['entity.jugcraft.robit'] = 'Robit'
    names['block.jugcraft.teleporter'] = 'Teleporter (JUGANISM)'
    names['item.jugcraft.jetpack_armored'] = 'Armored Jetpack'
    names['item.jugcraft.hdpe_elytra'] = 'HDPE Reinforced Elytra'
    for form in ('sheet', 'rod', 'stick'):
        names['item.jugcraft.hdpe_' + form] = 'HDPE ' + form.title()
    names['block.jugcraft.juganism_electrolytic_separator'] = 'Electrolytic Separator (JUGANISM)'
    names['block.jugcraft.juganism_chemical_oxidizer'] = 'Chemical Oxidizer (JUGANISM)'
    names['block.jugcraft.juganism_chemical_infuser'] = 'Chemical Infuser (JUGANISM)'
    names['block.jugcraft.juganism_chemical_dissolution_chamber'] = 'Chemical Dissolution Chamber (JUGANISM)'
    names['block.jugcraft.quantum_fluid_pump'] = 'Industrial Fluid Pump'
    names['block.jugcraft.juganism_electric_pump'] = 'Electric Pump (JUGANISM)'
    names['block.jugcraft.juganism_crusher'] = 'Crusher (JUGANISM)'
    for key in ('item.jugcraft.coal_dust', 'item.jugcraft.diamond_dust', 'item.jugcraft.obsidian_dust', 'block.jugcraft.steel_casing'):
        names[key] += ' (JUGANISM)'
    names['item.jugcraft.juganism_speed_upgrade'] = 'Speed Upgrade (JUGANISM)'
    names['item.jugcraft.juganism_chemical_upgrade'] = 'Chemical Upgrade'
    names['item.jugcraft.juganism_anchor_upgrade'] = 'Anchor Upgrade'
    names['item.jugcraft.juganism_muffling_upgrade'] = 'Muffling Upgrade'
    names['item.jugcraft.juganism_stone_generator_upgrade'] = 'Stone Generator Upgrade'
    names['item.jugcraft.juganism_energy_upgrade'] = 'Energy Upgrade (JUGANISM)'
    for block in QIO:
        names['block.jugcraft.' + block] = names['block.jugcraft.' + block].replace('Qio', 'QIO')
    names['item.jugcraft.uranium_shard'] = 'Uranium Shard (JUGANISM)'
    names['item.jugcraft.plutonium_pellet'] = 'Plutonium Pellet (JUGANISM)'
    names['block.jugcraft.sps_casing'] = 'SPS Casing'
    names['block.jugcraft.sps_port'] = 'SPS Port'
    names['block.jugcraft.fission_control_rod_assembly'] = 'Control Rod Assembly (JUGANISM)'
    names['item.jugcraft.portable_qio_dashboard'] = 'Portable QIO Dashboard'
    for drive, label in zip(QIO_DRIVES, ('QIO Drive', 'Hyper-Dense QIO Drive', 'Time-Dilating QIO Drive', 'Supermassive QIO Drive')):
        names['item.jugcraft.' + drive] = label
    return names


def tags(table):
    additions.tags(table)
    kit.tags(table)
    table.add('block', 'minecraft:mineable/pickaxe', 'jugcraft:juganism_wind_mast')
    from generate_material_data import ore_tags, storage_tags
    table.add('item', 'c:fuels/block/bio', 'jugcraft:bio_fuel_block')
    table.add('item', 'c:fuels/bio', 'jugcraft:bio_fuel')
    ore_tags(table, 'osmium', 'osmium_ore', 'deepslate_osmium_ore', 'stone', 'singular')
    for metal in REFINED:
        storage_tags(table, metal, metal + '_block', 'iron')
        for shape in ('ingot', 'nugget'):
            table.add('item', f'c:{shape}s/{metal}', f'jugcraft:{metal}_{shape}')
            table.add('item', f'c:{shape}s', f'#c:{shape}s/{metal}')
    for metal in ['osmium', 'raw_osmium']:
        storage_tags(table, metal, metal + '_block', 'stone')
    for block in (*MACHINES, *CABLES, *CUBES, *BINS, *TANKS, *TRANSPORT, *RENEWABLES, *INDUCTION, *EVAPORATION, *BOILER, *TURBINE, *more.DOLLS, *SIGNALS, *PERSONAL, *TELEPORTERS, *QIO, 'quantum_entangloporter', *DYNAMIC, 'steel_casing'):
        table.add('block', 'minecraft:mineable/pickaxe', 'jugcraft:' + block)
    for metal in ORE_METALS:
        for family, item in [('crystals', f'{metal}_crystal'), ('shards', f'{metal}_shard'), ('clumps', f'{metal}_clump'), ('dirty_dusts', f'dirty_{metal}_dust')]:
            table.add('item', f'c:{family}/{metal}', 'jugcraft:' + item)
            table.add('item', f'c:{family}', f'#c:{family}/{metal}')
    for group, item in [('raw_materials', 'raw_osmium'), ('ingots', 'osmium_ingot'),
                        ('nuggets', 'osmium_nugget'), ('dusts', 'osmium_dust')]:
        table.add('item', f'c:{group}/osmium', 'jugcraft:' + item)
        table.add('item', f'c:{group}', f'#c:{group}/osmium')
    for material in ('plutonium', 'polonium', 'antimatter'):
        table.add('item', 'c:pellets/' + material, 'jugcraft:' + material + '_pellet')
        table.add('item', 'c:pellets', '#c:pellets/' + material)
    table.add('item', 'c:storage_blocks/charcoal', 'jugcraft:charcoal_block')
    table.add('item', 'c:dusts/wood', 'jugcraft:sawdust')
    table.add('item', 'c:dusts/charcoal', 'jugcraft:charcoal_dust')
    table.add('item', 'c:dusts', '#c:dusts/charcoal')
    table.add('block', 'minecraft:mineable/pickaxe', 'jugcraft:charcoal_block')
    for name in (*COMBINER_DUSTS, 'lithium'):
        key = 'c:dusts/' + ('lapis' if name == 'lapis_lazuli' else name)
        table.add('item', key, 'jugcraft:' + name + '_dust')
        table.add('item', 'c:dusts', '#' + key)
    for name in ('steel', 'diamond', 'obsidian', 'refined_obsidian'):
        table.add('item', 'c:dusts/' + name, 'jugcraft:' + name + '_dust')
        table.add('item', 'c:dusts', '#c:dusts/' + name)
    for tier in CIRCUITS:
        table.add('item', 'c:circuits/' + tier, 'jugcraft:' + tier + '_circuit')
        table.add('item', 'c:circuits', '#c:circuits/' + tier)


def shared(write, data, language):
    # Merge after the other feature writers, including tags with multiple contributors.
    from generate_material_data import Tags
    table = Tags()
    tags(table)
    for (registry, tag), additions in table.entries.items():
        ns, name = tag.split(':')
        path = data / ns / 'tags' / registry / (name + '.json')
        existing = json.loads(path.read_bytes()) if path.exists() else {'replace': False, 'values': []}
        existing['values'].extend(value for value in additions if value not in existing['values'])
        write(path, existing)
    import juganism_unlocks
    juganism_unlocks.generate(data, write)
    language.update(labels())


class Importer:
    def __init__(self, source):
        self.source = source
        self.core = source / 'JUGANISM CORE'
        self.gen = source / 'JUGANISM GENERATORS'
        self.engineering = source / 'JUGANISM ENGINEERING'
        self.crafter = source / 'JUGANISM CRAFTER'
        self.additions = source / 'JUGANISM ADDITIONS'
        self.weapons = source / 'JUGANISM WEAPONS'
        self.mm = source / 'JUGANISM MM'
        self.toolkit = source / 'JUGANISM TOOLS'
        self.art = {'mekagenjei': source / 'JUGANISM USERINTERFACE/assets/mekagenjei',
                    'mekacannon': source / 'JUGANISM SCHEMACANNON/assets/mekacannon',
                    'mekanismtools': self.toolkit / 'assets/mekanismtools',
                    'mekanismadditions': self.additions / 'assets/mekanismadditions',
                    'mekaweapons': self.weapons / 'assets/mekaweapons',
                    'mekmm': self.mm / 'assets/mekmm',
                    'qioautocrafter': self.crafter / 'assets/qioautocrafter',
                    'mekanismengineering': self.engineering / 'assets/mekanismengineering',
                    'mekanism': self.core / 'assets/mekanism',
                    'mekanismgenerators': self.gen / 'assets/mekanismgenerators'}
        self.inputs = {}
        self.generated = {}
        self.jobs = []

    def read(self, path):
        data = path.read_bytes()
        self.inputs[path.relative_to(self.source).as_posix()] = hashlib.sha256(data).hexdigest()
        return data

    def put(self, path, data):
        if not isinstance(data, bytes):
            data = (json.dumps(data, indent=2) + '\n').encode()
        key = path.relative_to(RES).as_posix()
        if key in self.generated and self.generated[key] != data:
            raise ValueError(f'Conflicting outputs for {key}')
        self.generated[key] = data

    def texture(self, ref):
        ns, name = ref.split(':')
        # The two modules use different source folders for generator and core models.
        original = self.art[ns] / 'textures' / (name + '.png')
        group, rest = name.split('/', 1)
        if ns == 'mekacannon':
            rest = 'builder/' + rest
        output = f'{group}/juganism/{rest}'
        dest = ASSETS / 'textures' / (output + '.png')
        self.put(dest, self.read(original))
        sidecar = original.with_suffix('.png.mcmeta')
        if sidecar.exists():
            meta = json.loads(self.read(sidecar))
            if 'animation' in meta:
                # On 26.3 an explicit empty list plays no frames. Omit it for sequential playback.
                animation = meta['animation']
                if animation.get('frames') == []:
                    animation.pop('frames')
                self.put(dest.with_suffix('.png.mcmeta'), {'animation': animation})
        return 'jugcraft:' + output

    def block_model(self, name, namespace='mekanism'):
        base = self.art[namespace] / 'models/block'
        data = json.loads(self.read(base / (name + '.json')))
        parent = data.get('parent', '')
        if parent == 'mekanism:block/flat_model':
            flat = json.loads(self.read(base / 'flat_model.json'))
            data['parent'] = 'minecraft:block/block'
            data.setdefault('display', flat['display'])
        elif parent.startswith(('mekanism:block/', 'mekanismgenerators:block/', 'mekmm:block/')):
            source = parent.split('/', 1)[1]
            # Use the owner's face mapping and active overrides on the same model.
            inherited = self.block_model(source, parent.split(':')[0])
            inherited['textures'].update(data.get('textures', {}))
            data = inherited
        if data.get('loader') in ('neoforge:composite', 'forge:composite'):
            # The supplied cutout housings and translucent windows share the same atlas keys.
            children = data.pop('children')
            data.pop('loader')
            data['elements'] = []
            for section in children.values():
                if 'parent' in section:
                    assert section['parent'] == 'mekanism:block/solar_neutron_activator'
                    section = json.loads(self.read(base / 'solar_neutron_activator.json'))
                    for key in ('credit', 'display'):
                        if key in section:
                            data.setdefault(key, section[key])
                for key, value in section.get('textures', {}).items():
                    if data['textures'].setdefault(key, value) != value:
                        raise ValueError(f'Conflicting composite textures on {name}, {key}')
                data['elements'].extend(section['elements'])
        # MM's centrifuging factory base spells block/block as block_block.
        # Keep its authored geometry and inherit the vanilla block transforms.
        if namespace == 'mekmm' and parent == 'block_block':
            data['parent'] = 'minecraft:block/block'
        if data.get('parent') == 'block/cube_all' and data.get('elements'):
            data['parent'] = 'minecraft:block/block'
        for key, ref in data['textures'].items():
            if ref.startswith(('mekanism', 'qioautocrafter:', 'mekmm:', 'mekacannon:')):
                data['textures'][key] = self.texture(ref)
        data.pop('render_type', None)
        for element in data.get('elements', []):
            light = element.pop('neoforge_data', {}).get('block_light', 0)
            for face in element['faces'].values():
                light = max(light, face.pop('neoforge_data', {}).get('block_light', 0))
            if light:
                element['light_emission'] = light
        return data

    def factory_model(self, name, lit):
        """Flatten the supplied two-child NeoForge model, retaining active textures and tier LEDs."""
        tier, process = FACTORIES[name]
        source = 'factory/' + process + ('/active/' if lit else '/') + tier
        children = json.loads(self.read(self.art['mekanism'] / f'models/block/{source}.json'))['children']
        assert set(children) == {'base', 'front_led'}
        result = {'parent': 'minecraft:block/block', 'textures': {}, 'elements': []}
        for node in children.values():
            model = self.block_model(node['parent'].split('/', 1)[1])
            if 'credit' in model:
                result['credit'] = model['credit']
            assert not result['textures'].keys() & model['textures'].keys()
            result['textures'].update(model['textures'])
            for key, value in node.get('textures', {}).items():
                result['textures'][key] = self.texture(value)
            result['elements'].extend(model['elements'])
        # NeoForge composites draw their overlays in a separate pass. Minecraft's
        # baked quads need real clearance between the tier light, casing and port.
        for part in result['elements']:
            if part.get('name') == 'port':
                if set(part['faces']) == {'south'}:
                    part['from'][2] = 16.1
                part['to'][2] = 16.1
            elif part.get('name') == 'port_led':
                part['from'][2] = part['to'][2] = 16.2
            elif part.get('name') == 'front_panel_led':
                part['from'][2] = -0.1
                part['to'][1] = 16.1
        return result

    def item(self, name, model):
        self.put(ASSETS / f'models/item/{name}.json', model)
        definition = {'model': {'type': 'minecraft:model', 'model': 'jugcraft:item/' + name}}
        if name == 'flamethrower':
            # Every use tick changes the stored gas component on the same held item.
            definition['hand_animation_on_swap'] = False
        self.put(ASSETS / f'items/{name}.json', definition)

    def alarm(self):
        core = self.art['mekanism']
        variants = json.loads(self.read(core / 'blockstates/industrial_alarm.json'))['variants']
        states = {}
        for key, variant in variants.items():
            variant['model'] = variant['model'].replace('mekanism:', 'jugcraft:')
            if 'y' in variant:
                variant['y'] %= 360
            states[key.replace('active=', 'lit=')] = variant
        self.put(ASSETS / 'blockstates/industrial_alarm.json', {'variants': states})
        body = self.block_model('industrial_alarm')
        self.put(ASSETS / 'models/block/industrial_alarm.json', body)
        self.item('industrial_alarm', {'parent': 'jugcraft:block/industrial_alarm'})
        # The original renderer adds the globe over the active base. Bake the two layers
        # together so the light needs no block entity and works on every attachment face.
        active = self.block_model('industrial_alarm_active')
        active['textures']['glow'] = 'jugcraft:block/juganism/alarm_glow'
        self.put(ASSETS / 'textures/block/juganism/alarm_glow.png', self.read(core / 'render/industrial_alarm_active.png'))
        for part in body['elements']:
            if part.get('name') in ('light_box', 'bulb'):
                part['light_emission'] = 15
                for face in part['faces'].values():
                    face['texture'] = '#glow'
                    # The active renderer sheet is 64 px, twice the model sheet.
                    # Sample the orange bulb and the translucent amber lens separately.
                    face['uv'] = [4, 0, 4.5, .75] if part['name'] == 'bulb' else [0, 4.5, 1, 5.5]
                active['elements'].append(part)
        self.put(ASSETS / 'models/block/industrial_alarm_active.json', active)
        event = json.loads(self.read(core / 'sounds.json'))['tile.machine.industrial_alarm']
        assert event['sounds'] == [{'attenuation_distance': 128, 'name': 'mekanism:tile/industrial_alarm'}]
        self.put(ASSETS / 'sounds/juganism/industrial_alarm.ogg', self.read(core / 'sounds/tile/industrial_alarm.ogg'))
        for namespace, category in [('mekanism', 'machine'), ('mekanismgenerators', 'generator')]:
            art = self.art[namespace]
            events = json.loads(self.read(art / 'sounds.json'))
            language = json.loads(self.read(art / 'lang/en_us.json'))
            for key, (source, subtitle) in MOTORS.items():
                if key.endswith('_generator') != (category == 'generator'):
                    continue
                event = events[f'tile.{category}.{source}']
                assert language[event['subtitle']] == subtitle
                sound, = event['sounds']
                domain, path = sound.split(':')
                assert domain == namespace and '..' not in path and path.startswith(('tile/', 'generator/'))
                sample = self.read(art / f'sounds/{path}.ogg')
                assert sample.startswith(b'OggS')
                self.put(ASSETS / f'sounds/juganism/{key}.ogg', sample)

    def autocrafter(self):
        ns = 'qioautocrafter'
        art = self.art[ns]
        from model_writer import separate_coplanar
        base = self.block_model(ns, ns)
        separate_coplanar(base["elements"])
        active = json.loads(self.read(art / 'models/block/qioautocrafter_active.json'))
        assert active['parent'] == 'qioautocrafter:block/qioautocrafter'
        assert json.loads(self.read(art / 'models/item/qioautocrafter.json'))['parent'] == active['parent']
        for suffix in ('', '_active'):
            model = {**base, 'textures': dict(base['textures'])}
            if suffix:
                for key, value in active['textures'].items():
                    model['textures'][key] = self.texture(value)
            self.put(ASSETS / f'models/block/{CRAFTER}{suffix}.json', model)
        variants = {}
        for state, variant in json.loads(self.read(art / 'blockstates/qioautocrafter.json'))['variants'].items():
            suffix = '_active' if 'active=true' in state else ''
            assert variant['model'] == active['parent'] + suffix
            variants[state.replace('active=', 'lit=')] = {**variant, 'model': 'jugcraft:block/' + CRAFTER + suffix}
        assert len(variants) == 8
        self.put(ASSETS / f'blockstates/{CRAFTER}.json', {'variants': variants})
        self.item(CRAFTER, {'parent': 'jugcraft:block/' + CRAFTER})
        for icon in ('pinned', 'unpinned'):
            self.texture('qioautocrafter:gui/button/' + icon)

    def models(self):
        self.alarm()
        builder.models(self, ASSETS)
        glass.models(self, ASSETS)
        layers = {}
        for index, kind in enumerate(('humanoid', 'humanoid_leggings'), start=1):
            path = f'textures/models/armor/hazmat_layer_{index}.png'
            self.put(ASSETS / f'textures/entity/equipment/{kind}/juganism/hazmat.png', self.read(self.art['mekanism'] / path))
            layers[kind] = [{'texture': 'jugcraft:juganism/hazmat'}]
        self.put(ASSETS / 'equipment/juganism_hazmat.json', {'layers': layers})
        for tier in ('basic', 'advanced'):
            self.put(ASSETS / f'textures/item/{tier}_circuit.png', self.read(
                self.art['mekanism'] / f'textures/item/{tier}_control_circuit.png'))
        juganism_gear.export(self, ASSETS)
        for name, source in ITEMS.items():
            if source.endswith('_silver'):
                model = json.loads(self.read(self.art['mekmm'] / f'models/item/{source}.json'))
                assert model['textures'] == {'layer0': 'mekmm:item/' + source}
                model['textures']['layer0'] = self.texture(model['textures']['layer0'])
                self.item(name, model)
                continue
            if name in engineering.MODULES:
                continue
            if name in juganism_gear.PIECES or name in juganism_meka.ITEMS or name in weapons.ITEMS or name in ('atomic_disassembler', 'flamethrower'):
                continue
            if name == 'electric_bow':
                def bow_model(variant):
                    model = json.loads(self.read(self.art['mekanism'] / f'models/item/{variant}.json'))
                    self.put(ASSETS / f'models/item/{variant}.json', {'parent': 'minecraft:item/bow',
                             'textures': {'layer0': self.texture(model['textures']['layer0'])}})
                    return {'type': 'minecraft:model', 'model': 'jugcraft:item/' + variant}

                art = json.loads(self.read(self.art['mekanism'] / 'models/item/electric_bow.json'))
                draws = art['overrides']
                self.put(ASSETS / 'items/electric_bow.json', {'model': {
                    'type': 'minecraft:condition', 'property': 'minecraft:using_item',
                    'on_false': bow_model(name), 'on_true': {
                        'type': 'minecraft:range_dispatch', 'property': 'minecraft:use_duration', 'scale': 0.05,
                        'fallback': bow_model('electric_bow_pulling_0'),
                        'entries': [{'threshold': frame['predicate']['mekanism:pull'],
                                     'model': bow_model(frame['model'].split('/')[-1])} for frame in draws[1:]]}}})
                continue
            if name == 'portable_qio_dashboard':
                model = json.loads(self.read(self.art['mekanism'] / 'models/item/portable_qio_dashboard.json'))
                self.item(name, {'parent': model['parent'],
                                 'textures': {key: self.texture(source) for key, source in model['textures'].items()}})
                continue
            if name == 'robit':
                self.robit()
                continue
            if name in ('crafting_formula', 'configuration_card'):
                for variant in (name, name + '_encoded'):
                    self.put(ASSETS / f'models/item/{variant}.json', {'parent': 'minecraft:item/generated',
                             'textures': {'layer0': self.texture('mekanism:item/' + variant)}})
                self.put(ASSETS / f'items/{name}.json', {'model': {
                    'type': 'minecraft:condition', 'property': 'minecraft:has_component',
                    'component': 'jugcraft:' + name,
                    'on_true': {'type': 'minecraft:model', 'model': 'jugcraft:item/' + name + '_encoded'},
                    'on_false': {'type': 'minecraft:model', 'model': 'jugcraft:item/' + name}}})
                continue
            if name == 'hdpe_elytra':
                core = self.art['mekanism']
                self.put(ASSETS / 'equipment/hdpe_elytra.json',
                         {'layers': {'wings': [{'texture': 'jugcraft:hdpe_elytra'}]}})
                self.put(ASSETS / 'textures/entity/equipment/wings/hdpe_elytra.png',
                         self.read(core / 'textures/entity/hdpe_elytra.png'))
                for variant in (name, 'hdpe_broken_elytra'):
                    source_model = json.loads(self.read(core / f'models/item/{variant}.json'))
                    self.put(ASSETS / f'models/item/{variant}.json', {'parent': 'minecraft:item/generated',
                             'textures': {'layer0': self.texture(source_model['textures']['layer0'])}})
                self.put(ASSETS / 'items/hdpe_elytra.json', {'model': {
                    'type': 'minecraft:condition', 'property': 'minecraft:broken',
                    'on_true': {'type': 'minecraft:model', 'model': 'jugcraft:item/hdpe_broken_elytra'},
                    'on_false': {'type': 'minecraft:model', 'model': 'jugcraft:item/hdpe_elytra'}}})
                continue
            if name == 'configurator':
                self.item(name, {'parent': 'minecraft:item/handheld',
                                 'textures': {'layer0': self.texture('mekanism:item/' + source)}})
                continue
            if name in ('turbine_blade', 'hohlraum'):
                self.item(name, {'parent': 'minecraft:item/generated',
                                 'textures': {'layer0': self.texture('mekanismgenerators:item/' + name)}})
                continue
            if name == 'solar_cell':
                # Render the panel players actually install. Its 16-pixel face on the
                # generator atlas stays sharp in the hotbar and shows a rim in hand.
                housing = self.block_model('solar_generator', 'mekanismgenerators')
                cell = next(e for e in housing['elements'] if e.get('name') == 'solarPanel')
                textures = {key: housing['textures'][key] for key in ('all', 'particle')}
                self.item(name, {'parent': 'minecraft:block/block', 'credit': housing['credit'],
                                 'textures': textures, 'elements': [cell],
                                 'display': {'gui': {'rotation': [58, 215, 0], 'scale': [.74, .74, .74]}}})
                continue
            self.item(name, {'parent': 'minecraft:item/generated',
                             'textures': {'layer0': self.texture('mekanism:item/' + source)}})
        self.multiblock_models(BOILER)
        self.multiblock_models(TURBINE, 'mekanismgenerators')
        self.multiblock_models(FISSION, 'mekanismgenerators')
        self.multiblock_models(FUSION, 'mekanismgenerators')
        self.multiblock_models((*SPS, 'radioactive_waste_barrel', 'dimensional_stabilizer', 'oredictionificator'))
        # The energy link and reactor effect sample the original art directly outside the block atlas.
        for path in ('block/laser', 'item/pellet_antimatter'):
            self.put(ASSETS / f'textures/entity/juganism/{path.split("/")[-1]}.png',
                     self.read(self.art['mekanism'] / f'textures/{path}.png'))
        self.put(ASSETS / 'textures/entity/juganism/energy_core.png',
                 self.read(self.art['mekanism'] / 'render/energy_core.png'))
        self.put(ASSETS / 'textures/entity/juganism/turbine.png',
                 self.read(self.art['mekanismgenerators'] / 'render/turbine.png'))
        self.multiblock_models(EVAPORATION)
        self.multiblock_models(INDUCTION)
        for name, source in BLOCKS.items():
            if name == 'bio_fuel_block':
                model = {'parent': 'minecraft:block/cube_bottom_top', 'textures': {
                    face: self.texture('mekanism:block/bio_fuel_block_' + face) for face in ('side', 'top', 'bottom')}}
            else:
                model = {'parent': 'minecraft:block/cube_all', 'textures': {'all': self.texture('mekanism:block/' + source)}}
            self.put(ASSETS / f'models/block/{name}.json', model)
            self.put(ASSETS / f'blockstates/{name}.json', {'variants': {'': {'model': 'jugcraft:block/' + name}}})
            self.item(name, {'parent': 'jugcraft:block/' + name})
        self.cardboard_box()
        for name in PERSONAL:
            self.personal_storage(name)
        for name in MACHINES:
            namespace = 'mekanismgenerators' if name in GENERATORS else 'mekanism'
            source = name.removeprefix('juganism_')
            variants = {}
            for lit in (False, True):
                suffix = '_active' if lit else ''
                if name in FACTORIES:
                    model = self.factory_model(name, lit)
                elif name == 'logistical_sorter':
                    from model_writer import close_open_faces, separate_coplanar
                    model = self.block_model(name + suffix)
                    close_open_faces(model['elements'])
                    separate_coplanar(model['elements'])
                    for face, angle in [('up', 270), ('down', 90)]:
                        variants[f'facing={face},lit={str(lit).lower()}'] = {
                            'model': 'jugcraft:block/' + name + suffix, 'x': angle}
                elif name == 'nutritional_liquifier':
                    from model_writer import close_open_faces, separate_coplanar
                    # The two child models share one texture. Keep the sloped paddles
                    # visible through the four windows and brighten the blades at work.
                    children = json.loads(self.read(self.art[namespace] / 'models/block/nutritional_liquifier.json'))['children']
                    model, blades = [self.block_model(children[key]['parent'].split('/')[-1]) for key in ('base', 'blade')]
                    assert model['textures']['0'] == blades['textures']['0']
                    for blade in blades['elements']:
                        if lit:
                            blade['light_emission'] = 10
                        model['elements'].append(blade)
                    # Moving the window frame off the glass exposes the thin ends of the rails.
                    separate_coplanar(model['elements'])
                    close_open_faces(model['elements'])
                    separate_coplanar(model['elements'])
                elif name in ('pigment_extractor', 'painting_machine'):
                    model = self.block_model(name + suffix)
                elif ((name in GENERATORS and name != 'heat_generator') or name in GAS_MACHINES + SLURRY_MACHINES
                      or name in ('modification_station', 'formulaic_assemblicator', 'juganism_electrolytic_separator', 'chargepad', 'juganism_electric_pump', 'fluidic_plenisher')):
                    from model_writer import close_open_faces, separate_coplanar
                    model = self.block_model(source, namespace)
                    if name == 'juganism_chemical_oxidizer':
                        # The underside points past the right edge of the supplied sheet.
                        # Mirror the 4x1 bridge's top face onto its underside.
                        bridge = next(part for part in model['elements'] if part.get('name') == 'bridge')
                        bridge['faces']['down']['uv'] = [3.75, 0, 2.75, 0.25]
                    for element in model['elements']:
                        if any('led' in model['textures'].get(face['texture'].lstrip('#'), '')
                               for face in element['faces'].values()):
                            element['light_emission'] = 13 if lit else 0
                    separate_coplanar(model['elements'])
                    if close_open_faces(model['elements']):
                        separate_coplanar(model['elements'])
                    if lit and name == 'antiprotonic_nucleosynthesizer':
                        # Render the supplied animated pellet between the two poles in the active baked model.
                        source_path = self.art['mekanism'] / 'textures/item/pellet_antimatter.png'
                        target = ASSETS / 'textures/block/juganism/synthesis.png'
                        self.put(target, self.read(source_path))
                        self.put(target.with_suffix('.png.mcmeta'), self.read(source_path.with_suffix('.png.mcmeta')))
                        model['textures']['reaction'] = 'jugcraft:block/juganism/synthesis'
                        model['elements'].append({
                            'name': 'antimatter', 'from': [6.12, 9.42, 6.22], 'to': [9.88, 13.58, 6.78],
                            'light_emission': 15, 'shade': False,
                            'faces': {side: {'texture': '#reaction', 'uv': [3, 2, 13, 15] if side in ('north', 'south')
                                             else [6, 6, 9, 9]} for side in ('north', 'south', 'east', 'west', 'up', 'down')}})
                elif name == 'metallurgic_infuser' and lit:
                    # The supplied infuser has one housing. Illuminate its indicator sheet while working.
                    model = self.block_model(source)
                    for part in model['elements']:
                        if any(f['texture'] == '#2' for f in part['faces'].values()):
                            part['light_emission'] = 8
                else:
                    model = self.block_model(source + suffix, namespace)
                if name == 'resistive_heater':
                    # The side ports and indicator masks overlap each other and both side walls.
                    for part in model['elements']:
                        if part.get('name', '').startswith('port_'):
                            gap = 0.24 if part['name'].endswith('_led') else 0.12
                            left = 'left' in part['name']
                            face = part['from' if left else 'to'][0]
                            for corner in ('from', 'to'):
                                part[corner][0] += (-gap if left else 16 + gap) - face
                if name in ('pigment_extractor', 'painting_machine'):
                    # Keep the glowing cap just outside the rear port.
                    led = next(part for part in model['elements'] if part.get('name') == 'port_led')
                    for corner in ('from', 'to'):
                        led[corner][2] += 0.1
                if name == 'heat_generator':
                    # Offset the supplied emissive overlay slightly from the underlying port.
                    led = next(part for part in model['elements'] if part.get('name') == 'port_led')
                    for corner in ('from', 'to'):
                        led[corner][2] -= 0.1
                self.put(ASSETS / f'models/block/{name}{suffix}.json', model)
                for angle, face in enumerate(('north', 'east', 'south', 'west')):
                    variants[f'facing={face},lit={str(lit).lower()}'] = {
                        'model': 'jugcraft:block/' + name + suffix, 'y': angle * 90}
            self.put(ASSETS / f'blockstates/{name}.json', {'variants': variants})
            self.item(name, {'parent': 'jugcraft:block/' + name})
        self.qio()
        self.autocrafter()
        more.models(self, ASSETS)
        additions.models(self, ASSETS, DATA)
        weapons.models(self, ASSETS)
        kit.models(self, ASSETS)
        for name in ("fuel_icons", "pump"):
            self.texture("mekagenjei:gui/" + name)
        self.digital_miner()
        self.security_desk()
        self.process_columns()
        self.seismic()
        self.teleporters()
        self.entangloporter()
        self.wind()
        for name in SOLAR:
            self.solar(name)
        for name, (tier, kind) in TRANSPORT.items():
            self.transmitter(name, tier, kind)
        for cable in CABLES:
            self.cable(cable)
        for tier in CIRCUITS:
            self.cube(tier)
            self.bin(tier)
            self.tanks(tier)
        for name in ['base', 'inner_screen', 'slot/input', 'slot/extra', 'slot/output', 'slot/power',
                     'gauge/standard', 'gauge/normal', 'progress/bidirectional', 'slot/normal', 'slot/overlay_upgrade', 'bar/vertical_power', 'progress/right', 'progress/down', 'progress/flame', 'energy', 'heat',
                     'bar/horizontal_power_long', 'slot/overlay_power', 'slot/overlay_plus', 'slot/overlay_minus',
                     'arrow_up', 'arrow_down', 'button/searchbar_autofocus_on', 'button/searchbar_autofocus_off']:
            self.put(ASSETS / f'textures/gui/juganism/{name}.png',
                     self.read(self.art['mekanism'] / f'gui/{name}.png'))

    def multiblock_models(self, blocks, namespace='mekanism'):
        # Keep weighted panels, tier geometry, lit controls and ports from the supplied blockstates.
        for key in blocks:
            source_key = 'control_rod_assembly' if key == 'fission_control_rod_assembly' else key
            source = json.loads(self.read(self.art[namespace] / f'blockstates/{source_key}.json'))
            variants = {}
            for state, target in source['variants'].items():
                if key == 'boiler_valve':
                    state = {'mode=input': 'coolant=false,lit=false', 'mode=output_steam': 'coolant=false,lit=true',
                             'mode=output_coolant': 'coolant=true,lit=true'}[state]
                for entry in (target if isinstance(target, list) else [target]):
                    path = entry['model'].split('/', 1)[1]
                    local = key if key in CELLS + PROVIDERS or key in FISSION and key != 'fission_reactor_port' else path.replace('/', '_')
                    if key in FUSION:
                        local = key + ('_on' if state == 'active=true' else '')
                    model = self.block_model(path, namespace)
                    if local in ('supercharged_coil', 'laser'):
                        from model_writer import separate_coplanar
                        # Keep the supplied LED flush to the mount. Recess its backing and
                        # move the tiny wire overlays clear of their neighbours at distance.
                        for part in model['elements']:
                            if part.get('name') == 'port':
                                part['from'][1] = 0.12
                        separate_coplanar(model['elements'])
                    if local in LASERS[1:]:
                        # Pull the six connector backs clear of the frame's inside faces.
                        from model_writer import separate_coplanar
                        separate_coplanar(model['elements'])
                    if local == 'radioactive_waste_barrel':
                        # The source lid is an inside-out cube. Keep its recessed top and inward-facing walls.
                        lid = model['elements'].pop()
                        assert lid['name'] == 'barrel_inside'
                        x, y, z = lid['to']
                        u, v, w = lid['from']
                        for face, lo, hi in (
                                ('north', [x, y, w], [u, v, 14]), ('south', [x, y, 2], [u, v, z]),
                                ('west', [u, y, z], [14, v, w]), ('east', [2, y, z], [x, v, w]),
                                ('up', [x, y - 1, z], [u, y, w])):
                            model['elements'].append({'name': 'lid_' + face, 'from': lo, 'to': hi,
                                                      'faces': {face: lid['faces'][face]}})
                    if local == 'thermal_evaporation_controller_active':
                        led = next(part for part in model['elements'] if part.get('name') == 'machine_front_led')
                        for corner in ('from', 'to'):
                            led[corner][2] = -0.12
                    self.put(ASSETS / f'models/block/{local}.json', model)
                    entry['model'] = 'jugcraft:block/' + local
                    for axis in ('x', 'y'):
                        if axis in entry:
                            entry[axis] %= 360
                variants[state.replace('active=', 'lit=')] = target
            if key == 'boiler_valve':
                variants['coolant=true,lit=false'] = variants['coolant=false,lit=false']
            if key == 'fission_reactor_port':
                # Split the input role into labelled fuel and coolant connections.
                variants = {'mode=fuel': variants['mode=input'], 'mode=water': variants['mode=input'],
                            'mode=steam': variants['mode=output_coolant'], 'mode=waste': variants['mode=output_waste']}
            self.put(ASSETS / f'blockstates/{key}.json', {'variants': variants})
            item_model = {'boiler_valve': 'boiler_valve_input', 'fission_reactor_port': 'fission_port_input'}.get(key, key)
            self.item(key, {'parent': 'jugcraft:block/' + item_model})

    def cardboard_box(self):
        name = 'cardboard_box'
        opened = self.block_model(name)
        sealed = self.block_model(name + '_storage')
        # CORE's open box has an inverted inner cube and two zero-thickness flaps.
        # Fold its two original atlases over a one-pixel rim with a recessed liner.
        a, b, outer, inner = opened['elements']
        assert outer['from'] == inner['to'] == [0, 0, 0]
        for flap in (a, b):
            flap['from'][1] = 15.5
            flap['from'][2], flap['to'][2] = 0.125, 15.875
        sides = ('north', 'south', 'west', 'east', 'up', 'down')

        def fold(start, end, outside, inside):
            faces = {s: {'texture': '#side_plain' if s in ('up', 'down') else '#5'} for s in sides}
            faces[outside] = outer['faces'][outside]
            faces[inside] = inner['faces'][inside]
            return {'from': start, 'to': end, 'faces': faces}

        opened['elements'] = [a, b, fold([0, 0, 0], [16, 1, 16], 'down', 'up'),
                              fold([0, 1, 0], [16, 16, 1], 'north', 'south'),
                              fold([0, 1, 15], [16, 16, 16], 'south', 'north'),
                              fold([0, 1, 1], [1, 16, 15], 'west', 'east'),
                              fold([15, 1, 1], [16, 16, 15], 'east', 'west')]
        for part in opened['elements'][2:]:
            for face in part['faces'].values():
                face.pop('cullface', None)
        for key, model in ((name, opened), (name + '_storage', sealed)):
            self.put(ASSETS / f'models/block/{key}.json', model)
            self.put(ASSETS / f'models/item/{key}.json', {'parent': 'jugcraft:block/' + key})
        self.put(ASSETS / f'blockstates/{name}.json', {'variants': {
            'storage=false': {'model': 'jugcraft:block/cardboard_box'},
            'storage=true': {'model': 'jugcraft:block/cardboard_box_storage'}}})
        self.put(ASSETS / f'items/{name}.json', {'model': {
            'type': 'minecraft:condition', 'property': 'minecraft:has_component',
            'component': 'jugcraft:packed_block',
            'on_true': {'type': 'minecraft:model', 'model': 'jugcraft:item/cardboard_box_storage'},
            'on_false': {'type': 'minecraft:model', 'model': 'jugcraft:item/cardboard_box'}}})

    def personal_storage(self, name):
        # CORE draws the chest in a block entity renderer. Its inventory model
        # already has the body, lid and latch mapped to the supplied chest atlas.
        root = self.art['mekanism']
        chest = name == 'personal_chest'
        model_id = 'jugcraft:block/' + name
        variants = {}
        for opened in (False, True):
            suffix = '_open' if opened else ''
            if chest:
                model = json.loads(self.read(root / 'models/item/personal_chest.json'))
                model['parent'] = 'minecraft:block/block'
                model['textures']['particle'] = model['textures']['all']
                if opened:
                    for piece in model['elements']:
                        if piece['name'] in ('lid', 'latch'):
                            piece['rotation'] = {'origin': [8, 10, 15], 'axis': 'x', 'angle': 45}
            else:
                model = json.loads(self.read(root / f'models/block/{name}{suffix}.json'))
                if opened:
                    model['parent'] = model_id
            for key, ref in model['textures'].items():
                model['textures'][key] = self.texture(ref)
            self.put(ASSETS / f'models/block/{name}{suffix}.json', model)
            for orientation, part in json.loads(self.read(root / f'blockstates/{name}.json'))['variants'].items():
                if not chest and part['model'].endswith('_open') != opened:
                    continue
                key = orientation + ',open=' + str(opened).lower() if chest else orientation
                variants[key] = dict(part, model=model_id + suffix)
        assert len(variants) == (8 if chest else 12)
        self.put(ASSETS / f'blockstates/{name}.json', {'variants': variants})
        self.item(name, {'parent': model_id})

    def entangloporter(self):
        from model_writer import close_open_faces, separate_coplanar
        name = 'quantum_entangloporter'
        model = self.block_model(name)
        model['parent'] = 'minecraft:block/block'
        for part in model['elements']:
            if part['name'] == 'core_led':
                # The source child mesh is tilted around the center of the device.
                part['rotation'] = {'origin': [8, 8, 8], 'x': 45, 'y': 0, 'z': -45}
            elif part['name'].endswith('_led'):
                for axis in range(3):
                    if part['from'][axis] == part['to'][axis]:
                        edge = part['from'][axis]
                        part['from'][axis] = part['to'][axis] = -0.03 if edge == 0 else 16.03
        close_open_faces(model['elements'])
        separate_coplanar(model['elements'])
        self.put(ASSETS / f'models/block/{name}.json', model)
        self.put(ASSETS / f'blockstates/{name}.json', {'variants': {'': {'model': 'jugcraft:block/' + name}}})
        self.item(name, {'parent': 'jugcraft:block/' + name})

    def robit(self):
        from model_writer import close_open_faces, separate_coplanar
        core = self.art['mekanism']

        def shape(name):
            model = json.loads(self.read(core / f'models/item/{name}.json'))
            assert model.pop('loader') == 'mekanism:robit'
            for part in model['elements']:
                if part.pop('neoforge_data', {}).get('block_light'):
                    part['light_emission'] = 15
            separate_coplanar(model['elements'])
            close_open_faces(model['elements'])
            return model

        base = shape('robit')
        winged = shape('robit_allay')
        assert winged.pop('parent') == 'mekanism:item/robit'
        winged['display'] = base['display']
        skins = self.core / 'data/mekanism/mekanism/robit_skin'
        assert {p.stem for p in skins.glob('*.json')} == ROBIT_SKINS.keys()
        labels = json.loads(self.read(core / 'lang/en_us.json'))
        for key, (count, label) in ROBIT_SKINS.items():
            assert labels['robit_skin.mekanism.' + key] == label
            recipe = json.loads(self.read(skins / f'{key}.json'))
            if key == 'allay':
                assert recipe['type'] == 'mekanism:advancement_based'
                assert recipe['advancement'] == 'minecraft:husbandry/allay_deliver_item_to_player'
                assert recipe['custom_model'] == 'mekanism:item/robit_allay'
            else:
                assert recipe['type'] == 'mekanism:basic'
            assert len(recipe['textures']) == count
            for index, source in enumerate(recipe['textures']):
                frame = key + (str(index + 1) if index else '')
                assert source == 'mekanism:' + frame
                name = frame if key == 'robit' else 'robit/' + frame
                tex = f'item/juganism/{name}'
                self.put(ASSETS / f'textures/{tex}.png', self.read(core / f'textures/entity/robit/{frame}.png'))
                # Only the first sheet of each shape defines geometry. Other frames share those two meshes.
                if frame == 'robit':
                    model = base
                elif frame == 'allay':
                    model = winged
                else:
                    model = {'parent': 'jugcraft:item/robit/allay' if key == 'allay' else 'jugcraft:item/robit'}
                self.item(name, dict(model, textures={'robit': 'jugcraft:' + tex, 'particle': '#robit'}))

    def miner_shell(self, elements, name='digital_miner'):
        # Clip the actual mesh to each occupied cell and round outwards to block pixels.
        # The sole non-orthogonal part is the hinged keyboard, rotated around X.
        from itertools import product
        from math import ceil, cos, floor, radians, sin
        bounds = []
        for part in elements:
            lo, hi = part['from'], part['to']
            if any(a >= b for a, b in zip(lo, hi)):
                continue
            if rot := part.get('rotation'):
                assert rot['axis'] == 'x'
                angle = radians(rot['angle'])
                _, oy, oz = rot['origin']
                points = [(x, oy + cos(angle)*(y-oy) - sin(angle)*(z-oz),
                           oz + sin(angle)*(y-oy) + cos(angle)*(z-oz)) for x, y, z in product(*zip(lo, hi))]
                lo, hi = zip(*[(min(axis), max(axis)) for axis in zip(*points)])
            bounds.append(([floor(a + .02) for a in lo], [ceil(a - .02) for a in hi]))
        cells = [(0, 0, 0)] + [p for p in product(range(-1, 2), range(2), range(-1, 2)) if any(p)]
        shell = []
        for at in cells:
            boxes = []
            for lo, hi in bounds:
                start = [max(0, v - 16 * n) for v, n in zip(lo, at)]
                end = [min(16, v - 16 * n) for v, n in zip(hi, at)]
                if all(a < b for a, b in zip(start, end)):
                    boxes.append(start + end)
            assert boxes, at
            shell.append({'at': at, 'boxes': boxes})
        self.put(RES / f'jugcraft/hearth/{name}.json', shell)

    def process_columns(self):
        from model_writer import close_open_faces, separate_coplanar
        for name in COLUMNS:
            states = {'half=upper': {'model': 'minecraft:block/air'}}
            for lit, suffix in [('false', ''), ('true', '_active')]:
                # The source centrifuge uses the same housing in both states.
                model_id = name if name == 'isotopic_centrifuge' else name + suffix
                if not suffix or model_id != name:
                    model = self.block_model(model_id)
                    model.pop('groups', None)
                    for element in model['elements']:
                        for face in element['faces'].values():
                            face.pop('cullface', None)
                    separate_coplanar(model['elements'])
                    close_open_faces(model['elements'])
                    self.put(ASSETS / f'models/block/{model_id}.json', model)
                for turn, facing in enumerate(('north', 'east', 'south', 'west')):
                    states[f'facing={facing},half=lower,lit={lit}'] = {
                        'model': 'jugcraft:block/' + model_id, 'y': turn * 90}
            self.put(ASSETS / f'blockstates/{name}.json', {'variants': states})
            self.item(name, {'parent': 'jugcraft:block/' + name})

    def security_desk(self):
        from model_writer import separate_coplanar
        name = 'security_desk'
        model = self.block_model(name)
        # Preserve the monitor's lit face and reserve space for the upper half.
        screen = next(part for part in model['elements'] if part['name'] == 'monitor_screen_led')
        screen['light_emission'] = 10
        screen['from'][2] = 10.95
        screen['to'][2] = 11
        separate_coplanar(model['elements'])
        self.put(ASSETS / f'models/block/{name}.json', model)
        self.item(name, {'parent': 'jugcraft:block/' + name})
        states = json.loads(self.read(self.art['mekanism'] / 'blockstates/security_desk.json'))['variants']
        variants = {'part=1': {'model': 'minecraft:block/air'}}
        for key, part in states.items():
            variants['part=0,' + key] = {'model': 'jugcraft:block/' + name, 'y': part.get('y', 0) % 360}
        self.put(ASSETS / f'blockstates/{name}.json', {'variants': variants})
        self.put(RES / 'jugcraft/hearth/security_desk.json', [
            {'at': [0, 0, 0], 'boxes': [[0, 0, 0, 16, 13, 16], [3, 13, 2, 13, 14, 7],
                                      [4, 13, 10, 12, 14, 14], [1, 14, 11, 15, 16, 13]]},
            {'at': [0, 1, 0], 'boxes': [[1, 0, 11, 15, 8, 13], [2, 0, 13, 14, 6, 14]]}])

    def digital_miner(self, name='digital_miner', namespace='mekanism'):
        from model_writer import close_open_faces, separate_coplanar
        # The CORE mesh is centered on the middle block of the lower layer.
        # The other 17 cells reserve space, collision and access to the same inventory.
        variants = {f'part={part}': {'model': 'minecraft:block/air'} for part in range(1, 18)}
        for lit, suffix in [('false', ''), ('true', '_active')]:
            model = self.block_model(name + suffix, namespace)
            model.pop('groups', None)
            for element in model['elements']:
                for face in element['faces'].values():
                    face.pop('cullface', None)
            separate_coplanar(model['elements'])
            close_open_faces(model['elements'])
            # CORE puts the outer LED overlays up to 0.19 pixels beyond vanilla's
            # [-16, 32] bounds. Scale the entire mesh, pivots and hit shape together.
            # Clipping individual faces would put the lights flush with their ports.
            def fit(point):
                return [round(c + .99 * (v - c), 6) for v, c in zip(point, (8, 10, 8))]
            for element in model['elements']:
                for key in ('from', 'to'):
                    point = element[key] = fit(element[key])
                    assert all(-16 <= x <= 32 for x in point), (name, point)
                if rotation := element.get('rotation'):
                    rotation['origin'] = fit(rotation['origin'])
            if not suffix:
                self.miner_shell(model['elements'], name)
            self.put(ASSETS / f'models/block/{name}{suffix}.json', model)
            for turn, facing in enumerate(('north', 'east', 'south', 'west')):
                variants[f'facing={facing},lit={lit},part=0'] = {
                    'model': 'jugcraft:block/' + name + suffix, 'y': turn * 90}
        self.put(ASSETS / f'blockstates/{name}.json', {'variants': variants})
        if namespace == 'mekanism':
            self.item(name, {'parent': 'jugcraft:block/' + name})
        else:
            item = json.loads(self.read(self.art[namespace] / f'models/item/{name}.json'))
            assert item['parent'] == f'{namespace}:block/{name}_active'
            item['parent'] = f'jugcraft:block/{name}_active'
            self.item(name, item)

    def seismic(self):
        from model_writer import close_open_faces, separate_coplanar
        name = 'seismic_vibrator'
        source = json.loads(self.read(self.art['mekanism'] / f'models/item/{name}.json'))
        housing, piston = [self.block_model(child['parent'].split('/')[-1]) for child in source['children'].values()]
        assert housing['textures']['1'] == piston['textures']['1']
        piston['textures']['particle'] = piston['textures']['1']
        for part in housing['elements']:
            if part.get('name') == 'port_led':
                part['from'][2] = part['to'][2] = 16.05
        separate_coplanar(housing['elements'])
        close_open_faces(housing['elements'])
        # The composite item and the idle block include the shaft. Only the active
        # block resolves the sliding part separately, so idle rigs cost no animation.
        self.item('seismic_piston', piston)
        idle = dict(housing, elements=housing['elements'] + piston['elements'])
        self.put(ASSETS / f'models/block/{name}.json', idle)
        self.put(ASSETS / f'models/block/{name}_active.json', housing)
        variants = {'half=upper': {'model': 'minecraft:block/air'}}
        for lit, suffix in [('false', ''), ('true', '_active')]:
            for turn, face in enumerate(('north', 'east', 'south', 'west')):
                variants[f'facing={face},half=lower,lit={lit}'] = {
                    'model': 'jugcraft:block/' + name + suffix, 'y': turn * 90}
        self.put(ASSETS / f'blockstates/{name}.json', {'variants': variants})
        self.item(name, {'parent': 'jugcraft:block/' + name, 'display': source['display']})

    def teleporters(self):
        for name in TELEPORTERS:
            model = self.block_model(name)
            # CORE renders the light mask in a separate pass. Keep its UVs and
            # move it clear of the solid shell without opening the shared faces.
            led = next(p for p in model['elements'] if p.get('name') == 'led')
            led.update({'from': [-0.1] * 3, 'to': [16.1] * 3, 'light_emission': 15})
            self.put(ASSETS / f'models/block/{name}.json', model)
            self.put(ASSETS / f'blockstates/{name}.json', {'variants': {'': {'model': 'jugcraft:block/' + name}}})
            self.item(name, {'parent': 'jugcraft:block/' + name})
        # The controller renderer samples this strip directly. Two ticks per frame.
        art = self.art['mekanism'] / 'textures/block/teleporter_portal.png'
        assert json.loads(self.read(art.with_suffix('.png.mcmeta')))['animation']['frametime'] == 2
        self.put(ASSETS / 'textures/entity/juganism/teleporter_portal.png', self.read(art))

    def qio(self):
        from model_writer import close_open_faces, separate_coplanar
        # The array renderer places these four CORE models in the occupied bays.
        for status in ('offline', 'empty', 'partial', 'full'):
            model = self.block_model('qio_drive/qio_drive_' + status)
            model['textures']['particle'] = '#7'
            close_open_faces(model['elements'])
            separate_coplanar(model['elements'])
            self.item('qio_bay_' + status, model)
        for name in QIO:
            sensor = name == 'qio_redstone_adapter'
            variants = {}
            states = ('_offline', '_unlit', '_lit') if sensor else ('_offline', '')
            for suffix in states:
                src = name + suffix
                model = self.block_model(src)
                model.setdefault('parent', 'minecraft:block/block')
                for part in model['elements']:
                    # CORE tints its frequency overlays in its custom renderer.
                    for face in part['faces'].values():
                        face.pop('tintindex', None)
                    if part.get('name') == 'qio_dashboard_screen_led':
                        part['from'][1] = 1
                        part['to'][1] = 1.04
                close_open_faces(model['elements'])
                separate_coplanar(model['elements'])
                self.put(ASSETS / f'models/block/{src}.json', model)
                state = 'lit=' + str(suffix != '_offline').lower()
                if sensor and suffix != '_offline':
                    state += ',powered=' + str(suffix == '_lit').lower()
                for i, side in enumerate(('north', 'east', 'south', 'west', 'up', 'down')):
                    # The array's panel faces south. The small units are built on the lower face.
                    x, y = (0, (i * 90 + 180) % 360) if name == 'qio_drive_array' else (
                        (90, i * 90) if i < 4 else (0 if side == 'up' else 180, 0))
                    variants[f'facing={side},{state}'] = {'model': 'jugcraft:block/' + src, 'x': x, 'y': y}
            self.put(ASSETS / f'blockstates/{name}.json', {'variants': variants})
            self.item(name, {'parent': 'jugcraft:block/' + name + ('_unlit' if sensor else '')})

    def wind(self):
        # The same animated mesh draws the item and the placed tower. Only import
        # its texture and display transforms. The client owns the native mesh.
        art = self.art['mekanismgenerators']
        self.read(self.gen / 'mekanism/generators/client/model/ModelWindGenerator.class')
        self.put(ASSETS / 'textures/entity/juganism/wind_generator.png', self.read(art / 'render/wind_generator.png'))
        self.put(ASSETS / 'blockstates/wind_generator.json', {'variants': {'': {'model': 'jugcraft:block/wind_generator'}}})
        self.put(ASSETS / 'models/block/wind_generator.json', {
            'textures': {'particle': self.texture('mekanism:block/bottom')}})
        display = json.loads(self.read(art / 'models/item/wind_generator.json'))['display']
        self.put(ASSETS / 'models/item/wind_generator.json', {'parent': 'jugcraft:block/wind_generator', 'display': display})
        self.put(ASSETS / 'items/wind_generator.json', {'model': {
            'type': 'minecraft:special', 'base': 'jugcraft:item/wind_generator', 'model': {'type': 'jugcraft:wind_generator'}}})

    def solar(self, name):
        from model_writer import close_open_faces, separate_coplanar
        model = self.block_model(name, 'mekanismgenerators')
        advanced = name == 'advanced_solar_generator'
        if advanced:
            # The source origin is one block above the placement position. Draw
            # the foot on the controller and the canopy from the middle of the mast.
            base = [elem for elem in model['elements'] if elem['to'][1] <= -4]
            top = [elem for elem in model['elements'] if elem not in base]
            for elem in base:
                for edge in ('from', 'to'):
                    elem[edge][1] += 16
            separate_coplanar(base)
            separate_coplanar(top)
            close_open_faces(base)
            self.put(ASSETS / f'models/block/{name}_base.json', dict(model, elements=base))
            self.put(ASSETS / f'models/block/{name}_mast.json', dict(model, elements=top))
            # Keep the item entirely within vanilla's [-16, 32] model bounds.
            for elem in base:
                for edge in ('from', 'to'):
                    elem[edge][1] -= 16
            for elem in model['elements']:
                for edge in ('from', 'to'):
                    elem[edge] = [round(8 + (v - 8) * .98, 5) for v in elem[edge]]
        else:
            separate_coplanar(model['elements'])
        self.put(ASSETS / f'models/block/{name}.json', model)
        variants = {}
        for index, direction in enumerate(['north', 'east', 'south', 'west']):
            for part in range(11 if advanced else 1):
                block = 'jugcraft:block/' + name
                if advanced:
                    block = block + ('_base' if part == 0 else '_mast') if part < 2 else 'minecraft:block/air'
                key = f'facing={direction}' + (f',part={part}' if advanced else '')
                variants[key] = {'model': block, 'y': index * 90}
        self.put(ASSETS / f'blockstates/{name}.json', {'variants': variants})
        self.item(name, {'parent': 'jugcraft:block/' + name})

    def cable(self, cable):
        # The portable Fabric multipart cable uses the two supplied conductor textures.
        tex = self.texture('mekanism:block/models/multipart/' + cable)
        sides = self.texture('mekanism:block/models/multipart/' + cable + '_vertical')
        textures = {'particle': tex, 'core': tex, 'side': sides}
        core = {'from': [5, 5, 5], 'to': [11, 11, 11],
                'faces': {d: {'texture': '#core', 'uv': [5, 5, 11, 11]}
                          for d in ['north', 'east', 'south', 'west', 'up', 'down']}}
        arm = {'from': [5, 5, 0], 'to': [11, 11, 5], 'faces': {
            d: {'texture': '#side', 'uv': [5, 0, 11, 5], 'rotation': rotation}
            for d, rotation in [('west', 270), ('east', 90), ('up', 0), ('down', 180)]}}
        arm['faces']['north'] = {'texture': '#core', 'uv': [5, 5, 11, 11]}
        # The outer jacket has transparent windows for the original cable renderer.
        # Carry the same tier colour in a recessed conductor behind those windows.
        wire = {'from': [5.25, 5.25, 0], 'to': [10.75, 10.75, 5],
                'faces': {face: {'texture': '#core', 'uv': [3.5, 3.5, 5, 5]}
                          for face in ('west', 'east', 'up', 'down')}}
        wire['faces']['south'] = {'texture': '#core', 'uv': [5.25, 5.25, 10.75, 10.75]}
        for name, elements in [('core', [core]), ('arm', [arm, wire])]:
            self.put(ASSETS / f'models/block/{cable}_{name}.json', {'textures': textures, 'elements': elements})
        parts = [{'apply': {'model': 'jugcraft:block/' + cable + '_core'}}]
        for d, x, y in [('north', 0, 0), ('east', 0, 90), ('south', 0, 180), ('west', 0, 270),
                        ('up', 270, 0), ('down', 90, 0)]:
            parts.append({'when': {d: 'true'}, 'apply': {'model': 'jugcraft:block/' + cable + '_arm', 'x': x, 'y': y}})
        self.put(ASSETS / f'blockstates/{cable}.json', {'multipart': parts})
        self.item(cable, {'parent': 'minecraft:block/block', 'textures': textures, 'elements': [
            dict(wire, to=[10.75, 10.75, 16]),
            dict(arm, to=[11, 11, 16], faces={**{d: dict(f, uv=[5, 0, 11, 16]) for d, f in arm['faces'].items()},
                                             'north': arm['faces']['north'], 'south': arm['faces']['north']})]})

    def transmitter(self, name, tier, kind):
        # Rebuild the large and small connector bounds from the supplied OBJ
        # groups. The opaque sides work in a baked model without a live contents pass.
        heat_line = kind == 'thermodynamic_conductor'
        small = heat_line or kind == 'pressurized_tube'
        size = 'small' if small else 'large'
        root = self.art['mekanism'] / 'models/block'
        model = f'{kind}/{tier}' if tier else kind
        texture = json.loads(self.read(root / f'transmitter/{size}/{model}.json'))['textures']
        shell = self.read(root / f'transmitter_{size}.obj.mek').decode()
        def extent(group):
            part = shell.split('o north' + group + '\n', 1)[1].split('\no ', 1)[0]
            return sorted(set(round(float(v) * 16, 3) for line in part.splitlines() if line.startswith('v ')
                              for v in line.split()[1:]))
        edge = extent('NORMAL')[1]
        collar = min(v for v in extent('PULL') if edge - 1 <= v < edge)
        textures = {'particle': '#core', 'core': self.texture(texture['center_opaque']),
                    'side': self.texture(texture['side_opaque'])}
        full = [0, 0, 16, 16]
        face = {'texture': '#core', 'uv': full}
        def arm(lo, z1, z2, uv, caps):
            faces = {d: {'texture': '#side', 'uv': uv, 'rotation': rotation}
                     for d, rotation in [('west', 270), ('east', 90), ('up', 0), ('down', 180)]}
            faces.update({d: face for d in caps})
            return {'from': [lo, lo, z1], 'to': [16-lo, 16-lo, z2], 'faces': faces}

        core = {'from': [edge]*3, 'to': [16-edge]*3,
                'faces': {d: face for d in ['north', 'east', 'south', 'west', 'up', 'down']}}
        start = 1.333 if small else 4
        normal = arm(edge, 0, edge + .125, [0, start, 16, 16-start], ['north', 'south'])
        pull = arm(collar, .2, 2.3, [0, 0, 16, 4], ['north', 'south'])
        for suffix, elements in [('core', [core]), ('arm', [normal]), ('pull', [pull])]:
            if suffix != 'pull' or not heat_line:
                self.put(ASSETS / f'models/block/{name}_{suffix}.json', {'textures': textures, 'elements': elements})
        parts = [{'apply': {'model': 'jugcraft:block/' + name + '_core'}}]
        for index, (direction, x, y) in enumerate([('down', 90, 0), ('up', 270, 0), ('north', 0, 0),
                                                  ('south', 0, 180), ('west', 0, 270), ('east', 0, 90)], 1):
            for suffix, when in [('arm', {direction: 'true'}), ('pull', {direction: 'true', 'pull': str(index)})]:
                if suffix != 'pull' or not heat_line:
                    parts.append({'when': when, 'apply': {'model': 'jugcraft:block/' + name + '_' + suffix, 'x': x, 'y': y}})
        self.put(ASSETS / f'blockstates/{name}.json', {'multipart': parts})
        self.item(name, {'parent': 'minecraft:block/block', 'textures': textures,
                         'elements': [arm(edge, 0, 16, full, ['north', 'south'])]})

    def tanks(self, tier):
        from model_writer import separate_coplanar
        chemical = tier + '_chemical_tank'
        model = self.block_model('chemical_tank/' + tier)
        separate_coplanar(model['elements'])
        self.put(ASSETS / f'models/block/{chemical}.json', model)
        self.put(ASSETS / f'blockstates/{chemical}.json',
                 {'variants': {'': {'model': 'jugcraft:block/' + chemical}}})
        self.item(chemical, {'parent': 'jugcraft:block/' + chemical})

        fluid = tier + '_fluid_tank'
        variants = {}
        for active in (False, True):
            suffix = '_active' if active else ''
            model = self.block_model('fluid_tank' + suffix)
            model['parent'] = 'minecraft:block/block'
            parts = []
            # The source inverts two boxes to draw inside the tank. Represent each
            # inward wall with a single oriented plane and keep both port lights.
            for box in model['elements']:
                if box['name'] == 'tank_frame inverted':
                    for face, uv in box['faces'].items():
                        axis = {'north': 2, 'south': 2, 'east': 0, 'west': 0, 'up': 1, 'down': 1}[face]
                        if axis == 1 and 'east' not in box['faces']:
                            continue
                        lo = list(map(min, box['from'], box['to']))
                        hi = list(map(max, box['from'], box['to']))
                        lo[axis] = hi[axis] = lo[axis] if face in ('east', 'up', 'south') else hi[axis]
                        uv.pop('cullface', None)
                        parts.append({'name': 'inside', 'from': lo, 'to': hi, 'faces': {face: uv}})
                    continue
                if box['name'] == 'glass':
                    for face in box['faces'].values():
                        face['tintindex'] = 0
                    box['from'], box['to'] = [2.12, 2, 2.12], [13.88, 14, 13.88]
                parts.append(box)
            model['elements'] = parts
            separate_coplanar(parts)
            self.put(ASSETS / f'models/block/{fluid}{suffix}.json', model)
            variants['lit=' + str(active).lower()] = {'model': 'jugcraft:block/' + fluid + suffix}
        self.put(ASSETS / f'blockstates/{fluid}.json', {'variants': variants})
        self.put(ASSETS / f'models/item/{fluid}.json', {'parent': 'jugcraft:block/' + fluid})
        self.put(ASSETS / f'items/{fluid}.json', {'model': {
            'type': 'minecraft:model', 'model': 'jugcraft:item/' + fluid,
            'tints': [{'type': 'minecraft:constant', 'value': TANK_TINT[tier]}]}})

    def bin(self, tier):
        name = tier + '_bin'
        variants = {}
        for active in (False, True):
            model = self.block_model('bin/' + ('active/' if active else '') + tier)
            model['textures'] = {key: ref for key, ref in model['textures'].items() if not key.startswith('#')}
            # Keep luminous overlays clear of the casing at distance.
            for light in model['elements'][1:]:
                for point in (light['from'], light['to']):
                    for axis, coord in enumerate(point):
                        if coord == -.02 or coord == 16.02:
                            point[axis] = -.12 if coord < 0 else 16.12
            suffix = '_active' if active else ''
            self.put(ASSETS / f'models/block/{name}{suffix}.json', model)
            for angle, face in enumerate(('north', 'east', 'south', 'west')):
                variants[f'facing={face},lit={str(active).lower()}'] = {
                    'model': 'jugcraft:block/' + name + suffix, 'y': angle * 90}
        self.put(ASSETS / f'blockstates/{name}.json', {'variants': variants})
        self.item(name, {'parent': 'jugcraft:block/' + name})

    def cube(self, tier):
        # The original custom loader selects port layers per face. Bake the same
        # frame and sockets, rotating the gold output with the blockstate.
        from model_writer import separate_coplanar
        source = self.art['mekanism'] / 'models/block/energy_cube'
        parts = json.loads(self.read(source / 'base.json'))
        override = json.loads(self.read(source / (tier + '.json')))
        textures = {key: self.texture(value) for key, value in (parts['textures'] | override['textures']).items()}
        elements = parts['frame']
        for face in ('front', 'back', 'left', 'right', 'top', 'bottom'):
            port = parts[face + 'Port']
            light = next(iter(port[-1]['faces'].values()))
            if face == 'front':
                light['uv'] = [0, 0, 8, 8]
            port[-1]['light_emission'] = 10
            elements.extend(port)
            elements.extend(parts[face + 'LEDs'])
        for element in elements:
            light = element.pop('neoforge_data', {}).get('block_light', 0)
            for face in element['faces'].values():
                light = max(light, face.pop('neoforge_data', {}).get('block_light', 0))
            if light:
                element['light_emission'] = light
        separate_coplanar(elements)
        name = tier + '_energy_cube'
        model = 'jugcraft:block/' + name
        self.put(ASSETS / f'models/block/{name}.json',
                 {'parent': 'minecraft:block/block', 'textures': textures, 'elements': elements})
        rotations = {'north': (0, 0), 'east': (0, 90), 'south': (0, 180), 'west': (0, 270),
                     'up': (270, 0), 'down': (90, 0)}
        variants = {'facing=' + direction: {'model': model, 'x': x, 'y': y}
                    for direction, (x, y) in rotations.items()}
        self.put(ASSETS / f'blockstates/{name}.json', {'variants': variants})
        self.item(name, {'parent': model})

    def geology(self):
        from generate_material_data import ore_drop, self_drop
        for name in (*BLOCKS, *MACHINES, *CABLES, *CUBES, *BINS, *TANKS, *TRANSPORT, *RENEWABLES, *INDUCTION, *EVAPORATION, *BOILER, *TURBINE, *more.DOLLS, *SIGNALS, 'cardboard_box', *PERSONAL, *TELEPORTERS, *QIO, 'quantum_entangloporter'):
            loot = ore_drop(name, 'raw_osmium') if name.endswith('_ore') else self_drop(name)
            if name in ('seismic_vibrator', engineering.CONSTRUCTOR):
                pool = loot['pools'][0]
                pool['condition'] = {'type': 'minecraft:all_of', 'terms': [
                    pool['condition'], {'type': 'minecraft:match_block', 'blocks': 'jugcraft:' + name,
                                        'state': {'half': 'lower'}}]}
            if name == 'cardboard_box':
                loot['pools'][0]['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity',
                    'include': ['jugcraft:packed_block', 'minecraft:max_stack_size']}
            if name in ('fission_reactor_port', 'sps_port', 'fusion_reactor_controller', 'radioactive_waste_barrel'):
                component = {'fission_reactor_port': 'jugcraft:fission_plant', 'sps_port': 'jugcraft:sps_plant',
                             'fusion_reactor_controller': 'jugcraft:fusion_plant',
                             'radioactive_waste_barrel': 'jugcraft:stored_fluid'}[name]
                loot['pools'][0]['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity',
                    'include': [component, 'minecraft:max_stack_size']}
            if name in ('boiler_valve', 'turbine_valve'):
                loot['pools'][0]['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity',
                    'include': ['jugcraft:steam_plant', 'minecraft:max_stack_size']}
            if name == 'thermal_evaporation_controller':
                loot['pools'][0]['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity',
                    'include': ['jugcraft:evaporation_feed', 'jugcraft:evaporation_product']}
            if name == 'dynamic_valve':
                loot['pools'][0]['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity', 'include': ['jugcraft:stored_fluid', 'minecraft:max_stack_size']}
            if name in engineering.CLOCKS:
                pool = loot['pools'][0]
                if name == engineering.CLOCKS[-1]:
                    pool['condition'] = {'type': 'minecraft:all_of', 'terms': [
                        pool['condition'], {'type': 'minecraft:match_block', 'blocks': 'jugcraft:' + name,
                                            'state': {'part': '0'}}]}
                pool['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity',
                    'include': ['minecraft:container', 'jugcraft:overclock_settings', 'jugcraft:energy',
                                'minecraft:custom_name', 'minecraft:max_stack_size']}
            if name == refinery.PARTS[0]:
                loot['pools'][0]['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity',
                    'include': ['minecraft:container', 'jugcraft:refinery_settings', 'jugcraft:energy', 'minecraft:max_stack_size']}
            if name == engineering.CONSTRUCTOR:
                loot['pools'][0]['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity',
                    'include': ['minecraft:container', 'jugcraft:construction_plan', 'jugcraft:energy', 'minecraft:max_stack_size']}
            if name == engineering.UPGRADE_CONTROLLER:
                loot['pools'][0]['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity',
                    'include': ['minecraft:container', 'jugcraft:upgrade_controller', 'jugcraft:energy', 'minecraft:max_stack_size']}
            if name == CRAFTER:
                loot['pools'][0]['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity',
                    'include': ['minecraft:container', 'jugcraft:energy', 'minecraft:custom_name', 'minecraft:max_stack_size']}
            if name == engineering.DISTRIBUTOR:
                loot['pools'][0]['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity',
                    'include': ['minecraft:container', 'jugcraft:distribution', 'minecraft:max_stack_size']}
            if name in engineering.CHARGERS:
                loot['pools'][0]['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity',
                    'include': ['jugcraft:energy', 'jugcraft:charger_mode', 'minecraft:custom_name']}
            if name in engineering.PUMPS or name == 'juganism_electric_pump':
                pool = loot['pools'][0]
                components = ['minecraft:container', 'minecraft:custom_name', 'jugcraft:energy']
                if name in engineering.PUMPS:
                    pool['condition'] = {'type': 'minecraft:all_of', 'terms': [
                        pool['condition'], {'type': 'minecraft:match_block', 'blocks': 'jugcraft:' + name,
                                            'state': {'part': '0'}}]}
                    components += ['jugcraft:pump_stock', 'jugcraft:pump_settings']
                else:
                    components.append('jugcraft:stored_fluid')
                pool['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity', 'include': components}
            if name in engineering.PETROGENIC:
                pool = loot['pools'][0]
                if name == engineering.PETROGENIC[1]:
                    pool['condition'] = {'type': 'minecraft:all_of', 'terms': [
                        pool['condition'], {'type': 'minecraft:match_block', 'blocks': 'jugcraft:' + name,
                                            'state': {'part': '0'}}]}
                pool['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity',
                    'include': ['minecraft:container', 'minecraft:custom_name', 'jugcraft:petrogenic_settings', 'jugcraft:energy']}
            if name in engineering.FORGES:
                loot['pools'][0]['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity',
                    'include': ['minecraft:container', 'minecraft:custom_name', 'jugcraft:forge_settings', 'jugcraft:energy']}
            if name in PERSONAL:
                loot['pools'][0]['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity',
                    'include': ['minecraft:container', 'minecraft:custom_name', 'jugcraft:personal_owner']}
            if name in more.LARGE:
                pool = loot['pools'][0]
                pool['condition'] = {'type': 'minecraft:all_of', 'terms': [
                    pool['condition'], {'type': 'minecraft:match_block', 'blocks': 'jugcraft:' + name,
                                        'state': {'part': '0'}}]}
                if name in more.GENERATOR_BLOCKS:
                    contents = 'jugcraft:solar_heat' if name == more.SOLAR else 'jugcraft:stored_fluid'
                    pool['entries'][0]['modifier'] = {
                        'type': 'minecraft:copy_components', 'source': 'block_entity',
                        'include': ['jugcraft:energy', contents, 'minecraft:custom_name']}
            if name in more.WIRELESS:
                pool = loot['pools'][0]
                pool['condition'] = {'type': 'minecraft:all_of', 'terms': [
                    pool['condition'], {'type': 'minecraft:match_block', 'blocks': 'jugcraft:' + name,
                                        'state': {'part': '0'}}]}
                pool['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity',
                    'include': ['jugcraft:energy', 'minecraft:custom_name'] +
                               (['jugcraft:stored_fluid', 'jugcraft:transmission_gas', 'jugcraft:transmission_heat',
                                 'jugcraft:transmission_rates'] if name == more.TRANSMITTER else ['jugcraft:charger_mode'])}
            if name in more.TANKS:
                pool = loot['pools'][0]
                pool['condition'] = {'type': 'minecraft:all_of', 'terms': [
                    pool['condition'], {'type': 'minecraft:match_block', 'blocks': 'jugcraft:' + name,
                                        'state': {'part': '0'}}]}
            if name in CUBES + CELLS + LASERS or name == builder.NAME or name in BINS or name in TANKS:
                component = 'bin_contents' if name in BINS else 'stored_fluid' if name in TANKS else 'energy'
                loot['pools'][0]['entries'][0]['modifier'] = {
                    'type': 'minecraft:copy_components', 'source': 'block_entity', 'include': ['jugcraft:' + component]}
            self.put(DATA / f'loot_table/blocks/{name}.json', loot)
        # Supplied OreType defaults. Translate the dynamic heights to vanilla anchors.
        world = self.core / 'data/mekanism/worldgen'
        for band, (count, size, shape, lo, hi) in OSMIUM_VEINS.items():
            name = 'ore_osmium_' + band
            config = json.loads(self.read(world / f'configured_feature/{name}.json'))['config']
            for target in config['targets']:
                target['state'] = target['state']['Name'].replace('mekanism:', 'jugcraft:')
            self.put(DATA / f'worldgen/feature/{name}.json', {
                'type': 'minecraft:ore', 'size': size, 'discard_chance_on_air_exposure': 0.0, 'targets': config['targets']})
            placement = json.loads(self.read(world / f'placed_feature/{name}.json'))['placement'][1:]
            placement[0]['count'] = count
            height = {'type': 'minecraft:' + shape, 'min_inclusive': lo, 'max_inclusive': hi}
            if band == 'upper':
                height['plateau'] = 8
            placement[2]['height'] = height
            self.put(DATA / f'worldgen/placed_feature/{name}.json', {'feature': 'jugcraft:' + name, 'placement': placement})

    def recipes(self):
        from generate_material_data import condition
        remap = {source: name for name, source in {**ITEMS, **BLOCKS}.items()}
        remap.update({key.removeprefix('juganism_'): key for key in GENERATORS})
        remap['configurator'] = 'configurator'
        remap['hydrogen_bucket'] = 'liquid_hydrogen_bucket'
        remap['chemical_dissolution_chamber'] = SLURRY_MACHINES[0]
        remap['electric_pump'] = 'juganism_electric_pump'
        remap.update(hdpe_pellet='hdpe_pellets', dust_sulfur='sulfur_dust', ethene='ethylene')
        remap['chemical_oxidizer'] = 'juganism_chemical_oxidizer'
        remap.update(block_salt='salt_block', fluorite_gem='fluorite')
        remap.update(dust_silver='silver_dust', ingot_silver='silver_ingot', nugget_silver='silver_nugget',
                     block_silver='silver_block', block_raw_silver='raw_silver_block')
        remap.update(ingot_uranium='uranium_ingot', control_rod_assembly='fission_control_rod_assembly')
        remap.update(ingot_bronze='bronze_ingot', dust_bronze='bronze_blend')
        remap['chemical_infuser'] = 'juganism_chemical_infuser'
        remap['electrolytic_separator'] = 'juganism_electrolytic_separator'
        remap.update({'ingot_steel': 'steel_ingot', 'basic_control_circuit': 'basic_circuit',
                      'advanced_control_circuit': 'advanced_circuit', 'crusher': 'juganism_crusher'})
        remap.update({'dust_' + metal: metal + '_dust' for metal in ['iron', 'gold', 'copper', 'lead', 'tin', 'uranium']})

        def item(value):
            if value.startswith('minecraft:'):
                return value
            matched = compat.item(value)
            if matched is not None:
                return matched
            family, name = value.split(':')
            assert family in ('mekanism', 'mekanismgenerators', 'mekanismengineering', 'mekmm', 'mekaweapons')
            return 'jugcraft:' + remap.get(name, name)

        def ingredient(node):
            if isinstance(node, list):
                return [ingredient(value) for value in node]
            if 'children' in node:
                return [ingredient(entry) for entry in node['children']]
            if 'item' in node:
                return item(node['item'])
            tag = node['tag']
            vanilla = {'c:glass_panes': 'glass_pane', 'c:ingots/iron': 'iron_ingot', 'c:ingots/gold': 'gold_ingot',
                       'c:ingots/copper': 'copper_ingot', 'c:dusts/redstone': 'redstone', 'c:dusts/glowstone': 'glowstone_dust',
                       'mekanism:alloys/basic': 'redstone', 'c:glass_blocks/cheap': 'glass', 'c:gems/diamond': 'diamond',
                       'c:rods/wooden': 'stick', 'c:bookshelves': 'bookshelf', 'c:gems/lapis': 'lapis_lazuli',
                       'c:cobblestones/normal': 'cobblestone', 'c:cobblestones/deepslate': 'cobbled_deepslate',
                       'c:gems/emerald': 'emerald', 'c:gems/quartz': 'quartz', 'c:ingots/netherite': 'netherite_ingot',
                       'c:buckets/water': 'water_bucket', 'c:buckets/lava': 'lava_bucket', 'c:obsidians/normal': 'obsidian', 'c:ender_pearls': 'ender_pearl'}
            # The supplied pack targets a different tag set. Keep the concrete
            # crop equivalents where the Fabric runtime lacks those exact names.
            crops = {'foods/berry': ['sweet_berries', 'glow_berries'], 'storage_blocks/dried_kelp': ['dried_kelp_block'],
                     'storage_blocks/wheat': ['hay_block'], 'mushrooms': ['red_mushroom', 'brown_mushroom'],
                     'seeds': ['wheat_seeds', 'beetroot_seeds', 'melon_seeds', 'pumpkin_seeds', 'torchflower_seeds']}
            vanilla.update({'c:nether_stars': 'nether_star', 'c:rods/blaze': 'blaze_rod', 'c:rods/breeze': 'breeze_rod',
                            'c:strings': 'string', 'c:gravels': 'gravel', 'c:gunpowders': 'gunpowder', 'c:bricks/normal': 'brick',
                            'c:ores/netherite_scrap': 'ancient_debris', 'c:ores/quartz': 'nether_quartz_ore'})
            if tag.startswith('c:ores/') and tag.split('/')[-1] in ('coal', 'lapis', 'diamond', 'emerald', 'redstone'):
                ore = tag.split('/')[-1] + '_ore'
                return ['minecraft:' + ore, 'minecraft:deepslate_' + ore]
            if tag in ('c:sandstone/uncolored_blocks', 'c:sandstone/red_blocks'):
                stone = 'red_sandstone' if tag.endswith('/red_blocks') else 'sandstone'
                return ['minecraft:' + prefix + stone for prefix in ('', 'chiseled_', 'cut_', 'smooth_')]
            if tag in ('c:barrels/wooden', 'c:chests/wooden'):
                return 'minecraft:barrel' if tag.startswith('c:barrels') else 'minecraft:chest'
            if tag.startswith('mekanism:enriched/'):
                material = tag.split('/')[-1]
                return 'jugcraft:enriched_' + ('refined_obsidian' if material == 'obsidian' else material)
            if tag in ('c:storage_blocks/redstone', 'c:storage_blocks/coal'):
                return 'minecraft:' + tag.split('/')[-1] + '_block'
            if tag == 'c:gems/certus_quartz':
                return 'jugcraft:jimta_certus_quartz_crystal'
            if tag == 'c:silicon':
                return 'jugcraft:silicon'
            if tag == 'c:sands':
                return '#minecraft:sand'
            if tag == 'mekanism:muffling_center':
                path = self.core / 'data/mekanism/tags/item/muffling_center.json'
                choices = json.loads(self.read(path))['values']
                ids = {'#c:bricks': 'minecraft:brick', '#c:ingots/tin': 'jugcraft:tin_ingot',
                       '#c:ingots/osmium': 'jugcraft:osmium_ingot', '#c:ingots/lead': 'jugcraft:lead_ingot'}
                return [ids[value] if value in ids else ingredient({'tag': value.removeprefix('#')}) for value in choices]
            if tag == 'mekanism:personal_storage':
                return ['jugcraft:' + name for name in PERSONAL]
            if tag == 'c:fences/wooden':
                return '#minecraft:wooden_fences'
            if tag.startswith('c:dyes/'):
                return 'minecraft:' + tag.split('/')[-1] + '_dye'
            if tag == 'c:gems/fluorite':
                return 'jugcraft:fluorite'
            if tag == 'mekanism:stone_crafting_materials':
                return '#minecraft:stone_crafting_materials'
            if tag.startswith('c:crops/'):
                crop = tag.split('/')[-1]
                return 'minecraft:' + ('cocoa_beans' if crop == 'cocoa_bean' else crop)
            if tag.removeprefix('c:') in crops:
                return ['minecraft:' + k for k in crops[tag.removeprefix('c:')]]
            if tag == 'minecraft:tall_flowers':
                return ['minecraft:' + k for k in ('lilac', 'rose_bush', 'sunflower', 'peony', 'pitcher_plant')]
            if tag in ('c:dusts/iron', 'c:dusts/gold', 'c:dusts/tin'):
                return 'jugcraft:' + tag.split('/')[-1] + '_dust'
            if tag in vanilla:
                return 'minecraft:' + vanilla[tag]
            if tag == 'c:alloys/ultimate':
                return 'jugcraft:atomic_alloy'
            if tag == 'c:storage_blocks/redstone':
                return 'minecraft:redstone_block'
            if tag in ('c:alloys/advanced', 'c:alloys/elite'):
                return 'jugcraft:infused_alloy' if tag.endswith('/advanced') else 'jugcraft:reinforced_alloy'
            if tag == 'c:storage_blocks/diamond':
                return 'minecraft:diamond_block'
            if tag.startswith('mekanism:alloys/'):
                return 'jugcraft:' + tag.split('/')[1] + '_alloy'
            if tag.startswith('c:') and tag.split('/')[-1] in ('iron', 'gold', 'copper', 'raw_iron', 'raw_gold', 'raw_copper'):
                family, metal = tag.split('/')
                if family == 'c:ores':
                    return ['minecraft:' + metal + '_ore', 'minecraft:deepslate_' + metal + '_ore']
                if family == 'c:storage_blocks':
                    return 'minecraft:' + metal + '_block'
                if family == 'c:raw_materials':
                    return 'minecraft:raw_' + metal
            assert tag.startswith(('c:', 'minecraft:')), tag
            return '#' + tag

        engineering.forges(self, RES, item, ingredient, condition('machines'))
        engineering.petrogenic(self, RES, ingredient, condition)
        engineering.pumps(self, RES, ingredient, condition)
        engineering.chargers(self, RES, ingredient, condition)
        engineering.network(self, RES, ingredient, condition)
        engineering.radioactive(self, RES, ingredient, condition)
        engineering.miner(self, RES, ingredient, condition)
        engineering.distributor(self, RES, ingredient, condition)
        engineering.upgrade_controller(self, RES, ingredient, condition)
        engineering.constructor(self, RES, ingredient, condition)
        builder.recipe(self, DATA, ingredient, condition)
        engineering.clocks(self, RES, ingredient, condition)
        refinery.blocks(self, RES, ingredient, condition)
        engineering.teleporter(self, RES, ingredient, condition)
        engineering.guide(self, RES, ingredient, condition)
        craft = json.loads(self.read(self.crafter / 'data/qioautocrafter/recipes/qioautocrafter.json'))
        assert craft['type'] == 'minecraft:crafting_shaped' and 'conditions' not in craft
        assert craft['result'] == {'item': 'qioautocrafter:qioautocrafter', 'count': 1}
        self.put(DATA / f'recipe/juganism/{CRAFTER}.json', {
            'fabric:load_conditions': condition('machines'), 'category': craft['category'],
            'type': 'jugcraft:empty_parts', 'pattern': craft['pattern'],
            'key': {k: ingredient(v) for k, v in craft['key'].items()},
            'result': {'id': 'jugcraft:' + CRAFTER, 'count': 1}})

        def convert(name, feature='machines'):
            generator = name.startswith(('generator/', 'turbine/', 'fission_reactor/', 'reactor/')) or name in (
                'laser_focus_matrix', 'hohlraum',
                'solar_panel', 'electromagnetic_coil', 'rotational_complex', 'saturating_condenser',
                'module_solar_recharging_unit', 'module_geothermal_generator_unit')
            source = (self.gen / 'data/mekanismgenerators/recipe' if generator else self.core / 'data/mekanism/recipe')
            if name.startswith('processing/silver/'):
                source = self.mm / 'data/mekmm/recipe'
            recipe = json.loads(self.read(source / (name + '.json')))
            kind = recipe['type']
            result = recipe.get('result') or recipe.get('output') or recipe['main_output']
            result['id'] = item(result['id'])
            conditions = condition('machines') + ([] if feature == 'machines' else condition(feature))
            # Factory frames are ordinary empty block items. In-place installers carry live state.
            if kind == 'mekanism:mek_data':
                assert name in juganism_gear.PIECES or name.startswith(('atomic_disassembler', 'electric_bow', 'flamethrower', 'laser', 'isotopic_centrifuge', 'digital_miner', 'robit', 'seismic_reader', 'portable_teleporter', 'qio_drive_', 'network_reader', 'fluidic_plenisher', 'factory/', 'energy_cube/', 'induction/cell/', 'bin/', 'generator/wind', 'purification_chamber',
                                        'chemical_injection_chamber', 'fluid_tank/', 'chemical_tank/',
                                        'chemical_infuser', 'rotary_condensentrator', 'chargepad',
                                        'chemical_dissolution_chamber', 'chemical_washer', 'chemical_oxidizer',
                                        'resistive_heater', 'pressurized_reaction_chamber'))
                kind = recipe['type'] = 'minecraft:crafting_shaped'
            if kind.startswith('minecraft:'):
                if 'key' in recipe:
                    recipe['key'] = {k: ingredient(v) for k, v in recipe['key'].items()}
                for field in ['ingredient', 'ingredients']:
                    if field in recipe:
                        recipe[field] = ingredient(recipe[field])
            else:
                src = recipe
                raw = src.get('item_input') or src.get('input') or src['main_input']
                proc = kind.split(':')[1]
                if proc in ('crushing', 'sawing'):
                    proc = 'juganism_' + proc
                recipe = {'type': 'jugcraft:' + proc, 'ingredient': ingredient(raw), 'result': result, 'time': 200}
                if proc == 'combining':
                    extra = src['extra_input']
                    recipe['extra_input'] = {'ingredient': ingredient(extra), 'count': extra['count']}
                if 'secondary_output' in src:
                    assert proc == 'juganism_sawing' and 0 < src['secondary_chance'] <= 1
                    by = src['secondary_output']
                    recipe['secondary'] = {'result': {'id': item(by['id']), 'count': by['count']},
                                           'chance': src['secondary_chance']}
                if raw['count'] != 1:
                    recipe['input_count'] = raw['count']
                if proc in ('purifying', 'compressing', 'injecting'):
                    charge = src['chemical_input']
                    chemical = charge.get('chemical') or charge['tag']
                    material = chemical.removeprefix('mekanism:')
                    allowed = {'purifying': ('oxygen',), 'compressing': ('osmium',),
                               'injecting': ('hydrogen_chloride', 'oxygen', 'water_vapor')}
                    assert src['per_tick_usage'] and chemical.startswith('mekanism:') and material in allowed[proc]
                    recipe.update(infusion=material, units=recipe['time'] * charge['amount'])
                if proc == 'metallurgic_infusing':
                    assert not src['per_tick_usage']
                    charge = src['chemical_input']
                    recipe.update(infusion=charge['tag'].split(':')[1], units=charge['amount'])
                self.jobs.append(dict(recipe, id='jugcraft:juganism/' + name))
            if name in ('chemical_infuser', 'rotary_condensentrator', 'chargepad', 'generator/solar',
                                        'chemical_dissolution_chamber', 'chemical_washer', 'chemical_oxidizer',
                                        'pressurized_reaction_chamber'):
                recipe['type'] = 'jugcraft:empty_parts'
            if name.startswith(('fluid_tank/', 'chemical_tank/')) and not name.endswith('/basic'):
                recipe['type'] = 'jugcraft:tank_upgrade'
            if name.startswith('bin/') and name != 'bin/basic':
                recipe['type'] = 'jugcraft:bin_upgrade'
            if name in ('reactor/controller', 'supercharged_coil', 'qio_drive_supermassive', 'digital_miner', 'fission_reactor/fuel_assembly', 'isotopic_centrifuge', 'qio_drive_hyper_dense', 'qio_drive_time_dilating', 'qio_drive_array', 'induction/casing', 'resistive_heater', 'network_reader', 'electromagnetic_coil') or name.startswith('induction/provider/'):
                recipe['type'] = 'jugcraft:empty_parts'
            if name.startswith(('energy_cube/', 'induction/cell/')) or name in (*LASERS, 'generator/wind', 'portable_teleporter', 'seismic_reader', 'robit', 'atomic_disassembler'):
                recipe['type'] = 'jugcraft:energy_cube'
            if name == 'hdpe_elytra':
                recipe['type'] = 'jugcraft:wing_upgrade'
            # Retain existing recipe IDs for the Scuba set and Free Runners.
            folder = 'recipe' if name in juganism_gear.BASE else 'recipe/juganism'
            if name.startswith('reactor/') or name == 'laser_focus_matrix':
                conditions += condition('lithium')
            if name in juganism_meka.SUIT.values() or name in (
                    'meka_tool', 'module_locomotive_boosting_unit', 'module_hydraulic_propulsion_unit',
                    'module_soul_surfer_unit', 'module_nutritional_injection_unit',
                    'module_jetpack_unit', 'module_elytra_unit', 'module_inhalation_purification_unit'):
                recipe['type'] = 'jugcraft:meka_equipment'
            if name in juganism_meka.MODULES:
                if name in ('module_energy_unit', 'module_solar_recharging_unit', 'module_geothermal_generator_unit',
                            'module_color_modulation_unit', 'module_laser_dissipation_unit'):
                    recipe['type'] = 'jugcraft:empty_parts'
                if feature != 'tin':
                    conditions += condition('tin')
                if name in ('module_geiger_unit', 'module_dosimeter_unit', 'module_radiation_shielding_unit',
                            'module_inhalation_purification_unit'):
                    conditions += condition('lead')
            if name in ('electric_bow', 'flamethrower') or (name in juganism_gear.PIECES and name != 'scuba_mask'):
                recipe['type'] = 'jugcraft:workshop_gear'
            # Dry dust splits into nine small piles. Water distinguishes the dye recipe.
            if name == 'sulfur_dye':
                recipe['ingredients'].append('minecraft:water_bucket')
            self.put(DATA / folder / f'{name}.json', {'fabric:load_conditions': conditions, **recipe})

        for part in BOILER:
            convert(part)
        for part in ('casing', 'valve', 'rotor', 'vent', 'blade'):
            convert('turbine/' + part)
        convert('rotational_complex')
        convert('electromagnetic_coil')
        convert('saturating_condenser', 'tin')
        convert('configurator')
        convert('crafting_formula')
        convert('electric_bow')
        convert('flamethrower', 'tin')
        for tool in TOOLS:
            convert(tool)
        convert('formulaic_assemblicator')
        convert('logistical_sorter')
        for line in SPECIAL_TRANSPORT:
            convert('transmitter/' + line)
        for name in ('dye_base', 'pigment_extractor', 'painting_machine', 'pigment_mixer'):
            convert(name)
        convert('pressurized_reaction_chamber')
        convert('enriching/hdpe_sheet')
        convert('hdpe_rod')
        convert('hdpe_stick')
        convert('hdpe_elytra')
        for part in juganism_gear.PIECES:
            convert(part, 'tin' if part.startswith('jetpack') or part.endswith('_armored') else 'machines')
        convert('seismic_vibrator', 'tin')
        convert('seismic_reader')
        convert('atomic_disassembler')
        convert('modification_station', 'uranium')
        # A single counter ID keeps the existing handheld model, audio and meter.
        for part in (*HAZMAT, 'dosimeter', 'geiger_counter'):
            convert(part, 'lead')
        for part in juganism_meka.ITEMS:
            convert(part, 'tin' if part == 'module_base' else 'uranium')
        convert('robit')
        convert('digital_miner')
        convert('processing/uranium/yellow_cake_uranium', 'uranium')
        convert('processing/uranium/reprocessing/from_plutonium', 'uranium')
        for part in ('controller', 'frame', 'port', 'glass', 'logic_adapter'):
            convert('reactor/' + part, 'uranium')
        convert('laser_focus_matrix', 'uranium')
        convert('hohlraum', 'uranium')
        convert('isotopic_centrifuge', 'lead')
        convert('radioactive_waste_barrel', 'lead')
        convert('dimensional_stabilizer')
        convert('security_desk')
        convert('oredictionificator')
        for emitter in LASERS:
            convert(emitter)
        convert('antiprotonic_nucleosynthesizer', 'uranium')
        for part in ('sps_casing', 'sps_port', 'supercharged_coil', 'qio_drive_supermassive'):
            convert(part, 'uranium')
        for part in ('casing', 'port', 'logic_adapter', 'fuel_assembly', 'control_rod_assembly'):
            convert('fission_reactor/' + part, 'lead')
        convert('solar_neutron_activator', 'tin')
        for part in ('portable_qio_dashboard', 'qio_drive_hyper_dense', 'qio_drive_time_dilating'):
            convert(part, 'uranium')
        for part in ('teleportation_core', *TELEPORTERS, 'portable_teleporter', 'quantum_entangloporter'):
            convert(part)
        for part in (*QIO, 'qio_drive_base'):
            convert(part, 'lead' if part in ('qio_importer', 'qio_exporter', 'qio_dashboard', 'qio_drive_base') else 'machines')
        for kind in ('speed', 'energy', 'chemical', 'stone_generator', 'anchor', 'muffling'):
            convert('upgrade/' + kind)
        convert('upgrade/filter', 'tin')
        for metal in ('osmium', 'gold'):
            convert(f'processing/{metal}/dust/from_ingot')
        for name in ('solar_panel', 'generator/solar', 'generator/advanced_solar', 'generator/wind'):
            convert(name)
        for name in ('bio_fuel', 'storage_blocks/bio_fuel', 'energy_tablet', 'electrolytic_core', 'generator/bio', 'generator/gas_burning'):
            convert(name)
        # Preserve Jugcraft's poisonous potato -> Grin Powder job.
        for path in sorted((self.core / 'data/mekanism/recipe/crushing/biofuel').glob('*.json')):
            if path.stem != 'crops':
                convert('crushing/biofuel/' + path.stem)
        convert('induction/casing')
        convert('induction/port')
        convert('resistive_heater', 'tin')
        convert('fuelwood_heater')
        for tier in CIRCUITS:
            convert('induction/cell/' + tier, 'lithium')
            convert('induction/provider/' + tier, 'lithium')
            convert('energy_cube/' + tier)
            convert('bin/' + tier)
            convert('fluid_tank/' + tier)
            convert('chemical_tank/' + tier)
            for kind in LINES:
                convert('transmitter/' + kind + '/' + tier)
            convert('transmitter/universal_cable/' + tier)
            convert('tier_installer/' + tier)
            for process in PROCESSES:
                convert('factory/' + tier + '/' + process)
        for path in ('generator/heat', 'metallurgic_infuser', 'enrichment_chamber', 'steel_casing', 'energized_smelter',
                     'crusher', 'processing/osmium/ingot/from_block',
                     'processing/osmium/ingot/from_nuggets', 'processing/osmium/nugget/from_ingot',
                     'processing/osmium/raw/from_raw_block', 'processing/osmium/raw_storage_blocks/from_raw',
                     'processing/osmium/storage_blocks/from_ingots', 'processing/iron/enriched',
                     'processing/iron/enriched_dust', 'processing/steel/enriched_iron_to_dust', 'processing/diamond/to_dust',
                     'crushing/obsidian_to_dust', 'processing/refined_obsidian/dust/from_obsidian_dust'):
            convert(path)
        # Existing uranium blasting recipes stay in place. The workshop smelter
        # also needs the CORE furnace routes for a complete seven-metal line.
        for src in ('raw', 'ore', 'dust'):
            convert(f'processing/uranium/ingot/from_{src}_smelting', 'uranium')
        for kind in ('smelting', 'blasting'):
            for src in ('raw', 'ore', 'dust'):
                convert(f'processing/osmium/ingot/from_{src}_{kind}')
            convert('processing/steel/ingot/from_dust_' + kind)
        for tier in CIRCUITS:
            convert('control_circuit/' + tier)
            if tier != 'basic':
                convert('control_circuit/infused_' + tier)
        for alloy in ('infused', 'reinforced', 'atomic'):
            convert('metallurgic_infusing/alloy/' + alloy)
        for fill in ('redstone', 'carbon', 'diamond', 'refined_obsidian'):
            convert('enriching/enriched/' + fill)
        convert('osmium_compressor')
        for form, units in [('ingot', 200), ('block', 1800)]:
            conversion = json.loads(self.read(self.core / f'data/mekanism/recipe/chemical_conversion/osmium_from_{form}.json'))
            assert conversion['output'] == {'amount': units, 'id': 'mekanism:osmium'}
        for metal in REFINED:
            convert(f'storage_blocks/{metal}')
            convert(f'nuggets/{metal}')
            for source in ('dust', 'block', 'nuggets'):
                convert(f'processing/{metal}/ingot/from_{source}')
        convert('processing/refined_obsidian/dust/from_ingot')
        convert('processing/refined_glowstone/ingot_to_dust')
        convert('chemical_injection_chamber')
        salt = json.loads(self.read(self.core / 'data/mekanism/recipe/chemical_conversion/salt_to_hydrogen_chloride.json'))
        assert salt['input'] == {'count': 1, 'tag': 'c:dusts/salt'}
        assert salt['output'] == {'amount': 2, 'id': 'mekanism:hydrogen_chloride'}
        convert('purification_chamber')
        convert('electrolytic_separator')
        for fluid, (volume, left, left_mb, right) in SEPARATION.items():
            module, namespace = (self.gen, 'mekanismgenerators') if fluid == 'heavy_water' else (self.core, 'mekanism')
            row = json.loads(self.read(module / f'data/{namespace}/recipe/separator/{fluid}.json'))
            assert row.get('energy_multiplier', 1) == (2 if fluid == 'heavy_water' else 1)
            assert row['input']['amount'] == volume
            assert row['left_chemical_output'] == {'amount': left_mb, 'id': namespace + ':' + left}
            assert row['right_chemical_output'] == {'amount': 1, 'id': 'mekanism:' + right}
        oxygen = json.loads(self.read(self.core / 'data/mekanism/recipe/chemical_conversion/flint_to_oxygen.json'))
        assert oxygen['input'] == {'count': 1, 'item': 'minecraft:flint'} and oxygen['output']['amount'] == 10
        for metal in ORE_METALS:
            feature = metal if metal in ('tin', 'lead', 'uranium', 'silver') else 'machines'
            convert(f'processing/{metal}/shard/from_crystal', feature)
            convert(f'processing/{metal}/clump/from_shard', feature)
            convert(f'processing/{metal}/dirty_dust/from_clump', feature)
            convert(f'processing/{metal}/dust/from_dirty_dust', feature)
            for src in ('ore', 'raw_ore', 'raw_block'):
                convert(f'processing/{metal}/dust/from_{src}', feature)
                convert(f'processing/{metal}/clump/from_{src}', feature)
                convert(f'processing/{metal}/shard/from_{src}', feature)
        convert('chemical_infuser')
        convert('rotary_condensentrator')
        convert('chargepad')
        convert('electric_pump')
        convert('nutritional_liquifier')
        convert('canteen', 'tin')
        convert('fluidic_plenisher', 'tin')
        convert('industrial_alarm', 'lead')
        convert('paper')
        clearable = json.loads(self.read(self.core / 'data/mekanism/tags/data_component_type/config/clearable.json'))
        assert {'mekanism:formula', 'mekanism:configuration_data'} <= set(clearable['values'])
        for name in ('bin_insert', 'bin_extract', 'clear_configuration'):
            source = json.loads(self.read(self.core / f'data/mekanism/recipe/{name}.json'))
            assert source['type'] == 'mekanism:' + name
            self.put(DATA / f'recipe/juganism/{name}.json',
                     {'fabric:load_conditions': condition('machines'), 'type': 'jugcraft:' + name})
        convert('rails')
        convert('sulfur_dye', 'sulfur')
        convert('chemical_dissolution_chamber')
        convert('cardboard_box')
        for name in PERSONAL + DYNAMIC:
            convert(name)
        convert('chemical_washer')
        convert('chemical_crystallizer', 'fluorite')
        convert('chemical_oxidizer')
        for part in ('block', 'valve', 'controller'):
            convert('thermal_evaporation/' + part)
        for part in ('storage_blocks/charcoal', 'charcoal', 'crushing/charcoal_dust', 'enriching/charcoal',
                     'enriching/charcoal_dust', 'enriching/enriched/gold'):
            convert(part)
        for part in ('enriching/enriched/tin', 'processing/bronze/ingot/from_infusing',
                     'processing/bronze/dust/from_infusing'):
            convert(part, 'tin')
        root = self.core / 'data/mekanism/recipe'
        for path in sorted((root / 'metallurgic_infusing').rglob('*.json')):
            if path.parent.name != 'alloy':
                convert(path.relative_to(root).with_suffix('').as_posix())
        slurry = self.slurry_jobs(ingredient, item)
        convert('combiner')
        convert('precision_sawmill')
        root = self.core / 'data/mekanism/recipe'
        for family in ('combining', 'sawing'):
            for path in sorted((root / family).rglob('*.json')):
                convert(path.relative_to(root).with_suffix('').as_posix())
        for material in (*ORE_METALS, *COMBINER_DUSTS, 'diamond', 'redstone'):
            feature = material if material in ('tin', 'lead', 'uranium', 'fluorite', 'silver') else 'machines'
            if material in COMBINER_DUSTS:
                dust = 'ingot_to_dust' if material == 'netherite' else 'to_dust'
                convert(f'processing/{material}/{dust}', feature)
            if material == 'netherite':
                forms = ('dust_to_ancient_debris',)
            elif material == 'quartz':
                forms = ('to_ore',)
            elif material in ORE_METALS:
                forms = ('ore/from_raw', 'ore/deepslate_from_raw')
                if material == 'gold':
                    forms += ('ore/nether_from_raw',)
            else:
                forms = ('to_ore', 'to_deepslate_ore')
            for form in forms:
                convert(f'processing/{material}/{form}', feature)
        for path in sorted((root / 'injecting').rglob('*.json')):
            convert(path.relative_to(root).with_suffix('').as_posix(),
                    'sulfur' if path.stem == 'gunpowder_to_sulfur' else 'machines')
        # Common building, dye and recycling jobs. Preserve the rare Grin Powder
        # input above. Jugcraft's packed salt is a nine-piece block with a direct
        # reverse craft, so don't also offer CORE's lossy four-piece return.
        for family in ('crushing', 'enriching'):
            for path in sorted((root / family).rglob('*.json')):
                name = path.relative_to(root).with_suffix('').as_posix()
                if path.relative_to(self.source).as_posix() in self.inputs or name in ('crushing/biofuel/crops', 'enriching/salt'):
                    continue
                convert(name, 'sulfur' if name.endswith('/sulfur_to_gunpowder') else 'machines')
        for metal in ('iron', 'copper', 'bronze', 'lead', 'tin', 'uranium', 'silver'):
            feature = 'tin' if metal == 'bronze' else metal if metal in ('tin', 'lead', 'uranium', 'silver') else 'machines'
            convert(f'processing/{metal}/dust/from_ingot', feature)
        convert('processing/steel/ingot_to_dust')
        for material in ('diamond', *COMBINER_DUSTS, 'redstone'):
            if material == 'netherite':
                for key in ('ancient_debris_to_dirty_scrap', 'ancient_debris_to_scrap', 'dirty_scrap_to_scrap',
                            'scrap_to_dust', 'ingot_from_dust_smelting', 'ingot_from_dust_blasting'):
                    convert('processing/netherite/' + key)
            else:
                for form in (('from_ore',) if material == 'redstone' else ('from_ore', 'from_dust')):
                    convert(f'processing/{material}/{form}', 'fluorite' if material == 'fluorite' else 'machines')
        ore_lines = refinery.lines(self.jobs, slurry)
        self.put(RES / 'jugcraft/juganism_refinery.json', ore_lines)
        # Keep mining scans on the registry's tag lookup. No per-block stack allocations.
        ore_tag = []
        for row in ore_lines:
            names = row['ingredient']
            for name in names if isinstance(names, list) else [names]:
                if name.startswith('#c:ores/') or name.endswith('_ore'):
                    ore_tag.append({'id': name, 'required': False} if name.startswith('#') else name)
        self.put(DATA / 'tags/item/refinery_ores.json', {'values': ore_tag})
        more.silver_routes(self, DATA, item)
        compat.core(self, convert)
        more.recipes(self, DATA, ingredient, condition('machines'))
        additions.recipes(self, DATA, condition('machines'))
        weapons.recipes(self, DATA, ingredient, condition)
        kit.recipes(self, DATA, condition)
        self.put(ASSETS / 'juganism/jobs.json', self.jobs)

    def slurry_jobs(self, ingredient, item):
        """Keep the dose for a whole job in mB. Changing speed never grants extra acid or slurry."""
        rows = []
        for metal in ORE_METALS:
            feature = metal if metal in ('tin', 'lead', 'uranium', 'silver') else 'machines'
            namespace, root = ('mekmm', self.mm) if metal == 'silver' else ('mekanism', self.core)
            base = root / f'data/{namespace}/recipe/processing/{metal}'
            dirty, clean = (f'jugcraft:{stage}_{metal}_slurry' for stage in ('dirty', 'clean'))
            for source in ('ore', 'raw_ore', 'raw_block'):
                recipe = json.loads(self.read(base / f'slurry/dirty/from_{source}.json'))
                assert recipe['type'] == 'mekanism:dissolution' and recipe['per_tick_usage']
                assert recipe['chemical_input']['chemical'] == 'mekanism:sulfuric_acid'
                assert recipe['output']['id'] == f'{namespace}:dirty_{metal}'
                raw = recipe['item_input']
                rows.append(dict(id=f'{metal}_{source}', step='dissolving', feature=feature, metal=metal,
                                 items=[[ingredient(raw), raw['count']]], results=[],
                                 fluids=[['jugcraft:sulfuric_acid_vapor', 200 * recipe['chemical_input']['amount']]],
                                 fluid_results=[[dirty, recipe['output']['amount']]], ticks=200, energy_per_tick=400))
            wash = json.loads(self.read(base / 'slurry/clean.json'))
            assert wash['chemical_input']['chemical'] == f'{namespace}:dirty_{metal}'
            assert wash['fluid_input']['tag'] == 'minecraft:water' and wash['output']['id'] == f'{namespace}:clean_{metal}'
            rows.append(dict(id=metal + '_wash', step='washing', feature=feature, metal=metal, items=[], results=[],
                             fluids=[[dirty, wash['chemical_input']['amount']], ['minecraft:water', wash['fluid_input']['amount']]],
                             fluid_results=[[clean, wash['output']['amount']]], ticks=1, energy_per_tick=200))
            crystal = json.loads(self.read(base / 'crystal/from_slurry.json'))
            assert crystal['input']['chemical'] == f'{namespace}:clean_{metal}'
            rows.append(dict(id=metal + '_crystal', step='crystallizing', feature=feature, metal=metal, items=[],
                             results=[[item(crystal['output']['id']), crystal['output']['count']]],
                             fluids=[[clean, crystal['input']['amount']]], fluid_results=[], ticks=200, energy_per_tick=400))
        for solid, vapor in [('lithium', 'lithium'), ('salt', 'brine')]:
            recipe = json.loads(self.read(self.core / f'data/mekanism/recipe/crystallizing/{solid}.json'))
            source, output = recipe['input'], recipe['output']
            assert recipe['type'] == 'mekanism:crystallizing' and source['chemical'] == 'mekanism:' + vapor
            result = item(output['id'])
            rows.append(dict(id=result.removeprefix('jugcraft:'), step='crystallizing', feature=solid,
                             metal=solid, items=[], results=[[result, output['count']]],
                             fluids=[['jugcraft:' + vapor + '_vapor', source['amount']]], fluid_results=[],
                             ticks=200, energy_per_tick=400))
        recycle = json.loads(self.read(self.core / 'data/mekanism/recipe/processing/uranium/reprocessing/to_fuel.json'))
        feed, fuel = recycle['input'], recycle['output']
        assert recycle['type'] == 'mekanism:oxidizing' and fuel['id'] == 'mekanism:fissile_fuel'
        assert feed['item'] == 'mekanism:reprocessed_fissile_fragment'
        rows.append(dict(id='reprocessed_fissile_fragment', step='oxidizing', feature='uranium', metal='uranium',
                         items=[[ingredient(feed), feed['count']]], results=[], fluids=[],
                         fluid_results=[[item(fuel['id']), fuel['amount']]], ticks=200, energy_per_tick=200))
        late = self.core / 'data/mekanism/recipe/processing/lategame'
        pellet = json.loads(self.read(late / 'antimatter_pellet/from_gas.json'))
        gas_recipe = json.loads(self.read(late / 'antimatter/from_pellet.json'))
        assert pellet['input']['chemical'] == gas_recipe['output']['id'] == 'mekanism:antimatter'
        assert pellet['input']['amount'] == gas_recipe['output']['amount']
        rows.append(dict(id='antimatter_pellet', step='crystallizing', feature='uranium', metal='antimatter', items=[],
                         results=[[item(pellet['output']['id']), pellet['output']['count']]],
                         fluids=[['jugcraft:antimatter', pellet['input']['amount']]], fluid_results=[],
                         ticks=200, energy_per_tick=400))
        rows.append(dict(id='antimatter', step='oxidizing', feature='uranium', metal='antimatter',
                         items=[[ingredient(gas_recipe['input']), gas_recipe['input']['count']]], results=[], fluids=[],
                         fluid_results=[['jugcraft:antimatter', gas_recipe['output']['amount']]], ticks=200, energy_per_tick=200))
        for path in sorted((self.core / 'data/mekanism/recipe/nucleosynthesizing').glob('*.json')):
            recipe = json.loads(self.read(path))
            assert recipe['type'] == 'mekanism:nucleosynthesizing' and not recipe['per_tick_usage']
            part, gas, product = (recipe[field] for field in ('item_input', 'chemical_input', 'output'))
            assert gas['chemical'] == 'mekanism:antimatter'
            rows.append(dict(id='synthesize_' + path.stem, step='nucleosynthesizing',
                             feature='tin' if part.get('tag') == 'c:ingots/tin' else 'uranium',
                             items=[[ingredient(part), part['count']]], results=[[item(product['id']), product['count']]],
                             fluids=[['jugcraft:antimatter', gas['amount']]], fluid_results=[],
                             ticks=recipe['duration'], energy_per_tick=100_000))
        root = self.core / 'data/mekanism/recipe/oxidizing'
        for path in sorted(root.rglob('*.json')):
            src = json.loads(self.read(path))
            assert src['type'] == 'mekanism:oxidizing'
            product = src['output']['id'].split(':')[-1]
            gas = {'sulfur_dioxide': 'sulfur_dioxide', 'brine': 'brine_vapor',
                   'lithium': 'lithium_vapor'}.get(product, 'infusion_' + product)
            feature = {'tin': 'tin', 'brine': 'salt', 'sulfur_dioxide': 'sulfur',
                       'lithium': 'lithium'}.get(product, 'machines')
            ref = ingredient(src['input'])
            if isinstance(ref, list):
                ref = [key for part in ref for key in (part if isinstance(part, list) else [part])]
            rows.append(dict(id=path.relative_to(root).with_suffix('').as_posix(), step='oxidizing',
                             feature=feature, items=[[ref, src['input']['count']]], results=[], fluids=[],
                             fluid_results=[['jugcraft:' + gas, src['output']['amount']]], ticks=200, energy_per_tick=200))
        root = self.core / 'data/mekanism/recipe/reaction'
        extra = root.parent / 'processing/lategame'
        for path in sorted(root.rglob('*.json')) + sorted(extra.glob('*/from_reaction.json')):
            src = json.loads(self.read(path))
            assert src['type'] == 'mekanism:reaction'
            feed, fluid, gas = (src[key + '_input'] for key in ('item', 'fluid', 'chemical'))
            liquid = {'minecraft:water': 'minecraft:water', 'c:ethene': 'jugcraft:liquid_ethene'}[fluid['tag']]
            result, outlet = src.get('item_output'), src.get('chemical_output')
            feature = 'sulfur' if result and result['id'] == 'mekanism:dust_sulfur' else 'machines'
            if path.is_relative_to(extra):
                feature = 'uranium'
            name = path.relative_to(extra if path.is_relative_to(extra) else root).with_suffix('').as_posix()
            rows.append(dict(id=name, step='reacting', feature=feature,
                             items=[[ingredient(feed), feed['count']]],
                             results=[[item(result['id']), result['count']]] if result else [],
                             fluids=[[item(gas['chemical']), gas['amount']], [liquid, fluid['amount']]],
                             fluid_results=[[item(outlet['id']), outlet['amount']]] if outlet else [],
                             ticks=src['duration'], energy_per_tick=5 + src.get('energy_required', 0)))
        processing = self.core / 'data/mekanism/recipe/processing'
        for name in ('hydrofluoric_acid', 'hydrofluoric_acid_from_block', 'uranium_oxide'):
            src = json.loads(self.read(processing / 'uranium' / (name + '.json')))
            dissolving = src['type'] == 'mekanism:dissolution'
            raw = src['item_input'] if dissolving else src['input']
            dose = src.get('chemical_input')
            output = src['output']
            rows.append(dict(id=name, step='dissolving' if dissolving else 'oxidizing',
                             feature='fluorite' if dissolving else 'uranium',
                             items=[[ingredient(raw), raw['count']]], results=[],
                             fluids=[['jugcraft:sulfuric_acid_vapor', dose['amount'] *
                                      (200 if src.get('per_tick_usage') else 1)]] if dose else [],
                             fluid_results=[[item(output['id']), output['amount']]],
                             ticks=200, energy_per_tick=400 if dissolving else 200))
        self.pigment_jobs(rows, ingredient)
        additions.pigments(self, rows)
        more.slurry_jobs(self, rows)
        self.put(RES / 'jugcraft/juganism_slurry.json', rows)
        return rows

    @staticmethod
    def pigment(part):
        import petro
        source = part.get('chemical') or part['id']
        key = source.removeprefix('mekanism:')
        assert key in petro.PIGMENTS and part['amount'] > 0
        return ['jugcraft:pigment_' + key, part['amount']]

    def pigment_jobs(self, rows, ingredient):
        """Resolve the source pack's color intersections and exclusions against its own item families."""
        root = self.core / 'data/mekanism'
        families = {f'mekanism:colorable/{p.stem}': json.loads(self.read(p))['values']
                    for p in sorted((root / 'tags/item/colorable').glob('*.json'))}
        for source in sorted((root / 'recipe/pigment_extracting').rglob('*.json')):
            data = json.loads(self.read(source))
            part = data['input']
            if part.get('type') == 'neoforge:intersection':
                base, dye = part['children']
                assert dye['tag'] == 'c:dyed/' + source.stem
                exact = 'minecraft:' + source.stem + '_' + source.parent.name
                assert exact in families[base['tag']]
                ref = exact
            else:
                ref = ingredient(part)
            rows.append(dict(id='extract_' + source.parent.name + '_' + source.stem,
                             step='extracting', feature='machines', items=[[ref, part['count']]], results=[],
                             fluids=[], fluid_results=[self.pigment(data['output'])], ticks=100, energy_per_tick=200))
        for source in sorted((root / 'recipe/painting').rglob('*.json')):
            data = json.loads(self.read(source))
            part, result = data['item_input'], data['output']
            assert not data['per_tick_usage']
            if part.get('type') == 'neoforge:difference':
                family = families[part['base']['tag']]
                assert part['subtracted']['item'] == result['id'] and result['id'] in family
                ref = [x for x in family if x != result['id']]
            else:
                ref = ingredient(part)
            rows.append(dict(id='paint_' + source.parent.name + '_' + source.stem,
                             step='painting', feature='machines', items=[[ref, part['count']]],
                             results=[[result['id'], result['count']]], fluids=[self.pigment(data['chemical_input'])],
                             fluid_results=[], ticks=200, energy_per_tick=100))


    def conversions(self):
        # The first feed supplies the item example in the native recipe display.
        # Keep JE separate from infusion even when both inputs are redstone.
        aliases = {
            'c:fuels/bio': 'bio_fuel', 'c:fuels/block/bio': 'bio_fuel_block',
            'c:storage_blocks/charcoal': 'charcoal_block', 'c:storage_blocks/coal': 'minecraft:coal_block',
            'c:storage_blocks/redstone': 'minecraft:redstone_block', 'c:dusts/redstone': 'minecraft:redstone',
            'c:ingots/osmium': 'osmium_ingot', 'c:storage_blocks/osmium': 'osmium_block',
            'c:dusts/salt': 'salt', 'c:dusts/sulfur': 'sulfur_dust', 'c:mushrooms': 'minecraft:red_mushroom minecraft:brown_mushroom',
            'mekanism:enriched/obsidian': 'enriched_refined_obsidian',
            **{'c:dusts/' + k: k + '_dust' for k in ('coal', 'charcoal', 'diamond', 'gold', 'tin', 'refined_obsidian')},
            **{'mekanism:enriched/' + k: 'enriched_' + k for k in ('redstone', 'carbon', 'diamond', 'gold', 'tin')},
        }
        def unpack(value):
            if value.get('type') == 'neoforge:compound':
                for child in value['children']:
                    yield from unpack(child)
            elif 'item' in value:
                assert value['item'].startswith('minecraft:')
                yield value['item']
            else:
                for item_id in aliases[value['tag']].split():
                    yield item_id if ':' in item_id else 'jugcraft:' + item_id

        table = {}
        root = self.core / 'data/mekanism/recipe'
        for kind in ('chemical_conversion', 'energy_conversion'):
            for path in sorted((root / kind).rglob('*.json')):
                job = json.loads(self.read(path))
                assert job['type'] == 'mekanism:' + kind and job['input']['count'] == 1
                target = job['output']
                material, amount = (('energy', target) if kind == 'energy_conversion' else
                                    (target['id'].removeprefix('mekanism:'), target['amount']))
                assert amount > 0
                bucket = table.setdefault(material, {})
                for item_id in unpack(job['input']):
                    assert item_id not in bucket
                    bucket[item_id] = amount
        first = dict(redstone='minecraft:redstone', carbon='minecraft:coal', osmium='jugcraft:osmium_ingot')
        for name, values in table.items():
            primary = first.get(name)
            table[name] = [[k, values[k]] for k in sorted(values, key=lambda k: k != primary)]
        table['uu_matter_gas'] = more.conversion(self)
        self.put(RES / 'jugcraft/juganism_conversions.json', table)

    def gas_jobs(self):
        """The server and JEI read the same ordered inputs, outputs and mB counts."""
        fuels = self.core / 'data/mekanism/data_maps/mekanism/chemical/chemical_attribute_fuel.json'
        for state, name, key, partner in [('cooled', 'sodium', 'hot_variant', 'superheated_sodium'),
                                           ('heated', 'superheated_sodium', 'cool_variant', 'sodium')]:
            path = fuels.with_name(f'chemical_attribute_{state}_coolant.json')
            coolant = json.loads(self.read(path))['values']['mekanism:' + name]
            if coolant[key] != 'mekanism:' + partner or coolant['thermal_enthalpy'] != 5:
                raise ValueError('Review the workshop sodium heat transfer rate before importing.')
        if json.loads(self.read(fuels))['values'] != {
            'mekanism:ethene': {'burn_time': 40, 'energy': 705},
            'mekanism:hydrogen': {'burn_time': 1, 'energy': 200},
        }:
            raise ValueError('Reconcile the new fuel yields with GeneratorFuel before updating.')
        root = self.core / 'data/mekanism/recipe'
        def gas(ref):
            assert ref.startswith('mekanism:') or ref in ('mekanismgenerators:deuterium',
                    'mekanismgenerators:tritium', 'mekanismgenerators:fusion_fuel')
            name = ref.split(':')[1]
            if name == 'ethene':
                return 'jugcraft:ethylene'
            return 'jugcraft:' + (name + '_vapor' if name in ('brine', 'sulfuric_acid', 'lithium') else name)

        rows = []
        for name in ('hydrogen_chloride', 'sulfur_trioxide', 'sulfuric_acid'):
            src = json.loads(self.read(root / f'chemical_infusing/{name}.json'))
            assert src['type'] == 'mekanism:chemical_infusing'
            inputs = [[gas(src[k]['chemical']), src[k]['amount']] for k in ('left_input', 'right_input')]
            product = src['output']
            rows.append(dict(id=name, fluids=inputs, fluid_results=[[gas(product['id']), product['amount']]]))
        processing = root / 'processing'
        recipe = json.loads(self.read(processing / 'uranium/sulfuric_acid.json'))
        assert recipe['type'] == 'mekanism:chemical_infusing'
        feed = [[gas(recipe[k]['chemical']), recipe[k]['amount']] for k in ('left_input', 'right_input')]
        output = recipe['output']
        rows.append(dict(id='uranium_hexafluoride', feature='uranium', fluids=feed,
                         fluid_results=[[gas(output['id']), output['amount']]]))
        for path in ('uranium/fissile_fuel', 'lategame/plutonium', 'lategame/polonium'):
            src = json.loads(self.read(processing / (path + '.json')))
            kind = src['type'].split(':')[1]
            assert kind in ('centrifuging', 'activating')
            feed, output = src['input'], src['output']
            rows.append(dict(id=path.split('/')[-1], column=kind, feature='uranium',
                             fluids=[[gas(feed['chemical']), feed['amount']]],
                             fluid_results=[[gas(output['id']), output['amount']]]))
        generators = self.gen / 'data/mekanismgenerators/recipe'
        for path, fields in (('activating/tritium', ('input',)),
                             ('chemical_infusing/fusion_fuel', ('left_input', 'right_input'))):
            src = json.loads(self.read(generators / (path + '.json')))
            assert src['type'] == 'mekanism:' + path.split('/')[0]
            product = src['output']
            rows.append(dict(id=path.split('/')[1], feature='lithium',
                             fluids=[[gas(src[k]['chemical']), src[k]['amount']] for k in fields],
                             fluid_results=[[gas(product['id']), product['amount']]]))
            if len(fields) == 1:
                rows[-1]['column'] = 'activating'
        rotary_features = {'tritium': 'lithium', 'fusion_fuel': 'lithium', 'brine': 'salt', 'lithium': 'lithium', 'deuterium': 'tin', 'sulfur_dioxide': 'sulfur',
                           'chlorine': 'salt', 'hydrogen_chloride': 'salt', 'sodium': 'salt', 'superheated_sodium': 'salt',
                           'hydrofluoric_acid': 'fluorite', 'uranium_oxide': 'uranium', 'uranium_hexafluoride': 'uranium'}
        for name in ('water_vapor', 'sulfuric_acid', 'brine', 'lithium', 'ethene', 'deuterium', 'tritium', 'fusion_fuel', 'hydrogen', 'oxygen',
                     'chlorine', 'hydrogen_chloride', 'sodium', 'sulfur_dioxide', 'sulfur_trioxide', 'steam',
                     'superheated_sodium', 'hydrofluoric_acid', 'uranium_oxide', 'uranium_hexafluoride'):
            origin = generators if name in ('deuterium', 'tritium', 'fusion_fuel') else root
            src = json.loads(self.read(origin / f'rotary/{name}.json'))
            liquid, vapor = src['fluid_output'], src['chemical_output']
            if origin == generators:
                tag = self.gen / f'data/mekanism/tags/mekanism/chemical/{name}.json'
                assert json.loads(self.read(tag))['values'] == [vapor['id']]
                assert src['chemical_input'] == {'tag': 'mekanism:' + name, 'amount': 1}
            else:
                assert src['chemical_input'] == {'chemical': vapor['id'], 'amount': vapor['amount']}
            assert src['fluid_input']['amount'] == liquid['amount'] == vapor['amount'] == 1
            fluid = [liquid['id'].replace('mekanism:', 'jugcraft:'), liquid['amount']]
            if name not in ('water_vapor', 'sulfuric_acid', 'brine', 'lithium'):
                fluid[0] = 'jugcraft:liquid_' + name
            chemical = [gas(vapor['id']), vapor['amount']]
            for mode, before, after in [('vaporize', fluid, chemical), ('condense', chemical, fluid)]:
                rows.append(dict(id=mode + '_' + name, fluids=[before], fluid_results=[after],
                                 mode=mode, feature=rotary_features.get(name, 'machines')))
        for path in sorted((root / 'pigment_mixing').glob('*.json')):
            src = json.loads(self.read(path))
            inputs = [self.pigment(src[key]) for key in ('left_input', 'right_input')]
            result = self.pigment(src['output'])
            assert sum(dose for _, dose in inputs) == result[1]
            rows.append(dict(id=path.stem, mixer=True, fluids=inputs, fluid_results=[result]))
        more.gas_jobs(self, rows)
        self.put(RES / 'jugcraft/juganism_gases.json', rows)

        tower = []
        for name, source, feed in [('brine', 'minecraft:water', 'minecraft:water'),
                                   ('lithium', 'c:brine', 'jugcraft:brine')]:
            src = json.loads(self.read(root / f'evaporating/{name}.json'))
            assert src['input']['tag'] == source and src['output']['id'] == 'mekanism:' + name
            tower.append(dict(id=name, items=[], results=[], fluids=[[feed, src['input']['amount']]],
                              fluid_results=[['jugcraft:' + name, src['output']['amount']]],
                              feature='salt' if name == 'brine' else 'lithium', ticks=1))
        self.put(RES / 'jugcraft/juganism_evaporation.json', tower)

    def export(self, check):
        self.models()
        self.geology()
        self.recipes()
        self.gas_jobs()
        self.conversions()
        ledger = ROOT / 'tools/data/juganism-import.json'
        records = {'source': 'Owner-supplied JUGANISM CORE, GENERATORS, ENGINEERING, CRAFTER, MM, TOOLS, ADDITIONS, WEAPONS and SCHEMACANNON, December 2026',
                   'inputs': dict(sorted(self.inputs.items())),
                   'resources': {k: hashlib.sha256(v).hexdigest() for k, v in sorted(self.generated.items())}}
        check_ownership(self.generated)
        files = {RES / key: data for key, data in self.generated.items()}
        files[ledger] = (json.dumps(records, indent=2) + '\n').encode()
        differences = [path for path, data in files.items() if not path.exists() or path.read_bytes() != data]
        if check and differences:
            raise SystemExit('Stale resources: ' + ', '.join(map(str, differences)))
        for path in differences:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(files[path])
        print(f'{len(self.inputs)} sources, {len(self.generated)} native files, {len(self.jobs)} processing jobs')


def check_ownership(expected):
    # The shared material generator prunes its previous outputs. Its ownership
    # list must stay disjoint from the import, even after a full regeneration.
    generated = json.loads((ROOT / 'tools/data/generated-material-resources.json').read_bytes())
    overlap = set(generated).intersection(expected)
    if overlap:
        raise SystemExit('Two generators own: ' + ', '.join(sorted(overlap)))


def shared_material_routes():
    """Source crafts already served by native materials. See JuganismGameTests.sharedMaterialRoutes.

    Compare ordinary ingredients, counts, times and outputs. Local XP and wider common
    tags are intentional. Keep these files outside the direct import ledger.
    """
    routes = {}

    def record(name, local, source, target):
        path = DATA / 'recipe' / (local + '.json')
        if path.exists():
            native = json.loads(path.read_bytes())
            if all(native.get(k) == v for k, v in target.items()):
                routes[name + '.json'] = (source, path.name)

    def packing(pack, unpack, unit, full, plain, block, tag):
        kind = 'minecraft:crafting_shaped'
        nugget = plain.endswith('_nugget')
        record(pack, block + '_from_nuggets' if nugget else block,
               dict(type=kind, pattern=['###', '#P#', '###'], key={'#': {'tag': tag}, 'P': {'item': 'mekanism:' + unit}},
                    result={'id': 'mekanism:' + full, 'count': 1}),
               dict(type=kind, pattern=['###'] * 3, key={'#': 'jugcraft:fluorite' if plain == 'fluorite' else '#' + tag},
                    result={'id': 'jugcraft:' + block, 'count': 1}))
        kind = 'minecraft:crafting_shapeless'
        record(unpack, plain if nugget else plain + '_from_' + block,
               dict(type=kind, ingredients=[{'item': 'mekanism:' + full}], result={'id': 'mekanism:' + unit, 'count': 9}),
               dict(type=kind, ingredients=['#c:ingots/' + block.removesuffix('_ingot') if nugget else 'jugcraft:' + block],
                    result={'id': 'jugcraft:' + plain, 'count': 9}))

    packing('storage_blocks/fluorite', 'processing/fluorite/from_block', 'fluorite_gem', 'block_fluorite',
            'fluorite', 'fluorite_block', 'c:gems/fluorite')
    for metal in ('steel', 'bronze', 'lead', 'tin', 'uranium'):
        root = f'processing/{metal}/'
        alloy = metal in ('steel', 'bronze')
        packing(root + 'ingot/from_nuggets', 'nuggets/' + metal if alloy else root + 'nugget/from_ingot',
                'nugget_' + metal, 'ingot_' + metal, metal + '_nugget', metal + '_ingot', 'c:nuggets/' + metal)
        packing('storage_blocks/' + metal if alloy else root + 'storage_blocks/from_ingots', root + 'ingot/from_block',
                'ingot_' + metal, 'block_' + metal, metal + '_ingot', metal + '_block', 'c:ingots/' + metal)
        if not alloy:
            packing(root + 'raw_storage_blocks/from_raw', root + 'raw/from_raw_block',
                    'raw_' + metal, 'block_raw_' + metal, 'raw_' + metal, 'raw_' + metal + '_block', 'c:raw_materials/' + metal)

    for metal in ('iron', 'gold', 'copper', 'bronze', 'lead', 'tin', 'uranium'):
        vanilla = metal in ('iron', 'gold', 'copper')
        ingot = metal + '_ingot'
        result = 'minecraft:' + ingot if vanilla else 'mekanism:ingot_' + metal
        output = 'minecraft:' + ingot if vanilla else 'jugcraft:' + ingot
        dust = 'bronze_blend' if metal == 'bronze' else metal + '_dust'
        inputs = [('dust', dust, {'item': 'mekanism:dust_' + metal},
                   'jugcraft:bronze_blend' if metal == 'bronze' else '#c:dusts/' + metal)]
        if metal in ('lead', 'tin', 'uranium'):
            ores = [{'item': 'mekanism:' + prefix + metal + '_ore'} for prefix in ('', 'deepslate_')]
            inputs.append(('ore', metal + '_ore', ores, '#c:ores/' + metal))
            inputs.append(('raw', 'raw_' + metal, {'item': 'mekanism:raw_' + metal}, '#c:raw_materials/' + metal))
        for method in ('blasting', 'smelting'):
            if method == 'smelting' and metal == 'uranium':
                continue
            common = dict(type='minecraft:' + method, cookingtime=100 if method == 'blasting' else 200)
            for form, item, original, local in inputs:
                record(f'processing/{metal}/ingot/from_{form}_{method}', f'{ingot}_from_{method}_{item}',
                       dict(common, ingredient=original, result={'id': result, 'count': 1}),
                       dict(common, ingredient=local, result={'id': output}))
    return routes


def retained_routes():
    """Report known differences only while both sides still have the reviewed inputs and yields."""
    routes = {}

    def local(key, expected):
        path = DATA / 'recipe' / (key + '.json')
        return path.is_file() and all(json.loads(path.read_bytes()).get(k) == v for k, v in expected.items())

    potato = 'minecraft:poisonous_potato'
    grin = 'jimtafacts_industry/grin_from_potato'
    if local(grin, dict(type='jugcraft:crushing', ingredient=potato,
                        result={'id': 'jugcraft:jimta_grin_powder', 'count': 1})):
        routes['crushing/biofuel/crops.json'] = (
            dict(type='mekanism:crushing', input={'item': potato, 'count': 1},
                 output={'id': 'mekanism:bio_fuel', 'count': 2}), grin + '.json')

    craft = 'minecraft:crafting_shaped'
    salt = 'jugcraft:salt'
    block = 'jugcraft:salt_block'
    if (local('salt_block', dict(type=craft, pattern=['###'] * 3, key={'#': salt}, result={'id': block, 'count': 1}))
            and local('salt_from_salt_block', dict(type='minecraft:crafting_shapeless', ingredients=[block],
                                                   result={'id': salt, 'count': 9}))):
        routes['storage_blocks/salt.json'] = (
            dict(type=craft, pattern=['##'] * 2, key={'#': {'tag': 'c:dusts/salt'}},
                 result={'id': 'mekanism:block_salt', 'count': 1}), 'salt_block.json')
        routes['enriching/salt.json'] = (
            dict(type='mekanism:enriching', input={'item': 'mekanism:block_salt', 'count': 1},
                 output={'id': 'mekanism:salt', 'count': 4}), 'salt_from_salt_block.json')
    return routes


def review_recipes(source, stream):
    """Classify source files by direct ledger use, independently of gameplay coverage."""
    import csv
    ledger = json.loads((ROOT / 'tools/data/juganism-import.json').read_bytes())['inputs']
    rows = []
    shared = shared_material_routes()
    retained = retained_routes()
    seen = set()
    for module, namespace in [('CORE', 'mekanism'), ('GENERATORS', 'mekanismgenerators'),
                              ('ENGINEERING', 'mekanismengineering'), ('CRAFTER', 'qioautocrafter'),
                              ('MM', 'mekmm'), ('TOOLS', 'mekanismtools'), ('WEAPONS', 'mekaweapons'),
                              ('ADDITIONS', 'mekanismadditions'), ('SCHEMACANNON', 'mekacannon')]:
        root = source / ('JUGANISM ' + module) / 'data' / namespace / ('recipes' if module in ('ENGINEERING', 'CRAFTER') else 'recipe')
        paths = sorted(root.rglob('*.json'))
        if not paths:
            raise SystemExit(f'No recipe files in {root}')
        for path in paths:
            key = path.relative_to(source).as_posix()
            relative = path.relative_to(root)
            seen.add(key)
            raw = path.read_bytes()
            recipe = json.loads(raw)
            expected, local = shared.get(relative.as_posix(), ({}, '')) if module == 'CORE' else ({}, '')
            matched = ''
            if key in ledger:
                status = 'Matches input' if hashlib.sha256(raw).hexdigest() == ledger[key] else 'Source changed'
            elif module == 'ENGINEERING' and (mod := engineering.forge_expansion(relative.stem, recipe)):
                status = 'Optional expansion (' + mod + ')'
            elif relative.parts[0] == 'compat':
                status = 'Optional compatibility'
            elif local and all(recipe.get(k) == v for k, v in expected.items()):
                status = 'Shared material route'
                matched = local
            elif module == 'CORE' and relative.as_posix() in retained:
                original, candidate = retained[relative.as_posix()]
                if all(recipe.get(k) == v for k, v in original.items()):
                    status = 'Retained Jugcraft behavior'
                    matched = candidate
                else:
                    status = 'Review for equivalent'
            else:
                status = 'Review for equivalent'
            rows.append((module, status, relative.as_posix(), recipe.get('type', ''), matched))
    for key in sorted(ledger.keys() - seen):
        directory = '/recipes/' if '/recipes/' in key else '/recipe/'
        if directory in key and key.endswith('.json'):
            rows.append((key.split('/')[0].removeprefix('JUGANISM '), 'Source missing', key.split(directory)[1], '', ''))
    writer = csv.writer(stream, lineterminator=chr(10))
    writer.writerow(('Module', 'Ledger comparison', 'Recipe file', 'Recipe type', 'Existing Jugcraft recipe'))
    writer.writerows(rows)


def check_resources():
    """Check the committed import without access to the original owner folders."""
    ledger = json.loads((ROOT / 'tools/data/juganism-import.json').read_bytes())
    expected = ledger['resources']
    stale = [name for name, digest in expected.items()
             if not (RES / name).is_file() or hashlib.sha256((RES / name).read_bytes()).hexdigest() != digest]
    if stale:
        raise SystemExit('Missing or changed JUGANISM resources: ' + ', '.join(stale))

    # Modern FaceBakery computes transparency from each UV rectangle. One bad
    # coordinate suppresses the entire model in the world and inventory.
    for key in expected:
        if '/models/' not in key or not key.endswith('.json'):
            continue
        model = json.loads((RES / key).read_bytes())
        parent = model.get('parent', 'minecraft:block/block')
        if ':' in parent and parent.split(':')[0] not in ('minecraft', 'jugcraft'):
            raise ValueError(f'External parent {parent} in {key}')
        if '/models/block/' in key and not parent.split(':')[-1].startswith('block/'):
            raise ValueError(f'Invalid block model parent {parent} in {key}')
        for part in model.get('elements', []):
            for corner in ('from', 'to'):
                if any(not -16 <= coord <= 32 for coord in part[corner]):
                    raise SystemExit(f"Out of bounds in {key}, {part.get('name', '?')} {corner}: {part[corner]}")
            for side, face in part['faces'].items():
                if any(not 0 <= coord <= 16 for coord in face.get('uv', ())):
                    raise SystemExit(f"Invalid UV in {key}, {part.get('name', '?')} {side}: {face['uv']}")

    check_ownership(expected)

    # Compare the guide catalog to pack recipes, including input counts, costs
    # and durations. A stale or duplicate job misleads players even if it loads.
    root = DATA / 'recipe/juganism'
    jobs = {}
    unavailable = {f'jugcraft:{tier}_{family}_forge'
                   for family, tiers, _ in engineering.OPTIONAL_FORGES.values() for tier in tiers}
    for path in sorted(root.rglob('*.json')):
        if path.relative_to(RES).as_posix() not in expected:
            raise SystemExit(f'Untracked JUGANISM recipe: {path}')
        recipe = json.loads(path.read_bytes())
        conditions = recipe.pop('fabric:load_conditions', [])
        result = recipe.get('result')
        if isinstance(result, dict) and result.get('id') in unavailable:
            raise SystemExit(f'Forge requires an unavailable expansion: {path}')
        if {'condition': 'jugcraft:feature_enabled', 'feature': 'machines'} not in conditions:
            raise SystemExit(f'Missing machines switch: {path}')
        if recipe['type'] in ('jugcraft:metallurgic_infusing', 'jugcraft:enriching', 'jugcraft:juganism_crushing', 'jugcraft:purifying',
                             'jugcraft:compressing', 'jugcraft:injecting', 'jugcraft:combining', 'jugcraft:juganism_sawing',
                             'jugcraft:juganism_planting', 'jugcraft:juganism_recycling', 'jugcraft:juganism_lathing',
                             'jugcraft:juganism_rolling_mill', 'jugcraft:juganism_stamping', 'jugcraft:juganism_pressing'):
            key = 'jugcraft:juganism/' + path.relative_to(root).with_suffix('').as_posix()
            jobs[key] = dict(recipe, id=key)
    catalog = json.loads((ASSETS / 'juganism/jobs.json').read_bytes())
    if len(catalog) != len(jobs) or {row['id']: row for row in catalog} != jobs:
        raise SystemExit('JUGANISM processing catalog and loaded recipes differ')
    print(f'Checked {len(expected)} imported resources and {len(jobs)} processing jobs.')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('source', nargs='?', type=Path)
    parser.add_argument('--check', action='store_true', help='Validate shipped files and optionally compare the source')
    parser.add_argument('--review', action='store_true', help='Print the recipe comparison as CSV without generating resources')
    args = parser.parse_args()
    if args.review:
        if args.source is None or args.check:
            parser.error('Use --review with a source folder and without --check')
        import sys
        review_recipes(args.source, sys.stdout)
        sys.exit(0)
    if args.source is None and not args.check:
        parser.error('Provide the JUGANISM source folder or use --check to verify shipped files')
    if args.source is not None:
        Importer(args.source).export(args.check)
    if args.check:
        check_resources()
