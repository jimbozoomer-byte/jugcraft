"""The drowned coast, four river signs and an answering seal. OpenAI Codex (GPT-6)."""
from PIL import Image,ImageDraw
from martian_art import BLUE,CREAM,GOLD,RED,BROWN,INK,store,swatch
import lunar_groves as kit
from wayfarer import J,M,A,save

SIGNS=[
    ["....gg....",".g..YY..g.",".g.gggg.g.","..gYYYYg..","gYYYWWYYYg","gYYYWWYYYg",
     "..gYYYYg..",".g.gggg.g.",".g..YY..g.","....gg...."],
    ["..........","...aaaa...","..aTTTTa..",".aT....Ta.",".aT.aa..T.","aT.aTTa.T.",
     "TT.a.aT.Ta","TTTaaa.TTT","ttTTTTTttt",".........."],
    ["..WWWW....",".WWYYgG...",".WYYgGG...","WYYggGGG..","WYYggGGG..",".YgggGG...",
     ".gggGGG.WW","..GGGG.WYY",".......YYg","........gg"],
    ["....YY....","...YggY...","....gg..YY",".YY.gg.Ygg","YggYgg..g.","..g.gg..g.",
     "..g.gg.g..","...gggg...","....gg....","....gg...."]]


def inscription(k,n,dial):
    im=swatch(BLUE if dial else CREAM,n,"salt").convert("RGBA")
    d=ImageDraw.Draw(im)
    for j,c in enumerate([BROWN[1],GOLD[4] if dial else CREAM[3],BLUE[3],BLUE[1]]):
        d.rectangle((j,j,15-j,15-j),outline=c)
    d.rectangle((4,4,11,11),fill=BLUE[1])
    ink=dict(g=GOLD[4],G=GOLD[3],Y=GOLD[6],W=CREAM[7],a=BLUE[7],T=BLUE[6],t=BLUE[4])
    for y,row in enumerate(SIGNS[n]):
        assert len(row)==10
        for x,ch in enumerate(row):
            if ch in ink:d.point((x+3,y+3),ink[ch])
    if dial:
        for x in (1,14):
            for y in (1,14):d.point((x,y),GOLD[7])
    store(k,im)
    kit.parent(k,"cube_column",side=k,end=k if dial else "saltstone_ashlar")


def mural():
    # A single painting split at exact block boundaries. A suspended disk casts
    # a reflection between the old headlands. The dry pyramid is still an island.
    im=Image.new("RGB",(48,32))
    d=ImageDraw.Draw(im)
    for y,col in enumerate([INK[0],INK[1],INK[2],INK[2],INK[3],INK[4],INK[4],RED[4],RED[5],
                            RED[6],GOLD[4],GOLD[5],GOLD[6],CREAM[6],CREAM[7],BLUE[7],
                            BLUE[6],BLUE[6],BLUE[5],BLUE[5],BLUE[4],BLUE[4],BLUE[5],BLUE[4],
                            BLUE[4],BLUE[3],BLUE[3],BLUE[2],BLUE[3],BLUE[2],BLUE[1],BLUE[1]]):
        d.line((0,y,47,y),col)
    for x,y in [(4,3),(11,5),(16,2),(28,2),(39,4),(43,3),(34,6)]:d.point((x,y),CREAM[7])
    d.ellipse((6,5,10,9),fill=CREAM[7])
    d.ellipse((12,3,13,4),fill=GOLD[5])
    for x,y,w in [(2,11,6),(8,10,3),(30,9,8),(38,10,5),(14,12,5)]:
        d.line((x,y,x+w,y),CREAM[6])
    # Distant stair temple and the sea cliffs.
    for i in range(6):
        d.line((38-i,10+i,38+i,10+i),RED[2])
        d.line((38-i,10+i,38,10+i),RED[5])
    d.point((38,9),GOLD[7])
    d.polygon([(0,10),(3,12),(4,14),(13,16),(0,17)],fill=RED[2])
    d.polygon([(47,10),(42,13),(41,16),(47,18)],fill=BROWN[2])
    # Reflected light is broken by alternating tide lines.
    for y in range(15,31):
        w=1+(y%5+1)//2
        x=24+(y%3)-1
        d.line((x-w,y,x+w,y),GOLD[6 if y%2 else 4])
        for j in range(3):
            x=(y*11+j*17)%46
            d.line((x,y,x+1+(j*y)%4,y),BLUE[7 if y%3 else 5])
    d.polygon([(15,8),(19,6),(21,6),(22,4),(26,4),(28,6),(30,6),(33,8),
               (31,10),(27,11),(21,11),(17,10)],fill=INK[0])
    d.line((17,8,31,8),GOLD[4])
    d.line((22,6,26,6),BLUE[6])
    for x in (19,22,25,28):d.point((x,9),CREAM[7])
    d.line((23,11,25,11),GOLD[7])
    d.line((23,12,22,15),CREAM[7])
    d.line((25,12,26,15),CREAM[7])
    for flip in (False,True):
        def X(x):return 47-x if flip else x
        for x,y in [(2,19),(5,17),(7,23),(9,21),(12,26),(14,29)]:
            d.line((X(x),31,X(x),y),BLUE[0])
            d.line((X(x),y,X(x),y+2),GOLD[4])
            d.line((X(x),y+7,X(x+2),y+4),BLUE[1],2)
            d.line((X(x),y+8,X(x-2),y+5),BLUE[0],2)
        d.polygon([(X(0),25),(X(15),31),(X(0),31)],fill=BROWN[0])
    d.rectangle((0,0,47,31),outline=GOLD[3])
    for x in (0,47):
        for y in range(2,31,4):d.point((x,y),GOLD[7])
    for i in range(6):
        x,y=i%3*16,i//3*16
        k="lost_shore_"+str(i+1)
        piece=Image.new("RGB",(16,16))
        piece.paste(im,(-x,-y))
        store(k,piece)
        kit.parent(k,"cube_column",side=k,end="shale_pavers")
        kit.state(k,{"":kit.ref(k)})
        kit.item(k)
        kit.loot(k)


def seal(k,active):
    im=swatch(BLUE,61,"salt").convert("RGBA")
    d=ImageDraw.Draw(im)
    for i,c in enumerate([BROWN[1],GOLD[4],BLUE[1]]):d.rectangle((i,i,15-i,15-i),outline=c)
    d.polygon([(2,8),(7,4),(9,4),(13,8),(9,11),(6,11)],fill=GOLD[5])
    d.ellipse((5,5,10,10),fill=BLUE[7 if active else 4])
    d.rectangle((7,5,8,10),fill=BLUE[0])
    if active:d.point((6,6),CREAM[7])
    else:d.line((3,8,12,8),BROWN[1],2)
    store(k,im)
    kit.parent(k,"cube_all",all=k)


def generate():
    mural()
    for k in ("river_inscription","river_dial"):
        for i in range(4):inscription(k+"_"+str(i),i,k=="river_dial")
        kit.state(k,{"mark="+str(i):kit.ref(k+"_"+str(i)) for i in range(4)})
        kit.item(k,k+"_0")
        kit.loot(k)
    seal("tide_seal_sleeping",False)
    seal("tide_seal_awake",True)
    kit.state("tide_seal",{"answered=false":kit.ref("tide_seal_sleeping"),"answered=true":kit.ref("tide_seal_awake")})
    kit.item("tide_seal","tide_seal_awake")
    kit.loot("tide_seal")
    im=swatch(BLUE,71,"rock").convert("RGBA")
    d=ImageDraw.Draw(im)
    for x in (1,5,10,14):
        d.line((x,0,x,15),GOLD[3])
        d.line((x-1,0,x-1,15),BLUE[1])
        d.point((x,7),GOLD[7])
    store("tide_shutter",im)
    kit.cube("tide_shutter")
    kit.item("tide_shutter")
    kit.loot("tide_shutter")
    for i in range(4):inscription("shore_note_"+str(i),i,True)
    kit.state("memory_of_the_sea",{"beat="+str(i):kit.ref("shore_note_"+str(n))
                                  for i,n in enumerate([1,3,2,0,1,0,2])})
    kit.item("memory_of_the_sea","shore_note_1")
    kit.loot("memory_of_the_sea")
    kit.tags("block",["river_inscription","river_dial","tide_seal","tide_shutter","memory_of_the_sea"]+
             ["lost_shore_"+str(i+1) for i in range(6)],"mineable/pickaxe","blocks_motion_no_leaves")
