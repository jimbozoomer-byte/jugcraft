package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;

/** Glazed channels retain a single irrigation pulse. No fluid blocks are placed
 * or extracted. Each connected run is inspected before any tiles are changed. */
public final class CanalFarm {
    static final BooleanProperty WET=BooleanProperty.create("filled");
    static final IntegerProperty AGE=IntegerProperty.create("growth",0,3);
    static final int LIMIT=160;
    public static final Block CHANNEL=block("glazed_watercourse",rock(MapColor.COLOR_CYAN),Channel::new);
    public static final Block GATE=block("canal_sluice",rock(MapColor.GOLD),Channel::new);
    public static final Block CACTUS=plant("spiral_cactus");
    public static final Block REED=plant("singing_reed");
    public static final Item FIG=item("helix_fig",p->new Item(p.food(food(3,.4f))));
    public static final Item GRAIN=item("reed_grain",Item::new);
    public static final Block LOAF=MoonDairy.serving("reed_flatbread",7,.65f);
    private static FoodProperties food(int n,float f){
        return new FoodProperties.Builder().nutrition(n).saturationModifier(f).build();
    }
    private static Block plant(String key){
        return block(key,BlockBehaviour.Properties.of().noCollision().instabreak().randomTicks()
                .sound(SoundType.CROP).mapColor(MapColor.PLANT),Crop::new);
    }
    static void register(){}

    static final class Channel extends Block {
        Channel(Properties p){
            super(p);
            registerDefaultState(defaultBlockState().setValue(WET,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(WET);}
        @Override protected boolean hasAnalogOutputSignal(BlockState s){return true;}
        @Override protected int getAnalogOutputSignal(BlockState s,Level w,BlockPos at,Direction side){
            return s.getValue(WET) ? 15 : 0;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos at,Player p,BlockHitResult hit){
            if(this!=GATE)return InteractionResult.PASS;
            if(p instanceof ServerPlayer server && !p.isSpectator())operate(server,at);
            return InteractionResult.SUCCESS;
        }
    }

    private static boolean source(ServerLevel w,BlockPos at){
        if(w.dimension().equals(MARS) && w.getBlockState(at.below()).is(CHALK))return true;
        for(Direction dir:Direction.values()){
            var near=at.relative(dir);
            if(!w.hasChunkAt(near))continue;
            var water=w.getFluidState(near);
            if(water.is(FluidTags.WATER) && water.isSource())return true;
        }
        return false;
    }

    private static boolean drawWell(ServerLevel w,BlockPos at){
        // A sealed vertical stack of pressure glass lets the lifting pump
        // draw from a lower spring without spending or replacing the water.
        for(int depth=1;depth<=12;depth++){
            var q=at.below(depth);
            if(!w.isInWorldBounds(q))return false;
            var fluid=w.getFluidState(q);
            if(fluid.is(FluidTags.WATER) && fluid.isSource())return true;
            var state=w.getBlockState(q);
            if(w.dimension().equals(MARS) && state.is(CHALK))return true;
            if(!state.is(GlassCut.GLASS))return false;
        }
        return false;
    }
    static boolean operate(ServerPlayer p,BlockPos at){return operate(p,at,false);}
    static boolean operate(ServerPlayer p,BlockPos at,boolean pump){
        var w=p.level();
        if(!w.hasChunkAt(at) || !w.getBlockState(at).is(GATE) || p.isSpectator())return false;
        boolean fill=!w.getBlockState(at).getValue(WET);
        if(pump && !w.getBlockState(at.above()).is(MarketPrize.PUMP))return false;
        if(fill && !source(w,at) && !(pump && drawWell(w,at))){
            tell(p,pump ? "pump_source" : "source");return false;
        }
        var queue=new ArrayDeque<BlockPos>();
        var run=new LinkedHashSet<BlockPos>();
        queue.add(at);
        run.add(at);
        while(!queue.isEmpty()){
            var pos=queue.removeFirst();
            if(!Authority.mayChange(w,p,pos)){tell(p,"protected");return false;}
            for(Direction side:Direction.values()){
                if(side.getAxis().isVertical() && !pump)continue;
                var next=pos.relative(side);
                if(!w.hasChunkAt(next)){tell(p,"unloaded");return false;}
                if(w.getBlockState(next).is(CHANNEL) && run.add(next)){
                    if(run.size()>LIMIT){tell(p,"too_long",LIMIT);return false;}
                    queue.addLast(next);
                }
            }
        }
        var exposed=new ArrayList<BlockPos>();
        // Complete the state change before notifying redstone and neighbours.
        for(var pos:run){
            var state=w.getBlockState(pos);
            if(!fill && state.is(CHANNEL) && state.getValue(WET))exposed.add(pos);
            w.setBlock(pos,state.setValue(WET,fill),Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
        }
        for(var pos:run){
            var block=w.getBlockState(pos).getBlock();
            w.updateNeighborsAt(pos,block);
            MirrorBasin.tide(w,pos);
            w.updateNeighbourForOutputSignal(pos,block);
        }
        w.playSound(null,at,fill ? SoundEvents.BUCKET_EMPTY : SoundEvents.BUCKET_FILL,SoundSource.BLOCKS,1,.85f);
        CanalChicken.ebb(w,exposed);
        tell(p,fill ? "flood" : "drain",run.size()-1);
        return true;
    }

    static final class Crop extends VegetationBlock implements BonemealableBlock {
        Crop(Properties p){
            super(p);
            registerDefaultState(defaultBlockState().setValue(AGE,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(AGE);}
        @Override protected boolean mayPlaceOn(BlockState s,BlockGetter w,BlockPos at){
            return s.is(CHALK) || s.is(OCHRE);
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
            int age=s.getValue(AGE);
            return age==0 ? box(4,0,4,12,7,12) : age==1 ? box(3,0,3,13,11,13) : box(2,0,2,14,16,14);
        }
        private boolean needsWater(int age){return age==1 || this==REED && age==0;}
        // Water at any adjoining edge wets the bed. Removing the pipes entirely
        // cannot stand in for the dry phase of a tended plot.
        String needs(LevelReader w,BlockPos at,int age){
            if(w.getRawBrightness(at,0)<9)return "light";
            boolean edge=false,wet=false;
            for(Direction side:Direction.Plane.HORIZONTAL){
                var pos=at.below().relative(side);
                if(!w.hasChunkAt(pos))return "unloaded";
                var s=w.getBlockState(pos);
                if(s.is(CHANNEL) || s.is(GATE)){
                    edge=true;
                    wet|=s.getValue(WET);
                }
            }
            if(!edge)return "edge";
            return wet==needsWater(age) ? null : wet ? "dry" : "wet";
        }
        boolean advance(ServerLevel w,BlockPos at,BlockState s){
            int age=s.getValue(AGE);
            return age<3 && w.getBlockState(at).equals(s) && s.canSurvive(w,at)
                    && needs(w,at,age)==null && w.setBlockAndUpdate(at,s.setValue(AGE,age+1));
        }
        @Override protected void randomTick(BlockState s,ServerLevel w,BlockPos at,RandomSource random){
            if(random.nextInt(3)==0)advance(w,at,s);
        }
        @Override public boolean isValidBonemealTarget(LevelReader w,BlockPos pos,BlockState s,BonemealSource source){
            int age=s.getValue(AGE);
            return age<3 && needs(w,pos,age)==null;
        }
        @Override public boolean isBonemealSuccess(Level w,RandomSource r,BlockPos pos,BlockState s,BonemealSource source){
            return true;
        }
        @Override public void performBonemeal(ServerLevel w,RandomSource r,BlockPos pos,BlockState s,BonemealSource source){
            advance(w,pos,s);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player p,BlockHitResult hit){
            if(p instanceof ServerPlayer player && !p.isSpectator()){
                var w=player.level();
                int age=s.getValue(AGE);
                if(this==REED)w.playSound(null,at,SoundEvents.NOTE_BLOCK_FLUTE.value(),SoundSource.BLOCKS,
                        .8f,new float[]{.67f,.84f,1f,1.34f}[age]);
                if(age==3){
                    if(Authority.mayChange(w,p,at) && w.getBlockState(at).equals(s)
                            && w.setBlockAndUpdate(at,s.setValue(AGE,0)))
                        Milkglass.give(player,new ItemStack(this==CACTUS ? FIG : GRAIN,2));
                }else{
                    String need=needs(w,at,age);
                    tell(p,need==null ? "growing" : need);
                }
            }
            return InteractionResult.SUCCESS;
        }
    }
    private CanalFarm(){}
}
