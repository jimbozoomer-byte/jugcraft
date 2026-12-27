"""Plaid family room. Each sectional has one block of seating and a woven repeat."""
from itertools import product
from room_collection import Room
from hearthside_paint import art,styles

room=Room('hearthside',styles,art())
b=room.b
W,C,D='rosewood','molding','stain'
ON=[dict(lit=True),dict(lit=False)]
OPEN=[dict(open=False),dict(open=True)]
TALL=(1,2,1)
WIDE=(2,1,1)
SQUARE=(2,2,1)

def sectional(join=0):
    # Low bits mean open sides, high bits turn the back around a corner.
    lo=0 if join&2 else 3
    hi=16 if join&1 else 13
    for x in (1,13):
        for z in (1.5,12):b(x,0,z,2,2,2,D)
    b(0,1,.55,16,4.4,14.9,'skirt',faces={'up':'seat0_16'})
    b(0,5.4,.58,16,.7,14.82,'welt')
    b(lo,6.1,.52,hi-lo,2.18,11.6,'rail',faces={'up':f'seat{lo}_{hi}'})
    turn=('x',8,8,6,12)
    b(0,5.96,11.7,16,9.93,2.88,'back',turn,faces={'up':'welt','east':'arm','west':'arm'})
    for bit,x in ((1,13),(2,0)):
        if join&bit:continue
        if join&(bit*4):
            b(x,6.05,.15,3,9.64,11.95,'rail',faces={'up':'cap','north':'arm'})
        else:
            b(x,6.06,.56,3,4.55,11.65,'rail',faces={'up':'cap','north':'arm'})
            b(x,10.58,.44,3,.63,11.81,'welt',faces={'up':'cap'})

def legs(w,d,h):
    for x in (1.2,w-3.6):
        for z in (1.2,d-3.6):
            b(x+.37,0,z+.37,1.66,h,1.66,W)
            for y in (.9,h-3.5):b(x+.09,y,z+.09,2.22,1,2.22,C)
            b(x,h-2,z,2.4,2,2.4,W)

def glass(w=16):
    legs(w,w,13)
    for z in (0,w-2.4):b(0,13,z,w,3,2.4,W,grain='x')
    for x in (0,w-2.4):b(x,13,2.4,2.4,3,w-4.8,W,grain='z')
    b(2.4,15.43,2.4,w-4.8,.12,w-4.8,'glass_inlay',only=('up','down'))

def side():
    legs(16,16,13.6)
    b(1,12.2,1,14,2.4,14,D)
    b(.3,14.6,.3,15.4,1.4,15.4,C)

def drawers(open=False,n=1):
    w=n*16
    b(.1,0,1,w-.2,1.65,14.5,D)
    b(.2,1.65,2,w-.4,12.9,13.3,W)
    for i in range(n):
        z=-1.2 if open else 1
        b(16*i+.8,2.1,z,14.4,11.94,2.2-z,C)
        b(16*i+1.8,3,z-.09,12.4,10,.1,W)
        b(16*i+7.15,10,z-.79,1.7,1.7,.8,'nickel')
    b(0,14.55,.6,w,1.45,15.4,W,grain='x')

def crt(x,y,z,w,h,lit):
    b(x,y,z,w,h,9,'casing')
    b(x+.6,y+.7,z-.41,w-1.2,h-1.4,.43,'nickel')
    b(x+1.25,y+1.3,z-.5,w-2.5,h-2.6,.12,'casing',
        faces={'north':'broadcast' if lit else 'off'},glow=8 if lit else 0)

def tv(lit):
    crt(.6,.1,3.5,14.8,11,lit)
    for sign in (-1,1):b(7.79,11,8,.42,5.8,.42,'nickel',('z',sign*45,8,11,8))

def shelf(w):
    b(.1,0,14,w-.2,31.3,1.5,D)
    for x in (.1,w-1.6):b(x,0,1,1.5,31.3,13,W)
    b(0,30.2,.5,w,1.8,15.5,C)
    b(.4,29.45,.92,w-.8,.75,14,D)

def books(x,y,ids,lean=0):
    for j,i in enumerate(ids):
        u=x+j*2.18
        angle=lean if j==len(ids)-1 else 0
        if angle:u+=1.5
        turn=('z',angle,u+1,y,6) if angle else None
        b(u,y+(.2 if angle else 0),3.4+i%3*.56,2.1,5.42+i%3*.44,6,W,turn,
            faces={'north':'spine'+str(i),'up':'paper','west':'cover'+str(i),'east':'cover'+str(i)})

def hutch(lit):
    shelf(32)
    b(1.6,20.5,1,28.8,1.4,13,C)
    crt(3,.1,3.6,26,18.8,lit)
    books(3,21.9,[1,4,6,3],15);books(18,21.9,[2,1,4,0],17)

def tower(right=False):
    shelf(16)
    for y in (8,19):b(1.6,y,1,12.8,1.25,13,C)
    books(2,9.25,[0,6,1,3],15)
    y=0 if right else 20.25
    for j in range(2):
        b(2,y+j*3.25,3,12,3.1,9,'casing')
        b(2.5,y+j*3.25+1,2.93,9,.69,.1,'nickel')
        b(12,y+j*3.25+1,2.82,1,1,.2,'bronze')
    y=20.25 if right else 0
    if right:books(2,y,[4,2,6,0],12)
    else:
        for x,i in ((2,6),(8,1)):b(x,y,4,5.6,7,.9,C,('x',11,x,y,4),faces={'north':'cover'+str(i)})

def radio():
    b(1.6,0,4,12.8,7.8,7,W,faces={'north':'radio'})
    for x in (3,12):b(x,7.7,6.7,.86,2.3,1,'nickel')
    b(3,10,6.7,9.86,.9,1,W)
    for x in (3.1,5.5):b(x,2,3.56,1.2,1.2,.47,'nickel')

def stand():
    b(2,0,2,12,1.7,12,'nickel');b(7.15,1.7,7.15,1.7,10,1.7,'nickel')
    b(2,11,5,12,12,5,'casing',('x',8,8,11,6),faces={'north':'speaker'})

def piano():
    b(0,0,8,32,22,8,W)
    for x in (.67,29.33):
        b(x,0,2,2,11,6,W);b(x-.32,0,1.63,2.64,1.21,6.37,C)
    b(0,10.5,1,32,2,7,C)
    for x in (.24,30):b(x,12.5,1,1.76,1.83,7,W)
    for i in range(14):
        x=30-2*(i+1)
        b(x+.05,12.5,1.08,1.9,.54,6.78,'bone')
        if i%7 not in (2,6):b(x-.54,13.04,4.3,1.08,.65,3.58,'iron')
    for x in (13,15.6,18.2):b(x,.58,6,.76,.47,2,'brass')
    b(0,22,7.68,32,1,8.32,C)
    b(8.9,14,6.2,14.2,.69,1.8,C)
    turn=('x',9,16,14.69,6)
    b(9,14.69,6,14,8.77,.58,W,turn)
    for i in (0,1):b(9.27+6.73*i,14.9,5.83,6.73,8.3,.17,'paper',turn,faces={'north':'score'+str(i)})

def stool():
    legs(16,16,6)
    b(.6,6,2,14.8,2,12,C)

def curtains():
    b(.1,30,12.8,31.8,1.6,1.6,C)
    for x in (1,29):b(x,29.9,12.7,2,1.8,3.3,W)
    for i in (0,1):
        x=.85+15.3*i
        b(x,1,13.1,15.3,29.6,.83,'drape'+str(i),only=('north',))
        b(x,1,13.1,15.3,29.6,.83,'drape'+str(1-i),only=('south',))
        b(x,29.1,12.72,15.3,1.65,1.75,'cream')
        b(1.1+i*24,10.1,12.8,5.8,1.6,1.44,'bronze')

def dial():
    b(2,2,13.7,12,12,2.3,'casing')
    b(2.7,2.7,13.55,10.6,10.6,.19,'nickel',faces={'north':'clockface'})

def fan(lit):
    b(5.4,15,5.4,5.2,1,5.2,W)
    b(7.4,8,7.4,1.2,7,1.2,'iron')
    b(6,7,6,4,2,4,'iron')
    b(5.52,6.4,5.52,4.96,.65,4.96,'nickel')
    b(5.8,2.5,5.8,4.4,3.9,4.4,'milk' if lit else 'cream',glow=11 if lit else 0)
    b(6.3,2.1,6.3,3.4,.43,3.4,'nickel')
    b(10.42,.55,8,.26,6.1,.26,'bronze');b(10.17,.26,7.8,.74,.76,.68,'brass')

def blades():
    for x,z,w,d in ((.3,6.8,6.2,2.4),(9.5,6.8,6.2,2.4),(6.8,.3,2.4,6.2),(6.8,9.5,2.4,6.2)):
        b(x,7.76,z,w,.5,d,'iron')

def hands(x,y,z):
    b(x-.18,y-.2,z,.36,2.4,.23,'iron',('z',-65,x,y,z))
    b(x-.15,y-.2,z-.15,.3,3.7,.15,'iron',('z',45,x,y,z))
    b(x-.4,y-.4,z-.32,.8,.8,.3,'brass')

def shade(x,y,z,w,lit):
    side='pleats'+str(int(lit))
    b(x-w/2,y,z-w/2,w,7,w,'milk' if lit else 'cream',
        faces={f:side for f in ('north','south','west','east')},glow=12 if lit else 0)

def lamp(lit,kind='side'):
    m='brass' if kind=='swing' else 'nickel'
    h=8 if kind=='side' else 24
    x=5 if kind=='swing' else 8
    b(x-3.5,0,4.5,7,1,7,m)
    b(x-2,1,6,4,.85,4,m)
    if kind=='swing':
        b(x-.44,1.85,7.56,.88,19,.88,m)
        b(x-.4,20,7.56,6.4,.86,.88,m)
        b(10.6,20.7,7.56,.8,3.4,.88,m)
        x=11
    else:b(x-.62,1.85,7.38,1.24,h-1.8,1.24,m)
    b(x-1,h-.6,7,2,.61,2,m)
    shade(x,h,8,9.8,lit)

def rug(north,east,south,west):
    mask=sum(1<<i for i,joined in enumerate((north,east,south,west)) if not joined)
    b(0,0,0,16,1,16,'rug'+str(mask))

def palm():
    b(1.5,0,1.5,13,7,13,'pot');b(.8,6,.8,14.4,2,14.4,'pot')
    b(1.8,8,1.8,12.4,.1,12.4,D)
    b(6.7,8,6.7,2.6,17.4,2.6,W,('z',-6,8,8,8))
    for i in range(7):
        h=14 if i%2 else 11
        b(9.65,25-h,7.96,15,h,.08,'fringe',('y',i*360/7,9.65,25,8),only=('north',))
        b(9.65,25-h,7.96,15,h,.08,'fringe_back',('y',i*360/7,9.65,25,8),only=('south',))
    for i in range(3):b(6,23,7.93,8,8,.14,'palm',('y',i*60,10,25,8),only=('north','south'))

def frame(w):
    b(.5,.6,14.5,w-1,14.8,1.5,W)
    b(1.24,1.34,14.41,w-2.48,13.32,.11,'orchid' if w==16 else 'hills',only=('north',))

def piece(name,title,draw,pattern,**opts):
    mats=dict(W='dark_oak_planks',T='dark_oak_slab',S='stick',C='chest',B='book',G='glass',
        I='iron_ingot',F='flower_pot',V='jungle_sapling',R='redstone',N='note_block',
        P='painting',K='clock',A='gold_ingot',L='lantern',Y='brown_wool',H='white_wool',
        E='green_wool',D='gray_wool',U='paper',M='iron_nugget',O='blue_dye')
    room.piece('den_'+name,'Plaid Living Room '+title,draw,pattern,
        {k:mats[k] for k in sorted(set(pattern)-set('/ '))},**opts)

def build():
    piece('section','Sectional Sofa',sectional,'YYY/HTH/S S',
        states=[dict(join=i) for i in (0,1,2,3,4,6,8,9)],
        hint='Face the seats into the room. Turn the next row toward the inside of the bend to wrap a corner.')
    piece('easy_chair','Easy Chair',sectional,' Y /YHY/TWT')
    piece('glass','Glass Side Table',glass,'TGT/S S')
    piece('coffee','Glass Coffee Table',lambda:glass(32),'TGT/GWG/S S',dims=(2,1,2))
    piece('end','End Table',side,'TT/SS/SS')
    piece('base','Media Drawer',drawers,'TMT/WCW/TWT',states=OPEN)
    piece('console','Two Drawer TV Stand',lambda open:drawers(open,2),'TTT/CMC/WWW',dims=WIDE,states=OPEN)
    piece('hutch','Television Hutch',hutch,'WBW/GRG/WNW',dims=SQUARE,states=ON,
          hint='Set on the two-drawer stand. Use the screen to switch the picture.')
    for right in (False,True):
        piece('tower_'+('right' if right else 'left'),('Right' if right else 'Left')+' Media Tower',
            lambda:tower(right),'WBW/WNW/TTT' if right else 'WNW/WBW/TTT',dims=TALL)
    piece('tv','Rabbit Ear TV',tv,'M M/IGI/WRW',states=ON,hint='Use to switch the picture.')
    piece('radio','Portable Radio',radio,' M /RNI/TTT',hint='Use to play the next tuning chime.')
    piece('speaker','Pedestal Speaker',stand,' D / N / M ',dims=TALL,hint='Use for a low note.')
    piece('piano','Upright Piano',piano,'WUW/NNN/T T',dims=SQUARE,hint='Play two octaves by touching individual keys.')
    piece('stool','Piano Stool',stool,'TTT/M M/S S')
    piece('drapes','Tied Curtains',curtains,'SSS/H H/A A',dims=SQUARE)
    piece('clock','Wall Clock',dial,' D /DKD/ D ',extra=lambda:hands(8,8,13.1))
    piece('fan','Ceiling Fan',fan,' I /DRD/ L ',states=ON,extra=blades,
          hint='Use to switch the light. Sneak and use to stop or start the fan.')
    for kind,title,recipe in [('swing','Brass Reading Lamp',' HL/AS /A  '),('tall','Nickel Floor Lamp','HLH/ I /IMI'),('side','Bedside Lamp','HLH/ M / I ')]:
        piece(kind,title,lambda lit:lamp(lit,kind),recipe,states=ON,dims=None if kind=='side' else TALL)
    piece('rug','Fringed Green Rug',rug,'EHE/YEY',count=6,tool=None,orient=False,
        states=[dict(zip(('north','east','south','west'),bits)) for bits in product((False,True),repeat=4)])
    piece('palm','Potted Palm',palm,' V / W / F ',dims=TALL)
    piece('print','Orchid Print',lambda:frame(16),' U /TPT/ U ')
    piece('landscape','Landscape Print',lambda:frame(32),'TTT/PUP/TTT',dims=WIDE)
    room.finish()

if __name__=='__main__':build()
