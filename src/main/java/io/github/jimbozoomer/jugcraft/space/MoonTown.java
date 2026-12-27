package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** A district is reached via the public archive. The chart predicts sites from
 * the world's own spacing without generating distant chunks or scanning saves. */
public final class MoonTown {
    private static final Block[] CRESTS=new Block[3],LIFTS=new Block[3];
    static final Item[] CHARTS=new Item[3];
    static final Block[] INSPECTION=new Block[3];
    static final int[][] SEALS={{-17,2,-7},{17,2,-7},{0,2,23},{0,5,-24}};
    static final Block VAULT=terminal("customs_ledger",3);
    static final Block COUNTER=block("guild_floor",stone(),Block::new);
    static final Block CHIME=block("crescent_chime",stone().lightLevel(s->14).noOcclusion(),Chime::new);
    static final Block PRIZE=block("eclipse_beacon",stone().lightLevel(s->15).noOcclusion(),Chime::new);
    static final Item RESERVE=item("customs_reserve",Suit.Reserve::new);
    static final Item LOG=item("quarantine_dispatch",Dispatch::new);
    private static BlockBehaviour.Properties stone(){
        return BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS).strength(2,8);
    }
    static Block crest(Kind k){return CRESTS[k.ordinal()];}
    static Block lift(Kind k){return LIFTS[k.ordinal()];}
    static void register(){
        Registry.register(BuiltInRegistries.FEATURE_TYPE,Jugcraft.id("lunar_districts"),CODEC);
        for(Kind k:Kind.values()){
            CRESTS[k.ordinal()]=block(k.id+"_crest",stone().lightLevel(s->8),Block::new);
            LIFTS[k.ordinal()]=block(k.id+"_lift",stone().lightLevel(s->13).noOcclusion(),p->new Lift(p,k));
            CHARTS[k.ordinal()]=item(k.id+"_chart",p->new Chart(p,k));
        }
        for(int i=0;i<3;i++)INSPECTION[i]=terminal("inspection_"+List.of("west","east","south").get(i),i);
        GuildDecor.register();
        Bellmarket.register();
        GateKeeper.register();
        InvertedChoir.register();
        Relief.register();
        Convoy.register();
        CheeseFair.register();
        MoonSupper.register();
        MarketOrders.register();
        Lunaryan.register();
        ServerTickEvents.END_SERVER_TICK.register(server->{
            if(server.getTickCount()%40!=0)return;
            var moon=server.getLevel(MOON);
            if(moon==null || moon.players().isEmpty())return;
            // Current settings govern new terrain. Already built towns keep their staff.
            var active=new HashSet<Site>();
            for(var p:moon.players()){
                if(p.isSpectator())continue;
                var at=p.blockPosition();
                if(Math.abs(at.getY()-STREET)>=45)continue;
                for(int spacing=2;spacing<=6;spacing++){
                    var site=new LunarDistricts(1,true,spacing).nearby(moon.getSeed(),at);
                    if(site.center().closerThan(at,45) && active.add(site) && authentic(moon,site))
                        Lunaryan.staff(moon,site);
                }
            }
        });
    }
    static void say(ServerPlayer p,String key,Object...args){
        p.sendSystemMessage(Component.translatable("district.jugcraft."+key,args));
    }
    static void announce(ServerPlayer p,BlockPos at){
        if(p.level().getBlockState(at).getBlock() instanceof Lift l)
            say(p,l.kind==Kind.GATE ? "danger" : "welcome",l.kind.title());
    }
    static void bearing(ServerPlayer p,Kind k,boolean fresh){
        bearing(p,k,fresh,p.level(),p.blockPosition().atY(0));
    }
    static void bearing(ServerPlayer p,Kind k,boolean fresh,ServerLevel w,BlockPos here){
        var grid=of(w);
        if(!w.dimension().equals(MOON) || !grid.enabled()){say(p,"no_map");return;}
        int i=grid.index(here.getX()),j=grid.index(here.getZ());
        var visits=LunarChoir.Visits.of(w);
        BlockPos best=null;
        for(int x=i-6;x<=i+6;x++)for(int z=j-6;z<=j+6;z++){
            Site site=grid.site(w.getSeed(),x,z);
            if(site.kind()!=k)continue;
            var at=site.center().atY(0);
            if(!w.getWorldBorder().isWithinBounds(at) || fresh && visits.knows(p,at))continue;
            if(best==null || at.distSqr(here)<best.distSqr(here))best=at;
        }
        if(best==null){say(p,"far");return;}
        say(p,"bearing",k.title(),best.getX(),best.getZ(),Math.round(Math.sqrt(best.distSqr(here))));
        if(k==Kind.BELL && grid.relief())ReliefJobs.say(p,"bearing",best.getX()+32,best.getZ()+16);
    }
    private static final class Chart extends Item {
        private final Kind kind;
        Chart(Properties props,Kind k){super(props);kind=k;}
        @Override public InteractionResult use(Level w,Player player,InteractionHand hand){
            if(player instanceof ServerPlayer p)bearing(p,kind,p.isSecondaryUseActive());
            return InteractionResult.SUCCESS;
        }
    }
    private static final class Dispatch extends Item {
        Dispatch(Properties props){super(props);}
        @Override public InteractionResult use(Level w,Player player,InteractionHand hand){
            if(player instanceof ServerPlayer p)say(p,"dispatch");
            return InteractionResult.SUCCESS;
        }
    }
    private static final class Lift extends Block {
        private final Kind kind;
        private static final VoxelShape SHAPE=Shapes.or(box(1,0,1,15,3,15),box(3,3,3,13,13,13),box(1,13,1,15,16,15));
        Lift(BlockBehaviour.Properties props,Kind k){super(props);kind=k;}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return SHAPE;}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level w,BlockPos pos,Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p && !p.isSpectator()){
                if(p.isSecondaryUseActive())ride(p,pos,kind);
                else if(pos.getY()==STREET+1)say(p,"return",kind.title());
                else announce(p,pos);
            }
            return InteractionResult.SUCCESS;
        }
    }

    static void ride(ServerPlayer p,BlockPos at,Kind k){
        var w=p.level();
        if(!w.dimension().equals(MOON) || !p.isAlive() || p.isPassenger() || p.isSpectator())return;
        // A previous district remains usable if the owner changes future spacing.
        BlockPos bottom=at.atY(STREET+1),origin=bottom.north(4);
        if(!ChoirField.local(w.getSeed(),at).equals(origin.atY(0)) ||
                !authentic(w,new Site(origin.atY(STREET),k))){
            say(p,"broken");return;
        }
        boolean up=at.equals(bottom);
        BlockPos top=up ? null : at;
        if(up)for(int y=STREET+3;y<=w.getMaxY()-LunarArchive.DEPTH;y++){
            var test=at.atY(y);
            if(w.getBlockState(test).is(lift(k)) && archive(p,test)){top=test;break;}
        }
        if(top==null || top.getY()<=STREET+2 || !w.getBlockState(top).is(lift(k)) || !archive(p,top)){
            say(p,"broken");return;
        }
        if(!up && !LunarChoir.Visits.of(w).knows(p,origin)){say(p,"locked");return;}
        if(!LunarArchive.arrive(p,up ? top : bottom,up,180)){say(p,"blocked");return;}
        say(p,up ? "back" : "arrive_"+k.id);
        if(!up && k==Kind.GATE && of(w).choir())
            p.sendSystemMessage(Component.translatable("bell_below.jugcraft.path"));
    }
    private static boolean archive(ServerPlayer p,BlockPos top){
        var w=p.level();var at=top.north(2);
        return w.getBlockState(at).is(LunarChoir.CANTOR) && LunarArchive.lower(w,at);
    }

    private static Block terminal(String id,int station){
        return block(id,stone().lightLevel(s->12),p->new Terminal(p,station));
    }
    private static final class Terminal extends Block {
        private final int station;
        Terminal(BlockBehaviour.Properties props,int i){super(props);station=i;}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level w,BlockPos pos,Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p)Quarantine.inspect(p,pos,station);
            return InteractionResult.SUCCESS;
        }
    }
    private static final class Chime extends Block {
        private static final VoxelShape SHAPE=Shapes.or(box(2,0,2,14,2,14),box(3,2,3,13,16,13));
        Chime(BlockBehaviour.Properties props){super(props);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return SHAPE;}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level w,BlockPos pos,Player player,BlockHitResult hit){
            if(!w.isClientSide())w.playSound(null,pos,net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,
                net.minecraft.sounds.SoundSource.BLOCKS,1,state.is(PRIZE) ? .6f : 1.5f);
            return InteractionResult.SUCCESS;
        }
    }
}
