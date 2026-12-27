package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** The original curd-cap route stays available alongside the Milkglass dairy. */
public final class MoonDairy {
    public static final IntegerProperty AGE=IntegerProperty.create("growth",0,3);
    public static final IntegerProperty PORTIONS=IntegerProperty.create("quarters",1,4);
    public static final IntegerProperty RIND=IntegerProperty.create("rind",0,2);
    public static final Block CAP=block("curd_cap",BlockBehaviour.Properties.ofFullCopy(Blocks.RED_MUSHROOM)
            .randomTicks().noOcclusion().lightLevel(s->1+s.getValue(AGE)),Cap::new);
    public static final Block CURD=serving("moon_curd",2,.25f);
    public static final Block CREAM=serving("crescent_cream_wedge",4,.5f);
    public static final Block GOLD=serving("sunward_gold_wedge",6,.8f);
    public static final Block FRESH=block("crescent_cream_wheel",wheel().randomTicks(),p->new Wheel(p,false));
    public static final Block AGED=block("sunward_gold_wheel",wheel(),p->new Wheel(p,true));

    static final Block ROSE=serving("rose_rind_wedge",7,.7f);
    static final Block ROSE_WHEEL=block("rose_rind_wheel",wheel(),p->new Wheel(p,true));
    public static final Block SWISS=serving("crater_swiss_wedge",6,.65f);
    public static final Block BLUE=serving("eclipse_blue_wedge",7,.7f);
    public static final Block SWISS_WHEEL=block("crater_swiss_wheel",wheel(),p->new Wheel(p,true));
    public static final Block BLUE_WHEEL=block("eclipse_blue_wheel",wheel().lightLevel(s->3),p->new Wheel(p,true));

    static void register() { Milkglass.register(); FreightCanteen.register(); }
    static Block wedge(Block wheel){
        if(wheel==ROSE_WHEEL)return ROSE;
        if(wheel==SWISS_WHEEL)return SWISS;
        if(wheel==BLUE_WHEEL)return BLUE;
        return wheel==AGED ? GOLD : CREAM;
    }
    static Block serving(String name,int nutrition,float saturation) {
        return serving(name,nutrition,saturation,null);
    }
    static Block serving(String name,int nutrition,float saturation,Item remainder) {
        return block(name,wheel(),Serving::new,(block,p)->new BlockItem(block,
                (remainder==null ? p : p.usingConvertsTo(remainder).stacksTo(16)).food(food(nutrition,saturation))) {
            @Override public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext c) {
                return c.isSecondaryUseActive() || c.getPlayer()==null ? super.useOn(c) : InteractionResult.PASS;
            }
        });
    }
    private static FoodProperties food(int nutrition,float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
    }
    private static BlockBehaviour.Properties wheel() {
        return BlockBehaviour.Properties.of().strength(.4f).sound(SoundType.WOOL).noOcclusion();
    }
    static boolean lamp(LevelReader w,BlockPos at) {
        for (var d:Direction.values()) {
            BlockPos n=at.relative(d);
            if (w.hasChunkAt(n) && w.getBlockState(n).is(LunarChoir.LIGHT)) return true;
        }
        return false;
    }
    private static void hint(Player p,String key) { p.sendOverlayMessage(Component.translatable("choir.jugcraft."+key)); }

    abstract static class Tabletop extends Block {
        Tabletop(Properties props) { super(props); }
        @Override protected BlockState updateShape(BlockState s,LevelReader w,ScheduledTickAccess ticks,BlockPos pos,
                Direction dir,BlockPos neighbor,BlockState other,RandomSource random) {
            return dir==Direction.DOWN && !canSurvive(s,w,pos) ? Blocks.AIR.defaultBlockState() : s;
        }
        @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos at) {
            return Block.canSupportCenter(w,at.below(),Direction.UP);
        }
    }

    static final class Serving extends Tabletop {
        private static final VoxelShape PLATE=Shapes.or(box(2,0,2,14,2.5,14),box(4,2.5,4,12,6.5,12));
        Serving(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext ctx) { return PLATE; }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player player,BlockHitResult hit) {
            if (level instanceof ServerLevel w && player instanceof ServerPlayer p && !p.isSpectator()
                    && Authority.mayChange(w,p,pos) && w.removeBlock(pos,false))
                p.getInventory().placeItemBackInInventory(new ItemStack(this),net.minecraft.util.Prediction.SERVER_ONLY);
            return InteractionResult.SUCCESS;
        }
    }

    static final class Cap extends Tabletop {
        private static final VoxelShape[] SHAPES={box(5,0,5,11,4,11),box(4,0,4,12,7,12),
                box(2,0,2,14,10,14),box(1,0,1,15,13,15)};
        Cap(Properties props) {
            super(props);
            registerDefaultState(defaultBlockState().setValue(AGE,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(AGE); }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext ctx) {
            return SHAPES[s.getValue(AGE)];
        }
        @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos at) {
            var soil=w.getBlockState(at.below());
            return soil.is(ROCK) || soil.is(DUST);
        }
        @Override protected boolean isRandomlyTicking(BlockState s) { return s.getValue(AGE)<3; }
        private String need(ServerLevel w,BlockPos at) {
            if (!w.dimension().equals(MOON) && !lamp(w,at)) return "cap_lamp";
            return w.getRawBrightness(at,0)<8 ? "cap_dark" : "cap_growing";
        }
        @Override protected void randomTick(BlockState s,ServerLevel w,BlockPos pos,RandomSource random) {
            if (isRandomlyTicking(s) && need(w,pos).equals("cap_growing")) w.setBlockAndUpdate(pos,s.cycle(AGE));
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player player,BlockHitResult hit) {
            if (level instanceof ServerLevel w && player instanceof ServerPlayer p) {
                if (s.getValue(AGE)<3) hint(p,need(w,pos));
                else if (!p.isSpectator() && Authority.mayChange(w,p,pos) && w.setBlockAndUpdate(pos,s.setValue(AGE,1))) {
                    p.getInventory().placeItemBackInInventory(new ItemStack(CURD,2),net.minecraft.util.Prediction.SERVER_ONLY);
                    w.playSound(null,pos,SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,SoundSource.BLOCKS,1,1);
                    hint(p,"picked");
                }
            }
            return InteractionResult.SUCCESS;
        }
    }

    static final class Wheel extends Tabletop {
        private static final VoxelShape[] SHAPES=new VoxelShape[4];
        static {
            VoxelShape shape=box(0,0,0,16,1,16);
            for (int i=0;i<4;i++) {
                int x=(i==0 || i==3) ? 2 : 8,z=i<2 ? 2 : 8;
                SHAPES[i]=shape=Shapes.or(shape,box(x,1,z,x+6,7,z+6));
            }
        }
        private final boolean aged;
        Wheel(Properties props,boolean aged) {
            super(props);
            this.aged=aged;
            registerDefaultState(defaultBlockState().setValue(PORTIONS,4).setValue(RIND,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(PORTIONS,RIND); }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext ctx) {
            return SHAPES[s.getValue(PORTIONS)-1];
        }
        @Override protected boolean isRandomlyTicking(BlockState s) { return !aged && s.getValue(PORTIONS)==4; }
        private boolean curing(ServerLevel w,BlockPos at) {
            return lamp(w,at) || w.dimension().equals(MOON) && w.canSeeSky(at.above());
        }
        @Override protected void randomTick(BlockState s,ServerLevel w,BlockPos pos,RandomSource random) {
            if (isRandomlyTicking(s) && curing(w,pos))
                w.setBlockAndUpdate(pos,s.getValue(RIND)==2 ? AGED.defaultBlockState() : s.cycle(RIND));
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player player,BlockHitResult hit) {
            if (level instanceof ServerLevel w && player instanceof ServerPlayer p) {
                int n=s.getValue(PORTIONS);
                if (p.isSecondaryUseActive()) {
                    if(aged)p.sendOverlayMessage(Component.translatable("dairy.jugcraft.portions",getName(),n));
                    else hint(p,n<4 ? "cut" : curing(w,pos) ? "aging" : "wheel_lamp");
                } else if (!p.isSpectator() && Authority.mayChange(w,p,pos)
                        && w.setBlockAndUpdate(pos,n==1 ? Blocks.AIR.defaultBlockState() : s.setValue(PORTIONS,n-1))) {
                    p.getInventory().placeItemBackInInventory(new ItemStack(wedge(this)),net.minecraft.util.Prediction.SERVER_ONLY);
                    w.playSound(null,pos,SoundEvents.WOOL_BREAK,SoundSource.BLOCKS,.6f,1.3f);
                }
            }
            return InteractionResult.SUCCESS;
        }
    }
    private MoonDairy() {}
}
