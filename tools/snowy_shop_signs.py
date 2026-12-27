"""Double-sided carved street signs. X=48 is the wall. Spell each face in its own reading direction."""
from christmas_fireside import furnishing_recipe
from christmas_fireside import A,D,R,N,move,save
import json

# Seven rows per glyph, five bits per row. Paint each raised inscription in one pass.
font={
'A':[14,17,17,31,17,17,17],'B':[30,17,17,30,17,17,30],'C':[15,16,16,16,16,16,15],
'D':[30,17,17,17,17,17,30],'E':[31,16,16,30,16,16,31],'F':[31,16,16,30,16,16,16],
'G':[15,16,16,23,17,17,15],'H':[17,17,17,31,17,17,17],'I':[7,4,4,4,4,4,7],
'J':[7,2,2,2,2,18,12],'K':[17,18,20,24,20,18,17],'L':[16,16,16,16,16,16,31],
'M':[17,27,21,21,17,17,17],'N':[17,25,25,21,19,19,17],'O':[14,17,17,17,17,17,14],
'P':[30,17,17,30,16,16,16],'Q':[14,17,17,17,21,18,13],'R':[30,17,17,30,20,18,17],
'S':[15,16,16,14,1,1,30],'T':[31,4,4,4,4,4,4],'U':[17,17,17,17,17,17,14],
'V':[17,17,17,17,17,10,4],'W':[17,17,17,21,21,27,17],'Y':[17,17,10,4,4,4,4],
'&':[12,18,20,8,21,18,13],' ':[0]*7}
from furniture_paint import Paint,partition,ramp,sprite,swatch,PAINT
from PIL import Image,ImageDraw
styles={
 'snow':('plain','8095b2 abc3d9 c5daec e2f1fb f5fbff ffffff'),
 'green':('wood','0c3028 17482f 245c31 347538 499742 70ae4e'),
 'red':('wood','621628 8c1b23 ac2627 c13929 e04f36 ff7238'),
 'velvet':('cloth','721423 901722 b52425 d63528 f64c31 ff7848'),
 'violet':('cloth','49145e 652583 8539a1 ad48b7 d567c8 ec91dc'),
 'blue':('cloth','143466 165095 1577bc 1d9cd3 45c3e9 9ce3fa'),
 'cream':('wood','b68963 cda375 e4c490 f3d8a5 fde6b7 fff3d4')
}
paint=Paint(styles,prefix='sign')
E=paint.elements
b=paint.add

def lettering(label,mat):
    # One thin raised cutout per side. Hand-set caps have a broad downstroke,
    # lighter edge and one-pixel offset shadow. Faces read in local UV order.
    key='letters_'+mat+'_'+label.replace(' ','_')
    if key in paint.motifs:return key
    glyphs=[]
    for ch in label:
        rows=font[ch]
        points={(x*2+i,y*2+j) for y,n in enumerate(rows) for x in range(5)
                if n&(16>>x) for i in (0,1) for j in (0,1)}
        if ch==' ':
            glyphs.append((set(),5))
            continue
        # Broaden uprights while preserving counters and open letters.
        extra={(x+1,y) for x,y in points if (x,y-1) in points or (x,y+1) in points}
        points|=extra
        if ch in 'BEFILPRT':
            feet={(x+dx,y) for x,y in points if y in (0,1,12,13) and 1<=x<=9 for dx in (-1,1)}
            points.update(feet)
        lo=min(x for x,y in points)
        glyphs.append(({(x-lo,y) for x,y in points},max(x for x,y in points)-lo+1))
    points=set();u=0
    for pixels,w in glyphs:
        points.update((u+x,y) for x,y in pixels);u+=w+2
    im=Image.new('RGBA',(u-1,15))
    palette=ramp({'white':'432428 d6bb93 ffefcd fffff6','dark':'ab7953 382220 542d23 713c26',
                  'red':'b48754 8f2625 bd3026 de4c2b'}[mat])
    for x,y in points:im.putpixel((x+1,y+1),palette[0])
    for x,y in points:
        i=3 if (x,y-1) not in points else 1 if (x+1,y) not in points or (x,y+1) not in points else 2
        im.putpixel((x,y),palette[i])
    paint.motifs[key]=im
    return key

def text(label,y,height,width,mat,z=6):
    key=lettering(label,mat)
    for side,depth in [('north',z-.22),('south',16-z+.18)]:
        b(22-width/2,y,depth,width,height,.04,key,glow=10 if mat=='white' else 0,only=(side,))

def both(x,y,z,w,h,d,mat,glow=0):
    b(x,y,z,w,h,d,mat,glow=glow);b(x,y,16-z-d,w,h,d,mat,glow=glow)
def snow(x,y,w,z=5,d=6,turn=None):
    b(x,y,z,w,1.36,d,'snow',turn)
    key='frost'+str(w)
    if key not in paint.motifs:
        im=Image.new('RGBA',(max(3,round(w)),4));dr=ImageDraw.Draw(im)
        for i in range(im.width):
            length=[2,3,2,2,1,1,1,2,3,1,1,2,2,1,2,1,1][i%17]
            dr.line((i,0,i,length),fill='#f6fbff')
            dr.point((i,length),fill='#c5deef' if length>1 else '#daecfa')
        paint.motifs[key]=im
    b(x,y-2.02,z-.025,w,3.36,d+.05,key,turn,only=('north','south'))
    if w>=10:
        for a in range(1,int(w)-3,9):b(x+a,y+1.35,z+.61,3.8,.55,d-1.22,'snow',turn)
def parcel(x,y,z,w,h,d,mat,ribbon,turn=None):
    b(x,y,z,w,h,d,mat,turn)
    b(x+w*.39,y,z-.045,w*.22,h+.055,d+.09,ribbon,turn)
    b(x-.03,y+h*.59,z-.03,w+.06,h*.19,d+.06,ribbon,turn)
    for i in (-1,1):b(x+w/2+i*.72-.57,y+h+.06,z+d/2-.4,1.14,.66,.8,ribbon,turn)
def hinge():
    b(46,4,6,2,18,4,'cedar');b(46.12,4.15,5.81,1.76,17.7,.19,'oak')
    for y in (6,16):
        b(42.5,y,7,3.5,2,2,'iron')
        b(45.8,y-.2,5.65,2,2.4,4.7,'steel')
        both(46.4,y+.42,5.4,.85,.85,.25,'brass')
    b(46,22,6,2,1,4,'snow')
def pet():
    b(1,2,6,42,9,4,'cream')
    for x in (.2,39.8):
        for y in (.6,8.2):b(x,y,5.9,4,4,4.2,'cream')
    text('PET SHOP',3.55,5.95,34,'dark',5.88)
    for i in range(8):
        x=10+3*i
        b(x,11,4,3,10+min(i,7-i)*2.2,8,'oak')
    for x in (10,31):b(x,11,3.7,3,10.5,8.6,'cedar')
    paint.motifs['door']=sprite(['....111111....','..1122222211..','.122333333221.','12334444443321',
        '12344555544321','12345555554321','12345555554321','12345555554321','12345555554321'],ramp(PAINT['amber'][1]))
    for side,z in [('north',3.6),('south',12.36)]:
        b(15,11,z,14,9,.04,'door',glow=15,only=(side,))
    for s in (-1,1):
        cx=22+s*6.75
        turn=('z',-34*s,cx,24.21,8)
        b(cx-8.58,23.26,3,17.16,1.9,10,'cedar',turn)
        snow(cx-8.58,25.16,17.16,2.85,10.3,turn)
        for i,mat in enumerate(('red','green','brass','red','green')):
            for z in (3.23,12.06):
                b(cx-7.25+i*3.36,22.47,z,.88,.85,.71,mat,turn,glow=13)
    b(33.8,17,7,9,1.1,2,'cedar')
    for x in (36,41):b(x,11,7.65,.56,6,.7,'iron')
def smith():
    for y in (4,9,14,19):b(0,y,6,44,5,4,'cedar')
    b(0,4,5.85,44,1,4.3,'walnut');b(0,14,5.85,44,.45,4.3,'honey')
    both(1,15,5.75,42,7.9,.25,'red')
    text('GENERAL',16.25,5.4,27,'white',5.75)
    text('BLACKSMITH',5.8,7.35,41,'white')
    for x in (2.5,37.9):both(x,17.4,5.6,3.6,.7,.15,'brass')
    snow(0,24,44)
def cosmetics():
    for y in (2,6,10,14):b(0,y,6,44,4,4,'green')
    for y in (2,17):b(0,y,5.7,44,1,4.6,'cedar')
    for x in (0,43):b(x,3,5.7,1,14,4.6,'oak')
    text('COSMETICS',5,9.8,40,'white')
    snow(0,18,44)
    for i,mat in enumerate(('red','violet','red')):parcel(14.7+i*5,19.42,5,4.85,3.8,6,mat,'brass')
    turn=('z',-10,37,20,8)
    b(30.6,19.17,4,12.8,2.6,8,'snow',turn)
    b(31.6,21.77,4.5,10.8,3.8,7,'velvet',turn)
    b(30.95,25.4,5,8.8,2.6,6,'velvet',turn)
    b(28.98,22.95,5.45,4.8,5.72,5.1,'velvet',('z',-35,31,26,8))
    b(27.9,21.5,6,3,3,4,'snow')
def store():
    b(0,3,6,44,23,4,'cream')
    both(0,3,5.72,44,7,.28,'red')
    text('GENERAL',19.75,5.04,35,'red')
    text('STORE',11.88,7.18,33,'dark')
    text('GOODS & GIFTS',4.1,4.65,40,'white',5.72)
    for x in range(2,44,5):
        both(x,9.5,5.37,1.55,1.42,.65,'brass')
        both(x+.22,9.43,5.05,1.1,1.18,.35,'amber',15)
    snow(0,26,44)
def furniture():
    for y in (10,15,20):b(0,y,6,44,5,4,'red')
    for x in (0,43):b(x,10,5.7,1,15,4.6,'brass')
    for y in (10,24):b(0,y,5.8,44,.55,4.4,'bronze')
    text('FURNITURE',13.7,7.5,40,'white')
    both(8,12.15,5.81,28,.43,.2,'brass')
    snow(0,25,44)
    for i,mat in enumerate(('blue','red','violet','green','blue','red','fir')):
        x=1.45+6*i;y=1.15+abs(i-3)*1.07
        b(x+2.3,y+4,7,.6,11-y-4,2,'rope')
        parcel(x,y,5,5.15,4.3,6,mat,'brass',('z',[18,-13,12,-8,17,-12,16][i],x+2.57,y+2.15,8))
    b(42.65,6,7,1.35,4,2,'cedar')

signs={'pet':(pet,'Pet Shop','bone'),'blacksmith':(smith,'Blacksmith','iron_ingot'),
       'cosmetics':(cosmetics,'Cosmetics','pink_dye'),'general_store':(store,'General Store','chest'),
       'furniture':(furniture,'Furniture','spruce_stairs')}

def model(path,es,icon=False):
    mats=sorted({f['texture'][1:] for e in es for f in e['faces'].values()})
    tex={k:N+'block/snowy_signs/'+k for k in mats}
    tex['particle']=N+'block/woodland/oak'
    for e in es:
        for key in ('from','to'):e[key]=[round(n,5) for n in e[key]]
    data=dict(parent='minecraft:block/block',textures=tex,elements=es)
    if icon:data['display']=dict(gui=dict(rotation=[12,165,0],translation=[0,0,0],scale=[1.01]*3))
    save(A/'models'/(path+'.json'),data,True)
    return N+path
def generate():
    en=A/'lang/en_us.json';lang=json.loads(en.read_text(encoding='utf8'))
    lang['tooltip.jugcraft.snowy_shop_sign']='Mount on a wall. Leave three blocks out and two high. Use an empty hand to switch the lights.'
    axe=R/'data/minecraft/tags/block/mineable/axe.json';tag=json.loads(axe.read_text())
    for key,(make,title,ingredient) in signs.items():
        E.clear();hinge();make()
        name='snowy_'+key+'_sign';id=N+name
        lang['block.jugcraft.'+name]='Snowy '+title+' Sign'
        if id not in tag['values']:tag['values'].append(id)
        entries=[]
        for i,es in enumerate(partition(E,3,2,1)):
            # Keep the backing shared between lit and unlit states.
            plain=[e for e in es if not e.get('light_emission')]
            lamps=[e for e in es if e.get('light_emission')]
            for suffix,sub,cond in [('',plain,{}),('_on',lamps,dict(lit='true')),
                    ('_off',[dict(e,light_emission=0) for e in lamps],dict(lit='false'))]:
                if not sub:continue
                path=model('block/snowy_signs/'+name+'_'+str(i)+suffix,sub)
                for j,f in enumerate(('north','east','south','west')):
                    entries.append(dict(when=dict(facing=f,part=str(i),**cond),apply=dict(model=path,y=j*90)))
        save(A/'blockstates'/(name+'.json'),dict(multipart=entries))
        save(A/'items'/(name+'.json'),dict(model=dict(type='minecraft:model',model=model('item/'+name,list(move(E,.2,3,5.4,.325)),True))))
        loot=json.loads((D/'loot_table/blocks/winterberry_fireplace.json').read_text().replace('jugcraft:winterberry_fireplace',id))
        save(D/'loot_table/blocks'/(name+'.json'),loot)
        ingredients=dict(S='snowball',B='spruce_sign',L='lantern',I=ingredient)
        furnishing_recipe(name,dict(type='minecraft:crafting_shaped',category='building',pattern=['SSS','BIB',' L '],
                key={k:'minecraft:'+v for k,v in ingredients.items()},result=dict(id=id,count=1)))
        save(D/'advancement/recipes/building_blocks'/(name+'.json'),dict(parent='minecraft:recipes/root',
                criteria=dict(sign=dict(trigger='minecraft:inventory_changed',conditions=dict(items=[dict(items='minecraft:spruce_sign')]))),
                rewards=dict(recipes=[id])))
    paint.save(A/"textures/block/snowy_signs")
    save(axe,tag);save(en,lang)
if __name__=='__main__':generate()
