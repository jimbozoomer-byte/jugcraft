package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** A wild parent stays under the scree. Its entire life cycle belongs to
 * this block. The pod is offered only after the adult has come up to eat. */
final class ShellDen extends Block {
    static final int HIDING=0,LOOKING=1,OUT=2,RESTING=3;
    static final IntegerProperty PHASE=IntegerProperty.create("shell",0,3);
    private static final VoxelShape LOW=box(0,0,0,16,5,16);
    private static final VoxelShape HIGH=Shapes.or(LOW,box(3,5,3,13,10,13));
    static final Block DEN=Spaceflight.block("mirror_burrow",Properties.of().strength(.9f)
            .sound(SoundType.GRAVEL).noOcclusion().pushReaction(PushReaction.IMMOVEABLE),ShellDen::new);
    private ShellDen(Properties props){
        super(props);
        registerDefaultState(defaultBlockState().setValue(PHASE,HIDING));
    }
    static void register(){}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(PHASE);}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
        return s.getValue(PHASE)==OUT ? HIGH : LOW;
    }
    @Override protected VoxelShape getCollisionShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return LOW;}

    private static boolean shift(ServerLevel w,BlockPos at,BlockState before,int next,int delay){
        if(!w.getBlockState(at).equals(before) || !w.setBlockAndUpdate(at,before.setValue(PHASE,next)))return false;
        if(delay>0)w.scheduleTick(at,DEN,delay);
        w.sendParticles(ParticleTypes.POOF,at.getX()+.5,at.getY()+.4,at.getZ()+.5,3,.13,.02,.13,.015);
        w.playSound(null,at,next==OUT ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.GRAVEL_STEP,
                SoundSource.NEUTRAL,.6f,1.3f);
        return true;
    }
    @Override public void stepOn(Level level,BlockPos at,BlockState s,Entity e){
        if(e instanceof ServerPlayer p && !p.isSpectator() && !p.isShiftKeyDown()
                && (s.getValue(PHASE)==OUT || s.getValue(PHASE)==LOOKING)
                && Authority.mayChange(p.level(),p,at)){
            // The pending tick can now expire harmlessly. Wait for it before
            // letting the next visitor wake this family.
            if(shift(p.level(),at,s,HIDING,0))Mars.tell(p,"shell_shy");
        }
        super.stepOn(level,at,s,e);
    }
    @Override protected void tick(BlockState state,ServerLevel w,BlockPos at,RandomSource r){
        int n=state.getValue(PHASE);
        if(n==LOOKING && w.isEmptyBlock(at.above()))shift(w,at,state,OUT,240);
        else if(n!=HIDING)shift(w,at,state,HIDING,0);
    }
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level level,BlockPos at,
            Player player,InteractionHand hand,BlockHitResult hit){
        if(!stack.is(CanalFarm.GRAIN) || s.getValue(PHASE)!=OUT)return InteractionResult.TRY_WITH_EMPTY_HAND;
        if(player instanceof ServerPlayer p && !p.isSpectator() && Authority.mayChange(p.level(),p,at)
                && shift(p.level(),at,s,RESTING,0)){
            stack.consume(1,p);
            Milkglass.give(p,new ItemStack(MirrorBasin.POD));
            Mars.tell(p,"shell_pod");
        }
        return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player player,BlockHitResult hit){
        if(player instanceof ServerPlayer p && !p.isSpectator()){
            var w=p.level();
            String hint=switch(s.getValue(PHASE)){
                case RESTING -> "shell_rest";
                case OUT -> "shell_grain";
                case LOOKING -> "shell_wait";
                default -> {
                    if(!w.isEmptyBlock(at.above()))yield "shell_space";
                    if(w.getBlockTicks().hasScheduledTick(at,DEN))yield "shell_rest";
                    if(Authority.mayChange(w,p,at))shift(w,at,s,LOOKING,36);
                    yield "shell_wait";
                }
            };
            Mars.tell(p,hint);
        }
        return InteractionResult.SUCCESS;
    }
}
