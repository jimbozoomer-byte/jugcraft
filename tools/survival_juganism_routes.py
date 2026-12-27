"""Qualitative acquisition routes for JUGANISM's native workshop and chemical lines.

Machine jobs require the station and each of its inputs. Keep the same gates on
side products and template-based replication. Quantities and JE are playtests.
"""
import json

import juganism


WORKSHOPS = {
    'jugcraft:metallurgic_infusing': 'metallurgic_infuser',
    'jugcraft:enriching': 'enrichment_chamber',
    'jugcraft:juganism_crushing': 'juganism_crusher',
    'jugcraft:purifying': 'purification_chamber',
    'jugcraft:compressing': 'osmium_compressor',
    'jugcraft:injecting': 'chemical_injection_chamber',
    'jugcraft:combining': 'combiner',
    'jugcraft:juganism_sawing': 'precision_sawmill',
    'jugcraft:juganism_planting': 'planting_station',
    'jugcraft:juganism_recycling': 'recycler',
    'jugcraft:juganism_lathing': 'cnc_lathe',
    'jugcraft:juganism_rolling_mill': 'cnc_rolling_mill',
    'jugcraft:juganism_stamping': 'cnc_stamper',
    'jugcraft:juganism_pressing': 'presser',
}
GAS = {
    'gas': 'juganism_chemical_infuser',
    'rotary': 'rotary_condensentrator',
    'centrifuging': 'isotopic_centrifuge',
    'activating': 'solar_neutron_activator',
    'mixer': 'pigment_mixer',
}
SLURRY = dict(zip(('dissolving', 'washing', 'crystallizing', 'oxidizing', 'reacting',
                   'extracting', 'painting', 'nucleosynthesizing', 'replicate_liquid', 'replicate_gas'),
                  (*juganism.SLURRY_MACHINES, 'fluid_replicator', 'chemical_replicator'), strict=True))


def add_job(source, job, conversions, edge):
    """Match WorkshopRecipe's slots, including reusable dies and the Planter feed."""
    kind = job['type']
    inputs = ['jugcraft:' + WORKSHOPS[kind], job['ingredient']]
    inputs.extend(job[k]['ingredient'] for k in ('extra_input', 'third_input') if k in job)
    if 'infusion' in job:
        material = job['infusion']
        # Juganism.Station.acceptsFeed and WorkshopGasInlet. The compressor
        # only accepts solid osmium. Its UU-Matter workpiece needs piped gas.
        alternatives = [item for item, units in conversions.get(material, []) if units > 0
                        and (kind != 'jugcraft:compressing' or material == 'osmium')]
        if material != 'osmium':
            gas = 'infusion_' + material if kind == 'jugcraft:metallurgic_infusing' else material
            alternatives.append('fluid:jugcraft:' + gas)
        inputs.append(alternatives)
    products = [job['result']['id']] if job.get('chance', 1) > 0 else []
    if 'secondary' in job and job['secondary']['chance'] > 0:
        products.append(job['secondary']['result']['id'])
    edge(source, kind, inputs, products)


def extend(root, edge):
    """Read the same process tables as the server, plus Java-only operations."""
    resources = 'src/main/resources/jugcraft/'
    java = 'src/main/java/io/github/jimbozoomer/jugcraft/juganism/'

    def process(source, row, station, *parts):
        inputs = ['jugcraft:' + station, *parts]
        inputs.extend(item for item, _ in row.get('items', []))
        inputs.extend('fluid:' + fluid for fluid, _ in row['fluids'])
        products = [item for item, _ in row.get('results', [])]
        products.extend('fluid:' + fluid for fluid, _ in row['fluid_results'])
        edge(source, 'juganism_' + station.removeprefix('juganism_'), inputs, products)

    for name in ('slurry', 'gases', 'evaporation'):
        source = resources + 'juganism_' + name + '.json'
        for row in json.loads((root / source).read_bytes()):
            if name == 'slurry':
                process(source, row, SLURRY[row['step']])
            elif name == 'gases':
                kind = row.get('column', 'rotary' if 'mode' in row else 'mixer' if row.get('mixer') else 'gas')
                process(source, row, GAS[kind])
            else:
                process(source, row, 'thermal_evaporation_controller',
                        'jugcraft:thermal_evaporation_block', 'jugcraft:thermal_evaporation_valve')

    edge(java + 'PumpEntity.java', 'pump_heavy_water',
         ['jugcraft:juganism_electric_pump', 'jugcraft:juganism_filter_upgrade', 'fluid:minecraft:water'],
         ['fluid:jugcraft:heavy_water'])
    # An air block overhead and ordinary unmodified food are sufficient examples.
    edge(java + 'PumpEntity.java', 'collect_ambient_gas',
         ['jugcraft:ambient_gas_collector'], ['fluid:jugcraft:unstable_dimensional_gas'])
    edge(java + 'LiquifierEntity.java', 'liquify_food',
         ['jugcraft:nutritional_liquifier', 'minecraft:apple'], ['fluid:jugcraft:nutritional_paste'])
    for liquid, (_, left, _, right) in juganism.SEPARATION.items():
        feed = 'minecraft:water' if liquid == 'water' else 'jugcraft:' + liquid
        edge(java + 'SeparatorEntity.java', 'juganism_separating',
             ['jugcraft:juganism_electrolytic_separator', 'fluid:' + feed],
             ['fluid:jugcraft:' + left, 'fluid:jugcraft:' + right])
    for coolant, hot in (('minecraft:water', 'steam'), ('jugcraft:sodium', 'superheated_sodium')):
        edge(java + 'FissionPlant.java', 'fission_waste',
             ['jugcraft:fission_reactor_casing', 'jugcraft:fission_reactor_port',
              'jugcraft:fission_fuel_assembly', 'jugcraft:fission_control_rod_assembly',
              'fluid:jugcraft:fissile_fuel', 'fluid:' + coolant],
             ['fluid:jugcraft:nuclear_waste', 'fluid:jugcraft:' + hot])
    edge(java + 'SpsPlant.java', 'sps_antimatter',
         ['jugcraft:sps_casing', 'jugcraft:sps_port', 'jugcraft:supercharged_coil', 'fluid:jugcraft:polonium'],
         ['fluid:jugcraft:antimatter'])


def retired_machines():
    """These legacy IDs remain registered for saved blocks and two-way reskins."""
    from recipe_view import retired_stations
    retired = retired_stations()
    for housing, original in {
        'jimta_generator': 'coal_generator',
        'jimta_electric_furnace': 'electric_furnace',
        'jimta_induction_furnace': 'electric_furnace',
        'jimta_macerator': 'crusher',
    }.items():
        retired['jugcraft:' + housing] = retired['jugcraft:' + original]
    return retired
