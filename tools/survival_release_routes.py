"""Acquisition adapters for the October 29 native collection.

Record actual recipe loaders and world interactions, never seed items merely
because an asset or registry entry exists. Quantities/energy remain runtime checks.
"""
import json


def extend(root, edge, evidence, items):
    res = root / 'src/main/resources'
    data = res / 'data/jugcraft'
    java = 'src/main/java/io/github/jimbozoomer/jugcraft/'
    def read(p): return json.loads(p.read_text(encoding='utf-8'))
    def j(n): return n if ':' in n else 'jugcraft:' + n
    def route(source, inputs, outputs, kind='native_interaction'):
        edge(java + source + '.java', kind, inputs, [j(o) for o in outputs])
    def found(names, source, note):
        for n in names:
            evidence[j(n)].append(dict(kind='native_acquisition', source=java+source+'.java', note=note))
    if j('orchid_nectar') in items:
        found(['perfume_orchid_basket'], 'space/OrchidFlotilla', 'The nursery raft generates planted baskets.')
        found(['marigold_lift_silk', 'plum_lift_silk'], 'space/OrchidFlotilla',
              'Recover both colors of silk from the market canopies and lift envelopes.')
        route('space/OrchidApothecary', [j('orchid_nectar')], ['nectar_harbor_light'], 'flotilla_trade')
        route('space/OrchidBasket', [j('perfume_orchid_basket')], ['orchid_nectar', 'lantern_pollen'], 'pick_ripe_orchid')
        found(['buoyant_fleece'], 'space/BalloonSheep', 'Shear adult balloon sheep on the shearing raft.')
        evidence[j('venus_scoria')].append(dict(kind='worldgen_reference',
            source='src/main/resources/data/jugcraft/worldgen/noise_settings/venus.json',
            note='Violet scoria is the native terrain under the clouds.'))
        for payment, product in [('orchid_nectar', 'cloudwillow_deck'), ('orchid_nectar', 'cloudwillow_wicker'),
                                 ('orchid_nectar', 'orchid_greenhouse_pane'), ('lantern_pollen', 'orchid_greenhouse_glass')]:
            route('space/OrchidApothecary', [j(payment)], [product], 'flotilla_trade')
    if j('mica_fan') in items:
        found(['mica_fan_bed'], 'space/DriftGlasshouse', 'Planted mineral beds occur in the harbor glasshouse.')
        route('space/MineralBeds', [j('mica_fan_bed')], ['mica_fan'], 'harvest_ripe_fans')
    relief = any(j(n) in items for n in ('dawn_drop', 'pendant_orchard', 'seven_sails'))
    convoy = j('breakfast_projection') in items
    if relief or convoy or any(j(n) in items for n in ('grip_down', 'undertone_stone', 'inverted_skyline')):
        # Lander.check requires the complete suit, air, fuel and a launch pad
        # when leaving the Overworld. The air can be filled there before launch.
        flight = 'travel:jugcraft:wayfarer'
        route('space/Lander', [j(n) for n in ('wayfarer_lander', 'launch_plating', 'orbital_fuel',
              'eva_helmet', 'eva_life_pack', 'eva_trousers', 'eva_boots', 'eva_full_cylinder')],
              [flight], 'launch_wayfarer')
    if j('grip_down') in items:
        found(['encounter:jugcraft:grip_hare'], 'space/DriftCrew',
              'Find the pair of Grip Hares on the eastern glasshouse apron at Drift Harbor in the Asteroid Belt.')
        route('space/GripHare', [flight, 'encounter:jugcraft:grip_hare', 'minecraft:brush'],
              ['grip_down'], 'brush_fleeced_adult_hare')
    if relief:
        # ship_orchard and relief_hatch are immovable fixtures, never item inputs.
        ship = 'encounter:jugcraft:relief_ship'
        found([ship], 'space/ReliefPlan',
              'Visit a Pleiadian ship above a newly generated lunar Bellmarket. An empty hand picks three '
              'Dawn Drops from a ripe orchard. Give the gardener one drop for a rooted cutting, bring the '
              'medic two Silver Clover and seal the hatch with four Lunar Basalt. Return to the pilot for '
              'one keepsake per visitor at that ship.')
        route('space/Relief', [flight, ship], ['dawn_drop'], 'harvest_ripe_ship_orchard')
        route('space/ReliefJobs', [flight, ship, j('dawn_drop')], ['pendant_orchard'], 'supply_relief_gardener')
        route('space/Relief', [j('pendant_orchard')], ['dawn_drop'], 'harvest_ripe_pendant_orchard')
        route('space/ReliefJobs', [flight, ship, j('dawn_drop'), j('silver_clover'), j('lunar_basalt')],
              ['seven_sails'], 'complete_three_relief_jobs_at_one_ship')
    if convoy:
        port = 'encounter:jugcraft:dairy_berth'
        found([port], 'space/ConvoyPlan',
              'At Seven Sails, crouch and use the landing star with empty hands for the public berth.')
        route('space/ConvoyPlan', [flight, port],
              ['draco_scales', 'amber_deck', 'rift_basalt', 'memory_glass', 'signal_opal'], 'convoy_salvage')
        route('space/Convoy', [flight, port, j('moon_curd')], ['breakfast_projection'], 'ransom_and_release_crew')
        route('space/DracoJailer', [flight, port], ['breakfast_projection'], 'defeat_jailer_and_release_crew')
    if j('saffron_curd_braid') in items:
        route('space/FreightCanteen', [j('freight_yard_stove'), j('moon_curd'), j('rift_saffron')],
              ['saffron_curd_braid'], 'cook_curd_with_saffron')
    # A press needs an existing miniature as a template. Only the Workshop
    # encounter awards the first one. Enamel produces eight matching tiles.
    if j('meridian_impossible_clock') in items:
        for theme in ('tide', 'ember', 'orchard', 'hour'):
            miniature = 'meridian_' + ('impossible_clock' if theme == 'hour' else theme + '_world')
            found([miniature], 'clockwork/Workshop', 'Personal reward from the matching Workshop encounter.')
            route('clockwork/MeridianPress', [j('meridian_gear_press'), j(miniature), j('meridian_enamel')],
                  ['meridian_' + theme + '_mosaic'], 'press_eight_enamel')
    if j('drift_breccia') in items:
        found(['drift_breccia', 'ice_seamed_breccia', 'drift_brine_ice', 'salvager_walkplate',
               'harbor_shell_shingles', 'amber_mooring_lamp', 'hanging_root_sling', 'salvage_cache'],
              'space/DriftHarbor', 'Land at Drift Harbor and recover local materials from the quay, galleries and ice mine.')
        found(['crab_cutter_hull','ice_hauler_hull','hauler_builders_plate','shell_sorting_table',
               'tether_windlass','braided_towline','harbor_sailcloth'],'space/DriftYard',
              'Recover fittings from the harbor, wreck and ice tender.')
        route('space/HarborSalvager',[j('grazer_molt')],['crab_cutter_pattern'],'purchase_shipwright_pattern')
        route('space/HarborFittings',['minecraft:paper',j('hauler_builders_plate')],['ice_hauler_pattern'],'trace_original_plate')
        route('space/RootSling', [j('hanging_root_sling'), j('ice_seamed_breccia')], ['tether_root'], 'harvest_mature_roots')
        found(['grazer_molt'], 'space/StoneGrazer', 'Hand-gather a loose scale from an adult grazer at the harbor.')
        route('space/WreckLocker', [j('salvage_cache')], ['wreck_tally'], 'copy_manifest_at_original_wreck')
        route('space/HarborSalvager', [j('grazer_molt')], ['drift_harbor_chart', 'drift_root_pasty'], 'pier_trade')
    if j('martian_ochre') in items:
        found(['martian_ochre','martian_scarp','martian_shale','martian_saltstone'], 'space/Lander',
              'Fly to Mars and mine the ochre surface, cliff beds and buried seams.')
        found(['spiral_cactus','singing_reed','river_inscription','river_dial','tide_seal','tide_shutter',
               'canal_sluice','glazed_watercourse'], 'space/CanalPlan',
              'Recover a sample in a canal settlement. Use Martian Ochre toward open sky to survey.')
        route('space/CanalFarm', [j('spiral_cactus'),j('canal_sluice'),j('glazed_watercourse')], ['helix_fig'])
        route('space/CanalFarm', [j('singing_reed'),j('canal_sluice'),j('glazed_watercourse')], ['reed_grain'])
        route('space/Martian', [j('helix_fig')], ['delta_egg'], 'grower_trade')
        route('space/CanalChicken', [j('canal_sluice'),j('glazed_watercourse')], ['delta_egg'], 'forage_at_ebb')
        route('space/RiverMarket', [j('helix_fig'),j('canal_sluice'),j('reed_chart_deck')],
              ['water_stair_chart','twin_sails_chart','wind_harp_chart'], 'moored_chart_trade')
        route('space/Lunaryan', [j('crescent_cream_wedge')], ['milkglass_recipe_card'], 'milkglass_recipe_exchange')
        route('space/Martian', [j('reed_grain')], ['canal_recipe_card'], 'grower_recipe_exchange')
        found(['polished_martian_eye'], 'space/FaceMesa', 'Visit the eastern socket of a Water Stair mesa.')
        route('space/SunsetGlass', [j('polished_martian_eye')], ['mesa_afterimage'], 'read_sunset_at_original_eye')
        route('space/TideArchive', [j('river_inscription'),j('river_dial'),j('tide_seal')],
              ['memory_of_the_sea']+['lost_shore_'+str(i) for i in range(1,7)], 'read_river_upstream')
    if j('shore_projector') in items:
        # Separate alternate routes. Players keep their recordings, and the
        # diary checks visits to original reels even after copies are lost.
        found(['madder_sailcloth', 'indigo_sailcloth'], 'space/CanalPlan',
              'Collect a sailcloth sample in a Martian canal town.')
        for region in ('water_stair', 'twin_sails', 'wind_harp'):
            loom = region + '_loom'
            route('space/SurveyRun', [j('reed_flatbread'), j('canal_sluice')], [loom], 'regional_pilot_trade')
            for cloth in ('madder_sailcloth', 'indigo_sailcloth'):
                route('space/CanalLoom', [j(loom), j(cloth)], [region + '_hanging'], 'weave_home_pattern')
        route('space/Martian', [j('reed_grain')], ['mirror_beetle_basin'], 'grower_trade')
        route('space/Martian', [j('helix_fig')], ['mirror_beetle_pod'], 'grower_trade')
        route('space/MirrorBasin', [j(n) for n in ('mirror_beetle_basin', 'mirror_beetle_pod',
              'helix_fig', 'spiral_cactus', 'singing_reed', 'glazed_watercourse', 'canal_sluice')],
              ['glass_fig'], 'pollinate_ripe_row_at_ebb')
        route('space/Martian', [j('reed_flatbread'), j('canal_sluice')], ['memory_of_the_sea'], 'quay_trade')
        for song in ('choir_cantor', 'lunar_choir_music_box', 'lunar_market_music_box', 'lunar_signal_music_box'):
            route('space/ShoreReply', [j('memory_of_the_sea'), j(song)], ['shore_projector'], 'pair_at_archive_or_recording')
            route('space/ShoreReply', [j('shore_projector'), j('memory_of_the_sea'), j(song)],
                  ['station_zero_chart'], 'listen_to_both_songs')
        found(['wind_packed_ochre'], 'space/ZeroDepot', 'Mine the special dust at Station Zero before turning the mast.')
        found('''cabin_quilt expedition_bunk expedition_camera expedition_enamel expedition_grating
              expedition_ladder expedition_orange expedition_pillow expedition_rib film_case platform_chevron
              prop_crate prop_saucer saucer_basalt saucer_glass saucer_script saucer_silver stage_aerial
              stage_capsule stage_foil stage_landing_foot studio_earth studio_floodlight studio_sky
              studio_strip_light tram_bell tram_guide zero_wind_mast'''.split(), 'space/ZeroDepot',
              'Recover a block from the surface entrance, studio, tram line or buried harbor on Mars.')
        # Reels stand for the three discoveries in this reachability graph.
        # Only the figs or tart change hands at the counter.
        reels = []
        for take in ('first_step', 'empty_stage', 'last_arrival'):
            reel = take + '_reel'
            reels.append(j(reel))
            found([reel, take + '_print'], 'space/ZeroWorks',
                  'Play the original reel at Station Zero for the personal film and print.')
            route('space/ZeroWorks', [j(reel), 'minecraft:paper'], [take + '_print'], 'reprint_frame')
        route('space/PortKeepsakes', reels + [j('glass_fig')], ['canal_tide_clock'], 'pilot_after_three_original_films')
        route('space/PortKeepsakes', reels + [j('sunwheel_tart')], ['harbor_miniature'], 'pilot_after_three_original_films')
    if j('glazier_date_mat') in items:
        route('space/DateSquares', [j('glazier_date_mat')], ['glazier_date_square'], 'take_one_serving')
    if j('cistern_orrery') in items:
        route('space/TempleCraft',[j('martian_ochre')],
              ['flood_line','funerary_basalt','sail_selvedge','sun_channel','suspended_sail'],'surveyor_finishes')
        route('space/TempleCraft',[j('helix_fig')],
              ['well_of_light','cistern_mirror','dry_chalice','hollow_bier','shadow_clock','harp_bearing',
               'ibis_carving','barque_carving','lotus_carving'],'surveyor_instruments')
        route('space/TempleCraft',[j('reed_grain')],['watcher_relief','star_pavement'],'surveyor_tiles')
        found(['earthrise_camera','groundfall_camera','silk_cave_camera','glass_moth_roost'],
              'space/SurveyField','Visit the lunar field stops. Bring paper for the cameras and collect a mature roost.')
        for plate in ('earthrise','groundfall','silk_cave'):
            route('space/FieldPlates',[j(plate+'_camera'),'minecraft:paper'],[plate+'_print'],'copy_survey_negative')
        route('space/FieldPlates',[j('glass_moth_roost')],['glass_moth_cocoon'],'collect_glass_moth_brood')
        route('space/RiverWork',[j('helix_fig')],['salt_pan','ferry_bale','quay_fringe','theatre_horn','ferry_bow','ferry_deck','torn_pennant'],'surveyor_workshop')
        route('space/RiverWork',[j('salt_pan'),j('flood_line')],['rose_salt'],'harvest_crystals')
        found(['ferry_silk'],'space/RiverWork','Take a share from a stranded bale in the public Twin Sails boat hall.')
        route('space/RiverWork',[j('rose_salt')],['cistern_orrery'],'deliver_salt_to_water_stair_grower')
        route('space/RiverWork',[j('ferry_silk')],['tomb_orrery'],'supply_twin_sails_market_shade')
        found(['harp_orrery'],'space/RiverWork','Start or join a performance at the public Wind Harp theatre horn.')
    if j('glassway_chart') in items:
        route('space/Martian', [j('reed_grain')], ['glassway_chart'], 'surveyor_trade')
        found(['soundings_1','soundings_2','soundings_3'], 'space/SoundingHall',
              'Collect a spare numbered tile in the approach to the flooded archive beneath the glass market.')
        for cost,goods in {
            'reed_grain':['pressure_glass','wind_date','conch_valve'],
            'helix_fig':['sunburst_glass','red_broadcast'],
            'martian_ochre':['honey_kiln_bricks','deep_sea_tile'],
            'martian_saltstone':['verdigris_faience','pearl_ashlar','ammonite_limestone','tidal_lining'],
            'reed_flatbread':['glassworks_embers'],
            'glass_fig':['reed_carillon']
        }.items():
            route('space/GlassCut',[j(cost)],goods,'glass_market')
        route('space/GlassCut',[j('reed_grain')],['whitecap_frieze'],'glass_market')
        route('space/ShellDen',[j('reed_grain'),j('glassway_chart')],['mirror_beetle_pod'],'feed_wild_parent')
        fittings=[j(n) for n in ('glassway_chart','conch_valve','tidal_lining','red_broadcast')]
        route('space/Martian',[j('glass_fig')],['saucer_post'],'surveyors_wet_quay')
        route('space/RedArchive',fittings,['shore_projector'],'silence_keeper')
        route('space/ShoreReply',fittings+[j('shore_projector')],['station_zero_chart'],'play_intercept')
        for cost,reward in [('reed_flatbread','miniature_canal_pump'),('glass_fig','horizon_capstone'),
                            ('indigo_sailcloth','surveyor_mantle'),('madder_sailcloth','surveyor_wrap')]:
            route('space/MarketPrize',[j(cost)],[reward],'glass_market')
        for cost,reward in [('helix_fig','stage_saucer'),('sunwheel_tart','returning_saucer'),('glass_fig','hover_freight_cart')]:
            route('space/MarketPrize',reels+[j(cost)],[reward],'glazier_after_three_original_films')
    # The Moon is reached by flight. Keep world-dependent finds in the
    # evidence pass so ordinary crafting alone cannot bootstrap a lunar farm.
    if j('wayfarer_lander') in items:
        route('space/Suit', [j('eva_air_cylinder')], ['eva_full_cylinder'], 'fill_in_overworld_air')
        found(['lunar_regolith', 'lunar_basalt'], 'space/Lander',
              'Travel to the Moon with the Wayfarer and mine the surface or underlying rock.')
        found(['choir_ashlar', 'choir_pavers', 'lunaryan_ivory', 'choir_inlay',
               'choir_fresco', 'bellmarket_star_glass', 'choir_cantor'], 'space/ChoirField',
              'Recover masonry from a generated listening court on the Moon.')
        found(['bellmarket_reliquary'], 'space/LunarChoir',
              'Repeat the four notes at a listening court. Each player can claim once per site.')
        for tale in ('choir', 'market', 'signal'):
            route('space/LunarArchive', [j('lunar_selenite'), j('archive_seal'), j('choir_cantor')],
                  ['lunar_' + tale + '_music_box'], 'record_matching_lower_archive')
        route('space/MoonDairy', [j('curd_cap'), j('lunar_regolith')], ['moon_curd'], 'harvest_lit_mature_cap')
        route('space/MoonDairy', [j('crescent_cream_wheel'), j('bellmarket_star_glass')],
              ['sunward_gold_wheel'], 'age_uncut_wheel')
        for cheese in ('crescent_cream', 'sunward_gold'):
            route('space/MoonDairy', [j(cheese + '_wheel')], [cheese + '_wedge'], 'serve_wedge')
    if j('bellmarket_lift') in items:
        # These are actual blocks recoverable from a generated street. Quest
        # actions below require the original site even if a fixture is moved.
        towns = ('bellmarket', 'milkglass', 'closed_gate')
        found([town + '_' + part for town in towns for part in ('crest', 'lift', 'awning', 'rose_glass')]
              + ['guild_floor', 'split_carillon', 'inspection_east', 'inspection_west',
                 'inspection_south', 'customs_ledger', 'milkglass_tasting_desk'],
              'space/LunarPlan', 'Recover one of the fixtures in a generated lunar guild district.')
        if j('bell_willow_log') in items:
            for wood,harvest,flower in [('bell_willow','chiming_seed','tide_blossom'),
                                        ('milkglass_pear','moon_pear','cream_star'),
                                        ('rift_spire','ember_resin','rift_saffron')]:
                found([wood+'_sapling',flower], 'space/LunarPlan', 'Gather the local cutting and flower beside a district orchard.')
                route('space/LunarGrove', [j(wood+'_sapling'),j('lunar_regolith')],
                      [wood+'_log',wood+'_leaves',harvest], 'grow_and_harvest')
                for form in ('_log','_wood'):
                    route('space/LunarTimber', [j(wood+form)], ['stripped_'+wood+form], 'strip_with_axe')
            found(['silverbee_hollow'], 'space/MilkglassPlan', 'Move an occupied hollow from a pear orchard.')
            route('space/OrchardApiary', [j('silverbee_hollow'),j('silver_clover_bed')],
                  ['silver_comb'], 'let_workers_return_then_harvest')
        if j('canal_mussel_basket') in items:
            route('space/Lunaryan', [j('bellmarket_lift'), j('lunar_selenite')],
                  ['canal_mussel_basket', 'bellwater_mussel'], 'bellmarket_dairy_trade')
            route('space/Lunaryan', [j('bellmarket_lift'),j('lunar_selenite')],
                  ['bell_willow_market_skiff'], 'shell_keeper_trade')
            route('space/Bellwater', [j('canal_mussel_basket'),j('bellwater_mussel'),'minecraft:water_bucket'],
                  ['bellwater_mussel','bellwater_nacre'], 'grow_in_open_water_and_harvest')
        route('space/Lunaryan', [j('bellmarket_lift'), j('lunar_selenite')],
              [town + '_chart' for town in towns] + ['porters_cylinder_rack', 'chart_keepers_desk_set',
              'harbour_air_sign', 'crescent_chime', 'star_chime_door', 'tide_chime_door',
              'crescent_chime_door'], 'trade_at_bellmarket')
        route('space/Bellmarket', [j('bellmarket_lift'), j('split_carillon')],
              ['cracked_bell_fragment'], 'inspect_south_bell')
        route('space/Bellmarket', [j('bellmarket_lift'), j('cracked_bell_fragment')],
              ['bell_moth_cocoon'], 'mend_and_answer_backwards')
        route('space/Lunaryan', [j('milkglass_lift'), j('lunar_selenite')],
              ['moon_calf_carrier', 'milkglass_culture', 'silver_clover_bed'], 'trade_with_herder')
        route('space/Milkglass', [j('silver_clover_bed')], ['silver_clover'], 'harvest_lit_clover')
        route('space/MoonCow', [j('milkglass_lift'), j('moon_milk_can')], ['filled_moon_milk_can'], 'milk_adult')
        route('space/Creamery', [j('milkglass_vat'), j('filled_moon_milk_can'), j('milkglass_culture')],
              ['drained_moon_curds'], 'culture_and_drain')
        route('space/Creamery', [j('milkglass_cheesecloth'), j('drained_moon_curds')],
              ['milkglass_cloud_cheese'], 'hang_curds')
        route('space/MoonDairy', [j('rose_rind_wheel')], ['rose_rind_wedge'], 'cut_rose_rind')
        route('space/Creamery', [j('lunar_cheese_press'), j('drained_moon_curds')],
              ['crescent_cream_wheel'], 'press')
        for cheese in ('crater_swiss', 'eclipse_blue'):
            route('space/Creamery', [j('lunar_aging_rack'), j('crescent_cream_wheel')],
                  [cheese + '_wheel'], 'age_' + cheese)
            route('space/MoonDairy', [j(cheese + '_wheel')], [cheese + '_wedge'], 'serve_wedge')
        route('space/Lunaryan', [j('milkglass_lift'), j('eclipse_blue_wheel')], ['moon_calf_plush'], 'trade_blue')
        route('space/MoonSupper', [j('crater_swiss_fondue')], ['swiss_fondue_plate'], 'serve_fondue')
        fair = [j('milkglass_lift'), j('milkglass_tasting_desk')]
        wedges = [j(x + '_wedge') for x in ('crescent_cream', 'crater_swiss', 'eclipse_blue', 'sunward_gold')]
        route('space/CheeseFair', fair + wedges, ['four_moons_rosette'], 'enter_all_four')
        for wedge in wedges:
            route('space/CheeseFair', fair + [wedge], ['milkglass_prize_cabinet'], 'enter_when_featured')
        for prize,meal in [('earthrise_clock','silver_clover'), ('orbital_observation_chair','crescent_cream_toast'),
                           ('guild_orrery','crater_swiss_fondue')]:
            route('space/MarketOrders', [j('milkglass_lift'), j('lunar_market_cart'), j(meal),
                  j('crescent_cream_wedge' if prize=='earthrise_clock' else 'crescent_cream_wheel')],
                  [prize], 'fill_order_on_matching_market_day')
        seals = [j('closed_gate_lift'), j('inspection_east'), j('inspection_west'), j('inspection_south')]
        route('space/Quarantine', seals + [j('customs_ledger')], ['eclipse_beacon', 'quarantine_dispatch',
              'customs_reserve'], 'claim_after_inspection')
        route('space/GateKeeper', seals, ['gatekeeper_effigy', 'eclipse_vault_door', 'tide_trial_tile',
              'star_trial_tile', 'crescent_trial_tile'], 'complete_five_signs')
        if j('undertone_stone') in items:
            found(['encounter:jugcraft:choir_foundry'], 'space/InvertedChoir',
                  'At a lunar Closed Gate with an Inverted Choir, use the Undertone Foundry in the west '
                  'belfry loft with an empty hand, once per visitor per site.')
            route('space/InvertedChoir', [flight, 'encounter:jugcraft:choir_foundry'],
                  ['undertone_stone'], 'salvage_undertone_foundry')
        if j('inverted_skyline') in items:
            found(['encounter:jugcraft:bell_below'], 'space/InvertedChoir',
                  'At a lunar Closed Gate with an Inverted Choir, challenge The Bell Below at the rostrum. '
                  'The first win per visitor per hall grants a display. Collect it at the rostrum if inventory was full.')
            route('space/InvertedChoir', [flight, 'encounter:jugcraft:bell_below'],
                  ['inverted_skyline'], 'defeat_bell_below')
    # The filled cup comes from using the empty vessel. The dispenser needs a refill.
    if j('milkglass_water') in items:
        route('agriculture/CreamKitchen', [j('milkglass_cup'), j('milkglass_sink')],
              ['milkglass_water'], 'fill_cup_at_sink')
        route('agriculture/CreamKitchen', [j('milkglass_cup'), j('milkglass_dispenser'), 'minecraft:water_bucket'],
              ['milkglass_water'], 'fill_cup_at_dispenser')
    # Conditional awards belong in the evidence graph. A brush, desk or
    # basin alone does not guarantee an animal gift, prize or meteor sample.
    for gift, animal in [('winter_velvet', 'reindeer'), ('hearth_fleece', 'hedgehog'),
                         ('sunny_down', 'duck'), ('pearl_flake', 'snail')]:
        found(['fair_' + gift], 'lineage/StableCare',
              'Crouch and brush a bred adult ' + animal + ' with the matching lineage gift once its coat is ready.')
    for trait in ('fertility', 'hardiness', 'vigour', 'yield'):
        found(['fair_' + trait + '_rosette'], 'agriculture/WinterFair',
              'Enter an eligible adult scoring at least six in ' + trait + ' at the fair desk.')
    found(['fair_champion'], 'agriculture/WinterFair',
          'Enter an eligible adult scoring at least eight in every trait at the fair desk.')
    for shower in ('crown', 'petal', 'sail', 'pine', 'eclipse', 'ember', 'drift', 'twin'):
        found(['starfall_sample_' + shower], 'concordance/sky/FallingStars',
              'Catch the ' + shower + ' shower at an open-sky Starfall Basin on its matching Overworld night.')
    found(['starfall_iron', 'starfall_glass'], 'concordance/sky/FallingStars',
          'Awarded alongside a successful nightly catch at a Starfall Basin.')
    found(['krampus_long_night_crown', 'krampus_aurora_bridle', 'krampus_throne'], 'krampus/WinterCourt',
          'Dropped by the crowned Winter Court boss.')
    found(['krampus_' + crew + '_colors' for crew in ('choir', 'runners', 'stars', 'tins')],
          'krampus/WinterCourt', 'A Winter Court patrol captain drops the standard of its own crew.')
    # A signed book is one concrete route through the wrapping counter. The output is addressed
    # to a second player and the original book is kept by the parcel ledger until collection.
    route('town/WinterGiftPost', ['jugcraft:winter_wrapping_counter','minecraft:written_book'],
          ['addressed_winter_gift'], 'wrap_for_another_player')
    route('town/FrontierNeighbors', ['minecraft:copper_ingot'], ['goblin_pressure_gauge'], 'freight_mechanic_exchange')
    route('town/FrontierNeighbors', ['jugcraft:goblin_pressure_gauge'], ['sealed_airfreight_crate'], 'freight_pilot_exchange')
    shop_file = data / 'town/shops.json'
    for shop_id, shop in read(shop_file)['shops'].items():
        if not shop_id.startswith('deepstead_') and shop_id not in {'western_tailor', 'square_haberdasher'}:
            continue
        for offer in shop['sells']:
            evidence[offer['item']].append(dict(kind='town_merchant',source=shop_file.relative_to(root).as_posix(),
                note=f"{shop['name']} sells {offer['count']} for {offer['price']} Jugs at the installed town shop."))
    def ref(v):
        if isinstance(v, list): return [ref(x) for x in v]
        if isinstance(v, dict):
            return ('#'+v['tag']) if 'tag' in v else v.get('item', v.get('id', v.get('block', v.get('name'))))
        return v
    def block_ref(v):
        value=ref(v)
        if value in ('minecraft:water','minecraft:lava'): return value+'_bucket'
        if value.startswith('#jugcraft:'):
            tag=data/'tags/block'/(value.split(':',1)[1]+'.json')
            if tag.exists(): return [block_ref(x) for x in read(tag)['values']]
        return value
    def outs(v):
        if isinstance(v,list): return [ref(x) for x in v]
        return [ref(v)]
    colors = ('white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black').split()
    found(['jugtania_'+c+'_mystical_flower' for c in colors], 'botany/BotanicalFlowers',
          'Natural feature places mystical flowers in eligible Overworld biomes; Floral Fertilizer also grows them.')
    for c in colors:
        route('botany/BotanicalFlowers', ['jugcraft:jugtania_'+c+'_mystical_flower','minecraft:bone_meal'], ['jugtania_'+c+'_double_flower'], 'bonemeal_mystical_flower')
    stations = {'mana_infusion':'mana_pool', 'petal_apothecary':'apothecary_default',
                'pure_daisy':'pure_daisy', 'state_copying_pure_daisy':'pure_daisy',
                'runic_altar':'runic_altar', 'terra_plate':'terra_plate', 'elven_trade':'alfheim_portal',
                'orechid':'orechid', 'orechid_ignem':'orechid_ignem', 'marimorphosis':'marimorphosis'}
    for p in sorted((data/'jugtania_recipe').rglob('*.json')):
        d=read(p); typ=d['type']
        if typ == 'brew':
            for vessel in ('vial','flask'):
                edge(p.relative_to(root).as_posix(), 'botanical_brew',
                     [ref(x) for x in d['ingredients']]+['jugcraft:jugtania_'+vessel,'jugcraft:jugtania_brewery','jugcraft:jugtania_endoflame','jugcraft:jugtania_mana_spreader'],
                     ['jugcraft:jugtania_brew_'+vessel])
            continue
        if typ not in stations: raise ValueError('Unaudited botanical recipe '+typ)
        inputs=[ref(x) for x in d.get('ingredients',[])]
        if 'input' in d: inputs.append(ref(d['input']) if typ=='mana_infusion' else block_ref(d['input']))
        inputs.append('jugcraft:jugtania_'+stations[typ])
        if 'reagent' in d: inputs += [ref(d['reagent']), 'minecraft:water_bucket']
        if 'catalyst' in d: inputs.append(ref(d['catalyst']))
        if d.get('mana',0) or typ in ('elven_trade','orechid','orechid_ignem'):
            inputs += ['jugcraft:jugtania_endoflame','jugcraft:jugtania_mana_spreader']
        if typ == 'runic_altar': inputs.append('jugcraft:jugtania_livingrock')
        if typ == 'terra_plate': inputs += ['jugcraft:jugtania_livingrock','minecraft:lapis_block']
        if typ == 'elven_trade': inputs += ['jugcraft:jugtania_natura_pylon','jugcraft:jugtania_mana_pool','jugcraft:jugtania_glimmering_livingwood']
        # Block transformations can produce non-item states such as flowing water;
        # they are not collectible item sources in this graph.
        outputs=[o for o in outs(d.get('output',d.get('result'))) if o in items or o.startswith('minecraft:') and o not in ('minecraft:water','minecraft:lava','minecraft:air')]
        if outputs: edge(p.relative_to(root).as_posix(), 'botanical_'+typ, inputs, outputs)
    for p in sorted((data/'arcane_ritual').glob('*.json')):
        d=read(p); result=d['result'].get('result_item')
        outputs = outs(result) if result else ['jugcraft:forbidden_hephaestus_forge_tier_'+str(d['result']['result_tier'])]
        inputs=[ref(d['main_ingredient'])]+[ref(x['ingredient']) for x in d['inputs']]
        inputs += ['jugcraft:forbidden_hephaestus_forge_tier_'+str(d.get('forge_tier',1)), 'jugcraft:forbidden_darkstone_pedestal', '#jugcraft:forbidden_blacksmith_gavel']
        needs=d.get('enhancers',[])
        inputs += needs if isinstance(needs,list) else [needs]
        for essence, item in {'aureal':'forbidden_aureal_bottle','souls':'forbidden_soul','blood':'forbidden_blood_test_tube','experience':'minecraft:experience_bottle'}.items():
            if d.get('essences',{}).get(essence,0): inputs.append(j(item))
        edge(p.relative_to(root).as_posix(), 'arcane_ritual', inputs, outputs)
    for p in sorted((data/'arcane_combustion').glob('*.json')):
        d=read(p); ingredients=d['ingredients']
        inputs=[ref(ingredients['first']),ref(ingredients['second'])] if 'first' in ingredients else [ref(ingredients)]
        inputs += ['jugcraft:forbidden_clibano_core','jugcraft:forbidden_polished_darkstone','jugcraft:forbidden_polished_darkstone_bricks','jugcraft:forbidden_mundabitur_dust','minecraft:coal']
        if d.get('enhancer'): inputs.append(d['enhancer'])
        if d['fire_type'] in ('soul_fire','enchanted_fire'):
            inputs.append('#jugcraft:forbidden_clibano_creates_'+d['fire_type'])
        edge(p.relative_to(root).as_posix(), 'arcane_combustion', inputs, outs(d['result']))
    aquatic=read(res/'jugcraft/newest_aquatic.json')
    for fish in aquatic['fish']:
        name='aquatic_'+fish['name']
        route('aquatic/OwnerAquaculture', ['jugcraft:'+name,'minecraft:water_bucket'], [name+'_bucket'], 'bucket_live_naturally_spawning_fish')
        if fish.get('fillets',0) <= 0: continue
        route('aquatic/OwnerFilletRecipe', ['jugcraft:'+name,'jugcraft:aquatic_wooden_fillet_knife'], ['aquatic_fish_fillet_raw'], 'fillet_fish_with_knife')
    route('arcane/ArcaneDust', ['minecraft:smithing_table','jugcraft:forbidden_arcane_crystal_dust','jugcraft:forbidden_gilded_chiseled_polished_darkstone','jugcraft:forbidden_chiseled_arcane_polished_darkstone','jugcraft:forbidden_polished_darkstone'], ['forbidden_hephaestus_forge_tier_1'], 'form_complete_darkstone_forge_base')
    route('arcane/ArcaneEssences', ['minecraft:soul_sand','jugcraft:forbidden_soul_extractor'], ['forbidden_soul','forbidden_soulless_sand'], 'extract_soul_from_soul_sand')
    route('arcane/ArcaneEssences', ['jugcraft:forbidden_test_tube','minecraft:iron_sword'], ['forbidden_blood_test_tube'], 'collect_blood_from_valid_melee_target')
    route('arcane/ArcaneAurealRecipe', ['jugcraft:forbidden_arcane_crystal_dust','minecraft:potion','minecraft:ghast_tear','minecraft:glowstone_dust'], ['forbidden_aureal_bottle'], 'craft_with_strong_regeneration_potion')
    route('menagerie/OwnerAmendmentCauldrons', ['minecraft:cauldron','minecraft:water_bucket','minecraft:red_dye','minecraft:glass_bottle'], ['amends_dye_bottle'], 'bottle_dyed_cauldron_water')
    route('building/OwnerTwigsWorld', ['minecraft:oak_leaves'], ['twigworks_twig'], 'natural_leaf_stick_drop_conversion')
    route('building/OwnerTwigsWorld', ['minecraft:gravel'], ['twigworks_pebble'], 'gravel_bonus_drop')
    route('building/OwnerTwigsWorld', ['minecraft:bamboo'], ['twigworks_bamboo_leaves'], 'bamboo_bonus_drop')
    found(['twigworks_'+n+'_seashell' for n in ('opaline','tangerine','roseate','bronzed')], 'building/OwnerTwigsWorld', 'Registered natural seashell patches place weighted shell variants.')
    found(['ribbits_giant_lilypad'], 'ribbits/RibbitWorld', 'Registered swamp vegetation feature places giant lilypads on water.')
    route('ribbits/Ribbit', ['minecraft:emerald'], ['ribbits_mossy_oak_planks'], 'trade_with_naturally_generated_ribbit_merchant')
    route('arcane/ArcaneGrowth', ['jugcraft:forbidden_growing_edelwood','minecraft:bone_meal'], ['forbidden_edelwood_log','forbidden_carved_edelwood_log','forbidden_edelwood_branch'], 'grow_edelwood')
    route('arcane/ArcaneGrowth', ['jugcraft:forbidden_fungyss','minecraft:bone_meal'], ['forbidden_fungyss_stem','forbidden_fungyss_block'], 'grow_fungyss')
    route('arcane/EdelwoodBlocks', ['jugcraft:forbidden_edelwood_log','minecraft:glass_bottle'], ['forbidden_edelwood_oil'], 'bottle_regenerating_oil_from_edelwood')
    route('arcane/ArcaneJar', ['jugcraft:forbidden_utrem_jar','jugcraft:forbidden_aureal_bottle'], ['forbidden_essence_utrem_jar'], 'fill_jar_and_sneak_collect')
    route('aquatic/OwnerWormFarm', ['jugcraft:aquatic_worm_farm','minecraft:wheat_seeds'], ['aquatic_worm'], 'compost_and_harvest_bait')
    for name in ('infinite_fruit','king_key','flugel_eye','thor_ring','odin_ring','loki_ring'):
        route('botany/BotanicalRelics', ['jugcraft:jugtania_dice'], ['jugtania_'+name], 'roll_bound_dice_for_uncollected_relic')
    route('botany/BotanicalWaterBowl', ['minecraft:bowl','minecraft:water_bucket'], ['jugtania_water_bowl'], 'fill_bowl_from_water_source')
    route('botany/BotanicalEnderAir', ['minecraft:glass_bottle'], ['jugtania_ender_air_bottle'], 'fill_bottle_in_the_end')
    for name in ('dry','golden','vivid','scorched','infused','mutated'):
        route('botany/BotanicalLandscaping', ['jugcraft:jugtania_'+name+'_seeds','minecraft:grass_block'], ['jugtania_'+name+'_grass'], 'plant_pasture_seeds')
    route('botany/BotanicalCacophonium', ['jugcraft:jugtania_cacophonium','minecraft:note_block'], ['jugtania_cacophonium_block'], 'attach_mob_sound_instrument_to_note_block')
    route('botany/BotanicalEnchanter', ['minecraft:lapis_block','minecraft:obsidian','jugcraft:jugtania_mana_pylon','jugcraft:jugtania_white_mystical_flower','jugcraft:jugtania_twig_wand'], ['jugtania_enchanter'], 'form_complete_botanical_enchanter')
    route('ribbits/Ribbit', ['minecraft:emerald'], ['ribbits_maraca'], 'buy_from_ribbit_merchant')
    found(['wilds_elokosa_paw_'+phase for phase in ('full','gibbous','half','crescent','new')], 'wilds/WildElokosa', 'Elokosa death reward depends on moon phase; looting affects the drop chance.')
    found(['wilds_ice_crystal','wilds_music_disc_petiole'], 'wilds/WildFrostmaw', 'Defeat a crystal-carrying Frostmaw for its crystal, or one without its crystal during rain for the disc.')
    route('wilds/WildGrottol', ['minecraft:diamond_pickaxe','minecraft:enchanted_book','minecraft:anvil'], ['wilds_captured_grottol'], 'capture_natural_grottol_using_silk_touch')
    for sand in ('sand','red_sand'):
        route('wilds/WildRakedSand', ['minecraft:'+sand,'jugcraft:wilds_sand_rake'], ['wilds_raked_sand' if sand=='sand' else 'wilds_red_raked_sand'], 'rake_exposed_sand')
    route('arcane/ArcaneGrowth', ['jugcraft:forbidden_corrupt_soul','minecraft:oak_sapling'], ['forbidden_growing_edelwood'], 'corrupt_sapling_with_corrupt_soul')
    for wood in ('livingwood','livingwood_log','dreamwood','dreamwood_log'):
        route('botany/Jugtania', ['jugcraft:jugtania_'+wood,'minecraft:iron_axe'], ['jugtania_stripped_'+wood], 'strip_with_axe')
    for wood in ('aurum_log','aurum_wood'):
        route('arcane/ForbiddenArcane', ['jugcraft:forbidden_'+wood,'minecraft:iron_axe'], ['forbidden_stripped_'+wood], 'strip_with_axe')
    route('arcane/ArcaneBlackHole', ['jugcraft:forbidden_dark_matter','jugcraft:forbidden_corrupti_dust','minecraft:experience_bottle'], ['forbidden_xpetrified_orb'], 'form_black_hole_and_collect_91_experience')
    route('arcane/ArcaneDust', ['jugcraft:forbidden_mundabitur_dust','jugcraft:forbidden_arcane_polished_darkstone','jugcraft:forbidden_arcane_crystal_block'], ['forbidden_arcane_crystal_obelisk'], 'form_three_block_obelisk')
    route('arcane/ArcaneMixture', ['jugcraft:forbidden_darkstone_pedestal','jugcraft:forbidden_ferrognetic_mixture'], ['forbidden_magnetized_darkstone_pedestal'], 'magnetize_pedestal')
    for liquid in ('water','lava','milk','powder_snow'):
        route('arcane/ArcaneBuckets', ['jugcraft:forbidden_edelwood_bucket','minecraft:'+liquid+'_bucket'], ['forbidden_edelwood_'+liquid+'_bucket'], 'fill_edelwood_bucket_from_source_or_animal')
    route('botany/BotanicalThrownTools', ['jugcraft:jugtania_vine_ball'], ['jugtania_solid_vine'], 'throw_vine_ball_against_supported_wall')
    found(['supps_barnacles'], 'menagerie/OwnerBarnaclePatch', 'Registered ocean and beach features place barnacles.')
    route('menagerie/OwnerSupplementaries', ['minecraft:gravel','minecraft:iron_hoe'], ['supps_raked_gravel'], 'hoe_exposed_gravel')
    route('menagerie/OwnerSupplementTerrain', ['minecraft:basalt','jugcraft:supps_ash'], ['supps_ashen_basalt'], 'fall_ash_onto_basalt')
    route('arcane/ArcaneGrowth', ['jugcraft:forbidden_arcane_bone_meal','minecraft:farmland'], ['forbidden_magical_farmland'], 'enrich_farmland')
    route('aquatic/OwnerNeptunium', ['jugcraft:aquatic_neptunium_hoe','minecraft:dirt'], ['aquatic_farmland'], 'till_soil_with_neptunium_hoe')
    route('wilds/WildGroveTrades', ['minecraft:gold_ingot'], ['wilds_clawed_log'], 'trade_at_generated_grove')
    found(['supps_wild_flax'], 'menagerie/OwnerSupplementFlora', 'Registered wild flax patches generate in eligible sandy habitats.')
    route('menagerie/OwnerSupplementFlax', ['jugcraft:supps_flax_seeds','minecraft:farmland'], ['supps_flax'], 'grow_and_harvest_mature_flax')
    route('menagerie/OwnerRopeArrow', ['minecraft:arrow','jugcraft:supps_rope'], ['supps_rope_arrow'], 'craft_paid_rope_ammunition')
    found(['supps_music_disc_heave_ho','supps_dragon_banner_pattern'], 'menagerie/OwnerSupplementTreasures', 'Native loot injections add the disc to shipwreck treasure and the banner pattern to End city treasure.')
    found(['supps_enderman_head','supps_spider_head'], 'menagerie/OwnerMobHeads', 'Charged creeper kills of the matching mobs award their heads.')
    for before,after in (('obsidian','cracked_obsidian'),('cracked_obsidian','fragmented_obsidian'),('fragmented_obsidian','fading_obsidian')):
        route('arcane/ArcaneSkulls', ['jugcraft:forbidden_'+before+'_skull'], ['forbidden_'+after+'_skull'], 'wear_skull_until_fire_protection_degrades')
    route('botany/BotanicalTreasures', ['jugcraft:jugtania_overgrowth_seed','minecraft:grass_block'], ['jugtania_enchanted_soil'], 'transform_soil_in_world_not_a_collectible_drop')
    exclusions = {'jugcraft:wilds_grant_suns_blessing': 'Creative/operator grant token; ordinary survival blessing is awarded by the Umvuthi encounter, not this item.'}
    for name in ('chest','trapped_chest','barrel','shulker_box','copper_chest','exposed_copper_chest','weathered_copper_chest','oxidized_copper_chest','decorated_pot','suspicious_sand','suspicious_gravel','inventory','item_frame','minecart'):
        exclusions[j('personal_loot_'+name)] = 'Structure/operator personal-loot container; deliberately empty block drops and no survival loot-generator recipe (tools/newest_loot.py).'
    exclusions[j('jugtania_infrangible_platform')] = 'Creative-only unbreakable platform; BotanicalPlatforms requires infinite materials to edit it.'
    exclusions[j('packworks_survival_infinity_upgrade')] = 'No survival acquisition under the owner server economy policy. OwnerBackpackInfinity requires the disabled-by-default backpacks.survival_infinity option; no recipe is supplied or enabled by this repair.'
    for name in ('jugtania_creative_pool','jugtania_corporea_spark_creative','packworks_infinity_upgrade'):
        exclusions[j(name)] = 'Creative/operator-only resource; not a survival unlock.'
    return exclusions
