"""Shared resource output for small transport furnishings with hand-built model variants."""
import json
from home_art import model
from winter_fair import bounds

def generate(write,assets,data,entries,prefix,catalog,variants):
    lang_path=assets/"lang/en_us.json"
    lang=json.loads(lang_path.read_bytes())
    defs=[]
    tags={}
    gate=[{"condition":"jugcraft:feature_enabled","feature":"machines"}]
    for key,title,recipe,kind,build in entries:
        name=prefix+key
        filename=name+".json"
        item="jugcraft:"+name
        parts=build()
        lang["block.jugcraft."+name]=title
        defs.append(dict(id=name,kind=kind,box=bounds(parts)))
        tool="pickaxe" if kind in ("station","dial","bell","iron","beacon","indicator","clock","paving","loader","unloader","light","counter_bell") else "axe"
        if kind!="flag":tags.setdefault(tool,[]).append(item)
        def save(suffix,elements):
            loc="block/home/"+name+suffix
            obj=model(elements,"walnut")
            if kind in ("boards","tile","paving","station"):obj["textures"]["particle"]=next(iter(obj["textures"].values()))
            write(assets/("models/"+loc+".json"),obj)
            return "jugcraft:"+loc
        base=save("",parts)
        states={}
        def facing(suffix,loc):
            for i,d in enumerate(("north","east","south","west")):
                states["facing="+d+suffix]={"model":loc,"y":90*i}
        variants(key,kind,states,facing,base,save)
        write(assets/"blockstates"/filename,{"variants":states})
        write(assets/"items"/filename,{"model":{"type":"minecraft:model","model":base}})
        write(data/"loot_table/blocks"/filename,{"type":"minecraft:block","pools":[{"rolls":1,
            "condition":{"type":"minecraft:survives_explosion"},"entries":[{"type":"minecraft:item","name":item}]}]})
        ingredients=["jugcraft:"+s[1:] if s.startswith("@") else "minecraft:"+s for s in recipe.split()]
        write(data/"recipe"/filename,{"type":"minecraft:crafting_shapeless","category":"misc",
            "fabric:load_conditions":gate,"ingredients":ingredients,"result":{"id":item,"count":4 if kind in ("boards","tile","paving") else 1}})
        write(data/"advancement/recipes/misc"/filename,{"parent":"minecraft:recipes/root","fabric:load_conditions":gate,
            "criteria":{"material":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":ingredients[0]}]}}},
            "rewards":{"recipes":[item]}})
    assert len(defs)==len({d["id"] for d in defs})
    for tool,items in tags.items():
        path=data.parent/("minecraft/tags/block/mineable/"+tool+".json")
        tag=json.loads(path.read_bytes())
        tag["values"]=[v for v in tag["values"] if v not in items]+items
        write(path,tag)
    write(data/(catalog+".json"),defs)
    write(lang_path,lang)
