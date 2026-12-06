"""Adult gift coats on vanilla body pivots. Short curls on pigs, hanging locks on goats."""
import json
from pathlib import Path
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/jugcraft'
IVORY='90795f ab9377 bda988 cfbfa5 ded1bb eae1cb f5eedb fff8eb'
CHESTNUT='4f322a 674031 805039 955e3e b4764b cc9360 dba973 f0c28a'


def shade(x,y,goat):
    # Tile locks in staggered rows. A little shadow immediately under each
    # scallop reads as the next layer of wool at normal gameplay distance.
    row=y//5
    col=(x+(row%2)*2)//5
    u=(x+(row%2)*2)%5
    v=y%5
    if (col+row)%2:u=4-u
    pattern=['34554','35564','24554','23443','22122'] if goat else ['34432','45653','45243','35443','23332']
    return min(7,max(0,int(pattern[v][u])+((col*17+row*31)%3)-1))


class Coat:
    def __init__(self,goat):
        self.goat=goat
        self.palette=[tuple(bytes.fromhex(c))+(255,) for c in (IVORY if goat else CHESTNUT).split()]
        self.sheet=Image.new('RGBA',(256,128))
        self.parts=[]
        self.u=self.v=self.row=0

    def lock(self,name,x,y,z,w,h,d,light=0,inflate=.025):
        # Each lock swings about its own top edge. Pack unfolded cuboids
        # without sharing UVs, so a stripe never runs across a seam by accident.
        width,height=2*(w+d),d+h
        if self.u+width>256:self.u,self.v,self.row=0,self.v+self.row,0
        assert self.v+height<=128
        for i in range(width):
            for j in range(height):
                n=shade(i+len(self.parts)*3,j,self.goat)+light
                if j<d:n+=1 if i<d+w else -1
                elif j==height-1:n-=1
                self.sheet.putpixel((self.u+i,self.v+j),self.palette[max(0,min(7,n))])
        cube=dict(box=[-w/2,0,-d/2,w,h,d],uv=[self.u,self.v],inflate=[inflate]*3,mirror=False)
        self.parts.append(dict(name=name,parent='$mesh',pose=[x,y,z,0,0,0],cubes=[cube]))
        self.u+=width
        self.row=max(self.row,height)

    def write(self,name):
        model=ROOT/'wildlife_models/lineage'/(name+'.json')
        tex=ROOT/'textures/entity/lineage'/(name+'.png')
        for path in (model,tex):path.parent.mkdir(exist_ok=True,parents=True)
        model.write_text(json.dumps(dict(textureSize=list(self.sheet.size),parts=self.parts),indent=2)+'\n',encoding='utf8',newline='\n')
        self.sheet.save(tex)


def angora():
    c=Coat(True)
    c.lock('mantle',.5,5.55,-2.5,12,15,12)
    c.lock('back',.5,6.35,6.4,10,12,6)
    for side,sign in [('left',1),('right',-1)]:
        for i,(z,h) in enumerate([(-6.6,9),(-4,11),(-1.4,10),(1.2,11),(3.9,10),(6.5,9)]):
            x=.5+sign*(5.95 if i<4 else 5.13)
            c.lock(side+str(i),x,10.5+(i%2)*.22,z,2,h,3,i%2,.04+i*.006)
            c.lock('tuft_'+side+str(i),x-sign*.23,6.8+(i>=4)+.13*i,z,2,5+i%3,3,1,.09+i*.006)
    for i in range(3):c.lock('tail'+str(i),-2.5+3*i,10.5,9.2,3,8+i%2,2,0,.06+i*.01)
    c.write('angora')


def woolly(saddle):
    c=Coat(False)
    if saddle:
        # Leave the entire seat and girth clear. The coat is compressed
        # beneath the tack and still visible on both shoulders and rump.
        c.lock('compressed',0,10.3,0,10,8,12,0,.10)
        c.lock('shoulder',0,9.7,-6.9,11,9,3)
        c.lock('rump',0,9.6,6.8,11,9,3)
    else:
        c.lock('fleece',0,9.5,0,11,9,17)
        c.lock('ridge',0,9,0,9,2,14,1)
    for side,sign in [('left',1),('right',-1)]:
        for i,z in enumerate([-6.7,-3.4,0,3.4,6.7]):
            if saddle and i not in (0,4):continue
            c.lock(side+str(i),sign*5.18,11+i%2*.36,z,2,7+i%2,3,0,.04+i*.01)
            c.lock('curl_'+side+str(i),sign*4.75,9.75+i%2*.4,z,2,3,3,1,.08+i*.01)
    for i in range(3):c.lock('tail'+str(i),-3+3*i,11+i%2*.6,8.25,3,6,1,0,.05+i*.02)
    c.write('woolly_saddle' if saddle else 'woolly')


if __name__=='__main__':
    angora()
    woolly(False)
    woolly(True)
