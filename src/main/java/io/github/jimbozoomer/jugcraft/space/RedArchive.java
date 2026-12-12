package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;

/** The Red Archivists kept six measures of their sea. The water lives
 * entirely in lined basins. A breach cannot release a fluid source into a
 * town. Every pour checks both beds before changing the first tile. */
final class RedArchive extends Block {
    static final IntegerProperty WATER=IntegerProperty.create("depth",0,3);
    private static Properties stone(){return rock(MapColor.COLOR_BLUE).pushReaction(PushReaction.IMMOVEABLE);}
    static final Block BED=Spaceflight.block("tidal_lining",stone().noOcclusion()
            .lightLevel(s->s.getValue(WATER)*3),Bed::new);
    static final Block VALVE=Spaceflight.block("conch_valve",stone().noOcclusion().lightLevel(s->9),RedArchive::new);
    static final Block VOICE=Spaceflight.block("red_broadcast",stone().noOcclusion().lightLevel(s->14),RedArchive::new);
    static final Block PEARL=Spaceflight.block("pearl_ashlar",rock(MapColor.SAND),Block::new);
    static final Block SHELL=Spaceflight.block("ammonite_limestone",rock(MapColor.SAND),Block::new);
    static final Block INK=Spaceflight.block("deep_sea_tile",rock(MapColor.COLOR_BLUE),Block::new);
    static final Block CREST=Spaceflight.block("whitecap_frieze",rock(MapColor.COLOR_CYAN),Block::new);
    static final Block[] GAUGES=new Block[3];
    static {for(int i=0;i<3;i++)GAUGES[i]=Spaceflight.block("soundings_"+(i+1),stone().lightLevel(s->7),Block::new);}
    static void register(){Undertow.register();}
    static final int[] START={3,3,0},GOAL={1,2,3};
    static final Direction[] BANK={Direction.WEST,Direction.SOUTH,Direction.EAST};
    static BlockPos hall(BlockPos c){return c.offset(30,-18,0);}
    static BlockPos voice(BlockPos h){return h.north(9);}
    static BlockPos valve(BlockPos h,int i){return h.relative(BANK[i],5);}
    static List<BlockPos> bed(BlockPos h,int i){
        var middle=h.relative(BANK[i],9);
        var out=new ArrayList<BlockPos>(21);
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)
            if(Math.abs(x)+Math.abs(z)<4)out.add(middle.offset(x,-1,z));
        return out;
    }
    static BlockState water(int n){return BED.defaultBlockState().setValue(WATER,n);}
    private static String site(BlockPos h){return "low_water/"+h.asLong();}
    static boolean quiet(ServerLevel w,BlockPos h){return GuildLedger.of(w).flags(site(h))!=0;}
    static void silence(ServerLevel w,BlockPos h){
        GuildLedger.of(w).set(site(h),1);
        w.playSound(null,voice(h),SoundEvents.BEACON_DEACTIVATE,SoundSource.BLOCKS,2,.8f);
        for(var p:w.players())if(inside(p.position(),h))tell(p,"red_quiet");
    }
    static boolean inside(Vec3 point,BlockPos h){
        var cell=BlockPos.containing(point);
        int x=cell.getX()-h.getX(),z=cell.getZ()-h.getZ();
        double y=point.y-h.getY();
        if(y< -1 || y>=14 || Math.abs(x)>13 || Math.abs(z)>13)return false;
        double edge=SoundingHall.shore(x,z);
        return edge>=0 && y<SoundingHall.ceiling(x,z,edge)+1;
    }
    private static final class Bed extends Block {
        private static final VoxelShape[] SURFACE={box(0,0,0,16,2,16),box(0,0,0,16,6,16),
                box(0,0,0,16,10,16),box(0,0,0,16,14,16)};
        Bed(Properties p){
            super(p);
            registerDefaultState(defaultBlockState().setValue(WATER,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(WATER);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext c){
            return SURFACE[s.getValue(WATER)];
        }
        @Override protected VoxelShape getCollisionShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext c){return SURFACE[0];}
        @Override protected VoxelShape getEntityInsideCollisionShape(BlockState s,BlockGetter w,BlockPos at,net.minecraft.world.entity.Entity e){
            return SURFACE[s.getValue(WATER)];
        }
        @Override protected void entityInside(BlockState s,Level w,BlockPos at,net.minecraft.world.entity.Entity e,
                net.minecraft.world.entity.InsideBlockEffectApplier effects,boolean hit){
            int n=s.getValue(WATER);
            if(n>0 && e.getY()<at.getY()+(2+4*n)/16.){
                double drag=1-.15*n;
                e.makeStuckInBlock(s,new Vec3(drag,1,drag));
            }
        }
    }
    private RedArchive(Properties p){super(p);}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext c){
        return box(1,0,1,15,16,15);
    }

    /** Never infer a site from a player-built copy of the console. */
    static BlockPos locate(ServerLevel w,BlockPos at){
        if(!w.dimension().equals(Spaceflight.MARS))return null;
        var grid=CanalSites.of(w);
        if(!grid.enabled())return null;
        var c=GlassCut.nearest(grid,at);
        var h=hall(c);
        if(!at.equals(voice(h)) && index(h,at)<0)return null;
        return PortHistory.predatesSite(w,c) ? null : h;
    }
    private static int index(BlockPos h,BlockPos at){
        for(int i=0;i<3;i++)if(valve(h,i).equals(at))return i;
        return -1;
    }
    private static boolean present(ServerLevel w,BlockPos q,Block b){
        return w.getWorldBorder().isWithinBounds(q) && w.hasChunkAt(q) && w.getBlockState(q).is(b);
    }
    private static void fault(ServerPlayer p,BlockPos q){
        tell(p,"red_repair",q.getX(),q.getY(),q.getZ());
    }
    /** Read the actual beds so progress survives restarts. The center can
     * re-prime repaired beds, but only after all 63 tiles pass inspection. */
    static int[] read(ServerPlayer p,BlockPos h,boolean repair){
        var w=p.level();
        if(!present(w,voice(h),VOICE)){fault(p,voice(h));return null;}
        int[] n={-1,-1,-1};
        for(int i=0;i<3;i++){
            if(!present(w,valve(h,i),VALVE)){fault(p,valve(h,i));return null;}
            for(var q:bed(h,i)){
                if(!present(w,q,BED)){fault(p,q);return null;}
                int v=w.getBlockState(q).getValue(WATER);
                if(n[i]!=-1 && n[i]!=v && !repair){tell(p,"red_prime");return null;}
                n[i]=v;
            }
        }
        if(!repair && n[0]+n[1]+n[2]!=6){tell(p,"red_prime");return null;}
        return n;
    }
    static boolean transfer(ServerPlayer p,BlockPos h,int from,boolean reverse){
        var w=p.level();
        if(Undertow.running(w,h)){tell(p,"red_busy");return false;}
        boolean prime=from<0;
        int[] n=read(p,h,prime);
        if(n==null)return false;
        int to=(from+(reverse ? 2 : 1))%3;
        if(prime)n=START.clone();
        else {
            if(n[from]==0 || n[to]==3){tell(p,"red_full");report(p,n);return false;}
            n[from]--;
            n[to]++;
        }
        var edits=new LinkedHashMap<BlockPos,BlockState>();
        for(int i=0;i<3;i++)if(prime || i==from || i==to){
            for(var q:bed(h,i)){
                if(!Authority.mayChange(w,p,q)){tell(p,"red_locked");return false;}
                edits.put(q,water(n[i]));
            }
        }
        for(var e:edits.entrySet()){
            var q=e.getKey();
            w.setBlock(q,e.getValue(),UPDATE_CLIENTS|UPDATE_KNOWN_SHAPE);
            if(w.getRandom().nextInt(4)==0)w.sendParticles(ParticleTypes.SPLASH,q.getX()+.5,q.getY()+.9,q.getZ()+.5,4,.25,.15,.25,0);
        }
        w.playSound(null,p.blockPosition(),SoundEvents.BUCKET_EMPTY,SoundSource.BLOCKS,1,.7f);
        report(p,n);
        if(Arrays.equals(n,GOAL))tell(p,"red_ready");
        return true;
    }
    private static void report(ServerPlayer p,int[] n){tell(p,"red_levels",n[0],n[1],n[2]);}

    private static void listen(ServerPlayer p,BlockPos h,boolean paper){
        var w=p.level();
        var ledger=GuildLedger.of(w);
        String key="broadcast/"+p.getStringUUID();
        boolean first=ledger.flags(key)==0;
        if(first || paper){
            if(first)ledger.set(key,1);
            else p.getMainHandItem().consume(1,p);
            ShoreReply.intercept(p,first);
            tell(p,"red_copy");
        }else tell(p,"red_paper");
        w.playSound(null,voice(h),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.RECORDS,1,.65f);
    }
    private InteractionResult operate(Level level,BlockPos at,Player player){
        if(!(player instanceof ServerPlayer p) || p.isSpectator())return InteractionResult.SUCCESS;
        var w=p.level();
        var h=locate(w,at);
        boolean center=this==VOICE;
        if(h==null || center!=at.equals(voice(h)) || !present(w,at,this)){
            tell(p,"red_display");
            return InteractionResult.SUCCESS;
        }
        if(center && quiet(w,h) && !p.isSecondaryUseActive()){
            listen(p,h,p.getMainHandItem().is(Items.PAPER));
            return InteractionResult.SUCCESS;
        }
        if(!Authority.mayChange(w,p,at))return InteractionResult.FAIL;
        if(!center)transfer(p,h,index(h,at),p.isSecondaryUseActive());
        else if(p.isSecondaryUseActive())transfer(p,h,-1,false);
        else {
            int[] n=read(p,h,false);
            if(n!=null){
                report(p,n);
                if(!Arrays.equals(n,GOAL))tell(p,"red_story");
                else Undertow.begin(p,h);
            }
        }
        return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level w,BlockPos at,Player p,BlockHitResult hit){
        return operate(w,at,p);
    }
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level w,BlockPos at,Player p,
            InteractionHand hand,BlockHitResult hit){
        return hand==InteractionHand.MAIN_HAND ? operate(w,at,p) : InteractionResult.SUCCESS;
    }
}
