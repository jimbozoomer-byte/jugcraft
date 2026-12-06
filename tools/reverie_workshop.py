"""Reverie Workshop. Placeable study instruments, six playable caps, ten projection lanterns and a woven panel."""
import json
from PIL import Image
from asset_png import save_rgba
from home_art import box,model
from blush_art import bar as b,disk
from model_writer import FACING_Y
from santa_table import LOAD_CONDITIONS
import reverie_choir as choir
import reverie_skies as skies
import reverie_theatre as theatre
import reverie_tides as tides
import reverie_duets as duets

PREFIX="jugcraft:reverie_"
LABELS=dict(listening_stump="Listening Stump",sky_prism="Sky Prism",folding_loom="Folding Loom",folded_weave="Folded Weave")
LABELS.update({k+"_chime":k.title()+" Chime" for k in choir.VOICES})
LABELS.update({k+"_lantern":k.replace("_"," ").title()+" Memory Lantern" for k in skies.SKIES})
RECIPES={
    "listening_stump":([" M ","ANA"," L "],dict(M="red_mushroom",A="amethyst_shard",N="note_block",L="oak_log")),
    "sky_prism":([" G ","ACA"," G "],dict(G="glass",A="amethyst_shard",C="clock")),
    "folding_loom":([" A ","SLS"," P "],dict(A="amethyst_shard",S="string",L="loom",P="paper")),
}
MESSAGES=dict(
    cast_name="%s · %s · %s",
    place="Use a workshop you can build at in the Overworld.",
    folio="Bring a Dream Folio. Keep it anywhere in your inventory.",
    sight="Return with Dream Sight or stronger. The folio shows how to arrange this study.",
    resonance="Visit during Resonance. The prism needs open sky.",
    pattern="Visit with Pattern Sight or deeper to invent a design. A finished panel in your off hand also works for copies.",
    garden="At stump height, put one log, one leaves block and one moss or mushroom block in a row directly behind the stump. Change the order for another singer.",
    roof="Give the prism a clear view of the sky.",
    wool="Lay a three by three square of wool directly behind the loom at its height. Stand at its front. A feather in your off hand turns the pattern.",
    preview="Preview of %s × %s. Use a Study Canvas in your main hand to make it.",
    printed="Made %s × %s",
    room="Make room for the entire batch. Your canvas is safe.",
    listening_stump="Dream Sight and a folio. Arrange a log, leaves and moss behind it. Preview empty-handed. Print with a Study Canvas.",
    sky_prism="Resonance and a folio. Preview the local sky outdoors. Use a Study Canvas to keep a projection lantern.",
    folding_loom="Pattern Sight and a folio. Read a three by three wool square. Preview empty-handed. Print with a Study Canvas.",
    folded_weave="Fits floors, walls and ceilings. Hold in your off hand at the Folding Loom to copy without a vision.",
    chime="Walk through or use to play and send a signal. Sneak past quietly.",
    lantern="Use empty-handed to project this sky for yourself. Use again or walk away to close it.",
)
MESSAGES.update(index="Dream Folio",open="Use in open air for clues and designs. Chimes and skies %s/16, plays %s/27, shores %s/7, duets %s/6.",
    tab_0="Choir",tab_1="Sky atlas",tab_2="Weaves",sample="Example",turn="%s   Pinwheel",mirror="%s   Mirror",
    recorded="Printed in this folio",missing="Print while carrying this folio to record the design.",unprinted="Unprinted",
    left="Left to right",
    voices="Face the stump. Set these behind it at stump height. Use Dream Sight and a Study Canvas to print.",
    skies="Use a Study Canvas at an outdoor Sky Prism during Resonance.",
    loom_here="Loom here",turn_hint="Turn the design by holding a feather in your off hand.",mirror_hint="Mirror the design with an empty off hand.",
    swatches="Hover for wool names. Print at the Folding Loom with Pattern Sight. This book keeps your eight latest designs.")
for i,name in enumerate(choir.VOICES):MESSAGES["voice_"+str(i)]=name.title()
for i,name in enumerate(skies.SKIES):MESSAGES["sky_"+str(i)]=name.replace("_"," ").title()
for i,hint in enumerate(("From one hour before sunrise to one hour after it.","Clear daytime in a temperate inland biome.",
                         "Clear daytime in a desert or the badlands.","Clear daytime at an ocean or beach.",
                         "Daytime in a snowy place.","An hour either side of sunset.",
                         "Night outside the snow, after twilight.","Night in a snowy place, after twilight.",
                         "Stand where rain falls during an ordinary shower.","Stand where rain falls in a thunderstorm.")):
    MESSAGES["find_"+str(i)]=hint
EXTRAS=(theatre,tides,duets)
for kit in EXTRAS:
    LABELS.update(kit.LABELS)
    RECIPES.update(kit.RECIPES)
    MESSAGES.update(kit.MESSAGES)

G,D,W,H="gilt","ebony","cream","walnut"


def stations():
    # The hollow log works like a phonograph. Brass tuning forks and a mossy lip flank the sound hole.
    p=disk(8,0,8,7,2,H)+disk(8,2,8,5.8,6,"mc_oak_log")+disk(8,8,8,6,1,"honey")
    p+=disk(8,9,8,4,.35,G)+disk(8,9.35,8,3,.2,D)
    for s in (-1,1):
        p.extend([b(8+s*5,7,8,2,3,3,"leaf"),b(8+s*5,10,8,1,1,1,G),
                  b(8+s*5,11,8,2.5,.8,.8,G),b(8+s*5-.95,11.8,8,.55,3,.8,G),
                  b(8+s*5+.95,11.8,8,.55,3,.8,G)])
    p.extend([b(8,4,2,5,3,1,D),b(8,5,1.4,3,.5,.25,G),b(8,6,1.4,.5,1,.25,G)])
    for x,z,r in [(3,4,1.5),(12,4,1.1),(11,12,1.4),(5,12,1)]:
        p.extend([b(x,9,z,.8,1.3,.8,W),b(x,10.3,z,2*r,.7,2*r,"ruby"),b(x,11,z,r,.5,r,"rose")])
    yield "listening_stump",p
    # A cut crystal set in an open brass sight with three lenses.
    p=disk(8,0,8,7,1,D)+disk(8,1,8,6,1,G)+disk(8,2,8,5,1,H)
    p.extend([b(8,3,8,3,1,3,G),b(8,4,8,2,2,2,"mc_amethyst_block",glow=9),
              b(8,6,8,4,5,4,"mc_amethyst_block",glow=10),b(8,11,8,2,2,2,"mc_amethyst_block",glow=10),
              b(8,13,8,1,1,1,W,glow=12),b(8,15,8,7,1,1,G)])
    for s in (-1,1):
        p.extend([b(8+s*5.5,3,8,1,10,1,G),b(8+s*4.5,13,8,2,2,1,G),
                  b(8+s*5.5,7,8,2,2,2,H),b(8+s*5.5,7.5,6.8,1,1,.5,"mc_sea_lantern",glow=12)])
    p.extend([b(8,2,3,3,3,2,G),b(8,2.5,1.9,2,2,.3,"mc_sea_lantern",glow=10)])
    yield "sky_prism",p
    p=[b(8,0,8,16,1,13,H),b(8,3,8,15,2,12,"oak"),b(8,13,10,16,1,2,H),b(8,14,10,12,1,2,G)]
    for s in (-1,1):
        p.extend([b(8+s*6.5,1,10,2,15,2,H),b(8+s*6.5,12,8.8,1,1,.5,G),
                  b(8+s*6.5,1,3,2,2,2,H),b(8+s*6.5,5,3,1.5,2,1.5,G)])
    for i in range(11):
        p.append(b(3+i,5,10,.42,8,.4,W))
    for j in range(5):
        for i,k in enumerate(("ruby","gilt","pine","rose","linen")):
            p.append(b(4+2*i,5+j,9.65,2,1,.45,("ruby","gilt","pine","rose","linen")[(i+j)%5]))
    p.extend([b(8,6,3,12,1,1,H),b(8,6,3,5,1.2,1.5,"cream"),b(8,8,9,12,.5,.4,G)])
    yield "folding_loom",p


def caps():
    for k,name in enumerate(choir.VOICES):
        mat="rv_"+name
        p=disk(8,0,8,7,.8,"pine")+disk(8,.8,8,5.6,.6,"leaf")
        p.extend([b(8,1.4,8,3,5,3,W),b(8,3,8,4,1,4,"linen"),b(8,4,6.3,1,1,.5,G)])
        for x,z in ((3.7,8),(11.3,4.5),(9,12)):
            p.extend([b(x,1.4,z,.8,2,.8,W),b(x,3.4,z,2.4,1,2.4,mat),b(x,4.4,z,1.2,.6,1.2,mat)])
        p+=disk(8,6,8,3.4,.6,"butter")
        if k==0:
            p+=disk(8,6.6,8,3.4,5,mat)+disk(8,11.6,8,2.2,1.4,mat)
        if k==1:
            p+=disk(8,6.6,8,5,2,mat)+disk(8,8.6,8,4,2,mat)+disk(8,10.6,8,2.5,1,mat)
            for x,y,z in ((8,11.6,8),(11,10.6,7),(5,10.6,9),(8,8.6,3.6)):
                p.append(b(x,y,z,1,.22,1,W))
        if k==2:
            for i in range(4):p+=disk(8,6.6+i,8,2.6+i,1,mat)
            for x,z in ((4,8),(12,8),(8,4),(8,12)):p.append(b(x,10.6,z,2,1.1,2,mat))
        if k==3:
            for i in range(4):p+=disk(8,6.6+i*1.5,8,4.4-i,1.5,mat)
            for x,z,h in ((4,8,2),(12,8,3),(8,4,1.5),(8,12,3)):p.append(b(x,6.6-h,z,.8,h,.8,D))
        if k==4:
            for x,y,z in ((6,5,8),(9,7,7),(7,9,9),(9,11,9)):
                p+=disk(x,y,z,3.6,.5,W)+disk(x,y+.5,z,3.6,.85,mat)
        if k==5:
            p+=disk(8,6.6,8,4.6,4,mat)+disk(8,10.6,8,3.6,1.5,mat)+disk(8,12.1,8,2,.6,W)
        yield name+"_chime",p


def lamps():
    for k,name in enumerate(skies.SKIES):
        p=[b(8,0,8,11,1,11,D),b(8,1,8,10,1,10,G),b(8,2,8,9,8,9,"rv_"+name+"!",glow=12),
           b(8,10,8,11,1,11,G),b(8,11,8,8,1,8,H),b(8,12,8,4,1,4,G),b(8,15,8,3,.7,.7,G)]
        for s in (-1,1):
            p.append(b(8+s*1.15,13,8,.65,2,.7,G))
            for t in (-1,1):p.append(b(8+s*4.5,2,8+t*4.5,.7,8,.7,H))
        yield name+"_lantern",p


def panel():
    # A single exposed surface. The engine culls the backing and bakes colours per placed design.
    p=[box(0,0,15,16,16,16,{s:"linen" for s in ("up","down","south","east","west")})]
    for row in range(6):
        for col in range(6):
            # North UV runs from east to west.
            x,y=(5-col)*16/6,(5-row)*16/6
            cell=box(x,y,15,x+16/6,y+16/6,16,{"north":"rv_thread!"})
            cell["faces"]["north"]["tintindex"]=row*6+col
            p.append(cell)
    m=model(p,"linen")
    m["display"]={"gui":{"rotation":[0,180,0],"translation":[0,0,0],"scale":[.9,.9,.9]},
                  "firstperson_righthand":{"rotation":[0,180,0],"translation":[1,2,3],"scale":[.5,.5,.5]}}
    return m


def textures(assets):
    root=assets/"textures"
    block=root/"block/reverie"
    stage=root/"misc/reverie"
    for kit in EXTRAS:kit.textures(block,stage)
    for name in skies.SKIES:
        save_rgba(skies.miniature(name),block/(name+".png"))
        for i,layer in enumerate(skies.layers(name)):save_rgba(layer,stage/f"{name}_{i}.png")
    for name,palette in choir.VOICES.items():
        im=Image.new("RGBA",(16,16))
        for y in range(16):
            for x in range(16):
                v=1+int((x*7+y*3+x*y)%7<2)
                if name=="morel":v=(0,1,2,1)[(abs(x%4-2)+abs(y%4-2))%4]
                elif name=="bonnet" and (x%7-3)**2+(y%7-3)**2<3:v=3
                elif name=="chanterelle":v=1+(x+y//3)%3
                elif name=="inkcap":v=(x*7+y//5)%4
                elif name=="oyster":v=(y+x//4)%3
                elif name=="puffball":v=3 if (x*y)%7==1 else 2
                im.putpixel((x,y),tuple(bytes.fromhex(palette.split()[v]))+(255,))
        save_rgba(im,block/(name+".png"))
        save_rgba(choir.puppet(name),stage/(name+"_body.png"))
        save_rgba(choir.wing(name),stage/(name+"_wing.png"))
    save_rgba(choir.halo(),stage/"halo.png")
    thread=Image.new("RGBA",(8,8))
    for x in range(8):
        for y in range(8):
            tone=(255,233,213,246)[(x+2*y)%4]
            if x==7 or y==7:tone-=29
            thread.putpixel((x,y),(tone,tone,tone,255))
    save_rgba(thread.resize((16,16),Image.Resampling.NEAREST),block/"thread.png")


def generate(write,assets,data):
    path=assets/"lang/en_us.json"
    lang=json.loads(path.read_bytes())
    lang.update({"message.jugcraft.reverie."+k:v for k,v in MESSAGES.items()})
    meshes={n:model(p,"walnut",gui=1.08) for n,p in [*stations(),*caps(),*lamps()]}
    meshes["folded_weave"]=panel()
    for kit in EXTRAS:meshes.update(kit.models())
    assert meshes.keys()==LABELS.keys()
    tags={"axe":[],"pickaxe":[],"sword":[]}
    for name,label in LABELS.items():
        key="reverie_"+name
        ident=PREFIX+name
        lang["block.jugcraft."+key]=label
        m=meshes[name]
        for tex in list(m["textures"]):
            if tex.startswith("rv_"):m["textures"][tex]="jugcraft:block/reverie/"+tex[3:]
        target="jugcraft:block/reverie/"+name
        write(assets/f"models/block/reverie/{name}.json",m)
        variants={"facing="+face:dict(model=target,y=y) for face,y in FACING_Y.items()}
        item=dict(type="minecraft:model",model=target)
        entry=dict(type="minecraft:item",name=ident)
        if name.endswith("_music_box"):
            n=duets.SONGS.index(name.removesuffix("_music_box"))
            for pose,suffix in ((-1,"_call"),(1,"_reply")):
                moving=duets.music(n,pose)
                for tex in list(moving["textures"]):
                    if tex.startswith("rv_"):moving["textures"][tex]="jugcraft:block/reverie/"+tex[3:]
                write(assets/f"models/block/reverie/{name}{suffix}.json",moving)
            variants={f"facing={face},beat={beat}":dict(model=target+("" if beat==0 else "_call" if beat%2 else "_reply"),y=y)
                      for face,y in FACING_Y.items() for beat in range(13)}
        if name=="folded_weave":
            for face,x in (("up",270),("down",90)):variants["facing="+face]=dict(model=target,x=x)
            item["tints"]=[dict(type="jugcraft:weave_cell",cell=i) for i in range(36)]
            entry["modifier"]=[dict(type="minecraft:copy_components",source="block_entity",include=["jugcraft:folded_weave"])]
        write(assets/f"blockstates/{key}.json",dict(variants=variants))
        write(assets/f"items/{key}.json",dict(model=item))
        write(data/f"loot_table/blocks/{key}.json",dict(type="minecraft:block",pools=[
            dict(rolls=1,entries=[entry],condition=dict(type="minecraft:survives_explosion"))]))
        if name!="folded_weave":tags["pickaxe" if name in tides.LABELS or name=="sky_prism" or name.endswith("_lantern") else "axe"].append(ident)
    for tool,ids in tags.items():
        if not ids:continue
        f=data.parent/f"minecraft/tags/block/mineable/{tool}.json"
        tag=json.loads(f.read_bytes())
        tag["values"].extend(i for i in ids if i not in tag["values"])
        write(f,tag)
    for name,(pattern,inputs) in RECIPES.items():
        key="reverie_"+name
        write(data/f"recipe/{key}.json",dict(type="minecraft:crafting_shaped",category="misc",pattern=pattern,
            key={k:"minecraft:"+v for k,v in inputs.items()},result=dict(id=PREFIX+name),
            **{"fabric:load_conditions":LOAD_CONDITIONS}))
        write(data/f"advancement/recipes/misc/{key}.json",dict(parent="minecraft:recipes/root",
            criteria=dict(material=dict(trigger="minecraft:inventory_changed",conditions=dict(items=[dict(items="jugcraft:dream_folio")]))),
            rewards=dict(recipes=[PREFIX+name]),**{"fabric:load_conditions":LOAD_CONDITIONS}))
    write(path,lang)
    path.write_text(json.dumps(lang,ensure_ascii=False,indent=2)+"\n",encoding="utf8",newline="\n")
