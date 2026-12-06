"""Small domestic wall mirrors and companion lights. Reflections are painted highlights.
The only haunted object remains the original Cursed Mirror.
"""
from functools import partial
from blush_art import bar as b, disk

# Name, recipe accent, frame, edge, enamel, widths of the glass from bottom to top.
# Widths in two-pixel steps also define the shoulders of the corresponding lamp backplate.
SETS={
    "gilt":("Sun King","gold_ingot","gold","grain","red",(2,3,4,4,4,4,4,4,3,2)),
    "lily":("Water Lily","lily_pad","pine","mint","lilac",(1,2,3,4,4,4,4,3,3,2,1)),
    "ribbon":("Rose Ribbon","pink_dye","lilac","linen","red",(2,3,4,4,4,4,4,3,2)),
    "rime":("Glacier Star","packed_ice","blue","sky","linen",(1,2,3,4,5,4,3,2,1)),
    "tide":("Mariner's","prismarine_shard","walnut","copper","mint",(2,3,4,5,5,5,5,4,3,2)),
    "abbey":("Moon Abbey","amethyst_shard","ink","violet","gold",(4,4,4,4,4,4,4,3,3,2,1)),
    "walnut":("Walnut Hall","dark_oak_log","walnut","oak","gold",(5,5,5,5,5,5,5,5,5)),
    "holly":("Holly Bough","sweet_berries","pine","leaf","red",(2,3,4,5,5,5,5,4,3,2)),
}


def enamel(x,y,z,tone,edge):
    return [b(x,y-.61,z,1.38,1.22,.46,edge),b(x,y-.39,z-.26,.94,.79,.25,tone)]


def sprig(x,y,z,s,leaf,flower):
    return [b(x+s*.7,y,z,1.45,.88,.5,leaf),b(x+s*1.8,y+.63,z,1.26,.94,.52,leaf),
            b(x+s*1.6,y+1.5,z,.77,.65,.48,leaf),b(x+s*.37,y+.9,z,1,1.11,.58,leaf),
            b(x,y-.14,z-.43,.89,.93,.56,flower)]


def ornament(key,x,y,z):
    _,_,frame,edge,accent,_=SETS[key]
    parts=enamel(x,y,z,accent,edge)
    for s in (-1,1):
        if key=="gilt":
            for i,h in ((0,1.24),(1,1.89),(2,.82)):
                parts.append(b(x+s*(.55+i*.86),y+.35,z,.64,h,.49,"grain"))
        elif key=="ribbon":
            parts += [b(x+s*1.51,y-.27,z,2,1.36,.54,"lilac"),b(x+s*2.59,y-.67,z,.87,2.37,.57,"lilac"),
                      b(x+s*2,y+.28,z-.31,1.35,.36,.21,"linen"),
                      b(x+s*1.07,y-1.9,z,.8,1.66,.53,"lilac"),
                      b(x+s*1.77,y-2.43,z,.74,.86,.51,"lilac")]
        elif key=="rime":
            parts += [b(x+s*1.26,y-.18,z,1.35,.41,.51,"linen"),b(x+s*.82,y+.57,z,.52,.55,.48,"sky")]
        elif key in ("lily","holly"):parts+=sprig(x+s*.91,y-.41,z,s,edge,accent)
        elif key=="abbey":parts.append(b(x+s*.76,y+.51,z,.57,.91,.42,"gold"))
    if key=="gilt":parts.append(b(x,y+.5,z,.49,2.21,.46,"gold"))
    if key=="rime":parts.append(b(x,y-1.52,z,.4,3.45,.52,"linen"))
    if key=="lily":parts.append(b(x,y+.4,z,.94,1.11,.57,"lilac"))
    if key=="abbey":parts.append(b(x,y+.5,z-.26,.93,.97,.63,"ink"))
    return parts


def mirror(key):
    _,_,frame,edge,accent,widths=SETS[key]
    base=2.0 if key!="walnut" else 3.3
    parts=[]
    # Running beveled rim. Separate back, inner lip and glass planes so the frame reads at grazing angles.
    for i,r in enumerate(widths):
        y=base+i
        parts += [b(8,y,15,2*r+3.5,1,2,frame),b(8,y,13.91,2*r+.85,1,.26,edge),
                  b(8,y,13.7,2*r,1,.23,"blue" if i<len(widths)*.4 else "silver")]
        for s in (-1,1):parts.append(b(8+s*(r+.94),y,13.59,1,1,.83,frame))
        for band,w in ((0,1.24),(2.04,.39)):
            x=8+(i-len(widths)/2)*.75-1.4+band
            if abs(x-8)+w*.5<r:parts.append(b(x,y,13.53,w,1,.16,"sky" if band else "linen"))
    top=base+len(widths)
    for y,r in ((base-1,widths[0]),(top,widths[-1])):
        parts += [b(8,y,14.53,2*r+3.46,1,2.70,frame),b(8,y+.36,13.06,2*r+.86,.32,.28,edge)]
    parts+=ornament(key,8,top+.28,12.94)
    if key=="walnut":
        parts += [b(8,1,12.44,15,.94,6.88,"walnut"),b(8,1.94,13.92,13.3,.47,3.84,"oak"),
                  b(8,13.3,13.92,15,.91,3.84,"walnut"),b(8,14.21,13.92,13,.42,3.84,"oak")]
        for x,tone in ((4,"mint"),(6,"lilac")):
            parts += [b(x,1.94,10.32,1.54,1.7,1.41,tone),b(x,3.64,10.32,.71,.73,.7,"gold")]
    if key=="tide":
        for x,y in ((3,4),(13,4),(2,7),(14,7),(3,10),(13,10),(8,1.5)):
            parts+=enamel(x,y,12.93,"grain","copper")
    if key=="abbey":
        parts += [b(8,1.9,13.29,.39,8.94,.39,"ink"),b(8,9,13.26,6,.4,.41,"violet")]
    if key=="rime":parts.append(b(8,12,13,.41,1.41,.53,"sky"))
    for s in (-1,1):
        if key in ("lily","holly"):
            for y in (3,6,9):parts+=sprig(8+s*(widths[y-2]+.46),y,12.98,s,edge,accent)
        if key in ("gilt","ribbon"):
            parts += [b(8+s*3.02,1,13.16,.52,1.46,.6,edge),b(8+s*3.02,.39,13.16,.81,.81,.69,accent)]
        if key=="rime":
            parts += [b(8+s*5.77,6.35,13,3.05,.41,.47,"sky"),b(8+s*6.42,5.95,13,.51,1.26,.5,"linen")]
    return parts


def lamp(key):
    _,_,frame,edge,accent,widths=SETS[key]
    parts=[b(8,3,15,4,9,2,frame),b(8,4,13.86,2.73,7,.33,edge),b(8,5,10.6,1,.93,7,frame),
           b(8,4.23,11.52,1.03,.81,3.64,frame),b(8,3.49,12.79,1,.82,1.52,frame)]
    parts+=ornament(key,8,12.21,13.63)
    if key in ("gilt","lily","abbey","holly"):
        for s in (-1,1):
            x=8+3*s
            parts += [b(8+1.53*s,5.12,7.56,3.1,.76,1,edge),b(x,5.12,7.56,.9,1.72,.9,edge)]
            parts+=disk(x,6.84,7.56,1.61,.41,frame)+disk(x,7.25,7.56,1.19,.41,edge)
            parts += [b(x,7.66,7.56,1.32,3.52,1.32,"linen"),b(x,11.18,7.56,.24,.38,.24,"ink"),
                      b(x,11.56,7.56,.74,1.19,.74,"glow"),b(x+s*.12,12.75,7.56,.44,.62,.44,"grain")]
            if key in ("holly","lily"):parts+=sprig(x,6.71,6.02,s,edge,accent)
        parts+=enamel(8,5.6,6.95,accent,edge)
    else:
        parts+=disk(8,5.93,7.56,2.32,.64,edge)
        if key=="ribbon":
            for y,r in ((6.57,3.51),(7.57,3.03),(8.57,2.78),(9.57,2.41),(10.57,1.92)):
                parts+=disk(8,y,7.56,r,1,"glow")
            parts+=disk(8,11.57,7.56,2,.43,"lilac")+disk(8,6.57,7.56,3.62,.43,"lilac")
            parts+=ornament(key,8,8.17,3.92)
        elif key=="rime":
            for i,r in enumerate((1.4,2.23,2.7,2.7,2.23,1.4)):
                parts+=disk(8,6.57+i,7.56,r,1,"glow" if i<5 else "sky")
            parts.append(b(8,12.57,7.56,1.24,1.36,1.24,"linen"))
        else:
            parts += [b(8,6.57,7.56,4.24,4.93,4.24,"glow"),b(8,11.5,7.56,5.53,.62,5.53,frame),
                      b(8,12.12,7.56,3.99,.79,3.99,edge),b(8,12.91,7.56,1.11,.92,1.11,frame)]
            for s in (-1,1):
                for t in (-1,1):parts.append(b(8+s*2.12,6.57,7.56+t*2.12,.39,4.93,.39,edge))
            if key=="tide":parts+=disk(8,8.36,7.56,3,.34,"copper")
            else:parts.append(b(8,8.66,7.56,4.52,.3,4.52,"walnut"))
    return parts


PIECES={}
for key,(title,ingredient,*_) in SETS.items():
    PIECES["vanity_"+key+"_mirror"]=(key,title+" Wall Mirror",partial(mirror,key),("glass_pane",ingredient))
    PIECES["vanity_"+key+"_sconce"]=(key,title+" Wall Light",partial(lamp,key),("torch",ingredient))


def recipe(pair):
    middle,accent=pair
    return [" A ","SMS"," P "],{"A":"minecraft:"+accent,"M":"minecraft:"+middle,
                               "S":"minecraft:stick","P":"#minecraft:planks"}


def generate(write,assets,data):
    import civic_studies
    lights={k for k in PIECES if k.endswith("_sconce")}
    civic_studies.fittings(write,assets,data,PIECES,lights,"stick",recipe)
