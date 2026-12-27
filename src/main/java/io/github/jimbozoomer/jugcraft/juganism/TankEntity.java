package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.GasFluid;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Independent tanks do not join a bank just because they share a wall. */
public final class TankEntity extends BlockEntity {
    private static final List<Direction> DOWN = List.of(Direction.DOWN);
    private final TankBlock tank;
    public final SingleFluidStorage storage;
    private int lastFill = -1;
    private FluidVariant lastVariant = FluidVariant.blank();

    TankEntity(BlockPos pos, BlockState state) {
        super(Juganism.tankType, pos, state);
        tank = (TankBlock) state.getBlock();
        storage = new SingleFluidStorage() {
            @Override protected long getCapacity(FluidVariant fluid) { return tank.capacity; }
            @Override protected boolean canInsert(FluidVariant fluid) { return accepts(fluid); }
            @Override protected void onFinalCommit() { changed(); }
        };
    }

    private boolean accepts(FluidVariant fluid) {
        return !fluid.isBlank() && (fluid.getFluid() instanceof GasFluid) == tank.gas;
    }

    void changed() {
        setChanged();
        if (!(level instanceof ServerLevel server) || isRemoved()) return;
        var state = getBlockState();
        // Quantize visual updates. Redstone and the saved tank still use precise droplet counts.
        int fill = (int) Math.ceilDiv(storage.amount * 64, tank.capacity);
        if (!tank.gas && (fill != lastFill || !lastVariant.equals(storage.variant))) {
            lastFill = fill;
            lastVariant = storage.variant;
            server.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
        if (state.getValue(BlockStateProperties.LIT) && storage.amount > 0)
            server.scheduleTick(worldPosition, tank, 5);
    }

    void sendDown(ServerLevel server) {
        if (storage.amount <= 0 || !JugcraftConfig.isFeatureEnabled("machines")) return;
        if (!server.hasNeighborSignal(worldPosition) && server.hasChunkAt(worldPosition.below()))
            FluidNetworks.pushToNeighbors(server, worldPosition, storage, tank.rate, DOWN);
        if (storage.amount > 0) server.scheduleTick(worldPosition, tank, 5);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        StoredFluid stored = StoredFluid.of(storage);
        if (stored != null) {
            components.set(JugcraftFluids.STORED_FLUID, stored);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        StoredFluid stored = components.get(JugcraftFluids.STORED_FLUID);
        if (stored != null && stored.amount() > 0 && accepts(stored.variant())) {
            stored.restore(storage);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        storage.readValue(input);
        if (storage.amount <= 0 || !accepts(storage.variant)) {
            storage.amount = 0;
            storage.variant = FluidVariant.blank();
        } else storage.amount = Math.min(storage.amount, tank.capacity);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        storage.writeValue(output);
    }
}
