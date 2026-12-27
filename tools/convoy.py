"""The Ship That Came Home Twice. Original lunar pier art by OpenAI Codex (GPT-6)."""
from PIL import Image, ImageDraw
from relief_ship import B, SKY, G, IV, W, LEAF, frame, glint, stamp, tile, ramp, item, box, FACETS
from wayfarer import A, M, save
from lunaryan import store, loot, model

FINISH=("draco_scales","amber_deck","rift_basalt","memory_glass","signal_opal")
FIXED=("convoy_berth","freight_invoice","dairy_beacon","witness_beacon","jailer_ramp","jailer_deck","cargo_release")
C=ramp("281728 43222a 683027 89412a b05b30 d88042 f2a258 fbd087 fce2a6")
D=ramp("100f20 201b2d 2d2334 3e2d3e 533748 705059 9f6c67 b48372 d6a88c")
O=ramp("19193b 302b63 3f4384 496c9f 6097c3 6fd4e0 94eedd bbf9ed fffffb")


def metal():
    # Rows of overlapping scales with uneven edge wear and small oxidised patches.
    im,d=tile(C,2)
    for x in range(16):
        for y in range(16):
            i=(x+(y//4%2)*4)%8
            h=min(i,7-i)//2
            k=(3,4,5,5,4,3,3,2)[i]
            if y%4==h:k=1
            elif y%4==h+1:k=(4 if i>4 else 6)
            tone=C[k]
            if (x,y) in ((5,3),(5,4),(6,3),(9,11),(2,9),(10,11),(9,12)):tone=LEAF[2+(x%2)]
            d.point((x,y),tone)
    store("draco_scales",im)
    im,d=tile(D,2)
    for i in (1,5,9,13):
        d.rectangle((i,1,i+1,14),C[5])
        d.line((i,2,i,13),G[7])
        d.line((i+2,1,i+2,14),D[0])
    for y in (0,7,14):
        d.line((0,y,15,y),D[4])
        d.line((0,y+1,15,y+1),D[1])
        for x in (0,7,8,15):d.point((x,y),C[5])
    store("amber_deck",im)
    im,d=tile(D,2)
    frame(d,D,0,2)
    d.line((3,4,8,4,9,5,10,5),D[3])
    d.line((10,11,14,11),D[1])
    for x,y in ((1,1),(14,14),(14,1),(1,14)):d.point((x,y),D[4])
    store("rift_basalt",im)
    im=Image.new("RGBA",(16,16))
    d=ImageDraw.Draw(im)
    frame(d,O,0,3)
    for xy in ((3,9,9,3),(5,9,9,5),(9,13,13,9),(2,4,4,2)):
        d.line(xy,O[5])
    glint(d,4,8,O)
    store("memory_glass",im)
    im,d=tile(O,4)
    frame(d,O,0,2)
    for k in (1,2,4):
        frame(d,O,k,3+k//2)
    d.rectangle((5,5,10,10),O[7])
    glint(d,7,7,O)
    store("signal_opal",im)


def signs():
    for k,name in enumerate(FIXED):
        pier=k<4
        edge=G if pier else C
        field=SKY if pier else D
        im,d=tile(field,1)
        frame(d,edge,0,4)
        frame(d,field,1,3)
        if k==0:
            for x,y in ((7,6),(3,4),(12,7),(8,12),(6,9),(11,3),(4,12)):glint(d,x,y,O)
        if k==1:
            d.rectangle((3,2,12,13),G[4])
            d.rectangle((3,2,11,12),IV[7])
            for y in (4,6,8,10):
                d.line((4,y,6+y%4,y),C[3])
                d.point((10,y),C[1])
            d.ellipse((8,8,12,12),C[2])
            d.line((10,9,10,11),C[6])
        if k==2:
            stamp(d,3,3,["...4555...","..577875..",".67757765.","4775677653","6777777554","5888888886","3222222222","..255552..","...4664..."],G)
        if k==3:
            stamp(d,2,3,["...455554...","..56777765..",".5678888875.","457888888754","..11222211..","...355553...","..5......5..",".5...77...5."],O)
        if k in (4,5):
            for x in range(3,13):
                i=min(x-3,12-x)
                d.line((x,4+i,x,5+i),C[6])
                d.line((x,8+i,x,9+i),C[4])
            if k==5:
                d.rectangle((4,5,11,10),D[1])
                d.line((4,6,7,8,11,6),G[6])
                d.line((7,5,7,10),C[5])
        if k==6:
            d.rectangle((3,4,12,11),G[3])
            d.rectangle((4,4,11,10),G[6])
            d.polygon(((5,6),(7,6),(7,5),(10,7),(7,9),(7,8),(5,8)),C[1])
        store(name,im)


def curds():
    im,d=tile(G,5)
    for x,y in ((3,2),(6,6),(11,13),(3,11),(9,9),(12,5)):
        d.rectangle((x,y,x+1,y+1),G[3])
        d.point((x+1,y+1),G[4])
        d.line((x,y+2,x+1,y+2),G[6])
    store("roused_curd",im)
    im,d=tile(C,5)
    for i in range(16):
        d.line((0,i,15,i),G[(4,5,5,6,3)[i%5]])
    store("whey_rind",im)
    # The cup repeats its last few seconds as a single native animated sprite on two faces.
    strip=Image.new("RGBA",(16,16*10))
    for i in range(10):
        d=ImageDraw.Draw(strip)
        y=16*i+(1,1,2,3,5,8,11,10,11,11)[i]
        x=(4,5,6,7,8,8,9,10,10,10)[i]
        pattern=([".8888.","267752","378843",".5664."] if i<2 else
                 ["..87..",".8864.","547752",".3776.","..24.."] if i<5 else
                 [".43..","86753","87853","76752",".42.."])
        stamp(d,x,y,pattern,O)
        if i in (7,8):glint(d,x-1,y+2,G)
    store("falling_cup",strip)
    save(A/"textures/block/falling_cup.png.mcmeta",{"animation":{"frames":[{"index":0,"time":1162},1,2,3,4,5,6,7,8,{"index":9,"time":22}],"frametime":2}})


def table(echo):
    name="echo_breakfast" if echo else "broken_breakfast"
    trim="signal_opal" if echo else "gilded_sail_pearl"
    legs="sounder_tile" if echo else "skiff_enamel"
    parts=[box((3,0,3),(13,2,13),legs),box((6,2,6),(10,8,10),trim),
           box((2,8,1),(14,10,15),legs,top=trim),
           box((4,10,3),(12,11,11),"sail_pearl"),
           box((5,11,4),(11,14,7),"whey_rind",top="roused_curd"),
           box((5,11,7),(8,14,10),"whey_rind",top="roused_curd")]
    if echo:
        parts.append(box((8,11,7),(11,14,10),"whey_rind",top="roused_curd"))
        parts.append(box((1.8,0,0),(1.8,16,16),"falling_cup",full=("east","west"),
                         skip=("north","south","up","down"),glow=12))
    else:
        parts.extend([box((4,10,12),(7,11,14),"sounder_tile"),box((5,11,13),(7,12,14),"deep_sky_glass")])
    model(name,parts,legs)
    save(A/f"blockstates/{name}.json",dict(variants={"":dict(model=B+name)}))

def projection():
    # Turn the keepsake over one moment at a time. A silhouette waits in the frame before breakfast.
    variants={}
    for stage in range(3):
        key=f"breakfast_projection_{stage}"
        base=[box((1,0,1),(15,2,15),"rift_basalt",top="gilded_sail_pearl"),
              box((2,2,2),(14,3,14),"sounder_tile",top="signal_opal"),
              box((6,3,6),(10,5,10),"memory_glass",glow=9),
              box((3,5,3),(13,6,13),"deep_sky_glass",top="sail_pearl",glow=11)]
        if stage<2:
            for x,z in ((4,4),(10,4),(4,10)):
                base.append(box((x,6,z),(x+2,7,z+2),"starlit_canvas",glow=9))
            base.append(box((6,6,6),(10,8,10),"whey_rind",top="roused_curd",glow=10))
            y=6 if stage==0 else 3
            x=10 if stage==0 else 13
            base.append(box((x,y,10),(x+2,y+2,12),"sounder_tile",top="signal_opal",glow=10))
            if stage:base.append(box((10,6,10),(12,6.5,12),"draco_scales",glow=10))
        else:
            base.extend([box((6,6,6),(10,10,10),"sounder_tile",glow=7),
                         box((5,10,5),(11,15,11),"opal_mask",full=FACETS,glow=11)])
        variants[f"age={stage}"]={"model":B+key}
        model(key,base,"sounder_tile")
    save(A/"blockstates/breakfast_projection.json",dict(variants=variants))
    item("breakfast_projection","breakfast_projection_0")
    loot("breakfast_projection")


def resources():
    metal()
    signs()
    curds()
    for name in FINISH+FIXED:
        save(A/f"models/block/{name}.json",dict(parent=M+"block/cube_all",textures=dict(all=B+name)))
        save(A/f"blockstates/{name}.json",dict(variants={"":dict(model=B+name)}))
        if name in FINISH:
            item(name,name)
            loot(name)
    im,d=tile(O,5)
    frame(d,O,0,4)
    for x in (2,9):
        d.ellipse((x,5,x+4,11),O[0])
        d.line((x+1,7,x+2,6),O[7])
    d.line((7,13,8,13),O[2])
    store("opal_mask",im)
    table(True)
    table(False)
    projection()


if __name__=="__main__":resources()
