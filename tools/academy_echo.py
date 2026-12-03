"""Small discoveries in Attainment, Countenance and the two lower chambers."""


def decorate(at,mc,prop,stand):
    # This little gap already existed behind the kitchen pantries.
    for y in range(18,22):
        mc(20,y,81,"bricks")
    for x in (21,22):
        for y in (20,21):mc(x,y,81,"stripped_dark_oak_log",axis="x")
    prop(21,18,81,"curtain_hem","south")
    prop(21,19,81,"curtain_sky","south")
    stand(22,18,81,"draught","north","archive_drawers")
    stand(19,18,79,"moth","east")
    stand(20,18,79,"diary","south")
    stand(19,18,80,"sewing","east","map_drawers")
    mc(20,21,79,"lantern",hanging=True,waterlogged=False)
    mc(20,22,79,"spruce_planks")
    mc(20,18,80,"purple_carpet")

    # Unclaimed desk facing the faculty landing. A satchel is packed for travel.
    prop(105,34,98,"vacant")
    prop(104,34,98,"satchel")
    stand(106,34,98,"spectacles","north","archive_drawers")
    mc(105,35,99,"bookshelf")
    mc(105,34,99,"bookshelf")
    for x in (104,106):
        for y in range(34,38):mc(x,y,99,"stripped_dark_oak_log",axis="y")
    for x in (104,105,106):mc(x,37,99,"dark_oak_log",axis="x")
    mc(105,36,99,"shroomlight")
    mc(105,36,98,"dark_oak_trapdoor",facing="north",half="top",open=True,powered=False,waterlogged=False)
    for x in (104,105,106):mc(x,34,97,"blue_carpet")
    prop(105,34,96,"reading_chair","south")

    # The glassworker took over the east lab. Surround the original stations
    # with working surfaces, a prismatic skylight and banks of sample drawers.
    for x in range(90,97):
        for z in range(31,38):
            if abs(x-93)+abs(z-34)<=3:
                mc(x,16,z,"polished_diorite" if (x+z)%2 else "dark_prismarine")
    for x in range(88,99):
        mc(x,21,35,"dark_oak_log",axis="x")
    for x in (88,98):
        for y in range(17,21):mc(x,y,35,"stripped_dark_oak_log",axis="y")
        mc(x,19,35,"copper_bulb",lit=True,powered=False)
    for x in range(91,96):
        mc(x,21,35,"sea_lantern")
        mc(x,20,35,("blue","cyan","light_blue","magenta","purple")[x-91]+"_stained_glass")
    for x,key in enumerate(("samples","prism","notes","balance","glassworks"),91):
        stand(x,17,35,key,"north","map_drawers")
    for x,key in enumerate(("vials","cloche","spectacles","pressed_fern","sandglass"),91):
        stand(x,17,38,key,"north","archive_drawers")
        mc(x,19,39,"bookshelf")
        mc(x,18,39,"bookshelf")
        mc(x,17,39,"dark_oak_planks")
    for x in (90,96):
        prop(x,17,36,"book_trolley")
        mc(x,20,35,"lantern",hanging=True,waterlogged=False)
    for x in (88,98):
        for z in (30,36):
            if at(x,17,z)=="minecraft:air":
                stand(x,17,z,"reading_lamp","east" if x==88 else "west","herb_drawers")

    # An acoustic shell along the south curve leaves the Augur and its
    # approach untouched. Shallow ribs and brass inlay repeat the five beats.
    for x in range(64,73):
        edge=abs(x-68)
        z=72-min(2,max(0,edge-2))
        for y in range(17,22):
            mc(x,y,z,"dark_oak_log",axis="y")
            if y==19 and edge%2==0:mc(x,y,z,"ochre_froglight",axis="z")
            elif y==19:mc(x,y,z,"chiseled_stone_bricks")
            elif y in (18,20):mc(x,y,z,"blue_terracotta")
        mc(x,21,z-1,"dark_oak_stairs",facing="south",half="top",shape="straight",waterlogged=False)
    for x in range(64,73):
        for z in range(66,70):
            mc(x,16,z,"polished_deepslate" if (x+z)%2 else "polished_blackstone_bricks")
    for x,s in enumerate(("tide","pine","ember","snow"),67):
        mc(x,17,70,"chiseled_tuff_bricks")
        prop(x,18,70,"seal_"+s)
    stand(65,17,68,"score","north","map_drawers")
    for x in (64,72):
        mc(x,17,67,"polished_deepslate")
        mc(x,18,67,"soul_lantern",hanging=False,waterlogged=False)
    for i,color in enumerate(("purple","green","blue","red","green")):
        mc(66+i,17,66,color+"_carpet")
    # Repeat the curves of the vault in timber ribs. Keep the chimes accessible
    # from the north and the two ends clear of the route to the central seat.
    for x in (66,71):
        for y in range(17,21):mc(x,y,70,"stripped_spruce_log",axis="y")
        mc(x,19,70,"chiseled_tuff_bricks")
    for x in range(66,72):mc(x,21,70,"dark_oak_log",axis="x")
    for x in (67,70):mc(x,20,70,"lantern",hanging=True,waterlogged=False)
    for x in range(67,71):mc(x,17,69,"blue_carpet")
