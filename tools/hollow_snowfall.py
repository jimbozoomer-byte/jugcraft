"""The four lost carols and their combined finale. Original miniatures in sixteenths."""
from asset_png import save_rgba
from PIL import Image
from blush_art import bar as b, disk
from hollow_treasury import base


def present(x,y,z,w,color,tie):
    return [b(x,y,z,w,w*.84,w,color),b(x,y,z,w*.23,w*.86,w+.06,tie),
            b(x,y+w*.84,z,w*.65,w*.19,w*.23,tie)]


def fir(x,y,z,u):
    parts=[b(x,y,z,u*.5,u,u*.5,"bronze")]
    for i in range(3):
        w=(3-i)*u
        parts += [b(x,y+u*(.7+i),z,w,u*1.1,w,"fir"),b(x,y+u*(1.68+i),z,w+.1,.24*u,w+.1,"bone")]
    return parts


def runner(x,y,z,u):
    pieces=[]
    for s in (-1,1):
        a=z+s*u
        pieces += [b(x,y,a,u*6,.26*u,.27*u,"brass"),b(x+u*2.88,y+.22*u,a,.25*u,.91*u,.27*u,"brass")]
        for d in (-1,1):pieces.append(b(x+d*1.47*u,y+.23*u,a,.31*u,.7*u,.31*u,"bronze"))
    pieces += [b(x,y+.83*u,z,4.8*u,u,2.41*u,"wine"),b(x,y+1.82*u,z,4.92*u,.22*u,2.5*u,"brass"),
               b(x-u*2,y+2*u,z,.84*u,1.23*u,2.39*u,"wax"),b(x+u*2.06,y+2*u,z,.72*u,.66*u,2.39*u,"wax")]
    return pieces+present(x-.74*u,y+2*u,z,1.35*u,"jade","brass")+present(x+.76*u,y+2*u,z,1.19*u,"plum","cream")


def house(x,y,z,u):
    parts=[b(x,y,z,4.2*u,3.5*u,3.7*u,"blue"),b(x,y,z-1.85*u,.84*u,2.16*u,.18*u,"flame")]
    for s in (-1,1):parts.append(b(x+s*1.33*u,y+1.24*u,z-1.85*u,.81*u,.89*u,.18*u,"flame"))
    for i in range(3):
        parts += [b(x,y+(3.5+i)*u,z,(5.6-1.62*i)*u,.47*u,4.61*u,"ebony"),
                  b(x,y+(3.94+i)*u,z,(5.66-1.62*i)*u,.57*u,4.65*u,"bone")]
    return parts+[b(x+1.65*u,y+4*u,z+.87*u,.84*u,2.31*u,.92*u,"wine")]


def balloon(x,y,z,u):
    parts=[b(x,y,z,u*2.45,u*1.69,u*2.45,"bronze"),b(x,y+1.58*u,z,u*2.61,.31*u,u*2.61,"brass")]
    for s in (-1,1):parts.append(b(x+s*u,y+1.88*u,z,.19*u,2.39*u,.19*u,"brass"))
    for h,w,d,mat in ((3.83,2.3,.83,"wine"),(4.66,3.8,.96,"pink"),(5.62,5,2.46,"wine"),
                      (8.08,4,.87,"pink"),(8.95,2.6,.47,"brass")):
        parts.append(b(x,y+h*u,z,w*u,d*u,w*u,mat))
        if w>=3:
            parts += [b(x,y+h*u,z,w*.28*u,d*u,(w+.09)*u,"cream"),
                      b(x,y+h*u,z,(w+.09)*u,d*u,w*.28*u,"cream")]
    return parts


def carousel(x,y,z,u):
    parts=[*disk(x,y,z,4*u,.63*u,"wine"),b(x,y+.6*u,z,.69*u,5.3*u,.69*u,"brass"),
           *disk(x,y+5.7*u,z,4.31*u,.64*u,"violet")]
    for s in (-1,1):
        a=x+s*2.06*u
        parts += [b(a,y+.61*u,z,.21*u,5.18*u,.21*u,"brass"),
                  b(a,y+(2+s*.29)*u,z,2.25*u,.91*u,.91*u,"bone"),
                  b(a+.85*u,y+(2.83+s*.29)*u,z,.77*u,1.16*u,.85*u,"bone"),
                  b(a+1.19*u,y+(3.38+s*.29)*u,z,.78*u,.5*u,.77*u,"bone"),
                  b(a,y+(2.54+s*.29)*u,z,.9*u,.46*u,1.03*u,"jade" if s==1 else "wax")]
        for d in (-1,1):parts.append(b(a+d*.72*u,y+(1.25+s*.29)*u,z,.29*u,.8*u,.43*u,"bone"))
    for j in range(4):
        w=(6.54-j*1.77)*u
        parts.append(b(x,y+(6.34+j*.62)*u,z,w,.62*u,w,("pink","cream","violet","brass")[j]))
    return parts


def sky(x,y,z,u):
    parts=[]
    for i in range(7):
        h=(4,4.8,5.1,4.4,3.85,4.4,5.2)[i]
        for j,mat in enumerate(("violet","jade","ice")):
            parts.append(b(x+(i-3)*u,y+(h+.68*j)*u,z+2*u,1.01*u,.69*u,.27*u,mat))
    return parts+house(x,y,z+1,u*.71)+fir(x-2.87*u,y,z-.18*u,.88*u)+fir(x+2.81*u,y,z-.75*u,1.12*u)


def glass(assets):
    # Each outside face carries a short contour, flake dots and one bright reflection.
    # The clear center leaves the little scene visible from every side.
    for band in ("foot","middle","top","lid"):
        im=Image.new("RGBA",(32,32))
        for y in range(32):
            for x in range(32):
                m=min(x,31-x)
                rim=0
                if band=="lid":
                    if min(m,y,31-y)==0:im.putpixel((x,y),(175,227,242,255))
                    elif x in (4,5) and 5<y<13:im.putpixel((x,y),(233,255,255,255))
                    continue
                if m<rim:continue
                col=None
                if m==rim:col=(109,184,215,255)
                if y in (0,31) and (x<6 or x>=26 or band=="foot"):col=(179,228,243,255)
                if band=="middle":
                    if (x in (3,4) and 5<y<13) or (x==5 and 2<y<6) or (x==27 and 20<y<26):col=(224,255,255,255)
                    if (x,y) in ((6,18),(7,18),(6,17),(6,19),(5,18),(24,7),(10,25),(19,4),(28,12)):col=(243,253,255,255)
                if band=="top" and ((x==rim+4 and 3<y<23) or y==0):col=(203,249,255,255)
                if band=="foot" and (y>=30 or (x,y) in ((22,6),(7,4),(12,10))):col=(176,224,245,255)
                if col:im.putpixel((x,y),col)
        save_rgba(im, assets/f"textures/block/hollow/crystal_{band}.png")


def shell():
    parts=[]
    for y,w,h,mat in ((3,11,2.1,"foot"),(5.1,13,7.2,"middle"),(12.3,11,2,"top"),(14.3,8,1.3,"top")):
        e=b(8,y,8,w,h,w,"crystal_"+mat)
        e["faces"]={f:{"texture":"#crystal_"+mat,"uv":[0,0,16,16]} for f in ("north","south","west","east")}
        if y==14.3:e["faces"]["up"]={"texture":"#crystal_lid","uv":[0,0,16,16]}
        parts.append(e)
    # Crystal shoulders connect the successive bands at the four corners.
    for x in (-1,1):
        for z in (-1,1):
            for y,r,d in ((5.03,5.5,1),(12.23,5.5,1),(14.23,4,1.5)):
                parts.append(b(8+x*(r+d/2),y,8+z*r,d+.13,.13,.14,"ice"))
                parts.append(b(8+x*(r+d),y,8+z*(r+d/2),.14,.13,d+.13,"ice"))
    return parts


def globe(scene):
    mat=dict(sleigh="wine",village="blue",airship="jade",fair="violet",aurora="ebony")[scene]
    parts=[*disk(8,0,8,6.2,.58,"bronze"),*disk(8,.58,8,6.01,1.58,mat),
           *disk(8,2.16,8,6.23,.41,"brass"),*disk(8,2.57,8,5.58,.52,"bone"),
           b(8,.89,1.92,3.36,.92,.24,"brass"),b(8,1.12,1.77,1.97,.38,.11,mat)]
    if scene=="sleigh":parts+=runner(8,3.09,6.26,1.34)+fir(5.47,3.09,9.82,1.83)+fir(10.66,3.09,10.12,1.23)
    if scene=="village":parts+=house(7,3.09,8,1.28)+fir(11.21,3.09,7.22,1.12)
    if scene=="airship":parts+=balloon(8,3.09,8,1.23)
    if scene=="fair":parts+=carousel(8,3.09,8,1.19)
    if scene=="aurora":parts+=sky(8,3.09,8,1.36)
    return parts+shell()


def boot():
    parts=base(4.43,"wine")+[b(8,1.6,8,5.1,1,6.74,"ebony"),b(8,1.6,4.8,4.9,1,2.5,"bronze"),
          b(8,2.6,7,4.98,2.19,7.6,"wine"),b(8,4.79,9,4.95,5.21,4.66,"wax"),
          b(8,10,9,6.13,1.83,5.59,"bone"),b(8,5.01,9,5.11,1.34,4.86,"ebony"),
          b(8,4.84,6.45,2.24,1.67,.43,"brass"),b(8,5.15,6.21,1.34,.96,.22,"wine")]
    return parts+present(8,11.83,9,2.55,"jade","brass")


def bag():
    parts=base(5.81,"fir")+[*disk(8,1.6,8,5.44,5.77,"wine"),*disk(8,7.37,8,4.4,.74,"wax"),
                           *disk(8,8.11,8,4.1,.48,"brass"),*disk(8,8.59,8,4.9,1.08,"wax"),
                           b(8,6.42,3.12,2.65,2.01,.38,"paper"),b(8,6.91,2.9,1.43,.22,.14,"wine")]
    return parts+present(6.3,9.67,8.9,3.8,"blue","ice")+present(9.87,9.67,7,2.8,"jade","brass")+fir(10.1,9.67,10,.97)


def reins():
    parts=base(5.81,"wine")+[*disk(8,1.6,8,3.6,5.61,"bronze"),b(8,3.01,4.4,4.69,2.42,2.45,"paper"),
        b(8,4.17,3.06,2.21,1.78,1.29,"wax"),b(8,1.77,4.34,5.3,.79,.36,"jade"),b(8,1.31,4,1.36,1.08,.62,"brass")]
    for s in (-1,1):
        parts += [b(8+1.67*s,5.78,4.39,.72,.92,.22,"coal"),b(8+s*4,6.23,8,2,1.44,.72,"bronze"),
                  b(8+2*s,7.21,8,.5,3.01,.52,"cream"),b(8+3*s,9.74,8,2.56,.52,.52,"cream"),
                  b(8+4*s,10.24,8,.5,3.65,.52,"cream"),b(8+5*s,11.73,8,2,.49,.5,"cream"),
                  b(8+6*s,11.73,8,.44,1.71,.49,"cream"),b(8+2*s,10,8,.46,1.53,.47,"cream")]
    return parts



def lodge():
    return base(6.71,"blue")+house(7,1.6,8,1.69)+fir(12.81,1.6,6.42,1.32)


def icicles():
    parts=base(6,"blue")+[*disk(8,1.6,8,5.73,.74,"bone")]
    for x,z,h,mat in ((5,8,8,"ice"),(8,9,12,"blue"),(11,7,6,"ice"),(8,5,4,"violet")):
        parts += [b(x,2.34,z,2.43,h-2,2.48,mat),b(x,h+.34,z,1.78,1.21,1.76,"ice"),
                  b(x,h+1.55,z,.84,.8,.85,"bone"),b(x-.73,2.34+h*.24,z-1.25,.37,h*.36,.14,"bone")]
    return parts


def skates():
    parts=base(6.41,"blue")
    for s in (-1,1):
        x=8+2.54*s
        z=7.73+.92*s
        parts += [b(x,1.6,z,.42,.56,9.45,"steel"),b(x,2.1,z-4.36,.43,.94,.71,"steel"),
                  b(x,2.1,z+2.73,.45,1.12,1.07,"steel"),b(x,2.1,z-2.42,.45,1.12,1,"steel"),
                  b(x,3.22,z,3.78,.69,8.1,"bronze"),b(x,3.91,z,3.66,2.56,7.98,"bone"),
                  b(x,6.47,z+1.94,3.65,4.76,4.04,"bone"),b(x,11.23,z+1.94,4.1,.78,4.41,"ice")]
        for j in range(3):
            parts.append(b(x,7+j*1.38,z-.16,2.48,.33,.26,"blue"))
            parts.append(b(x,6.47,z-1-j,2.49,.23,.33,"blue"))
    return parts


def airmail():
    parts=base(4.76,"jade")+balloon(8,1.6,8,1.46)
    return parts+[b(8,2.03,6.09,2.51,1.37,.23,"paper"),b(8,2.53,5.91,.6,.53,.17,"wine")]


def mail_stack():
    parts=[]
    for i in range(6):
        x=7.64+.71*(i%2)
        parts.append(b(x,1.6+.71*i,8,9.2,.71,6.13,("paper","bone","cream")[i%3]))
    parts += [b(8.19,1.6,8,1.04,4.4,6.38,"wine"),b(8,5.84,8,9.35,.18,1,"wine"),
              b(8.2,6.02,8,1.56,.43,1.51,"wax"),b(8.2,6.45,8,.71,.15,.7,"brass")]
    return parts


def letters():
    return base(5.44,"fir")+mail_stack()


def rook():
    parts=base(5.51,"jade")+mail_stack()[:6]+[b(8,5.86,8,3.31,4.03,3.42,"coal"),
        b(8,9.89,7.41,3.86,3.23,3.8,"ebony"),b(8,10.12,4.69,1.44,1.24,1.81,"brass"),
        b(8,9.47,8,4.27,.86,4.29,"wax"),b(9.1,7.36,5.86,.98,2.27,.4,"wine"),
        b(8,8.48,3.61,4.38,2.45,.52,"bone"),b(8,9.34,3.27,.89,.7,.26,"wax"),
        b(8,7,10.54,2.31,1.28,2.09,"ebony")]
    for s in (-1,1):
        parts += [b(8+s,11.4,5.49,.45,.74,.17,"ice"),b(8+1.96*s,6.84,8.4,.87,2.49,3.21,"blue")]
    return parts


def pony():
    parts=base(6.21,"violet")+[*disk(8,1.6,8,5.73,.61,"pink"),b(8,2.21,8,.48,11.93,.48,"brass"),
          b(8,6.2,8,8,2.75,3.08,"cream"),b(11.19,8.93,8,1.97,3.32,2.74,"cream"),
          b(12.58,10.22,8,2.62,1.52,2.39,"bone"),b(10.16,9,8,.68,2.92,2.92,"violet"),
          b(3.7,6.98,8,1.09,1.44,1.94,"violet"),b(3,5.37,8,.76,2.23,1.78,"plum"),
          b(8,7.46,8,3.47,1.65,3.42,"jade"),b(8,14.11,8,1.08,.96,1.08,"flame")]
    for s in (-1,1):
        parts += [b(11,12.25,8+s*.85,.63,.91,.49,"cream"),b(11.68,11.27,8+s*1.37,.39,.44,.2,"coal"),
                  b(8,7.11,8+s*1.75,.86,.8,.34,"brass")]
        for d in (-1,1):
            x,z,y=8+s*2.76,8+d,3.76+(s==d)*.76
            parts += [b(x,y,z,.93,6.2-y,.87,"cream"),b(x,y-.6,z,1.06,.62,1,"brass")]
    return parts


def tickets():
    parts=base(6.41,"violet")+[*disk(7.24,1.6,8.19,4.19,3.09,"pink"),*disk(7.24,4.69,8.19,2.28,.18,"paper"),
          *disk(7.24,4.87,8.19,1.12,.06,"coal"),b(11.82,1.6,6.11,2.25,3.01,4.65,"pink")]
    for x in (5.38,8.72,11.82):
        parts += [b(x,2.38,4.03 if x<10 else 3.77,1.25,.92,.17,"cream")]
        for j in range(3):parts.append(b(x-.91,1.89+j,4.02 if x<10 else 3.76,.15,.38,.16,"wine"))
    return parts


def tent():
    parts=base(6.46,"plum")+[*disk(8,1.6,8,5.83,5.47,"cream")]
    for x in (-4,-2,2,4):
        parts.append(b(8+x,1.61,8,1.02,5.47,11.81 if abs(x)==2 else 6.71,"wine"))
    parts.append(b(8,1.6,2.09,2.58,3.92,.21,"ebony"))
    for j in range(5):
        r=6.68-j*1.27
        parts+=disk(8,7.07+j,8,r,1,("pink","cream","wine","cream","plum")[j])
    return parts+[b(8,12.07,8,.39,3.11,.39,"brass"),b(9.5,13.48,8,2.98,1.56,.29,"wax")]


SITES={
    "fallen_sleigh":("Fallen Sleigh",{
        "sleigh_globe":("Sleigh Bells Snow Globe",lambda:globe("sleigh")),
        "stocking_boot":("Claus's Candy Boot",boot),"parcel_sack":("Overstuffed Gift Sack",bag),
        "deer_bust":("Red Nose Mantel Bust",reins)}),
    "broken_globe":("Shattered Snow Globe",{
        "village_globe":("Snowed In Snow Globe",lambda:globe("village")),
        "frost_lodge":("Snowbound Chalet",lodge),"skates":("Silver Pair of Skates",skates),
        "ice_garden":("Glacier Crystal Garden",icicles)}),
    "lost_airmail":("Stranded Mail Balloon",{
        "airship_globe":("High Post Snow Globe",lambda:globe("airship")),
        "balloon_model":("Yuletide Mail Balloon",airmail),"letters":("Ribbon Bound Letters",letters),
        "postal_rook":("Blackpine Postbird",rook)}),
    "still_fair":("Silent Carousel",{
        "fair_globe":("Last Ride Snow Globe",lambda:globe("fair")),
        "pony":("Gilded Carousel Pony",pony),"tickets":("Roll of Fair Tickets",tickets),
        "pavilion":("Striped Fair Pavilion",tent)}),
}
FINALE="aurora_globe"
PIECES={k:v for _,pieces in SITES.values() for k,v in pieces.items()}
PIECES[FINALE]=("Aurora Concert Globe",lambda:globe("aurora"))
GLOBES={k for k in PIECES if k.endswith("_globe")}
