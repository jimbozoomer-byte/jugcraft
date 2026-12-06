"""Two connected discoveries in the existing lower level, below the public court."""


def furnish(at,mc,prop,stand):
    # The main viewing lane runs down x42, opposite the Hand. Keep both
    # access corridors open and the old working anvil and furnace in place.
    mc(47,17,30,"soul_campfire",facing="north",lit=False,signal_fire=False,waterlogged=False)
    for x in range(39,46):
        for y in range(18,22):
            mc(x,y,27,"polished_blackstone_bricks" if x in (39,45) else "bricks")
        mc(x,21,28,"polished_blackstone_stairs",facing="north",half="top",shape="straight",waterlogged=False)
        if x in (40,44):
            mc(x,19,27,"ochre_froglight",axis="z")
            mc(x,20,27,"cut_copper")
    for x,name in enumerate(("vessel","dust","star"),41):
        mc(x,19,27,"air")
        prop(x,19,27,"cast_"+name,"south")
    mc(42,18,26,"ochre_froglight",axis="z")
    mc(42,18,27,"air")
    prop(42,18,27,"kiln_arch","south")
    for x,name in enumerate(("foot_bellows","glass_hearth","star_mould"),41):
        mc(x,17,31,"polished_blackstone")
        prop(x,18,31,name,"south")
    for x in (40,44):
        mc(x,17,31,"chiseled_polished_blackstone")
        for y in range(18,22):prop(x,y,31,"fire_flue","south")
        mc(x,22,31,"bricks")
    for x in range(41,44):
        mc(x,21,31,"polished_blackstone")
        mc(x,22,31,"bricks")
    mc(42,21,30,"ochre_froglight",axis="z")
    mc(42,20,31,"lantern",hanging=True,waterlogged=False)
    for x in (41,43):
        mc(x,20,31,"polished_blackstone_stairs",facing="west" if x==41 else "east",half="top",shape="straight",waterlogged=False)
    for x,k in ((40,"blanks"),(44,"glass_scale")):stand(x,17,28,k,"south","annealer")
    # Read the recipe frieze across the lintel from the working side.
    for x,k in zip((43,42,41),("vessel","dust","star")):
        mc(x,21,31,"air")
        prop(x,21,31,"cast_"+k,"south")
    for x in (40,44):
        for y in (17,21):mc(x,y,31,"cut_copper")
        for y in (18,19,20):mc(x,y,29,"polished_blackstone_bricks")
        prop(x,21,29,"bottle_ember","south")
    for x in range(40,45):
        for z in (32,33,34):
            edge=x in (40,44)
            mc(x,16,z,"cut_copper" if edge or z==34 else "polished_blackstone_bricks")
    for x,f in ((36,"east"),(50,"west")):
        for z in range(30,37):
            for y in range(17,22):
                if x==50 and 32<=z<=34 and y<21:continue
                if z in (30,36):
                    mc(x,y,z,"polished_basalt",axis="y")
                elif y in (17,21):
                    mc(x,y,z,"polished_blackstone_bricks")
                elif z==33 and y==19:mc(x,y,z,"ochre_froglight",axis="x")
                elif y==19:mc(x,y,z,"waxed_cut_copper")
                else:mc(x,y,z,"bricks")
        for z in (30,36):
            mc(x,18,z,"cut_copper")
            mc(x,20,z,"chiseled_polished_blackstone")
        for z,k in ((31,"cullet"),(35,"blanks")):
            stand(x+(1 if x==36 else -1),17,z,k,f,"annealer")
    stand(39,17,32,"glass_guide","south","map_drawers")
    stand(45,17,32,"cullet","south","map_drawers")
    prop(38,17,30,"sand_bin","east")
    prop(46,17,30,"quench","west")
    prop(38,17,31,"gathering_rods","east")
    for x,k in zip((39,40,46,47),("dawn","tide","dusk","ember")):
        mc(x,17,35,"chiseled_deepslate")
        prop(x,18,35,"bottle_"+k,"north")
        mc(x,16,34,"polished_deepslate")
        prop(x,16,34,"furnace_tile","north",replace="polished_deepslate")
    for x in (38,48):
        for z in (32,34):mc(x,16,z,"cut_copper")
        mc(x,16,33,"ochre_froglight",axis="y")
        mc(x,17,33,"iron_trapdoor",facing="north",half="bottom",open=False,powered=False,waterlogged=False)

    # A forgotten survey in the corridor to the lab. The bottle-blue light
    # recurs on both sides of the little refuge so the route reads in reverse.
    for x in range(53,59):
        mc(x,16,31,"polished_deepslate")
        mc(x,21,31,"chiseled_deepslate")
    for x in range(53,59):
        for y in range(17,22):
            mc(x,y,30,"deepslate_tiles" if x in (53,58) or y in (17,21) else "cyan_terracotta")
        if x in (53,58):
            for y in range(18,21):mc(x,y,30,"polished_basalt",axis="y")
            mc(x,20,31,"stone_brick_stairs",facing="north",half="top",shape="straight",waterlogged=False)
        else:
            mc(x,20,30,"waxed_oxidized_cut_copper")
            mc(x,21,31,"dark_oak_log",axis="x")
        if x in (54,57):
            mc(x,20,31,"lantern",hanging=True,waterlogged=False)
            mc(x,18,30,"chiseled_tuff_bricks")
        if x in (55,56):
            mc(x,19,30,"ochre_froglight",axis="z")
            mc(x,19,31,"iron_bars",east=True,west=True,north=False,south=False,waterlogged=False)
    stand(55,17,31,"lost_surveyor","south","bunk_locker")
    stand(56,17,31,"survey_map","south","bunk_locker")
    prop(54,17,31,"way_light","south")
    prop(57,17,31,"heavy_pack","south")
    prop(58,17,31,"safety_rope","south")
    for x,z,f in ((58,33,"east"),(80,33,"east"),(86,33,"south"),(87,37,"west")):
        mc(x,16,z,"polished_deepslate")
        prop(x,16,z,"path_inlay",f,replace="polished_deepslate")

    # Excavate only solid foundation, leaving a continuous exterior skin.
    for x in range(80,86):
        for z in range(37,45):
            for y in range(17,21):
                if at(x,y,z) not in ("minecraft:stone_bricks","minecraft:cracked_stone_bricks"):
                    raise ValueError(("unexpected refuge cell",x,y,z,at(x,y,z)))
                mc(x,y,z,"air")
            mc(x,16,z,"spruce_planks")
            mc(x,21,z,"dark_oak_planks")
    for x,z,f in ((86,38,"east"),(79,43,"west")):
        for y in (17,18):
            mc(x,y,z,"air")
            prop(x,y,z,"quiet_wall",f)
        mc(x,19,z,"chiseled_stone_bricks")
    for z in (37,40,44):
        for x in range(80,86):mc(x,20,z,"stripped_dark_oak_log",axis="x")
        for x in (80,85):
            for y in range(17,20):mc(x,y,z,"stripped_dark_oak_log",axis="y")
        mc(83,19,z,"lantern",hanging=True,waterlogged=False)
    # Small framed panels and a timber dado soften the rough stone shelter.
    for x in range(81,85):
        for y in (17,18,19,20):
            mc(x,y,36,"spruce_planks" if y in (17,20) else "cyan_terracotta")
        if x in (82,83):mc(x,19,36,"waxed_oxidized_chiseled_copper")
    for z in (38,39,41,42):
        for y in (17,18,19):
            mc(79,y,z,"spruce_planks" if y==17 else "dark_oak_planks")
    for x,k in enumerate(("field_tea","refuge_log","route_board","way_light"),81):
        stand(x,17,37,k,"south","bunk_locker")
    for z in (38,41):prop(80,17,z,"travelling_cot","east")
    prop(80,17,39,"heavy_pack","east")
    prop(80,17,42,"rations","east")
    stand(85,17,41,"sample_case","west","map_drawers")
    prop(85,17,42,"safety_rope","west")
    prop(84,17,44,"trail_stove")
    stand(83,17,44,"field_kettle","north","bunk_locker")
    prop(81,17,44,"way_light")
    for z in range(38,44):
        for x in (82,83):mc(x,17,z,"cyan_carpet" if z in (39,42) else "green_carpet")
