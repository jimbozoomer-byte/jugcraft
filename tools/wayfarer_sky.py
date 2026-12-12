"""Bake two seamless directional pixel skies into the game's 3 × 2 sky atlas.
OpenAI Codex (GPT-6). Run with Python, NumPy and Pillow. No runtime noise generation.
"""
import numpy as np
from PIL import Image
from wayfarer import A

N=512
rng=np.random.default_rng(1305)
lattice=rng.random((256,256))*2-1


def noise(x,y):
    a,b=np.floor(x).astype(int),np.floor(y).astype(int)
    u,v=x-a,y-b
    u,v=u*u*(3-2*u),v*v*(3-2*v)
    return ((1-u)*lattice[b%256,a%256]+u*lattice[b%256,(a+1)%256])*(1-v)+(
        (1-u)*lattice[(b+1)%256,a%256]+u*lattice[(b+1)%256,(a+1)%256])*v


def terrain(x,y):
    return sum(noise(x*2**i+i*13,y*2**i-i*7)*.54**i for i in range(6))


def unit(x):
    return np.array(x)/np.linalg.norm(x)


def clip(x):
    return np.clip(x,0.,1.)


def layer(base,color,opacity):
    a=clip(opacity)[...,None]
    return base*(1-a)+np.array(color)*a


def scene(ray,orbit,face):
    x,y,z=np.moveaxis(ray,-1,0)
    # A cool diagonal dust lane travels continuously across cube edges.
    dust=terrain(3*x+2*z,7*y-2*z)
    band=np.exp(-((y-.27*x+.24*z+.09*dust)*4)**2)
    pixels=np.zeros_like(ray)+[3,5,15]
    pixels+=band[...,None]*(.55+.32*dust[...,None])*[25,38,77]
    pixels+=np.maximum(0,dust[...,None]+.22)*[10,5,20]
    stars=np.random.default_rng(711+face)
    for i in range(1050):
        u,v=stars.integers(2,N-2,2)
        col=np.array([(182,211,255),(255,226,183),(240,248,255),(141,179,255)][i%4])
        pixels[v,u]=col*(.35+.65*stars.random())
        if i<25:
            pixels[v-1:v+2,u]+=col*.35
            pixels[v,u-1:u+2]+=col*.35
            pixels[v,u]=col
    sun=unit((-.74,.51,.42))
    distance=np.linalg.norm(ray-sun,axis=2)
    pixels=layer(pixels,[255,188,102],.38*np.exp(-distance*13))
    pixels=layer(pixels,[255,239,174],clip((.064-distance)*95))
    pixels=layer(pixels,[255,255,247],distance<.041)
    center=unit((.08,-.76,.65) if orbit else (.23,.46,.86))
    radius=np.sin(np.deg2rad(61 if orbit else 14))
    forward=ray@center
    side=unit(np.cross([0,1,0],center))
    up=np.cross(center,side)
    u,v=(ray@side)/radius,(ray@up)/radius
    r=np.sqrt(u*u+v*v)
    limb=np.sqrt(clip(1-r*r))
    light=clip(.53-.67*u+.41*v+.25*limb)
    visible=forward>0
    glow=np.exp(-abs(r-1)*(23 if orbit else 34))*visible*(.16+.84*light)
    pixels=layer(pixels,[38,145,249],.85*glow)
    pixels=layer(pixels,[148,250,255],glow**5)
    # Quantized surface coordinates give clouds and shorelines the same pixel density.
    grid=195 if orbit else 76
    lon=np.arctan2(u,limb+.001)
    lat=np.arcsin(np.clip(v,-1,1))
    X,Y=np.round(lon*grid)/grid,np.round(lat*grid)/grid
    land=terrain(3.1*X+8,3.7*Y-5)+.23*np.sin(6*Y+2*X)
    ocean=np.zeros_like(ray)+[20,75,172]
    ocean=layer(ocean,[28,127,207],land>-.18)
    ocean=layer(ocean,[79,192,203],land>.065)
    ground=layer(ocean,[218,201,136],land>.12)
    ground=layer(ground,[81,151,104],land>.18)
    ground=layer(ground,[44,114,97],land>.37)
    ground=layer(ground,[129,157,95],land>.66)
    ground=layer(ground,[183,151,106],land>.90)
    ground=layer(ground,[224,238,235],(abs(Y)+.13*land)>1.06)
    # Twist and stretch the cloud field into separate weather systems.
    cx,cy=X-.34,Y+.13
    theta=2.9*np.exp(-(cx*cx+cy*cy)*6)
    ax=cx*np.cos(theta)-cy*np.sin(theta)
    ay=cx*np.sin(theta)+cy*np.cos(theta)+.14*np.sin(4*X+Y)
    cloud=terrain(6*ax+60,19*ay+3)+.17*np.sin(38*ay)
    ground=layer(ground,[170,201,224],(cloud>.18)*.62)
    ground=layer(ground,[239,247,249],(cloud>.38)*.92)
    ground=layer(ground,[255,255,244],cloud>.68)
    ground=layer([7,13,40],ground,np.floor(clip((light-.22)*1.6)*13)/13)
    towns=(noise(X*166,Y*166)>.79)&(land>.12)&(land<.36)&(cloud<.22)&(light<.33)
    ground=layer(ground,[255,183,91],towns)
    ground=layer(ground,[57,154,233],clip(.64-limb)*(.35+light))
    ground=layer(ground,[178,247,255],(limb<.14)*light)
    return layer(pixels,ground,(r<=1)&visible).clip(0,255).astype('uint8')


def bake(orbit):
    a=(np.arange(N)+.5)*2/N-1
    u,v=np.meshgrid(a,a)
    one=np.ones_like(u)
    # Same inward-facing winding as the renderer.
    directions=[(u,-one,v),(u,-v,-one),(u,v,one),(u,one,-v),(one,u,v),(-one,-u,v)]
    atlas=Image.new("RGB",(3*N,2*N))
    for i,coords in enumerate(directions):
        ray=np.stack(coords,axis=-1)
        ray/=np.linalg.norm(ray,axis=2)[...,None]
        atlas.paste(Image.fromarray(scene(ray,orbit,i)),(i%3*N,i//3*N))
    path=A/"textures/environment"/("wayfarer_orbit.png" if orbit else "wayfarer_moon.png")
    path.parent.mkdir(parents=True,exist_ok=True)
    atlas.save(path)


if __name__=="__main__":
    bake(True)
    bake(False)
