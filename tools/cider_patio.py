"""Cider patio. A shared joinery palette and individually cut gingham upholstery."""
from math import degrees,atan2,hypot,sin,cos
from PIL import Image,ImageDraw
from room_collection import Room
from furniture_paint import sprite,ramp

styles={
 'wood':('wood','462421 663323 894834 a96648 c3845c e5aa76'),
 'trim':('wood','492126 692e24 823e2a 985138 b56946 ce8757'),
 'mint':('wood','123b31 175942 247858 41a974 69c78e a0e3ac'),
 'darkmint':('wood','0e3229 194734 215941 277356 3c9062 5bb07d'),
 'stone':('metal','35343f 454650 595b62 737378 94939a bab5af'),
 'terra':('plain','602e23 773e28 995032 bb6743 d28350 f1a55f'),
 'white':('cloth','837466 9d938b bab1ac d8d1c7 ece8dc fff7ed'),
 'tomato':('glass','710f19 961720 b52c18 da4117 ee651b ff9e32'),
 'flour':('plain','aa723c c28e4f d9a75f e9c77e f6ddaa fff0ca'),
 'fire':('lit','892327 c83d13 e96614 ffaa24 ffd74e fff297')
}
def art():
    out={}
    # A woven check with seam shadows on cushions, unbroken repeats on tablecloths.
    for m,p in [('red','821c29 b62f33 dc4b44 ef8074 f4aaa0 ffe5d6'),('snow','877575 b39e97 ccbeb5 ded6ce f2e7da fff9ef')]:
        pal=ramp(p)
        for style,w,h in [('pad',12,12),('back',12,9),('roll',12,3),('full',32,16),('drop',32,5),('end',16,5),('run',11,16),('fringe',11,7)]:
            if m=='snow' and style not in ('pad','back','roll'):continue
            im=Image.new('RGBA',(w,h))
            for y in range(h):
                for x in range(w):
                    i=2+(x//2%2+y//2%2)*1
                    if i==4:i=5
                    if style in ('pad','back','roll'):
                        if min(x,y,w-1-x,h-1-y)==0:i-=1
                        if style!='roll' and (x==1 or y==1):i+=1
                        if style!='roll' and (x==w-2 or y==h-2):i-=1
                    if style in ('run','fringe') and x in (0,w-1):i=5
                    if style in ('drop','end','fringe'):
                        if y==h-2:i=5
                        if y==h-1:
                            if x%2:continue
                            i=4
                    im.putpixel((x,y),pal[max(0,min(5,i))])
            out[m+style]=im
    out['leaf']=sprite('...3. .5.42 3423. .2345 4234. .32.3 .2...'.split(),ramp('173221 234727 356229 50812d 74a139 a3c456'))
    out['herb']=sprite('..4.4.. 3.532.5 .442.42 543324. .231324 ..213.. ...1...'.split(),ramp('19351d 2d5221 467228 639431 8eb342 b8cd50'))
    out['checked']=sprite('44224422 44224422 22552255 22552255 44224422 44224422'.split(),ramp('695a55 887773 b9aaa1 d2c8c2 ded6cb f9f1df'))
    out['coals']=sprite('001001001 021310200 134423431 234553442'.split(),ramp(styles['fire'][1]))
    out['crust']=sprite('1233221 2322422 3243233 2323232 2232322 1233221'.split(),ramp(styles['flour'][1]))
    out['endgrain']=sprite('33222 24312 23132 21232 12111'.split(),ramp(styles['wood'][1]))
    out['board']=sprite('3333333333333333 2222212222222222 1222222222212222 2333333333333332 1222222222222221 1111111121111111 3333333333333333 2322222222222222 2122222111222222 1222222222222221 3333333333333333 2232222222222222 2122222222222112 1111111211111111 3333333333333333 1222222222222221'.split(),ramp(styles['wood'][1]))
    # The door rotates as one piece. Paint the diagonal brace in local door
    # coordinates so its grain, upper bevel and lower shadow follow it when open.
    from furniture_paint import swatch
    door=Image.new('RGBA',(15,13))
    for i in range(5):
        plank=swatch('wood',ramp(styles['mint'][1]),13,3,i).transpose(Image.Transpose.ROTATE_270)
        door.paste(plank,(3*i,0))
    for x in range(15):
        y=round(x*12/14)
        for dy,tone in [(-1,4),(0,2),(1,1)]:
            if 0<=y+dy<13:door.putpixel((x,y+dy),ramp(styles['darkmint'][1])[tone])
    out['braced']=door
    return out
room=Room('cider',styles,art())
b=room.b
def check(x,y,z,w,h,d,m,back=False,turn=None):
    faces={f:m+'roll' for f in ('north','south','east','west')}
    faces['up']=m+'pad'
    if back:faces['north']=faces['south']=m+'back'
    b(x,y,z,w,h,d,'white',turn,faces=faces)
def brace(x,y,X,Y,z,m='wood',w=1.7,d=1.7):
    b(x-w/2,y,z-d/2,w,hypot(X-x,Y-y),d,m,('z',-degrees(atan2(X-x,Y-y)),x,y,z))
def pergola(n):
    width=16*n
    for x,k in ((2,1),(width-2,-1)):
        for z in (2,14):
            b(x-1.5,0,z-1.5,3,42,3,'wood')
            b(x-1.9,0,z-1.9,3.8,6,3.8,'trim')
            for y in (1,6,36,41):b(x-2,y,z-2,4,1.4,4,'wood')
            brace(x,32,x+9*k,41,z,'trim',2.25,2.35)
            b(x-.45,33,z-1.61,.9,.9,.23,'brass')
        for z in (4.3,12.3):b(x+2*k-.36,5,z,.72,38,.72,'rope')
    for z in (1,13):b(0,40,z,width,3,2,'trim')
    for i in range(n*2+2):
        x=1+(width-2)*i/(n*2+1)
        b(x-1,42.3,-1.5,2,2.7,19,'wood',faces=dict(north='endgrain',south='endgrain'))
    b(3,4,2.8,width-6,2.1,11.6,'trim')
    b(3,6,13.3,width-6,7,1.3,'wood')
    for x in (3,width-4.4):b(x,6,2.8,1.4,5,11,'wood')
    w=(width-9)/n
    for i in range(n):
        x=4.5+i*w
        check(x,6.1,2.6,w-.06,2.34,10.7,'snow')
        check(x,8.43,10.3,w-.08,8.9,2.8,'snow',True,('x',9,x,8.43,10.3))
def post():
    b(6.5,0,6.5,3,47,3,'wood')
    b(6,0,6,4,6,4,'trim')
    for y in (6,42,46):b(6.15,y,6.15,3.7,1.2,3.7,'rope' if y==46 else 'trim')
def lights(lit):
    pts=[(-7,14.5),(4,13),(14,11),(24,10),(34,11),(44,13),(55,14.5)]
    for (x,y),(X,Y) in zip(pts,pts[1:]):brace(x,y,X,Y,8,'rope',.64,.64)
    for x,y in pts[1:-1]:
        b(x-.24,y-2,7.76,.48,2,.48,'bronze')
        b(x-2.05,y-3,5.95,4.1,1,4.1,'wood')
        b(x-1.75,y-7.7,6.25,3.5,4.7,3.5,'amber' if lit else 'lens',glow=14 if lit else 0)
        b(x-1.87,y-8.1,6.13,3.74,.4,3.74,'brass')
def legs(w,h):
    for x in (1,w-3):
        for z in (1,13):
            b(x,0,z,2,h,2,'wood');b(x-.13,1.6,z-.13,2.26,.83,2.26,'trim')
def bench(n):
    w=16*n;legs(w,6);b(.6,5,.6,w-1.2,1.5,14.8,'trim')
    for x in (1,w-2.4):
        for z in (1,5,9,13):b(x,6,z,1.4,6,1.4,'wood')
        b(x-.2,12,.6,1.8,1.35,14.8,'wood')
    b(1,6.5,14,w-2,9,1.4,'wood')
    for i in range(n):
        a=(w-5)/n;x=2.5+i*a
        check(x,6.5,.6,a-.05,2,13.4,'red')
        check(x,8.5,11.2,a-.05,7.42,2.45,'red',True,('x',6,x,8.5,11.2))
def chair(pad):
    legs(16,7.4)
    for z in range(4):b(1,7,1+z*3.46,14,1.34,3.4,'wood')
    turn=('x',10,8,8,13)
    for x in (1,13):b(x,7.8,13,2,13.8,1.55,'wood',turn)
    for y in (10,14,18.4):b(1.9,y,13.15,12.2,2.7,1.25,'wood',turn)
    if pad:b(2.1,8.34,1.35,11.8,1.3,11.7,'linen')
def dining(w):
    legs(w,15);b(.3,13,.3,w-.6,2,15.4,'trim')
    if w==32:
        b(0,15,0,w,1,16,'scarlet',faces=dict(up='redfull'))
        for z in (-.05,16):
            for x in (0,16):b(x,11,z,16,5,.05,'redend',only=['north','south'])
        for x in (-.05,w):b(x,11,0,.05,5,16,'redend',only=['east','west'])
    else:
        b(0,15,0,16,.93,16,'wood',faces=dict(up='board'))
        b(2.5,15.93,0,11,.07,16,'redrun')
        for z in (-.05,16):b(2.5,9,z,11,7,.05,'redfringe',only=['north','south'])
def napkins():
    b(4,0,6,8,1.1,4,'wood')
    for z in (6,9.2):b(4,1.1,z,8,2.6,.8,'wood')
    for i in range(4):b(4.6+i*.14,1.1,6.8+i*.58,6.34,5+i%2*.42,.55,'white',('z',i*3-5,8,2,8))
def prep(kind,open=False):
    # Edge-to-edge worktops run with the cabinets. Keep real gaps in the shelving.
    b(0,14.4,0,16,1.6,16,'wood',faces=dict(up='board'))
    b(.1,0,.3,15.8,1.5,15.6,'darkmint')
    for x in (.1,14.6):b(x,1.5,1.3,1.3,12.9,14.6,'mint')
    b(1.4,1.5,14.5,13.2,12.9,1.4,'darkmint')
    if kind=='cupboard':
        t=('y',-53,14.6,0,1.5) if open else None
        b(1.4,1.5,.54,13.2,12.8,1.35,'mint',t,faces=dict(north='braced'))
        if not open:brace(2,2,14,14,.2,'darkmint',1.35,.62)
        for y in (3,11):b(12.2,y,.01,3,.8,.56,'iron',t)
        b(2.4,7.1,-.26,1.15,1.15,1,'iron',t)
    elif kind=='drawers':
        for y in (1.55,8):
            z=-3 if open else .4
            b(1.4,y,z,13.2,6.36,1.4,'mint');b(6,y+2.6,z-.7,4,.9,.9,'iron')
            b(1.5,y,z+1.4,13,1,10,'cedar')
            for x in (1.6,13.35):b(x,y+1,z+1.4,1.05,4.7,10,'wood')
    elif kind=='woodbin':
        for i in range(3):
            for j in range(3-i):
                b(1.6+i*2.1+j*4.24,1.5+i*4.1,1+(j+i)%2*.8,4.07,4.07,11,'log',faces=dict(north='endgrain'))
    else:
        b(1.4,7,1,13.2,1.12,13.5,'mint')
        for y,x in ((1.5,6),(8.12,2)):
            for i in range(3):b(x,y+i*.66,3,7,.64,7,'white')
def oven(lit):
    b(1,0,1,14,1.5,14,'iron')
    for x in (1,12.5):b(x,1.5,1,2.5,7,14,'stone')
    b(3.5,1.5,11,9,7,4,'iron')
    b(3.5,1.5,10.9,9,3,.12,'coals' if lit else 'iron',glow=14 if lit else 0)
    b(3.5,1.5,1,9,.6,9.88,'bronze' if lit else 'iron')
    b(1,8.5,1,14,2,14,'stone');b(2,10.5,2,12,1.5,12,'iron')
    b(5,12,5,6,1,6,'bronze');b(6,13,6,4,3,4,'bronze')
def flue():
    b(6,0,6,4,13,4,'bronze');b(5.5,11,5.5,5,1.5,5,'iron')
    for x in (5.7,9.6):b(x,12,6,.7,3,4,'iron')
    b(4.5,15,4.5,7,1,7,'stone')

def board():
    b(1,0,2,12,.9,12,'wood')
    for x,z in [(2,3),(3,12),(10,11),(2,6),(11,5)]:b(x,.9,z,.8,.08,.76,'white')
    b(4,.9,4,6,.8,8,'flour',faces=dict(up='crust'))
    for x in (3,10):b(x,.9,5,1,.8,6,'flour')
    b(5,1.7,6,4,.54,4,'flour')
    b(12.4,.92,3,1,1,12,'wood',('y',-12,12.9,1,9))
    b(11.05,1.9,1,4.2,.36,4.8,'honey',('y',-12,12.9,1,9))
def rack():
    b(1,0,3,14,1.1,10,'wood')
    for x in (1,14):b(x,1,3,1,3,10,'trim')
    for i in range(3):
        x=2.3+i*3.98
        turn=('x',32,x,1.1,6)
        b(x,1,5,3.45,5.45,2.42,'scarlet' if i!=1 else 'linen',turn)
        b(x,6.45,5,3.45,1.33,2.42,'flour',turn)
    b(2,1,3,12,1.5,.9,'wood')
def rail():
    b(0,14,12,32,1.4,1.4,'wood')
    for x in (1,30):b(x,13.8,12,.9,1.8,4,'iron')
    for x in (4,12,19,27):
        b(x-.32,11.4,11.5,.64,4,.65,'iron')
        b(x-.32,11.4,12,.64,.65,1.8,'iron')
        b(x-.32,14.9,12,.64,.65,1.8,'iron')
    b(1.2,2,9,5.6,4.4,5.6,'reed')
    for x,k in ((2,1),(6,-1)):brace(x,6,4,12,11.8,'rope',.52,.5)
    for x,z in ((2.8,10.8),(5.6,11.2),(4,13)):b(x-.97,6.4,z-1,1.94,1.8,2,'tomato')
    b(11.54,4,11.32,.92,8,1,'trim');b(10.6,2.8,10.5,2.8,1.6,2.6,'stone')
    b(16.4,3,11,5.2,8.6,1.1,'checked',('z',-9,19,11.5,11))
    b(26.4,8,11,1.2,3.5,1,'honey');b(24.4,2,11,5.2,6,1,'honey')
def crates():
    for y in (0,7):
        b(1,y,2,14,1,12,'wood')
        for x in (1,14):b(x,y+1,2,1,6,12,'trim')
        for z in (2,13):b(2,y+1,z,12,1.32,1,'wood')
        for j in range(3):
            x=2.6+j*3.7
            b(x,y+1,4,3.2,3,7,'scarlet' if j==1 else 'honey')
            b(x,y+3.97,4,3.2,1,7,'flour')
    b(1,14,2,14,1,12,'wood')
def plant(kind):
    tall=kind=='vine'
    m=dict(vine='wood',pot='terra',urn='stone')[kind]
    b(2,0,2,12,1.2,12,m);b(3,1.2,3,10,5.2,10,m)
    b(2,6.4,2,12,1.5,12,m);b(3,7.9,3,10,.14,10,'log')
    if tall:
        b(7.6,8,7.6,.8,22,.8,'wood')
        for i in range(5):
            k=(-1)**i;y=9+3.8*i
            brace(8,y,8+k*4,y+2,8,'moss',.65,.65)
            b(6.62+k*4,y,6,2.76,2.6,2.8,'tomato')
            b(7.52+k*4,y+2.6,7,.96,.58,1,'moss')
            for angle in (12,99):
                b(4+k*3,y+1,8,8,6,.02,'leaf',('y',angle+i*17,8+k*3,y,8),only=['north','south'])
    for i in range(9):
        a=i*2.4;r=0 if i==0 else 4.1
        x,z=8+r*cos(a),8+r*sin(a)
        for k in (0,90):
            b(x-3.3,7.88,z,6.6,4.9+i%3,.02,'herb',('y',k+i*31,x,8,z),only=['north','south'])
def tools():
    b(1,25,12,14,3,4,'wood')
    for x in (4,12):
        b(x-.5,7,10,1,17,1,'steel')
        b(x-.8,22,9.7,1.6,6,1.6,'honey')
        b(x-.75,24,10,1.5,1.5,3,'iron')
    b(1,1,10,6,6.1,.6,'stone')
    b(10.8,1,9.5,2.4,6.1,2,'wood')
    for y in (1.3,2.7,4.1,5.5):b(10.5,y,8.25,3,.86,1.25,'reed')

def add(name,title,fn,pattern,**kw):
    keys=dict(W='white_wool',R='red_wool',A='acacia_planks',S='stick',T='string',G='green_dye',
        L='lantern',B='brick',F='furnace',I='iron_ingot',N='iron_nugget',C='copper_ingot',H='wheat',
        P='paper',D='red_dye',E='oak_leaves',Q='stone',O='oak_log',M='lime_dye',U='bowl',K='barrel')
    room.piece('cider_'+name,title,fn,pattern,{k:keys[k] for k in pattern if k in keys},**kw)
opened=[dict(open=False),dict(open=True)]
lit=[dict(lit=True),dict(lit=False)]
for n in (2,3):
    add('arbor'+str(n),'Cedar Pergola Swing ('+str(n)+' seats)',lambda:pergola(n),
        'AAA/T T/'+('AWA' if n==2 else 'WWW'),dims=(n,3,1))
add('post','Patio Lantern Post',post,' T / A / O ',dims=(1,3,1),hint='Leave three spaces between posts. Use a lantern string on the side of the top section.')
add('lights','Hanging Patio Lanterns',lights,'TTT/LLL',dims=(3,1,1),states=lit,hint='Place against the top side of a post to span three spaces. Use any lamp to switch the whole string.')
add('seat','Gingham Patio Chair',lambda:bench(1),' R /ARA/S S')
add('bench','Gingham Patio Banquette',lambda:bench(2),'RRR/ARA/S S',dims=(2,1,1))
add('chair','Slatted Patio Chair',lambda:chair(False),'  A/ASA/S S',dims=(1,2,1))
add('pad','Padded Patio Chair',lambda:chair(True),'  A/WA /S S',dims=(1,2,1))
add('picnic','Gingham Picnic Table',lambda:dining(32),'RWR/AAA/S S',dims=(2,1,1))
add('runner','Gingham Runner Table',lambda:dining(16),' R /AAA/S S')
add('napkins','Folded Napkin Caddy',napkins,'PPP/ A ')
for kind,title,row in [('cupboard','Cupboard','AKA'),('drawers','Drawers','NKN'),('shelves','Shelves','S S'),('woodbin','Log Cubby','OOO')]:
    storage=kind in ('cupboard','drawers')
    add(kind,'Mint Patio '+title,lambda open=False:prep(kind,open),'AAA/'+row+'/GMG',states=opened if storage else None)
add('oven','Patio Pizza Oven',oven,' C /BFB/III',states=lit,icon=1,tool='pickaxe',
    hint='Uses household oven recipes and fuel. Add a copper flue on top for a taller chimney.')
add('flue','Capped Pizza Oven Flue',flue,' I / C / C ',tool='pickaxe')
add('board','Floured Pizza Board',board,' HS/AAA')
add('rack','Tilted Serving Rack',rack,'RWH/ASA')
add('rail','Outdoor Prep Rail',rail,'AAA/NNT/UWI',dims=(2,1,1))
add('crates','Patio Provision Crates',crates,'AHA/ADA/AAA')
add('urn','Stone Herb Planter',lambda:plant('urn'),' E /Q Q/ Q ',tool='pickaxe')
add('pot','Terracotta Herb Planter',lambda:plant('pot'),' E /B B/ B ',tool='pickaxe')
add('vine','Boxed Tomato Vine',lambda:plant('vine'),' ES/ DE/AAA',dims=(1,2,1))
add('tools','Pizza Peel and Oven Brush',tools,'ANA/S S/I H',dims=(1,2,1))
room.finish()
