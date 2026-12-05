"""Sunline aluminum architecture. Original voxel models and tiles by OpenAI Codex (GPT-6).

North faces the street. Wall glass meets at z=8 and roof glass at y=14.5.
The stripe, fascia and quadrant share a full-block back and the same trim heights.
"""
from PIL import Image, ImageDraw
from builders_yard import Piece, page, oriented
from home_art import box as b, panel
from yard_surfaces import flat, rgb, tint

PREFIX='sunline_'
FEATURE='machines'
COUNT=44
STONE={
    'skin':('Satin Aluminum Skin','b1bfc5','steel','@aluminum_plate smooth_stone',False),
    'milk':('Porcelain White Aluminum','e4ddc6','steel','$skin white_dye $skin $skin $skin',False),
    'lagoon':('Lagoon Aluminum','237979','steel','$skin cyan_dye $skin $skin $skin',False),
    'graphite':('Graphite Ribbed Aluminum','3f505d','rib','$skin black_dye $skin $skin $skin',False),
}
CUSTOM={'steel','rib'}
tones='15232d 304552 55717d 92b0ba d7e6de fdf3d7 0d4a50 1b8581 63c1ac b94720 f78832 ffcc63 fff3af 784326 b97e47 7d3040 af4950'.split()
K,D,S,A,H,P,G,T,M,R,O,Y,L,W,B,F,V=[PREFIX+str(i) for i in range(len(tones))]
SL,WH,TE,GR=[PREFIX+k for k in STONE]
DIR=('north','east','south','west')


def surface(k,col,style):
    c=rgb(col)
    im=Image.new('RGB',(32,32),c)
    d=ImageDraw.Draw(im)
    for x in range(32):
        dv=(-26,7,4,-3)[x%4] if style=='rib' else (1,0,-1,-1,0,1,2,2)[x//4]
        d.line((x,0,x,31),tint(c,dv))
    if k=='skin':
        for y in (4,6,9,22,23,26):
            d.line((2,y,29,y),tint(c,6 if y%2 else -5))
    d.line((0,31,0,0,31,0),tint(c,18))
    d.line((31,0,31,31,0,31),tint(c,-31))
    if k in ('skin','graphite'):
        for x in (2,28):
            for y in (2,28):
                d.line((x,y+1,x+1,y+1),tint(c,-44))
                d.line((x,y,x+1,y),tint(c,27))
    return im


NUM=['75557','26227','71747','71717','55711','74717','74757','71111','75757','75717']
def tile(n):
    im=Image.new('RGB',(32,32),'#143238')
    d=ImageDraw.Draw(im)
    d.rectangle((1,1,30,30),outline='#4b8475')
    for i,ch in enumerate(f'{n:02}'):
        for j,row in enumerate(NUM[int(ch)]):
            for k in range(3):
                if int(row)&(4>>k):
                    x,y=5+i*13+k*3,8+j*3
                    d.rectangle((x,y,x+2,y+2),'#ffe79d')
    d.line((4,25,27,25),'#de8945')
    return im


def textures():
    out={PREFIX+str(i):flat(t) for i,t in enumerate(tones)}
    for i in range(1,13):out[PREFIX+'bay'+str(i)]=tile(i)
    im=Image.new('RGB',(32,32),'#13333c')
    d=ImageDraw.Draw(im)
    d.ellipse((1,1,30,30),fill='#d3974b')
    d.ellipse((2,2,29,29),fill='#18323d')
    for a in range(0,360,30):
        import math
        dx,dy=math.cos(math.radians(a)),math.sin(math.radians(a))
        d.line((16+dx*10,16+dy*10,16+dx*12,16+dy*12),'#ffe4a0',2 if not a%90 else 1)
    d.line((10,12,16,16,22,8),'#fff8d6',2)
    d.rectangle((15,15,16,16),fill='#ff8031')
    out[PREFIX+'dial']=im
    return out


# Model the reflections as sparse bright flecks. No transparent full cubes or special renderer.
def shine(z=8):
    return [b(x,y,z-.14,x+w,y+.62,z+.14,t) for x,y,w,t in
            [(3,10,2,S),(4.7,10.62,1.6,A),(6,11.24,.8,H),(4,8.75,1,A),(11,4,1.5,S),(12.4,4.62,.7,A)]]


def pane(rib):
    if not rib:return shine()
    return [b(x,0,7.74,x+.44,16,8.26,A if i%2 else S) for i,x in enumerate((2,4,6,8,10,12,14))]+[
        b(0,7.65,7.55,16,8.35,8.45,D)]


def frame(d):
    # The vertical bars meet, but do not intersect, the thinner horizontal seal.
    if d in ('clockwise','counterclockwise'):
        x=0 if d=='clockwise' else 14.5
        return [b(x,0,6,x+1.5,16,10,SL),b(x+.4,0,5.92,x+1,16,6,D)]
    y=0 if d=='down' else 14.5
    return [b(0,y,6.16,16,y+1.5,9.84,A),b(0,y+.22,6.06,16,y+.6,9.94,D)]


def roof(wire):
    parts=[b(x,14.3,z,x+1.48,14.7,z+.55,t) for x,z,t in ((4,6,S),(5.4,5.45,A),(6.8,4.9,H),(11,11,A))]
    if wire:
        for p in (3.7,7.7,11.7):
            parts.extend([b(p,14,0,p+.55,14.5,16,S),b(0,14.51,p,16,15,p+.55,D)])
    return parts


def lip(d):
    if d in ('north','south'):
        z=0 if d=='north' else 14.5
        return [b(0,13.1,z,16,15.92,z+1.5,SL),b(0,15.92,z+.55,16,16,z+1,D)]
    x=0 if d=='west' else 14.5
    return [b(x,13,0,x+1.5,16,16,A)]


def vent(opened):
    v=[b(0,13,6,16,16,10,GR),b(0,14,5.8,16,15.7,6,A)]
    if opened:
        return v+[b(0,12,6,16,13,10,T),b(6,12,5.8,10,12.7,6,Y)]
    return v+shine()+[b(0,0,6.5,16,2,9.5,T),b(6,1,6,10,1.65,6.5,Y),
        b(0,2,7,1,13,9,S),b(15,2,7,16,13,9,S),b(0,6,7.2,16,6.8,8.8,D)]


def door(top,left):
    v=[b(x,0,13,x+1.5,16,16,SL) for x in (0,14.5)]
    x=12 if left else 3
    if top:return v+shine(14.5)+[b(1.5,14,13,14.5,16,16,SL),b(1.5,0,13.8,14.5,.6,15.2,G)]
    return v+[b(1.5,0,13.2,14.5,9,15.8,TE),b(1.5,9,13,14.5,10,16,A),
        b(1.5,1,13,14.5,3,16,D),b(1.5,5,13.05,14.5,5.5,15.95,Y),
        b(x,8,12,x+1,15,13,Y),b(x,8,15,x+1,15,16,Y)]


def door_item():
    parts=[]
    for top in (False,True):
        for e in door(top,True):
            for k in ('from','to'):
                x,y,z=e[k]
                e[k]=[4+x/2,8*int(top)+y/2,z-6]
            parts.append(e)
    return parts

EDGES=('clockwise','counterclockwise','up','down')
CURVE=((0,6,0),(6,10,1),(10,13,3),(13,15,6),(15,16,10))


def trim(roofed,corner):
    # Put each finish on an entire horizontal course so adjoining curved pieces wrap both faces.
    layers=([(10,11,D),(11,12,L),(12,14,T),(14,14.6,Y),(14.6,16,A)] if roofed else
            [(0,4,WH),(4,5,G),(5,6,Y),(6,10,T),(10,11,M),(11,12,G),(12,16,WH)])
    return [b(x,y,z,X,Y,16,t,glow=12 if t==L else 0)
            for x,X,z in (CURVE if corner else [(0,16,0)]) for y,Y,t in layers]


def upright():
    return [b(4,0,4,12,16,12,GR)]+[b(x,0,z,x+2,16,z+2,SL)
        for x in (3,11) for z in (3,11)]+[b(6,0,3.8,10,16,4,T),b(7,0,3.6,9,16,3.8,M)]


def truss():
    # A Warren web. Opposite faces have a narrow highlight along the extrusions.
    v=[b(0,y,5,16,y+1.6,11,SL) for y in (0,14.4)]
    for i in range(8):
        x=i
        y=1.6+i*1.6
        v.extend([b(x,y,7,x+1.3,y+1.6,9,S),b(14.7-x,y,7,16-x,y+1.6,9,S)])
    return v+[b(7,12.9,6.7,9,15.5,9.3,D),b(7.5,13.4,6.5,8.5,14.4,6.7,Y)]


def brace():
    v=[b(0,14,5,16,16,11,SL),b(0,0,5,2,14,11,GR)]
    for i in range(7):
        v.append(b(2+2*i,2*i,6,min(16,4.6+2*i),2*i+2,10,T))
    return v+[b(2,0,5.5,4,3,10.5,A),b(2.5,1,5.3,3.5,2,5.5,Y)]


def tie():
    return [b(0,6,6,16,10,10,GR),b(0,5,5,16,6,11,SL),b(0,10,5,16,11,11,SL),
            b(0,8,5.8,16,9,6,M)]


def louver():
    return [b(0,0,14,16,16,16,K)]+[
        b(0,y,10,16,y+1.4,15,A,turn=('x',22.5,(8,y+.7,12.5))) for y in (2,5,8,11,14)]+[
        b(x,0,9,x+1,16,14,GR) for x in (0,15)]


def fin():
    return [b(6,0,14,10,16,16,D),b(7,0,1,9,16,14,SL),b(6.8,0,0,9.2,16,1,T)]


def shade():
    v=[b(x,10,1,x+.8,15,16,D) for x in (2,13.2)]
    for z in (2,6,10,14):
        v.append(b(0,12,z-1,16,12.75,z+1.4,SL,turn=('x',-22.5,(8,12,z))))
    return v+[b(0,11,0,16,13,1,T)]


def sill():
    return [b(0,0,4,16,2,16,GR),b(0,2,1,16,4,16,SL),b(0,2,.9,16,3,1,G)]


def strip():
    return [b(0,12,5,16,14,11,GR),b(0,11,5.6,16,12,10.4,L,glow=15),
            b(0,14,7,16,16,9,S),b(0,12,4.95,16,12.6,5,M)]


def sconce():
    return [b(6,1,14,10,15,16,D),b(5,3,9,11,13,14,L,glow=14),
            b(4.7,1.5,8.7,11.3,3,14.5,T),b(4.7,13,8.7,11.3,14.5,14.5,T),
            b(7.5,3,8.9,8.5,13,9,A)]+[b(4.8,y,8.75,11.2,y+.45,14,D) for y in (4,12)]


def tower():
    return [b(3,0,3,13,2,13,GR),b(4,2,4,12,14,12,O,glow=14),b(3,14,3,13,16,13,SL),
            b(5,2,3.92,7,14,4,L,glow=15)]+[
        b(x,2,z,x+1,14,z+1,D) for x in (3.6,11.4) for z in (3.6,11.4)]+[
        b(3.75,y,3.75,12.25,y+.5,12.25,S) for y in (5,8,11)]


def wings():
    # Stepped wings around a backlit rising sun. Negative space shows the builder's wall.
    v=[b(6,3,11,10,12,15,Y,glow=12),b(5,5,11.1,11,10,14.9,O,glow=12),
       b(7,5,10.7,9,10,11,L,glow=15),b(7,5,15,9,10,16,D)]
    for x,X,y in ((0,6,11),(1,5,9),(2,5,7),(3,6,5)):
        for a,c in ((x,X),(16-X,16-x)):v.append(b(a,y,11.3,c,y+1.3,13.3,P,glow=10))
    return v


def number(n=1):
    return [b(0,0,12,16,16,16,GR),b(.6,.6,11.4,15.4,15.4,12,A),
            b(1,1,11,15,15,11.4,panel(G,'north',PREFIX+'bay'+str(n)),glow=12)]


def clock():
    return [b(1,1,12,15,15,16,TE),b(.5,2,11,15.5,14,14,T),b(2,.5,11.1,14,15.5,13.9,T),
            b(1.5,1.5,10.8,14.5,14.5,12,panel(G,'north',PREFIX+'dial'),glow=9)]


def chair():
    return [b(2,5,2,14,6,14,D),b(2,6,2,14,8,13,V),b(2,6,13,14,14,15,F),
            b(2,14,13,14,15,15,V),b(3,10,12.8,13,11,13,B)]+[
        b(x,0,z,x+1,5,z+1,A) for x in (3,12) for z in (3,12)]


def cabinet():
    v=[b(0,0,2,16,15,16,GR),b(0,15,0,16,16,16,WH)]
    for y in (1,5.5,10):
        v.extend([b(.5,y,1,15.5,y+4.1,2,TE),b(6,y+1,.9,10,y+3,1,P),
                  b(5,y+3,.5,11,y+3.45,1,A)])
    return v


def counter():
    return [b(0,0,3,16,2,15,GR),b(0,2,2,16,14,15,TE),b(0,14,0,16,16,16,WH),
            b(0,10,1.7,16,11,2,Y),b(0,8.6,1.7,16,9.2,2,M)]


def directory():
    v=[b(1,0,4,15,1,12,GR),b(2,1,7,14,15,10,T),b(2,15,6.8,14,16,10.2,Y)]
    for i,w in enumerate((6,4,7,5)):
        y=12-3*i
        v.extend([b(2.5,y,6.5,13.5,y+2.6,7,K),b(11.5,y+.7,6.3,12.7,y+1.9,6.5,O),
                  b(4,y+1,6.3,4+w,y+1.6,6.5,P)])
    return v


def tube():
    return [b(5,0,14,11,16,16,GR),b(6,0,12,10,16,14,A),
            b(6.7,0,11,9.3,16,12,L,glow=14),b(7.6,0,10.93,8.4,16,11,P,glow=14)]


def planter():
    v=[b(2,0,2,14,1,14,D),b(1,1,1,15,6,15,TE),b(.5,6,.5,15.5,7,15.5,A),
       b(1.6,7,1.6,14.4,7.25,14.4,W)]
    for x,z,y,t in [(5,5,13,G),(10,6,15,T),(5,10,14,T),(10,11,12,G)]:
        v.extend([b(x-.5,7,z-.5,x+.5,y,z+.5,G),b(x-2,y-3,z-2,x+2,y,z+2,t),
                  b(x-1.4,y,z-1,x+1.4,y+.9,z+1,M)])
    for x,y,z in [(4,12,4),(11,14,4),(6,13,11),(10,11,9)]:
        v.extend([b(x-1,y-1,z-1,x+1,y+1,z+1,V),b(x-.5,y+1,z-.5,x+.5,y+1.5,z+.5,Y)])
    return v


def lane(on):
    v=[b(0,1,12,16,15,16,GR),b(.7,1.7,11.5,15.3,14.3,12,A),b(1,2,11,15,14,11.5,K)]
    if not on:return v+[b(3,7,10.75,13,9,11,V,glow=6)]
    v.append(b(7,5,10.75,9,12,11,M,glow=15))
    for i in range(4):
        for x in (6-i,9+i):v.append(b(x,5+i,10.75,x+1,7+i,11,M,glow=15))
    return v


# Return glass joins a wall to the west and one to the south when facing north.
BEND=((0,0,7,4,16,9),(4,0,8,6,16,10),(6,0,10,8,16,12),(7,0,12,9,16,16))
def corner():
    v=[]
    for x,_,z,X,_,Z in BEND:
        v.extend([b(x,0,z,X,1,Z,A),b(x,15,z,X,16,Z,A)])
    return v+[b(0,1,7,1,15,9,SL),b(7,1,15,9,15,16,SL),b(5.6,1,9.6,6.4,15,10.4,S),
              b(2,10,7.9,3.6,10.6,8.1,A),b(7.9,5,12,8.1,5.6,13.8,A)]


def pieces():
    def piece(k,title,recipe,fn,count=4,kind='prop',light=0,boxes=()):
        return Piece(k,title,recipe,kind,fn,'metal',count,boxes,light)
    yield piece('tube','Vertical Marquee Light','$strip glass',tube,1,light=14)
    yield piece('planter','Enameled Flower Box','$lagoon azalea poppy',planter,2)
    yield piece('lane','Lane Signal','$graphite redstone_torch green_dye',lambda:lane(False),1,'beacon')
    yield piece('bend','Corner Picture Window','$view $skin',corner,2,boxes=BEND)
    for k,t,extra in [('view','Picture Window',''),('reed','Reeded Window',' iron_bars')]:
        yield piece(k,'Sunline '+t,'$skin glass_pane glass_pane'+extra,
                    lambda k=k:pane(k=='reed')+sum((frame(d) for d in EDGES),[]),kind='window',boxes=((0,0,6,16,16,10),))
    for k,t,extra in [('roof','Skylight',''),('wire','Wired Skylight',' iron_bars')]:
        yield piece(k,'Sunline '+t,'$skin glass glass'+extra,
                    lambda k=k:roof(k=='wire')+sum((lip(d) for d in DIR),[]),kind='skylight')
    yield piece('vent','Sliding Transom','$view redstone iron_nugget',lambda:vent(False),1,'transom',boxes=((0,0,6,16,16,10),))
    yield piece('door','Sunline Glass Door','$lagoon $view iron_nugget',door_item,1,'swing')
    for k,t,cap,bend,recipe in [
        ('stripe','Speed Stripe',False,False,'$milk $lagoon gold_nugget'),
        ('arc','Rounded Speed Stripe',False,True,'$stripe clay_ball'),
        ('porch','Lit Entrance Canopy',True,False,'$lagoon $skin glowstone_dust'),
        ('tip','Rounded Canopy End',True,True,'$porch clay_ball')]:
        y=10 if cap else 0
        yield piece(k,t,recipe,lambda a=cap,b=bend:trim(a,b),1 if bend else 4,light=13 if cap else 0,
                    boxes=tuple((x,y,z,X,16,16) for x,X,z in CURVE) if bend else ())
    for k,t,recipe,fn in [
        ('pier','Fluted Aluminum Pier','$graphite $skin',upright),
        ('truss','Aluminum Roof Truss','@aluminum_magnesium_plate iron_bars',truss),
        ('brace','Aluminum Knee Brace','$truss $lagoon',brace),
        ('tie','Aluminum Tie Beam','@aluminum_plate iron_bars iron_nugget',tie),
        ('louver','Aluminum Return Grille','$graphite iron_bars',louver),
        ('fin','Vertical Sun Fin','$lagoon $skin iron_nugget',fin),
        ('shade','Louvered Sunshade','$fin iron_bars',shade),
        ('sill','Aluminum Drip Sill','$skin smooth_stone_slab',sill)]:
        yield piece(k,t,recipe,fn,2 if k in ('shade','brace') else 4)
    yield piece('strip','Recessed Light Strip','$graphite glowstone_dust',strip,4,light=15)
    yield piece('lamp','Sunline Wall Sconce','$lagoon glowstone_dust glass',sconce,3,light=14)
    yield piece('tower','Amber Tower Lens','$skin orange_stained_glass glowstone_dust',tower,2,light=15)
    yield piece('wings','Winged Sunrise Emblem','$milk gold_ingot glowstone_dust',wings,1,light=10)
    yield piece('number','Illuminated Bay Selector','$graphite comparator glowstone_dust',number,1,'bay',10)
    yield piece('clock','Sunline Shift Clock','$lagoon clock glowstone_dust',clock,1,'clock',8)
    yield piece('chair','Oxblood Waiting Chair','$skin red_wool',chair,2,'chair')
    yield piece('cabinet','Dispatch File Drawers','$lagoon barrel paper',cabinet,1,'coffer')
    yield piece('counter','Dispatch Counter','$lagoon $milk_slab',counter,2)
    yield piece('board','Dispatch Timetable','$lagoon paper black_dye',directory,1)


def states(p,loc,save):
    v={}
    if p.kind=='window':
        m=[]
        for side,parts in [('',pane(p.key=='reed'))]+[(d,frame(d)) for d in EDGES]:
            ref=save('_'+(side or 'glass'),parts)
            for i,d in enumerate(DIR):
                cond={'facing':d}
                if side:cond[side]='false'
                m.append(dict(when=cond,apply=dict(model=ref,y=i*90)))
        return dict(multipart=m)
    if p.kind=='skylight':
        m=[dict(apply=dict(model=save('_glass',roof(p.key=='wire'))))]
        for d in DIR:m.append(dict(when={d:'false'},apply=dict(model=save('_'+d,lip(d)))))
        return dict(multipart=m)
    if p.kind=='swing':
        for upper,half in enumerate(('lower','upper')):
            for left,hinge in ((True,'left'),(False,'right')):
                ref=save('_'+half+'_'+hinge,door(upper,left))
                for i,d in enumerate(DIR):
                    for opened,delta in (('false',0),('true',1 if left else -1)):
                        v[f'facing={d},half={half},hinge={hinge},open={opened}']=dict(model=ref,y=((i+delta)%4)*90)
    elif p.kind=='transom':
        oriented(v,loc,',open=false')
        oriented(v,save('_raised',vent(True)),',open=true')
    elif p.kind=='beacon':
        oriented(v,loc,',lit=false')
        oriented(v,save('_lit',lane(True)),',lit=true')
    elif p.kind=='bay':
        for i in range(1,13):oriented(v,loc if i==1 else save('_'+str(i),number(i)),',bay='+str(i))
    else:return None
    return dict(variants=v)


def chapter():
    import sys
    def pg(title,icon,keys,*lines):
        return page(sys.modules[__name__],title,icon,lines,keys)
    return dict(title='Sunline Works',icon='jugcraft:sunline_wings',pages=[
        pg('Build a daylight hall','skin','skin milk lagoon graphite pier truss tie brace',
           'Craft four skins from one aluminum plate and smooth stone. Dye four together for matching finishes. Cut each into stairs and slabs. Use a magnesium alloy plate and bars for roof trusses.',
           'Start with piers six blocks apart. Face the front to run a truss left to right. Turn around to reverse a knee brace. Use tie beams across the other axis.'),
        pg('Let in light','view','view bend reed roof wire vent door louver sill',
           'Stack picture windows into a large clear opening. Matching edges disappear even if you work from opposite sides. Switch to reeded glass for a divider. Roof lights join in both directions and sit flush with the roof above.',
           'Try an empty hand or a redstone signal on the sliding transom. Its glass pulls up under the header. Pair glass doors like ordinary doors. The return grille is fixed.'),
        pg('Round the street corner','tip','stripe arc porch tip shade fin lamp strip tube tower wings',
           'Stand outside facing the front. Run the speed stripe to the left corner. Place a rounded stripe facing you there. For a right corner, place from the right side. Corner picture windows turn the same way. Repeat with canopy ends over the entrance.',
           'Shade upper windows with fins or louvers. Use strip lights inside, sconces beside the door and a stack of amber lenses at the highest point.'),
        pg('Number the bays','number','number lane clock counter chair cabinet board planter',
           'Use an empty hand to advance the lit number from 01 through 12. Crouch to go backwards. A comparator reads the displayed number, even after you leave. Power a lane signal to change its stop bar to a bright arrow.',
           'Use the clock to read the actual shift time. Its painted hands stay fixed. Sit on a waiting chair and store shipments in file drawers. The timetable and counter are decorations.')])
