package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import static io.github.jimbozoomer.jugcraft.space.LunarTimber.hidden;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.AGE_3;

/** The visitors' ship and the finishes they teach local builders. */
public final class Relief {
    static final Block PEARL=block("sail_pearl",stone(),Block::new);
    static final Block PEARL_STAIR=block("sail_pearl_stairs",like(Blocks.STONE_STAIRS),
            p->new StairBlock(PEARL.defaultBlockState(),p) {});
    static final Block PEARL_SLAB=block("sail_pearl_slab",like(Blocks.STONE_SLAB),SlabBlock::new);
    static final Block AZURE=block("sounder_tile",stone(),Block::new);
    static final Block INLAY=block("gilded_sail_pearl",stone(),Block::new);
    static final Block SAIL=block("starlit_canvas",like(Blocks.SEA_LANTERN).lightLevel(s->9),Block::new);
    static final Block LAMP=block("sisters_lamp",like(Blocks.SEA_LANTERN).lightLevel(s->15),Block::new);
    static final Block GLASS=block("deep_sky_glass",like(Blocks.GLASS).noOcclusion(),p->new TransparentBlock(p) {});
    static final Block LIFT=hidden("seven_star_lift",fixture(),ReliefBoarding::new);
    static final Block DOCK=hidden("seven_star_dock",fixture(),ReliefBoarding::new);
    static final Block HELM=hidden("relief_helm",fixture(),Block::new);
    static final Block PATCH=hidden("relief_hatch",fixture(),Hatch::new);
    static final Block ORCHARD=hidden("ship_orchard",fixture().noOcclusion().noCollision()
            .randomTicks().lightLevel(s->2+3*s.getValue(AGE_3)),Orchard::new);
    static final Block POT=block("pendant_orchard",like(Blocks.FLOWER_POT)
            .noOcclusion().noCollision().randomTicks().lightLevel(s->2+3*s.getValue(AGE_3)),Orchard::new);
    static final Item FRUIT=item("dawn_drop",p->new Item(p.food(
            new FoodProperties.Builder().nutrition(4).saturationModifier(.45f).build())));
    static final Block KEEPSAKE=block("seven_sails",like(Blocks.AMETHYST_CLUSTER).noOcclusion()
            .lightLevel(s->s.getValue(BlockStateProperties.LIT)?14:4),Mobile::new);

    private static BlockBehaviour.Properties like(Block b){return BlockBehaviour.Properties.ofFullCopy(b);}
    private static BlockBehaviour.Properties stone(){return like(Blocks.STONE_BRICKS);}
    private static BlockBehaviour.Properties fixture(){
        return like(Blocks.BEDROCK).lightLevel(s->12).pushReaction(PushReaction.IMMOVEABLE).noLootTable();
    }
    static void register(){ReliefCrew.register();}

    static final class Hatch extends Block {
        Hatch(BlockBehaviour.Properties p){super(p);}
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState state,Level world,BlockPos at,
                Player p,InteractionHand hand,BlockHitResult hit){
            if(!(held.is(ROCK.asItem()) || held.isEmpty()))return InteractionResult.TRY_WITH_EMPTY_HAND;
            if(p instanceof ServerPlayer player && hand==InteractionHand.MAIN_HAND)
                ReliefJobs.patch(player,at,held);
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos at,
                Player p,BlockHitResult hit){
            if(p instanceof ServerPlayer player)ReliefJobs.patch(player,at,ItemStack.EMPTY);
            return InteractionResult.SUCCESS;
        }
    }

    /** A short espalier. The ripe canopy carries three hanging drops. Fruiting
     * needs a bright place, and taking a crop leaves the root in its pot. */
    static final class Orchard extends Block {
        private static final VoxelShape STEM=box(4,0,4,12,12,12),LEAVES=box(1,0,1,15,16,15);
        Orchard(BlockBehaviour.Properties p){
            super(p);
            registerDefaultState(defaultBlockState().setValue(AGE_3,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(AGE_3);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
            return s.getValue(AGE_3)<2?STEM:LEAVES;
        }
        @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos at){
            return this==ORCHARD || w.getBlockState(at.below()).isFaceSturdy(w,at.below(),Direction.UP);
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader w,ScheduledTickAccess ticks,
                BlockPos at,Direction dir,BlockPos next,BlockState neighbor,RandomSource random){
            return dir==Direction.DOWN && !canSurvive(s,w,at) ? Blocks.AIR.defaultBlockState() : s;
        }
        @Override protected boolean isRandomlyTicking(BlockState state){return state.getValue(AGE_3)<3;}
        @Override protected void randomTick(BlockState s,ServerLevel w,BlockPos pos,RandomSource random){
            int age=s.getValue(AGE_3);
            if(age<3 && w.getMaxLocalRawBrightness(pos.above())>=9 && random.nextInt(3)==0)
                w.setBlockAndUpdate(pos,s.setValue(AGE_3,age+1));
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player p,BlockHitResult hit){
            if(p instanceof ServerPlayer visitor)harvest(visitor,at);
            return InteractionResult.SUCCESS;
        }
        static void harvest(ServerPlayer p,BlockPos at){
            if(!ReliefJobs.canReach(p,at) || !Authority.mayChange(p.level(),p,at))return;
            var w=p.level();
            var s=w.getBlockState(at);
            if(!s.is(ORCHARD) && !s.is(POT))return;
            if(s.getValue(AGE_3)!=3){ReliefJobs.say(p,"fruit.wait");return;}
            if(w.setBlockAndUpdate(at,s.setValue(AGE_3,1))){
                Milkglass.give(p,new ItemStack(FRUIT,3));
                ReliefJobs.say(p,"fruit.ripe");
            }
        }
    }

    static final class Mobile extends Block {
        private static final VoxelShape SHAPE=box(1,0,2,15,15,14);
        Mobile(BlockBehaviour.Properties p){
            super(p);
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT,true));
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return SHAPE;}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BlockStateProperties.LIT);}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level w,BlockPos at,Player p,BlockHitResult hit){
            if(p instanceof ServerPlayer sp && ReliefJobs.canReach(sp,at) && Authority.mayChange(w,p,at)){
                w.setBlockAndUpdate(at,state.cycle(BlockStateProperties.LIT));
                w.playSound(null,at,net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,
                        net.minecraft.sounds.SoundSource.BLOCKS,.5f,state.getValue(BlockStateProperties.LIT)?.8f:1.35f);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
