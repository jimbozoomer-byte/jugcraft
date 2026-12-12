package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Full pressure walls, one deliberately permeable walk and two readable instruments. */
public final class StationFittings {
    static final EnumProperty<Direction> FACE=HorizontalDirectionalBlock.FACING;
    static final IntegerProperty MARK=IntegerProperty.create("mark",0,15);
    static final IntegerProperty LEVEL=IntegerProperty.create("reading",0,3);
    public static final Block PORTHOLE=block("orbital_porthole",BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS)
            .strength(1.5f,12).noOcclusion(),p->new TransparentBlock(p) {});
    public static final Block GRATE=block("orbital_grating",metal().noOcclusion(),Grate::new);
    public static final Block DECK=block("orbital_deck",metal(),Block::new);
    public static final Block ENAMEL=block("orbital_enamel",metal(),Block::new);
    public static final Block BAND=block("orbital_rescue_band",metal(),Block::new);
    public static final Block CAUTION=block("orbital_hazard_trim",metal(),Block::new);
    public static final Block GUIDE=block("orbital_guide_light",metal().lightLevel(s->12),Facing::new);
    public static final Block SIGN=block("orbital_bay_sign",metal().lightLevel(s->6),Sign::new);
    public static final Block GAUGE=block("orbital_pressure_gauge",metal().lightLevel(s->8)
            .pushReaction(PushReaction.IMMOVEABLE),Gauge::new);

    static void register() { /* Initialize the family alongside station machinery. */ }

    private static final class Grate extends Block {
        private static final VoxelShape WALK=box(0,12,0,16,16,16);
        Grate(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx) { return WALK; }
    }

    static class Facing extends Block {
        Facing(Properties p) {
            super(p);
            registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(FACE); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACE,ctx.getHorizontalDirection().getOpposite());
        }
        @Override protected BlockState rotate(BlockState s,Rotation r) { return s.setValue(FACE,r.rotate(s.getValue(FACE))); }
        @Override protected BlockState mirror(BlockState s,Mirror m) { return rotate(s,m.getRotation(s.getValue(FACE))); }
    }

    private static final class Sign extends Facing {
        Sign(Properties p) {
            super(p);
            registerDefaultState(defaultBlockState().setValue(MARK,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(FACE,MARK); }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos pos,Player player,BlockHitResult hit) {
            if (w instanceof ServerLevel level && player instanceof ServerPlayer p && !p.isSpectator()
                    && Authority.mayChange(level,p,pos)) {
                int next=Math.floorMod(s.getValue(MARK)+(p.isSecondaryUseActive() ? -1 : 1),16);
                w.setBlockAndUpdate(pos,s.setValue(MARK,next));
                p.sendOverlayMessage(Component.translatable("station.jugcraft.mark",next<10 ? Component.literal(""+next)
                        : Component.translatable("station.jugcraft.mark_"+next)));
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** The intake is opposite the placing player. Reuse the last completed air
     * survey, including its expiry. Adding gauges costs no additional room scans. */
    private static final class Gauge extends Facing {
        Gauge(Properties p) {
            super(p);
            registerDefaultState(defaultBlockState().setValue(LEVEL,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(FACE,LEVEL); }
        private int sample(ServerLevel w,BlockPos pos,BlockState s) {
            if (!vacuum(w)) return 100;
            var intake=pos.relative(s.getValue(FACE).getOpposite());
            return w.hasChunkAt(intake) ? Atmosphere.of(w).safePressure(w,intake) : 0;
        }
        @Override protected void onPlace(BlockState s,Level w,BlockPos pos,BlockState old,boolean moving) {
            super.onPlace(s,w,pos,old,moving);
            if (!w.isClientSide() && !old.is(this)) w.scheduleTick(pos,this,1);
        }
        @Override protected void tick(BlockState s,ServerLevel w,BlockPos pos,RandomSource random) {
            int pressure=sample(w,pos,s);
            int reading=pressure>=90 ? 3 : pressure>=65 ? 2 : pressure>=Atmosphere.SAFE ? 1 : 0;
            if (reading!=s.getValue(LEVEL)) w.setBlockAndUpdate(pos,s.setValue(LEVEL,reading));
            w.scheduleTick(pos,this,20);
        }
        @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
        @Override protected int getAnalogOutputSignal(BlockState s,Level w,BlockPos pos,Direction side) {
            return s.getValue(LEVEL)*5;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos pos,Player player,BlockHitResult hit) {
            if (w instanceof ServerLevel level && player instanceof ServerPlayer p) {
                int pressure=sample(level,pos,s);
                Direction intake=s.getValue(FACE).getOpposite();
                p.sendOverlayMessage(!vacuum(level) ? Component.translatable("station.jugcraft.ambient")
                        : Component.translatable(pressure==0 ? "station.jugcraft.unsafe" : "station.jugcraft.safe",
                                intake.getName(),pressure));
            }
            return InteractionResult.SUCCESS;
        }
    }
    private StationFittings() {}
}
