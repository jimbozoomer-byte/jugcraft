"""Small UV packer for hand-built holiday entity parts in Jugcraft's wildlife mesh format."""
import json
from pathlib import Path
from PIL import Image
from reindeer_art import box, painted_box

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/jugcraft"


def rgb(color):
    return tuple(bytes.fromhex(color))


def mix(a, b, amount):
    return tuple(round(x+(y-x)*amount) for x,y in zip(a,b))


class Mesh:
    def __init__(self, palette, size=512):
        self.palette = palette
        self.atlas = Image.new("RGBA", (size,size))
        self.parts = {}
        self.uv = {}
        self.x = self.y = self.row = 0

    def part(self, name, pivot=(0,0,0), turns=(0,0,0), parent="$mesh"):
        assert name not in self.parts and (parent == "$mesh" or parent in self.parts)
        self.parts[name] = dict(name=name,parent=parent,pose=[*pivot,*turns],cubes=[])
        self.current = self.parts[name]["cubes"]

    def add(self, material, x,y,z, w,h,d):
        assert all(isinstance(v,int) and v>0 for v in (w,h,d))
        key = material,w,h,d
        if key not in self.uv:
            width,height = 2*(w+d),h+d
            if self.x+width > self.atlas.width:
                self.x,self.y,self.row = 0,self.y+self.row,0
            assert self.y+height <= self.atlas.height
            uv = self.x,self.y
            self.uv[key] = uv
            self.x += width+1
            self.row = max(self.row,height+1)
            def paint(face,u,v,W,H):
                if callable(material):
                    return material(face,u,v,W,H)
                light,mid,shade = map(rgb,self.palette[material].split())
                if face == "top": return light
                if face == "bottom": return shade
                if v == 0 and H>2: return mix(light,mid,.34)
                if u == W-1 or v == H-1: return mix(mid,shade,.61)
                return mix(mid,shade,.24*v/H)
            painted_box(self.atlas,uv,(w,h,d),paint)
        self.current.append(box(self.uv[key],(x,y,z),(w,h,d)))

    def save(self,name):
        height = 1 << (self.y+self.row-1).bit_length()
        self.atlas.crop((0,0,self.atlas.width,height)).save(ASSETS/"textures/entity"/(name+".png"))
        data = dict(textureSize=[self.atlas.width,height],parts=list(self.parts.values()))
        (ASSETS/"wildlife_models"/(name+".json")).write_text(
            json.dumps(data,separators=(",",":"))+"\n",encoding="utf8",newline="\n")
