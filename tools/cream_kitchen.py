"""Milk-glass kitchen. Draw the wood rails, glazed tile, towels, enamel,
bread and the waterline at block scale. Model doors, openings and handles."""
from PIL import Image,ImageDraw
from furniture_paint import ramp,sprite,swatch
from room_collection import Room,tag
from christmas_fireside import D

styles={
 'pecan':('wood','402320 623426 83472f a66043 c8825d e2aa7c'),
 'stain':('wood','301c20 472422 633328 82432e a76141 c4885f'),
 'ivory':('plain','66545a 887272 b59b8f d2bbae ecdac5 fff2db'),
 'enamel':('metal','24263b 353954 51597c 6f7ca3 98a8c7 bcd1dc'),
 'navy':('metal','151626 22233d 30304a 434969 586081 818cac'),
 'milk':('lit','bc8c6a daac89 f0c7a1 f8dbbe ffead0 fff9e8'),
 'cotton':('cloth','65667b 84849a adaab3 cccbd2 e4e4e3 fff9ec'),
 'water':('glass','253757 394f7e 4775ae 63a4ce 96d1e9 c3ecf5'),
 'crust':('plain','773219 9c501f bc702c d99946 f1bc64 ffda87'),
 'toast':('plain','4f281b 763716 9b531e c98035 e2a945 f4c867'),
 'cheese':('plain','b46814 d88018 e8971e ffb72d ffcc3e ffe680')
}

def art():
    out={}
    def draw(key,mat,s):out[key]=sprite(s.split(),ramp(styles[mat][1]))
    draw('door','pecan','''
    44444444 30000002 30433402 30433302 30333302 30332302 30332302
    30333302 30323302 30333302 30222202 31111112 33333332
    ''')
    draw('drawer','pecan','''
    4444444444444444 3011111111111102 3044433343333302
    3033333233332302 3122222222222212 3333333333333332
    ''')
    draw('dials','enamel','''
    0000100000100000 2345432345432345 2222222222222222
    ''')
    draw('waterline','water','''
    455555555554 544444444443 454444444443 353332333332
    354333333332 353333333332 353333333332 343333333332
    333333333332 233333333332 123333333321 112222222211
    ''')
    draw('towels','cotton','''
    344545454443 435453435354 222232223222 354444554443
    435443453454 222232222222
    ''')
    draw('slice','crust','''
    .2333332. 255454552 254555542 254554552 .2455452.
    .2554542. .2455552. .2333332.
    ''')
    draw('done','toast','''
    .2333332. 244434442 243444342 244434442 .2334432.
    .2434342. .2444442. .2222222.
    ''')
    # Matte tile. One grout pixel belongs to each eight-pixel tile, including
    # the last tile at a join. Two adjacent cabinets never double that line.
    top=Image.new('RGB',(16,16))
    for x in range(16):
        for y in range(16):
            i,j=x%8,y%8
            color='#ae9489' if i==7 or j==7 else '#f5e4d3' if not i or not j else (
                '#ddc7b8' if i==6 or j==6 else ('#ead6c3' if (x//8+y//8)%2 else '#e5d1c1'))
            top.putpixel((x,y),tuple(bytes.fromhex(color[1:])))
    # Soft reflections run down the glazed doors. A recessed gasket separates
    # the two compartments. Keep the porcelain quieter than the cabinets.
    for key,palette in [('porcelain','847074 b99789 d6bdb1 ebd5c7 f3e1d2 fff2dd'),
                        ('blue_glaze','222438 333a59 475581 6374a0 8597ba b3c4de')]:
        pal=ramp(palette)
        im=Image.new('RGB',(16,16))
        for y in range(16):
            for x in range(16):
                tone=3
                if x in (2,3) or y==1:tone=4
                if x in (13,14) or y==14:tone=2
                if x==0 or y==0:tone=5 if x<13 else 4
                if x==15 or y==15:tone=1
                im.putpixel((x,y),pal[tone])
        out[key]=im
    out['tile']=top
    return out

room=Room('cream_kitchen',styles,art())
b=room.b
W,DARK,I,E,N='pecan','stain','ivory','enamel','navy'
OPEN=[dict(open=False),dict(open=True)]

def doors(y,h,open,z=0):
    for i in (0,1):
        x=i*8+.09
        turn=('y',(-1 if i else 1)*51,i*16,y,z+1) if open else None
        b(x,y,z,7.82,h,1.15,W,turn,faces={'north':'door'})
        b(6.1+i*2.46,y+h*.51,z-.65,1.34,1.34,.69,'steel',turn)

def carcass(y,h,overhead=False):
    z=5 if overhead else 0
    for x in (.03,14.95):b(x,y,z+1.15,1.02,h,14.85-z,W)
    for dy in (0,h-1):b(1.05,y+dy,z+1.15,13.9,1,14.85-z,W)
    b(1.05,y+1,15,13.9,h-2,1,DARK)
    b(1.05,y+h*.47,z+1.9,13.9,.8,13.1-z,DARK)

def upper(open):
    carcass(1,14,True);doors(1,14,open,5)

def counter(open,drawers=False):
    b(0,0,.9,16,1.3,15.1,DARK)
    carcass(1.3,12.7)
    if drawers:
        for i in range(2):
            z=-3 if i and open else 0
            y=1.35+i*6.3
            b(.1,y,z,15.8,6.22,1.15,W,faces={'north':'drawer'})
            b(6.65,y+2.45,z-.72,2.7,1.32,.75,'steel')
            if z:
                b(.4,y+.2,z+1.15,15.2,.62,4,DARK)
                for x in (.5,14.7):b(x,y+.82,z+1.15,.8,4,4,W)
    else:doors(1.3,12.7,open)
    b(0,14,0,16,2,16,I,faces={'up':'tile'})
    b(0,16,14.87,16,1.38,1.13,I)

def sink():
    b(0,0,.8,16,1.1,15.2,DARK)
    for x in (0,14.9):b(x,1.1,.8,1.1,12.9,15.2,W)
    b(1.1,1.1,15,13.8,12.9,1,DARK)
    for x in (2,8.32):
        b(x,1.1,2,5.6,2.62,8,'cotton',faces={'north':'towels'})
        b(x+.26,3.72,2.24,5.08,1.52,7,'cotton')
    b(.5,8.3,.6,15,1.7,15,I)
    b(0,10,0,16,6,1.6,I);b(0,10,12.7,16,6,3.3,I)
    for x in (0,14.4):b(x,10,1.6,1.6,6,11.1,I)
    b(6.9,10,6,2.2,.12,2,'steel')
    b(0,16,14.87,16,1.38,1.13,I)
    b(7.36,16,13.28,1.28,5.2,1.31,'steel')
    b(7.36,20.4,9.05,1.28,.81,4.23,'steel')
    b(7.36,19.39,9.05,1.28,1.02,1.24,'steel')
    for x in (4.91,10):b(x,16,13,1.1,1.42,1.13,'steel')

def stove(lit):
    b(0,0,.42,16,15,15.58,I)
    b(1,.92,.21,14,9,.22,'steel')
    b(1.64,1.58,.07,12.72,7.7,.16,I)
    b(2.46,2.25,-.03,11.08,4.45,.11,'amber' if lit else N,glow=9 if lit else 0)
    b(1.8,7.42,-1.1,12.4,1.2,1.19,W)
    for x in (2,5.4,8.8,12.2):b(x,11.3,-.13,1.8,1.8,.59,E)
    b(0,15,0,16,.42,16,N)
    for x in (4,12):
        for z in (4,12):
            b(x-2.3,15.42,z-2.3,4.6,.18,4.6,'amber' if lit else 'iron',glow=10 if lit else 0)
            for dx in (-2.5,1.95):b(x+dx,15.6,z-3,.55,.4,6,'steel')
            b(x-3,15.61,z-.3,6,.38,.6,'steel')

def kettle(heated):
    b(3.8,0,3.8,8.4,.66,8.4,N)
    b(3.45,.66,3.45,9.1,4.56,9.1,"blue_glaze")
    b(4.2,5.22,4.2,7.6,1.2,7.6,E)
    b(4.85,6.42,4.85,6.3,.68,6.3,'steel')
    b(7,7.1,7,2,1.16,2,W)
    turn=('z',31,3.74,2.4,8)
    b(2.05,1.75,6.79,2.42,5.55,2.42,E,turn,faces={'up':N})
    b(.62,6.25,6.84,2.37,.57,2.32,'steel' if not heated else W,turn)
    for z in (3.27,11.79):b(7.52,4.3,z,.96,7.76,.94,'steel')
    b(7.29,11.53,3.27,1.42,1.15,9.46,W)

def slice_of_bread(z,y,done):
    motif='done' if done else 'slice'
    b(4.28,y,z,7.44,6.7,1.21,'toast' if done else 'crust',faces={'north':motif,'south':motif})

def toaster(stage):
    hot=stage in (3,4);done=stage>=5
    for x in (2,12.3):
        for z in (4,10.7):b(x,0,z,1.7,.89,1.3,N)
    b(1.24,.89,3.35,13.52,5.78,9.3,"blue_glaze")
    b(1.24,6.67,3.83,13.52,.93,8.34,E)
    for i,z in enumerate((5.5,9.1)):
        b(2.88,7.6,z,10.24,.09,1.9,'amber' if hot else N,glow=7 if hot else 0)
        if stage and (i==0 or stage%2==0):slice_of_bread(z+.35,1.37 if hot else 5.17 if done else 3.64,done)
    b(.99,2.18,7.6,.28,3.89,.8,N)
    b(-.54,2.3 if hot else 5.3,6.61,1.59,.88,2.78,W)
    b(2.1,2.07,3.27,.7,.7,.1,'amber' if hot else N,glow=9 if hot else 0)

def press(stage):
    # 0 shut, 1 loaded, 2 toasting, 3 ready. Hinge stays at the back.
    opened=stage in (1,3)
    b(1.7,0,2,12.6,2.51,12,E)
    b(2.1,2.51,2.35,11.8,.49,11.3,N)
    b(2.25,2.85,12.91,11.5,1.09,1.18,'steel')
    if opened:
        m='toast' if stage==3 else 'crust'
        b(4,3,3.55,8,1.01,8,m)
        b(3.85,4.01,3.42,8.3,.56,8.25,'cheese')
        b(4,4.57,3.55,8,1.03,8,m,faces={'up':'grill' if stage==3 else 'bread'})
    turn=('x',57,8,3,13) if opened else None
    b(1.7,3,2,12.6,2.06,10.96,E,turn,faces={'down':N})
    b(2.62,5.06,2.92,10.76,.68,9.15,E,turn)
    b(6,5.74,5,4,.17,4,N,turn)
    b(7,5.91,6,2,.24,2,'amber' if stage==2 else W,turn,glow=10 if stage==2 else 0)
    for x in (.53,14.17):b(x,1.07,5,1.3,1.39,6,W)
    b(3,3.23,.73,10,1.29,1.3,W,turn)

def fridge(open,part):
    upper=part==1
    b(.34,0,3,15.32,16,12.97,"porcelain")
    b(1,1,2.91,14,14,.1,'cotton')
    for y in (4,9):b(1,y,2.78,14,.5,.14,'steel')
    turn=('y',-69,15.65,0,3) if open else None
    b(.34,.22,.74,15.32,15.56,2.28,I,turn)
    b(.76,.54,.36,14.48,14.92,.39,"porcelain",turn)
    b(1.67,3.55 if upper else 11.1,-.55,5.44,1.35,1.01,W,turn)
    if not upper:b(.34,0,.62,15.32,.41,2.37,'steel',turn)

def pendant(lit):
    b(5,15,5,6,1,6,DARK);b(7.33,8,7.33,1.34,7,1.34,'steel')
    b(.45,7.5,.45,15.1,1,15.1,W)
    b(1.65,8.5,1.65,12.7,.57,12.7,W)
    for y,w in ((2,12),(2.73,14),(6.85,13)):
        b(8-w/2,y,8-w/2,w,.73 if y!=2.73 else 4.12,w,'milk' if lit else I,glow=12 if lit else 0)

def cart():
    for x in (.53,14):
        for z in (.53,14):
            b(x,0,z,1.47,16,1.47,W)
            b(x-.04,0,z-.04,1.55,1.25,1.55,'steel')
    for y in (2,8,15):
        for i in range(5):b(1,y,1+2.8*i,14,1,2.53,W,grain='x')
    for x in (.75,14.25):
        for y in (3.53,5.84,9.6):b(x,y,2,1,1.27,12,DARK)

def mug(x,y,z,full=False):
    b(x,y,z,3.28,.59,3.28,I)
    for dx in (0,2.88):b(x+dx,y+.59,z,.4,3.04,3.28,I)
    for dz in (0,2.88):b(x+.4,y+.59,z+dz,2.48,3.04,.4,I)
    if full:b(x+.4,y+2.95,z+.4,2.48,.23,2.48,'water')
    b(x+4.14,y+.81,z+1.3,.54,2.38,.68,I)
    for h in (.81,2.65):b(x+3.25,y+h,z+1.3,.93,.54,.68,I)

def dispenser(level):
    b(.56,0,.67,14.88,1,14.65,E)
    b(2,1,9.68,12,6.7,4.5,N)
    for x in (1,13.55):b(x,1,3,1.45,6.7,7,E)
    b(.78,7.7,2,14.44,3.7,13,E)
    b(7.5,6.7,5,1.1,1,1.2,'steel')
    b(6.58,8.23,1.86,3,.9,.16,'water' if level else N)
    b(6,11.4,6.5,4,1.22,4,'steel')
    b(3,12.62,3.5,10,.97,10,'lens')
    if level:b(3,13.59,3.5,10,level*2.63,10,'waterline')
    if level<3:b(3,13.59+level*2.63,3.5,10,(3-level)*2.63,10,'cotton')
    b(3.55,21.48,4.05,8.9,.79,8.9,'lens')
    for i in range(4):b(.45,1+1.02*i,1,2.65,.97,2.65,'cotton')
    mug(9.9,1,1.09)

def piece(name,title,draw,pattern,**opts):
    mats=dict(W='jungle_planks',T='jungle_slab',S='stick',C='chest',G='glass',
        I='iron_ingot',R='redstone',K='quartz',B='blue_dye',L='lantern',H='white_terracotta',
        M='iron_nugget',O='jugcraft:kitchen_stove',X='snowball',F='brick')
    room.piece('milkglass_'+name,'Cream Kitchen '+title,draw,pattern,
        {k:mats[k] for k in sorted(set(pattern or '')-set('/ '))},**opts)

def build():
    room.paint.motifs['bread']=swatch('plain',ramp(styles['crust'][1]),9,9,4)
    im=swatch('plain',ramp(styles['toast'][1]),9,9,1)
    for x in (1,4,7):ImageDraw.Draw(im).line((x,1,x,7),'#74351e')
    room.paint.motifs['grill']=im
    piece('upper','Wall Cupboard',upper,'WWW/MCM/TTT',states=OPEN)
    piece('base','Tiled Cupboard',counter,'KKK/WCW/M M',states=OPEN)
    piece('drawers','Tiled Drawers',lambda open:counter(open,True),'KKK/MCM/WCW',states=OPEN)
    piece('sink','Towel Shelf Sink',sink,' M /KIK/WTW',hint='Fill a bucket, a glass bottle or a cream kitchen cup at the tap.')
    piece('range','Enamel Range',stove,'IMI/HOH/WTW',states=[dict(lit=v) for v in (False,True)],tool='pickaxe',
        hint='Light the hob and cook as on a Kitchen Stove. A kettle steams over a lit burner.')
    piece('kettle','Blue Kettle',kettle,' S /MIM/ B ',states=[dict(heated=v) for v in (False,True)],tool='pickaxe')
    piece('toaster','Two Slice Toaster',toaster,'M M/IBI/ R ',states=[dict(stage=i) for i in range(7)],tool='pickaxe',
        hint='Add one or two Bread Slices. Use an empty hand to start and collect. Sneak to unload before starting.')
    piece('press','Sandwich Press',press,'TBT/IMI/ R ',states=[dict(stage=i) for i in range(4)],tool='pickaxe',
        hint='Add a Cheese Sandwich. Use an empty hand to close the press. Take the grilled cheese when it opens.')
    piece('fridge','Icebox',fridge,'HXH/ICI/HCH',tool='pickaxe',
        states=[dict(open=o,part=i) for o in (False,True) for i in range(2)],master=dict(part='0'),whole=fridge_icon,
        hint='Open the freezer or the lower compartment separately. Both hold food and other supplies.')
    piece('pendant','Milk Glass Pendant',pendant,' M /WTW/GLG',states=[dict(lit=v) for v in (True,False)])
    piece('cart','Slatted Water Cart',cart,'STS/STS/MTM')
    piece('dispenser','Water Dispenser',dispenser,'GGG/IBI/M M',states=[dict(level=i) for i in range(4)],
        dims=(1,2,1),tool='pickaxe',icon=3,hint='Place empty. A water bucket fills the jug for three cups or bottles.')
    piece('cup','Ceramic Cup',lambda:mug(6,0,6),'F M/ F ',tool=None)
    piece('water','Cup of Water',lambda:mug(6,0,6,True),None,tool=None,
        hint='Fill a ceramic cup at a sink or dispenser. Place and use it to drink.')
    room.finish()
    tag(D/'tags/block/heat_sources.json',['jugcraft:milkglass_range'])

def fridge_icon():
    from christmas_fireside import move
    fridge(False,0)
    n=len(room.paint.elements)
    fridge(False,1)
    room.paint.elements[n:]=list(move(room.paint.elements[n:],0,16,0))

if __name__=='__main__':build()
