package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;
import static io.github.jimbozoomer.jugcraft.space.CanalFarm.*;

/** Plant the edible date. A high tide opens the fan and charges one crop.
 * Drain the channel to pick. Only the rooted cell ever drops a seed. */
final class WindPalm extends Block {
    static final int SHOOT=0,ROOT=1,TRUNK=2,FAN=3,FRUIT=4;
    static final IntegerProperty PART=IntegerProperty.create("part",SHOOT,FRUIT);
    static final Block DATE=Spaceflight.block("wind_date",Properties.of().strength(.6f).noOcclusion()
            .sound(SoundType.BAMBOO).pushReaction(PushReaction.IMMOVEABLE),WindPalm::new,
            (b,p)->new BlockItem(b,p.food(new FoodProperties.Builder().nutrition(3).saturationModifier(.45f).build())));
    static BlockState part(int n){return DATE.defaultBlockState().setValue(PART,n);}
    static void register(){}
    private WindPalm(Properties p){
        super(p);
        registerDefaultState(defaultBlockState().setValue(PART,SHOOT));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(PART);}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
        return switch(s.getValue(PART)){
            case SHOOT -> box(3,0,3,13,10,13);
            case ROOT -> box(4,0,4,12,16,12);
            case TRUNK -> box(5,0,5,11,16,11);
            default -> box(0,0,0,16,16,16);
        };
    }
    @Override protected VoxelShape getCollisionShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
        return s.getValue(PART)==SHOOT ? Shapes.empty() : box(5,0,5,11,16,11);
    }
    private static boolean soil(BlockState s){return s.is(CHALK) || s.is(OCHRE);}
    private static int at(BlockGetter w,BlockPos q){
        var s=w.getBlockState(q);
        return s.is(DATE) ? s.getValue(PART) : -1;
    }
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos q){
        return switch(s.getValue(PART)){
            case SHOOT,ROOT -> soil(w.getBlockState(q.below()));
            case TRUNK -> at(w,q.below())==ROOT;
            default -> at(w,q.below())==TRUNK;
        };
    }
    @Override protected BlockState updateShape(BlockState s,LevelReader w,ScheduledTickAccess ticks,BlockPos q,
            Direction side,BlockPos other,BlockState next,RandomSource random){
        if(side.getAxis()==Direction.Axis.Y)ticks.scheduleTick(q,this,1);
        return s;
    }
    @Override protected void tick(BlockState s,ServerLevel w,BlockPos q,RandomSource random){
        int n=s.getValue(PART);
        if(!canSurvive(s,w,q))w.destroyBlock(q,n<=ROOT);
        else if(n==ROOT && at(w,q.above())!=TRUNK)w.setBlockAndUpdate(q,part(SHOOT));
        else if(n==TRUNK && at(w,q.above())<FAN)w.removeBlock(q,false);
    }
    private static int tide(ServerLevel w,BlockPos root){
        int wet=-1;
        for(var dir:Direction.Plane.HORIZONTAL){
            var q=root.below().relative(dir);
            if(!w.hasChunkAt(q))return -1;
            var s=w.getBlockState(q);
            if(s.is(CHANNEL) || s.is(GATE))wet=Math.max(wet,s.getValue(WET) ? 1 : 0);
        }
        return wet;
    }
    private static String tend(ServerPlayer p,BlockPos q,int n){
        var w=p.level();
        var root=q.below(n<=ROOT ? 0 : n==TRUNK ? 1 : 2);
        var top=root.above(2);
        boolean young=n==SHOOT;
        if(!soil(w.getBlockState(root.below())) || (!young &&
                (at(w,root)!=ROOT || at(w,root.above())!=TRUNK || at(w,top)<FAN)))return "palm_space";
        int tide=tide(w,root);
        if(tide<0)return "palm_edge";
        boolean pick=at(w,top)==FRUIT;
        if(pick && tide==1)return "palm_drain";
        if(!pick && tide==0)return "palm_flood";
        if(!pick && w.getRawBrightness(root,0)<9)return "palm_light";
        if(young && (!w.isInWorldBounds(top) || !w.isEmptyBlock(root.above()) || !w.isEmptyBlock(top)))
            return "palm_space";
        for(int i=0;i<=2;i++)if(!Authority.mayChange(w,p,root.above(i)))return "protected";
        if(young){
            w.setBlockAndUpdate(root,part(ROOT));
            w.setBlockAndUpdate(root.above(),part(TRUNK));
        }
        if(!w.setBlockAndUpdate(top,part(pick ? FAN : FRUIT)))return "palm_space";
        w.playSound(null,root,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.8f,pick ? 1.35f : .8f);
        if(pick)Milkglass.give(p,new ItemStack(DATE,3));
        return pick ? "palm_picked" : "palm_drain";
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player player,BlockHitResult hit){
        if(player instanceof ServerPlayer p && !p.isSpectator())tell(p,tend(p,at,s.getValue(PART)));
        return InteractionResult.SUCCESS;
    }
}
