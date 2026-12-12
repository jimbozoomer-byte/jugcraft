"""Build the Meridian shop stock, flat sky realm and optional late Dream Study recipes."""
import json
from asset_png import save_rgba
from model_writer import FACING_Y
from santa_table import LOAD_CONDITIONS
import meridian_art as art
import meridian_elves as elves
import hour_keepers as keepers
import hour_glass as glass
import meridian_workshop as workshop

DEEP = glass.TILES | glass.BOXES | glass.KEYS
HOURS = dict(
    winding="The gears are turning. Stay by the dial for a few seconds while the hall opens.",
    blocked="The hall could not open safely. You can still use the market and return home.",
    welcome="The Thirteenth Hour. Walk towards any keeper. Use I, II and III. Sneak and use any key to hear and read the clue. Sneak and use the south dial to meet Iona in the Infinite Workshop. Your progress survives the crossing. /meridian market returns upstairs. /meridian leave goes home.",
    back="Back in the market. Your original return time still applies.",
    court="%s   •   %s", echo="Repeat %s   •   %s of 3",
    mirror="Mirror %s   •   Read backwards and swap I with III   •   %s of 3",
    king="Hour %s of 0–12. Reach %s.   I +1   II +4   III seal",
    solved="Complete   •   %s",
    bow="%s bows. A new pattern is yours.",
    complete="The keepers fall silent. Look south. The eye above the market arch is open.",
    pending="Make room and use /meridian gifts to collect your remaining music boxes.",
    gift="Received %s. Use it as a pattern at the press.",
    stamp="Keep the box in your off hand. Press one Dream Bearing for a copy, eight Midnight Enamel for inlays or eight Porcelain Bricks for lights.",
    miss="Listen again. %s",
    music="Use or pulse to play. Also a reusable pattern at the Clockmaker’s Press.",
    keys="Use or pulse for a note. In the Thirteenth Hour, sneak and use for the clue.",
    deeper="In the market, sneak and use the dial under the north arch to visit the Thirteenth Hour.",
)

PREFIX = "jugcraft:meridian_"
ITEMS = {"bearing":"Dream Bearing", "pocket_watch":"Meridian Pocket Watch"}
RECIPES = {
    "tower_clock": (["BBB","BCB","BGB"],dict(B=PREFIX+"brass_frame",C=PREFIX+"mantel_clock",G=PREFIX+"bearing"),"G"),
    "dial": ([" A ","BCB"," I "],dict(A="amethyst_shard",B="jugcraft:brass_ingot",C="clock",I="jugcraft:oneiric_imprint"),"I"),
    "pocket_watch": ([" G ","BCB"," D "],dict(G="gold_nugget",B=PREFIX+"bearing",C="clock",D=PREFIX+"dial"),"B"),
    "orrery": (["AGA"," B ","LLL"],dict(A="amethyst_shard",G="glowstone",B=PREFIX+"bearing",L="lapis_lazuli"),"B"),
    "music_box": ([" S ","BNB","SSS"],dict(S="cherry_planks",B=PREFIX+"bearing",N="note_block"),"B"),
    "gear_press": (["IPI"," B ","III"],dict(I="iron_ingot",P="piston",B=PREFIX+"bearing"),"B"),
}
MESSAGES = dict(crossing="Use in the Overworld during an active Clockwork vision. Leave with /meridian leave.",
    tower="Place from the lower left of a clear 3 × 3 wall. Use to read Overworld time.",
    craft="Fits a pocket watch, tower clock, press, music box or orrery.",
    imprint="Craft a Dream Dial, or trade with Brindle in Meridian.",
    press="Hold 8 Midnight Enamel and an imprint in your other hand to stamp a frieze. Pair a Lucid Imprint with a Pattern Imprint to press a bearing.",
    phase="Overworld lunar day %s of 8. Next full moon in %s days.",
    stand="Stand on solid ground and dismount to visit Meridian.",
    permission="You need access to this dial.",dream="The dial opens during the active Clockwork vision.",
    spent="One crossing per vision. Return during a new one.",
    unavailable="Meridian has no safe landing. You kept your crossing.",
    welcome="Welcome to Meridian. Up to %s seconds. Use the dial under the north arch to go home. Sneak and use it for the Thirteenth Hour. /meridian leave always goes home.",
    countdown="Returning from Meridian in %s s",retry="No safe return floor yet. Your anchor is saved.",
    spawn="Your anchor was unsafe. You returned near world spawn.",home="Welcome back from Meridian.",
    status="Meridian visits %s   •   Seconds left %s",elapsed="Overworld time %s")


def textures(assets):
    root=assets/"textures"
    workshop.textures(assets)
    import hour_sky
    hour_sky.generate(root/"misc/thirteenth")
    save_rgba(art.tower(),root/"block/meridian/tower.png")
    for key in (*art.TILES,*art.EXTRA,art.T):
        target=("item/meridian_" if key in ITEMS else "block/meridian/")+key+".png"
        save_rgba(art.painted(key),root/target)
    for role in keepers.COURTS:
        save_rgba(keepers.figure(role)[1],root/f"entity/meridian_{role}.png")
    for name in glass.TILES:
        save_rgba(glass.tile(name),root/f"block/meridian/{name}.png")
    for role in elves.ROLES:
        save_rgba(elves.figure(role)[1],root/f"entity/meridian_{role}.png")


def dimension(write,data):
    # Same empty, bounded sky foundation and spawn restrictions as the Spindle Loft.
    for folder in ("dimension","dimension_type","worldgen/biome"):
        raw=(data/f"{folder}/spindle_loft.json").read_text(encoding="utf8")
        body=json.loads(raw.replace("jugcraft:spindle_loft","jugcraft:meridian"))
        a=body.get("attributes")
        if a:
            a["minecraft:visual/sky_color"]="#26264a"
            a["minecraft:visual/fog_color"]="#493a64"
        if folder=="dimension_type":
            body["ambient_light"]=.42
            a.pop("minecraft:audio/background_music",None)
            a["minecraft:visual/ambient_light_color"]="#9384be"
            a["minecraft:visual/sky_light_color"]="#7368b0"
        if folder=="worldgen/biome":
            a["minecraft:visual/ambient_particles"]=[dict(particle=dict(type="minecraft:end_rod"),probability=.0015)]
        write(data/f"{folder}/meridian.json",body)


def generate(write,assets,data):
    dimension(write,data)
    path=assets/"lang/en_us.json"
    lang=json.loads(path.read_bytes())
    meshes=dict(art.meshes())
    assert meshes.keys()==art.PROPS.keys()
    meshes.update(glass.meshes())
    for role,(label,*_) in keepers.COURTS.items():
        lang["entity.jugcraft.meridian_"+role]=label
        write(assets/f"wildlife_models/meridian_{role}.json",keepers.figure(role)[0])
    tag=data.parent/"minecraft/tags/block/mineable/pickaxe.json"
    pick=json.loads(tag.read_bytes())
    for role,(label,*_) in elves.ROLES.items():
        lang["entity.jugcraft.meridian_"+role]=label
        write(assets/f"wildlife_models/meridian_{role}.json",elves.figure(role)[0])
    for key,label in (art.TILES|art.PROPS|DEEP|ITEMS|{"tower_clock":"Meridian Tower Clock"}).items():
        name="meridian_"+key
        ident="jugcraft:"+name
        kind="item" if key in ITEMS else "block"
        lang[kind+".jugcraft."+name]=label
        model="jugcraft:item/"+name if kind=="item" else "jugcraft:block/meridian/"+key
        write(assets/f"items/{name}.json",{"model":{"type":"minecraft:model","model":model}})
        if kind=="item":
            write(assets/f"models/item/{name}.json",{"parent":"minecraft:item/generated","textures":{"layer0":model}})
            continue
        if ident not in pick["values"]: pick["values"].append(ident)
        if key=="tower_clock":
            variants={}
            mesh=art.clock_case(0,0,True)
            for i in range(9):
                write(assets/f"models/block/meridian/tower_clock_{i}.json",art.clock_case(i%3,i//3))
                for face,y in FACING_Y.items():
                    variants[f"facing={face},part={i}"]=dict(model=model+"_"+str(i),y=y)
        elif key in meshes:
            variants={"facing="+face:dict(model=model,y=y) for face,y in FACING_Y.items()}
            mesh=meshes[key]
        else:
            variants={"":dict(model=model)}
            mesh={"parent":"minecraft:block/cube_all","textures":{"all":model}}
        write(assets/f"models/block/meridian/{key}.json",mesh)
        write(assets/f"blockstates/{name}.json",dict(variants=variants))
        condition=dict(type="minecraft:survives_explosion")
        if key=="tower_clock":
            condition=dict(type="minecraft:all_of",terms=[condition,dict(type="minecraft:match_block",blocks=ident,state={"part":"0"})])
        write(data/f"loot_table/blocks/{name}.json",dict(type="minecraft:block",pools=[dict(rolls=1,
            entries=[dict(type="minecraft:item",name=ident)],condition=condition)]))
    workshop.generate(write,assets,data,lang,pick)
    write(tag,pick)
    for key,(pattern,keys,unlock) in RECIPES.items():
        keys={k:v if ":" in v else "minecraft:"+v for k,v in keys.items()}
        cond={"fabric:load_conditions":LOAD_CONDITIONS}
        write(data/f"recipe/meridian_{key}.json",dict(type="minecraft:crafting_shaped",category="misc",
            pattern=pattern,key=keys,result=dict(id=PREFIX+key),**cond))
        write(data/f"advancement/recipes/misc/meridian_{key}.json",dict(parent="minecraft:recipes/root",
            criteria=dict(material=dict(trigger="minecraft:inventory_changed",conditions=dict(items=[dict(items=keys[unlock])]))),
            rewards=dict(recipes=[PREFIX+key]),**cond))
    for number,key in enumerate(glass.KEYS,1):
        write(data/f"recipe/meridian_{key}.json",dict(type="minecraft:stonecutting",
            ingredient=PREFIX+"brass_frame",result=dict(id=PREFIX+key,count=1),
            **{"fabric:load_conditions":LOAD_CONDITIONS}))
    lang.update({"message.jugcraft.hours."+k:v for k,v in HOURS.items()})
    lang.update({"message.jugcraft.meridian."+k:v for k,v in MESSAGES.items()})
    write(path,lang)
    path.write_text(json.dumps(lang,ensure_ascii=False,indent=2)+"\n",encoding="utf8")
