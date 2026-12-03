package io.github.jimbozoomer.jugcraft.academy;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import io.github.jimbozoomer.jugcraft.concordance.Saved;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN;
import static io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock.FACING;

/** Reading puzzles also work in player builds. Only matching, aligned puzzle pieces may change. */
public final class AcademySecrets {
    private AcademySecrets() {}
    // Initialize attachment types with the other academy registrations, before players load.
    static void register() {}
    private record Sequence(List<String> row,List<String> order,int bit,String story) {}
    private static final Sequence STACKS=new Sequence(List.of("bell","key","wing"),
            List.of("wing","bell","key"),1,"stacks");
    private static final Sequence HAND=new Sequence(List.of("seed","wave","sun","leaf","moon"),
            List.of("seed","wave","leaf","sun","moon"),2,"hand");
    private record Attempt(String dimension,BlockPos centre,int bit,int step,long last) {}
    private static final AttachmentType<Attempt> ATTEMPT=AttachmentRegistry.<Attempt>builder()
            .buildAndRegister(Jugcraft.id("academy_attempt"));
    private static final AttachmentType<Integer> DISCOVERIES=AttachmentRegistry.<Integer>builder()
            .persistent(Saved.versioned("academy_discoveries",Codec.INT)).copyOnDeath()
            .buildAndRegister(Jugcraft.id("academy_discoveries"));

    private static Component text(String key,Object... args) {
        return Component.translatable("academy.jugcraft.secret."+key,args);
    }

    public static int discoveries(ServerPlayer p) { return p.getAttachedOrElse(DISCOVERIES,0); }

    public static void journal(ServerPlayer p,Consumer<Component> line) {
        int known=discoveries(p);
        line.accept(text((known&1)==0?"find_stacks":"stacks"));
        if ((known&1)!=0 || (known&2)!=0) line.accept(text((known&2)==0?"find_hand":"hand"));
    }

    private static boolean allowed(ServerPlayer p,BlockPos pos) {
        if (!JugcraftAcademy.active() || p.distanceToSqr(Vec3.atCenterOf(pos))>64
                || !RateGate.allow(p,"academy_read",3)) return false;
        p.setAttached(JugcraftAcademy.VISITED,true);
        return true;
    }

    public static final class Book extends FacingDecorationBlock {
        private final String page;
        public Book(Properties properties,String page) {
            super(properties,new double[]{1,0,2,15,1.75,15});
            this.page=page;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult hit) {
            if (player instanceof ServerPlayer p && allowed(p,pos)) p.sendSystemMessage(text(page));
            return InteractionResult.SUCCESS;
        }
    }

    public static final class Seal extends FacingDecorationBlock {
        private final String symbol;
        public Seal(Properties properties,String symbol) {
            super(properties,new double[]{0,0,0,16,16,16});
            this.symbol=symbol;
            registerDefaultState(defaultBlockState().setValue(LIT,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(LIT);
        }
        @Override protected void tick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random) {
            if (state.getValue(LIT)) level.setBlockAndUpdate(pos,state.setValue(LIT,false));
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult hit) {
            if (player instanceof ServerPlayer p && l instanceof ServerLevel level && allowed(p,pos))
                press(level,pos,s.getValue(FACING),p,symbol);
            return InteractionResult.SUCCESS;
        }
    }

    public static final class Shelf extends FacingDecorationBlock {
        public Shelf(Properties properties) {
            super(properties.noOcclusion(),new double[]{0,0,0,16,16,16});
            registerDefaultState(defaultBlockState().setValue(OPEN,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(OPEN);
        }
        @Override protected VoxelShape getCollisionShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext c) {
            return s.getValue(OPEN) ? Shapes.empty() : Shapes.block();
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext c) {
            return s.getValue(OPEN) ? (s.getValue(FACING).getAxis()==Direction.Axis.Z ? SIDES_X : SIDES_Z) : Shapes.block();
        }
        private static final VoxelShape SIDES_X=Shapes.or(Block.box(0,0,0,1,16,16),Block.box(15,0,0,16,16,16));
        private static final VoxelShape SIDES_Z=Shapes.or(Block.box(0,0,0,16,16,1),Block.box(0,0,15,16,16,16));
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult hit) {
            if (l instanceof ServerLevel level && player instanceof ServerPlayer p && p.distanceToSqr(Vec3.atCenterOf(pos))<=64) {
                var front=s.getValue(FACING);
                // Always permit exit, including after a reload or when the academy is disabled.
                if ((p.getX()-pos.getX()-.5)*front.getStepX()+(p.getZ()-pos.getZ()-.5)*front.getStepZ()<0) {
                    setShelf(level,pos,front);
                    setShelf(level,pos.above(),front);
                    setShelf(level,pos.below(),front);
                } else if (allowed(p,pos)) p.sendSystemMessage(text("find_stacks"));
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static boolean shelf(ServerLevel level,BlockPos pos,Direction front) {
        var state=level.getBlockState(pos);
        return state.getBlock() instanceof Shelf && state.getValue(FACING)==front;
    }
    private static void setShelf(ServerLevel level,BlockPos pos,Direction front) {
        if (shelf(level,pos,front)) level.setBlockAndUpdate(pos,level.getBlockState(pos).setValue(OPEN,true));
    }

    private static boolean matches(ServerLevel level,BlockPos centre,Direction front,Direction along,Sequence seq) {
        for (int i=0;i<seq.row.size();i++) {
            BlockPos pos=centre.relative(along,i-seq.row.size()/2);
            if (!level.hasChunkAt(pos)) return false;
            BlockState s=level.getBlockState(pos);
            if (!(s.getBlock() instanceof Seal seal) || !seal.symbol.equals(seq.row.get(i)) || s.getValue(FACING)!=front)
                return false;
        }
        return seq!=STACKS || shelf(level,centre.below(),front) && shelf(level,centre.below(2),front);
    }

    private static void press(ServerLevel level,BlockPos pos,Direction front,ServerPlayer p,String symbol) {
        var seq=STACKS.row.contains(symbol)?STACKS:HAND;
        int half=seq.row.size()/2;
        if (p.isShiftKeyDown()) {
            p.sendSystemMessage(text(symbol));
            return;
        }
        Direction along=front.getClockWise();
        BlockPos centre=pos.relative(along,half-seq.row.indexOf(symbol));
        if (!matches(level,centre,front,along,seq)) {
            along=along.getOpposite();
            centre=pos.relative(along,half-seq.row.indexOf(symbol));
            if (!matches(level,centre,front,along,seq)) {
                p.sendSystemMessage(text("arrange_"+seq.story));
                return;
            }
        }
        long now=level.getGameTime();
        String dim=level.dimension().identifier().toString();
        var old=p.getAttached(ATTEMPT);
        int index=old!=null && old.dimension.equals(dim) && old.centre.equals(centre) && old.bit==seq.bit
                && now>=old.last && now-old.last<1800 ? old.step : 0;
        boolean right=seq.order.get(index).equals(symbol);
        level.playSound(null,pos,net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(),
                net.minecraft.sounds.SoundSource.BLOCKS,.45f,right?.9f+.15f*index:.57f);
        int next=right?index+1:seq.order.getFirst().equals(symbol)?1:0;
        if (next<seq.order.size()) {
            p.setAttached(ATTEMPT,new Attempt(dim,centre,seq.bit,next,now));
            p.sendSystemMessage(text(right?"correct":"retry",text(symbol),next,seq.order.size()));
            return;
        }
        p.removeAttached(ATTEMPT);
        if (seq==STACKS) {
            setShelf(level,centre.below(),front);
            setShelf(level,centre.below(2),front);
        }
        for (int i=-half;i<=half;i++) {
            var at=centre.relative(along,i);
            var state=level.getBlockState(at);
            if (state.getBlock() instanceof Seal) {
                level.setBlockAndUpdate(at,state.setValue(LIT,true));
                level.scheduleTick(at,state.getBlock(),seq==HAND?600:80);
            }
        }
        int known=discoveries(p);
        if ((known&seq.bit)==0) p.setAttached(DISCOVERIES,known|seq.bit);
        p.sendSystemMessage(text(seq.story));
    }
}
