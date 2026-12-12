package io.github.jimbozoomer.jugcraft.space;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import static io.github.jimbozoomer.jugcraft.space.CanalFarm.*;

/** A double-ended reed punt. The pilot poles back the other way without turning
 * the hull across the narrow channel. No world edits, chunk tickets or clock jumps. */
final class SurveyRun {
    static final int NORTH=10, MID=20, SOUTH=28;
    private static final double SPEED=.055, HALF_LENGTH=1.39;
    private static final int DWELL=80;
    private int direction=1, rest=DWELL;
    private boolean flooded;
    private final Map<UUID,Integer> customers=new HashMap<>();

    static BlockPos landing(BlockPos c){return c.south(MID);}
    static UUID id(BlockPos c){return Martian.id(landing(c));}

    static void staff(ServerLevel w,BlockPos c){
        var at=landing(c);
        if(!w.isPositionEntityTicking(at) || !w.areEntitiesLoaded(ChunkPos.containing(at).pack()))return;
        // The pilot can be saved in a different, unloaded chunk from the landing.
        var ledger=GuildLedger.of(w);
        String key="punt/"+c.asLong();
        if(ledger.flags(key)!=0 || w.getEntity(id(c))!=null)return;
        if(!w.hasChunkAt(at.east(2)) || !w.getBlockState(at.east(2)).is(RiverMarket.DECK)
                || !Martian.open(w,c) || !clear(w,c,at.getZ()+.5,at.getZ()+.5))return;
        var pilot=Martian.PILOT.create(w,EntitySpawnReason.STRUCTURE);
        if(pilot==null)return;
        pilot.chartHome(c);
        pilot.setUUID(id(c));
        pilot.snapTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
        pilot.setYBodyRot(0);
        pilot.setYHeadRot(0);
        if(w.noCollision(pilot) && w.addFreshEntity(pilot))ledger.add(key,1);
    }

    // Check the entire swept length, including both raised tips. Old flat
    // bridges and player additions are banks. The pilot can still serve the
    // open reach between them. Never fetch a missing chunk to probe a route.
    static boolean clear(ServerLevel w,BlockPos c,double from,double to){
        int lo=Mth.floor(Math.min(from,to)-HALF_LENGTH);
        int hi=Mth.floor(Math.max(from,to)+HALF_LENGTH);
        var p=new BlockPos.MutableBlockPos();
        for(int z=lo;z<=hi;z++){
            p.set(c.getX(),c.getY()-1,z);
            if(!w.hasChunkAt(p))return false;
            var bed=w.getBlockState(p);
            if(!bed.is(CHANNEL) || !bed.getValue(WET))return false;
            for(int y=0;y<3;y++){
                p.set(c.getX(),c.getY()+y,z);
                if(!w.isEmptyBlock(p))return false;
            }
        }
        return true;
    }

    private static boolean onCourse(Martian pilot,BlockPos c){
        double z=pilot.getZ()-c.getZ()-.5;
        return Math.abs(pilot.getX()-c.getX()-.5)<.02 && Math.abs(pilot.getY()-c.getY())<.02
                && z>=NORTH-.01 && z<=SOUTH+.01;
    }

    private static boolean ready(ServerLevel w,Martian pilot,BlockPos c){
        return w.dimension().equals(Spaceflight.MARS) && CanalSites.of(w).enabled()
                && onCourse(pilot,c) && Martian.open(w,c);
    }

    private static boolean trading(ServerPlayer player,Martian pilot,BlockPos c){
        return player.isAlive() && !player.isSpectator() && pilot.isAlive() && !pilot.isRemoved()
                && player.level()==pilot.level() && player.distanceToSqr(pilot)<=36
                && ready(player.level(),pilot,c) && clear(player.level(),c,pilot.getZ(),pilot.getZ());
    }

    void visit(ServerPlayer p,Martian pilot,BlockPos c){
        if(!trading(p,pilot,c)){
            Mars.tell(p,Martian.open(p.level(),c) ? "punt_blocked" : "dry_quay",c.getX(),c.getZ()+6);
            return;
        }
        rest=Math.max(rest,40);
        int region=CanalSites.variant(p.level().getSeed(),c);
        Mars.tell(p,"pilot_"+region);
        if(p.isSecondaryUseActive())return;
        var stock=RiverMarket.charts(region);
        Lunaryan.sell(stock,Mars.OCHRE,8,CACTUS,1);
        Lunaryan.sell(stock,Mars.OCHRE,8,REED,1);
        Lunaryan.sell(stock,GRAIN,4,GATE,1);
        Lunaryan.sell(stock,FIG,2,Mars.SUN,6);
        Lunaryan.sell(stock,LOAF,1,CanalLoom.LOOMS[region],1);
        PortKeepsakes.offers(p,stock);
        new Lunaryan.Counter(p,pilot.position(),stock,user->trading(user,pilot,c),offer->{})
                .openTradingScreen(p,pilot.getDisplayName(),1);
        if(p.containerMenu instanceof MerchantMenu menu)customers.put(p.getUUID(),menu.containerId);
    }

    boolean advance(ServerLevel w,Martian pilot,BlockPos c){
        if(pilot.tickCount%10==1){
            flooded=ready(w,pilot,c);
            customers.entrySet().removeIf(entry->{
                var p=w.getServer().getPlayerList().getPlayer(entry.getKey());
                return p==null || !(p.containerMenu instanceof MerchantMenu menu)
                        || menu.containerId!=entry.getValue() || !trading(p,pilot,c);
            });
        }
        if(!flooded || !customers.isEmpty() || !onCourse(pilot,c))return false;
        if(rest>0){rest--;return false;}
        double z=pilot.getZ(),origin=c.getZ()+.5;
        int stop=direction>0 ? (z<origin+MID ? MID : SOUTH) : (z>origin+MID ? MID : NORTH);
        double goal=origin+stop;
        double next=z+Math.clamp(goal-z,-SPEED,SPEED);
        if(!clear(w,c,z,next)){
            direction=-direction;
            rest=40;
            return false;
        }
        pilot.setPos(pilot.getX(),pilot.getY(),next);
        if(pilot.tickCount%5==0)
            w.sendParticles(ParticleTypes.SPLASH,pilot.getX(),pilot.getY()+.04,next-direction,2,.24,0,.08,.01);
        if(Math.abs(goal-next)<.00001){
            if(stop!=MID)direction=-direction;
            rest=DWELL;
            w.playSound(null,pilot.blockPosition(),SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.NEUTRAL,.36f,stop==MID ? 1.25f : .94f);
        }
        return true;
    }

    void save(ValueOutput out){
        out.putInt("PuntDirection",direction);
        out.putInt("PuntWait",rest);
    }
    void load(ValueInput in){
        direction=in.getIntOr("PuntDirection",1)<0 ? -1 : 1;
        rest=Math.clamp(in.getIntOr("PuntWait",DWELL),0,DWELL);
    }
}
