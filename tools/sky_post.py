"""Ceramic sky post and the little flying letter. Original Jugcraft pixel art.
OpenAI Codex (GPT-6). Generate with tools/mars.py.
"""
from glass_cut import A, save, kit, store, box, stipple, SEA, FIRE, CREAM, HONEY
from lunar_residents import Atlas, bitmap

KEY="saucer_post"
INK=dict(zip("01234567",SEA)) | dict(zip("abcdefgh",FIRE)) | dict(zip("ABCDEFGH",CREAM)) | dict(zip("ijklmnop",HONEY))


def mark(im,x,y,rows):
    from PIL import ImageDraw
    bitmap(ImageDraw.Draw(im),rows.split(),INK,x,y)


def craft():
    a=Atlas(128)
    a.bone("hull")

    def letter(d,face,w,h):
        if h==5:
            bitmap(d,["566665","2HHHH2","1cGGc1","1GccG1","023320"],INK)
    # The stationary cabin is an illuminated envelope behind sea glass.
    a.part((-3,-5,-3),(6,5,6),"indigo",letter)
    a.part((-2,-6,-2),(4,1,4),"gold",level=5)
    a.part((-3,2,-3),(6,2,6),"indigo",level=2)
    a.part((-2,4,-2),(4,1,4),"gold",level=6)
    a.bone("rim","hull")

    def rim(d,face,w,h):
        if face in ("top","bottom"):
            for y in range(h):
                for x in range(w):
                    edge=min(x,w-x-1,y,h-y-1)
                    d.point((x,y),INK[("mlcdd" if face=="top" else "ki122")[min(edge,4)]])
            if w==10:
                bitmap(d,["...nppn...",".mmdeedmm.",".mccccccm."],INK)
        else:
            for x in range(w):
                blink=x in (1,w-2)
                for y in range(h):
                    d.point((x,y),INK[("p7m" if blink else "m1j" if x%3 else "n2k")[y]])
    a.part((-5,-1,-5),(10,3,10),"gold",rim)
    for i in (-7,5):
        a.part((i,-1,-4),(2,3,8),"gold",rim)
        a.part((-4,-1,i),(8,3,2),"gold",rim)
    a.finish("post_saucer")


def generate():
    craft()
    states={}
    for stage in range(3):
        key=KEY+["","_packed","_delivered"][stage]
        im=stipple(FIRE,3,720)
        # Four fired faces, with a slotted brass door set into the front.
        mark(im,0,0,"""mnmmmmnmmmnnmm jklllklkklllkj
            b4ccccdcddcd4b c3deddcdeddd3c c2ddcddeddcd2c
            b1ccdcdcdcdc1b a0bbcbcbcbcb0a 12332333233221""")
        mark(im,0,8,"""mnnnmnmmmmmnmm jkkkkllkklllkk 12222232222221
            234554 112221 011110 345443 123321""")
        lens=["231","dfe","576"][stage]
        for i in range(3):
            mark(im,8,11+i,lens[i]*6)
        for i in range(6):
            mark(im,15,10+i,lens[0 if i in (0,5) else 2])
        store(key,im)
        door=stipple(HONEY,3,723)
        mark(door,0,0,"""nonnmmmmnnnoon k120000000021k j2mnnnmmnnnl2j
            j1lDGGGGGHDk1j j1kGcGGGGcGk1j j1kFGccccGFk1j j0jEFFccFFEj0j i00kjkkkkjk00i""")
        # A large enamel arrow points down the outgoing line even in dim light.
        dial=stipple(SEA,2,724)
        mark(dial,0,0,"""mnnnppnnnnnm n443HHHH344n m32HHHHHH23m
            m2HHHHHHHH2m mHHHHHHHHHHm m221HHHH122m
            m320HHHH023m m220HHHH022m m320HHHH023m
            m2213333122m n4432222344n mnmmmmmmmnmm""")
        base=stipple(HONEY,2,725)
        for y in (0,11):
            mark(base,0,y,"nmmlmlmmlmlmmn")
        for x in (0,13):
            for y in range(1,11):
                mark(base,x,y,"k" if y%3 else "l")
        mark(base,5,4,".nm. mlln .ln. .kj.")
        store("sky_base",base)
        store("sky_letter",door)
        store("sky_bearing",dial)
        parts=[box((1,0,2),(15,2,14),("tin",0,8),("base",0,0)),
               box((1,2,2),(15,10,14),("tin",0,0)),
               box((2,10,2),(14,12,14),("tin",0,8),("dial",0,0))]
        parts[1]["faces"]["north"]=dict(texture="#door",uv=[0,0,14,8])
        # Side lights leave the arrow readable. They grow bright green on delivery.
        for x in (1,14):
            parts.append(box((x,10,5),(x+1,12,11),("tin",8,11),("tin",15,10)))
        save(A/f"models/block/{key}.json",dict(parent="minecraft:block/block",
             textures=dict(base=kit.B+"sky_base",tin=kit.B+key,particle=kit.B+key,door=kit.B+"sky_letter",dial=kit.B+"sky_bearing"),elements=parts))
        for direction,angle in kit.FACING.items():
            states[f"facing={direction},mail={stage}"]=kit.ref(key,angle)
    kit.state(KEY,states)
    kit.item(KEY)
    kit.loot(KEY)
    kit.tags("block",[KEY],"mineable/pickaxe")
    return {
        "block.jugcraft.saucer_post":"Saucer Post",
        "entity.jugcraft.post_saucer":"Letter Saucer",
        "willow.jugcraft.blocked":"Face the delivery direction when placing the post. Put another at the same height within 48 blocks along the arrow. Keep the row directly above clear and loaded.",
        "willow.jugcraft.sky_address":"Public Saucer Post at %1$s, %2$s, %3$s, %4$s blocks along the arrow. Anyone with access there can collect.",
        "willow.jugcraft.launched":"Saucer away. The parcel stays in this post until it lands.",
        "willow.jugcraft.flying":"In flight. Sneak with an empty hand to recall the parcel.",
        "mars.jugcraft.field_history":"My granddad found reed husks in the oldest mortar. Field hands built that pyramid between harvests. The surveyors only came to count the stones.",
        "mars.jugcraft.survey_history":"Every pyramid stair points to a sounding line on our oldest chart. Our crews built tide gauges tall enough to outlast the sea. Ask a grower and everyone with a hoe laid the first stone.",
        "mars.jugcraft.glass_history":"I replaced a window under the pyramid once. The lead was stamped with a moon I have never seen from here. Neither guild puts that on its seal."
    }
