package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.space.*;
import java.lang.ref.WeakReference;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.*;
import net.minecraft.world.level.levelgen.Heightmap;

/** Wind runs west to east. The low sheets follow the terrain, with fine
 * grains lifting off their crests. Roofs, including glass, shelter the viewer. */
final class DustWeather {
    private static WeakReference<ClientLevel> world=new WeakReference<>(null);
    private static long received;
    private static int seconds;
    private static final DustParticleOptions GRIT=new DustParticleOptions(0xe39952,1.1f);

    static void register(){
        ParticleProviderRegistry.getInstance().register(DustFront.SAND,
                sprites->(type,w,x,y,z,dx,dy,dz,r)->new Sheet(w,x,y,z,dx,dy,dz,sprites.get(r)));
        ClientPlayNetworking.registerGlobalReceiver(DustFront.TYPE,(front,ctx)->{
            var w=Minecraft.getInstance().level;
            if(w==null || !w.dimension().equals(Spaceflight.MARS))return;
            world=new WeakReference<>(w);
            received=w.getGameTime();
            seconds=front.seconds();
        });
        ClientTickEvents.END_CLIENT_TICK.register(DustWeather::tick);
    }

    private static int current(ClientLevel w){
        if(w==null || world.get()!=w)return 0;
        long age=w.getGameTime()-received;
        return age>=0 && age<50 ? seconds : 0;
    }

    static Component forecast(ClientLevel w){
        int t=current(w);
        if(t==0)return null;
        int n=Math.abs(t);
        return Component.translatable(t>0 ? "mars.jugcraft.wind_due" : "mars.jugcraft.wind_left",
                n/60+":"+(n%60<10 ? "0" : "")+n%60);
    }

    private static void tick(Minecraft mc){
        var w=mc.level;
        var p=mc.player;
        int t=current(w);
        if(t>=0 || p==null || mc.isPaused())return;
        int x=p.getBlockX(),z=p.getBlockZ();
        int floor=w.getHeight(Heightmap.Types.MOTION_BLOCKING,x,z);
        if(p.getEyeY()<floor || p.getY()>floor+30)return;
        var r=w.getRandom();
        long tick=w.getGameTime();
        float swell=(float)(.65+.35*Math.cos(tick*Math.PI/68));
        if(tick%100==0)w.playLocalSound(p.getX(),p.getEyeY(),p.getZ(),SoundEvents.ELYTRA_FLYING,
                SoundSource.WEATHER,.27f+.15f*swell,.55f+.15f*swell,false);
        for(int i=0;i<8;i++){
            double px=x-22+36*r.nextDouble(),pz=z-18+36*r.nextDouble();
            var q=BlockPos.containing(px,0,pz);
            if(!w.hasChunkAt(q))continue;
            double ground=w.getHeight(Heightmap.Types.MOTION_BLOCKING,q.getX(),q.getZ());
            double py=ground+.25+r.nextDouble()*(i<5 ? 2 : 8);
            double dx=.24+.22*swell+.08*r.nextDouble();
            w.addParticle(DustFront.SAND,px,py,pz,dx,.013,.055);
            if(i<2)w.addParticle(GRIT,px,ground+.35,pz,dx,.04,.055);
        }
    }

    private static final class Sheet extends SingleQuadParticle {
        private final float opacity;
        Sheet(ClientLevel w,double x,double y,double z,double dx,double dy,double dz,TextureAtlasSprite sprite){
            super(w,x,y,z,dx,dy,dz,sprite);
            xd=dx;yd=dy;zd=dz;friction=1;
            lifetime=38+random.nextInt(24);
            quadSize=1.9f+random.nextFloat()*2.9f;
            float sun=random.nextFloat();
            setColor(.81f+.18f*sun,.36f+.24f*sun,.16f+.16f*sun);
            opacity=.31f+.21f*random.nextFloat();
            setAlpha(0);
        }
        @Override public void tick(){
            super.tick();
            float t=age/(float)lifetime;
            setAlpha(opacity*Math.min(1,Math.min(t*5,(1-t)*4)));
        }
        @Override protected Layer getLayer(){return Layer.TRANSLUCENT;}
    }
}
