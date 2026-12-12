"""Original Lunaryan triptychs and miniature clockwork stages for Jugcraft."""
import random

from PIL import Image, ImageDraw
from wayfarer import discovery
from lunaryan import A, J, M, P, read, save, tag, recipe, box, model, tile, bevel, store, loot

TALES = {"market":"The Canal Bells", "choir":"The Inverted Choir", "signal":"The Red Reply"}
TEXT = {
    "story_market":"The Canal Bells  /  Before the silence, Bellmarket floated lanterns down its canals. Each dairy rang a different bell as the first boats brought milk home.",
    "story_choir":"The Inverted Choir  /  When a stranger answered the bells from the sky, the wardens hung their city from the cavern roof. They forbade even a single note.",
    "story_signal":"The Red Reply  /  A child struck a spoon against a cheese mould. Three red pyramids lit up across the dark. The reply was her song, one note older.",
    "archive":"Use Ringing Selenite on this lower Cantor to record a music box. Sneak and use it with both hands empty to ride back up.",
    "recorded":"You recorded a music box. Play or stop it by hand. Surround one with Lunaryan Ivory Stone to turn it into nine mural tiles.",
    "make_room":"Make room for the music box first.",
    "no_lift":"No paired Cantor here. Look for an intact court with a sealed archive below.",
    "locked":"First echo the four notes of this court.",
    "blocked":"The landing is obstructed. Leave a solid floor and two clear blocks beside the other Cantor.",
    "panel":"Panel row %s, column %s. Use to advance, sneak to step back.",
    "hint_mural":"Start in the middle. Face the wall as you add tiles. Use an empty hand to change a panel.",
    "hint_song":"Use to play or stop. Eight Lunaryan Ivory Stone around this box turn it into a nine-tile mural.",
    "hint_cantor":"Echo the notes above. Sneak with empty hands to ride between paired Cantors.",
}


def panorama(tale):
    """Draw one continuous leaded mosaic. No borders at block boundaries."""
    rng=random.Random(tale)
    im=Image.new("RGB",(48,48),P["night"][0])
    d=ImageDraw.Draw(im)
    g,n,i=P["gold"],P["night"],P["ivory"]
    b=P[dict(market="ice",choir="iris",signal="oak")[tale]]
    # Bands in the sky and sparse, bright tesserae.
    for y in range(3,45):
        t=min(3,max(0,(y-7)//7))
        d.line((2,y,45,y),b[t] if t else n[1])
        for _ in range(3):
            x=rng.randint(3,44)
            d.line((x,y,x+rng.randint(0,2),y),b[max(0,t-1)])
    for _ in range(49):
        d.point((rng.randrange(4,44),rng.randrange(4,25)),rng.choice([g[5],i[5],b[4]]))

    def star(x,y):
        d.line((x-1,y,x+1,y),g[5])
        d.line((x,y-2,x,y+2),g[4])
        d.point((x,y),g[6])

    def arch(x,y,r,paint):
        d.polygon([(x-r,y),(x-r,y-r),(x,y-2*r),(x+r,y-r),(x+r,y)],paint)

    def tower(x,y,r,h):
        d.rectangle((x-r,y-h,x+r,y),n[1])
        d.rectangle((x-r+1,y-h+1,x+r-1,y),i[3])
        d.rectangle((x,y-h+1,x+r-1,y),i[5])
        d.ellipse((x-r,y-h-r,x+r,y-h+r),n[0])
        d.pieslice((x-r+1,y-h-r+1,x+r-1,y-h+r-1),180,360,b[3])
        d.line((x,y-h-r+1,x+1,y-h-1),b[5])
        d.rectangle((x-r,y-h,x+r,y-h+1),g[4])
        d.line((x,y-h-r-3,x,y-h-r),g[5])
        d.rectangle((x-r+1,y-h+2,x+r-1,y),i[4])
        arch(x,y,2 if r>=4 else 1,n[0])
        d.line((x,y-2,x,y-1),g[4])
        if r>=5:
            for u in [-3,0,3]:
                d.line((x+u,y-h+4,x+u,y-h+6),n[1])
                d.point((x+u,y-h+5),g[5])

    if tale=="market":
        # The low canal mirrors windows, boats and the jade cupola.
        d.ellipse((5,4,16,15),g[5])
        d.ellipse((8,3,17,12),n[1])
        star(35,9)
        d.polygon([(0,24),(8,17),(17,24),(33,21),(40,14),(47,20),(47,34),(0,34)],P["blue"][1])
        for x in (4,11,36,43): tower(x,31,3,8+x%3)
        tower(23,32,7,13)
        star(23,9)
        d.rectangle((2,32,45,45),b[0])
        d.line((2,32,45,32),g[4])
        for _ in range(93):
            x,y=rng.randint(3,43),rng.randint(33,44)
            d.line((x,y,x+rng.randrange(3),y),rng.choice(b[1:4]+[g[3] if abs(x-23)<4 else b[2]]))
        for x,y in [(12,37),(34,40)]:
            d.polygon([(x-5,y),(x+5,y),(x+3,y+2),(x-3,y+2)],n[0])
            d.line((x-4,y,x+4,y),g[4])
            d.rectangle((x-1,y-3,x+1,y-1),g[5])
            d.point((x,y-2),i[6])
    elif tale=="choir":
        # A suspended organ over a white well. Ribs narrow to golden tips.
        d.ellipse((7,13,40,46),b[4],outline=g[5])
        d.ellipse((10,15,37,42),b[1],outline=n[0])
        d.ellipse((14,18,33,37),b[3],outline=b[5])
        for x in (4,10,17,23,30,37,43):
            end=29-abs(x-23)//2 if x not in (10,37) else 14
            d.line((x,1,x,10),g[3])
            d.line((x,4,x,8),g[5])
            d.polygon([(x-4,10),(x+4,10),(x+2,end-4),(x,end),(x-2,end-4)],n[0])
            d.line((x-2,11,x-1,end-5),i[4])
            d.line((x+2,11,x+1,end-5),b[3])
            d.line((x,14,x,end-4),g[4])
            d.point((x,end),g[6])
        d.line((3,10,44,10),g[5])
        star(23,32)
        for x in range(3,45):
            y=40-abs(x-23)//2
            d.line((x,y,x,46),n[0])
            d.point((x,y),b[5])
            if x%4==0:d.line((x,y-3,x,y+1),g[4])
        d.polygon([(19,44),(23,36),(27,44)],i[5])
    else:
        d.ellipse((12,5,35,28),g[4],outline=i[5])
        d.ellipse((14,7,33,26),"#c34239",outline=g[3])
        for x,y,w in [(17,11,6),(24,10,4),(20,19,11),(14,15,4),(26,14,5),(21,22,6)]:
            d.line((x,y,x+w,y),"#98283a")
        d.polygon([(1,28),(9,21),(16,26),(25,23),(33,28),(42,21),(46,26),(46,45),(1,45)],b[1])
        d.rectangle((2,33,45,45),b[3])
        for x,y,r in [(23,35,14),(7,38,8),(39,38,8)]:
            d.polygon([(x-r,y),(x,y-r),(x+r,y)],n[0])
            d.polygon([(x-r+2,y-1),(x,y-r+2),(x,y-1)],g[3])
            d.line((x-r,y,x,y-r,x+r,y),g[5])
            for j in range(3,r,3):d.line((x-j+1,y-r+j,x,y-r+j),b[2])
            arch(x,y,2,g[4])
            d.line((x,y-2,x,y),i[6])
            d.line((x,y-r-2,x,5 if r==8 else 12),b[5])
            star(x,y-r-2)
        for k in range(5):
            d.line((22-k,36+2*k,24+k,36+2*k),g[5])
    # Shared stepped bronze frame, corner jewels and small reflected highlights.
    for k,color in enumerate([n[0],g[3],n[0]]):
        d.rectangle((k,k,47-k,47-k),outline=color)
    for x in (2,45):
        for y in (2,45):
            d.rectangle((x-1,y-1,x+1,y+1),g[4])
            d.point((x,y),b[5])
    for j in range(6,43,5):
        for x,y in [(1,j),(46,j),(j,1),(j,46)]:d.point((x,y),g[5])
    return im

def make_seal():
    im,d=tile("archive_seal","night",2)
    for k in range(2):bevel(d,k,k,15-k,15-k,"gold",4-2*k)
    for j in (3,12):
        for k in (3,12):d.point((j,k),P["ice"][5])
    for y in (3,7):
        for x in range(-4,5):
            v=y+4-abs(x)
            d.line((8+x,v,8+x,v+1),P["gold"][5 if y==3 else 3])
    store("archive_seal",im)


def miniature(tale,name):
    """Brass winding handle, patterned lacquer apron and a scene in the round."""
    color={"market":"ice","choir":"iris","signal":"oak"}[tale]
    band=name+"_band"
    im,d=tile(band,"night",2)
    for x in range(1,15):
        y=13-(abs(x-8)%4 in [1,3])
        d.point((x,y),P[color][4])
        d.point((x,14),P["gold"][3])
    for x in (2,8,13):
        d.line((x,12,x,13),P["gold"][5])
    store(band,im)
    parts=[]
    def part(x,y,z,u,v,w,mat,**opts):
        parts.append(box([x,y,z],[u,v,w],mat,**opts))
    part(1,0,1,15,1,15,"night")
    part(1,1,1,15,2,15,"gold")
    part(2,2,2,14,4,14,band)
    part(1,4,1,15,5,15,"gold",top="night")
    part(13,2,7,15,3,8,"gold")
    part(14,2,7,15,4,8,"gold",skip=("down",))
    part(14,3,6,16,4,7,"oak")
    for x in (2,13):
        for z in (2,13):part(x,5,z,x+1,6,z+1,color,glow=8)
    if tale=="market":
        part(4,5,3,12,5.25,6,"ice")
        part(7,5.25,4,10,6,5,"oak")
        part(8,6,4,9,7,5,"gold",glow=12)
        for x,r,h in [(4,1,8),(8,2,11),(12,1,8)]:
            part(x-r,5,9-r,x+r,h,9+r,"ivory")
            part(x-r, h,9-r,x+r,h+1,9+r,"ice")
            part(x-.5,h+1,8.5,x+.5,h+2.5,9.5,"gold",glow=8)
            part(x-.5,6,8.75-r,x+.5,h-1,9-r,"gold",glow=12)
            if r==2:part(7,h+1,8,9,h+2,10,"ice")
    elif tale=="choir":
        for x in (3,12):part(x,5,7,x+1,13,9,"ivory")
        part(3,13,7,13,14,9,"gold")
        for x,y in ((5,10),(8,8),(11,10)):
            part(x-.5,12,7.5,x+.5,13,8.5,"gold")
            part(x-1,y+1,7,x+1,12,9,"iris")
            part(x-.5,y,7.5,x+.5,y+1,8.5,"gold",glow=10)
        part(6,5,6,10,5.5,10,"iris",glow=10)
    else:
        for x,z,r in ((8,9,4),(5,5,2),(11,5,2)):
            for k in range(r):
                h=5+k
                part(x-r+k,h,z-r+k,x+r-k,h+1,z+r-k,"oak" if k<r-1 else "gold")
        # Small rust-red planet, carried behind the peaks on a dark spindle.
        part(7.5,7,11,8.5,11,12,"night")
        part(6,10,10,10,14,12,"oak",glow=6)
        part(7,14,10,9,15,12,"gold")
        part(7,9,10,9,10,12,"gold")
        for x in (5,10):part(x,11,10,x+1,13,12,"gold")
    model(name,parts,band)


def resources():
    names={"archive_seal":"Archive Lift Seal"}
    make_seal()

    def cube(name):
        save(A/"models/block"/(name+".json"),dict(parent=M+"block/cube_all",textures=dict(all=J+"block/"+name)))

    def publish(name,models,icon):
        save(A/"blockstates"/(name+".json"),dict(variants={k:dict(model=J+"block/"+v) for k,v in models.items()}))
        save(A/"items"/(name+".json"),dict(model=dict(type=M+"model",model=J+"block/"+icon)))
        loot(name)

    cube("archive_seal")
    publish("archive_seal",{"":"archive_seal"},"archive_seal")
    recipe("archive_seal",["FF","FF"],dict(F="choir_fresco"))
    discovery("choir_fresco","archive_seal")
    for tale,title in TALES.items():
        song="lunar_"+tale+"_music_box"
        mural="lunar_"+tale+"_mural"
        names[song]=title+" Music Box"
        names[mural]=title+" Mural Tile"
        miniature(tale,song)
        publish(song,{"":song},song)
        scene=panorama(tale)
        panels={}
        for k in range(9):
            name=mural+"_"+str(k)
            x,y=k%3*16,k//3*16
            store(name,scene.crop((x,y,x+16,y+16)))
            cube(name)
            panels["panel="+str(k)]=name
        publish(mural,panels,panels["panel=4"])
        recipe(mural,["III","IBI","III"],dict(I="lunaryan_ivory",B=song),9)
        discovery(song,mural)
    tag("minecraft/tags/block/mineable/pickaxe",list(names))
    tag("minecraft/tags/block/blocks_motion_no_leaves",list(names))
    path=A/"lang/en_us.json"
    strings=read(path)
    strings.update({"block.jugcraft."+k:v for k,v in names.items()})
    strings.update({"choir.jugcraft."+k:v for k,v in TEXT.items()})
    save(path,dict(sorted(strings.items())))


if __name__=="__main__":
    resources()
