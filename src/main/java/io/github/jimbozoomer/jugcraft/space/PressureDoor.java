package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.agriculture.TallDecorationBlock;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;

/** Put the two striped faces toward one another. A single shutter also works as a manual bulkhead. */
public final class PressureDoor extends TallDecorationBlock implements EntityBlock {
    public static final BooleanProperty OPEN=BlockStateProperties.OPEN, CYCLING=BooleanProperty.create("cycling");
    private static final int REACH=6;
    private static final VoxelShape NS=Block.box(0,0,5,16,16,11), EW=Block.box(5,0,0,11,16,16);
    private static final VoxelShape SIDE_NS=Shapes.or(Block.box(0,0,5,1,16,11),Block.box(15,0,5,16,16,11));
    private static final VoxelShape SIDE_EW=Shapes.or(Block.box(5,0,0,11,16,1),Block.box(5,0,15,11,16,16));

    PressureDoor(Properties props) {
        super(props,NS,NS);
        registerDefaultState(defaultBlockState().setValue(OPEN,false).setValue(CYCLING,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(OPEN,CYCLING);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState s) { return new Bellows(pos,s); }
    // Observe either half. Redstone never requests a cycle or bypasses the pressure interlock.
    @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
    @Override protected int getAnalogOutputSignal(BlockState s,Level w,BlockPos pos,Direction side) {
        return s.getValue(OPEN) ? 15 : s.getValue(CYCLING) ? 8 : 0;
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext c) {
        boolean ns=s.getValue(FACING).getAxis()==Direction.Axis.Z;
        return s.getValue(OPEN) ? (ns ? SIDE_NS : SIDE_EW) : (ns ? NS : EW);
    }
    @Override protected VoxelShape getCollisionShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext c) {
        return getShape(s,w,pos,c);
    }

    // A permit only exists after an actual blocked cycle. It is never saved, shared or replayed.
    private record Release(UUID operator,BlockPos partner,BlockPos gap,long expires) {}

    public static final class Bellows extends BlockEntity {
        static final int CAPACITY=800;
        int stored;
        long opensAt;
        BlockPos partner;
        private UUID operator;
        private Release release;
        Bellows(BlockPos pos,BlockState s) { super(Station.BELLOWS,pos,s); }
        @Override protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            out.putInt("Recovered",stored);
            out.putLong("OpensAt",opensAt);
            if (partner!=null) out.putLong("Partner",partner.asLong());
        }
        @Override protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            operator=null;
            release=null;
            opensAt=in.getLongOr("OpensAt",0);
            stored=Math.clamp(in.getIntOr("Recovered",0),0,CAPACITY);
            partner=in.getLong("Partner").map(BlockPos::of).orElse(null);
        }
    }

    // Return the door itself when the path is unknown. Never operate across an unloaded boundary.
    private BlockPos mate(ServerLevel w,BlockPos base,Direction dir) {
        for (int i=1;i<=REACH;i++) {
            BlockPos pos=base.relative(dir,i);
            if (!w.hasChunkAt(pos)) return base;
            var state=w.getBlockState(pos);
            if (state.is(this)) return i>1 && state.getValue(HALF)==DoubleBlockHalf.LOWER
                    && state.getValue(FACING)==dir.getOpposite() ? pos : null;
            if (state.isCollisionShapeFullBlock(w,pos)) break;
        }
        return null;
    }

    private boolean intact(ServerLevel w,BlockPos pos) {
        var bottom=w.getBlockState(pos);
        return bottom.is(this) && bottom.getValue(HALF)==DoubleBlockHalf.LOWER
                && w.getBlockState(pos.above()).equals(bottom.setValue(HALF,DoubleBlockHalf.UPPER));
    }

    private boolean occupied(ServerLevel w,BlockPos pos) {
        return !w.getEntities((Entity)null,new AABB(pos).expandTowards(0,1,0),e->e.isAlive() && !e.isSpectator()
                && e.isPickable()).isEmpty();
    }

    private void change(ServerLevel w,BlockPos pos,boolean open,boolean cycling) {
        BlockState state=w.getBlockState(pos);
        if (!open && state.getValue(OPEN) && Spaceflight.vacuum(w) && w.getBlockEntity(pos) instanceof Bellows pump)
            Atmosphere.of(w).close(pos,pump);
        setBoth(w,pos,state.setValue(OPEN,open).setValue(CYCLING,cycling));
        w.playSound(null,pos,open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE,SoundSource.BLOCKS,.8f,cycling ? .7f : 1);
    }

    private InteractionResult warn(ServerPlayer p,String message) {
        p.sendOverlayMessage(Component.literal(message));
        return InteractionResult.FAIL;
    }

    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if (!(level instanceof ServerLevel w) || !(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        var base=s.getValue(HALF)==DoubleBlockHalf.LOWER ? pos : pos.below();
        if (p.isSpectator() || !intact(w,base) || !Authority.mayChange(w,p,base)
                || !(w.getBlockEntity(base) instanceof Bellows pump)) return InteractionResult.FAIL;
        if (s.getValue(OPEN) || s.getValue(CYCLING)) {
            if (s.getValue(OPEN) && occupied(w,base)) return warn(p,"Clear the doorway before closing.");
            change(w,base,false,false);
            pump.partner=null;
            pump.operator=null;
            pump.release=null;
            pump.setChanged();
            return InteractionResult.SUCCESS;
        }
        Direction dir=s.getValue(FACING);
        BlockPos pair=mate(w,base,dir);
        if (pair!=null) {
            if (pair.equals(base) || !intact(w,pair) || !base.equals(mate(w,pair,dir.getOpposite()))
                    || !Authority.mayChange(w,p,pair)) return warn(p,"Check the other bulkhead and its clearance.");
            var other=w.getBlockState(pair);
            if (other.getValue(CYCLING)) return warn(p,"Other door cycling. Use it again to cancel.");
            if (other.getValue(OPEN)) {
                if (occupied(w,pair)) return warn(p,"Someone is in the other doorway.");
                change(w,pair,false,false);
            }
        }
        var release=pump.release;
        boolean emergency=release!=null && release.operator.equals(p.getUUID()) && release.partner.equals(pair)
                && w.getGameTime()<=release.expires && p.isShiftKeyDown();
        if (emergency && !ready(w,p,base)) return warn(p,"Emergency release needs empty hands and a sealed suit with air.");
        if (pair!=null && w.getBlockEntity(pair) instanceof Bellows peer) peer.release=null;
        if (!emergency) pump.release=null;
        pump.operator=p.getUUID();
        pump.partner=pair;
        pump.opensAt=w.getGameTime()+40;
        pump.setChanged();
        change(w,base,false,true);
        w.scheduleTick(base,this,emergency ? 1 : 40);
        p.sendOverlayMessage(Component.literal(emergency ? "Venting cabin in two seconds! Stand up or use again to cancel."
                : pair==null ? "Single bulkhead opening. Check your suit."
                : "Interlocked • Cycling for two seconds. Use again to cancel."));
        return InteractionResult.SUCCESS;
    }

    private static boolean ready(ServerLevel w,ServerPlayer p,BlockPos door) {
        return p.level()==w && p.isAlive() && !p.isSpectator() && p.distanceToSqr(Vec3.atCenterOf(door))<=36
                && p.isShiftKeyDown() && p.getMainHandItem().isEmpty() && p.getOffhandItem().isEmpty()
                && Suit.sealed(p) && Suit.air(p.getItemBySlot(EquipmentSlot.CHEST))>0;
    }

    private static boolean hold(ServerPlayer player,String message) {
        // Suit status can immediately replace an overlay. Keep repair instructions in chat.
        if (player!=null) player.sendSystemMessage(Component.literal("Airlock held. "+message));
        return false;
    }

    private boolean cycle(ServerLevel w,BlockPos door,Direction dir,Bellows pump,Bellows other,
                          ServerPlayer actor,Release release) {
        BlockPos pair=other.getBlockPos();
        if (release!=null && (actor==null || !ready(w,actor,door) || !release.operator.equals(actor.getUUID())
                || !release.partner.equals(pair) || w.getGameTime()>release.expires+40
                || !Authority.mayChange(w,actor,door) || !Authority.mayChange(w,actor,pair)))
            return hold(actor,"Emergency release canceled. Both hatches remain closed.");

        var chamber=Atmosphere.survey(w,door.relative(dir));
        var destination=Atmosphere.survey(w,door.relative(dir.getOpposite()));
        boolean outbound=destination.seal()==Atmosphere.Seal.BREACH;
        // Bellmarket's unpressurized concourse exceeds the room limit. An unloaded edge
        // encountered on the way makes even a full-budget survey UNKNOWN. Allow passage
        // through a verified small lock only. Do not open a partial room or spend the bellows.
        boolean hall=chamber.seal()==Atmosphere.Seal.CLOSED && chamber.cells().size()<=16
                && Atmosphere.of(w).emptyHall(destination);
        if ((!outbound && !hall && destination.seal()!=Atmosphere.Seal.CLOSED)
                || (chamber.seal()!=Atmosphere.Seal.CLOSED && chamber.seal()!=Atmosphere.Seal.BREACH))
            return hold(actor,"Cannot verify both sides. Check clearance, room size and loaded chunks.");

        if (!Atmosphere.framed(w,door,dir,chamber,destination))
            return hold(actor,"Seal the frame around the airlock door.");

        if (chamber.seal()==Atmosphere.Seal.BREACH) {
            if (outbound) return true; // The crew may always leave an already vented chamber for space.
            if (release==null || !release.gap.equals(chamber.opening())) {
                if (actor!=null) pump.release=new Release(actor.getUUID(),pair,chamber.opening(),w.getGameTime()+200);
                return hold(actor,"Patch the chamber near "+chamber.opening().toShortString()
                        +". Emergency release vents the cabin! Suit up with air, empty both hands, then sneak-use "
                        +"this door within 10 seconds and stay crouched until it opens.");
            }
            if (Atmosphere.exposedCrew(w,destination,door))
                return hold(actor,"Someone in the cabin needs a sealed suit with air.");
            actor.sendSystemMessage(Component.literal("Emergency release. Cabin venting to space."));
            return true;
        }

        if ((outbound || hall) && Atmosphere.exposedCrew(w,chamber,door))
            return hold(actor,"Everyone in the chamber needs a sealed suit with air. Return through the cabin door.");
        if (!hall && chamber.cells().contains(pair.relative(dir.getOpposite())))
            Atmosphere.of(w).cycle(chamber,outbound,pump,other);
        return true;
    }

    @Override protected void tick(BlockState s,ServerLevel w,BlockPos pos,RandomSource random) {
        if (!s.getValue(CYCLING) || s.getValue(HALF)!=DoubleBlockHalf.LOWER || !intact(w,pos)
                || !(w.getBlockEntity(pos) instanceof Bellows pump)) return;
        var actor=pump.operator==null ? null : w.getServer().getPlayerList().getPlayer(pump.operator);
        // Only an explicitly armed release watches the operator during the two-second hold.
        if (pump.release!=null && (actor==null || !ready(w,actor,pos))) {
            pump.partner=null;
            pump.release=null;
            pump.operator=null;
            pump.setChanged();
            change(w,pos,false,false);
            hold(actor,"Emergency release canceled. Both hatches remain closed.");
            return;
        }
        // A canceled request can leave an older scheduled tick in the queue.
        if (w.getGameTime()<pump.opensAt) {
            w.scheduleTick(pos,this,pump.release!=null ? 1 : (int)Math.min(40,pump.opensAt-w.getGameTime()));
            return;
        }
        Direction dir=s.getValue(FACING);
        // Consume even if a changed partner aborts this cycle before the pressure check.
        var release=pump.release;
        pump.release=null;
        var pair=mate(w,pos,dir);
        boolean valid=java.util.Objects.equals(pair,pump.partner);
        if (valid && pair!=null) {
            valid=!pair.equals(pos) && intact(w,pair) && baseMatches(w,pair,pos,dir)
                    && !w.getBlockState(pair).getValue(OPEN) && !w.getBlockState(pair).getValue(CYCLING);
            if (valid && Spaceflight.vacuum(w))
                valid=w.getBlockEntity(pair) instanceof Bellows other && cycle(w,pos,dir,pump,other,actor,release);
        }
        pump.partner=null;
        pump.operator=null;
        pump.setChanged();
        change(w,pos,valid,false);
        if (valid && Spaceflight.vacuum(w)) Atmosphere.of(w).checkOpening(w,pos);
    }

    private boolean baseMatches(ServerLevel w,BlockPos pair,BlockPos pos,Direction dir) {
        return pos.equals(mate(w,pair,dir.getOpposite()));
    }
}
