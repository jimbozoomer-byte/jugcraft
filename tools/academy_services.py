"""Cut two rooms into the solid tower plinths. Never replace a live campus."""
from home_college import CATALOG
from retro_game_shop import Byte, state


def furnish(cells,put):
    for east in (False,True):
        dx,dz=(82,16) if east else (0,0)
        def at(x,y,z):
            return cells.get((x+dx,y,z+dz),("minecraft:air",()))[0]
        def mc(x,y,z,k,**props):
            put(x+dx,y,z+dz,state("minecraft:"+k,**props))
        def prop(x,y,z,key,f="south"):
            if at(x,y,z)!="minecraft:air" or at(x,y-1,z)=="minecraft:air":
                raise ValueError(("unsupported or occupied",x,y,z,key,at(x,y,z)))
            name="college_"+key
            family=CATALOG[name][-1]
            extra={"lit":True} if family=="fire" else {"open":False} if family=="cabinet" else {}
            put(x+dx,y,z+dz,state("jugcraft:"+name,facing=f,**extra))
        def counter(x,z,top,f="south",base="butcher_table"):
            prop(x,18,z,base,f)
            prop(x,19,z,top,f)
        def stair(x,y,z,f):
            mc(x,y,z,"stone_brick_stairs",facing=f,half="bottom",shape="straight",waterlogged=False)

        # The outer masonry remains intact, even on the bottom face of the pool.
        room={(x,z) for x in range(19,36) for z in range(68,85)
              if abs(x-27)+abs(z-76)<=12 or 30<=x<=34 and 77<=z<=81}
        masonry={"minecraft:stone_bricks","minecraft:cracked_stone_bricks"}
        for x,z in sorted(room):
            for y in range(17,24):
                if at(x,y,z) not in masonry:
                    raise ValueError(("expected solid plinth",x+dx,y,z+dz,at(x,y,z)))
                mc(x,y,z,"air")
            border=any((x+i,z+j) not in room for i,j in ((1,0),(-1,0),(0,1),(0,-1)))
            floor="polished_andesite" if border else ("polished_diorite" if east else "bricks")
            mc(x,17,z,floor)
            mc(x,23,z,"smooth_stone" if east else "spruce_planks")
            if z in (71,76,81):
                if east:mc(x,22,z,"polished_andesite")
                else:mc(x,22,z,"stripped_dark_oak_log",axis="x")
        # Line the cut edges. A continuous band turns the corners and lines
        # up with the sills. The exterior face of the tower stays stone.
        border={(x+i,z+j) for x,z in room for i,j in ((1,0),(-1,0),(0,1),(0,-1))
                if (x+i,z+j) not in room}
        for x,z in sorted(border):
            if any(at(x,y,z) not in masonry for y in range(18,23)):continue
            pier=(x in (22,24,30,32) if z in (67,85) else z in (71,73,79,81) or x in (20,34))
            if pier:
                mc(x,18,z,"polished_andesite")
                for y in range(19,22):
                    if east:mc(x,y,z,"quartz_pillar",axis="y")
                    else:mc(x,y,z,"stripped_dark_oak_log",axis="y")
                mc(x,22,z,"chiseled_stone_bricks")
            else:
                mc(x,18,z,"dark_prismarine" if east else "dark_oak_planks")
                mc(x,19,z,"prismarine_bricks" if east else "spruce_planks")
                mc(x,20,z,("cyan_glazed_terracotta" if (x+z)%2 else "white_terracotta")
                   if east else ("bricks" if z in (67,85) else "terracotta"))
                mc(x,21,z,"smooth_quartz" if east else "white_terracotta")
                mc(x,22,z,"dark_prismarine" if east else "dark_oak_planks")
        # Seven steps with a full-width level landing. Keep the lower flight
        # covered where there is two-block headroom under the original floor.
        for x in range(30,35):
            for z in range(77,82):
                for y in range(18,24):mc(x,y,z,"stone_bricks")
            for y in (22,23):mc(x,y,81,"air")
        for x in (30,31):
            for z in range(78,82):
                for y in range(22,25):mc(x,y,z,"air")
            for i in range(3):
                for y in range(22,24-i):mc(x,y,78+i,"stone_bricks")
                stair(x,24-i,78+i,"north")
        for x in (33,34):
            for i in range(4):
                for y in range(22-i,24):mc(x,y,80-i,"air")
                stair(x,21-i,80-i,"south")
        # A lit handrail around all three exposed sides. Stone parapets have
        # a continuous collision surface even before neighbour updates.
        for x,z in ([(x,z) for x in (29,32) for z in range(78,82)]+[(30,82),(31,82)]):
            if at(x,25,z)!="minecraft:air":raise ValueError(("landing",x,z,at(x,25,z)))
            mc(x,25,z,"polished_andesite")
        lamp="spa_lamp" if east else "hearth_light"
        label="Bathhouse" if east else "College Kitchen"
        put(32+dx,25,77+dz,state("minecraft:spruce_wall_sign",facing="north",waterlogged=False),
            {"id":"minecraft:sign","is_waxed":Byte(1),
             "front_text":{"messages":["",label,"Downstairs",""],"color":"white","has_glowing_text":Byte(1)},
             "back_text":{"messages":[""]*4,"color":"black","has_glowing_text":Byte(0)}})
        prop(29,26,78,lamp)
        prop(32,26,78,lamp)
        for x,y,z in ((32,24,81),(33,23,77)):
            mc(x,y,z,"sea_lantern" if east else "shroomlight")
        # The inner face of each stair enclosure gets a framed niche and light.
        for x in (30,32):mc(x,20,77,"chiseled_stone_bricks")
        mc(31,20,77,"sea_lantern" if east else "shroomlight")
        for x,z in ((23,71),(30,71),(23,81),(27,81),(20,76),(34,76)):
            mc(x,21,z,"iron_chain",axis="y",waterlogged=False)
            mc(x,20,z,"lantern",hanging=True,waterlogged=False)
        # Deep window reveals through the exposed north and south plinth.
        for x in (25,27,29):
            for z,step in ((68,-1),(84,1)):
                wall=z+step
                wall+=step  # cross the newly lined inner wall
                while at(x,20,wall) in masonry:wall+=step
                if at(x,20,wall)!="minecraft:air" or abs(wall-z)>9:continue
                for depth in range(1,abs(wall-z)):
                    for y in (19,20,21):
                        mc(x,y,z+step*depth,("light_blue_stained_glass" if east else "orange_stained_glass")
                           if depth==abs(wall-z)-1 else "air")
        if not east:
            # Inlaid runner around the island. It stays flush with the brick.
            for x in range(23,31):
                for z in range(72,79):
                    if x in (23,30) or z in (72,78):
                        mc(x,17,z,"yellow_terracotta" if (x+z)%4==0 else "brown_terracotta")
                    elif x in (24,29) or z in (73,77):
                        mc(x,17,z,"red_terracotta")
            for x,z in ((22,70),(23,70),(31,70),(32,70),(24,83),(30,73)):
                mc(x,18,z,"barrel",facing="south",open=False)
            prop(22,19,70,"herb_rail")
            prop(23,19,70,"preserves")
            prop(31,19,70,"hearth_light")
            prop(32,19,70,"pan_stand")
            prop(24,19,83,"flour_bin","north")
            prop(30,19,73,"bread_basket","west")
            # Paired usable ovens, deep lintel and a stepped brick chimney.
            for x in range(19,22):
                for z in range(74,79):
                    for y in range(18,22):
                        if x==19 or z in (74,78) or y==21:mc(x,y,z,"bricks")
            for z in (75,77):
                mc(20,18,z,"smoker",facing="east",lit=False)
                mc(20,19,z,"iron_bars",north=True,south=True,east=False,west=False,waterlogged=False)
                mc(20,20,z,"bricks")
            mc(20,18,76,"furnace",facing="east",lit=False)
            mc(20,19,76,"shroomlight")
            mc(20,20,76,"bricks")
            for z in range(74,79):
                mc(21,21,z,"polished_blackstone")
                mc(21,22,z,"brick_stairs",facing="west",half="bottom",shape="straight",waterlogged=False)
            for z in (74,78):
                mc(21,20,z,"chiseled_stone_bricks")
                mc(22,18,z,"polished_blackstone")
                prop(22,19,z,lamp,"east")
            for x,k in enumerate(("preserves","plate_rack","herb_rail","flour_bin","pan_stand"),25):
                counter(x,68,k,base="pantry" if x%2 else "butcher_table")
            for x,k in enumerate(("bread_basket","baking_board","pepper_mill","stockpot"),25):
                counter(x,75,k)
            for x in range(25,29):prop(x,18,74,"butcher_table","north")
            prop(25,19,74,"pan_stand","north")
            prop(28,19,74,"herb_rail","north")
            mc(34,18,74,"water_cauldron",level=3)
            mc(34,18,73,"crafting_table")
            counter(34,72,"plate_rack","west","pantry")
            for x,k in enumerate(("hearth_light","porridge","bread_basket"),24):
                counter(x,81,k,"north")
                prop(x,18,82,"bath_stool","north")
            for z,k in ((79,"preserves"),(80,"flour_bin")):counter(22,z,k,"east","pantry")
        else:
            for x in range(20,31):
                for z in range(71,80):
                    if x in (20,30) or z in (71,79):
                        mc(x,17,z,"prismarine_bricks" if (x+z)%3 else "smooth_quartz")
            for x,z in ((22,70),(32,70),(22,80),(30,75)):
                mc(x,18,z,"chiseled_quartz_block")
                prop(x,19,z,"violet_urn")
            for x in (24,28):
                mc(x,18,70,"quartz_pillar",axis="y")
                prop(x,19,70,"spa_lamp")
            # Sunken, source-filled bath. Set every basin floor and wall before
            # placing water. The one-block depth lets visitors step out anywhere.
            for x in range(21,30):
                for z in range(72,79):
                    rim=x in (21,29) or z in (72,78)
                    if rim:
                        mc(x,17,z,"dark_prismarine")
                    else:
                        if at(x,16,z) not in masonry:raise ValueError(("pool floor",x,z))
                        mc(x,16,z,"sea_lantern" if x in (23,27) and z in (74,76) else "prismarine_bricks")
                        mc(x,17,z,"water",level=0)
            for x,z in ((21,72),(29,72),(21,78),(29,78)):prop(x,18,z,lamp)
            prop(22,18,78,"bath_pail")
            prop(28,18,72,"soap_dish")
            for x,k in enumerate(("towels","bath_salts","foot_basin","towels","bath_pail"),25):
                counter(x,68,k,base="towel_locker" if x%2 else "washstand")
            for z in (74,76,78):prop(19,18,z,"bath_stool","east")
            for z in (73,77):prop(19,18,z,"towel_horse","east")
            for x in (23,24,25,27,28):
                for y in (18,19):prop(x,y,80,"reed_screen")
            for x,k in enumerate(("scent_tray","dressing_glass","soap_dish","towels"),25):
                counter(x,84,k,"north","towel_locker" if x==28 else "washstand")
            prop(26,18,83,"bath_stool","north")
            prop(28,18,83,"slippers","north")
            counter(34,73,"towels","west","towel_locker")
            prop(34,18,74,"towel_horse","west")
