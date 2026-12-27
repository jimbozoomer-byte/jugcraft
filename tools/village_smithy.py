"""Ashcombe smithy. Hand-cut ashlar, iron fittings and a bank of coals."""
from random import Random
from PIL import Image,ImageDraw
from furniture_paint import ramp,sprite,partition,swatch,PAINT
from room_collection import Room

styles={
 'stone':('plain','25232a 38363a 4e4948 69605b 827770 9b9083'),
 'soot':('plain','15151a 242126 332c2b 423735 544441 66554a'),
 'granite':('plain','2e3036 434347 59565a 746e6a 90857b ac9b88'),
 'iron':('metal','15191e 22282c 333e44 485257 62696a 888989'),
 'scale':('metal','222427 32383a 434c50 566168 727a80 a0a3a2'),
 'pale':('metal','957858 b4a383 d5c497 e9daaf f9edc8 fffbd7'),
 'bark':('wood','2e201a 45301e 614225 805829 a67d3d c59b55')
}
stone=ramp(styles['stone'][1])
iron=ramp(styles['iron'][1])
wood=ramp(PAINT['oak'][1])
def sprites():
    m={}
    def draw(name,rows,p):m[name]=sprite(rows.split(),p)
    draw('grain','''
      111111 144431 132241 132041 143331 111111
    ''',wood)
    draw('wheel','''
      ...23332... .234554432. .343333342. 24322222342 34321312343 34323432343
      24321312342 23222222232 .232222232. .122333221. ...11111...
    ''',ramp(styles['granite'][1]))
    draw('pane','''
      11111111 11555511 15155151 15511551 15511551 15155151 11555511 11111111
    ''',iron[:5]+[(255,225,110)])
    draw('darkpane','''
      11111111 11333311 13133131 13311331 13311331 13133131 11333311 11111111
    ''',iron)
    draw('pool','''
      111111111111 133333443331 134433333331 133333333331 133334333331 133333333331
      133333333431 133333333331 133344333331 133333333331 134333333331 111111111111
    ''',ramp('152940 18487b 2365a5 307dc5 6bbbed b1ecff'))
    draw('scroll','''
      .3432....... 34..32...23. 3.2..3..3.42 3.43.3..342. 32..23..23..
      234432.23... ..123332.... 333333333333 222222222222
    ''',iron)
    draw('badge','''
      3334333334333334 4333333333333343 3300000000000033 4330000000000333 3333000000003334
      3333330000033333 4333330000033433 3333330000033333 3343300000003334 4333000000000333 3333334333333333
    ''',wood)
    draw('sheet','''
      555555555555 543444344455 555555555555 553332233455 554555555455 554533345455
      554543345455 554555555455 553333333455 555555555555
    ''',ramp(PAINT['paper'][1]))
    draw('hoop','''
      ..333333.. .34....32. 34......32 3........2 3........2 3........2 23......21 .23....21. ..222211..
    ''',iron)
    for hot in (False,True):
        im=Image.new('RGB',(24,16));rng=Random(35)
        palette=ramp('5b1d21 933128 c54a21 f16b20 ffaa26 ffea65') if hot else ramp(styles['soot'][1])
        for y in range(0,16,2):
            for x in range(-y%3-3,24,3):
                i=rng.choice((1,2,2,3,4))
                for dx,dy,k in ((0,0,i),(1,0,i+1),(2,0,i-1),(0,1,i-1),(1,1,i),(2,1,rng.choice((0,0,2,5)))):
                    if 0<=x+dx<24:im.putpixel((x+dx,y+dy),palette[k])
        # Broken coal crust over the orange fissures. Keep a few hotter pockets.
        for j in range(27):
            x,y=rng.randrange(23),rng.randrange(15)
            for dx,dy,k in ((0,0,1),(1,0,2),(0,1,0),(1,1,1)):
                im.putpixel((x+dx,y+dy),palette[k])
        m['coals'+str(hot)]=im
    for i,rows in enumerate((
        '112211 143431 132341 132031 143321 111111',
        '211111 134431 143231 142241 123341 112110',
        '111112 144321 132241 132341 143431 111211',
        '111211 134341 143231 143231 123441 211111')):
        draw('ring'+str(i),rows,wood)
    draw('spokes','''
        ...22222... .224444422. .241121142. 24121212142 24112321142 24223432242
        24112321142 24121212142 .241121142. .224444422. ...22222...
    ''',iron)
    draw('chip','''
        2233334423 2343444332 3433332332 4333223342 3332323442 3323323432
        3233323322 2333233221 3223232211 2222122111
    ''',ramp(styles['granite'][1]))
    return m

room=Room('ashcombe',styles,sprites())
b=room.b
light=[dict(lit=True),dict(lit=False)]
def masonry(w,h,seed,hot=False):
    # Stagger the courses across the whole visible bond, including multiblock seams.
    w=max(2,round(w));h=max(2,round(h))
    name=f'bond{w}_{h}_{seed}_{int(hot)}'
    if name in room.paint.motifs:return name
    rng=Random(name);p=stone
    tile=Image.new('RGB',(w,h),(60,55,54))
    height=max(2,round(h/max(1,round(h/5))))
    for y in range(0,h,height):
        x=-(4 if y//height%2 else 0)
        while x<w:
            length=rng.choice((8,9,10));value=rng.choice((2,3,3,3,4))
            n=min(height,h-y)
            if n==1:n=2
            for v in range(n-1):
                for u in range(length-1):
                    if not(0<=x+u<w and y+v<h):continue
                    k=value+(v==0 and u%5!=1)-(u==length-2)
                    if v==1 and u in (1,2):k+=1
                    if v==n-2 and u%4:k-=1
                    if rng.randrange(7)==0:k+=rng.choice((-1,1))
                    if v==0 and (u==0 or u==length-2):k-=2
                    color=p[max(1,min(5,k))]
                    color=tuple(min(255,c+rng.randrange(-3,5)) for c in color)
                    if hot:
                        warmth=(1-(y+v)/h)*.72
                        color=tuple(round(a*(1-warmth)+b*warmth) for a,b in zip(color,(177,64,23)))
                    tile.putpixel((x+u,y+v),color)
            x+=length
    room.paint.motifs[name]=tile
    return name

def wall(x,y,z,w,h,d,hot=False):
    seed=int(x+y+z)%4
    faces={f:masonry(w,h,seed,hot) for f in ('north','south')}
    faces.update({f:masonry(d,h,seed,hot) for f in ('east','west')})
    faces['up']=masonry(w,d,seed)
    b(x,y,z,w,h,d,'stone',faces=faces)
def coal(x,y,z,w,d,lit):
    b(x,y,z,w,.34,d,'soot',faces={'up':'coals'+str(lit)},glow=14 if lit else 0)
    for i,(u,v) in enumerate(((.17,.34),(.37,.7),(.56,.24),(.73,.65),(.85,.39))):
        b(x+u*w-1.14,y+.32,z+v*d-1,2.28,.66,2,'soot',('y',i*24,x+u*w,y,z+v*d),
          faces={'up':'coals'+str(lit)},glow=11 if lit else 0)
def compact(lit):
    wall(0,0,0,32,10,16)
    wall(0,10,6,5,11,10);wall(27,10,6,5,11,10)
    wall(5,10,13,22,11,3,lit)
    wall(0,21,6,32,6,10)
    for side in (-1,1):
        x=16+side*10
        b(x-2.8,19,6.05,5.6,2.3,2.73,'stone',('z',-side*36,x,20,7))
    wall(14.3,19.85,5.9,3.4,4.7,2)
    for x in (0,27):wall(x,10,0,5,1.8,6)
    b(5,10,0,22,1.21,1.1,'scale')
    coal(5,10,1.1,22,11.89,lit)
def chimney(lit):
    wall(6,0,1,20,12.37,15);wall(0,0,16,32,12.37,16)
    for x in (0,26):
        wall(x,12.37,16.34,6,8.63,15.66)
        b(x+1.8,.21,16.16,2.4,20.79,.19,'cedar')
        for y in (1.1,19.3):b(x+2.54,y,16,.91,.91,.17,'bronze')
    wall(6,12.37,28,20,8.63,4,lit)
    for x in (6,24.88):b(x,12.37,1,1.12,1,15,'stone')
    b(7.12,12.37,1,17.76,1,1,'stone')
    coal(7.12,12.37,2,17.76,25.98,lit)
    wall(0,21,16,32,9,16);wall(5,30,16,22,5,16)
    wall(8,35,16,16,27,16);wall(7,62,16,18,2,16)
    b(8,63.94,17,16,.06,14,'soot')
def chimney_parts(es,choice):
    parts=partition(es,2,4,2)
    assert not any(parts[2:8])
    return [(dict(part=i),v) for i,v in enumerate(parts[:2]+parts[8:])]
def pin(x,y,z):b(x-.32,y-.32,z-.21,.64,.64,.22,'scale')
def legs(w,h):
    for x in (2,w-4):
        for z in (2,12):
            b(x,0,z,2,h,2,'cedar',('z',8 if x>w/2 else -8,x+1,h*.66,z))
            pin(x+1,h-1.3,z)
    b(2,h*.34,7,w-4,1.6,2,'oak')
def hammer(x,y,z,a=0):
    turn=('y',a,x,y,z)
    b(x-.56,y+.42,z-5.32,1.12,1.23,9.9,'oak',turn)
    b(x-2.75,y,z+1,5.5,2.43,2.61,'iron',turn)
    b(x-2.94,y+.17,z+1.14,.31,2.09,2.33,'scale',turn)
def bench():
    legs(32,13)
    for z in range(0,16,4):b(0,13,z,32,3,3.99,'oak')
    b(19,16,3,9,.12,9,'paper',('y',12,23.5,16,7.5),faces={'up':'sheet'})
    hammer(23,16.16,7,-39)
def wheel():
    legs(16,7)
    for z in (2,12):b(.62,6,z,14.76,2,2,'oak')
    for x in (1,13):b(x,6,3.98,2,1.9,8.04,'cedar')
    # The circular stone is painted on both sides. Two crossed slabs give the rim depth.
    for z in (5.51,10.44):b(3,6,z,10,10,.05,'wheel',only=('north','south'))
    b(4.35,7.35,5.61,7.3,7.3,4.78,'granite',('z',45,8,11,8))
    b(3.89,6.89,5.59,8.22,8.22,4.82,'granite')
    b(7.32,10.28,1.9,1.36,1.44,12.2,'iron')
    for z in (2.45,11.55):b(6.87,7.99,z,2.26,2.89,2,'cedar')
def anvil():
    b(2,0,3,12,1.85,10,'iron');b(3,1.85,4,10,1.48,8,'scale')
    b(5,3.33,5.5,6,5.6,5,'iron')
    for s in (-1,1):
        x=8+s*3
        b(x-1.54,6.12,5,3.08,4,6,'scale',('z',-s*32,x,8,8))
    b(.5,9,3,15,2.63,10,'scale')
    b(.3,11.63,2.92,15.4,.47,10.16,'iron')
    hammer(8,12.1,8,54)
def lamp(x,y,z,lit,k=1):
    def piece(u,v,w,a,h,d,m,**opts):b(x+k*u,y+k*v,z+k*w,k*a,k*h,k*d,m,**opts)
    piece(-3.5,0,-3.5,7,1.13,7,'iron')
    piece(-3,1.13,-3,6,6.87,6,'iron',faces={f:('pane' if lit else 'darkpane') for f in ('north','south','east','west')},glow=14 if lit else 0)
    piece(-3.5,8,-3.5,7,1,7,'iron')
    piece(-2.4,9,-2.4,4.8,1,4.8,'scale')
    for u in (-1.9,1.3):piece(u,10,-.3,.6,2.4,.6,'iron')
    piece(-1.9,12.4,-.3,3.8,.6,.6,'iron')
def tub(wet):
    h=13 if wet else 10
    b(1.4,0,1.4,13.2,h-1.2,13.2,'oak',grain='y')
    for y in (1.36,h-3.56):b(1.14,y,1.14,13.72,1.81,13.72,'scale')
    for x in (1,13.66):
        b(x,h-1.21,1,1.34,1.21,14,'honey')
        b(2.34,h-1.21,x,11.32,1.21,1.34,'oak')
    b(2.34,h-1.2,2.34,11.32,.37,11.32,'iron',faces={'up':'pool'} if wet else {})
    if not wet:
        for i,(x,z) in enumerate(((5,5),(8,5),(11,6),(5,9),(8,10),(10,9))):
            b(x-1.11,8.9,z-1.15,2.22,5.7+i%3*.6,2.3,'pale',('z',(8-x)*5,x,9,z))
def basket():
    b(2,0,2,12,1.55,12,'iron')
    for y in (5.6,10.2):
        for u in (2,13.34):
            b(u,y,2,.66,.72,12,'iron');b(2.66,y,u,10.68,.72,.66,'iron')
    for i in range(5):
        for x,z in ((2+i*2.84,2),(2+i*2.84,13.34),(2,2+i*2.84),(13.34,2+i*2.84)):
            if i in (0,4) and (x==2 or x==13.34) and z in (2,13.34):
                continue
            b(x,1.55,z,.66,9.4,.66,'scale')
    for x in (2,13.34):
        for z in (2,13.34):b(x,1.55,z,.66,9.48,.66,'scale')
    for i in range(6):
        x=5+(i%3)*3;z=5+i//3*5;h=10+i%4
        turn=('z',(8-x)*4,x,2,z)
        b(x-.53,1.5,z-.53,1.06,h,1.06,'oak' if i%2 else 'scale',turn)
        b(x-1.4,h+.5,z-.74,2.8,1.69,1.48,'scale',turn)
def panel():
    b(0,3,14.72,32,10,1.28,'oak')
    b(1,4,14.53,30,8,.19,'cedar')
    # A chased length of channel iron, two brass clamps and a sample rivet.
    b(2,6.2,14.21,28,3.6,.32,'scale')
    for y in (6.22,9.38):b(2,y,14.06,28,.42,.17,'iron')
    for x in (5,25):
        b(x,4.56,13.97,1.52,6.88,.27,'bronze')
        for y in (5.27,10.61):pin(x+.75,y,13.98)
def sample():
    b(2,2,14.8,12,12,1.2,'oak');b(3,3,14.52,10,10,.28,'cedar')
    b(4,4,14.3,8,8,.22,'scale')
    for x in (5,10):
        for y in (5,10):pin(x,y,14.3)
    b(7.16,4.6,14.03,1.68,6.8,.29,'iron')
def sign():
    b(7.33,6,14.8,1.34,10,1.2,'iron')
    b(7.5,9.52,0,1,1,15,'iron')
    b(7.64,9.57,.32,.72,6.34,14.26,'scroll',only=('west','east'))
    for z in (2.3,11.7):b(7.72,7.9,z,.56,2,.52,'iron')
    b(6.9,1,1,2.2,7.16,12.48,'oak',faces={'west':'badge','east':'badge'})
    for y in (1,7.91):b(6.82,y,.94,2.36,.54,12.6,'cedar')
def frame():
    b(0,0,4,16,1.6,8,'oak')
    for x in (.4,14.1):
        b(x,1.6,6.8,1.5,13.4,2.4,'cedar')
        for y in (4,11):pin(x+.75,y,6.8)
    for y in (3.2,10.75):b(1.9,y,7.4,12.2,1.2,1.2,'oak')
    b(3,3.3,6.21,8,8,.54,'hoop',only=('north','south'))
    for x in (3,11):
        b(x,3.48,6.47,1.34,7.86,.47,'scale',('z',15 if x==3 else -12,x,7,7))
        b(x-.32,10.87,6.64,1.94,.94,2.37,'bronze')
def rock(x,y,z,w,h,d,a):
    turn=('y',a,x+w/2,y,z+d/2)
    b(x,y,z,w,h*.78,d,'granite',turn,faces={'north':'chip','east':'chip'})
    # Split face at an angle with a thin, lighter stratum crossing the top.
    b(x+w*.09,y+h*.61,z+d*.13,w*.78,h*.31,d*.69,'granite',
      ('z',(-1 if a<0 else 1)*min(12,h*12/w),x+w*.5,y+h*.7,z+d*.5),faces={'up':'chip'})
def rubble():
    for x,z,w,a in ((2,2,5,16),(9,5,3,31),(4,8,6,-12),(11,11,2,24),(1,12,2,-8)):
        rock(x,0,z,w,1.6 if w>3 else .88,w*.72,a)
def offcuts():
    rock(1,0,1,13,5,13,4);rock(1.7,5,2,7,4.3,11,-6);rock(9,5,4,4.8,4.3,7,13)
    rock(3.35,9.3,3.99,8.8,5.3,7.6,-11)
def barrow(lit):
    for z in (2,12):
        b(1,6.6,z,26,1.55,1.65,'oak',('z',-7,15,7,z))
        b(13,0,z,1.72,5.8,1.65,'cedar')
        b(13,4.9,z,17.6,6.87,1.65,'oak')
        for x in (14,28):b(x,4.56,z-.12,1.22,7.48,1.89,'cedar')
    b(13,4,3.65,17.6,1.61,8.35,'cedar')
    for x in (13,29.1):b(x,5.6,3.65,1.5,5.94,8.35,'oak')
    for a in (0,45):b(25.95,.99,6.12,4.98,4.98,3.44,'iron',('z',a,28.44,3.48,8))
    for z in (6.06,9.58):b(24.97,.01,z,6.94,6.94,.08,'spokes',only=('north','south'))
    for z in (5.61,9.68):b(27.64,2.91,z,1.24,1.22,.4,'bronze')
    b(14.54,5.61,3.68,14.52,4.93,8.26,'stone')
    rock(14.97,10.41,4.22,4.81,3.52,6.96,6)
    rock(20.1,10.41,4.11,4.64,3.22,5.64,-8)
    rock(24.64,10.41,6.12,3.75,2.81,4.62,11)
    rock(18.44,13.12,6.43,5.3,2.75,4.36,12)
    b(14,9,.6,.59,4.45,2.11,'iron')
    lamp(14.3,6.77,1.78,lit,.51)
def log(x,y,z,w,h,d,a=0):
    turn=('y',a,x+w/2,y,z+d/2) if a else None
    k='ring'+str(round(y+z)%4)
    b(x,y,z,w,h,d,'bark',turn,faces={'east':k,'west':k})
    b(x+.06,y+h-.09,z+.37,w-.12,.11,d-.74,'oak',turn)
def crossed():
    log(1.5,0,5.8,13,3.56,4.4,37);log(1.5,3.58,5.8,13,3.56,4.4,-37)
def fanned():
    for x,z,a,y in ((1.2,4.23,16,0),(1.2,8.56,-12,0),(2.1,6.39,4,3.15)):
        log(x,y,z,12.33,3.14,3.1,a)
def stacked():
    for j in range(3):
        for i in range(3-j):log(1.34,j*3.87,1.13+(i+j*.5)*4.68,13.32,3.85,4.3)
def cradle():
    for x in (.42,29.67):
        for z in (1,13):b(x,0,z,1.91,13.72,2,'cedar')
        for y in (2,7,11):b(x+.14,y,3,1.63,1.53,10,'oak')
    for z in (1.28,12.97):b(2.33,1,z,27.34,2.12,1.75,'oak')
    b(2.33,2,3,27.34,1.12,10,'cedar')
    for i in range(5):
        for j in range(3 if i!=4 else 2):
            k='ring'+str((i+3*j)%4)
            b(3+i*5.29,3.12+j*3.49,1.92+((i+2*j)%3)*.34,5.12,3.47,11.8,
              'bark' if (i+j)%3 else 'cedar',faces={'north':k,'south':k})
def generate():
    def add(key,title,*args,**kw):room.piece('ashcombe_'+key,'Ashcombe '+title,*args,**kw)
    W='spruce_planks';S='stick';B='stone_bricks';I='iron_ingot';N='iron_nugget';F='furnace';L='lantern';O='spruce_log'
    hint='Use any part to smelt. Fuel lights the coals. The front left base holds the inventory.'
    add('chimney_forge','Chimney Forge',chimney,'BBB/BFB/BIB',dict(F=F,B=B,I=I),split=chimney_parts,
        states=light,tool='pickaxe',master=dict(part='0'),hint=hint)
    add('brick_forge','Brick Forge',compact,'BBB/BFB/ I ',dict(F=F,B=B,I=I),dims=(2,2,1),states=light,tool='pickaxe',hint=hint)
    add('workbench','Workshop Bench',bench,'PIN/WCW/S S',dict(C='crafting_table',P='paper',I=I,N=N,W=W,S=S),dims=(2,1,1),
        hint='Use either end to craft. Set a lantern on the clear end.')
    add('grinding_wheel','Grinding Wheel',wheel,' G /WSW/S S',dict(G='grindstone',W=W,S=S))
    add('anvil','Anvil and Hammer',anvil,' IS/ABA',dict(I=I,S=S,A='iron_nugget',B='iron_block'),tool='pickaxe')
    add('lantern','Workshop Lantern',lambda lit:lamp(8,0,8,lit),' N /ILI/ N ',dict(N=N,I=I,L=L),states=light,tool='pickaxe')
    add('quench_tub','Quenching Tub',lambda:tub(True),'IWI/PBP',dict(I=N,W='blue_stained_glass',P=W,B='barrel'))
    add('stock_bin','Pale Stock Bin',lambda:tub(False),' QQ/IWI/ B ',dict(Q='quartz',I=N,W=W,B='barrel'))
    add('iron_basket','Iron Workshop Basket',basket,'ISI/BNB/III',dict(I=N,S=S,B='iron_bars',N=I),tool='pickaxe')
    add('metalwork_panel','Framed Metalwork',panel,'SSS/INI/SSS',dict(S=S,I=I,N='gold_nugget'),dims=(2,1,1))
    add('iron_sample','Framed Iron Sample',sample,'SIS/SWS',dict(S=S,I=I,W=W))
    add('shop_sign','Hanging Anvil Sign',sign,'II /C C/ W ',dict(I=N,C='iron_chain',W='spruce_sign'))
    add('display_stand','Workshop Display Stand',frame,'SIS/SNS/WWW',dict(I=I,N=N,W=W,S=S))
    add('barrow','Stone Barrow',barrow,' BL/SWW/  I',dict(B='cobblestone',L=L,S=S,W=W,I=I),dims=(2,1,1),states=light)
    add('loose_stone','Loose Stone',lambda:rock(3,0,4,10,4.73,8,8),'SN',dict(S='stone',N='gravel'),count=3,tool='pickaxe')
    add('rubble','Scattered Rubble',rubble,'S',dict(S='jugcraft:ashcombe_loose_stone'),count=2,tool='pickaxe')
    add('offcuts','Masonry Offcuts',offcuts,' S /SSS',dict(S='jugcraft:ashcombe_loose_stone'),tool='pickaxe')
    add('split_log','Split Log',lambda:log(1,0,5.5,14,4,5),'O/S',dict(O=O,S=S),count=4)
    for key,title,draw,pattern in [('crossed_logs','Crossed Firewood',crossed,' L/L '),
                                   ('fanned_logs','Fanned Firewood',fanned,' L /L L'),
                                   ('stacked_logs','Stacked Firewood',stacked,'LLL/LLL')]:
        add(key,title,draw,pattern,dict(L='jugcraft:ashcombe_split_log'))
    add('log_cradle','Slatted Firewood Cradle',cradle,'SLS/SLS/WWW',dict(S=S,W=W,L='jugcraft:ashcombe_stacked_logs'),dims=(2,1,1))
    room.finish()
if __name__=='__main__':generate()
