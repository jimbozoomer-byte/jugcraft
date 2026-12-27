"""Original canal-city stone, painted faience, cloth and sky. OpenAI Codex (GPT-6)."""
import math
from random import Random
from PIL import Image, ImageDraw
from wayfarer import A
from lunar_masonry import blocks


def colors(s):
    return [tuple(bytes.fromhex(k)) for k in s.split()]


RED=colors("522534 773038 923e32 a94a31 b95833 cc6d40 df8753 eca975")
DUST=colors("7f352a 984431 b65132 c65d32 d36b37 dc773e e78a4c f0a564")
CREAM=colors("775040 976855 b58662 cda172 e1b987 eeca9a f7daab ffe9c5")
BROWN=colors("261e2c 362635 452c39 52343b 633f42 744747 8b5750 a86855")
CLAY=colors("843d32 994733 b35434 c76439 d47844 e18449 e89459 f6b176")
BLUE=colors("14203a 192c47 1b3c5b 1a5070 166583 198398 36a6ab 7ad8c2")
GOLD=colors("6d3024 994526 b96524 d38525 eea535 f7c54f ffdf81 fff2c2")
RUBY=colors("521d33 792435 982939 ae3140 c13a3c d5483c e45c46 f67c51")
INK=colors("161632 202249 303164 383d75 484d8c 575c9d 686da7 888ac3")


def store(name,im,folder="block"):
    p=A/f"textures/{folder}/{name}.png"
    p.parent.mkdir(exist_ok=True,parents=True)
    im.save(p)


def swatch(ramp,seed,style):
    # Wrap grouped marks through both edges. Wind ripples, fractures and flecks
    # are drawn separately so an outcrop still reads differently from rammed mud.
    rng=Random(seed)
    im=Image.new("RGB",(16,16),ramp[4])
    def stroke(x,y,pattern,t):
        for j,row in enumerate(pattern):
            for i,c in enumerate(row):
                if c!=".":
                    im.putpixel(((x+i)%16,(y+j)%16),ramp[max(0,min(7,t+int(c)-3))])
    for _ in range(44):
        x,y=rng.randrange(16),rng.randrange(16)
        stroke(x,y,rng.choice([["333","33."],["3.33"],["33333"],[".33","333"]]),rng.choice((3,4,4,5)))
    if style=="rock":
        stroke(1,2,["...4444455","33222133..","55...2....","......2..."],3)
        stroke(10,9,["....5555","33321123","...255..","..3....."],3)
        stroke(3,12,[".223","455."],3)
        stroke(11,5,["..24","231."],4)
    if style=="dune":
        stroke(12,3,["....55555","555543333","43333...."],4)
        stroke(4,11,["...555555","555333...","33......."],4)
        for x,y in [(8,6),(3,14),(13,9),(4,8)]:stroke(x,y,["23","5."],3)
    if style=="plaster":
        stroke(2,6,[".2332","3224.","455.."],4)
        stroke(11,13,[".23.","3254"],4)
    if style=="salt":
        for x,y in [(3,4),(8,13),(13,8),(15,1)]:
            stroke(x,y,[".64","742","52."],4)
    return im


def tile(motif,seed):
    # Source rows are a hand-drawn half tile. Mirroring keeps the wall bands
    # continuous and gives every motif a hard silhouette at normal distance.
    rng=Random(seed)
    im=Image.new("RGB",(16,16))
    shades={" ": (BLUE,1),".":(BLUE,3),"t":(BLUE,5),"T":(BLUE,6),"a":(BLUE,7),
            "g":(GOLD,3),"G":(GOLD,5),"Y":(GOLD,6),"W":(CREAM,7),"r":(RED,4),"b":(BROWN,1)}
    assert len(motif)==16
    for y,row in enumerate(motif):
        assert len(row)==8,row
        for x,c in enumerate(row+row[::-1]):
            ramp,n=shades[c]
            im.putpixel((x,y),ramp[n-(rng.randrange(6)==0)])
    return im


SUN=[
"bbbbbbbb","bGGGGGGG","bg  .  G","bg G.t.G","bg .t  t","bg  . GG","bg . GYY","bgGGtGYY",
"bg . GGG","bg  . gg","bg .t  t","bg G.t.G","bg  .  G","bg.....g","bggggggg","bbbbbbbb"]
LOTUS=[
"gggggggg","YYYYYYYY","........","   .   W"," W  W  a"," aT aT T"," .Tt TTt","  .Tt Tt",
"G  .Tt t","gGg .Tt.","  gGg.t.","    gGGG","     .Tt","........","GGGGGGGG","bbbbbbbb"]
LIGHT=[
"bbbbbbbb","bggggggg","bgG....G","bg..TT.G","bg.TaaT.","bg.TaWWW","bg.TaWWW","bGG.WWWW",
"bg..WWWW","bg.TaWWW","bg.TaWWW","bg.TaaT.","bg..TT.g","bg.....g","bggggggg","bbbbbbbb"]


def wave():
    im=Image.new("RGB",(16,16),BLUE[2])
    d=ImageDraw.Draw(im)
    d.line((0,0,15,0),GOLD[5])
    d.line((0,15,15,15),GOLD[2])
    rows=["................",".....aaaa.......","...aaTTTTaa.....","..aTTttttTTa....",
          ".aTtt....tTTa...",".aTt..aaa.tTa...", "aTt..aTTTa.Ta..a","TTt..aTt.a.Ta.aT",
          "Ttt..aTT.T.TaaTT","tttt..aaaa.TTTtt","t.Ttt.....TTtt.t","..aTTTttTTTt....",
          "...aaaTTTTa.....","......aaaa......"]
    for y,row in enumerate(rows,1):
        assert len(row)==16
        for x,c in enumerate(row):im.putpixel((x,y),BLUE[{".":2,"t":4,"T":6,"a":7}[c]])
    return im


def masonry():
    for k,p,s in [("martian_ochre",DUST,"dune"),("martian_scarp",RED,"rock"),
                  ("martian_saltstone",CREAM,"salt"),("martian_shale",BROWN,"rock"),
                  ("canal_adobe",CLAY,"plaster")]:
        store(k,swatch(p,k,s))
    def ramp(p):return ["#"+bytes(c).hex() for c in p]
    blocks("scarp_bricks",ramp(RED),[(0,5,0,[10,6]),(5,5,5,[8,8]),(10,6,1,[6,10])])
    blocks("saltstone_ashlar",ramp(CREAM),[(0,8,0,[11,5]),(8,8,6,[8,8])])
    blocks("shale_pavers",ramp(BROWN),[(0,8,1,[7,9]),(8,8,12,[10,6])])
    for key,design in [("martian_sun_tile",SUN),("canal_lotus_border",LOTUS),("tide_lamp",LIGHT)]:
        store(key,tile(design,key))
    store("canal_wave_tile",wave())
    im=swatch(CREAM,19,"salt")
    d=ImageDraw.Draw(im)
    for x in (2,7,12):
        for i,n in enumerate((6,2,3,5)):
            d.line((x+i-1,2,x+i-1,13),CREAM[n])
    for y,n in [(0,2),(1,6),(14,3),(15,1)]:d.line((0,y,15,y),CREAM[n])
    store("fluted_saltstone",im)
    for key,p in [("madder_sailcloth",RUBY),("indigo_sailcloth",INK)]:
        im=Image.new("RGB",(16,16))
        for y in range(16):
            for x in range(16):
                n=(4,4,5,5,5,4,3,3)[(x+y//6)%8]+int((x+3*y)%11==0)
                col=p[n]
                if y in (0,15):col=p[1]
                if y in (2,13):col=GOLD[4+x%2]
                if y in (3,12) and x%4 in (1,2):col=CREAM[6]
                im.putpixel((x,y),col)
        store(key,im)


def sky():
    import numpy as np
    from wayfarer_sky import terrain,layer,unit,clip
    n=384
    u,v=np.meshgrid(*([(np.arange(n)+.5)*2/n-1]*2))
    one=np.ones_like(u)
    faces=[(u,-one,v),(u,-v,-one),(u,v,one),(u,one,-v),(one,u,v),(-one,-u,v)]
    atlas=Image.new("RGB",(3*n,2*n))
    for i,coords in enumerate(faces):
        ray=np.stack(coords,axis=-1)
        ray/=np.linalg.norm(ray,axis=2)[...,None]
        x,y,z=np.moveaxis(ray,-1,0)
        dust=terrain(2*x+3*z,19*y+.6*x)
        h=clip(y+.022*dust)
        col=layer([231,145,94],[149,71,65],np.sqrt(h))
        col=layer(col,[41,36,66],clip(h*1.32))
        col=layer(col,[255,191,129],clip(dust*.45-.13)*clip(1-y*2.8))
        # A cool halo around the low sun, with two differently cratered companions.
        r=np.linalg.norm(ray-unit([.95,.29,.27]),axis=2)
        col=layer(col,[151,201,233],np.exp(-r*r*16)*.93)
        col=layer(col,[255,239,202],np.exp(-r*r*340))
        col=layer(col,[255,250,228],r<.045)
        for j,(axis,size) in enumerate([((-.24,.48,-1),.075),((-.59,.67,-1),.029)]):
            forward=unit(axis)
            right=unit(np.cross([0,1,0],forward))
            up=np.cross(forward,right)
            a,b=ray@right/size,ray@up/size
            rough=terrain(a*3+j*15,b*3)
            shape=a*a+b*b*(1.24 if j==0 else .94)+rough*.08
            light=a*.74+b*.29+np.sqrt(clip(1-shape))*.39
            pits=((a+.13)**2+(b-.38)**2<.043)|((a-.37)**2+(b+.36)**2<.09)
            tone=np.floor(clip(light+.13*rough-.34*pits)*6)/6
            body=layer([80,49,61],[249,194,141],tone)
            col=layer(col,body,(shape<1)&(ray@forward>0))
        atlas.paste(Image.fromarray(col.clip(0,255).astype("uint8")),(i%3*n,i//3*n))
    store("wayfarer_mars",atlas,"environment")


if __name__=="__main__":
    masonry()
    sky()
