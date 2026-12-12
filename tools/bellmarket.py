"""Painted split bell, cocoon and five bell moth coats. OpenAI Codex (GPT-6)."""
from PIL import Image, ImageDraw
from lunaryan import A,J,M,P,SIDES,box,model,read,save,tag,tile,store,loot
from lunar_residents import Atlas

TEXT={
 "refuge":"Public air room • Stay suited. Face the generator beside the hatch and load coal or charcoal. Use water on the life support unit next to it. Read the gauge above the unit. Enter the first door, stand in the gap, then use the second door. Wait for Room air before removing your helmet.",
 "take_fragment":"A fracture runs from the lip to the crown. Take a bronze fragment to the tuner at the northeast counter and use it on them. Lost it? Ring this bell again.",
 "room_fragment":"Make one free slot for a bell fragment.",
 "repaired":"“I can close the crack with a note from each tower. Ring the split bell on the south stage. Answer its song backwards on the west keys.”",
 "restore_keys":"The keyboards are incomplete. Set Tide, Star and Crescent on both benches, five, six and seven blocks out from the bell.",
 "duet":"The east bells call   %1$s\nAnswer backwards on the west keys (on your right as you face south)   %2$s",
 "call":"Call %1$s / 4    %2$s",
 "reply":"West keys    %s",
 "other_side":"Play the west keys, nearest the air porter.   %s",
 "retry":"That note echoes away. Start the reply again.   %s",
 "next":"%1$s / 4    Next    %2$s",
 "hatch":"Something stirs inside a silk bell. Use the cocoon on a clear block to hatch your own bell moth.",
 "room_last":"Make room for a cocoon and repeat the last note    %s",
 "encore":"The towers sing in harmony. Your moth has already hatched from this tower’s song.",
 "hatch_space":"Give the moth a clear space to spread its wings.",
 "companion":"Your bell moth follows pet orders. Silver clover heals it. Play a lunar note to see its wings answer.",
 "low":"Your bell moth flashes amber. Check the air in your EVA pack.",
}
ITEMS={"cracked_bell_fragment":"Cracked Bell Fragment","bell_moth_cocoon":"Bell Moth Cocoon"}
BELL="split_carillon"

def paint(d,rows,palette,x=0,y=0,flip=False):
    for j,row in enumerate(rows):
        for i,ch in enumerate(row[::-1] if flip else row):
            if ch in palette:d.point((x+i,y+j),palette[ch])

def icons():
    g=P["gold"];n=P["night"];c=P["ice"];v=P["ivory"]
    ink=dict(k=n[0],s=n[3],b=g[1],t=g[2],o=g[3],y=g[4],w=g[5],h=g[6],
             a=c[2],c=c[4],l=c[5],d=v[2],p=v[4],f=v[6])
    for key,rows in zip(ITEMS,[
        ["..........kk....",".........kyok...","........kwhotk..","........kyyotk..",
         ".......koytotk..","......kwyotbbk..","......kootbyok..","....kkbybywyok..",
         "...kwhwyyyottbk.","..kyyoootbbtook.",".kotttbbyywwytk.",".kbbyywwwyootbk.",
         "..kyyyootttbbk..","..kottbbbbk.....","...kbkk........."],
        [".......yy.......","......y..y......",".......ot.......","......kwwk......",
         ".....kpfppk.....","....kfpddpfk....","...kfpkcckdpk...","...kpkcllckdk...",
         "...ksakcckask...","...kypsaaspok...","...kpfpppffdk...","....kddffpdk....",
         ".....kppddk.....","......kook......",".......y........"]]):
        im=Image.new("RGBA",(16,16));paint(ImageDraw.Draw(im),rows,ink)
        im.save(A/"textures/item"/(key+".png"))
        save(A/"models/item"/(key+".json"),dict(parent=M+"item/generated",textures=dict(layer0=J+"item/"+key)))
        save(A/"items"/(key+".json"),dict(model=dict(type=M+"model",model=J+"item/"+key)))

def carillon():
    # One continuous crack runs across the shoulder, waist and flared lip.
    im,d=tile(BELL,"gold",3);g=P["gold"];c=P["ice"];n=P["night"]
    for y in range(2,12):
        for x in range(16):
            v=[1,1,2,3,4,5,4,4,3,3,3,2,2,3,2,1][x]
            if y in (3,9,11):v-=2
            if y in (4,10):v+=1
            d.point((x,y),g[max(0,min(v,6))])
    for x in (4,7,10):
        d.point((x,6),g[1]);d.point((x,7),g[6])
    for y,x in enumerate([8,8,9,9,8,7,7,8,8,7],2):
        d.point((x,y),n[0]);d.point((x+1,y),c[4] if y in (4,7,8) else c[2])
    store(BELL,im)
    model(BELL,[box((1,0,1),(15,2,15),"night",top="iris"),
                box((2,2,2),(14,3,14),"gold"),box((7,3,7),(9,5,9),"ice",glow=13),
                box((2,4,2),(14,7,14),BELL),box((3,7,3),(13,13,13),BELL),
                box((5,13,5),(11,14,11),BELL),box((6,14,7),(7,16,9),"gold"),
                box((9,14,7),(10,16,9),"gold"),box((7,15,7),(9,16,9),"gold")],BELL)
    save(A/"blockstates"/(BELL+".json"),dict(variants={"":dict(model=J+"block/"+BELL)}))
    save(A/"items"/(BELL+".json"),dict(model=dict(type=M+"model",model=J+"block/"+BELL)))
    loot(BELL);tag("minecraft/tags/block/mineable/pickaxe",[BELL])

def moth(index):
    a=Atlas(128)
    g=P["gold"];n=P["night"];v=P["ivory"]
    c=P[["teal","ice","gold","iris","red"][index]]
    ink=dict(k=n[0],s=n[3],d=v[2],p=v[4],w=v[6],g=g[4],y=g[6],
             a=c[1],b=c[2],c=c[3],e=c[4],f=c[5])
    # Cut the forewing and two trailing pennants from one illustrated plane.
    # The moon ring and the forked gold veins read on both sides during flight.
    rows=["......ggg.","...gggffeg",".ggfeeeecg","gfeccaaecg","gecabwwbcg",
          "gcabwakacg","gbcabwabgg","gabcbbcg.k",".kgbaggcg.",".gaggcebg.",
          ".gbccefag.","..geefbk..","..gfbkg...","..gg..g...","..g......."]
    def wing(sign):
        def draw(d,f,w,h):
            d.rectangle((0,0,w,h),fill=(0,0,0,0))
            if f in ("front","back"):
                paint(d,rows,ink,flip=(sign<0)^(f=="back"))
        return draw
    def face(d,f,w,h):
        if f=="front":paint(d,["pwwp","fppf","kaak","dwwd"],ink)
    def chest(d,f,w,h):
        if f in ("front","back"):paint(d,["yppg","dwwd","acba","sfes","sggs"],ink)
    a.bone("body",pos=(0,18,0)).part((-2,-2,-1.5),(4,5,3),"night",chest)
    a.bone("head","body",(0,-2,-1)).part((-2,-3,-2),(4,4,4),"ivory",face,4)
    for s in [-1,1]:
        a.bone("feeler"+str(s),"head",(s,-2,0),(0,0,s*32))
        a.part((-.5,-3,-.5),(1,3,1),"night")
        a.part((-.5,-4,-.5),(1,1,1),"gold",level=5)
    for sign,name in [(1,"left"),(-1,"right")]:
        a.bone(name,"body",(sign,0,1.5))
        a.part((0 if sign==1 else -10,-9,-.5),(10,15,1),"ice",wing(sign))
    a.bone("pendant","body",(0,3,0)).part((-1,0,-1),(2,2,2),"gold",level=4)
    a.part((-.5,2,-.5),(1,1,1),"gold",level=2)
    if index==0:save(A/"wildlife_models/bell_moth.json",dict(textureSize=[128,128],parts=a.parts))
    a.im.save(A/"textures/entity"/f"bell_moth_{index}.png")

def notice():
    key="harbour_air_sign"
    im,d=tile(key,"night",2)
    d.rectangle((0,0,15,15),outline=P["gold"][3]);d.rectangle((1,1,14,14),outline=P["gold"][1])
    rows=[".ww....ww.",".gg....gg.","cccc..cccc","cwwc..cwwc","cwwc..cwwc",
          "cccc..cccc","cwwc..cwwc","cwwc..cwwc","cccc..cccc",".gg....gg."]
    paint(d,rows,dict(w=P["ivory"][6],g=P["gold"][4],c=P["ice"][3]),3,3)
    store(key,im)
    model(key,[box((0,0,0),(16,16,16),key,glow=10)],key)
    save(A/"blockstates"/(key+".json"),dict(variants={"":dict(model=J+"block/"+key)}))
    save(A/"items"/(key+".json"),dict(model=dict(type=M+"model",model=J+"block/"+key)))
    loot(key);tag("minecraft/tags/block/mineable/pickaxe",[key])

def generate():
    icons();carillon();notice()
    for i in range(5):moth(i)
    path=A/"lang/en_us.json";strings=read(path)
    for prefix,entries in [("district",TEXT),("entity",{"bell_moth":"Bell Moth"}),("block",{BELL:"Split Carillon","harbour_air_sign":"Harbour Air Room Sign"}),("item",ITEMS)]:
        strings.update({prefix+".jugcraft."+k:v for k,v in entries.items()})
    save(path,dict(sorted(strings.items())))

if __name__=="__main__":generate()
