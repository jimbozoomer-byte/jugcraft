"""Archmage's study. Keep the central aisle open all the way to the instruments."""

def furnish_sky(at,mc,prop,stand):
    def stone(x,z,sign,old):
        if at(x,49,z)=="minecraft:air":mc(x,49,z,"dark_oak_planks")
        prop(x,50,z,"inlay_"+sign,"east" if sign=="crown" else "south",replace=old)

    stone(74,36,"crown","moss_block")
    prop(74,51,36,"garden_sight","west")
    prop(74,51,35,"star_flower","west")
    prop(74,51,37,"star_flower","west")
    stand(76,51,35,"moon_mister","west")
    stand(76,51,36,"seed_chest","west")
    mc(75,51,36,"polished_deepslate")
    prop(75,52,36,"glass_crown","west")
    mc(75,53,36,"dark_oak_slab",type="bottom",waterlogged=False)

    # Three framed panels, stepped shoulders and a projecting canopy over each side bench.
    for x in range(64,73):
        d=abs(x-68)
        top=56-max(0,d-1)
        for y in range(51,top+1):
            if at(x,y,47)!="minecraft:air":raise ValueError(("sky arch",x,y,at(x,y,47)))
            if d<=1 and y==54:prop(x,y,47,"glass_"+("sail","hare","fir")[x-67])
            elif y==top or d in (2,4):mc(x,y,47,"stripped_dark_oak_log",axis="x" if y==top else "y")
            else:mc(x,y,47,"blue_terracotta" if y>52 else "dark_oak_planks")
        if d in (2,4):
            mc(x,51,46,"polished_deepslate")
            for y in range(52,top):mc(x,y,46,"stripped_dark_oak_log",axis="y")
            mc(x,top,46,"chiseled_polished_blackstone")
        if d==3:
            mc(x,top,46,"dark_oak_planks")
            prop(x,top-1,46,"night_mobile")
        if d<2:
            mc(x,top,46,"dark_oak_planks")
            stand(x,51,46,"sky_plate","north","map_drawers")
            stone(x,44,("sail","hare","fir")[x-67],"polished_diorite")
    for x in (66,70):
        mc(x,54,45,"dark_oak_planks")
        mc(x,53,45,"lantern",hanging=True,waterlogged=False)
    for x in (67,69):
        mc(x,55,47,"chiseled_polished_blackstone")
    mc(68,55,47,"pearlescent_froglight",axis="z")
    stand(65,51,46,"meteor","north")
    stand(71,51,46,"zenith","north")
    stand(66,51,45,"sky_ledger","north")
    for x in (64,72):prop(x,51,45,"star_flower")
