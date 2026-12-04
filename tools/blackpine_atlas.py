"""A placeable pop-up book. The in-game pages and the offline edition share travel and reward notes."""
import json
from blush_art import bar as b, disk, mesh
from model_writer import FACING_Y

TRAILS=("post","mill","belfry","theatre","fort","waxworks","depot","hall")
BOOK="blackpine_atlas"
ID="jugcraft:"+BOOK


def base():
    out=[b(8,0,8,15.8,.61,10.84,"pine"),b(8,.6,8,.81,.85,10.83,"walnut"),
         b(7.9,.57,1.64,.86,.18,2.13,"red"),b(7.9,.31,.68,1.14,.28,.41,"gold")]
    for s in (-1,1):
        x=8+3.78*s
        out += [b(x,.61,8,7.21,.88,10.11,"page"),b(x,1.49,8,7.13,.21,10.04,"linen"),
                b(x,1.7,3.53,5.9,.055,.21,"gold"),b(x,1.7,12.52,5.9,.055,.21,"gold")]
        for i in range(3):
            out.append(b(x,1.7,4.05+i*.38,4.5-(i%2)*1.2,.05,.14,"walnut"))
        for z in (3,13):out.append(b(8+s*7.56,.03,z,.58,.65,.84,"gold"))
    return out


def fir(x,z,height):
    u=height/5
    out=[b(x,1.7,z,.54,u,.54,"walnut")]
    for i in range(3):
        d=(2.05-.57*i)*u
        y=1.7+u*(1+1.24*i)
        out += [b(x,y,z,d,1.13*u,d,"pine"),b(x,y+1.13*u,z,d+.04,.32*u,d+.04,"linen")]
    return out


def tower(x,z,w,h,tone,roof,levels=3):
    out=[b(x,1.7,z,w,h,w,tone),b(x,1.7+h-.62,z,w+.1,.62,w+.1,"gold")]
    for i in range(levels):
        d=(w+.97)*(1-i/levels)
        out.append(b(x,1.7+h+i*.79,z,d,.79,d,roof if i<levels-1 else "linen"))
    for y in (2.43,1.7+h-1.69):
        out.append(b(x,y,z-w/2,.65,.85,.13,"glow"))
    return out


def scene(key):
    out=base()
    if key=="hall":
        for x in (3.08,12.92):
            for z,h in ((7.48,7),(10.83,10)):out+=tower(x,z,2.11,h,"ink","violet")
        out+=tower(8,9.3,5.19,7.38,"walnut","ink")
        out += [b(8,1.7,6.52,2.04,4.22,.63,"black"),b(8,5.8,6.15,1.43,1,.24,"gold")]
        for s in (-1,1):
            for i in range(3):out.append(b(8+s*(.79+i*.58),6.39+i*.55,6.14,.71,.79,.34,"grain"))
    elif key=="belfry":
        out+=tower(8,9,5,4,"walnut","ink",1)
        for x in (6.04,9.96):
            for z in (7.15,10.85):out.append(b(x,6.49,z,.56,4.55,.56,"walnut"))
        for i in range(4):out.append(b(8,11+i*.83,9,5.6-1.35*i,.83,5.6-1.35*i,"blue"))
        for y,r,h in ((7.4,1.43,.48),(7.88,1,1.42),(9.3,.49,1.7)):out+=disk(8,y,9,r,h,"gold")
        out += fir(2.88,8.9,5)+fir(13.14,8.9,6)
    elif key=="fort":
        for x in (3.67,12.33):
            out+=tower(x,9,3.16,7,"ink","blue",2)
            for dx in (-1.4,1.4):out.append(b(x+dx,9.32,7.56,.76,1.14,.86,"copper"))
        out+=tower(8,9.8,4.42,9,"blue","ink",2)
        out += [b(8,7.24,7.52,3,3,.24,"gold"),b(8,7.53,7.34,2.42,2.42,.17,"linen"),
                b(8,8.71,7.21,.23,.91,.14,"ink"),b(8.37,8.71,7.21,.91,.23,.14,"ink"),
                b(8,1.7,7.09,6,3.67,1.63,"silver"),b(8,1.7,6.24,1.94,2.91,.22,"black")]
    elif key=="waxworks":
        out+=tower(8,9,5.6,5,"clay","copper",3)
        for x,z,h in ((2.93,9,8),(4.23,6.76,5),(12.66,9,9),(11.5,6.58,4.36)):
            out+=disk(x,1.7,z,1.03,h,"linen")+disk(x,1.7,z,1.19,.86,"gold")
            out += [b(x,1.7+h,z,.24,.5,.24,"black"),b(x,2.18+h,z,.89,1.12,.91,"glow"),
                    b(x+.19,3.30+h,z,.42,.71,.43,"grain")]
    elif key=="theatre":
        for x in (3.64,12.36):out+=tower(x,9,2.42,6.84,"violet","lilac")
        out+=tower(8,9.38,5.78,7.31,"red","violet")
        for s in (-1,1):
            out += [b(8+s*1.38,1.7,6.38,1.03,4.25,.48,"lilac"),b(8+s*1.01,5.31,6.17,1.81,.69,.61,"lilac")]
        out.append(b(8,1.7,6.35,1.76,3.62,.34,"black"))
        for dx,dy in ((1,0),(-1,0),(0,1),(0,-1),(0,0)):
            out.append(b(8+dx,8+dy,5.94,1.12,1.1,.67,"gold" if dx==dy else "lilac"))
    else:
        tone,roof={"post":("red","pine"),"mill":("pine","red"),"depot":("walnut","red")}[key]
        out+=tower(8,9.17,6.12,4.72,tone,roof)
        out.append(b(8,1.7,6.04,1.55,2.81,.23,"walnut"))
        for x in (6.02,9.98):out.append(b(x,3.21,6.04,1,1.13,.25,"glow"))
        if key=="mill":
            out+=tower(4.01,9.34,2.57,7.53,"walnut","pine")
            out.append(b(4,7.42,7.29,1,1,1.61,"gold"))
            for dx,dy in ((1,1),(-1,1),(1,-1),(-1,-1)):
                for i in range(1,5):out.append(b(4+dx*i*.74,7.51+dy*i*.74,6.64,.83 if i<2 else 1.26,.86,.46,"linen"))
            out+=fir(13.17,9,5)
        elif key=="post":
            out+=fir(3.18,9,7)
            for x,z,h in ((12.67,9,3),(12.68,6.68,1.83),(10.77,5.87,1.32)):
                out += [b(x,1.7,z,1.68,h,1.6,"red"),b(x,1.7,z,.46,h+.08,1.66,"gold"),
                        b(x,1.7+h,z,.92,.37,.42,"gold")]
            out.append(b(8,6.1,5.85,2.83,1.68,.34,"linen"))
            for s in (-1,1):out.append(b(8+s*.66,6.94,5.64,.91,.34,.18,"red"))
            out.append(b(8,6.63,5.64,.56,.34,.18,"red"))
        else:
            for x in (3.49,12.46):
                for i in range(5):out.append(b(x,1.7+i*1.23,9,1.76,1.23,1.83,"linen" if i%2 else "red"))
            out.append(b(9.21,7.13,9,2.16,3,2.13,"clay"))
            for x in (8.68,9.71):
                out += [b(x,10.13,9,.81,1.25,.79,"red"),b(x,11.38,9,.9,.47,.9,"linen"),
                        b(x,11.85,8.73,.94,.97,1.42,"ink")]
    return out


def pages(data):
    import long_night_guide as guide
    reg=guide.reg
    kit=guide.data
    prefix="jugcraft:krampus_"
    stops=[]
    paths={}
    icons=dict(post="stolen_ribbon",mill="black_mark",belfry="winter_seal",hall="long_night_crown")
    paths.update(winter_seal="belfry",rimeheart="belfry",royal_seal="hall",long_night_crown="hall",
                 aurora_bridle="hall",throne="hall",gilt_bellstone="belfry",midnight_star="hall")
    for site,trail,title,sign,action,prize in guide.STOPS:
        h=reg.HOUSES.get(site)
        if h:
            icons[trail]=h.effigy
            for k in (h.token,h.favor,h.altar,h.effigy,*guide.treasury.SETS[site]):paths[k]=trail
            action="Use a Stolen Ribbon on the mask to invite "+h.title_lord+". "+action
        if trail=="hall":
            action+=" Dodge on the third bell. Keep moving as the bells speed up. In the last ring, the center is safe."
        for k in guide.decor.GROUPS.get(site,()):paths[k]=trail
        stops.append(dict(icon=prefix+icons[trail],title=title,group="Travel",note=sign+". "+action+" "+prize,trail=trail))
    assert tuple(s["trail"] for s in stops)==TRAILS
    for k in guide.decor.GROUPS["krampus"]:paths[k]="hall"
    goods=[]
    for k in [*kit.ITEMS,*kit.TILES,*guide.decor.PIECES]:
        if k in kit.ITEMS:group,note="Supplies and rewards",kit.HINTS[k]
        else:
            group,note=guide.source(k)
            if k in guide.decor.LIGHTS:note+=" Use an empty hand to switch the light."
            if k in kit.COPIES:note+=" Place your original between two Black Marks to copy it."
        cells=[]
        count=1
        if k in kit.RECIPES:
            pattern,keys,count=kit.RECIPES[k]
            for row in pattern:
                cells.extend(kit.rid(keys[c]) if c!=" " else "" for c in row.ljust(3))
            cells+=[""]*(9-len(cells))
        goods.append(dict(icon=prefix+k,title="",group=group,note=note,trail=paths.get(k,""),cells=cells,count=count))
    goals=[]
    for file in sorted((data/"advancement/long_night").glob("*.json")):
        doc=json.loads(file.read_bytes())
        goal=file.stem
        icon=doc["display"]["icon"]["id"]
        goals.append(dict(icon=icon,title=doc["display"]["title"]["translate"],group="Milestones",
                          note=doc["display"]["description"]["translate"],trail=paths.get(icon.removeprefix(prefix),""),
                          goal=goal,count=len(doc["criteria"])))
    goals.sort(key=lambda g:g["goal"]!="root")
    assert len(goods)==120 and len(goals)==21
    return dict(stops=stops,goods=goods,goals=goals)


def generate(write,assets,data):
    import civic_studies
    variants={}
    for i,key in enumerate(TRAILS):
        model=mesh(scene(key))
        for mat in model["textures"]:
            shade="pine" if mat=="particle" else mat
            assert shade in civic_studies.PALETTE
            model["textures"][mat]="jugcraft:block/market_study_"+shade
        name=BOOK+"_"+key
        write(assets/f"models/block/{name}.json",model)
        for f,y in FACING_Y.items():
            variants[f"facing={f},page={i}"]={"model":"jugcraft:block/"+name,"y":y}
    write(assets/f"blockstates/{BOOK}.json",{"variants":variants})
    write(assets/f"items/{BOOK}.json",{"model":{"type":"minecraft:model","model":"jugcraft:block/"+BOOK+"_hall"}})
    write(data/f"loot_table/blocks/{BOOK}.json",{"type":"minecraft:block","pools":[{"rolls":1,
        "condition":{"type":"minecraft:survives_explosion"},"entries":[{"type":"minecraft:item","name":ID}]}]})
    write(data/f"recipe/{BOOK}.json",{"type":"minecraft:crafting_shapeless","category":"misc",
        "ingredients":["minecraft:book","minecraft:snowball","minecraft:gold_nugget","minecraft:ink_sac"],"result":{"id":ID}})
    write(data/f"advancement/recipes/krampus/{BOOK}.json",{"parent":"minecraft:recipes/root",
        "criteria":{"found":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":"minecraft:book"}]}}},
        "rewards":{"recipes":[ID]}})
    tag=data.parent/"minecraft/tags/block/mineable/axe.json"
    tools=json.loads(tag.read_bytes())
    if ID not in tools["values"]:tools["values"].append(ID)
    write(tag,tools)
    lang=assets/"lang/en_us.json"
    names=json.loads(lang.read_bytes())
    names["block.jugcraft."+BOOK]="Blackpine Pop-Up Atlas"
    write(lang,names)
    lang.write_text(json.dumps(names,ensure_ascii=False,indent=2)+"\n",encoding="utf8",newline="\n")
    write(data/"blackpine_atlas.json",pages(data))
