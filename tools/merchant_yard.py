"""Trade signs and shop fittings. North faces the customer. All dimensions are sixteenths."""
from functools import partial
from blush_art import bar as b, disk

# Raised enamel in small runs. Each sign hangs from a bracket fixed to the wall behind.
CRESTS={
    "bread":("red",["..........","...gggg...",".ggwggwgg.","ggwwgwwggg","ggwggwgggg",".gggggggg.",".........."]),
    "sail":("blue",["....g.....","...wg.w...","..wwg.ww..",".wwwg.www.","....g.....","gggggggggg",".gggggggg."]),
    "thread":("violet",["..gggggg..","...wwww...","...pppp...","...wwww...","...pppp...","...wwww.g.","..gggggggg"]),
    "clock":("pine",["..gggggg..",".gwwdwwwg.",".gwwdwwwg.",".gwwdddwg.",".gwwwwwwg.",".gwwwwwwg.","..gggggg.."]),
    "exchange":("ink",["......g...","gggggggg..","......g...","..........","...w......","..wwwwwwww","...w......"]),
}


def crest(key):
    cloth,rows=CRESTS[key]
    parts=[b(8,11.5,15.4,3,4.4,1.2,"walnut"),b(8,14.3,10.8,1.16,1.08,8.97,"oak"),
           b(8,14,7.5,14.8,1.25,1.27,"walnut"),b(8,1,7.5,14,11,.97,"gold"),
           b(8,1.53,7.5,13,10,1.07,cloth)]
    for s in (-1,1):
        parts += [b(8+5*s,11.99,7.5,.43,2.06,.43,"gold"),b(8+6.91*s,13.86,7.5,1,1.53,1.46,"gold"),
                  b(8+5.81*s,2.23,6.95,.42,.42,.14,"linen"),b(8+5.81*s,10.26,6.95,.42,.42,.14,"linen")]
    for y,row in enumerate(rows):
        i=0
        while i<len(row):
            j=i+1
            while j<len(row) and row[j]==row[i]:j+=1
            if row[i]!=".":
                mat={"g":"grain","w":"linen","p":"lilac","d":"ink"}[row[i]]
                parts.append(b(3+(i+j)/2,9-y,7.5,j-i,1,1.29,mat))
            i=j
    return parts


def case(tone):
    # Flat top and flush sides let neighboring units share a continuous work surface.
    parts=[b(8,0,8,15,1,14,"walnut"),b(8,1,8,15.8,13,15,"oak"),
           b(8,14,8,16,2,16,"walnut"),b(8,13.57,.41,15.68,.33,.31,"gold")]
    for s in (-1,1):
        x=8+s*3.47
        parts += [b(x,2.21,.45,6.28,10.52,.23,"walnut"),b(x,2.82,.26,5.38,9.38,.18,tone),
                  b(x,10.12,.12,1.63,.46,.22,"gold"),b(x,5,.12,.92,.92,.21,"gold")]
        for y in (3,8,11.5):
            parts += [b(x,y,15.55,6.19,1.42 if y>10 else 3.19,.21,"walnut"),
                      b(x,y+.65,15.73,1.68,.34,.21,"gold")]
    return parts


def tray(w=13,d=10,tone="oak"):
    return [b(8,0,8,w-.58,.5,d-.58,"walnut"),b(8,.5,8,w,.6,d,tone)]


def buns():
    parts=tray(14,12)+[b(8,1.1,8,13.3,.14,11.4,"linen")]
    for i,x in enumerate((3.86,8,12.14)):
        for j,z in enumerate((5.6,10.4)):
            y=2.62+.19*((i+j)%2)
            parts += [b(x,1.24,z,3.59,y-1.24,3.7,"copper"),b(x,y,z,3.21,.68,3.34,"grain"),
                      b(x-.89,y+.68,z,.42,.19,2.42,"linen"),b(x+.86,y+.68,z,.42,.19,2.42,"linen"),
                      b(x,y+.68,z+.97,1.57,.17,.42,"linen"),b(x+.27,y+.68,z-.96,1.23,.17,.42,"linen"),
                      b(x,y+.68,z-.35,.47,.17,1.2,"linen")]
    return parts


def cake():
    parts=[*disk(8,0,8,4.1,.67,"linen"),*disk(8,.67,8,1.33,2.43,"red"),*disk(8,3.1,8,6.3,.69,"linen")]
    for y,h,mat in ((3.79,1.6,"grain"),(5.39,.51,"red"),(5.9,.48,"linen"),(6.38,1.56,"grain"),(7.94,.67,"linen")):
        parts+=disk(8,y,8,5.3,h,mat)
    for x,z in ((4.63,6),(8,4.54),(11.37,6),(4.63,10),(8,11.46),(11.37,10)):
        parts += [b(x,8.61,z,1.93,.61,1.93,"linen"),b(x,9.22,z,1.24,1.18,1.23,"red"),
                  b(x+.37,10.4,z,.76,.24,.67,"leaf")]
    return parts


def flour():
    parts=[*disk(8,0,8,5.9,.84,"clay"),*disk(8,.84,8,6,6.45,"page"),*disk(8,7.29,8,5.7,.48,"red"),
           *disk(8,7.77,8,6.12,1.33,"page"),*disk(8,9.10,8,5.68,.49,"linen"),*disk(8,9.59,8,3.46,.58,"linen"),
           b(8,2.24,1.97,4.21,3.84,.21,"red"),b(8,2.74,1.81,.36,2.76,.15,"grain"),
           b(11.34,9.43,9,1.46,5.33,.87,"oak"),b(11.34,14.38,9,1.62,.54,1.04,"walnut")]
    for i in range(3):
        for s in (-1,1):parts.append(b(8+s*.52,3.02+i*.74,1.8,.74,.53,.18,"grain"))
    return parts


def clipper():
    parts=tray(12,6,"blue")+[b(8,1.1,8,8.61,.68,2.2,"gold"),b(8,1.78,8,12,1.36,3.37,"walnut"),
        b(8,3.14,8,14,.76,3.61,"blue"),b(8,3.9,8,14,.28,3.74,"gold"),b(3,4.18,8,3.41,1.47,3.12,"oak")]
    for i in range(5):parts.append(b(3.1+i*2.4,2.29,6.26,.61,.54,.17,"gold"))
    for x,h in ((5,7),(10,9.41)):
        parts += [b(x,4.18,8,.31,h+1.65,.33,"walnut"),b(x-1,4.18+h,8,2,.91,.29,"red")]
        for i in range(3):
            y=5.98+i*(h-2)/3
            parts += [b(x,y,7.69,4.24-.49*i,(h-2)/3-.34,.42,"linen"),
                      b(x,y-.13,7.78,4.66-.49*i,.18,.53,"oak")]
    return parts


def line():
    parts=[]
    for y,r in ((0,5.43),(1.21,5.69),(2.42,5.18),(3.63,4.95)):
        for s in (-1,1):
            for a,d,offset in ((r*1.06,1.32,0),(r*.35,1.32,r*.69),(1.32,r*1.16,0)):
                if d>2:parts.append(b(8+s*r,y,8,a,1.24,d,"page"))
                else:
                    for side in ((-1,1) if offset else (1,)):
                        parts.append(b(8+side*offset,y,8+s*(r-(.97 if offset else 0)),a,1.24,d,"page"))
            parts.append(b(8+s*r*.91,y,8+s*r*.69,1.37,1.24,2.35,"page"))
            parts.append(b(8+s*r*.91,y,8-s*r*.69,1.37,1.24,2.35,"page"))
    return parts+[b(7.1,0,1.14,5,.89,1.1,"page"),b(4.57,.12,1.14,.62,1,1.16,"red"),
                  b(7.1,.12,3,1.33,5.16,1.86,"pine"),b(7.1,.12,13,1.33,5.16,1.86,"pine")]


def buoy():
    parts=disk(8,0,8,4,.66,"walnut")
    for y,r,h,tone in ((.66,2.87,.87,"ink"),(1.53,4,1.21,"red"),(2.74,4.61,2,"linen"),
                       (4.74,4.61,2,"red"),(6.74,3.8,1.4,"linen"),(8.14,2.9,1.02,"red"),
                       (9.16,1.34,.44,"gold")):
        parts+=disk(8,y,8,r,h,tone)
    for s in (-1,1):parts.append(b(8+s*1.13,9.6,8,.63,2.39,.64,"gold"))
    return parts+[b(8,11.99,8,2.86,.62,.64,"gold")]


def form():
    parts=disk(8,0,8,4.45,.72,"walnut")+disk(8,.72,8,2.1,.68,"gold")
    parts.append(b(8,1.4,8,.94,4,.94,"walnut"))
    for y,w,h,m in ((5.4,8.8,.64,"violet"),(6.04,7.69,1.4,"lilac"),(7.44,6.24,1.31,"lilac"),
                    (8.75,5,.77,"gold"),(9.52,5.65,1.12,"lilac"),(10.64,7.14,1.43,"lilac"),
                    (12.07,8,.91,"violet"),(12.98,2.26,1.8,"page"),(14.78,1.4,.92,"gold")):
        parts.append(b(8,y,8,w,h,w*.63,m))
    for s in (-1,1):
        for i in range(3):parts.append(b(8+s*(.34+.5*i),11.77+i*.45,5.53,.52,.46,.31,"linen"))
    return parts+[b(8,11.22,5.54,.71,.67,.54,"mint")]


def cloth():
    parts=[]
    for i,tone in enumerate(("pine","sky","linen","violet")):
        x=8+(i%2-.5)*1.29
        y=i*1.69
        parts += [b(x,y,8,12.3,1.69,8.7,tone),b(x+5.77,y+.57,8,.86,.32,8.75,"walnut"),
                  b(x-2.8,y+.12,8,1.61,1.71,8.86,"page"),b(x-2.8,y+.59,3.49,.65,.42,.24,"gold")]
    return parts


def spools():
    parts=tray()
    for x,z,h,t in ((5,9.7,6.1,"pine"),(10.3,9.1,7.82,"red"),(7.36,5.1,4.4,"lilac")):
        for y in (1.1,h):parts+=disk(x,y,z,2.16,.45,"page")
        parts+=disk(x,1.55,z,1.88,h-1.55,t)+[b(x,h+.45,z,.81,.04,.81,"soil")]
        for i in range(1,int(h-1)):parts.append(b(x,1.52+i,z-1.9,1.93,.11,.08,"linen" if i==1 else t))
    return parts


def clock():
    parts=tray(13,7)+[b(8,1.1,8,11,8,5.3,"walnut"),b(8,9.1,8,9.7,1.45,5.3,"walnut"),
        b(8,10.55,8,6,1.19,5.3,"walnut"),b(8,5.6,5.03,.32,2.18,.24,"ink"),
        b(7,5.59,5.03,2,.32,.24,"ink"),b(8,5.54,4.9,.62,.62,.21,"red")]
    for z,r,t in ((5.32,4.03,"gold"),(5.18,3.45,"linen")):
        parts += [b(8,5.87-r,z,r*1.2,2*r,.18,t),b(8,5.87-.6*r,z,2*r,1.2*r,.19,t)]
    for dx,dy in ((0,2.78),(0,-2.78),(-2.78,0),(2.78,0)):
        parts.append(b(8+dx,5.71+dy,5.02,.38,.38,.2,"walnut"))
    return parts


def gears():
    parts=tray(14,7)
    for x,y,z,r,t in ((5.43,7,8.36,3.37,"gold"),(11.22,4.45,7.77,2.38,"copper")):
        parts += [b(x,1.1,z+1,1,y,1.1,"walnut"),b(x,y-r,z,r*1.18,r*2,1.08,t),
                  b(x,y-r*.59,z,r*2,r*1.18,1.11,t),b(x,y-r*.53,z-.57,r*1.06,r*1.06,.19,"ink"),
                  b(x,y-.61,z-.75,1.22,1.22,.24,"silver")]
        for a,c in ((1,0),(-1,0),(0,1),(0,-1),(.71,.71),(-.71,.71),(.71,-.71),(-.71,-.71)):
            parts.append(b(x+r*a,y+r*c-.73,z,1.47,1.46,.94,t))
    return parts


def timer():
    parts=[]
    for y in (0,12.19):parts+=disk(8,y,8,4.8,.92,"walnut")+disk(8,y+.92,8,4.61,.29,"gold")
    for s in (-1,1):parts.append(b(8+4*s,1.21,8,.43,11,.43,"gold"))
    # Blue glass edges leave the neck and falling grains visible from both sides.
    for i,r in enumerate((2.9,2.79,2.11,1.49,.89)):
        for s in (-1,1):
            for y in (1.21+i,11.19-i):
                parts.append(b(8+r*s,y,8,.33,1.02,r*1.23,"sky"))
        if i<2:parts+=disk(8,1.21+i,8,2.61-i,.99,"grain")
        if i>=2:parts+=disk(8,11.19-i,8,r-.29,1,"grain")
    return parts+[b(8,3.2,8,.18,4,.18,"grain")]


def bell():
    parts=[]
    for y,r,h,t in ((0,4.8,.7,"walnut"),(.7,4.45,.37,"ink"),(1.07,4.15,.39,"gold"),(1.46,3.62,1.72,"gold"),
                    (3.18,2.94,1,"gold"),(4.18,1.93,.52,"gold"),(4.7,.41,.83,"ink"),(5.53,1.23,.59,"gold")):
        parts+=disk(8,y,8,r,h,t)
    return parts


def light():
    parts=disk(8,0,8,4.1,.86,"ink")+disk(8,.86,8,3,.81,"gold")
    parts += [b(8,1.67,8,2.15,3,2.15,"pine"),b(8,4.67,8,8,.78,8,"ink"),
              b(8,5.45,8,6,6,6,"glow"),b(8,11.45,8,9,.73,9,"ink"),
              b(8,12.18,8,7,1,7,"pine"),b(8,13.18,8,4,1,4,"pine"),b(8,14.18,8,1.16,1.42,1.16,"gold")]
    for s in (-1,1):
        for t in (-1,1):parts.append(b(8+s*3,5.45,8+t*3,.67,6,.67,"ink"))
    return parts


def listings():
    parts=tray(15,8)+[b(8,3.2,8,14.9,11,1,"walnut"),b(8,14.2,8,15.47,.62,2.48,"gold")]
    for s in (-1,1):parts.append(b(8+s*5,1.1,8,.95,2.1,1.2,"oak"))
    for x,y,t,w,h in ((4.4,6,"linen",5.17,6.94),(11.4,8.46,"page",6.05,4.54),(11,4.17,"sky",4.8,3.27)):
        parts += [b(x,y,7.39,w,h,.19,t),b(x,y+h-.58,7.21,.53,.52,.24,"red")]
        for i in range(int(h)-1):
            parts.append(b(x,y+.53+i,7.25,w*(.35 if i%3==0 else .7),.23,.11,"ink"))
    return parts


TRADES={
    "bread":("Bakehouse","bread","red_dye",[
        ("buns","Tray of Glazed Buns",buns,"sweet_berries"),("cake","Berry Window Cake",cake,"cake"),
        ("flour","Flour Crock and Scoop",flour,"wheat")]),
    "sail":("Chandlery","paper","blue_dye",[
        ("clipper","Model Clipper",clipper,"oak_boat"),("line","Coil of Mooring Line",line,"string"),
        ("buoy","Striped Marker Buoy",buoy,"red_wool")]),
    "thread":("Tailor's","shears","purple_dye",[
        ("form","Lilac Dress Form",form,"pink_wool"),("cloth","Stack of Fine Fabrics",cloth,"cyan_wool"),
        ("spools","Thread Sampler",spools,"white_wool")]),
    "clock":("Clockmaker's","clock","green_dye",[
        ("mantel","Walnut Mantel Clock",clock,"gold_ingot"),("gears","Brass Gear Display",gears,"copper_ingot"),
        ("timer","Brass Sandglass",timer,"sand")]),
}
PIECES={}
for key,(shop,sign,dye,models) in TRADES.items():
    PIECES["yard_"+key+"_sign"]=(key,shop+" Trade Sign",partial(crest,key),sign)
    PIECES["yard_"+key+"_counter"]=(key,shop+" Counter",partial(case,CRESTS[key][0]),dye)
    for suffix,title,fn,ingredient in models:PIECES["yard_"+suffix]=(key,title,fn,ingredient)
PIECES.update({
    "yard_exchange_sign":("commons","Two Way Market Sign",partial(crest,"exchange"),"compass"),
    "yard_bell":("commons","Shop Service Bell",bell,"gold_nugget"),
    "yard_light":("commons","Enamel Street Lamp",light,"lantern"),
    "yard_board":("commons","Local Offers Board",listings,"book"),
})


def recipe(ingredient):
    return [" I ","SPS"," P "],{"I":"minecraft:"+ingredient,"S":"minecraft:stick","P":"#minecraft:planks"}


def generate(write,assets,data):
    import civic_studies
    civic_studies.fittings(write,assets,data,PIECES,{"yard_light"},"stick",recipe)
