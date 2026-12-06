"""Eight hands-on schools at Frostward. North is the student's side of each desk."""
from home_art import model, paint, noise, palette, octagon
from blush_art import bar as b, disk
from home_art import stamp


def cut(rows,cx,top,cz,u,d,**ink):
    return list(stamp(rows,cx+len(rows[0])*u/2,top,cz-d/2,u,d,ink))

W,O,D,G,B,I,S,P,T,L,R,V,F,A,C,E,J,H,N,U="walnut oak ebony gilt bronze iron slate cream linen leaf ruby wine pine butter clay reed jade honey college_lapis college_velvet".split()
ICE="practice_ice"
MINT="practice_mint"
SUN="practice_sun"
ASH="practice_ash"
DEPTH="practice_depth"
# Each kit has a working instrument, a reference book, a tiled bench, a floor
# compass and six specimens or attachments. The floor icon repeats on the book.
SCHOOLS={
 "radiance":("Radiance","gold_nugget","yellow_dye",SUN,G,"Lumen Comparator","glowstone_dust spyglass gold_ingot",
    [("beam_splitter","Three Ray Prism","amethyst_shard glass yellow_dye"),
     ("sun_mirror","Tilting Sun Mirror","gold_ingot glass copper_ingot"),
     ("lux_steps","Brightness Stair","torch lantern glowstone_dust"),
     ("iris_wheel","Aperture Wheel","iron_nugget spyglass yellow_dye"),
     ("solar_orb","Sun in a Cage","glowstone gold_nugget iron_chain"),
     ("phial_bank","Luminous Specimen Rack","glass_bottle glow_ink_sac glow_berries")]),
 "ember":("Ember","copper_ingot","orange_dye",V,C,"Calorimeter","furnace clock copper_ingot",
    [("crucibles","Nested Crucibles","flower_pot brick charcoal"),
     ("heat_scale","Kiln Colour Scale","magma_cream red_dye yellow_dye"),
     ("char_samples","Fuel Sample Tray","coal charcoal blaze_powder"),
     ("flame_guard","Perforated Kiln Screen","copper_grate bricks"),
     ("kiln_gloves","Quilted Kiln Gloves","leather orange_wool string"),
     ("quench_pot","Quenching Pot","cauldron iron_nugget blue_dye")]),
 "rime":("Rime","snow_block","light_blue_dye",N,ICE,"Ice Trial Cabinet","ice packed_ice redstone_lamp",
    [("ice_core","Banded Ice Core","packed_ice quartz calcite"),
     ("frost_lens","Crystal Inspection Lens","spyglass snowball copper_ingot"),
     ("cold_box","Insulated Sample Box","chest white_wool snowball"),
     ("snow_gauge","Snow Depth Gauge","snow stick iron_ingot"),
     ("frost_flower","Hoarfrost Rosette","glass_pane snowball quartz"),
     ("ice_stack","Three Ice Specimens","ice packed_ice blue_ice")]),
 "strata":("Strata","brick","brown_dye",W,H,"Keystone Frame","chiseled_stone_bricks copper_ingot quartz",
    [("arch_left","Left Springing Stone","stone_brick_stairs copper_ingot red_dye"),
     ("arch_right","Right Springing Stone","stone_brick_stairs copper_ingot blue_dye"),
     ("fault_model","Slipping Fault Model","granite calcite deepslate"),
     ("plumb","Brass Plumb Bob","gold_nugget string brick"),
     ("geode","Split Crystal Geode","amethyst_shard calcite smooth_basalt"),
     ("rock_sieve","Geologist's Sieve","iron_bars gravel raw_gold")]),
 "tempest":("Tempest","copper_bulb","cyan_dye",DEPTH,J,"Open Sky Register","compass copper_ingot daylight_detector",
    [("wind_cups","Copper Wind Cups","bowl copper_ingot iron_bars"),
     ("wind_sock","Striped Wind Sock","red_wool white_wool bamboo"),
     ("cloud_mobile","Cloud and Rain Model","white_wool string light_blue_dye"),
     ("pressure","Aneroid Dial","clock copper_ingot glass_pane"),
     ("rain_glass","Rain Collector","glass_bottle iron_nugget water_bucket"),
     ("signal_flags","Weather Signal Flags","stick yellow_wool blue_wool")]),
 "verdance":("Verdance","moss_block","lime_dye",F,MINT,"Harvest Lens","spyglass wheat_seeds emerald",
    [("seedlings","Seedling Flat","wheat_seeds dirt flower_pot"),
     ("press_leaf","Botanical Press","book fern string"),
     ("root_glass","Root Study Window","glass dirt carrot"),
     ("fern_arch","Climbing Fern Trellis","vine fern stick"),
     ("rose_cloche","Winter Rose Cloche","poppy glass gold_nugget"),
     ("sprout_jars","Sprouting Jars","glass_bottle beetroot_seeds moss_block")]),
 "echo":("Echo","amethyst_shard","purple_dye",U,N,"Memory Carillon","note_block copper_ingot amethyst_shard",
    [("note_low","Low Archive Bell","gold_ingot note_block blue_dye"),
     ("note_mid","Middle Archive Bell","gold_ingot note_block green_dye"),
     ("note_high","High Archive Bell","gold_ingot note_block yellow_dye"),
     ("wax_rolls","Wax Recording Rolls","honeycomb paper copper_ingot"),
     ("tuning_forks","Graduated Tuning Forks","iron_ingot iron_nugget amethyst_shard"),
     ("ear_trumpet","Brass Listening Horn","gold_ingot copper_ingot leather")]),
 "hollow":("Hollow","blackstone","black_dye",ASH,U,"Shadow Lantern","tinted_glass soul_lantern ink_sac",
    [("shadow_screen","Ivory Shadow Screen","paper black_dye bamboo"),
     ("night_mask","Eclipse Mask","blackstone gold_nugget bone_meal"),
     ("night_moth","Night Moth Case","purple_dye black_wool glass_pane"),
     ("ink_well","Twin Inkwells","ink_sac glow_ink_sac feather"),
     ("mirror_shards","Broken Night Mirror","tinted_glass amethyst_shard obsidian"),
     ("veil","Veiled Bust","quartz gray_wool black_dye")])
}
ICONS={
 "radiance":["...x...","..xxx..",".x...x.","x..x..x",".x...x.","..xxx..","...x..."],
 "ember":["....x..","...xx..",".x.xxx.",".xxxxxx","xxx.xxx","xx...xx",".xxxxx."],
 "rime":["x..x..x",".x.x.x.","..xxx..","xxxxxxx","..xxx..",".x.x.x.","x..x..x"],
 "strata":["..xxx..",".x...x.","x.....x","xx...xx",".x...x.",".x...x.","xx...xx"],
 "tempest":["...xxx.","..xxx..",".xxx...",".xxxxx.","...xx..","..xx...","..x...."],
 "verdance":[".....xx","...xxxx","..xx.xx",".xx.xx.",".x.xx..",".xxx...","x......"],
 "echo":["...xx..","...x.x.","...x..x","...x...","..xx...",".xxx...",".xx...."],
 "hollow":["..xxx..",".xx....","xx.....","xx...x.","xx.....",".xx...x","..xxxx."]}
DESIGNS=[]
for k,(name,token,dye,base,edge,machine,ingredients,samples) in SCHOOLS.items():
    DESIGNS.extend([("lab_"+k,machine,ingredients+" polished_andesite","pickaxe","fire"),
        ("manual_"+k,name+" Practical Handbook","book feather "+token,"axe","facing"),
        ("bench_"+k,name+" Teaching Bench","spruce_planks polished_andesite "+token+" "+dye,"axe","facing"),
        ("medallion_"+k,name+" Floor Medallion","smooth_stone "+token+" "+dye,"pickaxe","facing")])
    for key,title,recipe in samples:
        DESIGNS.append((key,title,recipe+" dark_oak_slab","pickaxe" if key.startswith(("arch_","note_")) or key in
                        ("crucibles","quench_pot","geode","ice_core","fault_model","flame_guard","mirror_shards","veil") else "axe","facing"))
TONES={ICE:"49718e 67aac0 8fd8e8 bdeaf5 f4ffff",MINT:"37663c 609546 8ac856 b7dc72 def594",
       SUN:"9f5714 cd8026 f2ae30 ffda60 ffffbe",ASH:"151425 201e32 2b2942 393453 524e67",
       DEPTH:"122943 174365 206180 318197 5ba2ab",N:"263455 304373 414d82 455596 5063a2",
       U:"38233e 482952 552c60 633872 723e76"}
def shades(m):
    if m in TONES:return [tuple(bytes.fromhex(v)) for v in TONES[m].split()]
    return palette(m)

def tile(k,base,edge):
    back,trim,symbol,dark=map(shades,(base,edge,P,D))
    def pixel(x,y):
        a,c=abs(2*x-31),abs(2*y-31)
        r=max(a,c,(a+c)*.7)
        color=dark if r>30 else trim if 26<=r<29 else back
        if min(a,c)<3 and 21<=r<=25:color=trim
        if max(a,c)<15 and ICONS[k][(y-9)//2][(x-9)//2]=="x":color=symbol
        return color[min(4,(noise(x,y)+noise(x//4,y//4))//45)]
    return paint(32,pixel)

def paintings():
    out={}
    for mat in (ICE,MINT,SUN,ASH,DEPTH):
        ramp=shades(mat)
        out[mat]=paint(16,lambda x,y:ramp[min(4,(noise(x,y)+noise((x+y//3)%16,y//4))//46)])
    for k,(_,_,_,base,edge,*rest) in SCHOOLS.items():out["practice_"+k]=tile(k,base,edge)
    return out

def rim(x,y,z,w,h,u,d,mat):
    return [b(x,y,z,w,u,d,mat),b(x,y+h-u,z,w,u,d,mat)]+[b(x+s*(w-u)/2,y+u,z,u,h-2*u,d,mat) for s in (-1,1)]

def bench(k,base,edge):
    face={"*":base,"north":"practice_"+k+"!","south":"practice_"+k+"!"}
    out=[b(8,0,8,16,1,16,D),b(8,1,8,15,12.7,15,W),b(8,13.7,8,16,.6,16,edge),
         b(8,14.3,8,16,1.7,16,S),b(8,2,8,11,11,15.3,face)]
    for x in (1.4,14.6):
        out+=[b(x,1,8,1.7,12.7,15.7,base),b(x,2,8,1.85,.8,15.88,B),b(x,11.9,8,1.85,.8,15.88,B)]
    return out

def book(k,base,edge):
    out=[b(8,0,8,9,.42,12,base),b(8,.42,8,8.5,1.26,11.4,T),
         b(8,1.68,8,9,.42,12,{"*":base,"up":"practice_"+k+"!"}),
         b(3.8,0,8,1.05,2.1,12,base),b(9,1.1,2,1,.2,2.8,edge)]
    for z in (3,5,11,13):out.append(b(3.8,0,z,1.16,2.18,.44,G))
    return out

def baseplate(base,edge,lit):
    return [b(8,0,8,14,1,13,D),b(8,1,8,13,1.6,12,base),b(8,2.6,8,13.5,.36,12.5,edge),
            b(8,1.31,1.9,4,.8,.36,A if lit else I,glow=12 if lit else 0)]

def needle(x,y,z,angle,length,mat):
    return b(x,y,z,.42,length,.28,mat,turn=("z",angle,[x,y,z]))

def dial(x,y,z,angle):
    return [b(x,y,z,7,6,.85,B),b(x,y+.4,z-.54,6,5.2,.35,P),needle(x,y+2,z-.86,angle,2.51,R),
            b(x,y+1.72,z-1,.78,.78,.3,D)]+[b(x+i,y+4.68-abs(i)*.26,z-.77,.34,.38,.17,I) for i in range(-2,3)]

def crystal(x,y,z,h,m,lit=False):
    glow=10 if lit else 0
    return [b(x,y,z,h*.38,h*.72,h*.38,m,glow=glow),b(x,y+h*.72,z,h*.27,h*.17,h*.27,m,glow=glow),
            b(x,y+h*.89,z,h*.14,h*.11,h*.14,P if lit else m,glow=glow)]

def bell(x,y,z,r):
    return disk(x,y,z,r,.55,G)+disk(x,y+.55,z,r*.76,r,G)+[b(x,y+r+.55,z,r,.7,r,B),b(x,y-.68,z,.65,.71,.65,D)]

def plant(x,y,z,h,m):
    out=[b(x,y,z,.42,h,.45,F)]
    for s in (-1,1):
        out.extend([b(x+s*.77,y+h*.48,z,1.37,.56,.89,m),b(x+s*1.52,y+h*.48+.52,z,1,.73,1,m)])
    out+=[b(x,y+h,z,1.3,1.22,1,m)]
    return out

def instrument(k,base,edge,on):
    a=baseplate(base,edge,on)
    light=SUN if on else S
    if k=="radiance":
        # Pivoted mirror, test slot, graduated scale and brass carriage.
        a+=rim(8,3,10,11,11,1,1.4,B)+dial(8,7,9.4,45 if on else -45)
        a+=disk(8,3,5,3,.65,G)+crystal(8,3.65,5,3.2,light,on)
        for x in (3,13):a+=[b(x,3,6,1,5,1,B),b(x,8,6,2,2,2,light,glow=12 if on else 0)]
    if k=="ember":
        a+=octagon(8,3,9,5,7,I)+octagon(8,10,9,5.22,.66,B)
        a+=dial(8,8,5,45 if on else -45)
        a+=[b(8,4,3.95,6,3,.55,SUN if on else D,glow=12 if on else 0)]
        for x in (6,8,10):a.append(b(x,4,3.6,.44,3,.31,B))
        for x in (3,13):a+=[b(x,4,10,1,9,1,B),b((x+8)/2,12,10,5,1,1,B)]
        a+=disk(8,11,10,1.42,3.8,G)
    if k=="rime":
        a+=rim(8,3,9,11,10,1,8,N)
        a+=[b(8,4,12.7,9,8,.42,DEPTH),b(8,11,9,6,.9,4,SUN if on else S,glow=12 if on else 0)]
        if on:a+=octagon(8,4,9,3,.35,DEPTH)
        else:a+=[b(8,4,9,4.5,4.5,4.5,ICE),b(9.4,7.4,6.7,.46,.67,.13,P)]
        for x in (3,13):a.extend([b(x,13,9,1,.63,3,B),b(x,5,4.7,1.24,6,.6,J)])
    if k=="strata":
        a+=rim(8,3,10,12,11,.7,1,B)
        a.extend([b(8,12,8,1,.87,4,G),b(8,10.5,8,4,2,4,T),b(8,9,8,2.8,1.5,4,H),
                  b(8,10,5.9,1,1,.25,light,glow=10 if on else 0)])
        for x in (2,14):a+=[b(x,3,8,2,2,5,S),b(x,5,8,3,1,5,T)]
        for x in (3,13):a.extend([b(x,11,8,6,1.5,5,H),b(x,12.5,8,6,.65,5,T)])
    if k=="tempest":
        a+=dial(8,3,5,22.5 if on else -22.5)
        a+=[b(8,3,9,1.3,11,1.3,B),b(8,13,9,13,.58,.7,G),b(2,12,9,2,2.5,.7,G),
            b(14,12,9,1.4,2.5,.74,C),b(12.8,12.5,9,1,1.5,.74,C),b(8,14,9,1.6,1.5,1.6,light)]
        for x in (3,13):a+=disk(x,3,8,1.35,.7,S)+[b(x,3.7,8,1,4,.9,ICE),b(x,7.7,8,1.3,.5,1.3,G)]
    if k=="verdance":
        a+=tray(8,3,8,7,6,2,W)+[b(8,4,8,5.5,.65,4.5,D)]+plant(8,4.65,8,3,MINT)
        a+=rim(8,6,4,7,6,.57,.65,G)+[b(4,3,4,1,7,1,B),b(3,8,4,2,.72,.7,G),b(10,10,4,.43,.84,.36,ICE)]
        if on:a+=disk(8,8.6,8,1.8,.7,A)+[b(8,9.3,8,.9,.45,.9,C)]
        else:a.append(b(8,8.6,8,.9,1,.9,L))
    if k=="echo":
        a+=rim(8,3,9,13,12,1.3,2,W)
        for i,x in enumerate((4,8,12)):
            a+=[b(x,10.5+i*.5,9,.48,3.4-i*.5,.48,B),b(x,3,4,2,.5,2,[N,L,A][i])]
            a+=bell(x,8+i,9,1.95-.28*i)
        a+=[b(8,14.8,9,3,.66,2,light)]
    if k=="hollow":
        a+=rim(8,3,10,12,11,1,1.5,W)
        a.append(b(8,4,10,10,9,.45,P if on else ASH))
        if on:
            a+=cut(["...x...","..xxx..",".xxxxx.","xxx.xxx","xx...xx",".xxxxx.","...x..."],8,12,9.6,1,.24,x=D)
        a+=disk(8,3,4,2,1,B)+[b(8,4,4,2.5,2.5,2.5,light,glow=12 if on else 0),b(8,6.5,4,3,.44,3,G)]
    return a

def tray(x,y,z,w,d,h,mat):
    return [b(x,y,z,w,.6,d,mat)]+[b(x,y+.6,z+s*(d-.55)/2,w,h-.6,.55,mat) for s in (-1,1)]+[
        b(x+s*(w-.55)/2,y+.6,z,.55,h-.6,d-1.1,mat) for s in (-1,1)]

def light_lab():
    o={}
    a=[b(8,0,8,14,1,9,D)]
    for i in range(5):a.append(b(8,1+i*1.4,8,8-i*1.4,1.4,4,ICE if i%2 else J))
    a.append(b(2.5,3.9,8,3,.45,.48,P))
    for i,m in enumerate((R,SUN,MINT,DEPTH)):a.append(b(12,2.2+i,8,5,.43,.46,m))
    o["beam_splitter"]=a
    o["sun_mirror"]=disk(8,0,8,4,1,W)+[b(8,1,8,.9,6,.9,G),
        b(8,5,8,8,8,1,G,turn=("x",-22.5,[8,9,8])),
        b(8,5.7,7.39,6.6,6.6,.26,ICE,turn=("x",-22.5,[8,9,8])),
        b(9.6,9.1,7.2,.55,1.6,.19,P,turn=("x",-22.5,[8,9,8]))]
    o["lux_steps"]=[]
    for i,m in enumerate((C,H,A,SUN)):
        x=3.5+i*3
        o["lux_steps"]+=[b(x,0,8,3,2+i*2,7,W),b(x,2+i*2,8,2.9,.5,6.9,B),b(x,2.5+i*2,8,2,2,2,m,glow=3+i*4)]
    o["iris_wheel"]=[b(8,0,8,9,1,6,D),b(8,1,8,.87,3,.87,B)]+cut(
        ["...gggg...","..giiiig..",".giigiiig.","giigggiiig","giig..ggig","gigg..giig",
         "giiigggiig",".giiigiig.","..giiiig..","...gggg..."],8,13,8,1,1.3,g=G,i=I)
    o["solar_orb"]=disk(8,0,8,5,1,B)+disk(8,4,8,3.2,4,SUN)+[b(8,3,8,4,6,4,A),b(8,1,8,1,2,1,G)]
    for z in (4,12):o["solar_orb"]+=rim(8,1,z,9,10,.44,.44,G)
    o["solar_orb"]+=[b(x,10.58,8,.43,.43,8,G) for x in (3.72,12.28)]
    o["phial_bank"]=tray(8,0,8,14,5,1.7,W)
    for x,m in zip((3.5,6.5,9.5,12.5),(MINT,ICE,SUN,V)):
        o["phial_bank"]+=[b(x,.6,8,2.4,4,2.4,m,glow=7),b(x,4.6,8,1.1,1.7,1.1,J),b(x,6.3,8,1.35,.64,1.35,E),b(x+.5,2.3,6.74,.34,1.4,.14,P)]
    o["crucibles"]=[]
    for x,z,r,h in ((5,10,3.7,4),(11,6,3,2.7),(11,11,1.9,1.7)):
        o["crucibles"]+=disk(x,0,z,r*.76,h*.6,C)+disk(x,h*.6,z,r,h*.4,C)+disk(x,h,z,r*.78,.06,D)
    o["heat_scale"]=[b(8,0,8,15,1,5,D),b(8,1,9,15,5.7,1,W)]
    for i,m in enumerate((V,R,C,SUN,A,P)):
        o["heat_scale"]+=[b(2.5+i*2.2,1.4,8,2,4.6,.9,m,glow=i*2),b(2.5+i*2.2,1.6,7.5,.4,.5,.16,D)]
    o["char_samples"]=tray(8,0,8,15,8,2,W)
    for x,m in ((3.5,I),(8,D),(12.5,C)):
        o["char_samples"]+=[b(x,.6,8,3.8,1.7,5,m),b(x-.5,2.3,8,2.1,.78,2,m),b(x,2.3,9,1,.6,1,S if x<10 else SUN)]
    o["flame_guard"]=rim(8,0,8,14,12,1,1,B)
    for i in range(5):
        o["flame_guard"]+=[b(3+i*2.5,1,8,.48,10,.45,B),b(8,2+i*2,8,12,.39,.44,B)]
    for x in (1.5,14.5):o["flame_guard"].append(b(x,0,8,1.4,1,5,I))
    o["kiln_gloves"]=[]
    for s in (-1,1):
        x=8+s*3.2
        o["kiln_gloves"]+=[b(x,0,8,4,1.7,7,W),b(x,0,12,4.6,2,3,V),b(x+s*2.4,0,8,1.4,1.5,3,W)]
        for z in (5,6.5,8,9.5):o["kiln_gloves"].append(b(x,1.7,z,3.9,.12,.24,C))
    o["quench_pot"]=octagon(8,0,8,5,6,I)+octagon(8,6,8,5.45,.77,S)+octagon(8,6.77,8,4.7,.08,DEPTH)
    for x in (2,14):o["quench_pot"]+=rim(x,4,8,3,2.5,.41,.65,B)
    return o


def cold_lab():
    o={}
    o["ice_core"]=disk(8,0,8,4,1,S)
    y=1
    for h,m in ((2,N),(1,P),(3,ICE),(.5,S),(2,J),(1,T),(3,ICE)):
        o["ice_core"]+=disk(8,y,8,2.45,h,m)
        y+=h
    o["ice_core"]+=[b(6.7,2,5.5,.3,9,.14,P)]
    o["frost_lens"]=[b(8,0,8,10,1,9,W),b(11,1,9,1,9,1,B),b(9,9,9,4,1,1,G),b(7,7,9,2,3,2,I),
        b(7,6.6,9,2.6,.4,2.6,ICE),b(7,10,9,1.5,3,1.5,B),b(7,13,9,2,.7,2,I),
        b(7,1,9,4,.25,4,P),b(7,1.25,9,1.4,.6,1.4,ICE)]
    o["cold_box"]=tray(8,0,8,13,10,6,N)+[b(8,5,8,11.75,.7,8.75,T),b(8,6,12.55,13,8,.9,N),
        b(8,6.6,12,11.7,6.8,.34,P),b(8,4,2.85,2,1.7,.4,G)]
    for x in (4,8,12):o["cold_box"]+=crystal(x,5.7,8,2.5,ICE)
    o["snow_gauge"]=disk(8,0,8,4,1,S)+[b(8,1,8,2,14,1,P)]
    for i in range(13):o["snow_gauge"].append(b(7.6 if i%2 else 8,1.5+i,7.4,1 if i%2 else 2,.35,.2,N if i<10 else R))
    o["frost_flower"]=disk(8,0,8,4,1,N)+[b(8,1,8,.55,3,.55,G)]
    o["frost_flower"]+=cut(["...x.x.x...",".x..xxx..x.","..x..x..x..","x..x.x.x..x",".x..xxx..x.","xxxxxcxxxxx",
        ".x..xxx..x.","x..x.x.x..x","..x..x..x..",".x..xxx..x.","...x.x.x..."],8,14,8,1,.8,x=ICE,c=P)
    o["ice_stack"]=[b(8,0,8,15,.8,6,I)]
    for x,m in zip((3.3,8,12.7),("mc_ice","mc_packed_ice","mc_blue_ice")):
        o["ice_stack"]+=[b(x,.8,8,4.1,4.1,4.1,m+"!"),b(x+1.2,3,5.92,.48,1.3,.14,P)]
    for k,s,ink in (("arch_left",-1,R),("arch_right",1,N)):
        x=8-4*s
        a=[b(8,0,8,16,1,10,S),b(x,1,8,6,1,6,T),b(x,2,8,4.5,4,5,H),b(x,6,8,5.2,.77,5.3,G)]
        for i in range(4):
            width=(4,4,5,6)[i]
            a.append(b(x+s*[.45,2.6,5.7,9][i],6.8+i*1.38,8,width,1.38,5,T if i%2 else H))
        a.append(b(x,3,5.4,2,2,.21,ink))
        o[k]=a
    o["fault_model"]=[b(8,0,8,15,1,10,D)]
    for x,shift in ((4.42,0),(11.58,2)):
        y=1
        for h,m in [(1+shift,I),(1,T),(2,C),(.6,P),(1.6,S),(.4,L)]:
            o["fault_model"].append(b(x,y,8,6.95,h,8,m))
            y+=h
    o["plumb"]=rim(8,0,8,10,14,1,3,W)+[b(8,3,8,.18,10,.18,P),b(8,4,8,2,2,2,B),
        b(8,3,8,1.2,1,1.2,G),b(8,2.2,8,.55,.8,.55,G),b(8,1,8,.65,.23,2,R)]
    o["geode"]=octagon(8,0,8,5,4,I)+octagon(8,4,8,4.65,.5,P)+octagon(8,4.5,8,4,.25,U)
    for x,z,h in [(6,8,3),(9,10,5),(10,6,2.5),(7,5.8,2),(6,10,4)]:o["geode"]+=crystal(x,4.75,z,h,U)
    # A shallow square sieve with a raised wooden edge.
    o["rock_sieve"]=tray(8,0,8,13,10,2,W)
    for i in range(7):o["rock_sieve"]+=[b(3.5+i*1.5,.6,8,.24,.21,8.8,S),b(8,.6,4.4+i*1.2,11.8,.21,.24,S)]
    for x,z,m in ((5,8,S),(9,6,G),(10,9,S),(7,10,B)):o["rock_sieve"].append(b(x,.81,z,1.35,.66,1.3,m))
    return o

def garden_lab():
    o={}
    o["wind_cups"]=disk(8,0,8,3,1,I)+[b(8,1,8,1,11,1,B),b(8,11,8,12,.5,.5,G),b(8,11,8,.5,.5,12,G)]
    for x,z in ((2,8),(14,8),(8,2),(8,14)):
        o["wind_cups"]+=disk(x,10.6,z,1.7,1.6,B)+disk(x,12.2,z,1.38,.09,D)
    o["wind_sock"]=[b(13,0,8,5,1,5,W),b(13,1,8,.76,14,.76,B),b(12,13,8,2,.45,.45,E)]
    for i,m in enumerate((R,P,R,P,R)):
        d=3.8-i*.42
        o["wind_sock"].append(b(10-2*i,13-d/2-i*.38,8,2,d,d,m))
    o["wind_sock"].append(b(11.06,11.46,8,.13,3.08,3.08,V))
    o["cloud_mobile"]=[b(8,0,8,12,.72,6,W),b(13,.72,9,.74,12,.74,G),b(10,12,9,6,.72,.72,G),
        b(7,10,8,10,2.5,4,P),b(8,12.5,8,5,1.95,4,P),b(4,12.5,8,2,1,3,P)]
    for x,h in ((3.5,3),(6,5.7),(8.3,4.2),(10.5,6.1)):
        o["cloud_mobile"]+=[b(x,10-h,8,.15,h,.15,T),b(x,9-h,8,1,1.5,1,ICE),b(x,10.5-h,8,.45,.43,.45,J)]
    o["pressure"]=disk(8,0,8,4,1,W)+[b(8,1,8,1.5,3,1.5,B)]+dial(8,3,8,-22.5)
    o["rain_glass"]=disk(8,0,8,4,1,S)+[b(8,1,8,4,8,4,J),b(8,1,8,4.1,3,4.1,DEPTH),
        b(8,9,8,5,1,5,B),b(8,10,8,7,1,7,B),b(8,11,8,6,.1,6,I)]
    for y in range(2,9):o["rain_glass"].append(b(8.9,y,5.86,1.6 if y%2 else .7,.2,.32,P))
    o["signal_flags"]=[b(8,0,8,11,1,5,W)]
    for x,h,m,n in ((6,10,A,I),(14,14,N,P)):
        o["signal_flags"]+=[b(x,1,8,.6,h,.6,B),b(x,h+1,8,1,.6,1,G),b(x-3,h-4,8,5.4,4,.42,m),
            b(x-3,h-2.5,8,5.5,1,.48,n)]
    o["seedlings"]=tray(8,0,8,13,9,2,O)+[b(8,.6,8,11.7,1.25,7.7,D)]
    for x in (4.5,8,11.5):
        for z in (6,10):o["seedlings"]+=plant(x,1.85,z,1+x*.15,MINT if z==6 else L)
    o["press_leaf"]=[b(8,0,8,13,1,9,W),b(8,1,8,11,1.6,8,T),b(8,2.6,8,13,.87,9,O)]
    for x in (2.5,13.5):
        for z in (4.5,11.5):o["press_leaf"]+=[b(x,3.47,z,.61,1.5,.61,B),b(x,4,z,1.7,.4,.49,G)]
    for i in range(4):o["press_leaf"].append(b(7+i*.56,1.6,4,.94,.16,1+i,L))
    o["root_glass"]=rim(8,0,8,11,9,1,3,O)+[b(8,1,8,9,7,1,D),b(8,6,7,3,2,.54,C),
        b(8,4.5,7,1.6,1.5,.5,C),b(8,3,7,.6,1.5,.47,C),b(11,2,7,.27,4,.2,ICE)]+plant(8,9,8,3,L)
    for s in (-1,1):o["root_glass"]+=[b(8+1.25*s,5,7,.24,1.8,.22,T),b(8+1.7*s,5,7,1,.23,.22,T),b(8+2.1*s,3.4,7,.23,1.7,.22,T)]
    o["fern_arch"]=rim(8,0,8,12,14,1,2,W)
    for y in (4,8,12):o["fern_arch"].append(b(8,y,8,10,.41,.59,O))
    for s in (-1,1):
        for i in range(5):
            x=8+s*(5-i*.63)
            o["fern_arch"]+=[b(x,i*2.8,6.8,1,3,1,F),b(x+s,i*2.8+1,6.5,3,1.4,1.7,L),
                              b(x-s,i*2.8+2,6.5,2,1,1,MINT)]
    o["rose_cloche"]=disk(8,0,8,4.5,1,W)+disk(8,1,8,4,.46,G)+plant(8,1.46,8,5,F)
    o["rose_cloche"]+=disk(8,6.5,8,1.9,1.7,R)+[b(8,8.2,8,2,.76,2,V),b(8,11,8,6,.2,6,J),b(8,11.2,8,1,1,1,G)]
    for x in (5,11):
        for z in (5,11):o["rose_cloche"].append(b(x,1.46,z,.21,9.55,.21,ICE))
    o["sprout_jars"]=tray(8,0,8,14,5,1.2,W)
    for i,x in enumerate((3.5,8,12.5)):
        o["sprout_jars"]+=[b(x,.6,8,3,2,3,J),b(x,2.6,8,3.3,.41,3.3,ICE)]+plant(x,3,8,1+i,L)
    return o


def memory_lab():
    o={}
    for i,(k,m) in enumerate(zip(("note_low","note_mid","note_high"),(N,L,A))):
        r=3.4-i*.65
        o[k]=[b(8,0,8,11,1,7,W),b(8,1,8,10,.6,6,m),b(8,9,8,.7,3.3,.7,B)]
        o[k]+=rim(8,1.6,8,10,11,.85,1.5,W)+bell(8,9-r,8,r)
        for j in range(i+1):o[k].append(b(8+(j-i/2)*1.35,1.12,4.84,.61,.38,.34,P))
    o["wax_rolls"]=tray(8,0,8,12,9,2,W)
    for i,(x,z) in enumerate([(5,6),(8,6),(11,6),(6.5,10),(9.5,10)]):
        h=4+i%3
        o["wax_rolls"]+=disk(x,.6,z,1.35,h,E)+disk(x,h+.6,z,.7,.08,D)+[b(x,2.2,z-1.34,1.44,1.2,.15,T)]
    o["tuning_forks"]=[b(8,0,8,13,1.6,5,W)]
    for i,x in enumerate((3.5,8,12.5)):
        o["tuning_forks"]+=[b(x,1.6,8,.67,3,.67,B),b(x,4.6,8,3,.52,.67,S)]
        for s in (-1,1):o["tuning_forks"].append(b(x+s*1.24,5.12,8,.52,7-i*1.42,.67,S))
    o["ear_trumpet"]=[b(8,0,8,9,1,6,W),b(8,1,8,1,5,1,B)]
    for i in range(5):
        r=1.3+i*1.24
        o["ear_trumpet"].append(b(12.5-i*2,6-r/2,8,2,r,r,B if i<2 else G))
    o["ear_trumpet"]+=[b(3.45,3.4,8,.14,5.2,5.2,W),b(3.34,4.8,8,.13,2.4,2.4,D),b(13,4,8,1.4,2,1.3,I)]
    o["shadow_screen"]=[b(8,0,8,15,1,4,D),b(8,2,8,12,10,.42,T)]+rim(8,1,8,14,12,1,1,W)
    o["shadow_screen"]+=cut(["...x...","..xxx..",".xxxxx.","xxx.xxx","xx...xx",".xxxxx.","...x..."],8,10.5,7.65,1,.36,x=ASH)
    o["night_mask"]=disk(8,0,8,4,1,D)+[b(8,1,8,1,6,1,B)]
    o["night_mask"]+=cut(["g.......g","gg.....gg",".ggxxxgg.",".xxxxxxx.","xxppxppxx",".xxxxxxx.","..xgxgx..","...xxx...","....g...."],8,14,7.3,1,2,x=ASH,g=G,p=ICE)
    o["night_moth"]=rim(8,0,8,14,12,.8,2,G)+[b(8,.8,8.5,12.4,10.4,.42,ASH)]
    o["night_moth"]+=cut(["p..x.x..p","gp..x..pg","ppg.x.gpp",".ppgxgpp.","..ggxgg..",".ppgxgpp.",".pg.x.gp.","p.......p"],8,10,7.9,1,.7,x=G,p=U,g=T)
    o["ink_well"]=tray(8,0,8,12,6,1.4,W)
    for x,m in ((5,I),(11,MINT)):
        o["ink_well"]+=disk(x,.6,8,2,2.5,m)+disk(x,3.1,8,1.43,.44,G)+disk(x,3.54,8,.89,.1,m)
    for i in range(7):o["ink_well"].append(b(5+i*.51,3.6+i*.91,8,.72 if i<2 else 1.9,1,.42,E if i<2 else P))
    o["mirror_shards"]=disk(8,0,8,5,1,ASH)
    for x,h,s in ((5,7,22.5),(8,12,0),(11,6,-22.5)):
        for off,w,y,height,m in ((0,2.7,1,h,DEPTH),(.64,.31,2,h*.69,ICE),(0,1.34,1+h,1.3,J)):
            o["mirror_shards"].append(b(x+off,y,7.9 if off else 8,w,height,.55 if off else .36,m,turn=("z",s,[x,1,8])))
    o["veil"]=octagon(8,0,8,4,1.5,S)+[b(8,1.5,8,4,2,4,D),b(8,3.5,8,9,3,4,ASH),
        b(8,6.5,8,4,5,4,T),b(8,11.5,8,6,.9,5,U),b(8,8.3,5.73,4,3.2,.47,ASH),
        b(8,8.1,5.61,4,.34,.28,G)]
    for x in (5.4,10.6):o["veil"].append(b(x,5.8,8,1.3,5.7,5,U))
    return o

def models():
    out=light_lab()|cold_lab()|garden_lab()|memory_lab()
    for k,(_,_,_,base,edge,*rest) in SCHOOLS.items():
        out["bench_"+k]=bench(k,base,edge)
        out["manual_"+k]=book(k,base,edge)
        out["medallion_"+k]=[b(8,0,8,16,16,16,{"*":base,"up":"practice_"+k+"!"})]
        for on in (False,True):out["lab_"+k+("_lit" if on else "")]=instrument(k,base,edge,on)
    assert {k for k in out if not k.endswith("_lit")}=={k for k,*_ in DESIGNS}
    return {"college_"+k:model(v,W) for k,v in out.items()}
