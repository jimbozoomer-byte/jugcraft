"""Original passenger snowcats. Coordinates in sixteenths, Y up, front at negative Z.
The driver sits at X=11. Snowcat.java and SnowcatRenderer.java use the same seat and axle centers.
"""
from math import ceil,pi
import json
from festival_mesh import Mesh,rgb
from christmas_fireside import A,D,N,save,box,move

PAINT={
 'orange':'ff9a48 eb5025 9a291b','orangeLow':'e95a26 ac311c 742519','orangeHi':'ffc572 ff742e d13d1b',
 'yellow':'fff36e ffc710 c48205','yellowLow':'ffbe15 cd8205 915407','yellowHi':'ffff9c ffda2c e79e03',
 'rubber':'343642 191d28 0e111a','tread':'505365 292d36 171a21','steel':'9399a3 525b67 323844',
 'alloy':'d2d1c9 9298a0 515866','chrome':'ffffff d4dee2 8f9ba8','black':'242327 0f131a 080b11',
 'walnut':'ac6841 76412c 49251f','honey':'f3b865 c87e3e 914026','oak':'d39553 9c5732 60341f',
 'hide':'ab6642 77402e 522528','leather':'834440 512838 2e1d2b','cream':'fff3ca f0ce97 b18563',
 'teal':'59a59a 296c6c 19424c','piping':'dfc78b cb9c61 875538','wine':'da4444 952035 54122a',
 'red':'ff664a e42b21 90202a','white':'ffffee f0ebdd c2aaa1',
 'warm':'ffffeb fff7b8 ffc268','amber':'fff680 ffa014 f45909','ice':'f6ffff a2eaff 58c7e1',
 'stop':'ffb182 ff4939 f61b27','green':'c0ff88 76e690 37b491','coffee':'a65a35 512c29 351e23'
}
def plaid(face,x,y,w,h):
    if face=='bottom':return rgb('5d1a2d')
    if x%10==7 or y%10==7:return rgb('edbf78')
    if x%10<2 and y%10<2:return rgb('16444a')
    if x%10<2 or y%10<2:return rgb('642338')
    return rgb('c44031' if (x+y)%2 else 'ac292b')
def quilt(face,x,y,w,h):
    if face=='bottom':return rgb('652e22')
    if (x+y)%6==0 or (x-y)%6==0:return rgb('965334')
    return rgb(('b56943','c17849','ce8250','b76538')[y%4])
def wool(face,x,y,w,h):
    return rgb(('fce8c6','dfc395','f2d2a6','dec6a2')[(x+2*(y//2)+y)%4])
def carpet(face,x,y,w,h):
    return rgb(('382933','46313a','39262e','5b4041')[(x//2+y%3)%4])
def glass(face,x,y,w,h):
    # A nearly clear center. Narrow cool highlights only at the outer edges.
    edge=min(x,w-1-x,y,h-1-y)
    alpha=35 if edge<1 else 12
    if x+y in (3,4,9) and x<10:alpha=62
    return (160,208,230,alpha)
def gauge(face,x,y,w,h):
    if face not in ('front','back'):return rgb('23242e')
    if y in (0,h-1) or x in (0,w-1):return rgb('747e81')
    if y==1 and x%2:return rgb('ffda87')
    if x+y==w-1:return rgb('ff6433')
    return rgb('1c2531')

class Cab:
    def __init__(self,tour):
        self.tour=tour
        self.id='expedition_snowcoach' if tour else 'crew_snowcat'
        self.paint='yellow' if tour else 'orange'
        self.dark=self.paint+'Low'
        self.hi=self.paint+'Hi'
        self.front=-44 if tour else -36
        self.back=55 if tour else 20
        self.side=24 if tour else 22
        self.first=-23 if tour else -14
        self.rows=[self.first+i*(22 if tour else 21) for i in range(4 if tour else 2)]
        self.m=Mesh(PAINT,1024)
        self.groups={}
    def group(self,key,origin=(0,0,0),rotation=(0,0,0)):
        if key not in self.m.parts:
            x,y,z=origin
            self.m.part(key,(x,-y,z),rotation)
        self.m.current=self.m.parts[key]['cubes']
    def b(self,c,x,y,z,w,h,d):
        # Use integral UV sizes and symmetric deformation for slender seams, glass and rails.
        assert min(w,h,d)>0
        size=[ceil(t) for t in (w,h,d)]
        inflate=[round((a-b)/2,4) for a,b in zip((w,h,d),size)]
        self.m.add(c,x+inflate[0],-y-h+inflate[1],z+inflate[2],*size)
        self.m.current[-1]['inflate']=inflate
    def centered(self,c,x,y,z,w,h,d):
        self.b(c,x-w/2,y,z-d/2,w,h,d)
    def lit(self,c,*args):
        prev=self.m.current
        self.group('lights');self.b(c,*args)
        self.m.current=prev

    def chassis(self):
        b=self.b;f=self.front;r=self.back;t=self.tour;s=self.side
        a,k=(-34,49) if t else (-31,31)
        self.group('body')
        b('black',-13,6,a,26,11,k-a)
        b('steel',-s,15,f,2*s,2,(r if t else 39)-f)
        b(self.dark,-s,17,f,2*s,2,r-f)
        for sign in (-1,1):
            x=18*sign
            self.centered('rubber',x,2,(a+k)/2,12 if t else 17,13,k-a)
            self.centered('black',x,.65,(a+k)/2,13 if t else 17,1.6,k-a)
            self.centered('black',x,14,(a+k)/2,13 if t else 17,1,k-a)
            for z in (a,k):
                for y,d in ((1.4,6),(3,10),(5,13)):
                    self.centered('rubber',x,y,z,12 if t else 17,16-2*y,d)
            for z in range(a+3,k,10):self.centered('steel',sign*(s-.6),15.6,z,.45,.55,1)
        # One reusable wheel and shoe. The renderer drives their positions from measured left and right travel.
        self.group('wheel')
        for x,w,mat in ((-1,2,'rubber'),(-1.1,2.2,'alloy'),(-1.2,2.4,'steel')):
            radius={'rubber':6,'alloy':5,'steel':3.7}[mat]
            self.centered(mat,0,-radius,0,w,2*radius,radius)
            self.centered(mat,0,-radius/2,0,w,radius,2*radius)
            self.centered(mat,0,-radius*.78,0,w,radius*1.56,radius*1.56)
        self.centered('alloy',0,-.58,0,2.5,1.16,7)
        self.centered('alloy',0,-3.5,0,2.5,7,1.16)
        self.centered('honey' if t else 'steel',0,-1.55,0,3,3.1,3.1)
        self.centered('chrome',0,-.53,0,3.2,1.06,1.06)
        self.group('shoe')
        sw=14 if t else 18
        self.centered('tread',0,-.48,0,sw,.96,2.75)
        self.centered('steel' if t else 'tread',0,.48,0,sw+.5,.5,.78)
        for x in (-sw*.37,sw*.37):self.centered('alloy',x,.96,0,.6,.12,.55)
        self.group('body')
        if t:
            # A worn, ribbed front snow blade, carried above the running surface.
            for x in (-10,8):
                b('steel',x,6,-60,2,3,19);b('alloy',x-.2,9,-57,2.4,1,12)
                b('yellowLow',x-.3,6,-54,2.6,4,4)
            for y,z,h in ((2,-62,2),(4,-61,3),(7,-60,6),(13,-61,2)):
                b('alloy' if y==2 else 'steel',-28,y,z,56,h,2)
            b('yellow',-28,15,-61,56,1,2)
            for x in range(-26,28,9):
                b('rubber',x,4,-58.5,1.2,11,1.6);b('chrome',x,2.6,-62.1,.8,.8,.2)
            for x in (-27,26):b('orange',x,15,-60,1,6,1)
        else:
            for x in range(-20,20,4):b('oak',x,17,r,3.9,1,19)
            for sign in (-1,1):
                x=sign*20
                for z in (21,37):self.centered('steel',x,17,z,1,9,1)
                self.centered('steel',x,25,29,1,1,17)
            b('steel',-20,25,37,40,1,1)
        back=55 if t else 38
        b('rubber',-21,15,back,42,2,1.4)
        for x in (-19,14):
            b('black',x,16,back+.9,5,2.7,1)
            b('wine',x+.3,16.4,back+1.9,3,2,.25)
            self.lit('amber',x+3.5,16.4,back+1.91,1.2,2,.22)
            self.group('brakes');b('stop',x+.3,16.4,back+2.17,3,2,.12);self.group('body')
        if t:
            b('rubber',-23,20,55,46,1.5,7)
            for x in (-22,-13,-4,4,13,21):b('steel',x,21,60.5,1.2,11,1.5)
            b('steel',-23,31,60.5,46,1.5,1.5)
            for x in (-23,21):b('steel',x,31,55,2,1.5,6)

    def shell(self):
        b=self.b;f=self.front;r=self.back;t=self.tour;s=self.side;p=self.paint
        self.group('body')
        # Lacquered lower tub, contrasting waist seam and stepped drip edge.
        b('walnut',-s+1,19,f+1,2*s-2,1,r-f-2)
        b(carpet,-s+2,20,f+2,2*s-4,.25,r-f-4)
        b(p,-s,18,f,2*s,13,2)
        b(p,-s,18,r-2,2*s,13,2)
        b(p,-s,50,f+5,2*s,3,r-f-5)
        b(self.hi,-s+.6,53,f+6,2*s-1.2,1,r-f-7)
        b('cream',-s+1,49.6,f+6,2*s-2,.4,r-f-7)
        for sign in (-1,1):
            x=sign*s
            b(p,x-1 if sign>0 else x,19,f,1,12,r-f)
            self.centered(self.dark,x,19,(f+r)/2,.22,.6,r-f)
            self.centered(self.hi,x,30,(f+r)/2,.28,.56,r-f)
            self.centered('oak',x-sign*1.1,25,(f+r)/2,1,5,r-f-4)
            self.centered('honey',x-sign*1.25,30,(f+r)/2,1.6,1,r-f-4)
            self.centered('walnut',x-sign*1.06,23,(f+r)/2,.6,1.8,r-f-4)
            self.centered(self.dark,x,50,(f+r+5)/2,.18,.44,r-f-5)
            self.centered(self.hi,x,52.5,(f+r+5)/2,.27,.44,r-f-5)
            # Stamped door seams, handles, hinges and side steps.
            for z in [f+2]+[z+10 for z in self.rows]:
                self.centered(self.dark,x,19,z,.26,11,.54)
            for i,z in enumerate(self.rows):
                if t and i>0:continue
                self.centered('rubber',x,28,z+6,.42,1.1,3.4)
                self.centered('chrome',x+sign*.45,28.4,z+6,.6,.42,3)
                for y in (21,27):self.centered('alloy',x+sign*.17,y,z-10,.55,1.85,.75)
            self.centered('rubber',x+sign*1.25,16.95,self.first,3.5,.57,21)
            for z in range(self.first-9,self.first+11,3):self.centered('steel',x+sign*1.25,17.5,z,3.3,.15,.46)
            # One rounded, rubber-gasketed window per seat row. Posts have warm wood on the inside.
            for i,z in enumerate(self.rows):
                a=f+6 if i==0 else z-11
                end=r if i==len(self.rows)-1 else z+11
                mid=(a+end)/2
                self.centered(p,x-sign,31,a+.84,2,19,1.7)
                self.centered(p,x-sign,31,end-.84,2,19,1.7)
                self.centered('oak',x-sign*1.95,31,end-1.6,.22,19,2.9)
                for h in (31,48.9):self.centered('rubber',x-sign*.72,h,mid,1.6,1.1,end-a-3)
                for edge in (a+1.9,end-1.9):
                    self.centered('rubber',x-sign*.72,31.8,edge,1.6,17.4,.85)
                    toward=1 if edge<mid else -1
                    for y in (32,48):
                        self.centered('rubber',x-sign*.72,y,edge+toward*.67,1.61,1,1.4)
                    for y in (33,47.4):self.centered('rubber',x-sign*.72,y,edge+toward*.47,1.61,.6,.6)
                self.group('windows')
                self.centered(glass,x-sign*.62,32,mid,.06,17,end-a-4)
                self.group('body')
            # Sloping corner posts and wing mirrors.
            for i in range(7):
                b(p,x-2 if sign>0 else x,31+i*2.7,f+i,2,2.8,7-i)
                b('rubber',x-2 if sign>0 else x+.5,31+i*2.7,f+i-.17,1.5,2.8,.2)
            self.centered('steel',x+sign*2.1,33,f+7,5,.72,.8)
            self.centered('steel',x+sign*4.3,33,f+7,.7,5,.8)
            self.centered('rubber',x+sign*4.3,36,f+7,3.6,5.4,1.2)
            self.centered('alloy',x+sign*4.3,36.5,f+7.64,3,4.3,.15)
            # Rear window split, jamb, sill and interior wood cap.
            self.centered(p,sign*(s-1.4),31,r-1,2.8,19,2)
            self.centered('rubber',sign*(s-3),31,r-1,.85,19,1.8)
            for y in (31,48.8):self.centered('rubber',sign*(s-2)/2,y,r-1,s-3,1.2,1.7)
            self.group('windows')
            self.centered(glass,sign*(s-2)/2,32,r-1,s-3,17,.05)
            self.group('body')
        b(p,-1,31,r-2,2,19,2)
        # A pitched windscreen. Real geometry keeps the wipers and header aligned at grazing angles.
        # ModelPart uses downward Y. Negative X rotation carries the top of the pane toward the roof.
        self.group('wind',(0,31,f+.6),(-.31,0,0))
        b(glass,-s+1,0,0,2*s-2,20,.05)
        self.group('rim',(0,31,f+.6),(-.31,0,0))
        for y in (0,19.1):b('rubber',-s+1,y,-.4,2*s-2,.87,.95)
        if t:b('rubber',-.45,0,-.42,.9,20,1)
        b(p,-s,19.95,-1,2*s,.86,2.7)
        for sign in (-1,1):
            x=sign*(s*.53)
            b('steel',x-.75,18.3,-1.1,1.5,1.4,1.2)
            for i in range(10):b('rubber',x+sign*i*.38,17.6-i,-.9,.65,1.15,.53)
            for i in range(12):b('black',x+sign*(1+i*.45),14.3-i,-.66,.65,1.15,.32)
        self.group('body')
        b('rubber',-s,17,f-.6,2*s,2,1)
        b('black',-10,20,f-.18,20,6,.25)
        for i in range(5):b('steel',-9.6,20.42+i*1.1,f-.28,19.2,.28,.15)
        b('alloy',-2,22,f-.5,4,1.3,.3)
        for sign in (-1,1):
            x=sign*(s-6)
            self.centered('rubber',x,20,f,10,6,.8)
            for dx in (-2,2):
                self.centered('chrome',x+dx,21,f-.43,3.8,3.9,.2)
                self.lit('warm',x+dx-1.58,21.36,f-.68,3.16,3.16,.2)
            self.lit('amber',x-1.5,27,f-.2,3,1,.35)
        if t:
            # Black tubular luggage basket and a tied-down roll.
            for x in (-20,20):
                for z in (-33,-3,26,50):b('rubber',x,54,z,1,7,1)
                b('steel',x,60,-33,1,.95,84)
            for z in (-33,50):b('steel',-20,60,z,41,.95,1)
            for z in range(-33,51,7):b('rubber',-20,54.5,z,41,.65,1)
            for x in (-8,6):b('orange',x,55.2,25,1.1,5,14)
            b('teal',-14,55.3,26,28,4.6,12)
            for sign in (-1,1):
                for i in range(6):
                    self.centered('rubber',sign*s,21+i,10+i, .32,1.2,1.35)
                    self.centered('rubber',sign*s,21+i,20-i, .32,1.2,1.35)
                self.centered('rubber',sign*s,27.5,15,.32,2,1)
        else:
            b('rubber',-12,54,-21,24,.9,4)
            for x in (-11,4):self.lit('amber',x,54.9,-20.7,7,2.1,3.4)
            b('alloy',-4,54.9,-20.7,8,2.1,3.4)
            self.centered('rubber',0,54,-26,5,1,5)
            self.lit('amber',-1.7,55,-27.7,3.4,4.5,3.4)
            self.centered('orangeHi',0,59.5,-26,3.3,.5,3.3)
            self.group('beacon',(0,57,-26))
            b('warm',-1,-1.8,-1.76,2,3.6,.4)
            self.group('body')
            b('steel',12,54,-25,1,3,1)
            b('rubber',10,56,-26,5,4,3)
            self.lit('warm',10.5,56.5,-26.2,4,3,.3)

    def seat(self,x,z,row):
        b=self.b;c=self.centered;t=self.tour
        cloth='teal' if t else quilt
        sides='hide' if not t else 'leather'
        c('rubber',x,20,z,13,2.6,12)
        c('walnut',x,22.5,z,15,1,13)
        c(sides,x,23.5,z,16,2.7,14)
        c('piping',x,25.9,z,15.9,.35,14.1)
        c(cloth,x,26.2,z,14,.35,12.8)
        c(sides,x,24,z+6.5,16,13,2.5)
        c(cloth,x,26.6,z+5.49,13.7,9.7,.8)
        c('piping',x,36.85,z+6.5,15.8,.3,2.5)
        c(sides,x,37,z+6.5,11,4,2.45)
        c(wool,x,37.5,z+5.47,10,3.2,.6)
        for sign in (-1,1):
            c(sides,x+sign*7.5,25,z,1.35,4.2,12)
            c('honey',x+sign*7.5,29.2,z,1.4,.44,12)
            c('piping',x+sign*6.94,26.6,z+5.55,.37,10,.6)
        # Throw over alternate headrests. Contrast the plaid with a short cream fringe.
        if row or x<0:
            c(plaid,x,40.8,z+6.45,9,.42,3.1)
            c(plaid,x,34.5,z+7.98,9,6.65,.33)
            c(plaid,x,36.4,z+4.97,9,4.72,.32)
            for dx in range(-4,5,2):
                c('cream',x+dx,35.5,z+4.98,.5,1,.3)
                c('cream',x+dx,33.7,z+7.98,.5,1,.3)
        if row<len(self.rows)-1:
            c('walnut',x,28,z+8,12,4,.75)
            c('oak',x,31.7,z+8.42,12,.5,.25)
            c('cream',x-2,31.9,z+8.32,4,1.25,.2)
            c('teal',x+1.8,31.9,z+8.32,2,1.7,.2)
        c('oak',x,49,z,7,.66,5)
        self.lit('warm',x-2.6,48.75,z-1.75,5.2,.34,3.5)
        # Seat light switch in its own little brass housing.
        c('piping',x+3,48.71,z,.6,.4,1)

    def inside(self):
        self.group('inside')
        b=self.b;c=self.centered;t=self.tour;s=self.side;f=self.front;r=self.back
        for i,z in enumerate(self.rows):
            for x in (11,-11):self.seat(x,z,i)
            b('oak',-s+1,49,z-10,2*s-2,.7,1)
        if not t:
            # Shared rear cushion and stack of travel rugs in the shallow rear shelf.
            c('hide',0,22,self.rows[-1],8,4.4,13)
            c(quilt,0,26.4,self.rows[-1],7,.15,12)
            for y,mat in enumerate(('wine','cream',plaid)):b(mat,-8,27+y,15.5,16,1,2.5)
        else:
            for x in (-2.7,2.5):b('piping',x,20.26,f+9,.2,.06,r-f-13)
            for z in self.rows:
                c('honey',0,49,z,1,.8,7)
                self.lit('warm',-.35,48.75,z-2.6,.7,.4,5.2)
        z=self.first-11
        # Dashboard and demister vents below the windscreen. Driver's hands meet the turning wheel.
        b('walnut',-s+1,27,f+2,2*s-2,4,z-f-2)
        b('hide',-s+1,31,f+2,2*s-2,.8,z-f-2)
        b('honey',-s+1,30.7,z,2*s-2,.36,.18)
        for x in (-14,-5,5,14):
            b('rubber',x-3,31.81,f+3,6,.12,1.7)
            for j in range(3):b('steel',x-3,31.94,f+3.1+j*.55,6,.06,.12)
        b('rubber',3,29,z-.4,16,5.7,.75)
        for x in (4,10):
            self.lit(gauge,x,29.5,z+.38,5,5,.26)
        for i,mat in enumerate(('green','amber','ice')):
            self.lit(mat,16,30+i*1.22,z+.4,1.8,.75,.2)
        b('rubber',10,27,z,2,3,4)
        self.group('steering',(11,31.7,z+3))
        for sign in (-1,1):
            c('rubber',sign*4.4,-2.4,0,1,4.8,1)
            c('rubber',0,sign*3.6-.5,0,6,1,1)
            for y in (-3.1,3.1):c('rubber',sign*3.5,y-.5,0,1.8,1,1)
            c('alloy',sign*2,-.43,0,4,.86,.65)
        c('leather',0,-1.25,0,3,2.5,1.3)
        c('honey',0,-.5,.68,1,1,.22)
        self.group('inside')
        # Heater grille and glowing controls, glove compartment, enamel thermos and cocoa.
        b('rubber',-4,20.5,z-1,7,9,2)
        for y in range(22,27):b('steel',-3.5,y,z+1,6,.4,.22)
        for i,mat in enumerate(('ice','amber','stop')):self.lit(mat,-3+i*2,27.5,z+1,.9,.9,.22)
        b('oak',-18,27.2,z,11,3,.2);b('alloy',-14,28.8,z+.2,3,.36,.3)
        c('rubber',-2,31.7,z-2,3,1,3)
        c('wine',-2,32.4,z-2,2.5,4,2.5)
        c('alloy',-2,36.4,z-2,2.6,.9,2.6)
        c('cream',-5.2,31.8,z-2,2,1.9,2)
        c('coffee',-5.2,33.69,z-2,1.56,.06,1.56)
        b('cream',-4.3,32.1,z-2.35,.75,1,.6)
        for x in (7,13):b('rubber',x,20.3,self.first-12,2.8,.8,4)
        for sign in (-1,1):
            # Door latch, quilted lower panel, interior grab handle and courtesy light.
            for i,z in enumerate(self.rows):
                x=sign*(s-1.65)
                c(quilt,x,21,z,.7,6,15)
                c('alloy',x-sign*.35,28,z+3,.6,.55,3.1)
                c('walnut',x-sign*.65,25,z,1.2,1.5,8)
                self.lit('warm',x-sign*.93,21.5,z-7,.35,.64,2)
                c('piping',x-sign,35,z+9,.55,7,.55)
                for y in (35,41.5):c('piping',x-sign*.5,y,z+9,1.5,.6,.55)

    def build(self):
        self.chassis();self.shell();self.inside()
        self.m.save(self.id)

def kit(cab,lang):
    from PIL import Image
    t=cab.tour
    name=cab.id+'_kit'
    label='Expedition Snowcoach' if t else 'Crew Snowcat'
    lang['item.jugcraft.'+name]=label+' Kit ('+('8' if t else '4')+' seats)'
    lang['entity.jugcraft.'+cab.id]=label
    # A deliberately simplified tabletop miniature remains legible in a single inventory slot.
    paint=cab.paint
    colors=[paint,cab.dark,'rubber','steel','alloy','ice','warm','amber','wine']
    atlas=Image.new('RGB',(16,4))
    for i,mat in enumerate(colors):
        for y,tone in enumerate(PAINT[mat].split()):
            atlas.putpixel((i,y),rgb(tone))
    atlas.save(A/'textures/item'/(name+'.png'))
    es=[]
    def b(mat,x,y,z,w,h,d):
        u=colors.index(mat)
        def pt(x,y,z):return [round(8+x*k,4),round(8+(y-27)*k,4),round(8+z*k,4)]
        faces={}
        for face in ('up','down','west','east','north','south'):
            v={'up':0,'down':8}.get(face,4)
            faces[face]=dict(texture='#kit',uv=[u+.2,v+1,u+.8,v+3])
        es.append({'from':pt(x,y,z),'to':pt(x+w,y+h,z+d),'faces':faces})
    k=.135 if t else .16
    f=-44 if t else -36
    r=55 if t else 19
    for x in (-26,10):
        b('rubber',x,1,f+7,16,15,43-f if t else 66)
        for j in range(6 if t else 5):
            z=f+12+j*(15 if t else 14)
            b('steel',x-.3,4,z,16.6,9,10)
            b('alloy',x-.5,6,z+3,17,5,4)
    b(cab.dark,-24,16,f,48,5,53-f if t else 75)
    b(paint,-24,21,f,48,12,r-f)
    b('rubber',-24,33,f+2,48,16,r-f-2)
    b(paint,-25,49,f+4,50,3,r-f-3)
    for x in (-23,2):b('ice',x,34,f+1,21,14,1)
    for x in (-24.25,23.75):
        for j in range(4 if t else 2):b('ice',x,34,f+7+j*23,.5,14,20)
    for x in (-21,14):b('warm',x,22,f-1,7,4,1)
    b('rubber',-11,19,f-1,22,9,1)
    if t:
        b('steel',-28,1,-60,56,15,5);b('rubber',-12,7,-55,24,3,15)
        for x in (-21,20):
            b('rubber',x,57,-18,1,2,70)
            for z in (-18,12,51):b('rubber',x,52,z,1,5,1)
        for z in (-18,51):b('rubber',-20,57,z,40,2,1)
    else:
        b('amber',-7,52,-29,14,6,6)
        b('steel',-19,52,-28,6,7,6);b('warm',-19,54,-29,6,5,1)
        b('steel',-23,21,20,46,1,19)
    tex=N+'item/'+name
    save(A/'models/item'/(name+'.json'),dict(parent='minecraft:block/block',textures=dict(kit=tex,particle=tex),
        elements=es,display=dict(gui=dict(rotation=[24,138,0],translation=[0,0,0],scale=[.87]*3),
        fixed=dict(rotation=[0,180,0],translation=[0,0,0],scale=[.75]*3))),True)
    save(A/'items'/(name+'.json'),dict(model=dict(type='minecraft:model',model=tex)))
    base=N+'twin_ski_snowmobile_kit'
    key=dict(G='minecraft:glass',S=base,I='minecraft:iron_block',D='minecraft:'+paint+'_dye',
             W='minecraft:'+('cyan' if t else 'red')+'_wool',H='minecraft:iron_bars' if t else 'minecraft:lantern')
    save(D/'recipe'/(name+'.json'),dict(type='minecraft:crafting_shaped',category='equipment',
         pattern=['GHG','WDW','ISI'],key=key,result=dict(id=N+name,count=1)))
    recipes=D/'advancement/recipes/transport'
    adv=json.loads((recipes/'twin_ski_snowmobile_kit.json').read_text())
    adv['criteria']['has_engine']['conditions']['items'][0]['items']=base
    adv['criteria']['has_recipe']['conditions']['recipes']=[N+name]
    adv['rewards']['recipes']=[N+name]
    save(recipes/(name+'.json'),adv)

if __name__=='__main__':
    en=A/'lang/en_us.json'
    lang=json.loads(en.read_text(encoding='utf8'))
    lang.update({
        'hint.jugcraft.snowcat_pack':'Only the owner can pack an empty, stopped snowcat on permitted ground.',
        'hint.jugcraft.snowcat_full':'No passenger seats left. The driving seat belongs to the owner.',
        'hint.jugcraft.snowcat_passenger':'Passenger • Row %s • Look around freely • %s to exit',
        'hint.jugcraft.snowcat_clear':'Leave room ahead and on both sides. Place on clear, permitted ground.',
    })
    for tour in (False,True):
        v=Cab(tour);v.build();kit(v,lang)
    save(en,lang)
