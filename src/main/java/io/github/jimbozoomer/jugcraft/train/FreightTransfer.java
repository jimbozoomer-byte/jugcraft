package io.github.jimbozoomer.jugcraft.train;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/** No private inventory or copied stacks. Both sides of each move commit in the same transfer transaction. */
public final class FreightTransfer extends FacingDecorationBlock implements EntityBlock {
    private static BlockEntityType<Port> ports;
    private final boolean unload;
    public FreightTransfer(Properties p,double[] box,boolean unload) {
        super(p.pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE),box);
        this.unload=unload;
    }
    static void register() {
        ports=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,Jugcraft.id("railway_freight"),
                FabricBlockEntityTypeBuilder.create(Port::new,
                        BuiltInRegistries.BLOCK.getValue(Jugcraft.id("railway_loader")),
                        BuiltInRegistries.BLOCK.getValue(Jugcraft.id("railway_unloader"))).build());
    }
    static boolean isPort(ItemStack held) {
        return held.getItem() instanceof BlockItem item && item.getBlock() instanceof FreightTransfer;
    }
    @Override public Port newBlockEntity(BlockPos pos,BlockState state) { return new Port(pos,state); }
    @Override protected void onPlace(BlockState s,Level l,BlockPos pos,BlockState old,boolean moved) {
        if (!l.isClientSide() && !old.is(this)) l.scheduleTick(pos,this,1);
    }
    @Override protected void tick(BlockState state,ServerLevel l,BlockPos pos,RandomSource random) {
        if (l.getBlockEntity(pos) instanceof Port port) port.move(l,state.getValue(FACING),unload);
        l.scheduleTick(pos,this,20);
    }
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level l,BlockPos pos,Player player,
                                                     InteractionHand hand,BlockHitResult hit) {
        if (stack.isEmpty()) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (player instanceof ServerPlayer p && l.getBlockEntity(pos) instanceof Port port && Authority.mayChange(p.level(),p,pos)) {
            port.filter=BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            port.setChanged();
            p.sendSystemMessage(Component.literal("Freight filter   /   ").append(new ItemStack(stack.getItem()).getHoverName()));
        }
        return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult hit) {
        if (player instanceof ServerPlayer p && l.getBlockEntity(pos) instanceof Port port) {
            if (p.isShiftKeyDown() && Authority.mayChange(p.level(),p,pos)) { port.filter=""; port.setChanged(); }
            p.sendSystemMessage(Component.literal((unload?"Unloading":"Loading")+"   /   "+
                    (port.filter.isEmpty()?"All items":port.filter)+"   /   "+port.status));
        }
        return InteractionResult.SUCCESS;
    }

    public static final class Port extends BlockEntity {
        private String filter="";
        private String status="Waiting for a wagon";
        private Port(BlockPos pos,BlockState state) { super(ports,pos,state); }
        @Override protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            out.putString("filter",filter);
        }
        @Override protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            filter=in.getStringOr("filter","");
        }
        private void move(ServerLevel l,Direction facing,boolean unload) {
            BlockPos here=getBlockPos(), rear=here.relative(facing.getOpposite()), rail=here.relative(facing,2);
            if (l.hasNeighborSignal(here)) { status="Paused by redstone"; return; }
            if (!l.hasChunkAt(rear) || !l.hasChunkAt(rail)) { status="Waiting for loaded track"; return; }
            if (TrackPoint.ends(l.getBlockState(rail))==null) rail=rail.below();
            if (TrackPoint.ends(l.getBlockState(rail))==null) { status="Face a track two blocks away"; return; }
            if (!ClaimTransfers.allowed(l,here,rear) || !ClaimTransfers.allowed(l,here,rail)) {
                status="Transfer blocked by a property boundary";
                return;
            }
            var cars=l.getEntitiesOfClass(CargoWagon.class,new AABB(rail).inflate(.5));
            CargoWagon found=null;
            for (var car:cars) {
                if (!car.freightEnabled() || car.track()==null || !rail.equals(car.track().rail())) continue;
                if (car.coupledTo()!=null && (!(l.getEntity(car.coupledTo()) instanceof Locomotive engine) || engine.speed()!=0)) continue;
                if (found!=null) { status="Align just one wagon"; return; }
                found=car;
            }
            if (found==null) { status="Stop an opted-in wagon opposite the chute"; return; }
            if (!ClaimTransfers.allowed(l,here,found.blockPosition())) { status="Wagon outside property"; return; }
            var store=ItemStorage.SIDED.find(l,rear,facing);
            if (store==null) { status="Put a crate or hopper against the back"; return; }
            var car=ContainerStorage.of(found.cargo(),null);
            Identifier required=filter.isEmpty()?null:Identifier.tryParse(filter);
            if (!filter.isEmpty() && required==null) { status="Reset the filter"; return; }
            try(var tx=Transaction.openOuter()) {
                long n=StorageUtil.move(unload?car:store,unload?store:car,
                        v->required==null || required.equals(BuiltInRegistries.ITEM.getKey(v.getItem())),16,tx);
                if(n>0) tx.commit();
                status=n==0?"Check contents, filter and free space":"Moved "+n;
            }
        }
    }
}
