"""Jugcraft winter pageant. Joint space uses Y down and the face looks toward negative Z.
All inventory models are derived from the same geometry that players wear.
"""
from math import ceil
from functools import lru_cache
import json
from PIL import Image
from christmas_fireside import furnishing_recipe,A,D,N,R,save,move,box
from festival_mesh import Mesh,rgb,mix

P={
'berry':'ed4542 c52428 82192b','velvet':'b42c32 891a2b 571626','red':'ff7060 e9302f b21523',
'gold':'ffed73 fcc037 d07719','honey':'ffd34f d98417 a44311','lemon':'ffffb2 ffec79 f8ae2c',
'white':'fffefa f6f4ef d3d4df','cream':'fffce8 f4e6be cca57b','snow':'faffff e4f6ff b2d5ed',
'ice':'f8ffff c7ebff 88bad9','shade':'daedff a2c8e3 7296bd','coal':'444954 272834 11131e',
'boots':'4b3032 351f22 25131d','bark':'a16840 65402c 402821','brown':'bd7950 925433 62311f',
'fur':'d18a4a ac6533 703c24','tan':'f2c38a cd9360 9d653e','ear':'ffc48e e89673 b8614b',
'iris':'98e4ff 4697d3 184676','nose':'ff5659 e51327 9f0b23','carrot':'ffaf44 f27422 b73c12',
'pine':'4c9c49 268247 175134','leaf':'abcf3c 7caa23 417124','green':'659634 477128 305222',
'blue':'528edd 336eaf 1c4586','denim':'3970aa 234c86 122954','skin':'ffddad f5ba88 d17b54',
'rose':'ff9294 e9696d ba464d','silver':'eef9ff b4cbd9 8093a8','glow':'fffed4 fff5a1 f9c046'}
ID='festive_wardrobe'
M=Mesh(P,512)
G={}
def part(name):
    global current
    current=name;M.part(name);G[name]=[]
@lru_cache(None)
def stitch(piece,mat):
    """Weave the larger panels directly into the skin, with no extra moving cubes."""
    hi,base,lo=map(rgb,P[mat].split())
    def paint(face,u,v,w,h):
        if face=='top':return mix(hi,base,.35 if (u//2+v//3)%3 else .62)
        if face=='bottom':return lo
        edge=min(u,w-1-u)
        color=mix(base,lo,.13*(v/h)+(.32 if edge==0 else 0))
        if piece=='rednose_jumper':
            # A band of knitted snow stars around the jumper, below the bow.
            width=10 if w>=10 else 6
            x=min(u,width-1-u)
            if v in (4,10):return rgb('f7c668') if u%2 else lo
            if 5<=v<=9 and ('....*','.*.**','..*.*','.*.**','....*')[v-5][x+(10-width)//2]=='*':
                return rgb('ffeacf')
        elif piece.startswith('rednose_jumper_'):
            if v in (5,7):return rgb('ffd570') if u%2 else lo
            if v==6 and u%2==0:return rgb('ffeacf')
        elif mat=='blue':
            if v in (0,h-2) or (edge==1 and v%2==0):return mix(base,hi,.52)
            if v==h-1:return lo
        elif mat=='snow':
            if v>=h-2+(u%3==0):return rgb('c5e2f2')
            if (u+v*3)%17==0:return rgb('d0e9f7')
        elif mat in ('brown','fur','bark','tan','white','cream'):
            fringe=(0,1,2,1,2,0,1)[u%7]
            if v==h-1-fringe:return mix(lo,base,.56)
            if v==fringe or (u+v*3)%13==0:return mix(hi,base,.36)
        elif mat in ('berry','velvet','red','green','pine','leaf'):
            if edge==1 and v<h-1:return mix(hi,base,.54)
            if v==h-1 or (edge<3 and v==h-2-edge):return mix(lo,base,.39)
            if v==1 or (u//3+v//2)%5==1:return mix(hi,base,.72)
        elif mat in ('gold','honey','silver'):
            return (hi,base,mix(lo,base,.53),base,mix(hi,base,.3))[int(5*v/h)]
        return color
    return paint

def b(mat,x,y,z,w,h,d):
    assert min(w,h,d)>0
    size=list(map(ceil,(w,h,d)))
    inf=[round((a-b)/2,5) for a,b in zip((w,h,d),size)]
    knit=current.startswith('rednose_jumper') and mat=='berry' and h>5
    material=stitch(current if knit else '',mat) if max(size)>=3 else mat
    M.add(material,x+inf[0],y+inf[1],z+inf[2],*size)
    M.current[-1]['inflate']=inf
    G[current].append((mat,x,y,z,w,h,d,M.current[-1]['uv'],size))
def center(mat,y,w,h,d,z=0):b(mat,-w/2,y,z-d/2,w,h,d)
def furband(y,w,d):
    center('white',y,w,1.8,d)
    for i in range(5):
        for sign in (-1,1):
            b('snow',-w/2+i*(w-1.6)/4,y+1.51,sign*(d/2-.4)-.43,1.6,.45+.23*(i%2),.86)
def cap(y,size):
    furband(y,size,size)
    center('berry',y-2.5,size-.5,2.5,size-.6)
    b('red',-size*.42,y-4.2,-size*.36,size*.8,1.7,size*.77)
    b('berry',-size*.15,y-5.25,-size*.2,size*.63,1.05,size*.55)
    b('berry',size*.38,y-4.85,-.9,2.35,1.8,3.1)
    b('velvet',size*.54,y-3.4,-.56,1.52,2,2.21)
    b('white',size*.54-.55,y-1.4,-.93,2.66,2.5,2.96)
    b('snow',size*.54,y+.96,-.42,1.5,.45,1.86)
def hood(mat):
    center(mat,-12,10,4.6,10)
    b(mat,-5,-7.4,4.45,10,7.9,.55)
    for s in (-1,1):
        x=4.45 if s>0 else -5
        b(mat,x,-7.4,-5,.55,7.9,9.45)
        b(mat,3.89 if s>0 else -4.96,-7.4,-5.04,1.07,7.9,.57)
def reindeer():
    part('rednose_hood');hood('brown')
    center('fur',-12.54,8,.55,8)
    for s in (-1,1):
        x=3.32*s
        b('white',x-.98,-10.32,-5.06,1.96,1.68,.12)
        b('iris',x-.63,-10.31,-5.14,1.26,1.35,.13)
        b('coal',x-.37,-10.27,-5.22,.74,1.02,.13)
        b('white',x-.4,-10.23,-5.31,.32,.33,.1)
        b('bark',x-1.03,-10.86,-5.18,2.06,.55,.22)
        for i in range(3):
            x=s*(5.6+i*1.12)
            b('fur',x-.76,-6.35-i*.57,-.95,1.52,2.22-i*.26,2)
            b('ear',x-.63,-6.02-i*.57,-1,1.26,1.32-i*.22,.11)
        # Two swept beams, brow tines and paired forks. A dark cord carries little ivory bulbs.
        for x,y,w,h in [(4,-13,1.6,2),(5.25,-14,1.6,2),(6.6,-15.1,1.5,2.35),
                         (7.85,-16.7,1.45,3),(8.9,-19.3,1.5,4),(8.25,-20.2,1.35,1.5),
                         (7.45,-20.75,1.15,1.26),(5.5,-16.3,1,2.6),(4.96,-17.1,1,.98),
                         (9.76,-17.2,1.1,1.2),(10.5,-18.45,.91,2.14)]:
            b('bark' if y>-16 else 'brown',s*x-w/2,y,-.52,w,h,1.27)
        for i in range(9):
            x=s*(5+i*.5);y=-12.1+[0,.6,1,1.4,1.65,1.4,.75,-.2,-1.6][i]
            b('coal',x-.34,y,-.9,.68,.8 if i<7 else 1.65,.36)
            if i in (1,4,6,8):b('glow',x-.46,y+.64,-1.21,.92,1.13,.96)
    center('tan',-9.95,4,2.45,1,-5.45)
    center('nose',-10.26,2.42,2.36,1.8,-6.7)
    b('rose',-.85,-10.02,-7.65,.64,.48,.08)
def snowman():
    part('frosty_hood');hood('snow');cap(-12.9,10.9)
    for s in (-1,1):
        b('coal',s*2.5-.64,-10.65,-5.23,1.28,1.77,.29)
        for i in range(4):b('bark',s*(5.45+i*.95)-.6,-5.4-i*.94,0,1.2,1.73,1.32)
        b('brown',s*7-.43,-8.86,.15,.86,2.13,.92)
    for i in range(3):
        width=2.02-i*.49
        b('carrot' if i!=1 else 'honey',-width/2,-9.8+i*.24,-6.78-i*1.7,width,width,1.8)
    part('frosty_suit')
    center('snow',-.34,10.1,12.1,7.8)
    for x in (-3.9,2.7):b('tan',x,-.54,-4.18,1.2,2.42,8.36)
    for y in (2.45,7.36):b('coal',-.92,y,-4.54,1.84,1.84,.7)
    for seated in (False,True):
        part('frosty_suit_'+('lap' if seated else 'skirt'))
        h=3.45 if seated else 9.3
        center('snow',10.7,12.1,h,10.2)
        center('ice',10.7+h-.36,12.14,.36,10.24)
        for y in ([11.4] if seated else [12.3,16.4]):b('coal',-.92,y,-5.76,1.84,1.84,.72)
def star(x,y,z):
    for i,(w,h) in enumerate(((.85,4.3),(2.1,2.6),(4.45,.88))):
        b('lemon' if i==2 else 'gold',x-w/2,y-h/2,z-i*.035,w,h,.44)
def hats():
    part('folded_santa_cap');cap(-9.11,10.22)
    part('parcel_bow_hat');center('berry',-8.6,9.9,1.8,9.9)
    center('gold',-8.65,2.15,1.9,10)
    for s in (-1,1):
        for i,(x,y,w,h) in enumerate([(2,-10,3,1.5),(4.1,-11.8,1.6,3.3),(3,-12.5,2.3,1.5),(1.8,-11.5,1.4,1.9)]):
            b('red' if i%2 else 'berry',s*x-w/2,y,-2,w,h,4)
    center('gold',-11,2.6,2.4,4.3);star(0,-8.45,-5.31)
    part('jingle_crown');center('honey',-8.32,10,1.58,10)
    center('gold',-7.42,10.15,.69,10.15);center('velvet',-10.11,9.6,1.8,9.6)
    center('red',-11.5,8,1.4,8);center('berry',-13,5,1.5,5)
    center('gold',-14.45,1.95,1.5,1.95)
    for x,z in ((-4,-4),(4,-4),(-4,4),(4,4),(0,-4.7)):
        b('gold',x-.69,-9,z-.69,1.38,1.48,1.38);b('honey',x-.82,-7.73,z-.82,1.64,.5,1.64)
        b('coal',x-.21,-7.36,z-.86,.42,.29,.33)
def outfits():
    part('rednose_jumper');center('berry',-.24,9.1,12.63,5.14)
    center('velvet',11,9.18,1.4,5.22);center('honey',0,9.18,1.04,5.22)
    for s in (-1,1):
        b('gold',s*2.26-1.2,-.53,-3.7,2.4,2.89,1.14)
        b('lemon',s*1.12-.55,.05,-3.67,1.1,1.8,1)
    b('honey',-.84,.02,-4,1.68,1.92,1.51)
    part('workshop_bib');center('leaf',-.25,9,12.5,5.12)
    center('blue',4,9.12,8.32,5.2)
    for x in (-3.47,2.1):
        b('blue',x,-.32,-2.62,1.37,4.54,5.24);b('gold',x+.32,3.77,-2.74,.73,.73,.14)
    b('denim',-2,6,-2.71,4,3,.15);b('blue',-1.8,6.3,-2.78,3.6,2.5,.08)
    part('parcel_costume');center('velvet',.5,12,11.45,10)
    center('berry',.2,12.3,2.84,10.3);center('gold',.1,2.55,11.95,10.45)
    center('honey',5,12.09,2.2,10.08);star(0,6,-5.57)
    part('parade_drum')
    for i in range(9):
        for sign in (-1,1):b('boots',-4+i,-.12+i,sign*2.43-.21,1.43,1.46,.45)
    center('berry',7.3,10,7,5,-5.2)
    for y in (7.1,13.7):center('gold',y,10.32,.89,5.32,-5.2)
    center('cream',7,9.64,.15,4.7,-5.2)
    for x in (-4.7,-2.5,0,2.5,4.7):b('honey',x-.18,7.9,-7.8,.36,5.8,.16)
    for side,s in [('left',1),('right',-1)]:
        for name,mat in [('rednose_jumper','berry'),('frosty_suit','berry'),('workshop_bib','leaf')]:
            part(name+'_'+side);x=s*.87
            b(mat,x-2.45,-2.45,-2.45,4.9,8.8,4.9)
            b('green' if mat=='leaf' else 'white',x-2.47,6.32,-2.47,4.94,1.04,4.94)
        for name,mat in [('rednose_trousers','tan'),('workshop_overalls','blue')]:
            part(name+'_'+side)
            b(mat,-2.19+s*.15,-.1,-2.32,4.38,9.7,4.64)
            b('red' if mat=='tan' else 'boots',-2.2+s*.15,9,-2.96,4.4,2.82,5.31)
            b('cream',-2.23+s*.15,11.74,-3,4.46,.39,5.39)
            if mat=='tan':b('white',-.8,9.52,-3.04,1.6,1.02,.12)

def parcel(x,y,z,w,h,d):
    b('berry',x,y,z,w,h,d)
    b('gold',x+w*.38,y-.04,z-.05,w*.24,h+.08,d+.1)
    b('gold',x-.04,y+h*.35,z-.04,w+.08,h*.24,d+.08)
    for s in (-1,1):
        b('honey',x+w*.5+s*w*.16-w*.1,y-.67,z+d*.4,w*.2,.65,d*.2)
def miniatures():
    # Tabletop pieces use a local floor at zero and the same downwards Y as the wearable joints.
    part('gold_ribbon_parcel');parcel(-5,-7,-5,10,7,10)
    part('little_elf_bearer')
    for x in (-2,1):
        b('boots',x,-1,1,1.55,1,3.15)
        for i in range(5):b('cream' if i%2 else 'berry',x,-1.65-i*.65,2,1.5,.65,1.6)
    b('pine',-2.65,-9,1,5.3,5,4.25)
    b('skin',-2.65,-13,.55,5.3,4,5)
    b('brown',-2.7,-12.9,4,5.4,3,1.6)
    b('red',-3.12,-13.66,.27,6.24,1.14,5.53)
    b('leaf',-2.82,-15,.5,5.64,1.34,5)
    b('green',-1.5,-15.94,1,4.9,.94,4)
    b('gold',3,-15.14,2,1,1,1)
    for s in (-1,1):
        b('coal',s*1.34-.26,-11.49,.4,.53,1.17,.18)
        b('ear',s*3-.54,-11,2,1.08,1.2,1.4)
        b('pine',s*3-.62,-8.98,-.7,1.24,2,3.7)
    b('berry',-4.4,-8.21,-7,8.8,6.7,7.6)
    b('gold',-1,-8.22,-7.06,2,6.74,7.72)
    b('gold',-4.46,-5.95,-7.05,8.92,1.6,7.71)
    # A bright opening inside the raised rim, with four floating sparks.
    b('glow',-3.88,-8.28,-6.5,7.76,.1,6.6)
    for x in (-4.4,3.86):b('red',x,-8.48,-7,.54,.27,7.6)
    for z in (-7,.1):b('red',-3.86,-8.48,z,7.72,.27,.5)
    for x,y in [(-2.9,-9.5),(-1.7,-10.2),(1.8,-9.6),(2.7,-10.6)]:
        b('glow',x,y,-3,.28,.77,.28);b('lemon',x-.21,y+.23,-3,.7,.26,.28)
    part('pocket_santa_sleigh')
    for x in (-4.45,3.6):
        b('gold',x,-.7,-6,.85,.7,13)
        for z in (-3,4):b('honey',x,-2.25,z,.85,1.55,.72)
        for i in range(3):b('gold',x,-1.24-i*.65,-6.6-i*.44,.85,.77,1)
        b('lemon',x,-3.23,-7.5,.85,.7,1.64)
        b('gold',x,-2.91,-6.2,.85,.82,.48)
        b('red',x,-4.73,-4.7,.85,2.76,11)
        b('gold',x,-5.11,-4.7,.85,.39,11)
        for i in range(3):
            b('berry',x,-5.7-i*.62,3+i,.85,1.1,3-i)
            b('gold',x,-5.97-i*.62,3+i,.85,.33,1)
    b('velvet',-3.62,-3,-4.7,7.24,1,11)
    b('red',-3.62,-7,5.7,7.24,4.1,.64)
    b('gold',-3.65,-7.36,5.64,7.3,.4,.75)
    b('berry',-2.48,-8.2,.4,4.96,5.2,4.5)
    for x in (-2, .4):b('boots',x,-4.5,-2.4,1.6,1.5,3)
    b('skin',-2.43,-11.93,-.04,4.86,3.94,4.9)
    b('white',-2.51,-11.62,3.63,5.02,3.96,1.31)
    for s in (-1,1):
        x=s*1.23
        b('silver',x-.84,-10.79,-.22,1.68,1.35,.24)
        b('ice',x-.6,-10.58,-.31,1.2,.95,.12)
        b('coal',x-.19,-10.53,-.39,.38,.63,.1)
        b('white',x-.96,-9.34,-.55,1.92,1.89,.7)
        b('snow',x-.68,-8.25,-.67,1.36,1.48,.8)
        b('berry',s*2.94-.69,-8.19,-1.1,1.38,1.55,4.5)
        b('cream',s*2.94-.7,-8.18,-1.7,1.4,1.55,.6)
        b('pine',s*2.94-.64,-8.16,-2.6,1.28,1.49,.9)
    b('silver',-.43,-10.28,-.22,.86,.18,.2)
    b('ear',-.55,-9.91,-.8,1.1,.86,.8)
    b('white',-1,-8.93,-.86,2,2.91,1);b('snow',-.55,-6.02,-.76,1.1,.67,.9)
    b('white',-2.81,-12.35,-.36,5.62,1.04,5.55)
    b('red',-2.55,-13.8,-.12,5.1,1.45,5.1)
    b('berry',-1.35,-15,.5,4.36,1.2,4);b('cream',2.6,-14.1,1.8,1.35,1.33,1.35)
    part('ice_bow_candy_cane')
    for i in range(9):center('red' if i%2==0 else 'white',-2*i,2,2,2)
    b('white',-1,-18, -1,3,2,2);b('red',2,-18,-1,2,2,2)
    b('white',4,-18,-1,2,2,2);b('red',4,-16,-1,2,2,2);b('white',4,-14,-1,2,2,2)
    for s in (-1,1):
        for x,y,w,h in [(.8,-10,1,1.6),(1.6,-11,1.1,.94),(2.5,-10.3,.8,1.75),(1.7,-8.85,1,.78)]:
            b('ice',s*x-w/2,y,-1.91,w,h,.88)
        for i in range(6):b('snow',s*(.7+i*.25)-.47,-8.53+i*.75,-1.79,.94,.81,.41)
    b('white',-.71,-10,-2.11,1.42,1.55,1.23)

items={
 'rednose_hood':('Rednose Reindeer Hood','L L/BRB/ B '),
 'rednose_jumper':('Rednose Bow Jumper','RGR/RRR/ R '),
 'rednose_trousers':('Rednose Trousers and Shoes','TTT/T T/R R'),
 'parcel_bow_hat':('Golden Parcel Bow','R R/RGR/ G '),
 'parcel_costume':('Wrapped Present Costume','RGR/GSG/RGR'),
 'jingle_crown':('Jingle Bell Crown',' G /GRG/YGY'),
 'folded_santa_cap':('Floppy Santa Cap',' RR/R R/WWW'),
 'workshop_bib':('Workshop Overalls Bib','VDV/VDV/ D '),
 'workshop_overalls':('Workshop Overall Legs','DDD/D D/K K'),
 'parade_drum':('Wearable Parade Drum','S S/GWG/GRG'),
 'frosty_hood':('Frosty Snowman Hood','WRW/KCK/S S'),
 'frosty_suit':('Frosty Snowman Suit','S S/WKW/WKW'),
 'ice_bow_candy_cane':('Ice Bow Candy Cane','WRW/RI /W  '),
 'pocket_santa_sleigh':('Pocket Santa Sleigh',' RW/PSP/G G'),
 'little_elf_bearer':('Little Elf Gift Bearer',' V /RLR/ P '),
 'gold_ribbon_parcel':('Gold Ribbon Parcel',' G /GRG/ G ')}
materials=dict(L='stick',B='brown_wool',R='red_wool',G='gold_nugget',T='brown_terracotta',
               S='leather',Y='yellow_wool',W='white_wool',V='lime_wool',D='blue_wool',K='black_wool',
               C='carrot',I='light_blue_wool',P='spruce_slab')
props={'pocket_santa_sleigh','little_elf_bearer','gold_ribbon_parcel'}
def model(name,parts,placed=False):
    from christmas_fireside import move
    es=[]
    for key,dx,dy in parts:
        for mat,x,y,z,w,h,d,(u,v),(W,H,Dp) in G[key]:
            # Placed props look north. Held and GUI models face south.
            X=(8-x-w if placed else x+dx);Z=(8+z if placed else -z-d)
            e=box(X,-y-h-dy,Z,X+w,-y-dy,Z+d,'tailoring',glow=14 if mat=='glow' else 0)
            # Use the actual painted skin on the item and the three tabletop toys.
            front,back,right,left=('north','south','west','east') if placed else ('south','north','east','west')
            rects={front:(u+Dp,v+Dp,W,H),right:(u+Dp+W,v+Dp,Dp,H),
                   back:(u+2*Dp+W,v+Dp,W,H),left:(u,v+Dp,Dp,H),
                   'up':(u+Dp,v,W,Dp),'down':(u+Dp+W,v,W,Dp)}
            for side,(a,b,c,d1) in rects.items():
                e['faces'][side]['uv']=[16*n/M.atlas.size[i%2] for i,n in enumerate((a,b,a+c,b+d1))]
                if placed and side in ('up','down'):e['faces'][side]['rotation']=180
            es.append(e)
    tex=dict(tailoring=N+'block/pageant/tailoring',particle=N+'block/pageant/berry')
    data=dict(parent='minecraft:block/block',textures=tex,elements=es)
    if not placed:
        lo=[min(e['from'][i] for e in es) for i in range(3)]
        hi=[max(e['to'][i] for e in es) for i in range(3)]
        k=15/max(b-a for a,b in zip(lo,hi))
        data['elements']=list(move(es,*[8-k*(a+b)/2 for a,b in zip(lo,hi)],k))
        data['display']=dict(gui=dict(rotation=[16,-25,0],translation=[0,0,0],scale=[.93]*3))
        if name=='ice_bow_candy_cane':
            for hand in ('right','left'):
                data['display']['thirdperson_'+hand+'hand']=dict(rotation=[78,0,0],translation=[2.3,2,3],scale=[1.32]*3)
                data['display']['firstperson_'+hand+'hand']=dict(rotation=[0,24,0],translation=[1,2,0],scale=[.8]*3)
    path=('block/pageant/' if placed else 'item/')+name
    save(A/'models'/(path+'.json'),data,True)
    return N+path
def generate():
    reindeer();snowman();hats();outfits()
    M.save(ID)
    miniatures()
    folder=A/'textures/block/pageant';folder.mkdir(parents=True,exist_ok=True)
    M.atlas.save(folder/'tailoring.png')
    for mat,row in P.items():
        bright,mid,low=map(rgb,row.split())
        im=Image.new('RGB',(16,16))
        for y in range(16):
            for x in range(16):
                k=(x*7+y*5+x*y)%19
                im.putpixel((x,y),tuple(round(.84*a+.16*b) for a,b in zip(mid,bright if k<9 else low)))
        im.save(folder/(mat+'.png'))
    en=A/'lang/en_us.json';lang=json.loads(en.read_text(encoding='utf8'))
    for name,(title,pattern) in items.items():
        parts=[(name,0,0)] if name in G else []
        if name+'_left' in G:
            x,y=(5,2) if parts else (2,0)
            parts.extend([(name+'_left',x,y),(name+'_right',-x,y)])
        if name+'_skirt' in G:parts.append((name+'_skirt',0,0))
        save(A/'items'/(name+'.json'),dict(model=dict(type='minecraft:model',model=model(name,parts))))
        group='item'
        if name in props:
            group='block';path=model(name,parts,True)
            save(A/'blockstates'/(name+'.json'),dict(variants={'facing='+f:dict(model=path,y=i*90) for i,f in enumerate(('north','east','south','west'))}))
            save(D/'loot_table/blocks'/(name+'.json'),dict(type='minecraft:block',pools=[dict(rolls=1,entries=[dict(type='minecraft:item',name=N+name)],condition=dict(type='minecraft:survives_explosion'))]))
        lang[group+'.jugcraft.'+name]=title
        key={k:'minecraft:'+materials[k] for k in sorted(set(pattern)-set(' /'))}
        if name=='little_elf_bearer':key['L']='minecraft:glowstone_dust'
        furnishing_recipe(name,dict(type='minecraft:crafting_shaped',category='equipment',pattern=pattern.split('/'),key=key,result=dict(id=N+name,count=1)))
        save(D/'advancement/recipes/tools'/(name+'.json'),dict(parent='minecraft:recipes/root',
              criteria=dict(material=dict(trigger='minecraft:inventory_changed',conditions=dict(items=[dict(items=next(iter(key.values())))]))),rewards=dict(recipes=[N+name])))
    save(en,lang)
    axe=R/'data/minecraft/tags/block/mineable/axe.json';v=json.loads(axe.read_text())
    for name in sorted(props):
        if N+name not in v['values']:v['values'].append(N+name)
    save(axe,v)
if __name__=='__main__':generate()
