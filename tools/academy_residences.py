"""Furnish the two nine-block-storey residence towers without moving a station or bed."""
from retro_game_shop import state
from home_college import CATALOG


def furnish(cells,put):
    # Both residence shells share their stair and sleeping plan, offset by 82 east and 16 south.
    # All coordinates below are in the west shell. Leave the east/west entrance axis and bedroom
    # thresholds open. An occupied cell signals a layout change that needs deliberate review.
    def old(x,y,z):
        return cells.get((x+dx,y,z+dz),("minecraft:air",))[0]
    def place(x,y,z,name,**props):
        if old(x,y,z)!="minecraft:air":
            raise ValueError((x+dx,y,z+dz,old(x,y,z),name))
        put(x+dx,y,z+dz,state(name,**props))
    def mc(x,y,z,name,**props):
        place(x,y,z,"minecraft:"+name,**props)
    def prop(x,y,z,k,f="south"):
        name="college_"+k
        family=CATALOG[name][-1]
        extra={"lit":"true"} if family=="fire" else {"open":"false"} if family=="cabinet" else {}
        if old(x,y-1,z)=="minecraft:air":raise ValueError(("floating",x,y,z,k))
        place(x,y,z,"jugcraft:"+name,facing=f,**extra)
    def desk(x,y,z,top,f="south",base="writing_desk"):
        prop(x,y,z,base,f)
        prop(x,y+1,z,top,f)
    def carpet(x0,x1,y,z0,z1):
        # Flush woven pattern. No carpet collision at a door and no replacement of a stair.
        for x in range(x0,x1+1):
            for z in range(z0,z1+1):
                if old(x,y,z)!="minecraft:polished_diorite":continue
                d=min(x-x0,x1-x,z-z0,z1-z)
                k="brown_terracotta" if d==0 else "yellow_terracotta" if d==1 and (x+z)%2==0 else cloth
                put(x+dx,y,z+dz,state("minecraft:"+k))
    def pendant(x,z,ceiling,bottom):
        if old(x,ceiling,z)=="minecraft:air":raise ValueError(("missing ceiling",x,z,ceiling))
        for y in range(bottom+1,ceiling):mc(x,y,z,"iron_chain",axis="y",waterlogged="false")
        mc(x,bottom,z,"lantern",hanging="true",waterlogged="false")

    def rails(x,z,y,step):
        # Three wide stair. Close both sides of the upper opening and the far lip,
        # keeping all three landing squares clear at the high end.
        line=set()
        for side in (-2,2):
            for i in range(4,9):line.add((x+side,y+9,z+step*i))
        for j in range(-1,2):line.add((x+j,y+9,z+step*4))
        dirs=dict(north=(0,-1),east=(1,0),south=(0,1),west=(-1,0))
        for a,h,c in sorted(line):
            if old(a,h,c)!="minecraft:air":continue  # existing bedroom partition
            links={k:str((a+i,h,c+j) in line).lower() for k,(i,j) in dirs.items()}
            mc(a,h,c,"spruce_fence",waterlogged="false",**links)
        # Overlapping timber stringers and short rails outside the usable width.
        # Join the next upright on its downhill face, including in a freshly pasted template.
        for i in range(1,9):
            for side in (-2,2):
                a,c=x+side,z+step*i
                if old(a,y+i,c)!="minecraft:air":continue
                if old(a,y+i-1,c)=="minecraft:air":
                    mc(a,y+i-1,c,"stripped_spruce_log",axis="y")
                mc(a,y+i,c,"stripped_spruce_log",axis="y")
                if old(a,y+i+1,c)=="minecraft:air":
                    mc(a,y+i+1,c,"spruce_fence",north=str(step<0 and i<8).lower(),east="false",south=str(step>0 and i<8).lower(),west="false",waterlogged="false")

    for dx,dz in ((0,0),(82,16)):
        east=dx!=0
        cloth="cyan_terracotta" if east else "red_terracotta"
        carpet(24,32,24,73,81)
        carpet(24,30,42,73,79)
        # The old tables cut into one west tread. The east stair had two missing
        # outside treads. Match the orientation and water state of the middle run.
        for x,i in ([(21,3),(21,4)] if east else [(23,1)]):
            assert old(x,25+i,71+i) in ("minecraft:air","minecraft:spruce_slab")
            put(x+dx,25+i,71+i+dz,cells[22+dx,25+i,71+i+dz])
        rails(22,71,25,1)
        rails(32,80,34,-1)

        # Shared supper room in the west, a working natural history class in the east.
        # Alternate working sides so a visitor sees both the chair backs and the desk objects.
        for j,top in enumerate(("specimen_case","balance","vials") if east else ("reading_lamp","porridge","chess_study")):
            x=27+j
            desk(x,25,79,top,"north")
            prop(x,25,80,"reading_chair","north")
            if j!=1:prop(x,25,78,"reading_chair","south")
        pendant(28,79,33,30)
        prop(33,25,80,"brazier","west")
        prop(33,25,72,"brazier","west")
        if east:
            for z,top in enumerate(("cuttings","herb_press","mortar"),77):
                desk(20,25,z,top,"east","herb_drawers" if z==78 else "writing_desk")
            desk(32,25,70,"quill_set","south","archive_drawers")
        else:
            for x,top in enumerate(("scroll_rack","illuminated_book","quill_set"),30):
                desk(x,25,73,top,"south","archive_drawers" if x==30 else "writing_desk")
            prop(31,25,74,"reading_chair","north")
        # Three individually dressed bedrooms on each middle landing.
        for room,x in enumerate((25,29,33)):
            desk(x+1,34,72,("folded_robes","reading_lamp","quill_set")[(room+east)%3],"west","dorm_trunk")
            prop(x+1,34,73,"slippers","west")
            if room<2:prop(x-1,34,74,"washstand","east")
        # Upper lofts. Cross-lit reading and cataloguing room, opposite a plant and mineral study.
        for j,top in enumerate(("field_lens","specimen_case","rune_lamp","cuttings","herb_press") if east else
                               ("reading_lamp","scroll_rack","book_cradle","quill_set","illuminated_book")):
            x=24+j
            desk(x,43,72,top,"south",("herb_drawers" if east else "archive_drawers") if j in (0,4) else "writing_desk")
            if j in (1,3):prop(x,43,73,"reading_chair","north")
        for j,top in enumerate(("vials","balance","mortar") if east else ("chess_study","rune_lamp","porridge")):
            desk(24+j,43,80,top,"north")
        for x in (24,26):prop(x,43,79,"reading_chair","south")
        prop(21,43,76,"brazier","east")

        # West already has a slate canopy. East was a bare lookout. Give its
        # herbarium daylight through a copper-ribbed glasshouse, with the parapet
        # walk still outside the posts. Carry each purlin on a pair of end frames.
        if east:
            ribs=(70,74,78,82)
            for z in range(70,83):
                for x in (20,34):
                    if z in ribs:
                        if old(x,43,z)=="minecraft:spruce_fence":
                            mc(x,44,z,"spruce_fence",waterlogged="false")
                        else:
                            for y in range(43,45):mc(x,y,z,"stripped_dark_oak_log",axis="y")
                    mc(x,45,z,"stripped_spruce_log",axis="z")
                for x in range(21,34):
                    y=52-abs(x-27)
                    copper=z in ribs or x==27
                    mc(x,y,z,"waxed_weathered_cut_copper" if copper else "light_blue_stained_glass")
                    if z in ribs and z not in (70,82) and old(x,y-1,z)=="minecraft:air":
                        mc(x,y-1,z,"stripped_spruce_log",axis="z")
            for z in range(70,83):
                mc(27,53,z,"waxed_oxidized_cut_copper_slab",type="bottom",waterlogged="false")
        # Glazed timber ends tucked under each roof. Open arches
        # at opposite ends lead to the original lookout walks on both towers.
        for z in (70,82):
            arch=32 if z==82 else 22
            for x in range(21,34):
                top=51-abs(x-27)
                for y in range(43,top+1):
                    if x==arch and y<46:continue
                    if x in (21,23,27,31,33):
                        mc(x,y,z,"stripped_dark_oak_log",axis="y")
                    elif y in (43,46,top):
                        mc(x,y,z,"stripped_spruce_log",axis="x")
                    elif y==49 or (y==48 and abs(x-27)==2):
                        mc(x,y,z,"yellow_stained_glass")
                    else:
                        mc(x,y,z,"light_blue_stained_glass")
            for x in (23,31):
                mc(x,46,z+(1 if z==70 else -1),"spruce_slab",type="top",waterlogged="false")
                pendant(x,z+(1 if z==70 else -1),46,45)
        for z in (74,78):
            for x in range(24,31):
                if old(x,48,z)=="minecraft:air":mc(x,48,z,"stripped_spruce_log",axis="x")
            pendant(27,z,48,46)

        # Alcoves with projecting cornices. Shelf ends are structural posts, leaving
        # space between them for samples and books. Distinct collections on each floor.
        def bay(x,y,z,w,plants=False):
            for j in range(w):
                a=x+j
                mc(a,y+3,z,"stripped_spruce_log",axis="x")
                if j in (0,w-1):
                    for k in range(3):mc(a,y+k,z,"dark_oak_log",axis="y")
                elif j%2 and plants:
                    desk(a,y,z,"cuttings" if j==1 else "vials","north","herb_drawers")
                elif j==2:
                    desk(a,y,z,"rune_lamp" if east else "reading_lamp","north","archive_drawers")
                else:
                    for k in range(3):mc(a,y+k,z,"bookshelf")
        if not east:bay(25,25,82,5)  # east has an enchanting table and its shelf gap
        bay(25,34,82,5,not east)
        bay(25,43,81,5,east)
        for x in (23,31):
            pendant(x,81,33,29)
            pendant(x,81,42,38)
        # Bedside shelves, pooled lamplight, soft rugs and a populated landing.
        for j,x in enumerate((25,29,33)):
            mc(x-1,35,70,"bookshelf")
            mc(x-1,36,70,"spruce_slab",type="bottom",waterlogged="false")
            desk(x,34,70,"rune_lamp" if (j+east)%2 else "reading_lamp")
            for z in range(71,74):
                mc(x-1,34,z,("cyan" if east else "red")+"_carpet")
        for j,x in enumerate((25,29)):
            prop(x,35,79,("scroll_rack","reading_lamp")[j],"north")
        carpet(25,29,33,76,78)
        # A bright pair of entry sconces and two benches outside the dining area.
        for z in (73,79):
            pendant(32,z,33,29)
        for x in (22,32):
            prop(x,25,82,"reading_chair","north")
            desk(x+(-1 if x==32 else 1),25,82,"porridge" if east else "chess_study","north")
