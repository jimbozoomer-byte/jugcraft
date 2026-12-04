"""The archivists' winter garden and the hand in the Midden. Local coordinates."""
from home_college import CATALOG
from retro_game_shop import state


def furnish(cells,put):
    def at(x,y,z):
        return cells.get((x,y,z),("minecraft:air",()))[0]
    def mc(x,y,z,k,**props):
        put(x,y,z,state("minecraft:"+k,**props))
    def prop(x,y,z,key,f="north",replace="bookshelf"):
        support=y+1 if key in ("night_mobile","ice_pipes") else y-1
        if at(x,y,z) not in ("minecraft:air","minecraft:"+replace) or at(x,support,z)=="minecraft:air":
            raise ValueError(("occupied or unsupported",x,y,z,key,at(x,y,z)))
        name="college_"+key
        family=CATALOG[name][-1]
        extra={"lit":key.endswith("_lamp")} if family=="fire" else {"open":False} if family=="cabinet" else {}
        if key=="lab_echo":extra["beat"]=0
        if family=="sign":extra={"sign":1 if key=="garden_sight" else 0}
        put(x,y,z,state("jugcraft:"+name,facing=f,**extra))
    def stand(x,y,z,top,f,base="writing_desk"):
        prop(x,y,z,base,f)
        prop(x,y+1,z,top,f)
    def stair(x,y,z,f):
        mc(x,y,z,"stone_brick_stairs",facing=f,half="bottom",shape="straight",waterlogged=False)

    stand(101,25,30,"folio_flight","east")
    stand(123,25,38,"folio_vespers","west")
    stand(153,25,27,"folio_lock","south")

    # Enter from the north. The passage bends under the public floor before
    # emerging on the east side of the vault. Keep both flanks of the stair solid.
    for y in (25,26):prop(112,y,45,"sliding_stack")
    for x,s in enumerate(("bell","key","wing"),111):prop(x,27,45,"seal_"+s)
    for x in range(111,117):
        for y in range(25,28):
            mc(x,y,47,"bookshelf")
            mc(x,y,46,"dark_oak_planks" if y==27 else "bookshelf")
        mc(x,28,46,"dark_oak_slab",type="bottom",waterlogged=False)
    mc(112,27,46,"shroomlight")
    for y in (25,26):mc(112,y,46,"air")
    for i in range(7):
        x,y=113+i,24-i
        stair(x,y,46,"west")
        for h in (1,2):mc(x,y+h,46,"air")
        if i in (2,5):mc(x,y+2,47,"ochre_froglight",axis="y")
    # Retain the outer plinth. A long south gallery leads around two archive
    # bays to the original gardeners' bench beneath a false night sky.
    for x in range(104,122):
        for z in range(33,48):
            if z>=45 and x<120:continue
            for y in range(18,23):
                if at(x,y,z) not in ("minecraft:stone_bricks","minecraft:cracked_stone_bricks"):
                    raise ValueError(("vault outside plinth",x,y,z,at(x,y,z)))
                mc(x,y,z,"air")
            mc(x,17,z,"polished_deepslate" if z in (33,44) or x in (104,121) else "dark_oak_planks")
            mc(x,23,z,"blue_terracotta" if 109<=x<=116 and z<=42 else "spruce_planks")
    for x in range(104,122):
        for y in range(18,23):
            for z in (33,44):
                if z==44 and x>=118:continue
                if y==22 or x%4==0:mc(x,y,z,"dark_oak_log",axis="y")
                else:mc(x,y,z,"bookshelf")
    for z in (34,38,43):
        for x in range(104,122):
            mc(x,22,z,"dark_oak_log",axis="x")
        for x in (105,119):
            for y in range(18,22):mc(x,y,z,"dark_oak_log",axis="y")
        for x in (107,117):
            mc(x,21,z,"lantern",hanging=True,waterlogged=False)
    for x in (110,114):
        for z in (36,40):
            mc(x,23,z,"ochre_froglight",axis="y")
            mc(x,22,z,"amethyst_cluster",facing="down",waterlogged=False)
    for x in (112,113):
        for z in range(36,44):mc(x,18,z,"purple_carpet")
    for x,k in enumerate(("moon_lamp","wax_seals","folio_winter","quill_set","moon_lamp"),110):
        stand(x,18,35,k,"south","archive_drawers")
    for x,f in ((106,"east"),(118,"west")):
        for z,k in zip((35,36,37,40,41,42),("cloche","cuttings","pressed_fern","folio_stack","herb_press","reading_lamp")):
            stand(x,18,z,k,f,"herb_drawers" if z<38 else "map_drawers")
    for x,f in ((109,"west"),(116,"east")):
        for z in (38,39,40):
            for y in range(18,21):mc(x,y,z,"bookshelf")
        prop(x,21,39,"violet_urn",f)
        prop(x,18,42,"book_trolley",f)
        prop(x,18,36,"reading_chair",f)
    mc(121,20,46,"ochre_froglight",axis="x")
    # Bent thumb and four fingers against the south wall. Inlaid palm and a
    # different fingertip height keep the silhouette legible from the forge.
    for x,(s,h) in enumerate(zip(("seed","wave","sun","leaf","moon"),(19,20,21,20,19)),41):
        for y in (17,18):
            mc(x,y,39,"chiseled_deepslate" if y==18 else "polished_deepslate")
        for y in range(17,20):mc(x,y,40,"polished_basalt",axis="y")
        # Separated fingertips in pale stone. Recess a strip of warm light
        # behind each one to keep the outline visible against the dark wall.
        prop(x,19,39,"seal_"+s)
        if h==21:prop(x,20,39,"relic_knuckle")
        prop(x,max(20,h),39,"relic_"+("thumb" if x==41 else "little" if x==45 else "finger"))
        if x%2:mc(x,20,41,"ochre_froglight",axis="z")
        if x in (41,45):stair(x,17,38,"south")
    for x in (40,46):
        mc(x,17,38,"polished_deepslate")
        mc(x,18,38,"soul_lantern",hanging=False,waterlogged=False)
    # Carved arch over the gardeners' bench and a brass compass in the floor.
    for x in (109,115):
        for y in range(18,22):mc(x,y,34,"stripped_spruce_log",axis="y")
        mc(x,21,34,"dark_oak_planks")
    for x in range(110,115):
        if x in (110,114):mc(x,21,34,"dark_oak_stairs",facing="west" if x<112 else "east",half="top",shape="straight",waterlogged=False)
        else:mc(x,22,34,"dark_oak_planks")
    for x in range(110,116):
        for z in range(37,43):
            if abs(x-112.5)+abs(z-39.5)==3:mc(x,18,z,"yellow_carpet")
            if abs(x-112.5)+abs(z-39.5)==1:mc(x,18,z,"white_carpet")

    from academy_echo import decorate
    decorate(at,mc,prop,stand)
    from academy_night import furnish_sky
    furnish_sky(at,mc,prop,stand)
    from academy_wind import furnish_wind
    furnish_wind(at,mc,prop,stand)
    from academy_midden import furnish as furnish_midden
    furnish_midden(at,mc,prop,stand)
    from academy_practicals import furnish as practicals
    practicals(at,mc,prop)
