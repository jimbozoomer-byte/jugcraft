"""A 48 × 32 × 48 knitted cap. Derive the block parts, outline and item from the same solid."""
from pathlib import Path
from math import sin,cos,atan2,pi
import json
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'
ART=RES/'assets/jugcraft'
DATA=RES/'data/jugcraft'
NAME='giant_santa_hat'
ID='jugcraft:'+NAME
TEX='jugcraft:block/'+NAME
JAVA=ROOT/'src/main/java/io/github/jimbozoomer/jugcraft/agriculture/GiantHatShape.java'
SNOW=["...#...",".#.#.#.","..###..","#######","..###..",".#.#.#.","...#..."]
def save(path,data):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(data,indent=2,ensure_ascii=False)+'\n',encoding='utf8',newline='\n')

def solid():
    # Elliptical stepped cross sections make the main cap lean left before its tip folds over.
    vox={}
    def tier(cx,cz,y,h,rx,rz,kind,n=2.8):
        for x in range(48):
            for z in range(48):
                u,v=abs(x+.5-cx)/rx,abs(z+.5-cz)/rz
                if max(u,v)**n+min(u,v)**n<=1:
                    for dy in range(h):vox[x,y+dy,z]=kind
    for row in [(24,24,4,7,22,21),(23,24,11,3,20,19),(22,24,14,3,18,17),
                (20,24,17,3,16,16),(18,24,20,3,14,14),(17,23,23,3,12,12),
                (18,22,26,2,11,10),(19,21,28,2,9,9),(21,20,30,2,7,7)]:
        tier(*row,'cap')
    # The folded tip stands clear of the crown, leaving a dark notch under the bend.
    for row in [(25,18,26,6,6,7),(28,16,25,6,6,6),(31,14,24,6,5,5),
                (34,12,22,6,4,5),(36,11,20,6,4,4),(38,10,18,5,3,3)]:
        tier(*row,'fold')
    # Turned fleece cuff, scalloped tufts and an oversized tassel.
    for y,h,r in [(0,1,22),(1,1,23),(2,5,24),(7,1,23),(8,1,22)]:
        tier(24,24,y,h,r,r,'fur',3.9)
    for j in range(24):
        a=2*pi*j/24
        u,v=cos(a),sin(a)
        scale=21/(abs(u)**3.9+abs(v)**3.9)**(1/3.9)
        tier(round(24+u*scale),round(24+v*scale),7,2+(j%3==0),2.5,2.5,'fur')
    for y,h,r in [(10,1,3),(11,2,5),(13,6,6),(19,2,5),(21,1,3)]:
        tier(41,9,y+1,h,r+1,r+1,'pom',2.5)
    assert [max(k[i] for k in vox)+1 for i in range(3)]==[48,32,48]
    assert min(k[1] for k in vox)==0
    return vox

def shade(p,kind,axis,side):
    x,y,z=p
    noise=((x*127+y*487+z*797)^(x*y*61+z*y*11))%11-5
    u=(x if axis==2 else z)
    def add(color,delta):
        return tuple(max(0,min(255,c+int(delta))) for c in color)+(255,)
    if kind in ('fur','pom'):
        height=y if kind=='fur' else (y-10)*.7
        shadow=max(0,4-height)*11
        tuft=((x//2*13+z//2*31+y//2*7)%9-4)*2
        return add((244,238,228),noise+tuft*1.65-shadow+(5 if axis==1 else 0))
    # Alternating ribs, stockinette stitches, a fine gold border and ivory snow stars on the skirt.
    stitch=5 if (u+int(y%4>=2))%4 in (0,3) else -3
    fold=9*sin(u*.52+y*.18)+6*cos(u*.29-y*.12)
    if kind=='fold':return add((178,22,34),noise+fold+stitch+2*(y-24))
    if y in (10,18) and axis!=1 and u%2==0:return add((243,169,79),noise)
    if 11<=y<=17 and axis!=1:
        dx=(u-3)%14
        if dx<7 and y<=17 and SNOW[y-11][dx]=='#':return add((255,226,191),noise)
        if abs(dx-10)+abs(y-14)<=1:return add((255,190,101),noise)
    return add((200,26,37),noise+fold+stitch-(24 if y<11 else 0))

# Orient the projected image as if looking straight at each face in Minecraft's default UV layout.
FACES=[('west',0,-1,2,1,1,-1),('east',0,1,2,-1,1,-1),
       ('down',1,-1,0,1,2,-1),('up',1,1,0,1,2,1),
       ('north',2,-1,0,-1,1,-1),('south',2,1,0,1,1,-1)]
def panels(vox):
    for name,axis,side,ua,us,va,vs in FACES:
        planes={}
        for p,kind in vox.items():
            n=list(p);n[axis]+=side
            if tuple(n) in vox:continue
            cell=tuple(i//16 for i in p)
            planes.setdefault((cell,p[axis]),{})[p[ua]*us,p[va]*vs]=p
        for (cell,_),points in sorted(planes.items()):
            while points:
                u,v=min(points,key=lambda t:(t[1],t[0]))
                w=h=1
                while (u+w,v) in points:w+=1
                while all((u+i,v+h) in points for i in range(w)):h+=1
                patch=Image.new("RGBA",(w,h))
                ends=[]
                for i in range(w):
                    for j in range(h):
                        p=points.pop((u+i,v+j));ends.append(p)
                        patch.putpixel((i,j),shade(p,vox[p],axis,side))
                # The surface mesh has one outward quad per patch. Keep it planar.
                lo,hi=[min(a) for a in zip(*ends)],[max(a)+1 for a in zip(*ends)]
                lo[axis]=hi[axis]=hi[axis] if side>0 else lo[axis]
                yield cell,name,lo,hi,patch

def boxes(vox):
    # Merge each horizontal run into a box, extending into adjacent rows and levels while solid.
    left=set(vox)
    for x,y,z in sorted(vox,key=lambda p:(p[1],p[2],p[0])):
        if (x,y,z) not in left:continue
        a,b,c=x+1,y+1,z+1
        while (a,y,z) in left:a+=1
        while all((i,y,c) in left for i in range(x,a)):c+=1
        while all((i,b,k) in left for i in range(x,a) for k in range(z,c)):b+=1
        for i in range(x,a):
            for j in range(y,b):
                for k in range(z,c):left.remove((i,j,k))
        yield (x,y,z,a,b,c)
    assert not left

def generate():
    vox=solid()
    cells=sorted({tuple(v//16 for v in p) for p in vox},key=lambda c:(c!=(1,0,1),c[1],c[2],-c[0]))
    atlas=Image.new("RGBA",(256,256))
    parts={c:[] for c in cells}
    icon=[]
    x=y=1
    height=0
    for cell,name,lo,hi,patch in sorted(panels(vox),key=lambda row:-row[4].height):
        w,h=patch.size
        if x+w>=256:x=1;y+=height+2;height=0
        assert y+h<256
        # Extrude one texel around every patch so distant seams keep their color.
        for i in range(-1,w+1):
            for j in range(-1,h+1):
                atlas.putpixel((x+i,y+j),patch.getpixel((min(w-1,max(0,i)),min(h-1,max(0,j)))))
        face={name:dict(texture="#knit",uv=[x/16,y/16,(x+w)/16,(y+h)/16])}
        local=lambda p:[v-16*c for v,c in zip(p,cell)]
        scaled=lambda p:[round((v+(8 if i==1 else 0))/3,5) for i,v in enumerate(p)]
        parts[cell].append({'from':local(lo),'to':local(hi),'faces':face})
        icon.append({'from':scaled(lo),'to':scaled(hi),'faces':face})
        x+=w+2;height=max(height,h)
    atlas.save(ART/f'textures/block/{NAME}.png')
    variants={}
    def model(path,elements):
        save(ART/('models/'+path+'.json'),dict(parent='minecraft:block/block',
             textures=dict(knit=TEX,particle="minecraft:block/red_wool"),elements=elements))
    for i,cell in enumerate(cells):
        # Fully enclosed cells still belong to the shared structure.
        key='block/'+NAME+'/'+str(i)
        model(key,parts[cell])
        for face,angle in zip(('north','east','south','west'),range(0,360,90)):
            variants[f'facing={face},part={i}']=dict(model='jugcraft:'+key,y=angle)
    model('item/'+NAME,icon)
    save(ART/f'blockstates/{NAME}.json',dict(variants=variants))
    save(ART/f'items/{NAME}.json',dict(model=dict(type='minecraft:model',model='jugcraft:item/'+NAME)))
    save(DATA/f'loot_table/blocks/{NAME}.json',dict(type='minecraft:block',pools=[dict(rolls=1,
         entries=[dict(type='minecraft:item',name=ID)],condition=dict(type='minecraft:all_of',terms=[
             dict(type='minecraft:match_block',blocks=ID,state=dict(part="0")),dict(type='minecraft:survives_explosion')]))]))
    save(DATA/f'recipe/{NAME}.json',dict(type='minecraft:crafting_shaped',category='building',
         **{"fabric:load_conditions":[dict(condition="jugcraft:feature_enabled",feature="agriculture")]},
         pattern=[' RR','R W','WWW'],key=dict(R='minecraft:red_wool',W='minecraft:white_wool'),result=dict(id=ID)))
    save(DATA/f'advancement/recipes/building_blocks/{NAME}.json',dict(parent='minecraft:recipes/root',
         criteria=dict(wool=dict(trigger='minecraft:inventory_changed',conditions=dict(items=[dict(items='minecraft:red_wool')]))),
         rewards=dict(recipes=[ID])))
    arrays=lambda seq:',\n        '.join('{'+','.join(map(str,row))+'}' for row in seq)
    JAVA.write_text('''package io.github.jimbozoomer.jugcraft.agriculture;

// Generated by tools/giant_santa_hat.py from the same stitches as the models.
final class GiantHatShape {
    static final int[][] CELLS={
        '''+arrays((1-x,y,z-1) for x,y,z in cells)+'''
    };
    static final double[][] BOXES={
        '''+arrays(boxes(vox))+'''
    };
}
''',encoding='utf8',newline='\n')
    path=ART/'lang/en_us.json'
    lang=json.loads(path.read_bytes())
    lang['block.jugcraft.'+NAME]='Giant Santa Hat'
    lang['tooltip.jugcraft.'+NAME]='Place on top of a full-grown giant pumpkin to center it. Sneak to reverse the fold. Also fits a clear 3 × 3 display.'
    save(path,lang)
    print(len(cells),'parts,',len(icon),'panels,',len(list(boxes(vox))),'solid boxes')
if __name__=='__main__':generate()
