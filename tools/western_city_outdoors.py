"""Compile the shoreline and grove revisions against the read-only November 18 regional reference."""
import argparse
import gzip
import json
from pathlib import Path

from town_voxels import S

ROOT=Path(__file__).resolve().parents[1]
DATA=ROOT/"src/main/resources/data/jugcraft/town"
ORIGIN=(1296,114,400)
DECK=-50
AIR=S("air")
NORTH=((-236,48),(-233,44),(-226,42),(-217,40),(-210,37),(-205,34),(-202,31))
SOUTH=((-236,151),(-232,159),(-223,167),(-208,176),(-195,184),(-183,189),(-174,192),(-168,194))


class Reference:
    def __init__(self, regions):
        from western_city_survey import chunks, value
        self.sections={}
        self.block_entities=set()
        for cx,cz,root in chunks(regions,(ORIGIN[0]-250,ORIGIN[2]-5,ORIGIN[0]-143,ORIGIN[2]+205)):
            for sec in value(root,"sections",(10,[]))[1]:
                raw=value(sec,"block_states",{})
                palette=[]
                for entry in value(raw,"palette",(10,[]))[1]:
                    if isinstance(entry,str):
                        palette.append(entry)
                    else:
                        name=value(entry,"id",value(entry,"Name",value(entry,"")))
                        props=value(entry,"properties",value(entry,"Properties",{}))
                        palette.append(S(name,**{k:v[1] for k,v in props.items()}))
                if palette:
                    bits=max(4,(len(palette)-1).bit_length())
                    self.sections[cx,value(sec,"Y"),cz]=(palette,value(raw,"data",[]),bits)
            for e in value(root,"block_entities",(10,[]))[1]:
                self.block_entities.add(tuple(value(e,k)-ORIGIN[i] for i,k in enumerate(("x","y","z"))))

    def state(self,pos):
        x,y,z=(a+b for a,b in zip(pos,ORIGIN))
        palette,data,bits=self.sections[x//16,y//16,z//16]
        per=64//bits
        i=(y%16)*256+(z%16)*16+x%16
        return palette[0 if not data else (data[i//per]>>(i%per*bits)) & ((1<<bits)-1)]


def line(points):
    route=[]
    for (x,z),(nx,nz) in zip(points,points[1:]):
        length=max(abs(nx-x),abs(nz-z))
        for i in range(length):
            point=(round(x+(nx-x)*i/length),round(z+(nz-z)*i/length))
            if not route or point!=route[-1]:
                route.append(point)
    return route+[points[-1]]


def boardwalks(ref,base):
    changes={}
    guards={}
    def state(pos):
        return base.get(pos) or ref.state(pos)
    def set_air_or_water(pos,want):
        current=state(pos)
        if pos in base or pos in ref.block_entities or current.split("[")[0] not in (AIR,S("water")):
            raise ValueError(f"Boardwalk touches {current} at {pos}")
        changes[pos]=want
    for waypoints in (NORTH,SOUTH):
        route=line(waypoints)
        deck={(x+dx,z+dz) for x,z in route for dx in range(-2,3) for dz in range(-2,3) if abs(dx)+abs(dz)<=2}
        if waypoints==NORTH:
            deck.update((x,z) for x in range(-203,-200) for z in (29,30))
        for x,z in sorted(deck):
            pos=x,DECK,z
            if pos in base:
                # The first boards meet the existing paved quay from its end.
                if base[pos] not in (S("polished_andesite"),S("stone_bricks"),S("polished_tuff")):
                    raise ValueError(f"Blocked quay connection {pos} {base[pos]}")
                continue
            if state(pos)!=AIR:
                if max(abs(x-route[-1][0]),abs(z-route[-1][1]))<=3 and state(pos).split("[")[0] in (S("sand"),S("grass_block")):
                    guards[pos]=state(pos)
                    continue
                raise ValueError(f"Deck meets terrain at {pos} {state(pos)}")
            edge=any((x+dx,z+dz) not in deck for dx,dz in ((-1,0),(1,0),(0,-1),(0,1)))
            material=S("stripped_dark_oak_log",axis="z") if edge else S("spruce_planks")
            if waypoints==NORTH and z==29:
                material=S("spruce_stairs",facing="south")
                below=x,DECK-1,z
                if state(below)!=S("sand"):raise ValueError("Missing north beach landing")
                guards[below]=state(below)
            set_air_or_water(pos,material)
            for y in (DECK+1,DECK+2,DECK+3):
                at=x,y,z
                if state(at)!=AIR:
                    raise ValueError(f"Headroom is occupied at {at} {state(at)}")
                guards[at]=AIR
        # An open balustrade leaves both end landings clear. Piles sit above the sampled
        # bed. A basket lantern marks alternate bents.
        for i in range(5,len(route)-4,8):
            x,z=route[i]
            # Find the two outside edge boards in the cross-section closest to the normal.
            vx,vz=route[i+1][0]-route[i-1][0],route[i+1][1]-route[i-1][1]
            candidates=[(xx,zz) for xx,zz in deck if max(abs(xx-x),abs(zz-z))<=3 and abs((xx-x)*vx+(zz-z)*vz)<=1]
            for side in (-1,1):
                xx,zz=max(candidates,key=lambda p:(side*((p[0]-x)*vz-(p[1]-z)*vx),p))
                top=xx,DECK,zz
                if top not in changes: continue
                y=DECK-1
                while y>=-95 and state((xx,y,zz)).split("[")[0] in (AIR,S("water")):
                    set_air_or_water((xx,y,zz),S("stripped_spruce_log",axis="y"));y-=1
                if y < -95: raise ValueError(f"Unsupported piling at {top}")
                bed=state((xx,y,zz)).split("[")[0]
                # Record underwater plants as part of the exact reversible piling footprint.
                if bed in (S("seagrass"),S("tall_seagrass"),S("kelp"),S("kelp_plant")):
                    while y>=-95 and state((xx,y,zz)).split("[")[0] in (S("water"),S("seagrass"),S("tall_seagrass"),S("kelp"),S("kelp_plant")):
                        if (xx,y,zz) in ref.block_entities:raise ValueError("Block entity in pile")
                        changes[xx,y,zz]=S("stripped_spruce_log",axis="y");y-=1
                ground=state((xx,y,zz))
                if ground.split("[")[0] not in {S(n) for n in ("stone","gravel","sand","sandstone","dirt","clay","andesite","granite","diorite","deepslate","grass_block")}:
                    raise ValueError(f"Unexpected bed at {(xx,y,zz)}: {ground}")
                guards[xx,y,zz]=ground
                set_air_or_water((xx,DECK+1,zz),S("dark_oak_fence"))
                if side==-1 and (i-5)%16==0:
                    set_air_or_water((xx,DECK+2,zz),S("lantern"))
    return export(ref,base,changes,guards)


def quay_lights(boardwalk):
    """Add lamps to unlit bents and both beach landings of the original reversible plan."""
    surveyed = {(x,y,z): after for x,y,z,_,after in boardwalk["changes"]}
    surveyed.update({(x,y,z): state for x,y,z,state in boardwalk["guards"]})
    changes, guards = {}, {}

    def add(pos, state):
        if surveyed.get(pos) != AIR:
            raise ValueError(f"Missing surveyed air for quay light at {pos}")
        changes[pos] = state

    for x,z in ((-225,40),(-209,34),(-226,162),(-210,173),(-194,182),(-178,189)):
        support = x,DECK+1,z
        if surveyed.get(support) != S("dark_oak_fence"):
            raise ValueError(f"Missing original bollard at {support}")
        guards[support] = surveyed[support]
        add((x,DECK+2,z), S("lantern"))
    # Beacon on the side of the timber approach, clear of the steps and sand.
    for x,z in ((-204,31),(-169,192)):
        deck = x,DECK,z
        if surveyed.get(deck) != S("stripped_dark_oak_log",axis="z"):
            raise ValueError(f"Missing landing rim at {deck}")
        guards[deck] = surveyed[deck]
        add((x,DECK+1,z), S("dark_oak_fence"))
        add((x,DECK+2,z), S("lantern"))
    return {"origin":list(ORIGIN), "changes":[[*p,AIR,state] for p,state in sorted(changes.items())],
            "guards":[[*p,state] for p,state in sorted(guards.items())]}


def grove(ref,base):
    changes={};guards={}
    for x in range(-169,-153):
        for z in range(108,126):
            for y in range(-49,-39):
                p=x,y,z
                if p in base: continue
                before=ref.state(p)
                if before.split("[")[0] in (S("oak_leaves"),S("leaf_litter")) or (before.split("[")[0]==S("oak_log") and y>=-47):
                    changes[p]=AIR
                # The chest, original timber and masonry are part of a furnished structure.
                # No cellar floor, stair, chest, torch or supporting terrain is removed.
    # A short footpath links the two ends of the original woodland pocket. Only
    # its grass or dirt top is dressed; the original steps and access to the chest remain.
    for x in (-168,-167):
        for z in range(108,126):
            for y in range(-44,-51,-1):
                p=x,y,z
                if p in base:continue
                before=ref.state(p)
                if before.split("[")[0] not in (S("dirt"),S("grass_block")):continue
                if all(changes.get((x,y+dy,z),ref.state((x,y+dy,z)))==AIR for dy in (1,2)):
                    changes[p]=S("dirt_path")
                break
    return export(ref,base,changes,guards)


def export(ref,base,changes,guards):
    overlap=changes.keys()&ref.block_entities
    if overlap:raise ValueError(f"Block entity overlap: {overlap}")
    if changes.keys()&base.keys():raise ValueError("Outdoor revisions overlap the waterfront journal")
    rows=[[*pos,ref.state(pos),state] for pos,state in sorted(changes.items(),key=lambda p:(p[0][1],p[0][0],p[0][2])) if ref.state(pos)!=state]
    keep=[[*pos,state] for pos,state in sorted(guards.items()) if pos not in changes]
    return {"origin":list(ORIGIN),"changes":rows,"guards":keep}


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--regions",type=Path,required=True,help="Offline November 18 reference region directory")
    parser.add_argument("--base",type=Path,default=DATA/"western_waterfront.json.gz")
    a=parser.parse_args()
    ref=Reference(a.regions)
    with gzip.open(a.base,"rt",encoding="utf8") as inp:plan=json.load(inp)
    base={(x,y,z):plan['palette'][idx] for x,y,z,idx in plan['cells'] if -248<=x<=-150 and -100<=y<=-36}
    for key,build in (("boardwalks",boardwalks),("grove",grove)):
        outs=build(ref,base)
        write_plan(key,outs)
        if key=="boardwalks":
            write_plan("quaylights",quay_lights(outs))


def write_plan(key,outs):
    p=DATA/f"western_{key}.json.gz"
    with p.open("wb") as file, gzip.GzipFile(filename="",mode="wb",fileobj=file,mtime=0) as stream:
        stream.write(json.dumps(outs,separators=(",",":")).encode())
    print(key,len(outs["changes"]),"changes,",len(outs["guards"]),"clearances and bearings")

if __name__=="__main__":
    main()
