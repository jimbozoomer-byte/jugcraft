"""Shared survival, block, collision and guide output for architectural sets."""
from asset_png import save_rgba
from dataclasses import dataclass
from collections import defaultdict
import json

@dataclass(frozen=True)
class Piece:
    key: str
    title: str
    ingredients: str
    kind: str
    make: object
    material: str = "stone"
    count: int = 1
    boxes: tuple = ()
    light: int = 0

def members(kit):
    for key,(_,_,_,_,trim) in kit.STONE.items():
        for form in ("","_slab","_stairs",*(("_wall",) if trim else ())):
            yield kit.PREFIX+key+form
    for p in kit.pieces():
        yield kit.PREFIX+p.key

def kits():
    import citadel, millworks, pattern_shop, sunline
    return citadel,millworks,pattern_shop,sunline

from functools import cache

@cache
def names():
    return {key for kit in kits() for key in members(kit)}

def page(kit,title,icon,lines,keys):
    names={p.key:p.title for p in kit.pieces()}
    names.update({k:v[0] for k,v in kit.STONE.items()})
    return dict(title=title,icon="jugcraft:"+kit.PREFIX+icon,text=lines,
                steps=[dict(item="jugcraft:"+kit.PREFIX+k,label=names[k]) for k in keys.split()])

def oriented(states,part,suffix=""):
    for i,d in enumerate(("north","east","south","west")):
        states["facing="+d+suffix]=dict(model=part,y=i*90)

def generate(write,assets,data):
    import construction,diagonal_connections as dg,bluebell_data
    from home_art import model
    from winter_fair import bounds
    from yard_surfaces import masonry
    lang=assets/"lang/en_us.json"
    labels=json.loads(lang.read_bytes())
    tags=defaultdict(list)
    rows=[]
    art=assets/"textures/block/home"
    art.mkdir(parents=True,exist_ok=True)
    def tag(path,name):
        tags[path].append("jugcraft:"+name)
    def mdl(key,obj):
        write(assets/("models/block/"+key+".json"),obj)
        return "jugcraft:block/"+key
    for kit in kits():
        pre=kit.PREFIX
        assert len(set(members(kit)))==kit.COUNT
        gate=[{"condition":"jugcraft:feature_enabled","feature":kit.FEATURE}]
        def ingredient(x):
            return "jugcraft:"+pre+x[1:] if x.startswith("$") else "jugcraft:"+x[1:] if x.startswith("@") else "minecraft:"+x
        def recipe(name,source,body,count=1,tail=""):
            out="jugcraft:"+name+tail
            trigger={"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":source}]}}
            write(data/("recipe/"+name+tail+".json"),{**body,"fabric:load_conditions":gate,"result":dict(id="jugcraft:"+name,count=count)})
            write(data/("advancement/recipes/building_blocks/"+name+tail+".json"),
                  {"parent":"minecraft:recipes/root","fabric:load_conditions":gate,
                   "criteria":{"source":trigger},"rewards":{"recipes":[out]}})
        def craft(name,inputs,n):
            items=list(map(ingredient,inputs.split()))
            assert 1<=len(items)<=9
            recipe(name,items[0],dict(type="minecraft:crafting_shapeless",category="building",ingredients=items),n)
        def register(name,title,material,kind,states,inv=None,boxes=(),light=0,base=""):
            rows.append(dict(id=name,kind=kind,material=material,boxes=boxes,light=light,base=base))
            tag("minecraft/tags/block/mineable/"+dict(wood="axe",cloth="hoe").get(material,"pickaxe"),name)
            bluebell_data.piece(write,assets,data,labels,name,title,states,inv)
        # Resolve shared names before writing. Millworks uses its jade palette
        # on both trim and masonry. An intermediate image defeats PNG reuse.
        textures = {}
        for k,(title,col,style,inputs,wall) in kit.STONE.items():
            name=pre+k
            mat="metal" if style in ("steel","rib","tread") else "stone"
            tex="jugcraft:block/home/"+name
            img=kit.surface(k,col,style) if style in kit.CUSTOM else masonry(name,col,style)
            textures[name] = img
            base=mdl(name,dict(parent="minecraft:block/cube_all",textures={"all":tex}))
            register(name,title,mat,"cube",{"variants":{"":{"model":base}}})
            craft(name,inputs,4)
            sides=dict(top=tex,bottom=tex,side=tex)
            for form,pattern,n in [("slab",["XXX"],6),("stairs",["X  ","XX ","XXX"],4),("wall",["XXX","XXX"],6)]:
                if form=="wall" and not wall:continue
                key=name+"_"+form
                inv=key
                if form=="stairs":
                    for suf,parent in [("","stairs"),("_inner","inner_stairs"),("_outer","outer_stairs")]:
                        mdl(key+suf,dict(parent="minecraft:block/"+parent,textures=sides))
                    states=construction.stairs_blockstate("jugcraft:block/"+key)
                elif form=="slab":
                    states={"variants":{"type=double":{"model":base}}}
                    for half,suf in [("bottom",""),("top","_top")]:
                        loc=mdl(key+suf,dict(parent="minecraft:block/slab"+suf,textures=sides))
                        states["variants"]["type="+half]={"model":loc}
                else:
                    for end in ("post","side","side_tall","inventory"):
                        parent="wall_inventory" if end=="inventory" else "template_wall_"+end
                        mdl(key+"_"+end,dict(parent="minecraft:block/"+parent,textures={"wall":tex}))
                    inv+="_inventory"
                    states=json.loads(json.dumps({"multipart":dg.vanilla_wall(key)[0]}).replace("minecraft:block/","jugcraft:block/"))
                    tag("jugcraft/tags/block/connects_diagonally",key)
                    tag("minecraft/tags/block/walls","diagonal_"+key)
                    tag("minecraft/tags/block/mineable/pickaxe","diagonal_"+key)
                    dg.write_standard_wall(write,assets,"jugcraft",key)
                for reg in ("block","item"):
                    tag("minecraft/tags/"+reg+"/"+("stairs" if form=="stairs" else form+"s"),key)
                register(key,title+" "+form.title(),mat,form,states,inv,base=name)
                item="jugcraft:"+name
                recipe(key,item,dict(type="minecraft:crafting_shaped",category="building",pattern=pattern,key={"X":item}),n)
                recipe(key,item,dict(type="minecraft:stonecutting",ingredient=item),2 if form=="slab" else 1,"_cut")
        textures.update(kit.textures())
        for tex,img in textures.items():
            save_rgba(img, art/(tex+".png"))
        for p in kit.pieces():
            name=pre+p.key
            def save(suf,parts):
                particle=next(iter(parts[0]["faces"].values()))["texture"][1:] if parts else "iron"
                return mdl(name+suf,model(parts,particle) if parts else {"parent":"minecraft:block/block","textures":{"particle":"minecraft:block/iron_block"},"elements":[]})
            parts=p.make()
            loc=save("",parts)
            state=kit.states(p,loc,save)
            if state is None:
                variants={}
                oriented(variants,loc)
                state={"variants":variants}
            register(name,p.title,p.material,p.kind,state,boxes=p.boxes or [bounds(parts)],light=p.light)
            craft(name,p.ingredients,p.count)
            if p.kind=="ladder":tag("minecraft/tags/block/climbable",name)
            if p.kind in ("gate","swing","shutter"):
                table=data/("loot_table/blocks/"+name+".json")
                obj=json.loads(table.read_bytes())
                obj["pools"][0]["entries"][0]["condition"]={
                    "type":"minecraft:match_block","blocks":"jugcraft:"+name,"state":{"half":"lower"} if p.kind in ("gate","swing") else {"part":"top"}}
                write(table,obj)
                if p.kind in ("gate","swing"):
                    for reg in ("block","item"):tag("minecraft/tags/"+reg+"/doors",name)
        for target,source in getattr(kit,"REORIENT",()):
            item="jugcraft:"+pre+source
            recipe(pre+target,item,dict(type="minecraft:crafting_shapeless",category="building",ingredients=[item]),tail="_from_"+source)
    for path,values in tags.items():
        dst=data.parent/(path+".json")
        obj=json.loads(dst.read_bytes()) if dst.exists() else {"replace":False,"values":[]}
        obj["values"]=[v for v in obj["values"] if v not in values]+values
        write(dst,obj)
    write(data/"builders_yard.json",rows)
    write(lang,labels)
    lang.write_text(json.dumps(labels,ensure_ascii=False,indent=2)+"\n",encoding="utf8",newline="\n")
