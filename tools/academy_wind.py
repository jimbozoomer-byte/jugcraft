"""Wind lecture, bridge marks and the north face of the old Augur dais."""

def furnish_wind(at,mc,prop,stand):
    for z,name in zip((152,140,130),("breath","feather","bell")):
        prop(64,25,z,"wind_"+name,"east",replace="stone_bricks")
        for offset in (-1,1):
            if at(64,26,z+offset)=="minecraft:air":
                prop(64,26,z+offset,"drift_light","east")
    stand(61,25,31,"wind_folio","east")
    stand(61,25,30,"wind_vane","east","map_drawers")

    # Frame the existing sea lantern without blocking the route around either side.
    prop(68,18,62,"augur_font")
    for x in (67,69):
        prop(x,18,62,"votives")
        prop(x,18,63,"choir_prism")
        prop(x,18,64,"still_pool")
    for x in (64,72):
        for y in range(17,22):
            mc(x,y,59,"chiseled_deepslate" if y in (17,20) else "polished_deepslate")
        mc(x,19,59,"sea_lantern")
        mc(x,21,58,"polished_deepslate")
        prop(x,20,58,"ice_pipes")
        stand(x,17,58,"shell" if x==64 else "memory_loom","north")
        for z in range(60,64):
            mc(x,16,z,"chiseled_deepslate")
        prop(x,17,62,"still_pool")
    for x in range(65,72):
        mc(x,21,59,"polished_deepslate")
        if x in (65,71):mc(x,20,59,"chiseled_deepslate")
        if x in (66,68,70):mc(x,21,59,"pearlescent_froglight",axis="x")
    for x in (66,70):
        for z in range(58,62):mc(x,16,z,"blue_glazed_terracotta",facing="west" if x==66 else "east")
