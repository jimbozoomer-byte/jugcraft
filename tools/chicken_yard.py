"""Orchard farm. Painted straw and end cuts, overlapping roof boards and working pickets."""
from random import Random
from itertools import product
from PIL import Image,ImageDraw
from furniture_paint import ramp,sprite,swatch
from room_collection import Room

styles={
 'red':('wood','391420 62131b 881c22 ac2627 cd3c33 e45a3e'),
 'white':('wood','6a6771 87848b aaa8ad cdcac7 e6e3dd fcf9ef'),
 'wheat':('plain','79502b 9a6024 c08026 dd9e29 f3c342 ffe079'),
 'twine':('rope','957445 ae9455 d3b970 e8d291 f7e9a5 fff6cd'),
 'eggblue':('plain','4f7d82 679694 80afaa a0c5bc bddbd1 e2f0dd'),
 'eggbrown':('plain','87522a 9c6739 b47e4a d09c66 e8b981 f7d49d')
}
def art():
    out={};p=ramp(styles['wheat'][1])
    def icon(key,s,pal=p):out[key]=sprite(s.split(),pal)
    icon('ear','''
        .......4.... ...4...3..4. ...3.4.3.4.. .4.3.3.34..5 2.43.3.43.4.
        323423433434 432334324324 223232343224
    ''')
    icon('loose','''
        ..4......2...... ...4.....2..35.. ....4..34352.... .2...4523...4...
        ..2432342334.... ...34343532434.. .34235234234..4. ...2345234234...
        .4323423343534.. ...34323452342.. ..23434233433.4. .3.234233423....
        ...43..323.24... ..4...3..34..4.. .....3....4..... ................
    ''')
    icon('feed','''
        .34.......  .22...45.. ......23.. ...45..... ...23..33.
        ........22 .34....... .22..44... .....23... .........3
    ''')
    icon('grass','''
        ........4... .5......4... .43....43..5 ..43...32.43 ..32.4.3.42.
        5.32.3.3.32. .432232232.. ..32322221.. ...2121211..
    ''',ramp('233420 334523 45672a 679432 91b538 bfc955'))
    icon('wheel','''
        ...11111... .123333321. .231212123. 13131213131 13212321231 13323432331
        13212321231 13131213131 .231212123. .123333321. ...11111...
    ''',ramp('271b1c 392721 603b24 865536 b17c44 d8a75e'))
    for j in range(4):
        rng=Random(154+j)
        im=Image.new('RGB',(24,14),p[3]);pen=ImageDraw.Draw(im)
        for y in range(14):
            for i in range(5):
                x=rng.randrange(-5,24)
                pen.line((x,y,x+rng.randint(2,9),y),p[max(0,min(5,rng.choice([2,3,3,4,5])-(y>=11)+(y<2)))])
        out['straw'+str(j)]=im
        end=Image.new('RGB',(12,12),p[2]);pen=ImageDraw.Draw(end)
        for y in range(12):
            for x in range(12):
                pen.point((x,y),p[rng.choice([1,2,2,3,4,4,5])])
        out['cut'+str(j)]=end
    roof=swatch('wood',ramp('432825 5a3726 814c2d a0693f c08952 dda969'),16,16,2)
    pen=ImageDraw.Draw(roof)
    for i in range(0,16,4):
        pen.line((0,i,15,i),'#5e3924');pen.point((1,i+1),'#472f22');pen.point((14,i+1),'#472f22')
    out['boards']=roof.transpose(Image.Transpose.ROTATE_90)
    return out

room=Room('orchard_yard',styles,art())
b=room.b
W='oak';D='cedar';P='white'
def picket(x,z):
    b(x-1.4,0,z-1.4,2.8,13.9,2.8,P,grain='y')
    b(x-.98,12.88,z-1.39,1.96,1.96,2.78,P,('z',45,x,13.86,z))

def fence(north,east,south,west):
    picket(8,8)
    for dx,dz,yes in ((0,-1,north),(1,0,east),(0,1,south),(-1,0,west)):
        if not yes:continue
        picket(8+5.32*dx,8+5.32*dz)
        for y in (3,10):
            if dx:b(8 if dx>0 else 0,y,7.32,8,1.66,1.36,P)
            else:b(7.32,y,8 if dz>0 else 0,1.36,1.66,8,P)

def gate(open):
    for x in (.25,14.15):b(x,0,7,1.6,13,2,P)
    if open:
        for y in (3,10):b(.45,y,-6.2,1.1,1.75,13.21,P)
        b(.5,6.4,-7.1,1,1.3,15.3,P,('x',-29,1,7,.5),grain='z')
        for z in (-6.2,5.8):b(.33,3,z,1.35,8.75,1.2,P)
    else:
        for y in (3,10):b(1.84,y,7.4,12.32,1.75,1.2,P)
        b(.9,6.71,7.37,14.2,1.32,1.26,P,('z',-28,8,7.37,8))
    for y in (3,10):b(.17,y,6.72,2.15,1.71,2.54,'steel')
    b(13.8,10,6.68,2,1.55,2.64,'iron')

def hay(x,y,z,w,h,d,seed=0):
    s='straw'+str(seed);end='cut'+str(seed)
    b(x,y,z,w,h,d,s,faces=dict(east=end,west=end))
    for f in (.21,.75):b(x+f*w,y-.035,z-.05,max(.74,w*.054),h+.09,d+.1,'twine')
    for sign in (-1,1):
        for dy in (.13,.55):
            turn=('z',-90*sign,x+w*(sign+1)/2,y+h*dy,z+d/2)
            b(x+w*(sign+1)/2-h*.23,y+h*dy,z+d*.25,h*.46,max(1,w*.102),.05,'ear',turn,only=('north','south'))
        for dz in (.23,.74):
            turn=('z',-90*sign,x+w*(sign+1)/2,y+h*.53,z+d*dz)
            b(x+w*(sign+1)/2-h*.45,y+h*.53,z+d*dz,h*.9,max(1,w*.082),.05,'ear',turn,only=('north','south'))

def bundle():hay(2,.04,4,12,7,8,2)
def bale():hay(1,.04,1,30,14,14)
def stack(offset=False,tool=None):
    hay(1,.04,2,30,13,13,2)
    hay(6 if offset else 1,13.12,2,25 if offset else 30,13,13,3)
    if tool:farm_tool(tool,7,0,-.4,lean=True)

def tray(feed=True,full=True):
    for x in (1,13):
        for z in (2,12):b(x,0,z,2,6,2,D)
    b(1,2,2,14,1,12,W)
    for x in (1,14):b(x,3,2,1,3,12,W)
    for z in (2,13):b(2,3,z,12,3,1,W)
    if full:
        b(2,3,3,12,2.7,10,'cut1' if feed else 'loose')
        if not feed:
            for z in (3,6,9,12):b(1,5,z,14,2.51,.06,'ear',only=('north','south'))

def grass():
    for i in (0,60,120):b(1,0,7.96,14,10,.08,'grass',('y',i,8,0,8),only=('north','south'))
def floor(key):b(.1,.04,.1,15.8,.05,15.8,key,only=('up','down'))
def nest():
    floor('loose');b(3,.1,3,10,1.7,10,'straw0',faces={'up':'cut1'})
    for i in range(5):
        b(2,1,3,12,2,.06,'ear',('y',72*i,8,1,8),only=('north','south'))

def waterer(full):
    b(1,0,1,14,1,14,'red')
    for z in (1,14):b(1,1,z,14,1,1,'red')
    for x in (1,14):b(x,1,2,1,1,12,'red')
    if full:b(2,1,2,12,.61,12,'lens')
    b(3,1,3,10,8.7,10,'bone')
    b(3.6,9.7,3.6,8.8,1.2,8.8,P)
    for x in (4,11):b(x,10.9,7.6,1,2,.8,'red')
    b(4,12.9,7.6,8,.9,.8,'red')

def basket(contents):
    b(2.2,0,3.2,11.6,2,9.6,'reed')
    for x in (1.6,13.25):b(x,1.6,2.6,1.15,3.4,10.8,'reed')
    for z in (2.6,12.25):b(2.75,1.6,z,10.5,3.4,1.15,'reed')
    if not contents:return
    m=['bone','eggbrown','eggblue'][(contents-1)//4]
    for i,(x,z) in enumerate(((4,4.1),(8.8,8.1),(8.9,4.1),(4,8.1))):
        if i>(contents-1)%4:break
        b(x,2,z,3.3,3.85,3.3,m);b(x+.41,5.85,z+.41,2.48,1.16,2.48,m)

def roof(x,y,z,w,d):
    for sign in (-1,1):
        pivot=x+w/2;length=w*.596
        turn=('z',-sign*29,pivot,y,z)
        left=pivot if sign>0 else pivot-length
        b(left,y-1.03,z,length,1.67,d,W,turn,faces={'up':'boards'},grain='z')
        b(left,y-1.12,z-.11,length,1.44,.39,D,turn,grain='x')
    b(x+w/2-.78,y+.4,z-.17,1.56,.66,d+.34,D)

def house(x,y,z,w,h,d):
    b(x,y,z,w,1.22,d,D)
    b(x,y+1.22,z+d-1,w,h-1.22,1,'red')
    for u in (x,x+w-1.1):
        b(u,y+1.22,z,1.1,h-1.22,d,'red')
        b(u,y+1.22,z-.13,1.1,h-1.22,1.43,P)
    gap=min(10,w*.58);span=(w-gap)/2
    for u in (x+1.1,x+w-span):b(u,y+1.22,z,span-1.1,h-1.22,1.12,'red')
    b(x+span,y+h-2.3,z,gap,2.3,1.12,'red')
    b(x+1.1,y+1.23,z+1.2,w-2.2,.69,d-2.2,'straw2',faces={'up':'cut0'})
    b(x+span,y+1.53,z+1.14,gap,1,.045,'ear',only=('north','south'))
    # Separate gable face cut to the roof slope in pixels.
    b(x,y+h-.05,z,w,w*.278,.07,'gable',only=('north','south'))
    b(x,y+h-.05,z+d-.07,w,w*.278,.07,'gable',only=('north','south'))
    roof(x-1,y+h+w*.276,z-1.06,w+2,d+2.12)

def coop():
    for x in (1.1,14.2,17,29.3):
        for z in (2,12.5):b(x,0,z,1.65,7,1.65,D)
    house(1,6.9,2,14.8,10.4,12)
    house(16.2,6.9,2,14.8,15,12)
    # A little raised loft sits over the join, on its own timber floor.
    b(8,20.1,5,16,5.3,8,'red')
    house(8,25.4,4,16,8.8,9)
    b(1,6.74,1.92,30,1.18,12.16,W)
    b(6.7,6.22,1.4,4.6,.52,1.4,W)

def ramp_board():
    turn=('x',-26,8,.62,1)
    b(2,0,1,12,1.1,16.5,W,turn,faces={'up':'boards'})
    for z in (3,7,11,15):b(2,1.09,z,12,.59,1.1,D,turn)

def hutch():
    house(1.3,.1,1.9,13.4,9.63,12.2)
    b(3,.24,-.4,10,1.1,2.31,'straw3')

def barrow(loaded):
    for z in (3.65,11.15):
        b(.6,6,z,27,1.26,1.24,D,('z',-6,15,6,z),grain='x')
        b(11,0,z,1.3,6.5,1.24,W,('z',10,11,6,z))
    b(24,3,4,1.5,1.35,8,'iron')
    for z in (6.4,9.5):b(21,.01,z,7.9,7.9,.05,'wheel',only=('north','south'))
    b(22.6,1.6,6.43,4.7,4.7,3.08,D)
    b(10,6.4,2,17,1.1,12,W)
    for z in (1.9,13.03):b(10,7.5,z,17,4,1.07,W)
    for x in (10,26):b(x,7.5,3,1,4,10,D)
    if loaded:hay(12,7.51,4,12,7,8,2)

def farm_tool(kind,x,y,z,lean=False,turn=None):
    if lean:turn=('x',8,x,y,z)
    b(x-.5,y+4,z,1,19,1,W,turn)
    if kind in ('fork','spade'):
        b(x-2.1,y+22.9,z-.1,4.2,1.19,1.2,D,turn)
    if kind=='spade':
        b(x-2.6,y+.74,z-.19,5.2,6,.69,'steel',turn)
        b(x-1.8,y,z-.19,3.6,.75,.69,'steel',turn)
        b(x-.63,y+4,z-.29,1.26,3.1,1.1,'iron',turn)
    elif kind=='hoe':
        b(x-1.85,y+4,z-.29,3.7,1,2.4,'steel',turn)
        b(x-1.85,y,z-.29,3.7,4,.46,'steel',turn)
    else:
        w=7 if kind=='rake' else 5
        b(x-w/2,y+4.9,z-.07,w,1.1,.95,'iron',turn)
        for i in range(0,w,2):b(x-w/2+i+.15,y,z,.57,4.94,.75,'steel',turn)

def rack():
    for x in (3,27):
        b(x,0,9,2,15,2,D)
        b(x-.4,0,4,2.8,1.45,10,W)
    for y in (2,8,13):b(3,y,8,26,1.18,1,W)
    for i,k in enumerate(('spade','fork','hoe','rake')):
        y=2.4+3.68*i
        z=5.3+i%2
        b(4,y,z,20,.92,1,W)
        if k in ('spade','hoe'):
            b(23,y-.95,z-.1,5,2.92,.89,'steel')
            if k=='spade':b(28,y-.58,z-.1,.65,2.15,.89,'steel')
        else:
            b(23,y-1.12,z,1,3,1,'iron')
            for dy in (-1,.25,1.5):b(24,y+dy,z,4.8,.48,.71,'steel')
        if k=='spade':b(3.7,y-.86,z,.8,2.75,1,D)
        for x in (8,20):b(x,y-.84,5,1,.8,3.3,'iron')

def piece(name,title,draw,pattern,**opts):
    mats=dict(W='oak_planks',T='oak_slab',S='stick',R='red_dye',P='white_dye',H='hay_block',
        I='iron_ingot',M='iron_nugget',C='wheat',E='wheat_seeds',G='short_grass',B='brick',
        F='jugcraft:orchard_fork',D='jugcraft:orchard_spade',A='jugcraft:orchard_bale')
    room.piece('orchard_'+name,'Orchard Farm '+title,draw,pattern,
        {k:mats[k] for k in sorted(set(pattern)-set('/ '))},**opts)

def build():
    im=Image.new('RGBA',(16,5));p=ImageDraw.Draw(im)
    for y in range(5):
        p.line((7-2*y,y,8+2*y,y),ramp(styles['red'][1])[3+y%2])
    room.paint.motifs['gable']=im
    piece('pickets','White Picket Fence',fence,'WPW/WSW',orient=False,count=4,
        states=[dict(zip(('north','east','south','west'),bits)) for bits in product((False,True),repeat=4)],
        tags=['fences','wooden_fences'],icon=5)
    piece('gate','Braced Picket Gate',gate,'SPS/MTM',states=[dict(open=v) for v in (False,True)],tags=['fence_gates'])
    piece('coop','Raised Chicken Coop',coop,'TRT/WHW/SPS',dims=(2,3,1))
    piece('ramp','Coop Ramp',ramp_board,'  T/ T /T S')
    piece('hutch','Nesting Hutch',hutch,'TRT/SCS')
    piece('waterer','Poultry Waterer',waterer,'PBP/TRT',states=[dict(full=v) for v in (False,True)],hint='Add a water bucket. Recover the water with an empty bucket.')
    piece('trough','Feed Trough',tray,'S S/TWT',states=[dict(full=v) for v in (False,True)],hint='Put in wheat seeds. Use an empty hand to take them back.')
    piece('basket','Egg Basket',basket,'C C/SCS',states=[dict(contents=i) for i in range(13)],icon=4,
        hint='Holds four ordinary eggs of one color. Use to take one, or sneak and use to take them all.')
    piece('feed','Scattered Grain',lambda:floor('feed'),'EC',count=4,tool=None)
    piece('tuft','Yard Tuft',grass,'GG',count=3,tool=None)
    piece('scatter','Loose Straw',lambda:floor('loose'),'C / C',count=5,tool=None)
    piece('nest','Straw Nest',nest,'C C/CCC',tool='hoe')
    piece('bundle','Bound Hay Bundle',bundle,'CSC',tool='hoe')
    piece('bale','Strapped Hay Bale',bale,'SHS/SHS',dims=(2,1,1),tool='hoe')
    piece('bedding','Straw Bedding Tray',lambda:tray(False),'SCS/THT')
    piece('barrow','Hay Barrow',barrow,' T /SWS/  I',dims=(2,1,1),states=[dict(loaded=v) for v in (False,True)],icon=1,
        hint='Add a Bound Hay Bundle to the bed. Use either end with an empty hand to unload.')
    piece('rack','Farm Tool Rack',rack,'DIF/WTW/S S',dims=(2,1,1))
    for k,title,pattern in [('fork','Leaning Fork',' S / S /MMM'),('spade','Leaning Shovel',' T / S / I ')]:
        piece(k,title,lambda:farm_tool(k,8,0,9.9,True),pattern,dims=(1,2,1))
    for offset,tool,name,title,pattern in [
            (False,None,'stack','Double Bale Stack','A/A'),
            (True,None,'stagger','Staggered Bales',' A/A '),
            (False,'fork','fork_stack','Bales with Fork','AF/A '),
            (True,'spade','spade_stack','Bales with Shovel',' DA/A  ')]:
        piece(name,title,lambda:stack(offset,tool),pattern,dims=(2,2,1),tool='hoe')
    room.finish()

if __name__=='__main__':build()
