"""Rose garden. Paint pierced woodwork, petals and fabric at the same scale as the furnishings."""
from PIL import Image,ImageDraw
from math import sin,cos,atan2,degrees,hypot
from room_collection import Room,A,save,DIRECTIONS
from furniture_paint import sprite,ramp,partition,swatch

styles={
 'pink':('cloth','752541 a13654 c94b75 e9769b ff9db6 ffd2dd'),
 'satin':('metal','741f4a 992357 c43f76 e45d92 fa86ad ffb5d4'),
 'pearl':('wood','786071 998598 bdaabe dfccdb f4e3ec fffaf8'),
 'ivory':('cloth','907264 b09980 ccb69a e9d6ba fff2d4 ffffe9'),
 'cherry':('wood','552932 763c34 96513a b47352 d59472 f4be8e'),
 'carmine':('glass','730e30 951027 c6223b e7344a fa5460 ffa38b'),
 'orchid':('glass','582268 71328b 9943b0 b75ac8 d47ae4 ffbbfa'),
 'blush':('glass','982957 b7376c d95487 f374a1 ff95ae ffd7dd'),
 'shell':('plain','86726e a99485 c9b5a6 e7d9c7 f9ecd9 fffdf0')
}
def colors(m):return ramp(styles[m][1])
def art():
    out={}
    out['petal']=sprite('23444322 45535442 54322353 43244143 32401243 43122332 34333221 21222210'.split(),colors('pink'))
    out['cup']=sprite('44533443 34454332 23443322 32222231 13222321 01222110'.split(),colors('pink'))
    out['leaf']=sprite('...43.. .5.342. .4521.. ..42145 532243. .421.32 ..21... .32.... .2.....'.split(),ramp('19341e 2d5622 438031 69a337 94c445 c3e464'))
    out['lace']=sprite('.443..443. 5..454...3 4...4....3 3........2 .4......3. ..4....3.. ...4..3... ....43.... .....3....'.split(),colors('pearl'))
    out['velvet']=sprite('.453..354. 5334554334 4323443233 4333333332 .33222222. ..322222.. ...3221... ....21....'.split(),colors('pink'))
    out['goldheart']=sprite('.454...454. 53235.53234 42.23532.23 32..232..32 23.......21 .32.....32. ..42...31.. ...42.31... ....433.... .....2.....'.split(),ramp('632611 923c12 b85812 e8901e ffcb46 fff799'))
    for m in ('carmine','orchid','blush'):
        out[m+'face']=sprite('.344..344. 3553433334 3543333323 4333333322 .33333322. ..322222.. ...2221... ....21....'.split(),colors(m))
    out['tuft']=sprite('145554455541 453334433334 532334433235 533324423335 433322223334 343220022343 343220122343 433322223334 432334433234 433334433234 343333333343 123332233321'.split(),colors('pink'))
    for letter,rows in dict(L='100 100 100 100 111',O='111 101 101 101 111',V='101 101 101 101 010',E='111 100 111 100 111').items():
        im=swatch('cloth',colors('pink'),12,12,4)
        draw=ImageDraw.Draw(im)
        for y,row in enumerate(rows.split()):
            for x,v in enumerate(row):
                if v=='1':draw.rectangle((3+x*2,1+y*2,4+x*2,2+y*2),fill='#fff3ed')
        out[letter]=im
    hem=Image.new('RGBA',(16,9));top=Image.new('RGBA',(16,16),'#ffdeea')
    for x in range(16):
        k=x%8
        h=[0,0,1,1,2,2,1,0][k]
        for y in range(7+h):
            row=['#fff2f6','#ffc5dd','#ffb9d8','#ffd254','#d94380','#ec6298','#fff0e9']
            t=max(0,y-h)
            hem.putpixel((x,y),tuple(bytes.fromhex((row[t] if k not in (0,5) else
                ['#ffdfef','#f7abcb','#ea86b0','#dc9928','#b63264','#cc4179','#eecfdd'][t])[1:])))
        for y in range(16):
            if (x%8,y%8) in [(4,2),(3,3),(4,4),(5,3)]:top.putpixel((x,y),(255,243,244))
    out.update(hem=hem,top=top)
    return out
room=Room('rosebow',styles,art())
b=room.b
def card(x,y,z,w,h,m,angle=0):
    b(x-w/2,y,z-.012,w,h,.024,m,('y',angle,x,y,z) if angle else None,only=['north','south'])
def rod(x,y,X,Y,z,m='pearl',w=.6,d=.6):
    b(x-w/2,y,z-d/2,w,hypot(X-x,Y-y),d,m,('z',-degrees(atan2(X-x,Y-y)),x,y,z))
def rose(x,y,z,s=1,angle=0):
    turn=('y',angle,x,y,z) if angle else None
    b(x-1.8*s,y-1.35*s,z-1.5*s,3.6*s,2.7*s,3*s,'pink',turn,
      faces=dict(north='cup',up='petal',south='cup',east='cup',west='cup'))
    b(x-1.17*s,y+.85*s,z-1.05*s,2.34*s,1.1*s,2.1*s,'satin',turn,faces=dict(up='petal'))
    # Outer petals flare away from the bud. The curled center lives in the face art.
    for k in (-1,1):
        b(x-1.47*s,y-1.03*s,z+k*1.42*s-.26*s,2.94*s,2.68*s,.52*s,'pink',
          ('x',k*25,x,y-s,z+k*1.42*s),faces=dict(north='cup',south='cup'))
    for a in (angle-41,angle+49):card(x,y-5*s,z,7*s,6*s,'leaf',a)
def bow(x,y,z,m='satin'):
    for k in (-1,1):
        b(x+1.9*k-1.45,y-1.35,z,2.9,2.7,1.5,m,('z',k*17,x+1.9*k,y,z))
        rod(x,y-3.8,x-k*.8,y,z+1.2,m,1,.4)
    b(x-.88,y-.85,z-.35,1.76,1.7,2,m)
def swing():
    for x in (1,31):
        for z in (1,15):
            b(x-1,0,z-1,2,43,2,'pearl');b(x-1.25,0,z-1.25,2.5,3,2.5,'shell')
            b(x-1.35,39,z-1.35,2.7,2,2.7,'pearl')
        b(x-.95,41,1,1.9,2,14,'pearl')
        for y in (4,13,22,31):card(x,y,8,13,10,'lace',90)
        b(x-.33,1,7.7,.66,4,.6,'pearl')
        for z in (4,12):b((3 if x==1 else 29)-.32,7,z,.64,35,.64,'rope')
    for z in (1,15):b(0,42,z-1,32,1.4,2,'pearl')
    for x in (3,11,21,29):b(x-.67,42,2,1.34,1.25,12,'pearl')
    for z in (2,6,10):b(2,6,z,28,2,3.97,'cherry')
    for x in (3,27):b(x-1,4.8,2,2,1.2,12,'cherry')
    for x in (2,30):
        for z in (1,15):
            rose(x,43,z,1.22,x-15);rose(x+(3 if x==2 else -3),42,z-1,.87,-21)
            rose(x,42,z+(3 if z==1 else -3),.8,56)
    for i in range(10):card(5+i*2.4,39.7-2*sin(i*.69),-.1,5,4,'leaf',i%3*12)
def frame():
    for x,k in [(5,1),(43,-1)]:
        b(x-4.9,0,4,9.8,45,2,'cherry')
        b(x-1,0,4,2,29,2,'cherry',('x',-19,x,28,5))
        for i in range(3):
            a=x+(i-1)*2.1
            b(a-1.4,1,2-i%2,2.8,22,1.9,'ivory',('z',k*(i-1)*4,a,23,3))
            b(a-1.4,22,2-i%2,2.8,22,1.9,'ivory',('z',-k*i*7,a,22,3))
        b(x-4,21,.6,8,1.8,4,'satin');rose(x,22,0,1.15)
        rose(x,7,1,.7,28);rose(x+k*6,39,0,.9,-18)
    b(.1,43,4,47.8,4,2,'cherry')
    for i in range(12):
        y=39.5+3*cos(i*.57)
        b(i*3.95+.15,y,1.8,4.05,45.6-y,1.9,'ivory')
        if 1<i<10:card(2+i*4,36+3*cos(i*.57),2,6,4,'leaf',i%2*12)
def arch_parts(es,choice):
    groups=partition(es,3,3,1)
    assert not groups[1] and not groups[4]
    return [(dict(part=i),es) for i,es in enumerate(filter(bool,groups))]
def planter(tall=False,wood=False):
    h=18 if tall else 0
    if tall:
        b(1,0,1,14,1,14,'shell');b(2,1,2,12,2,12,'shell')
        b(4,3,4,8,14,8,'pearl')
        for i in (4,7,10):
            for j in (3.6,11.5):
                b(i,3,j,2,14,.9,'shell');b(j,3,i,.9,14,2,'shell')
        b(2,16,2,12,2,12,'shell')
    mat='cherry' if wood else 'shell'
    b(3,h,3,10,6,10,mat);b(2.6,h+4,2.6,10.8,2,10.8,mat)
    if wood:
        b(2.45,3,2.45,11.1,1.35,11.1,'satin');b(7,0,2.4,2,6,.7,'pink');bow(8,4,1)
    else:b(2.65,h+.5,2.65,10.7,1.6,10.7,mat)
    b(4,h+6,4,8,2,8,'moss')
    for i in range(8 if tall else 5):
        a=i*6.283/(8 if tall else 5)
        rose(8+(6 if tall else 4)*cos(a),h+7+i%3,8+(6 if tall else 4)*sin(a),1.15,i*52)
    for i in range(9):
        a=i*6.283/9
        card(8+5.5*cos(a),h+2+i%3,8+5.5*sin(a),7.5,7,'leaf',90+i*40)
    b(7,h+7,7,2,4,2,'moss')
    rose(8,h+11,8,1.3,12)

def chair(gold=False):
    m='brass' if gold else 'cherry'
    for x,k in ((2,-1),(12,1)):
        for z in (2,12):b(x,0,z,2,7.8,2,m,('z',k*9,x,7,z))
        if gold:
            rod(x+1,8,8+3*k,14,13,m,1.6,2)
        else:
            b(x,8,12,2,11,2,m);b(x,8,2,2,5,2,m);b(x,12,1.8,2,1.6,12,m)
    b(1.6,6,1.6,12.8,1.7,12.8,m)
    b(2,7.7,1.7,12,1.7,10.3,'pink',faces=dict(up='tuft'))
    if gold:
        for z in (12.4,13.6):card(8,12,z,15,13,'goldheart')
        card(8,13,13,11,9,'velvet')
        b(7,9,12,2,5,2,'brass')
    else:
        b(2,15,12,12,4,2,m);b(1.9,16,11.8,12.2,1.6,2.4,'satin')
        bow(8,17,10.5);bow(8,17,13.7)
def candle(lit):
    b(4,0,4,8,6,8,'pink');b(3.6,5,3.6,8.8,1.4,8.8,'satin')
    b(4,6.4,4,8,.3,8,'pearl');b(6.5,6.6,6.5,3,5,3,'ivory')
    b(7.7,11.6,7.7,.6,1.1,.6,'walnut')
    if lit:
        b(7,12.3,7,2,2,2,'amber',glow=14);b(7.8,14.3,7.6,.8,1,.8,'amber',glow=14)
def camera():
    b(4,.35,5,8,5,5,'pink');b(4,.1,5,8,1,5,'satin')
    b(9,3.5,4.8,2,1.4,.4,'lens');b(4.7,5.35,6,2,.6,2,'pearl')
    b(5,1,3.6,3.7,3.7,1.5,'satin');b(5.6,1.6,3.2,2.5,2.5,.4,'lens')
    b(5,1,10,5,3,.2,'lens')
    for x in (11,14.5):b(x,.2,7,.5,.5,6,'pearl')
    for z in (7,12.5):b(11,.2,z,4,.5,.5,'pearl')
def hanger(pair=False):
    for x in ((8,23) if pair else (8,)):
        rod(x-8,16,x,12,8);rod(x,12,x+8,16,8)
        card(x,5,8,9,7,'velvet')
        for i in range(-1,2):b(x+i*1.6-.35,abs(i),7.8,.7,6,.4,'satin')
def curtain():
    for x in (1,4,12,15):
        b(x-.17,0,7.9,.34,32,.22,'pearl')
        for i in range(6):card(x,1+i*5+x%2,7.7,2.8,2.5,'velvet')
    b(0,31,7.5,16,1,1,'pearl')
def banner():
    for i,l in enumerate('EVOL'):
        x=i*8+4;y=9 if i in (0,3) else 7
        rod(x-4,y+(3 if i==0 else (-1 if i==3 else 1)),x,y,8)
        rod(x,y,x+4,y+(3 if i==3 else (-1 if i==0 else 1)),8)
        b(x-3,y-6,7.6,6,6,.8,'pink',faces=dict(north=l,south='LOVE'[i]))
def cube(i):
    # Read LOVE in a row or stack L above V with O and E on the right-hand faces.
    f=dict(zip(DIRECTIONS,['LOVE'[(i+j)%4] for j in (0,-1,2,1)]))
    b(.04,0,.04,15.92,16,15.92,'satin',faces=f)
def table():
    b(0,14,0,16,2,16,'pink',faces=dict(up='top'))
def leg():
    b(2,0,2,2,14,2,'brass')
    b(1.8,1,1.8,2.4,.85,2.4,'satin')
def edge():
    b(0,7,-.045,16,9,.04,'hem',only=['north','south'])
    b(.02,15.98,0,15.96,.05,1,'ivory')
def skirt():
    e=len(room.paint.elements);edge()
    part=room.paint.elements[e:];del room.paint.elements[e:]
    path=room.model('rosebow_edging',part)
    f=A/'blockstates/rosebow_table.json'
    import json
    state=json.loads(f.read_text())
    e=len(room.paint.elements);leg()
    foot=room.model('rosebow_corner',room.paint.elements[e:]);del room.paint.elements[e:]
    for i,d in enumerate(DIRECTIONS):
        state['multipart'].append(dict(when={d:'false',DIRECTIONS[i-1]:'false'},apply=dict(model=foot,y=90*i)))
        state['multipart'].append(dict(when={d:'false'},apply=dict(model=path,y=90*i)))
    save(f,state)
def whole_table():
    table()
    for i in range(4):
        start=len(room.paint.elements);edge();leg()
        if i:
            # Rotate the edging and foot together around the tabletop.
            for e in room.paint.elements[start:]:
                for _ in range(i):
                    x,y,z=e['from'];X,Y,Z=e['to']
                    e['from']=[16-Z,y,x];e['to']=[16-z,Y,X]
                    e['faces']={DIRECTIONS[(DIRECTIONS.index(k)+1)%4] if k in DIRECTIONS else k:v for k,v in e['faces'].items()}
def gift():
    b(3,0,3,10,6,10,'pink');b(2.7,5,2.7,10.6,1.5,10.6,'satin')
    b(7,0,2.55,2,6.6,10.9,'brass');b(2.55,0,7,10.9,6.7,2,'brass')
    bow(8,7.5,6.8,'brass')
def balloons(box):
    if box:gift()
    for i,(x,y,z,m,k) in enumerate([(8,23,8,'carmine',-9),(4,17,8,'orchid',16),(12,15,8,'blush',-15)]):
        # Thick inflated lobes and a tapered bottom. Paint the reflected light.
        turn=('z',k,x,y+4,z)
        for dx in (-2,2):b(x+dx-1.8,y+4,z-1.6,3.6,3.6,3.2,m,turn)
        b(x-3.9,y+2.7,z-1.85,7.8,3.2,3.7,m,turn)
        b(x-2,y+1,z-1.6,4,2,3.2,m,turn)
        for dz in (-1.9,1.9):
            b(x-4,y,z+dz,8,7.8,.01,m+'face',turn,only=['north','south'])
        X=x+4*sin(k*.01745)
        b(X-.55,y-.55,z-.5,1.1,1,1,m)
        # Loose stems cross below the balloons. The wrapped version ties at the bow.
        base=7 if box else .1
        start=8 if box else 10-i*2
        rod(start,base,X,y,z,'pearl',.34,.34)

def add(n,title,fn,pattern,**opts):
    items=dict(R='rose_bush',P='pink_wool',C='cherry_planks',S='stick',T='string',W='white_wool',
        G='gold_nugget',Q='quartz',D='pink_dye',A='candle',B='paper',L='glass_pane',I='iron_nugget',
        V='vine',H='honeycomb',F='feather',M='magenta_wool')
    room.piece('rosebow_'+n,title,fn,pattern,{k:items[k] for k in pattern if k in items},**opts)
add('swing','Rose Arbor Swing',swing,'RQR/T T/QCQ',dims=(2,3,1),hint='Two seats. Use either side to sit under the roses.')
add('frame','Rose Photo Frame',frame,'RWR/C C/S S',dims=(3,3,1),split=arch_parts)
add('urn','Cascading Rose Urn',lambda:planter(True),'RRR/ Q /QQQ',dims=(1,2,1))
add('box','Ribbon Rose Box',lambda:planter(wood=True),'RRR/CPC')
add('bowl','Fluted Rose Bowl',planter,'RRR/Q Q/ Q ')
add('votive','Blush Votive',candle,' A /DPD',states=[dict(lit=True),dict(lit=False)])
add('camera','Pink Keepsake Camera',camera,' I /LPT')
add('ribbon_chair','Ribbon Garden Chair',chair,' P /CPC/S S',dims=(1,2,1))
add('heart_chair','Gilt Heart Chair',lambda:chair(True),'G G/GPG/S S',dims=(1,2,1))
add('heart','Ribbon Heart Drop',hanger,'T T/ P / T ')
add('hearts','Twin Ribbon Drops',lambda:hanger(True),'TTT/P P/T T',dims=(2,1,1))
add('curtain','Heart Bead Curtain',curtain,'TST/PTP/PTP',dims=(1,2,1))
add('banner','Love Bunting',banner,'TTT/BBB/ D ',dims=(2,1,1))
for i,l in enumerate('LOVE'):
    add('letter_'+l.lower(),l+' Letter Cube',lambda:cube(i),' B /DCD/' + ['S  ',' T ','  W',' R '][i],
        hint='Turn to show another letter. Stack L over V to spell LOVE around the corner.')
add('table','Scalloped Party Table',table,'PPP/GCW/S S',orient=False,whole=whole_table);skirt()
add('gift','Gold Bow Favor',gift,' G /PGP')
for box in (False,True):
    add('balloon_gift' if box else 'balloons','Balloon Surprise' if box else 'Heart Balloons',
        lambda:balloons(box),'MPW/TTT/'+('PGP' if box else ' T '),dims=(1,2,1))
room.finish()
