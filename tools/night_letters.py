"""Original Night Letter trade data, robes, stationery and illustrated calendar."""
from pathlib import Path
from PIL import Image,ImageDraw
import json,math,random
from asset_png import save_rgba
from home_oriel import phase,moon,ramp,N,Q,U,Z,Y,M,X

ROOT=Path(__file__).resolve().parents[1]/"src/main/resources"
ASSETS=ROOT/"assets/jugcraft"
TRADES=[
 [("paper",16,"emerald",1),("emerald",1,"jugcraft:night_letter",3)],
 [("ink_sac",5,"emerald",1),("emerald",2,"jugcraft:oriel_charts",1)],
 [("amethyst_shard",8,"emerald",1),("emerald",4,"jugcraft:oriel_hourglass",1)],
 [("emerald",6,"jugcraft:oriel_globe",1),("emerald",5,"jugcraft:oriel_lamp",1)],
 [("emerald",10,"jugcraft:oriel_orrery",1),("emerald",12,"jugcraft:oriel_armillary",1)]]
READINGS=[
 ("The Silver Stag","Follow the tracks past the last fence. Something overlooked may turn up in the grass."),
 ("The Turning Mill","The wheel turns even after the miller sleeps. Take a pick to that unfinished tunnel."),
 ("The Glass Tide","The moon has split the sea in two. Look beneath the pier where the lanterns end."),
 ("The Swift","A narrow wing cuts across the moon. Take the long road home tonight."),
 ("The Owl","The dark has a thousand little windows. Take a look inside the caves tonight."),
 ("The Floating Lantern","A scrap of light hangs above the roofs. For a little while, you can drift like that too."),
 ("The Hare","Two ears rise over the garden wall. Take the high path while the moon is climbing."),
 ("The Tortoise","The shell carries a map of every storm it has weathered. Take a little shelter with you."),
 ("The Echo Comet","One silver thread crosses the moon's path. Try your luck far from home. This reading holds even under clouds.")]
TEXT={
 "book":"The Night Letter","byline":"Eight nights from day %s   /   %s",
 "tonight":"Tonight","date":"Day %s","turn":"Select a moon or use the arrow keys.",
 "read":"Use to read the next eight nights for free.",
 "when":"Crouch and use a Night Letter in the Overworld from dusk to dawn.",
 "buy":"An astrologer sells letters. A free villager can take this job at an Astrologer's Desk.",
 "used":"You already opened a letter for this night. Keep the next one for tomorrow.",
 "disabled":"Celestial magic is off. You can still read the calendar.",
 "keep":"The blessing could not take hold. You kept your letter.",
 "summary":"%s   /   %s","benefit":"%s I   ·   2 min","strong":"%s II   ·   2 min",
 "period":"18:00–06:00   ·   One letter each night",
 "selected":"%s, %s. %s. %s. %s","comet":"Echo Comet",
 "next":"Next night","back":"Previous night",
}
for i,(name,verse) in enumerate(READINGS):
    TEXT["title."+str(i)]=name
    TEXT["verse."+str(i)]=verse

def letter():
    im=Image.new("RGBA",(16,16))
    d=ImageDraw.Draw(im)
    d.rectangle((1,3,14,13),fill="#251936")
    d.rectangle((2,4,13,12),fill="#edce92")
    d.rectangle((2,5,13,11),fill="#fff0c5")
    for i in range(6):
        for x in [2+i,13-i]:
            d.point((x,4+i),"#866248")
            if i<4:d.point((x,12-i),"#c69f69")
    d.rectangle((6,7,9,10),fill="#542048")
    d.rectangle((7,6,8,9),fill="#bd4560")
    d.line((6,8,9,8),fill="#f59159")
    d.point((7,8),"#fff2b0")
    d.line((11,1,11,5),fill="#ffc256")
    d.line((10,3,12,3),fill="#ffec99")
    return im

def robe(undead):
    # Standard villager coat, long tabard, crossed sleeves and cap UV islands.
    im=Image.new("RGBA",(64,64))
    d=ImageDraw.Draw(im)
    blue=ramp(U if undead else N)
    gold=ramp(Y)
    silk=ramp(Q)
    def band(x,y,w,h,colors):
        for u in range(w):
            for v in range(h):
                im.putpixel((x+u,y+v),colors[1+(u//2+v//7)%3])
    # Body (8 x 12 x 6), extended outer coat (8 x 18 x 6).
    for top,height in [(20,12),(38,18)]:
        band(22,top,16,6,blue)
        band(16,top+6,28,height,blue)
        y=top+6
        for u in (22,29,36,43):d.line((u,y,u,y+height-1),fill=gold[2])
        d.line((16,y+height-2,43,y+height-2),fill=gold[3])
        for u in (25,39):
            d.polygon([(u-2,y),(u+3,y),(u+1,y+5),(u,y+5)],fill=silk[2])
            d.line((u,y+5,u,y+8),fill=gold[3])
            d.line((u-1,y+6,u+1,y+6),fill=gold[4])
        if height==18:
            for u in range(17,44,4):d.point((u,y+13),fill=gold[4])
    band(44,22,20,13,blue)
    d.line((44,31,63,31),fill=gold[3])
    band(40,38,16,14,blue)
    d.line((40,48,55,48),fill=gold[2])
    # A midnight pillbox with a small brass star and a clear brow line.
    band(40,0,16,8,blue)
    band(32,8,32,3,blue)
    d.line((32,10,63,10),fill=gold[2])
    d.line((43,8,43,11),fill=gold[4])
    d.line((42,9,44,9),fill=gold[4])
    if undead:
        for x,y in [(27,61),(19,59),(37,57),(42,60),(23,48)]:
            d.rectangle((x,y,x+1,y+2),fill=(0,0,0,0))
    return im

def landscape(i,comet):
    # Each phase rises above the same village. Separate layers retain a readable
    # horizon, distant fir trees, roof tiles and pools of amber light at GUI scale.
    im=Image.new("RGB",(104,100))
    d=ImageDraw.Draw(im)
    rng=random.Random(742)
    def rgb(s):return tuple(bytes.fromhex(s))
    top,mid,end=map(rgb,("11142e","4e487f","e3927b") if not comet else ("101530","155469","71c6b1"))
    for y in range(100):
        a,b,t=(top,mid,y/39) if y<39 else (mid,end,min(1,(y-39)/33))
        d.line((0,y,103,y),fill=tuple(round(x+(z-x)*t) for x,z in zip(a,b)))
    for _ in range(130):
        x,y=rng.randrange(104),rng.randrange(57)
        d.point((x,y),rng.choice(["#aca2d1","#e8daae","#8277a9"]))
    for x,y in [(14,15),(80,12),(88,37),(26,41)]:
        d.line((x,y-2,x,y+2),fill="#ffdfa2")
        d.line((x-1,y,x+1,y),fill="#fff1ce")
    if comet:
        for v,color in enumerate(["#547ca7","#95dada","#ffdf94","#fff5da"]):
            d.line((16,31+v,47-v*6,3+v*5),fill=color)
        d.rectangle((14,31,17,34),fill="#fff5b4")
    for y in range(-19,20):
        for x in range(-19,20):
            r=math.hypot(x,y)
            v=phase(i,x/17,y/17)
            if v==1:d.point((53+x,29+y),"#ffdfa3" if r>16 or ((x+9)**2+(y-4)**2<11 or (x-6)**2+(y+10)**2<5) else "#fff4ca")
            elif v==0:d.point((53+x,29+y),"#272544")
            elif 17.5<r<18.4:d.point((53+x,29+y),"#c69b79")
    for j,color in enumerate(["#574475","#343466","#1e2346"]):
        for x in range(104):
            y=round(60+9*j+5*math.sin(x*.073+j*2)+2*math.sin(x*.15+j)+rng.randrange(2))
            d.line((x,y,x,99),fill=color)
            if j and x%3==0:
                h=rng.randrange(3,12)
                d.polygon([(x,y-h),(x-2,y+1),(x+2,y+1)],fill=color)
    for x,y,w in [(0,81,17),(27,79,21),(49,85,14),(79,77,22),(96,82,15)]:
        d.rectangle((x,y,x+w,99),fill="#141830")
        d.polygon([(x-3,y),(x+w//2,y-11),(x+w+3,y)],fill="#19182f")
        d.line((x-3,y,x+w//2,y-11),fill="#ca796c")
        d.rectangle((x+2,y-10,x+4,y),fill="#19182f")
        for u in range(x+3,x+w-1,5):d.rectangle((u,y+3,u+1,y+6),fill=rng.choice(["#ffa44f","#ffdb80","#424067"]))
    d.rectangle((14,68,35,99),fill="#12132a")
    d.pieslice((12,55,37,80),180,360,fill="#242140",outline="#e29569")
    d.line((23,64,37,50),fill="#17172e",width=4)
    d.line((34,50,37,53),fill="#ffc46d",width=2)
    d.rectangle((12,68,37,69),fill="#d88753")
    for x in (17,24,31):d.rectangle((x,74,x+1,80),fill="#ffe29a")
    d.polygon([(0,89),(33,93),(53,90),(71,93),(103,86),(103,99),(0,99)],fill="#0b1024")
    return im

def write(p,v):
    p.parent.mkdir(parents=True,exist_ok=True)
    p.write_text(json.dumps(v,ensure_ascii=False,indent=2)+"\n",encoding="utf8",newline="\n")

def add_profession(writer, text):
    data=ROOT/"data"
    tags=data/"minecraft/tags/point_of_interest_type/acquirable_job_site.json"
    t=json.loads(tags.read_bytes()) if tags.exists() else {"replace":False,"values":[]}
    if "jugcraft:astrologer" not in t["values"]:t["values"].append("jugcraft:astrologer")
    writer(tags,t)
    text.update({"oriel.jugcraft."+k:v for k,v in TEXT.items()})
    text["entity.minecraft.villager.jugcraft.astrologer"]="Astrologer"
    text["item.jugcraft.night_letter"]="Night Letter"

def generate():
    data=ROOT/"data"
    def stack(k,n):return {"id":k if ":" in k else "minecraft:"+k,"count":n}
    for level,trades in enumerate(TRADES,1):
        refs=[]
        for i,(cost,n,gift,count) in enumerate(trades):
            name=f"astrologer/{level}/"+gift.split(":")[-1]
            refs.append("jugcraft:"+name)
            write(data/"jugcraft/villager_trade"/(name+".json"),dict(wants=stack(cost,n),gives=stack(gift,count),
                  max_uses=12,reputation_discount=.05,xp=[2,10,15,20,30][level-1]))
        k="astrologer/level_"+str(level)
        write(data/"jugcraft/tags/villager_trade"/(k+".json"),dict(values=refs))
        write(data/"jugcraft/trade_set"/(k+".json"),dict(amount=2,trades="#jugcraft:"+k,random_sequence="jugcraft:trade_set/"+k))
    lang=ASSETS/"lang/en_us.json"
    text=json.loads(lang.read_bytes())
    add_profession(write, text)
    write(lang,text)
    write(ASSETS/"items/night_letter.json",dict(model=dict(type="minecraft:model",model="jugcraft:item/night_letter")))
    write(ASSETS/"models/item/night_letter.json",dict(parent="minecraft:item/generated",textures=dict(layer0="jugcraft:item/night_letter")))
    save_rgba(letter(),ASSETS/"textures/item/night_letter.png")
    for entity in ["villager","zombie_villager"]:
        p=ASSETS/f"textures/entity/{entity}/profession/astrologer.png"
        save_rgba(robe(entity!="villager"),p)
        write(Path(str(p)+".mcmeta"),dict(villager=dict(hat="full")))
    for i in range(8):
        save_rgba(moon(i),ASSETS/f"textures/gui/oriel/phase_{i}.png")
        for comet in (False,True):
            save_rgba(landscape(i,comet),ASSETS/f"textures/gui/oriel/{'comet' if comet else 'night'}_{i}.png")

if __name__=="__main__":generate()
