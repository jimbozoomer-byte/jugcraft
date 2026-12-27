package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.chemistry.FluidTank;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.energy.*;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;
import org.jspecify.annotations.Nullable;

public final class LifeSupport extends BaseEntityBlock implements EnergyConnectable {
    static final EnumProperty<Direction> FACE=HorizontalDirectionalBlock.FACING;
    static final BooleanProperty LIT=BlockStateProperties.LIT;
    public static final int TANK=4000, BATTERY=24000, RATE=120, COST=24, OXYGEN_COST=12;

    LifeSupport(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH).setValue(LIT,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(FACE,LIT); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACE,c.getHorizontalDirection().getOpposite());
    }
    @Override protected BlockState rotate(BlockState s,Rotation r) { return s.setValue(FACE,r.rotate(s.getValue(FACE))); }
    @Override protected BlockState mirror(BlockState s,Mirror m) { return s.rotate(m.getRotation(s.getValue(FACE))); }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new Unit(pos,state); }
    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }
    @Override protected int getAnalogOutputSignal(BlockState state,Level world,BlockPos pos,Direction side) {
        return world.getBlockEntity(pos) instanceof Unit unit ? Math.max(0,unit.signal) : 0;
    }
    @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level,BlockState s,BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel server) || !Spaceflight.vacuum(server)) return null;
        return createTickerHelper(type,Station.UNIT,(world,pos,state,unit)->{
            if (server.getServer().getTickCount()%20==0) Atmosphere.of(server).queue(unit);
        });
    }

    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level l,BlockPos pos,Player player,
                                                    InteractionHand hand,BlockHitResult hit) {
        boolean bucket=stack.is(Items.WATER_BUCKET);
        if (!bucket && !stack.is(Spaceflight.CYLINDER)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!(l instanceof ServerLevel world)) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer p) || !(l.getBlockEntity(pos) instanceof Unit unit)
                || !unit.canOperate(p)) return InteractionResult.FAIL;
        if (bucket) {
            if (unit.water.amount>(TANK-1000)*FluidNetworks.DROPLETS_PER_MB) {
                p.sendOverlayMessage(Component.literal("Leave room for a full bucket of water."));
                return InteractionResult.FAIL;
            }
            unit.water.fill(Fluids.WATER,1000);
            unit.setChanged();
        } else if (!Spaceflight.vacuum(world) || !Atmosphere.of(world).withdraw(world,unit.outlet(),Suit.CAPACITY*Atmosphere.BREATH)) {
            p.sendOverlayMessage(Component.literal("Fill a cylinder from a sealed room with 1,440 spare air above 40% pressure."));
            return InteractionResult.FAIL;
        }
        p.setItemInHand(hand,ItemUtils.createFilledResult(stack,p,new ItemStack(bucket ? Items.BUCKET : Spaceflight.AIR)));
        world.playSound(null,pos,SoundEvents.BOTTLE_FILL,SoundSource.BLOCKS,1,.7f);
        return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult hit) {
        if (player instanceof ServerPlayer p && l.getBlockEntity(pos) instanceof Unit unit) {
            p.openMenu(new SimpleMenuProvider((id,inv,who)->new PressureMenu(id,inv,unit),getName()));
        }
        return InteractionResult.SUCCESS;
    }

    public static final class Unit extends BlockEntity {
        public final SimpleEnergyStorage power=new SimpleEnergyStorage(BATTERY,512,0,this::setChanged);
        public final FluidTank water=new FluidTank(TANK,true,v->v.isOf(Fluids.WATER),this::setChanged);
        final FluidTank oxygen=new FluidTank(TANK,true,v->v.isOf(PetroFluids.OXYGEN.fluid()),this::setChanged);
        final CombinedStorage<FluidVariant,FluidTank> inputs=new CombinedStorage<>(List.of(water,oxygen));
        private int reserve;
        // Transient. Recheck the comparator after loading, even if the first result is zero.
        private int signal=-1;
        Atmosphere.Seal seal=Atmosphere.Seal.WAITING;
        BlockPos opening;
        Atmosphere.@Nullable Reserve forecast;
        int volume,air,demand,made,draw;

        public Unit(BlockPos pos,BlockState state) { super(Station.UNIT,pos,state); }
        public BlockPos outlet() { return getBlockPos().relative(getBlockState().getValue(FACE)); }
        boolean canOperate(ServerPlayer p) {
            return !p.isSpectator() && p.isAlive() && p.level()==level && !isRemoved()
                    && p.distanceToSqr(Vec3.atCenterOf(getBlockPos()))<=64 && Authority.mayChange(p.level(),p,getBlockPos());
        }
        void waiting() {
            seal=Atmosphere.Seal.WAITING;
            volume=air=demand=made=draw=0;
            opening=null;
            forecast=null;
        }
        int retainedAir() { return reserve; }

        int nextCost() { return oxygen.millibuckets()>0 ? OXYGEN_COST : COST; }
        boolean dry() { return oxygen.millibuckets()==0 && water.millibuckets()==0; }

        int produce(int free) {
            // Use separated oxygen before cracking water. Both feed one paid reserve.
            int requested=Math.min(RATE,Math.max(0,free));
            int doses=Math.max(0,requested-reserve+9)/10;
            int charge=(int)power.getAmount();
            int gas=Math.min(doses,Math.min(oxygen.millibuckets(),charge/OXYGEN_COST));
            int liquid=Math.min(doses-gas,Math.min(water.millibuckets(),(charge-gas*OXYGEN_COST)/COST));
            draw=gas*OXYGEN_COST+liquid*COST;
            if (draw>0) {
                power.setAmount(charge-draw);
                if (gas>0) oxygen.drain(gas);
                if (liquid>0) water.drain(liquid);
                reserve+=(gas+liquid)*10;
            }
            int supplied=Math.min(requested,reserve);
            reserve-=supplied;
            if (draw>0 || supplied>0) setChanged();
            return supplied;
        }
        void report(Atmosphere.Survey room,int stored,int use,int produced,Atmosphere.@Nullable Reserve reading) {
            seal=room.seal();
            opening=room.opening();
            volume=room.cells().size();
            air=stored;
            demand=use;
            made=produced;
            forecast=reading;
        }
        void publish(ServerLevel world) {
            if (isRemoved()) return;
            boolean safe=forecast!=null;
            // A second vent can keep the room breathable while this one needs service.
            int previous=signal;
            signal=seal!=Atmosphere.Seal.CLOSED ? 0 : !safe ? 5 : dry() || power.getAmount()<nextCost() ? 10 : 15;
            var state=getBlockState();
            if (state.getValue(LIT)!=safe)
                world.setBlockAndUpdate(getBlockPos(),state.setValue(LIT,safe));
            else if (signal!=previous)
                world.updateNeighbourForOutputSignal(getBlockPos(),state.getBlock());
        }
        void locate(ServerPlayer p) {
            if (!canOperate(p)) return;
            var world=p.level();
            var survey=Atmosphere.survey(world,outlet());
            var hole=survey.opening();
            if (survey.seal()!=Atmosphere.Seal.BREACH || hole==null) {
                p.sendOverlayMessage(Component.literal("No reachable opening located."));
                return;
            }
            p.closeContainer();
            p.sendSystemMessage(Component.literal("Check the hull at "+hole.toShortString()+"."));
            var start=Vec3.atCenterOf(outlet());
            for (int i=0;i<=32;i++) {
                var v=start.lerp(Vec3.atCenterOf(hole),i/32d);
                world.sendParticles(p,ParticleTypes.END_ROD,true,false,v.x,v.y,v.z,1,.02,.02,.02,0);
            }
            world.sendParticles(p,ParticleTypes.FLAME,true,false,hole.getX()+.5,hole.getY()+.5,hole.getZ()+.5,20,.2,.2,.2,0);
        }

        @Override protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            out.putLong("Energy",power.getAmount());
            out.putLong("Water",water.amount);
            out.putLong("Oxygen",oxygen.amount);
            out.putInt("Reserve",reserve);
        }
        @Override protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            power.setAmount(in.getLongOr("Energy",0));
            water.amount=Math.clamp(in.getLongOr("Water",0),0L,TANK*FluidNetworks.DROPLETS_PER_MB);
            water.variant=water.amount==0 ? FluidVariant.blank() : FluidVariant.of(Fluids.WATER);
            oxygen.amount=Math.clamp(in.getLongOr("Oxygen",0),0L,TANK*FluidNetworks.DROPLETS_PER_MB);
            oxygen.variant=oxygen.amount==0 ? FluidVariant.blank() : FluidVariant.of(PetroFluids.OXYGEN.fluid());
            reserve=Math.clamp(in.getIntOr("Reserve",0),0,9);
        }
    }
}
