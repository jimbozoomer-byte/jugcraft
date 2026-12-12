"""The east gallery. Original inlaid instrument doors. OpenAI Codex (GPT-6)."""
import json
from PIL import Image,ImageDraw
from lunaryan import A,D,P,GLYPHS,TONES,read,save,tag

def panel(key):
    color=P[TONES[key]]
    brass=P["gold"];night=P["night"]
    timber=["#180f23","#281932","#3b273b","#573243","#804736","#a7633d","#c38a52"]
    im=Image.new("RGBA",(16,32));d=ImageDraw.Draw(im)
    for x in range(16):
        for y in range(32):
            # Tall rails, copper trim, inset narrow boards below the glazing.
            v=[1,5,4,2,1,4,3,2,4,3,4,1,2,5,4,1][x]
            if y in (0,16,18,31):v=1
            if y in (1,17,29):v=5
            if (x*5+y//6)%9==2:v+=1
            d.point((x,y),timber[min(6,v)])
    d.rectangle((1,1,14,15),fill=night[0],outline=brass[2])
    for y in range(2,15):
        for x in range(2,14):
            if y<5 and (x+y<7 or y+15-x<7):
                d.point((x,y),brass[4]);continue
            dx=x-2;dy=y-3
            if 0<=dx<11 and 0<=dy<11 and GLYPHS[key][dy][dx]=="#":
                d.point((x,y),color[6 if (dx+2*dy)%7==0 else 3+(dy<6)])
            elif x in (2,13) or y in (2,14):
                d.point((x,y),color[1+(x+y)%2])
            else:d.point((x,y),(0,0,0,0))
    for x in (5,8,10):
        y=24+abs(x-8)
        d.line((x,20,x,y),brass[3]);d.point((x,y),color[5]);d.point((x,y+1),color[3])
    for y in (3,27):
        d.rectangle((0,y,1,y+1),fill=brass[2]);d.point((1,y),brass[5])
    d.rectangle((12,17,14,21),fill=night[0])
    d.rectangle((12,18,13,20),fill=brass[3]);d.point((12,18),brass[6])
    return im

def generate():
    lang=A/"lang/en_us.json";strings=read(lang);doors=[]
    for k in ("tide","star","crescent"):
        name=k+"_chime_door";doors.append(name)
        art=panel(k)
        door_assets(name,art)
        strings["block.jugcraft."+name]=k.title()+" Chime Door"
    for suffix in ["block/wooden_doors","item/wooden_doors","block/mineable/axe"]:
        tag("minecraft/tags/"+suffix,doors)
    save(lang,dict(sorted(strings.items())))

def door_assets(name,art):
    for y,half in [(0,"top"),(16,"bottom")]:
        art.crop((0,y,16,y+16)).save(A/"textures/block"/(name+"_"+half+".png"))
    icon=Image.new("RGBA",(16,16))
    icon.paste(art.resize((10,16),Image.Resampling.NEAREST),(3,0))
    icon.save(A/"textures/item"/(name+".png"))
    # Reuse Jugcraft's vanilla hinge rotations and single lower-half drop.
    for file in [A/"blockstates/steel_door.json",A/"items/steel_door.json",A/"models/item/steel_door.json",
                 D/"loot_table/blocks/steel_door.json",*sorted((A/"models/block").glob("steel_door_*.json"))]:
        save(file.with_name(file.name.replace("steel_door",name)),
             json.loads(file.read_text(encoding="utf8").replace("steel_door",name)))

if __name__=="__main__":generate()
