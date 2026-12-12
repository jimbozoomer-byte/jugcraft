"""Original voxel sculpture, stained glass, inlaid rug and scribal furniture for Death's Office.
OpenAI Codex (GPT-6). Run from the checkout with Pillow.
"""
import json
import math
from pathlib import Path
from PIL import Image, ImageDraw
from festival_mesh import ASSETS, Mesh, rgb, mix

PAINT = {
    "void":"171122 0d0916 05040b", "coal":"2b243c 191426 0a0912",
    "fold":"393247 231e31 110f1f", "silk":"50405e 30233f 191124",
    "heather":"74558b 473255 21192e", "velvet":"622b69 321735 1a0c24",
    "gold":"ffe5a0 b0803f 644226", "edge":"bd955b 75522f 42273a",
    "bone":"fff0c9 d8c4a2 9f866d", "ivory":"fff6da ebdabb ba9e79",
    "shadow":"bfaa8d 97806a 675244", "eye":"fff3ff edbbff c775ff",
    "iris":"bf76ff 883dce 462060", "glass":"e3d4ff 9c7cdd 634384",
    "sand":"fff3ab f9bd57 b26844", "quill":"f2dbff c6a2de 8564b2",
}


def reaper():
    m=Mesh(PAINT,1024)
    b=m.add
    m.part("body",(0,24,0))
    b("coal",-11,-57,-7,22,51,15)
    b("velvet",-5,-54,-7.3,10,46,2)
    # Hanging stoles taper toward the floor. Each fold catches a different strip of light.
    for s in (-1,1):
        for i in range(5):
            x=s*(6+i*3)
            y=-54+i*4
            end=(-3,-1,-6,-2,-9)[i]
            z=(-9,-10,-8,-6,-3)[i]
            b(("fold","coal","silk","fold","coal")[i],x-2,y,z,4,end-y,13)
            b("void",x-1,end,z+1,2,2+i%3,7)
            if i==0:
                b("edge",x-s*1.5-.5,y,z-.15,1,46,1)
                for j in range(4):
                    b("gold",x-1,-15+j,z-.24,2,1,1)
        for i in range(4):
            b("fold" if i%2 else "coal",s*(5+i*3)-3,-36+i*4,6+i,6,34-i*4,6)
        b("fold",s*11-8,-60,-9,16,13,18)
        for j in range(4):
            x=s*(3+j*4)
            b("silk" if j%2==0 else "fold",x-3,-58-j,-11+j,6,8+j,4)
            b("edge",x-2,-51-j,-11.18+j,4,1,1)
    b("gold",-3,-53,-11.8,6,6,2)
    b("velvet",-2,-52,-12,4,4,1)
    b("glass",-1,-51,-12.3,2,2,1)
    for i in range(3):
        b("edge",-.5,-47+i*2,-9,1,2,1)
    b("gold",-1.5,-41,-9.2,3,3,1)
    # Deep hood. The face is inset behind the pointed rim and projects beyond its own recessed sockets.
    m.part("head",(0,-59,-3),parent="body")
    b("void",-14,-26,-10,28,28,19)
    b("coal",-15,-24,-6,30,24,18)
    b("fold",-12,-29,-10,24,5,20)
    b("coal",-7,-32,-8,14,4,16)
    b("fold",-3,-34,-6,6,3,9)
    for s in (-1,1):
        for j,(x,y,w,h,z) in enumerate([(14,-19,5,22,-16),(12,-23,5,7,-17),(9,-26,6,6,-18),(5,-29,6,5,-19)]):
            b("fold",s*x-w/2,y,z,w,h,18)
            b("silk",s*x-w/2,y,z-.2,w,1 if j else h,1)
            b("heather",s*(x-w/2)-.5,y+1,z-.32,1,h-1,1)
        b("coal",s*14-3,-5,-17,6,9,8)
        b("fold",s*16-2,1,-14,4,6,6)
    b("silk",-3,-30,-19.3,6,4,6)
    b("edge",-.5,-29,-19.5,1,3,1)
    b("shadow",-8,-21,-13,16,16,8)
    b("bone",-9,-21,-15,18,7,10)
    b("ivory",-7,-23,-14.7,14,3,9)
    b("bone",-2,-15,-15.4,4,5,3)
    b("void",-1,-11,-15.7,2,3,1)
    b("void",-5,-7,-14.75,10,5,2)
    for s in (-1,1):
        b("void",s*5-3,-15,-15,6,5,2)
        b("iris",s*5-1,-13.6,-15.2,2,2,1)
        b("eye",s*5-.5,-13.1,-15.36,1,1,1)
        b("ivory",s*3-2,-16,-16.1,4,2,2)
        b("bone",s*7-2,-17,-16,4,2,2)
        b("bone",s*7-2,-10,-15.3,4,3,3)
        b("shadow",s*5-1,-9,-14.7,2,7,2)
        b("bone",s*3-2,-9,-15,4,2,2)
        for x in (1,3,5):
            b("ivory",s*x-.75,-7.3,-15.5,1,2,1)
            b("bone",s*x-.75,-4.6,-15.3,1,2,1)
    b("bone",-5,-2.8,-15,10,2,4)
    b("shadow",-3,-1,-14,6,1,3)
    for s,name in ((-1,"scribe"),(1,"glass")):
        m.part(name,(s*17,-52,-2),parent="body")
        b("coal",-6,-3,-7,12,25,13)
        for i in range(3):
            b("fold" if i!=1 else "silk",-6+i*4,-3,-7.2,4,22+i*2,2)
            b("coal",-5+i*4,20,0,3,9+i*2,5)
        b("fold",-6,12,-17,12,15,14)
        b("velvet",-5,13,-17.2,10,12,2)
        b("edge",-6,12,-16.8,12,1,1)
        for side in (-1,1):
            b("edge",side*5.5-.5,13,-17.1,1,14,1)
            b("shadow",side*1.6-1,17,-23,2,2,7)
        b("bone",-3,16,-27,6,4,5)
        for i in range(4):
            x=-3+i*2
            b("ivory",x,17,-29,1,2,3)
            b("bone",x,18,-30,1,3+i%2,1)
            b("shadow",x,20+i%2,-30,1,1,2)
        b("bone",-s*4-.5,15,-27,1,4,2)
        if s<0:
            # A long pale quill points down toward the player's entry in the book.
            for j in range(16):
                x=3-j//2
                b("gold" if j<4 else "quill",x,26-j*2,-28,1,3,1)
                if j>=7:
                    width=min(4,j-6,17-j)
                    b("quill",x-width,26-j*2,-27.9,width,2,1)
                    if j%3: b("ivory",x+1,26-j*2,-27.9,max(1,width-1),2,1)
        else:
            for y in (4,15): b("gold",-5,y,-31,10,1,9)
            for x in (-4,4):
                for z in (-30,-24): b("edge",x-.5,5,z,1,10,1)
            for i in range(5):
                size=7-(i//2)*2
                b("glass",-size/2,5+i,-27-size/2,size,1,size)
                b("sand" if i<2 else "glass",-size/2,14-i,-27-size/2,size,1,size)
            b("sand",-.5,9,-30,1,5,1)
    m.save("grim_reaper")


def data(path, obj):
    if path.startswith("models/") and isinstance(obj, dict) and obj.get("elements"):
        import model_writer
        obj = dict(obj, elements=list(obj["elements"]))
        model_writer.finish_elements(obj["elements"])
    path=ASSETS/(path+".json")
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(obj,indent=2)+"\n",encoding="utf8",newline="\n")


def texture(name, image):
    image.save(ASSETS/"textures/block"/(name+".png"))


def cuboid(lo,hi,mat):
    return {"from":lo,"to":hi,"faces":{side:{"texture":"#"+mat} for side in ("up","down","north","south","east","west")}}


def model(name,textures,elements):
    data("models/block/"+name,{"textures":{"particle":next(iter(textures.values())),**textures},"elements":elements})


def mosaic(name,im,rug=False):
    variants={}
    for i in range(9):
        x,y=i%3*16,i//3*16
        part=name+"_"+str(i)
        texture(part,im.crop((x,y,x+16,y+16)))
        model(part,{"tile":"jugcraft:block/"+part},[cuboid([0,0,0],[16,1 if rug else 16,16],"tile")])
        variants["design="+str(i)]={"model":"jugcraft:block/"+part}
    data("blockstates/"+name,{"variants":variants})


def textile():
    im=Image.new("RGB",(48,48),"#532879")
    p=ImageDraw.Draw(im)
    p.rectangle((0,0,47,47),outline="#ceaa63")
    p.rectangle((2,2,45,45),outline="#9565b6")
    p.polygon([(24,3),(44,24),(24,44),(3,24)],fill="#301e4c",outline="#d0aa72")
    for x in (7,40):
        for y in (7,40):
            p.polygon([(x,y-3),(x+2,y),(x,y+3),(x-2,y)],fill="#f0cd89")
    skull=[
        "    xxxxx    ","  xxxxxxxxx  "," xxxxxxxxxxx ","xxxxxxxxxxxxx","xxxxxxxxxxxxx",
        "x   xxxxx   x","x    xxx    x","xx   xxx   xx","xxxxxxxxxxxxx"," xxx  x  xxx ",
        "   xxxxxxx   ","   x x x x   ","   x x x x   "]
    for y,line in enumerate(skull):
        for x,c in enumerate(line):
            if c=="x": p.rectangle((11+x*2,10+y*2,12+x*2,11+y*2),fill="#f6e3bf" if y<9 else "#d2b7ad")
    for y in range(48):
        for x in range(48):
            im.putpixel((x,y),mix(im.getpixel((x,y)),(35,19,58),((x*3+y*7+x*y)%11)/80))
    mosaic("office_carpet",im,True)


def glass():
    im=Image.new("RGB",(48,48),"#211b31")
    p=ImageDraw.Draw(im)
    for y in range(48):
        for x in range(48):
            dx=abs(x-23.5)
            if dx>21 or y<2+dx*.56+dx*dx*.022 or y>45: continue
            a=(x+2*y)%16
            b=(x-2*y)%16
            i=((x+2*y)//16*3+(x-2*y)//16)%6
            color=["45348a","6d52ae","5344a2","9774d4","9260b2","544ba8"][i]
            if min(a,b)<2: color="292044"
            if dx>19 or y==44: color="c89f68"
            im.putpixel((x,y),rgb(color))
    p.ellipse((9,12,38,41),fill="#201831",outline="#f4ce85",width=2)
    p.ellipse((12,15,35,38),fill="#503680",outline="#9469ba")
    p.polygon([(17,18),(30,18),(25,26),(30,34),(17,34),(22,26)],fill="#e3d3ff",outline="#f9e6a1")
    p.polygon([(20,22),(27,22),(24,26),(23,26)],fill="#e9a74d")
    p.polygon([(20,33),(27,33),(24,29)],fill="#d29439")
    for y in (17,35): p.rectangle((16,y,31,y+1),fill="#ffd576")
    for x,y in ((6,27),(41,27),(23,8),(8,39),(39,39)):
        p.line((x-1,y,x+1,y),fill="#ffebbb")
        p.line((x,y-2,x,y+2),fill="#ffebbb")
    mosaic("office_lancet",im)


def gateway():
    im=Image.new("RGB",(16,48))
    p=ImageDraw.Draw(im)
    for y in range(48):
        for x in range(16):
            r=math.hypot((x-7.5)*2,y-22)
            t=.5+.45*math.cos(r*.84+y*.16+math.sin(y*.4+x*.2))
            im.putpixel((x,y),mix(rgb("211536"),rgb("824dbf"),t))
    p.polygon([(7,8),(14,20),(8,32),(1,20)],fill="#1c112c",outline="#e9c476")
    p.ellipse((5,17,10,22),fill="#fae6a3")
    p.rectangle((7,21,8,25),fill="#fae6a3")
    for x,y in ((3,7),(10,4),(12,32),(2,29),(4,41),(9,37),(14,12),(12,45)):
        p.point((x,y),fill="#fff4ff")
    for y in range(3):
        key="office_passage_"+str(2-y)
        texture(key,im.crop((0,y*16,16,y*16+16)))
        model(key,{"veil":"jugcraft:block/"+key},[cuboid([0,0,7],[16,16,9],"veil")])
    for i in range(3):
        key="office_passage_frame_"+str(i)
        el=[cuboid([0,0,0],[16,16,16],"stone")]
        for z in (-.3,15.3):
            el.append(cuboid([2,1,z],[14,15,z+1],"trim"))
            el.append(cuboid([7,1,z-.08 if z<0 else z+.08],[9,15,z+.92 if z<0 else z+1.08],"gold"))
            if i:
                el.append(cuboid([4,4,z-.2 if z<0 else z+.2],[12,12,z+.8 if z<0 else z+1.2],"gold"))
                el.append(cuboid([5,5,z-.3 if z<0 else z+.3],[11,11,z+.7 if z<0 else z+1.3],"gem" if i==2 else "stone"))
        model(key,{"stone":"minecraft:block/polished_blackstone_bricks","trim":"minecraft:block/polished_blackstone",
                   "gold":"minecraft:block/raw_gold_block","gem":"minecraft:block/amethyst_block"},el)
    variants={}
    for face,angle in zip(("north","east","south","west"),(0,90,180,270)):
        for i in range(12):
            suffix=str(i//3) if i in (1,4,7) else "frame_"+str(2 if i==10 else int(i<3 or i>=9))
            variants[f"facing={face},piece={i}"]={"model":"jugcraft:block/office_passage_"+suffix,"y":angle}
    data("blockstates/office_passage",{"variants":variants})


def desk():
    im=Image.new("RGB",(16,16),"#e6d3a8")
    p=ImageDraw.Draw(im)
    p.rectangle((0,0,15,15),outline="#ae8458")
    p.rectangle((2,3,4,5),fill="#933645")
    for y in range(3,14,2):
        for x in range(6 if y<7 else 2,14):
            if (x*y+y)%7!=1:p.point((x,y),fill="#594054")
    texture("reapers_page",im)
    el=[cuboid([0,0,1],[16,1,15],"cover"),cuboid([.5,1,1.5],[7.8,2.5,14.5],"page"),
        cuboid([8.2,1,1.5],[15.5,2.5,14.5],"page"),cuboid([7.8,1,7],[8.2,2,16.4],"silk"),
        cuboid([7.8,-3,16],[8.2,2,16.4],"silk"),cuboid([7.55,-3.6,15.9],[8.45,-3,16.5],"gold")]
    for x in (-10,19):
        for j in range(3):
            el.append(cuboid([x,j*1.6,4],[x+7,j*1.6+1.55,12],("cover","silk","hide")[j]))
            el.append(cuboid([x+.4,j*1.6+.24,11.95],[x+6.6,j*1.6+1.29,12.1],"paper"))
    # Rolled inventory hanging over the desk, wax seal and an ink bottle.
    el.extend([cuboid([18,.05,12],[26,.18,16.2],"paper"),cuboid([18,-11,16],[26,.18,16.2],"page"),
               cuboid([17.7,-12,15.7],[26.3,-10.5,17],"paper"),cuboid([21,-9,16.2],[23,-7,16.5],"silk"),
               cuboid([-6,0,12],[-3,2.5,15],"ink"),cuboid([-5.6,2.5,12.4],[-3.4,3,14.6],"gold")])
    model("reapers_ledger",{"page":"jugcraft:block/reapers_page","cover":"minecraft:block/brown_terracotta",
        "paper":"minecraft:block/sandstone_top","gold":"minecraft:block/gold_block","silk":"minecraft:block/red_wool",
        "hide":"minecraft:block/blue_terracotta","ink":"minecraft:block/black_concrete"},el)
    el=[cuboid([0,0,0],[16,16,13],"wood")]
    colors=["wine","plum","tan","navy","moss","wine"]
    for y in (0,8):
        el.append(cuboid([0,y,13],[16,y+1,16],"wood"))
        x=0
        for j,w in enumerate((3,2,2,4,2,3)):
            h=5+(j*5+y)%3
            el.append(cuboid([x+.1,y+1,13],[x+w-.1,y+1+h,15],colors[(j+y)%6]))
            for v in (1,h-1):
                el.append(cuboid([x+.3,y+1+v,14.95],[x+w-.3,y+1.4+v,15.1],"gold"))
            x+=w
    # Repeat the spines on each exposed wall by using a four-sided book texture below.
    colors={"wood":"3e2525","wine":"803748","plum":"633e65","tan":"97704b","navy":"373557","moss":"365047","gold":"e4b675"}
    for k,v in colors.items():
        tile=Image.new("RGB",(16,16))
        for y in range(16):
            for x in range(16):
                tile.putpixel((x,y),mix(rgb(v),rgb("190f25"),((x*7+y*3+x*y)%9)/36))
        texture("office_folio_"+k,tile)
    # The same recessed spines face the aisle from both long sides.
    turned=[]
    for angle in (90,270):
        for e in el:
            lo,hi=e["from"],e["to"]
            if angle==90: box=([lo[2],lo[1],16-hi[0]],[hi[2],hi[1],16-lo[0]])
            else: box=([16-hi[2],lo[1],lo[0]],[16-lo[2],hi[1],hi[0]])
            if e==el[0]: continue
            turned.append(cuboid(*box,e["faces"]["up"]["texture"][1:]))
    model("office_folios",{k:"jugcraft:block/office_folio_"+k for k in colors},
          [cuboid([3,0,0],[13,16,16],"wood")]+turned)
    for key in ("office_folios","reapers_ledger"):
        data("blockstates/"+key,{"variants":{"":{"model":"jugcraft:block/"+key}}})


if __name__=="__main__":
    reaper()
    textile()
    glass()
    gateway()
    desk()

def ledger_frame():
    im=Image.new("RGBA",(304,218))
    p=ImageDraw.Draw(im)
    for i,tone in enumerate(["100d17","60465e","e6bd76","654769","251d33","41334e","201a2c"]):
        p.rectangle((i,i,303-i,217-i),fill="#"+tone)
    p.rectangle((8,37,295,178),fill="#b98e5b")
    for y in range(38,178):
        for x in range(9,295):
            edge=min(x-9,294-x,y-38,177-y)
            t=.22*max(0,1-edge/9)+((x*31+y*13+x*y)%31)/650
            im.putpixel((x,y),mix(rgb("f2dfb6"),rgb("886449"),t)+(255,))
    for x,y in ((5,5),(298,5),(5,212),(298,212)):
        p.polygon([(x,y-4),(x+4,y),(x,y+4),(x-4,y)],fill="#f8d48c")
        p.rectangle((x-1,y-1,x+1,y+1),fill="#bd81ed")
    p.line((37,32,286,32),fill="#60475c")
    p.polygon([(22,7),(34,20),(22,34),(10,20)],fill="#58366a",outline="#dbb072")
    for y,line in enumerate(["  xxxxx  "," xxxxxxx ","xxxxxxxxx","xxxxxxxxx","x  xxx  x","x  xxx  x","xxxx xxxx"," xxxxxxx ","  x x x  "]):
        for x,c in enumerate(line):
            if c=="x":p.point((18+x,15+y),fill="#ffe7b6")
    im.save(ASSETS/"textures/gui/death_ledger.png")


if __name__=="__main__":
    ledger_frame()
