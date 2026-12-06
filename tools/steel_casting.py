"""Small cast shop for the existing bulk furnace. Original Jugcraft cuboids by OpenAI Codex (GPT-6).

The dark channels really are recessed. A single grid describes the green blank, the
fired tool and the hot impression, so the product silhouette survives every state.
"""

BASIN = "casting_basin"
SHAPES = ("gear", "shaft", "beam")
NAMES = {BASIN: "Foundry Casting Basin", "green_fireclay_lining": "Unfired Fireclay Lining",
         "fired_fireclay_lining": "Fired Fireclay Lining"}
for key in SHAPES:
    NAMES["green_" + key + "_mould"] = "Unfired " + key.title() + " Mould"
    NAMES["steel_" + key + "_mould"] = "Steel " + key.title() + " Mould"

# Each price agrees with the ordinary plate route, including the six-beam batch.
CASTS = [("gear", 4, "steel_gear", 1, 160), ("shaft", 2, "steel_shaft_blank", 2, 100),
         ("beam", 7, "steel_i_beam", 6, 280)]
PATTERNS = {
    "gear": ("...##...", ".######.", ".##..##.", "##....##", "##....##", ".##..##.", ".######.", "...##..."),
    "shaft": (".##..##.",)*8,
    "beam": ("########","########","...##...","...##...","...##...","...##...","########","########"),
}
FACES = ("north","east","south","west","up","down")


def jobs():
    def row(station, parts, product, count, ticks, tool=None):
        data = {"type":"jugcraft:starter_working", "station":station,
                "ingredients":[dict(ingredient=i,count=n) for i,n in parts],
                "result":dict(id="jugcraft:"+product,count=count), "time":ticks, "heated":station!=0,
                "fabric:load_conditions":[{"condition":"jugcraft:feature_enabled","feature":"machines"}]}
        if tool:
            data["tool"] = {"id":"jugcraft:"+tool}
        if station == 3:
            data["high_heat"] = True
        return "casting_" + product, data

    clay = [("minecraft:clay_ball",4),("minecraft:sand",1),("minecraft:brick",2)]
    yield row(0,clay,"green_fireclay_lining",1,100,"workshop_hammer")
    yield row(1,[("jugcraft:green_fireclay_lining",1)],"fired_fireclay_lining",1,400)
    for name,cost,product,count,time in CASTS:
        green,tool = "green_"+name+"_mould","steel_"+name+"_mould"
        yield row(0,clay,green,1,100,"workshop_hammer")
        yield row(1,[("jugcraft:"+green,1)],tool,1,300)
        yield row(3,[("#c:ingots/steel",cost)],product,count,time,tool)


def box(x,y,z,X,Y,Z,material):
    assert 0 <= x < X <= 16 and 0 <= y < Y <= 16 and 0 <= z < Z <= 16
    return (x,y,z,X,Y,Z,material)


def mould(key, y, green=False, hot=False):
    clay,edge = ("stone","iron") if green else ("clay","brick")
    # An inset core, the raised land around it, and unlike end marks for orientation.
    parts = [box(3,y,3,13,y+1,13,clay),box(4,y+1,4,12,y+1.13,12,"heat" if hot else "soot"),
             box(3,y+1,3,13,y+1.7,4,edge),box(3,y+1,12,13,y+1.7,13,edge),
             box(3,y+1,4,4,y+1.7,12,clay),box(12,y+1,4,13,y+1.7,12,clay)]
    grid = [list(line) for line in PATTERNS[key]]
    for z,line in enumerate(grid):
        for x,c in enumerate(line):
            if c!=".":
                continue
            end=x+1
            while end<8 and line[end]==".":
                end+=1
            bottom=z+1
            while bottom<8 and all(v=="." for v in grid[bottom][x:end]):
                bottom+=1
            for j in range(z,bottom):
                grid[j][x:end]=["x"]*(end-x)
            parts.append(box(4+x,y+1.13,4+z,4+end,y+1.7,4+bottom,clay))
    for i in range(SHAPES.index(key)+1):
        parts.append(box(4+i*1.5,y+1.7,3.2,4.75+i*1.5,y+1.78,3.8,"dull" if green else "brass"))
    return parts


def lining(green):
    clay,edge = ("stone","iron") if green else ("clay","brick")
    parts=[box(1,4,1,15,5,15,edge)]
    for a in (1,13):
        parts.extend([box(a,5,1,a+2,8,15,clay),box(3,5,a,13,8,a+2,edge)])
    return parts


def base(hot):
    # Cast frame, firebox door, striped cheeks, recessed drawer and the rear feed.
    glow="heat" if hot else "soot"
    p=[box(1,1,1,15,2,15,"steel"),box(2,2,2,14,10,14,"brick"),
       box(1,9,1,15,10,15,"iron"),box(0,10,0,16,11,16,"steel"),
       box(1,11,1,15,11.2,15,"soot"),
       box(4,2,.85,12,8,2,"steel"),box(5,3,.72,11,7,.85,glow),
       box(7,2,.4,9,3,.85,"brass"),box(4,7,.35,12,8,.85,"iron"),
       box(3,11,0,13,12,1,"steel"),box(4,11,15,12,15,16,"iron"),
       box(6,12,13,10,14,15,"steel"),box(7,12,12.95,9,13.65,13,glow),
       box(6,14,13,10,14.5,15,"copper"),box(6,8,1,10,8.9,2,"brass")]
    if hot:
        p.append(box(7.5,12.5,11.8,8.5,13.45,13,"heat"))
    for y in (4,5.5):
        p.append(box(5,y,.5,11,y+.45,.72,"iron"))
    for x in (1,12):
        for z in (1,12):
            p.extend([box(x,0,z,x+3,1,z+3,"black"),box(x,2,z,x+3,9,z+3,"paint"),
                      box(x+.9,8,z-.11,x+2,8.7,z,"rivet")])
        p.extend([box(x,2,.93,x+3,3,1,"copper"),box(x,6,.93,x+3,7,1,"copper")])
    for x in (0,15):
        p.extend([box(x,11,0,x+1,13,16,"iron"),box(x,13,1,x+1,13.45,3,"brass"),
                  box(x,13,13,x+1,13.45,15,"brass"),box(x,4,6,x+1,8,10,"copper")])
    for x in (0,14):
        p.append(box(x,4.6,6.6,x+2,7.4,9.4,"steel"))
    return p


def fitted():
    return [box(1,11.2,1,15,11.4,15,"brick"),
            box(1,11.4,1,3,12.6,15,"clay"),box(13,11.4,1,15,12.6,15,"clay"),
            box(3,11.4,1,13,12.6,3,"brick"),box(3,11.4,13,13,12.6,15,"brick")]


def model(parts, hand=False):
    textures={m:"jugcraft:block/hearth/"+m for *_,m in sorted(parts)}
    textures["particle"]="jugcraft:block/hearth/steel"
    elements=[]
    for x,y,z,X,Y,Z,m in parts:
        faces={}
        for face in FACES:
            u,v,U,V=(x,z,X,Z) if face in ("up","down") else (
                (x,16-Y,X,16-y) if face in ("north","south") else (z,16-Y,Z,16-y))
            faces[face]=dict(texture="#"+m,uv=[u,v,U,V])
        elements.append({"from":[x,y,z],"to":[X,Y,Z],"faces":faces})
    result=dict(parent="minecraft:block/block",textures=textures,elements=elements)
    if hand:
        result["display"]={"gui":{"rotation":[50,40,0],"translation":[0,0,0],"scale":[1.04 if len(parts)>6 else .8]*3}}
    return result


def write_all(write,assets,data):
    def part(key,boxes):
        write(assets/"models/block/casting"/(key+".json"),model(boxes))
    part("lining",fitted())
    for hot,suffix in ((False,""),(True,"_hot")):
        part("base"+suffix,base(hot))
        for k in SHAPES:
            part(k+suffix,mould(k,11.41,hot=hot))
    states=[]
    for turn,face in enumerate(("north","east","south","west")):
        def use(key, **when):
            states.append(dict(when=dict(facing=face,**when),apply=dict(model="jugcraft:block/casting/"+key,y=turn*90)))
        use("lining",upgraded="true")
        for lit,suffix in (("false",""),("true","_hot")):
            use("base"+suffix,lit=lit)
            for i,k in enumerate(SHAPES,1):
                use(k+suffix,lit=lit,mould=str(i))
    write(assets/"blockstates/casting_basin.json",dict(multipart=states))
    for key in NAMES:
        if key==BASIN:
            boxes=base(False)+fitted()+mould("gear",11.41)
        elif key.endswith("lining"):
            boxes=lining(key.startswith("green"))
        else:
            boxes=mould(key.split("_")[1],7,green=key.startswith("green"))
        write(assets/"models/item"/(key+".json"),model(boxes,key!=BASIN))
        write(assets/"items"/(key+".json"),dict(model=dict(type="minecraft:model",model="jugcraft:item/"+key)))
    write(data/"loot_table/blocks/casting_basin.json",dict(type="minecraft:block",pools=[dict(
        rolls=1,entries=[dict(type="minecraft:item",name="jugcraft:casting_basin")],
        condition=dict(type="minecraft:survives_explosion"))]))
    write(data/"recipe/casting_basin.json",{"type":"minecraft:crafting_shaped","category":"misc",
        "pattern":["P P","BCB","BFB"],"key":{"P":"#c:plates/steel","B":"minecraft:bricks",
        "C":"jugcraft:ceramic_crucible","F":"minecraft:furnace"},"result":{"id":"jugcraft:casting_basin","count":1},
        "fabric:load_conditions":[{"condition":"jugcraft:feature_enabled","feature":"machines"}]})
    write(data/"advancement/recipes/casting_basin.json",dict(
        parent="minecraft:recipes/root",criteria=dict(unlocked=dict(trigger="minecraft:inventory_changed",
            conditions=dict(items=[dict(items="jugcraft:bulk_steel_foundry")]))),
        requirements=[["unlocked"]],rewards=dict(recipes=["jugcraft:casting_basin"])))
