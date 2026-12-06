"""Student workshops. All positions are local, on already walkable floors."""
from home_practical import SCHOOLS

GUIDE={
 "radiance":("West side of the upper teaching gallery. Measure a light source.",
             "Show the comparator a block that emits at least 12 light in its default state. Try a torch. Keep your specimen for study at the Lampwright's Bench."),
 "ember":("Northwest undercroft. Compare fuels at the calorimeter.",
          "Show a fuel worth at least eight ordinary furnace operations. Compare a stick with coal. The reading leaves the fuel in your hand."),
 "rime":("Northeast undercroft. Watch the ice cabinet warm up.",
         "The lamp melts the ordinary ice in this model. Show a kind of ice that stays solid under bright light. Try packed ice."),
 "strata":("Southwest undercroft. Inspect the model arch.",
           "Looking at the frame, put Left Springing Stone on the left and Right Springing Stone on the right. Face all three alike. Use the frame to trace the load down both sides."),
 "tempest":("West cloister roof. Read the sky register.",
            "Use the register with clear sky above it. It reads the world's weather. Frostward's drifting snow can continue under a clear sky."),
 "verdance":("East cloister roof. Visit the growing beds.",
             "The lens counts crops up to three blocks out, two below and one above. Find one fully grown crop. Wheat, carrots and potatoes work. You can leave the crop standing."),
 "echo":("East side of the upper teaching gallery. Listen to the carillon.",
         "Play the carillon. Repeat the four notes on nearby bells facing the same way within a minute. Blue is low, green is middle and gold is high. The marks on the bases count up from one."),
 "hollow":("Southeast undercroft. Read the shadow lantern.",
           "Use the lantern once to project a silhouette for six seconds. It falls from clouds and fills a well. Show a bucket of the answer while the screen shines. Nothing is spent.")}
MESSAGES={
 "progress":"Practical studies   %s / 8",
 "credit":"%s practical recorded   %s / 8",
 "complete":"Keeper of the Eight Benches. The first class left a promise on the last page. Leave the instruments ready for whoever comes next.",
 "light":"%s emits %s out of 15 light in its usual placed state.",
 "fuel":"One %s burns for %s ticks, enough for %s complete 200-tick furnace operations.",
 "melt":"The ordinary ice in the demonstration turns to water. Your own sample stays intact.",
 "solid":"Packed ice and blue ice hold their shape. Use them beside bright lamps.",
 "span":"The crown sits between the two rising courses. Trace each golden band down to its footing.",
 "clear":"Clear sky over the register. The dial marks this reading for six seconds.",
 "rain":"Precipitation is moving through the world. Local temperature decides whether it falls as snow.",
 "thunder":"Thunder over the world. Take readings under cover once the storm arrives.",
 "crops":"%s of %s nearby crops are ready to harvest.",
 "song":"Middle, low, high, middle. Repeat those four notes on the little bells.",
 "note_low":"I   Low bell",
 "note_mid":"II   Middle bell",
 "note_high":"III   High bell",
 "retry":"That note broke the phrase. Use the carillon to start again.",
 "replay":"Return to the carillon and play it again. Stand the bells within four blocks, facing the same way.",
 "voice":"An old voice follows the last note. We rang those four bells when the bridge was lost in snow. Everyone found the way home.",
 "water":"A single drop. The old well beneath the College was here long before the first tower."}
for key,(route,help_text) in GUIDE.items():
    MESSAGES["name_"+key]=SCHOOLS[key][0]
    MESSAGES["route_"+key]=SCHOOLS[key][0]+"   "+route
    MESSAGES["help_"+key]=help_text

# Facing is the direction from the display to the student. The first and last
# offsets are always the student's left and right, even on the opposite gallery.
SITES={
 "ember":(62,17,24,"south"),
 "rime":(74,17,24,"south"),
 "strata":(62,17,42,"north"),
 "hollow":(74,17,42,"north"),
 "radiance":(53,39,37,"east"),
 "echo":(83,39,37,"west"),
 "tempest":(40,33,86,"east"),
 "verdance":(96,33,86,"west")}

def furnish(at,mc,prop):
    for k,(x,y,z,f) in SITES.items():
        dx,dz={"south":(0,1),"north":(0,-1),"east":(1,0),"west":(-1,0)}[f]
        def p(u,v,w):return x+dz*u+dx*w,y+v,z-dx*u+dz*w
        def build(u,v,w,name,**props):
            pos=p(u,v,w)
            if at(*pos)!="minecraft:air":raise ValueError(("occupied",k,pos,at(*pos)))
            mc(*pos,name,**props)
        def piece(u,v,w,key):prop(*p(u,v,w),key,f,replace="air")
        def inlay(u,w):
            pos=p(u,-1,w)
            old=at(*pos)
            if old not in ("minecraft:stone_bricks","minecraft:polished_diorite"):
                raise ValueError(("unexpected flooring",k,pos,old))
            prop(*pos,"medallion_"+k,f,replace=old.split(":")[1])
        samples=[a for a,*_ in SCHOOLS[k][-1]]
        # Three front specimens and a book leave room for the instrument.
        front=[samples[0],samples[1],"lab_"+k,samples[2],"manual_"+k]
        if k=="strata":front=[samples[2],samples[0],"lab_"+k,samples[1],"manual_"+k]
        for i,key in enumerate(front):
            piece(i-2,0,0,"bench_"+k)
            piece(i-2,1,0,key)
        if y==33:
            for w in (0,1):build(0,-2,w,"dark_oak_log",axis="x")
            build(0,-2,2,"dark_oak_slab",type="top",waterlogged=False)
        inlay(0,1)
        # Narrow shelves stand one step higher so small material samples
        # are visible from the aisle. Rooftop shelves straddle the parapet.
        outside=k in ("tempest","verdance")
        for u in range(-1,2):
            if outside:
                if at(*p(u,1,-1))=="minecraft:air":build(u,1,-1,"dark_oak_planks")
                build(u,2,-1,"bookshelf")
                piece(u,3,-1,samples[u+4])
            else:
                build(u,0,-1,"dark_oak_planks")
                build(u,1,-1,"bookshelf")
                piece(u,2,-1,samples[u+4])
        if y==17:
            # Four alcoves leave the old central crossing and stair sight lines clear.
            tone={"ember":"red","rime":"light_blue","strata":"orange","hollow":"purple"}[k]
            for u in range(-3,4):
                for v in range(5):
                    wall="stripped_dark_oak_log" if abs(u)==3 else "bookshelf" if v in (1,2) else tone+"_terracotta"
                    build(u,v,-2,wall,**({"axis":"y"} if abs(u)==3 else {}))
                build(u,5,-2,"dark_oak_log",axis="x")
                if at(*p(u,5,-1))!="minecraft:lantern":build(u,5,-1,"dark_oak_slab",type="top",waterlogged=False)
                build(u,5,0,"dark_oak_log",axis="x")
                if abs(u)<3:build(u,0,2,tone+"_carpet")
            for u in (-3,3):
                for v,mat in enumerate(("polished_deepslate","dark_oak_fence","dark_oak_fence","dark_oak_fence","polished_deepslate")):
                    build(u,v,0,mat,**({"north":False,"east":False,"south":False,"west":False,"waterlogged":False} if mat.endswith("_fence") else {}))
            for u in (-2,2):
                build(u,4,0,"lantern",hanging=True,waterlogged=False)
                build(u,0,-1,"dark_oak_planks")
                build(u,1,-1,"bookshelf")
                build(u,2,-1,"chiseled_bookshelf",facing=f,**{"slot_"+str(i)+"_occupied":False for i in range(6)})
            for u in (-1,0,1):build(u,4,-1,"dark_oak_slab",type="bottom",waterlogged=False)
        if k=="verdance":
            # A raised, watered bed in reach of the lens. Keep the roof aisle open.
            build(3,0,0,"farmland",moisture=7)
            build(3,1,0,"wheat",age=7)
            build(4,0,1,"spruce_planks")
            build(5,0,0,"spruce_planks")
            assert at(*p(4,0,-1))=="minecraft:stone_bricks"
            build(4,0,0,"oak_slab",type="top",waterlogged=True)
            build(4,1,0,"lantern",hanging=False,waterlogged=False)
