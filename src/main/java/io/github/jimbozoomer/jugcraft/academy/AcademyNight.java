package io.github.jimbozoomer.jugcraft.academy;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

import static io.github.jimbozoomer.jugcraft.academy.AcademySecrets.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** The diagrams, dials and journal use the same four signs. Any orientation works in a home replica. */
public final class AcademyNight {
    private AcademyNight() {}
    public static final List<String> SIGNS=List.of("crown","sail","hare","fir");
    static final int GARDEN=128, SKY=256;
    public static final IntegerProperty SIGN=IntegerProperty.create("sign",0,3);

    public static final class Inlay extends Story {
        final int sign;
        public Inlay(Properties p,String name) {
            super(p,new double[]{0,0,0,16,16,16},"sign_"+name);
            sign=SIGNS.indexOf(name);
        }
    }

    /** Slow clock sampling, plus a random tick to recover after template placement with callbacks suppressed. */
    public static final class NightLight extends Story {
        public NightLight(Properties p,String name) {
            super(p.randomTicks().lightLevel(s -> s.getValue(LIT)?13:4),
                    name.equals("flowers")?new double[]{3,0,3,13,15,13}:new double[]{0,0,0,16,16,16},name);
            registerDefaultState(defaultBlockState().setValue(LIT,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(LIT);
        }
        @Override protected void onPlace(BlockState s,Level l,BlockPos pos,BlockState old,boolean moved) {
            if (!l.isClientSide() && !old.is(this)) l.scheduleTick(pos,this,1);
        }
        @Override protected void randomTick(BlockState s,ServerLevel l,BlockPos pos,RandomSource r) {
            if (!l.getBlockTicks().hasScheduledTick(pos,this)) l.scheduleTick(pos,this,1);
        }
        @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource r) {
            long time=Math.floorMod(l.getOverworldClockTime(),24000L);
            boolean night=time>=13000 && time<23000;
            if (s.getValue(LIT)!=night) l.setBlock(pos,s.setValue(LIT,night),Block.UPDATE_CLIENTS);
            l.scheduleTick(pos,this,100);
        }
    }

    public static final class Dial extends FacingDecorationBlock {
        private final boolean garden;
        public Dial(Properties p,boolean garden) {
            super(p,garden?new double[]{1,0,2,15,15,14}:new double[]{1,0,3,15,16,13});
            this.garden=garden;
            registerDefaultState(defaultBlockState().setValue(SIGN,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(SIGN);
        }
        private int neighbor(Level l,BlockPos pos,Direction front) {
            BlockState s=l.getBlockState(pos);
            return s.is(this) && s.getValue(FACING)==front?s.getValue(SIGN):-1;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult hit) {
            if (!(l instanceof ServerLevel level) || !(player instanceof ServerPlayer p) || !allowed(p,pos))
                return InteractionResult.SUCCESS;
            int i=s.getValue(SIGN);
            if (!p.isShiftKeyDown()) {
                i=(i+1)%4;
                l.setBlock(pos,s.setValue(SIGN,i),Block.UPDATE_CLIENTS);
                p.sendSystemMessage(text("turn",text("sign_"+SIGNS.get(i))));
            } else if (garden) {
                if (l.getBlockState(pos.below()).getBlock() instanceof Inlay in && in.sign==i) {
                    remember(p,GARDEN,"garden");
                    level.sendParticles(p,ParticleTypes.END_ROD,false,false,pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,12,.3,.1,.3,.02);
                } else p.sendSystemMessage(text("aim",text("sign_"+SIGNS.get(i))));
            } else {
                Direction front=s.getValue(FACING),right=front.getCounterClockWise();
                int a=neighbor(l,pos.relative(right.getOpposite()),front),b=neighbor(l,pos.relative(right),front);
                if (i==2 && (a==1 && b==3 || a==3 && b==1)) {
                    remember(p,SKY,"sky");
                    if (RateGate.allow(p,"academy_aurora",40)) aurora(level,p,pos,right,front);
                } else p.sendSystemMessage(text("align",text("sign_"+SIGNS.get(i))));
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static void aurora(ServerLevel level,ServerPlayer p,BlockPos pos,Direction along,Direction front) {
        int[] colors={0x52ffc7,0x69cdfa,0xd891ff};
        for (int n=-12;n<=12;n++) {
            double t=n/12.0, wave=Math.sin(t*3.8), depth=.37+.25*wave;
            double x=pos.getX()+.5+along.getStepX()*2.7*t+front.getStepX()*depth;
            double z=pos.getZ()+.5+along.getStepZ()*2.7*t+front.getStepZ()*depth;
            for (int band=0;band<3;band++) {
                double y=pos.getY()+1.9+.44*wave+.19*band;
                level.sendParticles(p,new DustParticleOptions(colors[band],1.55f),false,false,x,y,z,4,.075,.11,.075,.004);
            }
        }
    }
}
