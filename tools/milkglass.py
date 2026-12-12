"""Milkglass Terraces herd and dairy assets. OpenAI Codex (GPT-6)."""
from lunaryan import A,D,J,M,read,save,recipe,discovery,loot,tag
import milkglass_art as art
import milkglass_porch
import rose_rind

CHEESE=dict(rose_rind="Rose Rind",crater_swiss="Crater Swiss",eclipse_blue="Eclipse Blue")
BLOCKS=dict(milkglass_calf_tile="Milkglass Calf Tile",milkglass_cheesecloth="Hanging Milkglass Cheesecloth",milkglass_cloud_cheese="Milkglass Cloud Cheese",
            honey_pear_toast="Honey Pear Toast",silver_clover_bed="Silver Clover Glass Bed",milkglass_tile="Milkglass Dairy Tile",
            moon_milk_can="Empty Moon Milk Can",filled_moon_milk_can="Full Moon Milk Can",
            milkglass_culture="Live Milkglass Culture",drained_moon_curds="Drained Moon Curds",
            moon_calf_plush="Moon Calf Plush",milkglass_vat="Milkglass Culture Vat",
            lunar_cheese_press="Lunar Cheese Press",lunar_aging_rack="Lunar Aging Rack")
for key,name in CHEESE.items():
    BLOCKS[key+"_wedge"]=name+" Wedge"
    BLOCKS[key+"_wheel"]=name+" Wheel"
ITEMS=dict(silver_clover="Silver Clover",moon_calf_carrier="Moon Calf Carrier",moon_cow_spawn_egg="Moon Cow Spawn Egg")
TEXT={
    "portions":"%s • %s of 4 wedges left",
    "dark":"Give this glass bed light level 9 or more.",
    "sprouting":"Silver clover • Growth %s of 4. Pick when the white flowers open.",
    "calf":"Still a calf. Feed silver clover to help it grow.",
    "cow":"Use an empty Moon Milk Can to milk. Feed silver clover to breed.",
    "refill":"More milk in %s s.",
    "space":"Open the carrier on a solid floor with space for a calf.",
    "vat":"Add a full Moon Milk Can and a Live Milkglass Culture. The starter stays in the vat.",
    "need_culture":"Milk in the vat. Add a Live Milkglass Culture or sneak-use empty-handed to take the milk back.",
    "need_milk":"Live starter ready. Add a full Moon Milk Can or sneak-use empty-handed to retrieve the starter.",
    "rack":"Add a whole Crescent Cream wheel. This shelf will make %s.",
    "cloth":"Hang Drained Moon Curds here. In one minute the hem turns gold and the Cloud Cheese is ready.",
    "press":"Add Drained Moon Curds to press a Crescent Cream wheel.",
    "paused_gold":"%s paused (%s s). Return Bellmarket Star Glass to a touching face.",
    "paused_blue":"%s paused (%s s). Cover and darken the front to light 7 or less. Remove adjacent Star Glass.",
    "paused_swiss":"%s paused (%s s). Light the front to 8 or open it to sky. Remove adjacent Star Glass.",
    "working":"%s • %s s remaining. Sneak-use empty-handed to cancel and retrieve ingredients.",
    "ready":"Ready • Use with an empty hand to collect %s.",
}

def block(key,variants,icon,wedge=None):
    save(A/"blockstates"/(key+".json"),dict(variants=variants))
    save(A/"items"/(key+".json"),dict(model=dict(type=M+"model",model=J+"block/"+icon)))
    loot(key,wedge)

def assets():
    milkglass_porch.generate()
    rose_rind.generate()
    for key in ITEMS:
        save(A/"models/item"/(key+".json"),dict(parent=M+"item/generated",textures=dict(layer0=J+"item/"+key)))
        save(A/"items"/(key+".json"),dict(model=dict(type=M+"model",model=J+"item/"+key)))
    for key in BLOCKS:
        def ref(n):return dict(model=J+"block/"+n)
        if key.endswith("_wheel"):
            prefix=key.removesuffix("_wheel")
            block(key,{"quarters="+str(n):ref(key+"_"+str(n)) for n in range(1,5)},key+"_4",prefix+"_wedge")
        elif key=="silver_clover_bed":
            block(key,{"growth="+str(i):ref(key+"_"+str(i)) for i in range(4)},key+"_3")
        elif key=="lunar_aging_rack":
            import lunar_racks
            lunar_racks.generate()
            loot(key,None)
        elif key=="milkglass_cheesecloth":
            states={f"batch={i},facing={direction}":dict(**ref(key+"_"+str(i if i<=3 else 0)),y=j*90)
                    for i in range(10) for j,direction in enumerate(("north","east","south","west"))}
            block(key,states,key+"_1")
        elif key in ("milkglass_vat","lunar_cheese_press"):
            limit={"milkglass_vat":5,"lunar_cheese_press":3}[key]
            states={f"batch={i},facing={direction}":dict(**ref(key+"_"+str(i if i<=limit else 0)),y=j*90)
                    for i in range(10) for j,direction in enumerate(("north","east","south","west"))}
            block(key,states,key+"_0")
        elif key in {"moon_milk_can","filled_moon_milk_can","milkglass_culture","drained_moon_curds","moon_calf_plush"}:
            block(key,{"facing="+direction:dict(**ref(key),y=i*90)
                       for i,direction in enumerate(("north","east","south","west"))},key)
        else:block(key,{"":ref(key)},key)
    path=A/"lang/en_us.json"
    strings=read(path)
    for prefix,table in [("dairy",TEXT),("block",BLOCKS),("item",ITEMS),("entity",{"moon_cow":"Moon Cow"})]:
        strings.update({prefix+".jugcraft."+k:v for k,v in table.items()})
    save(path,dict(sorted(strings.items())))
    tag("minecraft/tags/block/mineable/pickaxe",["milkglass_vat","silver_clover_bed","milkglass_tile","milkglass_calf_tile","moon_milk_can","filled_moon_milk_can"])
    tag("minecraft/tags/block/mineable/axe",["lunar_cheese_press","lunar_aging_rack"])

def recipes():
    iron="#minecraft:iron_ingot";plank="#minecraft:spruce_planks";glass="#minecraft:glass"
    recipe("milkglass_cheesecloth",[" S ","WWW"],dict(S="#minecraft:string",W="#minecraft:white_wool"))
    save(D/"recipe/honey_pear_toast.json",dict(type=M+"crafting_shapeless",category="misc",
        ingredients=[J+"milkglass_cloud_cheese",J+"moon_pear",J+"silver_comb",M+"bread"],
        result=dict(id=J+"honey_pear_toast",count=2)))
    discovery("drained_moon_curds","milkglass_cheesecloth")
    recipe("rose_rind_wheel",[" C ","CSC"," C "],dict(C="milkglass_cloud_cheese",S="rose_salt"))
    discovery("milkglass_cloud_cheese","honey_pear_toast","rose_rind_wheel")
    recipe("silver_clover_bed",["GGG","GCG","IDI"],dict(G=glass,C="silver_clover",D="#minecraft:dirt",I=iron))
    recipe("moon_milk_can",[" I ","I I"," I "],dict(I="#minecraft:iron_nugget"))
    recipe("milkglass_vat",["G G","G G","ISI"],dict(G=glass,I=iron,S="lunar_selenite"))
    recipe("lunar_cheese_press",["PPP","PIP","PSP"],dict(P=plank,I=iron,S="lunar_selenite"))
    recipe("lunar_aging_rack",["PPP","I I","PSP"],dict(P=plank,I=iron,S="lunar_selenite"))
    recipe("milkglass_tile",["IC","CI"],dict(I="lunaryan_ivory",C="silver_clover"),8)
    recipe("milkglass_calf_tile",[" T ","TPT"," T "],dict(T="milkglass_tile",P="moon_pear"),4)
    discovery("milkglass_tile","milkglass_calf_tile")
    discovery("silver_clover","silver_clover_bed","moon_milk_can","milkglass_tile")
    discovery("milkglass_culture","milkglass_vat","lunar_cheese_press","lunar_aging_rack")
    discovery("crescent_cream_wheel","lunar_aging_rack")

if __name__=="__main__":
    art.generate()
    assets()
    recipes()
