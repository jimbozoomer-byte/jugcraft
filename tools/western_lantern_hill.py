"""Build the reversible Lantern Hill retrofit against the installed western street survey.

All coordinates are relative to the western district anchor. Path heights are runner
contact heights, including half-block grades. Crossing-plane normals point downhill.
"""
import gzip
import json
import math

from town_voxels import S
from western_city_frontages import DATA, street_height
from western_city_gardens import read
from western_city_outdoors import ORIGIN

AIR = S("air")
SNOW = S("snow_block")
HALF_SNOW = S("jugcraft:groomed_snow_slab", type="bottom")
PLANK = S("spruce_planks")
BEAM = S("stripped_dark_oak_log", axis="y")
IRON = S("polished_deepslate")
# The northern nose crosses ABOVE the garden avenue. The low finish runs out onto
# the original paved apron beside the mime. Rows alternate x, contact y, z.
LEAD = [(-134,-23,81), (-134,-23,83), (-136,-23,86), (-138,-23,89), (-138,-23,92)]
HAIRPIN = [LEAD[-1], (-144,-24.5,96), (-147,-25.5,94), (-150,-26,95), (-150,-27,99),
           (-148,-28,101), (-144,-29,103), (-143,-30,108), (-144,-32,113), (-145,-33,116)]
TUNNEL = [LEAD[-1], (-136,-23,94), (-132,-23,95), (-129,-23,97), (-128,-23,100), (-128,-23,104),
          (-129,-25,106), (-133,-26,108), (-138,-28,110), (-142,-31,113), HAIRPIN[-1]]
RUNOUT = [HAIRPIN[-1], (-146,-34.5,120), (-147,-35.5,124), (-147,-37,128),
          (-147,-40,132), (-147,-41.5,135), (-148,-43,138), (-149,-44.5,140), (-150,-45.5,142), (-152,-47,143)]
RETURN = [RUNOUT[-1], (-154,-47,143), (-156,-47,141), (-156,-47,138),
          (-155,-47,136), (-154,-47,135), (-153,-46.5,136)]
LINES = (LEAD, HAIRPIN, TUNNEL, RUNOUT)
ROUTE = {
    "start":[-133.5,-23,83,0,1,3.3],
    "common":[[-137.5,-23,89.5,-2,3,3.0]],
    "hairpin":[[-149.5,-27,98,0,1,2.7],[-143,-29.5,106,1,4,2.7]],
    "tunnel":[[-127.5,-23,101,0,1,3.3],[-132.5,-26,108.5,-4,2,3.2]],
    "merge":[[-144.5,-33,116.5,-1,3,3.2],[-146.5,-37,128.5,0,1,3.2]],
    "finish":[-146.5,-41.5,135.5,0,1,3.55],
    "bollards":[[-138,-23,82],[-130,-23,82]],
    "board":[-129,-23,80],
    "shelves":[[-127,-22,70],[-126,-22,70],[-125,-22,70]],
    "launchPad":[-136,-24,73,-129,-22,82],
}
# The tow is on the outside of the hairpin. At the summit the rope rounds a
# broad, level landing, finishing beside the two downhill starting lanes.
TOW = [(-152,-47,137), (-152,-44,129), (-152,-41,121), (-152,-38,113),
       (-152,-35,105), (-152,-32,97), (-152,-29,89), (-152,-26,81),
       (-152,-23,76), (-143,-23,76), (-134,-23,76)]
LOWER_WHEEL = (-152,-46,139)
STOP = (-153,-46,139)


def original():
    plan = read("western_waterfront")
    p = plan["palette"]
    blocks = {(x,y,z):p[i] for x,y,z,i in plan["cells"]
              if -158 <= x <= -114 and 65 <= z <= 148 and -54 <= y <= -9}
    for name in ("frontages", "apartment_lobbies", "wardrobe", "grove", "gardens", "streets"):
        for x,y,z,_,after in read("western_"+name)["changes"]:
            if -158 <= x <= -114 and 65 <= z <= 148 and -54 <= y <= -9:
                blocks[x,y,z]=after
    return blocks


def corridor(points, width):
    """Rasterize a continuous swept strip; use its nearest station for the grade."""
    result = {}
    for (x0,y0,z0),(x1,y1,z1) in zip(points,points[1:]):
        dx,dz=x1-x0,z1-z0
        for x in range(math.floor(min(x0,x1)-width),math.ceil(max(x0,x1)+width)+1):
            for z in range(math.floor(min(z0,z1)-width),math.ceil(max(z0,z1)+width)+1):
                t=max(0,min(1,((x-x0)*dx+(z-z0)*dz)/(dx*dx+dz*dz)))
                d=math.hypot(x-x0-t*dx,z-z0-t*dz)
                if d<=width and d<result.get((x,z),(100,0))[0]:
                    result[x,z]=(d,round(2*(y0+t*(y1-y0)))/2)
    return result


class Hill:
    def __init__(self):
        self.base = original()
        self.blocks = {}
        self.guards = {}
        self.surfaces = {}
        self.lane = set()

    def state(self,x,y,z):
        return self.blocks.get((x,y,z), self.base.get((x,y,z)))

    def put(self,x,y,z,block):
        p=(x,y,z)
        if self.base.get(p) is None:
            raise ValueError(f"Unsourced cell {p}: {block}")
        self.guards.pop(p,None)
        if block==self.base[p]:
            self.blocks.pop(p,None)
        else:
            self.blocks[p]=block

    def box(self,x,y,z,xx,yy,zz,block):
        for i in range(x,xx+1):
            for j in range(y,yy+1):
                for k in range(z,zz+1):
                    self.put(i,j,k,block)

    def guard(self,x,y,z):
        if self.state(x,y,z)!=AIR:
            raise ValueError(f"Obstructed headroom {x,y,z}: {self.state(x,y,z)}")
        if (x,y,z) not in self.blocks:
            self.guards[x,y,z]=AIR

    def floor(self,x,z,y,top=SNOW):
        self.surfaces[x,z]=y
        low=math.floor(y)-1
        # A canopy trunk under a half-step can carry the slab itself.
        if not (y%1 and self.state(x,low,z).startswith("minecraft:spruce_log")):
            self.put(x,low,z,top)
        if y%1:
            self.put(x,low+1,z,HALF_SNOW)
        for h in range(math.ceil(y),math.ceil(y)+3):
            s=self.state(x,h,z)
            if s!=AIR:
                if not trim(s) and s not in (SNOW,HALF_SNOW) and not (
                        self.base.get((x,h,z))==AIR and s.startswith("minecraft:stripped_spruce_log")):
                    raise ValueError(f"Lane meets {s} at {x,h,z}")
                self.put(x,h,z,AIR)
            self.guard(x,h,z)

    def race_and_lift(self):
        combined={}
        for line in LINES:
            for p,value in corridor(line,2.65).items():
                if p not in combined or value[0]<combined[p][0]:
                    combined[p]=value
        # Give a long toboggan room to swing wide where the red and blue routes
        # diverge, and fair the terminal slope into the public park apron.
        for branch in (LEAD[-3:]+TUNNEL[1:7],):
            for p,value in corridor(branch,3.8).items():
                if p not in combined: combined[p]=value
        for (x,z),(_,y) in combined.items():
            # Taper the last two blocks flush into the existing paved park apron.
            if x<=-152 and z>=139 or z>=144 or x>=-130 and z>=109:
                continue
            if z>=136: y=max(y,street_height(x)+1)
            skyline=[h for h in range(math.floor(y)-2,math.ceil(y)+1)
                     if (self.state(x,h,z) or "").startswith("jugcraft:victorian")]
            if skyline:
                y=max(y,max(skyline)+2)
            if (x,z)==(-138,114):
                # The rear corner of the gallery passes over an existing garden lamp.
                y=max(y,-28)
            self.floor(x,z,y)
        self.lane.update(self.surfaces)
        # Continuous outer timbers and transverse sleepers connect the bearing
        # piles beneath the snow. Nothing hangs into the civic stair underpass.
        for (x,z),(dist,y) in combined.items():
            under=math.floor(y)-2
            if self.state(x,under,z)==AIR and (dist>=1.5 or z%4==0):
                self.put(x,under,z,S("stripped_spruce_log",axis="z" if dist>=1.5 else "x"))
            if 93<=z<=102 and x<=-149 and dist>=2.18 and (x,z) in self.lane:
                # Packed outer bank catches a wide turn on the short red line.
                yy=math.ceil(y)
                if self.state(x,yy,z)==AIR:
                    self.put(x,yy,z,HALF_SNOW)
        for (x,z),(_,y) in corridor(TOW,1.45).items():
            if (x,z) in self.lane:
                if abs(self.surfaces[x,z]-y)>1.5:
                    # The downhill hairpin flies OVER the outside lift. Preserve
                    # its separate snow deck and the headroom beneath it.
                    upper=self.surfaces[x,z]
                    if upper<y+4: raise ValueError(f"Lift/race conflict {x,z,y,upper}")
            self.floor(x,z,y)
            if self.state(x,math.floor(y)-2,z)==AIR:
                self.put(x,math.floor(y)-2,z,S("spruce_planks"))
        for x in range(-153,-150):
            for z in range(138,141):
                self.floor(x,z,-47)
        # The bell leaves a generous coast-out. Keep the last turn outside the
        # drive housing, then approach grip one from the flat public side.
        for (x,z) in corridor(RETURN,1.78):
            if z>144 or x>=-153 and z<140: continue
            if any(self.state(x,y,z)!=AIR and not trim(self.state(x,y,z)) for y in range(-47,-44)):
                continue
            self.floor(x,z,-47)
        # The natural park apron beyond the final turn is part of the runout.
        # Survey the existing paving so it is included in the clearance check and test fixture.
        for x in range(-156,-144):
            for z in range(139,148):
                y=street_height(x)
                p=(x,y,z)
                if p not in self.blocks and self.base[p]!=AIR:
                    self.guards[p]=self.base[p]
        # Bearing piles are off the street and outside the preserved cellar.
        for x,z in ((-153,82),(-151,87),(-153,104),(-151,119),(-151,130),
                    (-146,76),(-139,76),(-136,88),(-147,92),(-147,103),
                    (-133,87),(-130,105),(-143,110),(-145,119),(-148,131)):
            if (x,z) not in self.surfaces: continue
            high=math.floor(self.surfaces[x,z])-2
            for y in range(high,-53,-1):
                if self.state(x,y,z)!=AIR: break
                self.put(x,y,z,BEAM)
        self.place_lift()

    def place_lift(self):
        for index,(x,y,z) in enumerate(TOW):
            summit=index==len(TOW)-1
            facing="north" if not summit and TOW[index+1][2]<z else "east"
            name="tow_summit_handle" if summit else "tow_handle"
            self.put(x,y+1,z,S("jugcraft:"+name,facing=facing,number=index+1))
        # The drive-wheel axle and the mushroom stop sit at hand height on two
        # bolted feet. The park apron has room to line up from either side.
        self.put(-152,-47,139,S("polished_blackstone"))
        self.put(-153,-47,139,S("waxed_cut_copper"))
        self.put(*LOWER_WHEEL,S("jugcraft:tow_drive_wheel",facing="north",powered=True))
        self.put(*STOP,S("jugcraft:tow_stop_lever"))
        # Physical supports for the return rope. The inside posts stand back
        # from the rider; each timber arm carries a high overhead sheave.
        for i in (1,3,5,7,8):
            x,y,z=TOW[i]
            px=x-2
            self.pier(px,z,y+3)
            self.box(px,y+4,z,x,y+4,z,S("stripped_spruce_log",axis="x"))
            self.put(x-1,y+3,z,S("grindstone",face="ceiling",facing="east"))
        # Snap the rope's end heights at every cell boundary. The next section
        # starts at exactly the height where the previous section ends.
        for (x,y,z),(end_x,end_y,end_z) in zip(TOW,TOW[1:]):
            length=abs(end_x-x)+abs(end_z-z)
            dx,dz=(end_x-x)//length,(end_z-z)//length
            for i in range(length):
                a=round(2*(y+3+(end_y-y)*i/length))
                b=round(2*(y+3+(end_y-y)*(i+1)/length))
                xx,zz=x+dx*i,z+dz*i
                self.put(xx,a//2,zz,S("jugcraft:tarred_tow_rope",
                            facing="north" if dz else "east",rise=b-a,high=bool(a%2)))
        for x,y,z in TOW:
            self.put(x,y+2,z,S("jugcraft:tarred_tow_rope",facing="north",rise=3,high=False))
        # The rope rounds the large sheave at the direction change. Its housing
        # is carried on the outboard cantilever above the rider's clearance.
        self.put(-152,-20,76,S("grindstone",face="ceiling",facing="north"))
        self.put(-134,-20,76,S("jugcraft:tarred_tow_rope",facing="east",rise=0,high=False))
        self.put(-152,-44,138,S("jugcraft:tarred_tow_rope",facing="north",rise=0,high=False))
        self.put(-152,-44,139,S("grindstone",face="ceiling",facing="east"))
        # The cab hangs off a single bracket behind the axle. The stopping
        # handle can be reached from both the park walk and the loading snow.
        # Hang the cab off the axle bed. Its bracing stays out of the wide
        # snow turnaround used by the long toboggan.
        self.pier(-152,140,-43)
        self.put(-152,-43,140,S("stripped_spruce_log",axis="z"))
        self.box(-153,-43,139,-151,-43,139,S("stripped_spruce_log",axis="x"))
        self.box(-154,-42,137,-151,-42,140,S("waxed_exposed_cut_copper_slab",type="bottom"))
        self.put(-154,-44,139,S("lantern",hanging=True))
        self.put(-151,-44,138,S("oxidized_copper_trapdoor",facing="south",half="top",open=True))

    def pier(self,x,z,top):
        for y in range(top,-54,-1):
            old=self.state(x,y,z)
            if old!=AIR and not trim(old):break
            self.put(x,y,z,BEAM)

    def arch(self,x,y,z,half,theme):
        for dx in (-half,half):
            self.pier(x+dx,z,y+3)
            self.put(x+dx,y+4,z,theme)
        self.box(x-half+1,y+4,z,x+half-1,y+4,z,S("stripped_spruce_log",axis="x"))
        for dx in range(-half+1,half):
            self.put(x+dx,y+5,z,S("dark_oak_slab",type="bottom"))
        for dx in (-half+1,half-1):
            self.put(x+dx,y+3,z,S("lantern",hanging=True))

    def finish(self):
        self.arch(-134,-23,82,4,S("red_wool"))
        self.put(-138,-23,82,S("jugcraft:lantern_hill_start_gate",facing="north",open=False))
        self.put(-130,-23,82,S("jugcraft:lantern_hill_start_gate",facing="south",open=False))
        self.put(*ROUTE["board"],S("jugcraft:lantern_hill_record_board",facing="west"))
        # A short enclosed gallery on the outer curve. The far side is open to
        # the harbour and pairs of amber lamps light the way through the ribs.
        for z in (97,101,105):
            self.arch(-128,-24,z,4,S("waxed_cut_copper"))
        self.box(-132,-19,98,-124,-19,100,S("spruce_slab",type="bottom"))
        self.box(-132,-19,102,-124,-19,104,S("spruce_slab",type="bottom"))
        # Numbered pennants sit just outside each decision and clear the runners.
        for number,(x,y,z,direction) in enumerate((
            (-147,-25,91,"south"),(-147,-28,104,"north"),(-135,-25,93,"west"),
            (-134,-27,111,"south"),(-143,-35,121,"west"),(-150,-41,134,"east")),1):
            self.pier(x,z,y)
            self.put(x,y+1,z,S("jugcraft:lantern_hill_slalom_flag",facing=direction,number=number))
        for x,y,z,color in ((-141,-24,87,"yellow"),(-145,-25,94,"red"),(-148,-26,92,"red"),
                            (-148,-28,103,"red"),(-136,-25,97,"cyan"),(-136,-29,109,"cyan"),
                            (-145,-34,121,"yellow"),(-149,-37,125,"yellow"),(-150,-40,133,"yellow")):
            if (x,z) in self.lane: continue
            self.pier(x,z,y+1)
            self.put(x,y+2,z,S(color+"_wool"))
            self.put(x,y+3,z,S("lantern"))
        # Straw pads soften the outside of the tight turn and the park exit.
        for x,z in ((-150,92),(-152,93),(-153,95),(-146,134),(-144,136)):
            if (x,z) not in self.lane:
                near=min(self.lane,key=lambda p:(p[0]-x)**2+(p[1]-z)**2)
                h=math.floor(self.surfaces[near])
                if self.state(x,h,z)==AIR:
                    self.put(x,h-1,z,PLANK)
                    self.put(x,h,z,S("hay_block"))
        self.pier(-150,135,-39)
        self.box(-150,-38,135,-148,-38,135,S("stripped_spruce_log",axis="x"))
        self.put(-148,-39,135,S("bell",attachment="ceiling",facing="west"))
        ROUTE["bell"]=[-148,-39,135]

    def buildings(self):
        # The hut is a small open cabin above the summit turn, with a side
        # service door for the goblin operator and a direct walk to the launch.
        self.box(-151,-24,72,-144,-24,75,PLANK)
        for x,z in ((-151,72),(-144,72),(-151,74),(-146,74)):
            self.pier(x,z,-25)
        self.box(-151,-23,72,-144,-21,72,S("weathered_cut_copper"))
        self.box(-151,-23,73,-151,-21,75,S("spruce_planks"))
        self.box(-150,-22,72,-147,-22,72,S("yellow_stained_glass"))
        self.pier(-144,75,-20)
        self.box(-152,-20,71,-143,-20,75,S("dark_oak_slab",type="top"))
        self.box(-152,-19,71,-143,-19,73,S("waxed_cut_copper_slab",type="bottom"))
        self.put(-146,-21,74,S("lantern",hanging=True))
        self.put(-150,-23,73,S("smithing_table"))
        # Sledwright open shop and parking apron connected to the middle street.
        self.box(-136,-24,73,-126,-24,82,PLANK)
        for x in range(-137,-129):
            for z in range(80,84):
                self.floor(x,z,-23)
        self.box(-129,-24,69,-122,-24,79,PLANK)
        self.box(-129,-23,69,-122,-20,69,S("stripped_spruce_log",axis="x"))
        self.box(-122,-23,70,-122,-20,79,PLANK)
        for x in (-129,-122):
            for z in (69,79):
                self.pier(x,z,-19)
        self.box(-129,-22,69,-124,-21,69,S("light_gray_stained_glass"))
        self.box(-130,-19,68,-121,-19,80,S("dark_oak_slab",type="bottom"))
        self.box(-130,-18,68,-121,-18,74,S("spruce_slab",type="bottom"))
        self.box(-130,-17,68,-121,-17,71,S("dark_oak_slab",type="bottom"))
        for x in (-129,-123):
            self.put(x,-20,78,S("lantern",hanging=True))
        for x,z in ((-129,69),(-122,69),(-129,79),(-122,79),(-130,73)):
            self.pier(x,z,-25)
        self.box(-133,-24,73,-121,-24,81,PLANK)
        self.box(-130,-24,68,-121,-24,79,PLANK)
        self.put(-123,-23,70,S("crafting_table"))
        for x in (-127,-126,-125):
            self.put(x,-22,70,S("spruce_shelf",facing="south"))
        # An inverted runner build on two trestles. A pair of long red rails
        # projects beyond the slatted seat so the piece reads from across the bay.
        for x in (-128,-125):
            for z in (73,75):
                self.put(x,-23,z,S("spruce_fence"))
        self.box(-128,-22,73,-125,-22,75,S("spruce_slab",type="bottom"))
        for z in (73,75):
            self.box(-128,-21,z,-125,-21,z,S("red_carpet"))
        # A six-rise timber stair to the approach; course traffic stays above
        # the existing street. The bottom landing meets the original walk.
        for i in range(7):
            z=73-i
            y=-24-i
            for x in range(-132,-129):
                self.put(x,y,z,S("spruce_stairs",facing="south"))

    def write(self):
        self.race_and_lift()
        self.buildings()
        self.finish()
        changes=[[*p,self.base[p],s] for p,s in sorted(self.blocks.items(),key=lambda v:(v[0][1],v[0][0],v[0][2]))]
        guards=[[*p,s] for p,s in sorted(self.guards.items())]
        assert len(changes)+len(guards)<=8192
        plan={"origin":list(ORIGIN),"changes":changes,"guards":guards}
        ROUTE["rideLines"] = {
            name:[[x+.5,y,z+.5] for x,y,z in points]
            for name,points in (("lead",LEAD),("hairpin",HAIRPIN),("tunnel",TUNNEL),("runout",RUNOUT),("return",RETURN),("tow",TOW))
        }
        data=json.dumps(plan,separators=(",",":")).encode()
        (DATA/"western_lanternhill.json.gz").write_bytes(gzip.compress(data,compresslevel=9,mtime=0))
        (DATA/"lantern_hill_route.json").write_text(json.dumps(ROUTE,indent=2)+"\n",encoding="utf8")
        print(len(changes),"fitted blocks,",len(guards),"clearance cells")


def trim(s):
    if s is None: return False
    name=s.split("[")[0].split(":")[1]
    return name in {"grass_block","dirt","poppy","dandelion","fern","oxeye_daisy","blue_orchid",
                    "allium","cornflower","gravel","andesite","azalea","short_grass"} or name.endswith("_leaves")


if __name__=="__main__":
    Hill().write()

